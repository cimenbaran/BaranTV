package dev.barantv.core

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeRedirectPolicyTest {
    private val policy = HomeRedirectPolicy()
    private val home = STOCK_ID.substringAfter('/')

    private fun redirect(
        time: Long = 10_000L,
        now: Long = time,
        pkg: String? = STOCK_PACKAGE,
        activity: String? = home,
        interactive: Boolean = true,
        unlocked: Boolean = true,
        role: Boolean = true,
        paused: Boolean = false,
        focus: Long = 0L
    ) = policy.shouldRedirect(pkg, activity, time, now, interactive, unlocked, role, paused, focus)

    @Test fun secondHomeAfterAConfirmedReturnIsAllowedButFastLoopStillStops() {
        assertTrue(redirect(10_000))
        assertTrue(redirect(10_510, focus = 10_290))
        assertFalse(redirect(11_050, focus = 10_740))
        assertFalse(redirect(13_000, focus = 10_740))
        assertTrue(redirect(18_000))
    }

    @Test fun oldOrFutureFocusCannotClearCooldownAndSettledFocusCanRearm() {
        assertTrue(redirect(10_000))
        assertFalse(redirect(10_050, focus = 9_990))
        assertFalse(redirect(10_100, focus = 10_200))
        assertTrue(redirect(10_500, focus = 10_300))
        assertTrue(redirect(12_500, focus = 10_900))
    }

    @Test fun onlyTheExactStockComponentCanRedirect() {
        for (pkg in listOf(null, "", "dev.barantv", "$STOCK_PACKAGE.other", STOCK_PACKAGE.uppercase())) {
            assertFalse(redirect(pkg = pkg))
        }
        for (activity in listOf(null, "", ".home.HomeActivity", "HomeActivity", home.lowercase(),
            "$home.Other", "$STOCK_PACKAGE.settings.SettingsActivity",
            "$STOCK_PACKAGE.dashboard.DashboardActivity", "$STOCK_PACKAGE.apps.AllAppsActivity"
        )) {
            assertFalse(redirect(activity = activity))
        }
        assertFalse(redirect(pkg = "com.android.tv.settings", activity = "com.android.tv.settings.MainSettings"))
        assertFalse(redirect(pkg = TV_PLAYER_PACKAGE, activity = TV_PLAYER_ID.substringAfter('/')))
        assertFalse(redirect(pkg = "dev.barantv", activity = "dev.barantv.MainActivity"))
        assertTrue(redirect(pkg = "com.google.android.apps.tv.launcherx",
            activity = "com.google.android.apps.tv.launcherx.home.HomeActivity"))
    }

    @Test fun everySafetyConditionIsRequiredAndBlockedEventsCannotReplay() {
        assertFalse(redirect(1, interactive = false))
        assertFalse(redirect(1))
        assertFalse(redirect(2, unlocked = false))
        assertFalse(redirect(2))
        assertFalse(redirect(3, role = false))
        assertFalse(redirect(3))
        assertFalse(redirect(4, paused = true))
        assertFalse(redirect(4))
        assertTrue(redirect(5))
    }

    @Test fun invalidStaleAndFutureTimesCannotRedirectOrPoisonSubsequentEvents() {
        assertFalse(redirect(Long.MIN_VALUE, Long.MAX_VALUE))
        assertFalse(redirect(0))
        assertFalse(redirect(1, -1))
        assertFalse(redirect(1, Long.MAX_VALUE))
        assertFalse(redirect(9_000, 10_001))
        assertFalse(redirect(10_002, 10_001))
        assertTrue(redirect(9_001, 10_001))
    }

    @Test fun duplicateAndOutOfOrderWindowsAreNotRetriedAfterPause() {
        assertFalse(redirect(10_000, paused = true))
        assertFalse(redirect(10_000, now = 10_020))
        assertFalse(redirect(9_999, now = 10_021))
        assertTrue(redirect(10_001, now = 10_022))
        assertFalse(redirect(10_001, now = 10_023))
    }

    @Test fun cooldownStartsAtDispatchAndSuppressesDelayedBounces() {
        assertTrue(redirect(9_500, 10_000))
        assertFalse(redirect(9_900, 10_010))
        assertFalse(redirect(11_199, 11_500))
        assertTrue(redirect(11_200, 11_501))
    }

    @Test fun continuousHomeWindowsStopAfterTwoDispatchesAndQuietAllowsAnotherAttempt() {
        assertTrue(redirect(10_000))
        assertTrue(redirect(12_000))
        for (time in 14_000L..60_000L step 2_000L) assertFalse(redirect(time))
        assertFalse(redirect(64_999))
        assertTrue(redirect(69_999))
        assertTrue(redirect(71_999))
        assertFalse(redirect(73_999))
    }

    @Test fun otherWindowsCannotResetTheLimitOrPreventALaterRetry() {
        assertTrue(redirect(10_000))
        assertTrue(redirect(12_000))
        assertFalse(redirect(13_000, activity = "$STOCK_PACKAGE.dashboard.DashboardActivity"))
        assertFalse(redirect(14_000))
        assertFalse(redirect(18_999, pkg = TV_PLAYER_PACKAGE, activity = TV_PLAYER_ID.substringAfter('/')))
        assertTrue(redirect(19_000))
    }
}
