package dev.barantv.core

import dev.barantv.Destination
import dev.barantv.Event
import dev.barantv.LauncherState
import dev.barantv.TvApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ActionTest {
    private val ownPackage = "baran"
    private val state = LauncherState(apps = listOf(TvApp("example/Main", "Example")))
    private val stock = Candidate(STOCK_ID, system = true, accessible = true)

    @Test fun appInfoAndSelfInfoUseDifferentPackages() {
        assertEquals(Target.Details("example"), route(Event.Info("example/Main"), state, ownPackage))
        assertEquals(Target.Details("baran"), route(Event.Go(Destination.APP_INFO), state, ownPackage))
        assertNull(route(Event.Open("example/Removed"), state, ownPackage))
        val hidden = state.copy(prefs = state.prefs.copy(hidden = setOf("example/Main")))
        assertNull(route(Event.Open("example/Main"), hidden, ownPackage))
        assertEquals(Target.Details("example"), route(Event.Info("example/Main"), hidden, ownPackage))
        assertNull(route(Event.Info("other/Main"), state, ownPackage))
        assertEquals(Target.Settings, route(Event.Go(Destination.SETTINGS), state, ownPackage))
        assertEquals(Target.InstalledApps, route(Event.Go(Destination.SYSTEM_APPS), state, ownPackage))
        assertEquals(Target.Stock, route(Event.Go(Destination.STOCK), state, ownPackage))
    }

    @Test fun stockRequiresExactAccessibleSystemComponentAndRejectsSelf() {
        val driver = FakeDriver()
        val actions = Actions(driver, ownPackage)
        for (invalid in listOf(
            null, stock.copy(system = false), stock.copy(accessible = false),
            stock.copy(component = "baran/Home"), stock.copy(component = "$STOCK_PACKAGE/Other")
        )) {
            driver.current = invalid
            assertFalse(actions.stockAvailable())
            assertEquals(Outcome.UNAVAILABLE, actions.dispatch(Target.Stock))
        }
        assertTrue(driver.started.isEmpty())
        driver.current = stock
        assertTrue(actions.stockAvailable())
        assertFalse(Target.Stock.accepts(stock, STOCK_PACKAGE))
        assertEquals(Outcome.DISPATCHED, actions.dispatch(Target.Stock))
        assertEquals(listOf(STOCK_ID), driver.started)
    }

    @Test fun launchReresolvesAndTreatsDisappearanceAndDenialAsFailures() {
        val driver = FakeDriver()
        val actions = Actions(driver, ownPackage)
        val target = Target.App("example/Main")
        driver.current = Candidate("example/Other", system = false, accessible = true)
        assertEquals(Outcome.UNAVAILABLE, actions.dispatch(target))
        driver.current = Candidate(target.component, system = false, accessible = true)
        assertEquals(Outcome.UNAVAILABLE, actions.dispatch(Target.Settings))
        assertEquals(Outcome.DISPATCHED, actions.dispatch(target))
        driver.removed = true
        assertEquals(Outcome.UNAVAILABLE, actions.dispatch(target))
        driver.denied = true
        assertEquals(Outcome.DENIED, actions.dispatch(target))
        assertEquals(listOf(target.component), driver.started)
    }

    private class FakeDriver : ActionDriver {
        var current: Candidate? = null
        var denied: Boolean = false
        var removed: Boolean = false
        val started = mutableListOf<String>()

        override fun resolve(target: Target) = current

        override fun start(target: Target, component: String): Boolean {
            if (denied) throw SecurityException()
            if (removed) return false
            started.add(component)
            return true
        }
    }
}
