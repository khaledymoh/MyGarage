package com.almudier.mygarage.core.domain.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class AppearanceModeTest {

    @Test
    fun `every mode survives being stored`() {
        AppearanceMode.entries.forEach { mode ->
            assertEquals(mode, AppearanceMode.fromStored(mode.storedValue))
        }
    }

    @Test
    fun `stored values stay the same between versions`() {
        assertEquals(listOf("system", "light", "dark"), AppearanceMode.entries.map { it.storedValue })
    }

    @Test
    fun `nothing stored means same as phone`() {
        assertEquals(AppearanceMode.System, AppearanceMode.fromStored(null))
    }

    @Test
    fun `an unknown stored value means same as phone`() {
        assertEquals(AppearanceMode.System, AppearanceMode.fromStored("sepia"))
        assertEquals(AppearanceMode.System, AppearanceMode.fromStored(""))
    }
}
