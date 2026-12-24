package com.almudier.mygarage.widget

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.almudier.mygarage.core.domain.maintenance.MonthSpend
import com.almudier.mygarage.core.domain.vehicle.RecordType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.YearMonth

class GarageWidgetRoomTest {
    private val smallest = DpSize(110.dp, 110.dp)
    private val small = DpSize(173.dp, 172.dp)
    private val medium = DpSize(358.dp, 172.dp)
    private val large = DpSize(358.dp, 364.dp)

    @Test
    fun `a short amount keeps its size`() {
        assertEquals(28f, fittingSize("2,187 JOD", 28f, 145.dp, fontScale = 1f), 0f)
    }

    @Test
    fun `a long amount shrinks until it fits`() {
        for (fontScale in listOf(1f, 1.3f, 2f)) {
            for (width in listOf(82.dp, 145.dp)) {
                val size = fittingSize("12,345,678.50 JOD", 28f, width, fontScale)
                assertTrue(size < 28f)
                assertTrue(textWidth("12,345,678.50 JOD", size, fontScale) <= width + 0.1.dp)
            }
        }
    }

    @Test
    fun `a long car name shrinks only as far as it can be read`() {
        val name = "Land Cruiser Prado VX-R Limited"
        assertEquals(12f, nameSize(name, 145.dp, fontScale = 1f), 0f)
        assertEquals(6f, nameSize(name, 145.dp, fontScale = 2f), 0f)
        assertEquals(15f, nameSize("330e M Sport", 145.dp, fontScale = 1f), 0f)
    }

    @Test
    fun `text that is too high shrinks`() {
        val size = fittingSize("0 JOD", 28f, 200.dp, fontScale = 1f, height = 20.dp)
        assertTrue(lineHeight(size, 1f) <= 20.1.dp)
    }

    @Test
    fun `texts of one group get the size of the longest`() {
        assertEquals(
            fittingSize("Annual inspection", 14f, 80.dp, 1f),
            fittingSize(listOf("Engine oil", "Annual inspection"), 14f, 80.dp, 1f),
            0f,
        )
    }

    @Test
    fun `layout follows the size`() {
        assertEquals(WidgetLayout.SMALL, widgetLayout(small, 1f))
        assertEquals(WidgetLayout.SMALL, widgetLayout(DpSize(173.dp, 364.dp), 1f))
        assertEquals(WidgetLayout.MEDIUM, widgetLayout(medium, 1f))
        assertEquals(WidgetLayout.MEDIUM, widgetLayout(DpSize(230.dp, 299.dp), 1f))
        assertEquals(WidgetLayout.LARGE, widgetLayout(DpSize(230.dp, 300.dp), 1f))
        assertEquals(WidgetLayout.LARGE, widgetLayout(DpSize(230.dp, 300.dp), 1.3f))
        assertEquals(WidgetLayout.LARGE, widgetLayout(large, 1f))
    }

    @Test
    fun `two rows on a phone with tall cells are medium with three services`() {
        val size = DpSize(373.dp, 244.dp)
        assertEquals(WidgetLayout.MEDIUM, widgetLayout(size, 1f))
        assertEquals(3, mediumRoom(size, 1f).services)
    }

    @Test
    fun `large becomes medium when the font leaves no room for a service`() {
        assertEquals(WidgetLayout.MEDIUM, widgetLayout(DpSize(230.dp, 300.dp), 2f))
    }

    @Test
    fun `small shows everything at the size of the mockup`() {
        val room = smallRoom(small, 1f)
        assertTrue(room.showName && room.showLabel)
        assertEquals(48.dp, room.stripHeight)
    }

    @Test
    fun `small leaves out the label before the name`() {
        val heights = (110..200).map { smallRoom(DpSize(173.dp, it.dp), 1f) }
        assertTrue(heights.none { it.showLabel && !it.showName })
        assertTrue(heights.any { it.showName && !it.showLabel })
    }

    @Test
    fun `the smallest widget keeps the total and the strip`() {
        for (fontScale in listOf(1f, 1.3f, 2f)) {
            val room = smallRoom(smallest, fontScale)
            assertFalse(room.showName || room.showLabel)
            assertTrue(room.totalHeight >= 20.dp)
            assertTrue(room.totalHeight + room.stripHeight + 28.dp <= 110.1.dp)
        }
    }

    @Test
    fun `small never takes more height than it has`() {
        everySize { size, fontScale ->
            val room = smallRoom(size, fontScale)
            var used = room.stripHeight + 28.dp + minOf(lineHeight(28f, fontScale), room.totalHeight)
            if (room.showName) used += lineHeight(15f, fontScale)
            if (room.showLabel) used += lineHeight(14f, fontScale)
            assertTrue("$size $fontScale", used <= size.height + 0.1.dp && room.totalHeight > 15.dp)
        }
    }

    @Test
    fun `medium shows everything at the size of the mockup`() {
        val room = mediumRoom(medium, 1f)
        assertTrue(room.showLabel && room.showMonth)
        assertEquals(3, room.services)
    }

