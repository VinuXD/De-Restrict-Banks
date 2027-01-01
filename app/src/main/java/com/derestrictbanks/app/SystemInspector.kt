package com.derestrictbanks.app

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.net.Uri
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import android.view.inputmethod.InputMethodManager

data class KeyboardStatus(
    val id: String?,
    val label: String,
    val isThirdParty: Boolean
)

data class AppEntry(
    val packageName: String,
    val label: String,
    val icon: Drawable,
    val isUpiApp: Boolean
)

/**
 * Read-only Android system inspector using only standard non-privileged APIs.
 */
object SystemInspector {

    fun getCurrentKeyboard(context: Context): KeyboardStatus {
        val pm = context.packageManager
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        val defaultImeId = runCatching {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
        }.getOrNull()

        if (defaultImeId.isNullOrBlank()) {
            return KeyboardStatus(id = null, label = "Unknown", isThirdParty = false)
        }

        val info = imm.enabledInputMethodList.firstOrNull { it.id == defaultImeId }
        val pkg = defaultImeId.substringBefore('/')
        val label = info?.loadLabel(pm)?.toString()
            ?: getAppLabel(pm, pkg)
            ?: defaultImeId

        val isSystem = info?.serviceInfo?.applicationInfo?.let(::isSystemApp)
            ?: isPackageSystem(pm, pkg)

        return KeyboardStatus(
            id = defaultImeId,
            label = label,
            isThirdParty = !isSystem
        )
    }

    fun getEnabledThirdPartyAccessibilityServices(context: Context): List<SavedA11yService> {
        val pm = context.packageManager
        val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
        val enabled = am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)

        val results = enabled.mapNotNull { info ->
            val serviceInfo = info.resolveInfo?.serviceInfo ?: return@mapNotNull null
            val appInfo = serviceInfo.applicationInfo ?: return@mapNotNull null
            if (isSystemApp(appInfo)) return@mapNotNull null
            val id = "${serviceInfo.packageName}/${serviceInfo.name}"
            val label = runCatching { info.resolveInfo.loadLabel(pm).toString() }.getOrNull()
                ?.takeIf { it.isNotBlank() }
                ?: getAppLabel(pm, serviceInfo.packageName)
                ?: serviceInfo.packageName
            SavedA11yService(id = id, label = label)
        }.distinctBy { it.id }

        if (results.isNotEmpty()) return results

        // Fallback: inspect Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES (read-only)
        val raw = runCatching {
            Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            )
        }.getOrNull().orEmpty()

        return raw.split(':')
            .map { it.trim() }
            .filter { it.isNotEmpty() && it.contains('/') }
            .mapNotNull { component ->
                val pkg = component.substringBefore('/')
                if (isPackageSystem(pm, pkg)) return@mapNotNull null
                SavedA11yService(
                    id = component,
                    label = getAppLabel(pm, pkg) ?: pkg
                )
            }
            .distinctBy { it.id }
    }

    fun captureSnapshot(context: Context): SettingsSnapshot {
        val kb = getCurrentKeyboard(context)
        val a11y = getEnabledThirdPartyAccessibilityServices(context)
        return SettingsSnapshot(
            imeId = kb.id,
            imeLabel = kb.label,
            imeWasThirdParty = kb.isThirdParty,
            thirdPartyA11yServices = a11y
        )
    }

    fun listLaunchableApps(context: Context): List<AppEntry> {
        val pm = context.packageManager
        val selfPkg = context.packageName

        val upiPackages = queryUpiPackages(pm)
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }

        val resolved = pm.queryIntentActivities(mainIntent, 0)
        return resolved
            .mapNotNull { ri ->
                val pkg = ri.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg == selfPkg) return@mapNotNull null
                val label = ri.loadLabel(pm).toString().ifBlank { pkg }
                val icon = ri.loadIcon(pm)
                AppEntry(
                    packageName = pkg,
                    label = label,
                    icon = icon,
                    isUpiApp = upiPackages.contains(pkg)
                )
            }
            .distinctBy { it.packageName }
            .sortedWith(compareByDescending<AppEntry> { it.isUpiApp }.thenBy { it.label.lowercase() })
    }

    private fun queryUpiPackages(pm: PackageManager): Set<String> {
        val upiIntent = Intent(Intent.ACTION_VIEW, Uri.parse("upi://pay"))
        return runCatching {
            pm.queryIntentActivities(upiIntent, 0)
                .mapNotNull { it.activityInfo?.packageName }
                .toSet()
        }.getOrDefault(emptySet())
    }

    fun getAppLabel(pm: PackageManager, pkg: String): String? = runCatching {
        val appInfo = pm.getApplicationInfo(pkg, 0)
        pm.getApplicationLabel(appInfo).toString()
    }.getOrNull()

    fun getAppIcon(pm: PackageManager, pkg: String): Drawable? = runCatching {
        pm.getApplicationIcon(pkg)
    }.getOrNull()

    private fun isSystemApp(info: ApplicationInfo): Boolean =
        (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0 ||
            (info.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0

    private fun isPackageSystem(pm: PackageManager, pkg: String): Boolean = runCatching {
        isSystemApp(pm.getApplicationInfo(pkg, 0))
    }.getOrDefault(false)
}
