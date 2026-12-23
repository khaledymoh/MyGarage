package com.almudier.mygarage.core.presentation.shared

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.almudier.mygarage.core.presentation.motion.rememberCountUp
import com.almudier.mygarage.core.presentation.motion.rememberPlayOnce
import com.almudier.mygarage.core.presentation.preview.GarageThemeWrapper
import com.almudier.mygarage.core.presentation.preview.ThemePreviews
import com.almudier.mygarage.core.presentation.theme.GarageDesignTheme
import java.text.NumberFormat

/** The user's currency code, provided at the app root from settings. */
val LocalCurrency = staticCompositionLocalOf { "JOD" }

/** Grouped number, decimals only when the value isn't whole (max 2): 1,480 · 12.5. */
fun formatAmount(value: Double): String = formatAmount(value, decimals = if (value % 1.0 == 0.0) 0 else 2)

private fun formatAmount(value: Double, decimals: Int): String {
    val format = NumberFormat.getNumberInstance().apply {
        maximumFractionDigits = decimals
        minimumFractionDigits = 0
    }
    return format.format(value)
}

/** "35 JOD" as plain text, for captions and sentences. */
fun formatMoney(value: Double, currency: String): String = "${formatAmount(value)} $currency"

enum class AmountSize {
    /** The big total of a screen. */
    Hero,

    /** The value of a stat tile. */
    Large,

    /** Amounts in rows. */
    Medium,

    /** Amounts next to secondary text. */
    Small,
}

/**
 * Money with its currency, in one style: "2,187 JOD".
 *
 * @param animated count up to [value] the first time it is shown and move to a new value when it
 * changes. Only for the main total of a screen. TalkBack always reads the final value.
 */
@Composable
fun Amount(
    value: Double,
    modifier: Modifier = Modifier,
    size: AmountSize = AmountSize.Medium,
    currency: String = LocalCurrency.current,
    color: Color = Color.Unspecified,
    animated: Boolean = false,
) {
    val typography = GarageDesignTheme.typography
    val style = when (size) {
        AmountSize.Hero -> typography.numberHero
        AmountSize.Large -> typography.number
        AmountSize.Medium -> typography.label
        AmountSize.Small -> typography.caption.copy(fontWeight = FontWeight.Medium, color = GarageDesignTheme.colors.text)
    }.let { if (color.isSpecified) it.copy(color = color) else it }

    if (animated) {
        CountingAmount(value, currency, style, modifier)
    } else {
        Text(formatMoney(value, currency), modifier, style = style)
    }
}

@Composable
private fun CountingAmount(value: Double, currency: String, style: TextStyle, modifier: Modifier) {
    val shown by rememberCountUp(value, play = rememberPlayOnce())
    val finalText = formatMoney(value, currency)
    val decimals = if (value % 1.0 == 0.0) 0 else 2
    Text(
        if (shown == value) finalText else "${formatAmount(shown, decimals)} $currency",
        modifier.clearAndSetSemantics { text = AnnotatedString(finalText) },
        style = style,
    )
}

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun AmountPreview() {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Amount(2187.0, size = AmountSize.Hero, animated = true)
        Amount(1093.5, size = AmountSize.Large)
        Amount(35.0)
        Amount(0.0, size = AmountSize.Small)
    }
}
