package com.derestrictbanks.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class SelectedApp(
    val packageName: String,
    val label: String
)

data class SavedA11yService(
    val id: String,
    val label: String
)

data class SettingsSnapshot(
    val imeId: String?,
    val imeLabel: String?,
    val imeWasThirdParty: Boolean,
    val thirdPartyA11yServices: List<SavedA11yService>
) {
    fun hasAnythingToRestore(): Boolean = imeWasThirdParty || thirdPartyA11yServices.isNotEmpty()
}

/**
 * SharedPreferences storage for the remembered banking app, pre-banking
 * settings snapshot, and current guided flow stage.
 */
class SavedStateStore(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var selectedApp: SelectedApp?
        get() {
            val pkg = prefs.getString(KEY_APP_PKG, null) ?: return null
            val label = prefs.getString(KEY_APP_LABEL, pkg) ?: pkg
            return SelectedApp(pkg, label)
        }
        set(value) {
            prefs.edit().apply {
                if (value == null) {
                    remove(KEY_APP_PKG)
                    remove(KEY_APP_LABEL)
                } else {
                    putString(KEY_APP_PKG, value.packageName)
                    putString(KEY_APP_LABEL, value.label)
                }
                apply()
            }
        }

    var flowStage: FlowStage
        get() {
            val raw = prefs.getString(KEY_FLOW_STAGE, FlowStage.IDLE.name)
            return runCatching { FlowStage.valueOf(raw ?: FlowStage.IDLE.name) }
                .getOrDefault(FlowStage.IDLE)
        }
        set(value) {
            prefs.edit().putString(KEY_FLOW_STAGE, value.name).apply()
        }

    fun getSnapshot(): SettingsSnapshot? {
        if (!prefs.getBoolean(KEY_SNAPSHOT_ACTIVE, false)) return null
        val imeId = prefs.getString(KEY_SAVED_IME_ID, null)
        val imeLabel = prefs.getString(KEY_SAVED_IME_LABEL, null)
        val imeWasThirdParty = prefs.getBoolean(KEY_SAVED_IME_THIRD_PARTY, false)
        val a11yJson = prefs.getString(KEY_SAVED_A11Y_JSON, "[]") ?: "[]"

        val services = mutableListOf<SavedA11yService>()
        runCatching {
            val arr = JSONArray(a11yJson)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                services.add(SavedA11yService(obj.getString("id"), obj.getString("label")))
            }
        }

        return SettingsSnapshot(
            imeId = imeId,
            imeLabel = imeLabel,
            imeWasThirdParty = imeWasThirdParty,
            thirdPartyA11yServices = services
        )
    }

    /**
     * Save snapshot only if no active snapshot already exists, so we never
     * overwrite the user's original configuration with banking-mode settings.
     */
    fun saveSnapshotIfAbsent(snapshot: SettingsSnapshot) {
        if (prefs.getBoolean(KEY_SNAPSHOT_ACTIVE, false)) return
        if (!snapshot.hasAnythingToRestore()) return

        val arr = JSONArray()
        snapshot.thirdPartyA11yServices.forEach { svc ->
            arr.put(JSONObject().apply {
                put("id", svc.id)
                put("label", svc.label)
            })
        }

        prefs.edit()
            .putBoolean(KEY_SNAPSHOT_ACTIVE, true)
            .putString(KEY_SAVED_IME_ID, snapshot.imeId)
            .putString(KEY_SAVED_IME_LABEL, snapshot.imeLabel)
            .putBoolean(KEY_SAVED_IME_THIRD_PARTY, snapshot.imeWasThirdParty)
            .putString(KEY_SAVED_A11Y_JSON, arr.toString())
            .apply()
    }

    fun clearSnapshot() {
        prefs.edit()
            .putBoolean(KEY_SNAPSHOT_ACTIVE, false)
            .remove(KEY_SAVED_IME_ID)
            .remove(KEY_SAVED_IME_LABEL)
            .remove(KEY_SAVED_IME_THIRD_PARTY)
            .remove(KEY_SAVED_A11Y_JSON)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "de_restrict_banks_prefs"
        private const val KEY_APP_PKG = "selected_app_pkg"
        private const val KEY_APP_LABEL = "selected_app_label"
        private const val KEY_FLOW_STAGE = "flow_stage"
        private const val KEY_SNAPSHOT_ACTIVE = "snapshot_active"
        private const val KEY_SAVED_IME_ID = "saved_ime_id"
        private const val KEY_SAVED_IME_LABEL = "saved_ime_label"
        private const val KEY_SAVED_IME_THIRD_PARTY = "saved_ime_third_party"
        private const val KEY_SAVED_A11Y_JSON = "saved_a11y_json"
    }
}
