package com.derestrictbanks.app

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView

class MainActivity : AppCompatActivity() {

    private lateinit var store: SavedStateStore

    private lateinit var tvBanner: TextView
    private lateinit var ivSelectedAppIcon: ImageView
    private lateinit var tvSelectedAppName: TextView
    private lateinit var tvSelectedAppPkg: TextView
    private lateinit var btnSelectApp: MaterialButton
    private lateinit var btnStartBanking: MaterialButton
    private lateinit var btnLaunchNow: MaterialButton

    private lateinit var tvKeyboardValue: TextView
    private lateinit var tvKeyboardBadge: TextView
    private lateinit var tvA11yValue: TextView
    private lateinit var tvA11yBadge: TextView

    private lateinit var cardRestore: MaterialCardView
    private lateinit var tvRestoreDetails: TextView
    private lateinit var btnRestoreSettings: MaterialButton
    private lateinit var btnClearSnapshot: MaterialButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        store = SavedStateStore(this)

        tvBanner = findViewById(R.id.tvBanner)
        ivSelectedAppIcon = findViewById(R.id.ivSelectedAppIcon)
        tvSelectedAppName = findViewById(R.id.tvSelectedAppName)
        tvSelectedAppPkg = findViewById(R.id.tvSelectedAppPkg)
        btnSelectApp = findViewById(R.id.btnSelectApp)
        btnStartBanking = findViewById(R.id.btnStartBanking)
        btnLaunchNow = findViewById(R.id.btnLaunchNow)

        tvKeyboardValue = findViewById(R.id.tvKeyboardValue)
        tvKeyboardBadge = findViewById(R.id.tvKeyboardBadge)
        tvA11yValue = findViewById(R.id.tvA11yValue)
        tvA11yBadge = findViewById(R.id.tvA11yBadge)

        cardRestore = findViewById(R.id.cardRestore)
        tvRestoreDetails = findViewById(R.id.tvRestoreDetails)
        btnRestoreSettings = findViewById(R.id.btnRestoreSettings)
        btnClearSnapshot = findViewById(R.id.btnClearSnapshot)

        btnSelectApp.setOnClickListener {
            startActivity(Intent(this, AppPickerActivity::class.java))
        }

        btnStartBanking.setOnClickListener { startGuidedBankingFlow() }
        btnLaunchNow.setOnClickListener { launchSelectedBankingApp() }

        findViewById<MaterialButton>(R.id.btnKeyboardSettings).setOnClickListener {
            openKeyboardSettings()
        }
        findViewById<MaterialButton>(R.id.btnKeyboardPicker).setOnClickListener {
            openKeyboardPicker()
        }
        findViewById<MaterialButton>(R.id.btnA11ySettings).setOnClickListener {
            openAccessibilitySettings()
        }