    @Test
    fun `medium leaves out the label before this month`() {
        val rooms = (110..200).map { mediumRoom(DpSize(300.dp, it.dp), 1f) }
        assertTrue(rooms.none { it.showLabel && !it.showMonth })
        assertTrue(rooms.any { it.showMonth && !it.showLabel })
        assertFalse(rooms.first().showMonth)
        assertEquals(1, rooms.first().services)
    }

    @Test
    fun `medium never takes more height than it has`() {
        everySize { size, fontScale ->
            val room = mediumRoom(size, fontScale)
            var used = 44.dp + lineHeight(15f, fontScale) + minOf(lineHeight(27f, fontScale), room.totalHeight)
            if (room.showLabel) used += lineHeight(14f, fontScale)
            if (room.showMonth) used += lineHeight(14f, fontScale)
            assertTrue("$size $fontScale", used <= size.height + 0.1.dp && room.totalHeight > 15.dp)
            assertTrue("$size $fontScale", lineHeight(14f, fontScale) * 2 * room.services <= size.height - 20.dp)
        }
    }

    @Test
    fun `large shows the tiles and four services at the size of the mockup`() {
        assertEquals(LargeRoom(134.dp, showTiles = true, services = 4), largeRoom(large, 1f, tilesFit = true))
        assertEquals(5, largeRoom(DpSize(358.dp, 450.dp), 1f, tilesFit = true).services)
    }

    @Test
    fun `large leaves out services before the tiles`() {
        val rooms = (230..400).map { largeRoom(DpSize(358.dp, it.dp), 1f, tilesFit = true) }
        assertFalse(rooms.first().showTiles)
        assertEquals(1, rooms.first { it.showTiles }.services)
        assertTrue(rooms.all { it.services >= 1 })
    }

    @Test
    fun `tiles stay away when their prices can't be read`() {
        val prices = listOf("50 JOD", "2,115 JOD", "22 JOD")
        assertEquals(14f, tileTextSize(prices, 338.dp, 1f)!!, 0.5f)
        assertNotNull(tileTextSize(prices, 338.dp, 1.3f))
        assertNull(tileTextSize(prices, 210.dp, 1f))
        assertNull(tileTextSize(listOf("0 JOD", "1,234,567.50 JOD", "0 JOD"), 280.dp, 1f))
    }

    @Test
    fun `words wrap and a word that is too long never fits`() {
        assertEquals(1, lineCount("Tap to open MyGarage", 14f, 200.dp, 1f))
        assertEquals(2, lineCount("Tap to open MyGarage and pick one", 14f, 160.dp, 1f))
        assertEquals(Int.MAX_VALUE, lineCount("Tap to open MyGarage", 14f, 30.dp, 1f))
    }

    @Test
    fun `messages show the icon at the sizes of the mockup and drop it in the smallest`() {
        val title = "Couldn’t load your car"
        val hint = "Tap to open MyGarage and pick one"
        assertEquals(MessageRoom(true, 1f), messageRoom(medium, 1f, title, hint, iconBeside = true))
        assertEquals(MessageRoom(true, 1f), messageRoom(small, 1f, "No car picked", hint, iconBeside = false))
        for (fontScale in listOf(1f, 1.3f)) {
            val room = messageRoom(smallest, fontScale, title, hint, iconBeside = false)
            assertFalse(room.showIcon)
            assertTrue(room.textScale > 0.3f)
        }
    }

    @Test
    fun `bars are in proportion to the highest month`() {
        val month = MonthSpend(YearMonth.of(2026, 9), mapOf(RecordType.UPGRADE to 500.0))
        assertEquals(28f, barHeights(month, 1000.0, 56.dp).getValue(RecordType.UPGRADE).value, 0.01f)
        assertTrue(barHeights(month.copy(byType = RecordType.entries.associateWith { 0.0 }), 1000.0, 56.dp).isEmpty())
    }

    @Test
    fun `small parts stay visible and the bar stays in the chart`() {
        val month = MonthSpend(YearMonth.of(2026, 9), mapOf(RecordType.MAINTENANCE to 1.0, RecordType.UPGRADE to 5000.0, RecordType.DETAILING to 1.0))
        val heights = barHeights(month, 5002.0, 56.dp)
        assertEquals(4.dp, heights.getValue(RecordType.MAINTENANCE))
        assertEquals(52f, heights.values.sumOf { it.value.toDouble() }.toFloat(), 0.01f)
        val lower = barHeights(month, 10_004.0, 56.dp)
        assertEquals(24f, lower.values.sumOf { it.value.toDouble() }.toFloat(), 0.01f)
    }

    private fun everySize(check: (DpSize, Float) -> Unit) {
        for (height in 110..400 step 5) for (fontScale in listOf(0.85f, 1f, 1.15f, 1.3f, 1.5f, 2f)) {
            check(DpSize(230.dp, height.dp), fontScale)
        }
    }

    private fun minOf(a: Dp, b: Dp): Dp = if (a < b) a else b
}
