package com.derestrictbanks.app

/**
 * Pure Kotlin state machine for the guided Banking Mode & Restore workflow.
 * No Android framework dependency so all transitions are unit-testable.
 */
enum class FlowStage {
    IDLE,
    GUIDING_DISABLE_KEYBOARD,
    GUIDING_DISABLE_ACCESSIBILITY,
    BANKING_ACTIVE,
    GUIDING_RESTORE_KEYBOARD,
    GUIDING_RESTORE_ACCESSIBILITY
}

enum class FlowAction {
    NONE,
    OPEN_KEYBOARD_SETTINGS,
    OPEN_ACCESSIBILITY_SETTINGS,
    LAUNCH_BANKING_APP,
    SHOW_RESTORE_COMPLETE
}

data class FlowDecision(
    val nextStage: FlowStage,
    val action: FlowAction
)

object FlowCoordinator {

    fun onStartBanking(
        isThirdPartyKeyboardActive: Boolean,
        hasEnabledThirdPartyA11y: Boolean
    ): FlowDecision = when {
        isThirdPartyKeyboardActive -> FlowDecision(
            nextStage = FlowStage.GUIDING_DISABLE_KEYBOARD,
            action = FlowAction.OPEN_KEYBOARD_SETTINGS
        )
        hasEnabledThirdPartyA11y -> FlowDecision(
            nextStage = FlowStage.GUIDING_DISABLE_ACCESSIBILITY,
            action = FlowAction.OPEN_ACCESSIBILITY_SETTINGS
        )
        else -> FlowDecision(
            nextStage = FlowStage.BANKING_ACTIVE,
            action = FlowAction.LAUNCH_BANKING_APP
        )
    }

    fun onStartRestore(
        needsKeyboardRestore: Boolean,
        needsA11yRestore: Boolean
    ): FlowDecision = when {
        needsKeyboardRestore -> FlowDecision(
            nextStage = FlowStage.GUIDING_RESTORE_KEYBOARD,
            action = FlowAction.OPEN_KEYBOARD_SETTINGS
        )
        needsA11yRestore -> FlowDecision(
            nextStage = FlowStage.GUIDING_RESTORE_ACCESSIBILITY,
            action = FlowAction.OPEN_ACCESSIBILITY_SETTINGS
        )
        else -> FlowDecision(
            nextStage = FlowStage.IDLE,
            action = FlowAction.SHOW_RESTORE_COMPLETE
        )
    }

    /**
     * Called from MainActivity.onResume() when the user returns from a Settings screen.
     */
    fun onReturnToApp(
        currentStage: FlowStage,
        hasEnabledThirdPartyA11y: Boolean,
        needsA11yRestore: Boolean
    ): FlowDecision = when (currentStage) {
        FlowStage.GUIDING_DISABLE_KEYBOARD -> {
            if (hasEnabledThirdPartyA11y) {
                FlowDecision(
                    nextStage = FlowStage.GUIDING_DISABLE_ACCESSIBILITY,
                    action = FlowAction.OPEN_ACCESSIBILITY_SETTINGS
                )
            } else {
                FlowDecision(
                    nextStage = FlowStage.BANKING_ACTIVE,
                    action = FlowAction.LAUNCH_BANKING_APP
                )
            }
        }
        FlowStage.GUIDING_DISABLE_ACCESSIBILITY -> FlowDecision(
            nextStage = FlowStage.BANKING_ACTIVE,
            action = FlowAction.LAUNCH_BANKING_APP
        )
        FlowStage.GUIDING_RESTORE_KEYBOARD -> {
            if (needsA11yRestore) {
                FlowDecision(
                    nextStage = FlowStage.GUIDING_RESTORE_ACCESSIBILITY,
                    action = FlowAction.OPEN_ACCESSIBILITY_SETTINGS
                )
            } else {
                FlowDecision(
                    nextStage = FlowStage.IDLE,
                    action = FlowAction.SHOW_RESTORE_COMPLETE
                )
            }
        }
        FlowStage.GUIDING_RESTORE_ACCESSIBILITY -> FlowDecision(
            nextStage = FlowStage.IDLE,
            action = FlowAction.SHOW_RESTORE_COMPLETE
        )
        FlowStage.IDLE, FlowStage.BANKING_ACTIVE -> FlowDecision(
            nextStage = currentStage,
            action = FlowAction.NONE
        )
    }
}