        btnRestoreSettings.setOnClickListener { startGuidedRestoreFlow() }
        btnClearSnapshot.setOnClickListener {
            store.clearSnapshot()
            store.flowStage = FlowStage.IDLE
            showBanner("Saved snapshot cleared.")
            refreshUi()
        }
    }

    override fun onResume() {
        super.onResume()

        val kb = SystemInspector.getCurrentKeyboard(this)
        val a11y = SystemInspector.getEnabledThirdPartyAccessibilityServices(this)
        val snapshot = store.getSnapshot()

        val currentStage = store.flowStage
        if (currentStage != FlowStage.IDLE && currentStage != FlowStage.BANKING_ACTIVE) {
            val needsA11yRestore = needsAccessibilityRestore(snapshot, a11y)
            val decision = FlowCoordinator.onReturnToApp(
                currentStage = currentStage,
                hasEnabledThirdPartyA11y = a11y.isNotEmpty(),
                needsA11yRestore = needsA11yRestore
            )
            store.flowStage = decision.nextStage
            executeDecision(decision, kb, snapshot)
        }

        refreshUi()
    }

    private fun startGuidedBankingFlow() {
        val selected = store.selectedApp
        if (selected == null) {
            startActivity(Intent(this, AppPickerActivity::class.java))
            return
        }

        val currentSnapshot = SystemInspector.captureSnapshot(this)
        // Never overwrite an active snapshot with banking-mode settings.
        store.saveSnapshotIfAbsent(currentSnapshot)

        val decision = FlowCoordinator.onStartBanking(
            isThirdPartyKeyboardActive = currentSnapshot.imeWasThirdParty,
            hasEnabledThirdPartyA11y = currentSnapshot.thirdPartyA11yServices.isNotEmpty()
        )
        store.flowStage = decision.nextStage
        executeDecision(
            decision = decision,
            kb = SystemInspector.getCurrentKeyboard(this),
            snapshot = store.getSnapshot()
        )
        refreshUi()
    }

    private fun startGuidedRestoreFlow() {
        val snapshot = store.getSnapshot() ?: return
        val kb = SystemInspector.getCurrentKeyboard(this)
        val a11y = SystemInspector.getEnabledThirdPartyAccessibilityServices(this)

        val needsKbRestore = snapshot.imeWasThirdParty && snapshot.imeId != null && kb.id != snapshot.imeId
        val needsA11yRestore = needsAccessibilityRestore(snapshot, a11y)

        val decision = FlowCoordinator.onStartRestore(
            needsKeyboardRestore = needsKbRestore,
            needsA11yRestore = needsA11yRestore
        )
        store.flowStage = decision.nextStage
        executeDecision(decision, kb, snapshot)
        refreshUi()
    }

    private fun executeDecision(
        decision: FlowDecision,
        kb: KeyboardStatus,
        snapshot: SettingsSnapshot?
    ) {
        when (decision.action) {
            FlowAction.OPEN_KEYBOARD_SETTINGS -> {
                val hint = if (decision.nextStage == FlowStage.GUIDING_RESTORE_KEYBOARD && snapshot?.imeLabel != null) {
                    "Switch back to ${snapshot.imeLabel}, then press Back."
                } else {
                    "Switch off ${kb.label} (pick a system keyboard), then press Back."
                }
                Toast.makeText(this, hint, Toast.LENGTH_LONG).show()
                openKeyboardSettings()
            }
            FlowAction.OPEN_ACCESSIBILITY_SETTINGS -> {
                val hint = if (decision.nextStage == FlowStage.GUIDING_RESTORE_ACCESSIBILITY) {
                    val names = snapshot?.thirdPartyA11yServices?.joinToString(", ") { it.label }.orEmpty()
                    "Turn back ON: $names, then press Back."
                } else {
                    "Turn off third-party Accessibility Services, then press Back."
                }
                Toast.makeText(this, hint, Toast.LENGTH_LONG).show()
                openAccessibilitySettings()
            }
            FlowAction.LAUNCH_BANKING_APP -> {
                launchSelectedBankingApp()
            }
            FlowAction.SHOW_RESTORE_COMPLETE -> {
                store.clearSnapshot()
                showBanner("Previous settings restored.")
            }
            FlowAction.NONE -> Unit
        }
    }

    private fun needsAccessibilityRestore(
        snapshot: SettingsSnapshot?,
        currentA11y: List<SavedA11yService>
    ): Boolean {
        if (snapshot == null || snapshot.thirdPartyA11yServices.isEmpty()) return false
        val enabledIds = currentA11y.map { it.id }.toSet()
        return snapshot.thirdPartyA11yServices.any { !enabledIds.contains(it.id) }
    }

    private fun refreshUi() {
        val selected = store.selectedApp
        if (selected != null) {
            tvSelectedAppName.text = selected.label
            tvSelectedAppPkg.text = selected.packageName
            tvSelectedAppPkg.visibility = View.VISIBLE
            btnSelectApp.text = getString(R.string.change_app)
            btnStartBanking.isEnabled = true
            btnLaunchNow.visibility = View.VISIBLE
            val icon = SystemInspector.getAppIcon(packageManager, selected.packageName)
            if (icon != null) {
                ivSelectedAppIcon.setImageDrawable(icon)
            } else {
                ivSelectedAppIcon.setImageResource(R.drawable.ic_launcher)
            }
        } else {
            tvSelectedAppName.text = getString(R.string.select_app_prompt)
            tvSelectedAppPkg.visibility = View.GONE
            btnSelectApp.text = getString(R.string.choose_app)
            btnLaunchNow.visibility = View.GONE
            ivSelectedAppIcon.setImageResource(R.drawable.ic_launcher)
        }

        val kb = SystemInspector.getCurrentKeyboard(this)
        tvKeyboardValue.text = kb.label
        if (kb.isThirdParty) {
            tvKeyboardBadge.text = "Third-party"
            tvKeyboardBadge.setBackgroundResource(R.drawable.bg_badge_warn)
            tvKeyboardBadge.setTextColor(ContextCompat.getColor(this, R.color.status_warn_text))
        } else {
            tvKeyboardBadge.text = "System"
            tvKeyboardBadge.setBackgroundResource(R.drawable.bg_badge_ok)
            tvKeyboardBadge.setTextColor(ContextCompat.getColor(this, R.color.status_ok_text))
        }

        val a11y = SystemInspector.getEnabledThirdPartyAccessibilityServices(this)
        if (a11y.isEmpty()) {
            tvA11yValue.text = "None enabled"
            tvA11yBadge.text = "Clear"
            tvA11yBadge.setBackgroundResource(R.drawable.bg_badge_ok)
            tvA11yBadge.setTextColor(ContextCompat.getColor(this, R.color.status_ok_text))
        } else {
            tvA11yValue.text = a11y.joinToString("\n") { "• ${it.label}" }
            tvA11yBadge.text = "${a11y.size} On"
            tvA11yBadge.setBackgroundResource(R.drawable.bg_badge_warn)
            tvA11yBadge.setTextColor(ContextCompat.getColor(this, R.color.status_warn_text))
        }

        val snapshot = store.getSnapshot()
        if (snapshot != null && snapshot.hasAnythingToRestore()) {
            cardRestore.visibility = View.VISIBLE
            val lines = mutableListOf<String>()
            if (snapshot.imeWasThirdParty && !snapshot.imeLabel.isNullOrBlank()) {
                lines.add("• Keyboard: ${snapshot.imeLabel}")
            }
            snapshot.thirdPartyA11yServices.forEach { svc ->
                lines.add("• Accessibility: ${svc.label}")
            }
            tvRestoreDetails.text = lines.joinToString("\n")
        } else {
            cardRestore.visibility = View.GONE
        }
    }

    private fun launchSelectedBankingApp() {
        val selected = store.selectedApp ?: return
        val launchIntent = packageManager.getLaunchIntentForPackage(selected.packageName)
        if (launchIntent != null) {
            showBanner("Opened ${selected.label}. Come back here when done to restore settings.")
            startActivity(launchIntent)
        } else {
            showBanner("Could not launch ${selected.label} (${selected.packageName}).")
        }
    }

    private fun openKeyboardSettings() {
        runCatching {
            startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
        }.onFailure {
            Toast.makeText(this, "Could not open Keyboard settings.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun openKeyboardPicker() {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        imm.showInputMethodPicker()
    }

    private fun openAccessibilitySettings() {
        runCatching {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }.onFailure {
            Toast.makeText(this, "Could not open Accessibility settings.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showBanner(message: String) {
        tvBanner.text = message
        tvBanner.visibility = View.VISIBLE
    }
}
