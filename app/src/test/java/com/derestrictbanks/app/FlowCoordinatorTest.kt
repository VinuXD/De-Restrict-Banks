package com.derestrictbanks.app

import org.junit.Assert.assertEquals
import org.junit.Test

class FlowCoordinatorTest {

    @Test
    fun startBanking_opensKeyboardFirstWhenThirdPartyKeyboardActive() {
        val decision = FlowCoordinator.onStartBanking(
            isThirdPartyKeyboardActive = true,
            hasEnabledThirdPartyA11y = true
        )
        assertEquals(FlowStage.GUIDING_DISABLE_KEYBOARD, decision.nextStage)
        assertEquals(FlowAction.OPEN_KEYBOARD_SETTINGS, decision.action)
    }

    @Test
    fun startBanking_skipsKeyboardAndOpensA11yWhenOnlyA11yActive() {
        val decision = FlowCoordinator.onStartBanking(
            isThirdPartyKeyboardActive = false,
            hasEnabledThirdPartyA11y = true
        )
        assertEquals(FlowStage.GUIDING_DISABLE_ACCESSIBILITY, decision.nextStage)
        assertEquals(FlowAction.OPEN_ACCESSIBILITY_SETTINGS, decision.action)
    }

    @Test
    fun startBanking_launchesDirectlyWhenAlreadyClean() {
        val decision = FlowCoordinator.onStartBanking(
            isThirdPartyKeyboardActive = false,
            hasEnabledThirdPartyA11y = false
        )
        assertEquals(FlowStage.BANKING_ACTIVE, decision.nextStage)
        assertEquals(FlowAction.LAUNCH_BANKING_APP, decision.action)
    }

    @Test
    fun returnFromKeyboard_advancesToA11yWhenA11yEnabled() {
        val decision = FlowCoordinator.onReturnToApp(
            currentStage = FlowStage.GUIDING_DISABLE_KEYBOARD,
            hasEnabledThirdPartyA11y = true,
            needsA11yRestore = false
        )
        assertEquals(FlowStage.GUIDING_DISABLE_ACCESSIBILITY, decision.nextStage)
        assertEquals(FlowAction.OPEN_ACCESSIBILITY_SETTINGS, decision.action)
    }

    @Test
    fun returnFromKeyboard_launchesAppWhenNoA11yEnabled() {
        val decision = FlowCoordinator.onReturnToApp(
            currentStage = FlowStage.GUIDING_DISABLE_KEYBOARD,
            hasEnabledThirdPartyA11y = false,
            needsA11yRestore = false
        )
        assertEquals(FlowStage.BANKING_ACTIVE, decision.nextStage)
        assertEquals(FlowAction.LAUNCH_BANKING_APP, decision.action)
    }

    @Test
    fun returnFromA11y_launchesAppAndSetsBankingActive() {
        val decision = FlowCoordinator.onReturnToApp(
            currentStage = FlowStage.GUIDING_DISABLE_ACCESSIBILITY,
            hasEnabledThirdPartyA11y = true,
            needsA11yRestore = false
        )
        assertEquals(FlowStage.BANKING_ACTIVE, decision.nextStage)
        assertEquals(FlowAction.LAUNCH_BANKING_APP, decision.action)
    }

    @Test
    fun returnWhileBankingActive_doesNotRelaunchInLoop() {
        val decision = FlowCoordinator.onReturnToApp(
            currentStage = FlowStage.BANKING_ACTIVE,
            hasEnabledThirdPartyA11y = false,
            needsA11yRestore = true
        )
        assertEquals(FlowStage.BANKING_ACTIVE, decision.nextStage)
        assertEquals(FlowAction.NONE, decision.action)
    }

    @Test
    fun restoreFlow_keyboardThenA11yThenComplete() {
        val step1 = FlowCoordinator.onStartRestore(needsKeyboardRestore = true, needsA11yRestore = true)
        assertEquals(FlowStage.GUIDING_RESTORE_KEYBOARD, step1.nextStage)
        assertEquals(FlowAction.OPEN_KEYBOARD_SETTINGS, step1.action)

        val step2 = FlowCoordinator.onReturnToApp(
            currentStage = step1.nextStage,
            hasEnabledThirdPartyA11y = false,
            needsA11yRestore = true
        )
        assertEquals(FlowStage.GUIDING_RESTORE_ACCESSIBILITY, step2.nextStage)
        assertEquals(FlowAction.OPEN_ACCESSIBILITY_SETTINGS, step2.action)

        val step3 = FlowCoordinator.onReturnToApp(
            currentStage = step2.nextStage,
            hasEnabledThirdPartyA11y = true,
            needsA11yRestore = false
        )
        assertEquals(FlowStage.IDLE, step3.nextStage)
        assertEquals(FlowAction.SHOW_RESTORE_COMPLETE, step3.action)
    }
}
