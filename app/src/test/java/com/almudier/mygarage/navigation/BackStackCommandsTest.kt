package com.almudier.mygarage.navigation

import androidx.navigation3.runtime.NavKey
import com.almudier.mygarage.core.presentation.navigation.NavigationCommand
import com.almudier.mygarage.garage.api.GarageRoute
import com.almudier.mygarage.maintenance.api.MaintenanceDetailRoute
import com.almudier.mygarage.maintenance.api.MaintenanceFormRoute
import com.almudier.mygarage.vehicle.api.CarHomeRoute
import org.junit.Assert.assertEquals
import org.junit.Test

class BackStackCommandsTest {

    private val home = CarHomeRoute("car")
    private val record = MaintenanceDetailRoute("car", "record")
    private val form = MaintenanceFormRoute("car", "record")

    @Test
    fun `opening the screen that is already on top adds nothing`() {
        assertEquals(listOf(home, record), after(NavigationCommand.Navigate(record), home, record))
    }

    @Test
    fun `back closes the screen that asked`() {
        assertEquals(listOf(home, record), after(NavigationCommand.Back(from = MaintenanceFormRoute::class), home, record, form))
    }

    @Test
    fun `back never closes the first screen`() {
        assertEquals(listOf(home), after(NavigationCommand.Back(from = CarHomeRoute::class), home))
    }

    @Test
    fun `back from a screen that was already left closes nothing`() {
        assertEquals(listOf(home, record), after(NavigationCommand.Back(from = MaintenanceFormRoute::class), home, record))
    }

    @Test
    fun `replacing everything leaves nothing to go back to`() {
        assertEquals(listOf(GarageRoute), after(NavigationCommand.ReplaceAll(GarageRoute), home, record))
    }

    private fun after(command: NavigationCommand, vararg stack: NavKey): List<NavKey> =
        stack.toMutableList().apply { follow(command) }
}
