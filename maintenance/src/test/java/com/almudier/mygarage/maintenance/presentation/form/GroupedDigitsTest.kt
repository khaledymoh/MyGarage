package com.almudier.mygarage.maintenance.presentation.form

import androidx.compose.ui.text.AnnotatedString
import com.almudier.mygarage.core.presentation.components.input.GroupedDigits
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.Locale

/** How the mileage field shows its digits, and where the cursor goes in them. */
class GroupedDigitsTest {
    private val phoneLocale = Locale.getDefault()

    @Before
    fun setUp() = Locale.setDefault(Locale.US)

    @After
    fun tearDown() = Locale.setDefault(phoneLocale)

    @Test
    fun `separates thousands`() {
        val shown = listOf("", "9", "980", "9800", "98000", "980000", "9800000").map { GroupedDigits.filter(AnnotatedString(it)).text.text }
        assertEquals(listOf("", "9", "980", "9,800", "98,000", "980,000", "9,800,000"), shown)
    }

    @Test
    fun `the cursor keeps its place between the digits`() {
        for (length in 0..10) {
            val shownDigits = GroupedDigits.filter(AnnotatedString("1".repeat(length)))
            val text = shownDigits.text
            val mapping = shownDigits.offsetMapping
            assertEquals(0, mapping.originalToTransformed(0))
            assertEquals(text.length, mapping.originalToTransformed(length))
            for (offset in 0..length) {
                val shown = mapping.originalToTransformed(offset)
                assertEquals(offset, text.text.take(shown).count(Char::isDigit))
                assertEquals(offset, mapping.transformedToOriginal(shown))
            }
            for (offset in 0..text.length) assertTrue(mapping.transformedToOriginal(offset) in 0..length)
        }
    }
}
