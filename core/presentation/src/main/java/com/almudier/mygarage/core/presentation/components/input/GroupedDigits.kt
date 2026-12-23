package com.almudier.mygarage.core.presentation.components.input

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import java.text.DecimalFormatSymbols

private const val GROUP = 3

/** Shows a whole number with separators ("98,000") in a field whose value is only digits ("98000"). */
object GroupedDigits : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val digits = text.text
        val separator = DecimalFormatSymbols.getInstance().groupingSeparator
        val grouped = buildString {
            digits.forEachIndexed { index, digit ->
                if (index > 0 && (digits.length - index) % GROUP == 0) append(separator)
                append(digit)
            }
        }
        return TransformedText(AnnotatedString(grouped), Mapping(digits.length))
    }

    private class Mapping(private val length: Int) : OffsetMapping {
        /** Separators left of the digit at [offset]. */
        private fun separatorsBefore(offset: Int): Int =
            if (offset == 0) 0 else (length - 1) / GROUP - (length - offset) / GROUP

        override fun originalToTransformed(offset: Int): Int = offset + separatorsBefore(offset)

        override fun transformedToOriginal(offset: Int): Int = (0..length).last { originalToTransformed(it) <= offset }
    }
}
