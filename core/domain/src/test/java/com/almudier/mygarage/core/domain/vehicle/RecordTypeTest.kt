package com.almudier.mygarage.core.domain.vehicle

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RecordTypeTest {
    @Test
    fun `stored texts stay the same between versions`() {
        assertEquals(listOf("Maintenance", "Upgrade", "Detailing"), RecordType.entries.map { it.storedValue })
    }

    @Test
    fun `every type is read back from its stored text`() {
        assertEquals(RecordType.MAINTENANCE, RecordType.fromStored("Maintenance"))
        assertEquals(RecordType.UPGRADE, RecordType.fromStored("Upgrade"))
        assertEquals(RecordType.DETAILING, RecordType.fromStored("Detailing"))
    }

    @Test
    fun `upper and lower case don't matter when reading`() {
        assertEquals(RecordType.MAINTENANCE, RecordType.fromStored("MAINTENANCE"))
        assertEquals(RecordType.UPGRADE, RecordType.fromStored("upgrade"))
        assertEquals(RecordType.DETAILING, RecordType.fromStored("detailING"))
    }

    @Test
    fun `an unknown or missing text is no type`() {
        assertNull(RecordType.fromStored("Repair"))
        assertNull(RecordType.fromStored(""))
        assertNull(RecordType.fromStored(null))
    }
}
