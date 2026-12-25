package com.almudier.mygarage.navigation

import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.NavigationEventDispatcher
import androidx.navigationevent.NavigationEventHandler
import androidx.navigationevent.NavigationEventInfo
import com.almudier.mygarage.maintenance.api.MaintenanceDetailRoute
import com.almudier.mygarage.vehicle.api.CarHomeRoute
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EarlyBackTest {
    private val home = CarHomeRoute("car")
    private val record = MaintenanceDetailRoute("car", "record")
    private val shell = Any()

    private var leftTheApp = 0
    private val back = DirectNavigationEventInput()
    private val phone = NavigationEventDispatcher { leftTheApp++ }.also { it.addInput(back) }
    private val earlyBack = EarlyBack(passOn = back::backCompleted).also(phone::addHandler)

    @Test
    fun `back before the shell is ready goes to the shell once it is`() {
        earlyBack.screenIs(home)

        back.backCompleted()
        assertEquals(0, leftTheApp)
        val tabs = Tabs().also(phone::addHandler)
        earlyBack.shellIsReady(shell, home)

        assertEquals(1, tabs.backs)
        assertEquals(0, leftTheApp)
    }

    @Test
    fun `back before the shell is ready leaves the app when the shell doesn't want it`() {
        earlyBack.screenIs(home)

        back.backCompleted()
        earlyBack.shellIsReady(shell, home)

        assertEquals(1, leftTheApp)
    }

    @Test
    fun `only one back is held`() {
        earlyBack.screenIs(home)

        repeat(3) { back.backCompleted() }
        earlyBack.shellIsReady(shell, home)

        assertEquals(1, leftTheApp)
    }

    @Test
    fun `a held back is passed on once`() {
        earlyBack.screenIs(home)

        back.backCompleted()
        repeat(2) { earlyBack.shellIsReady(shell, home) }

        assertEquals(1, leftTheApp)
    }

    @Test
    fun `a held back is forgotten when another screen opens first`() {
        earlyBack.screenIs(home)

        back.backCompleted()
        earlyBack.screenIs(record)
        earlyBack.screenIs(home)
        earlyBack.shellIsReady(shell, home)

        assertEquals(0, leftTheApp)
    }

    @Test
    fun `android gets back while the shell is ready or another screen is open`() {
        earlyBack.screenIs(home)
        assertTrue(earlyBack.isBackEnabled)

        earlyBack.shellIsReady(shell, home)
        assertFalse(earlyBack.isBackEnabled)

        earlyBack.screenIs(record)
        earlyBack.shellLeaves(shell)
        assertFalse(earlyBack.isBackEnabled)
    }

    @Test
    fun `it holds again from the moment the shell has left`() {
        earlyBack.screenIs(home)
        earlyBack.shellIsReady(shell, home)

        earlyBack.shellLeaves(shell)

        assertTrue(earlyBack.isBackEnabled)
    }

    @Test
    fun `an old shell that leaves late doesn't count for the new one`() {
        val newShell = Any()
        earlyBack.screenIs(home)
        earlyBack.shellIsReady(shell, home)
        earlyBack.shellIsReady(newShell, home)

        earlyBack.shellLeaves(shell)

        assertFalse(earlyBack.isBackEnabled)
    }
}

private class Tabs : NavigationEventHandler<NavigationEventInfo>(NavigationEventInfo.None, isBackEnabled = true) {
    var backs = 0

    override fun onBackCompleted() {
        backs++
    }
}
