package com.almudier.mygarage.core.presentation.shared

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.LayoutModifier
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.almudier.mygarage.core.presentation.motion.rememberCountUp
import com.almudier.mygarage.core.presentation.motion.rememberPlayOnce
import com.almudier.mygarage.core.presentation.preview.GarageThemeWrapper
import com.almudier.mygarage.core.presentation.preview.ThemePreviews
import com.almudier.mygarage.core.presentation.theme.GarageDesignTheme
import java.text.NumberFormat
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/** The user's currency code, provided at the app root from settings. */
val LocalCurrency = staticCompositionLocalOf { "JOD" }

/**
 * Money with its currency, in one style: "2,187 JOD".
 *
 * @param animated count up to [value] the first time it is shown and move to a new value when it
 * changes. For totals, not for the rows of a list. TalkBack always reads the final value. An animated
 * amount stays on one line and shrinks when it would not fit.
 */
@Composable
fun Amount(
    value: Double,
    modifier: Modifier = Modifier,
    size: AmountSize = AmountSize.MEDIUM,
    currency: String = LocalCurrency.current,
    color: Color = Color.Unspecified,
    animated: Boolean = false,
) {
    val typography = GarageDesignTheme.typography
    val style = when (size) {
        AmountSize.HERO -> typography.numberHero
        AmountSize.HEADING -> typography.h1
        AmountSize.TITLE -> typography.display
        AmountSize.LARGE -> typography.number
        AmountSize.MEDIUM -> typography.label
        AmountSize.SMALL -> typography.caption.copy(fontWeight = FontWeight.Medium, color = GarageDesignTheme.colors.text)
    }.let { if (color.isSpecified) it.copy(color = color) else it }

    if (animated) {
        CountingAmount(value, currency, style, modifier)
    } else {
        Text(formatMoney(value, currency), modifier, style = style)
    }
}

/** Grouped number, decimals only when the value isn't whole (max 2): 1,480 · 12.5. */
fun formatAmount(value: Double): String = formatAmount(value, decimals = decimalsOf(value))

/** How many decimals [value] is shown with. */
private fun decimalsOf(value: Double): Int {
    val cents = (value * 100).roundToLong()
    return when {
        cents % 100 == 0L -> 0
        cents % 10 == 0L -> 1
        else -> 2
    }
}

private fun formatAmount(value: Double, decimals: Int): String {
    val format = NumberFormat.getNumberInstance().apply {
        maximumFractionDigits = decimals
        minimumFractionDigits = decimals
    }
    return format.format(value)
}

/** "35 JOD" as plain text, for captions and sentences. */
fun formatMoney(value: Double, currency: String): String = "${formatAmount(value)} $currency"

enum class AmountSize {
    /** The big total of a screen. */
    HERO,

    /** The total of a single record. */
    HEADING,

    /** The total at the top of a card. */
    TITLE,

    /** The value of a stat tile. */
    LARGE,

    /** Amounts in rows. */
    MEDIUM,

    /** Amounts next to secondary text. */
    SMALL,
}

@Composable
private fun CountingAmount(value: Double, currency: String, style: TextStyle, modifier: Modifier) {
    val shown by rememberCountUp(value, play = rememberPlayOnce())
    val finalText = formatMoney(value, currency)
    val decimals = remember(value) { decimalsOf(value) }
    val measurer = rememberTextMeasurer()

    Text(
        if (shown == value) finalText else "${formatAmount(shown, decimals)} $currency",
        modifier
            .clearAndSetSemantics { text = AnnotatedString(finalText) }
            .shrinkToFit { measurer.measure(finalText, style, maxLines = 1, softWrap = false).size.width },
        style = style,
        maxLines = 1,
        softWrap = false,
    )
}

/**
 * Scales the content down when it is wider than the space it has. [fullWidth] is the width of the
 * final text: using it from the start keeps the size steady while the digits count.
 */
private fun Modifier.shrinkToFit(fullWidth: () -> Int): Modifier = this then ShrinkToFit(fullWidth)

private class ShrinkToFit(private val fullWidth: () -> Int) : LayoutModifier {
    override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
        val content = measurable.measure(Constraints())
        val scale = scaleFor(content.width, constraints.maxWidth)
        return layout((content.width * scale).roundToInt(), (content.height * scale).roundToInt()) {
            content.placeWithLayer(0, 0) {
                scaleX = scale
                scaleY = scale
                transformOrigin = TransformOrigin(0f, 0f)
            }
        }
    }

    // By default Compose runs measure() with a stand-in content 32767 px wide to answer these two. That scales the
    // height down to almost nothing, and a parent sized with IntrinsicSize leaves no room for the amount.
    override fun IntrinsicMeasureScope.minIntrinsicHeight(measurable: IntrinsicMeasurable, width: Int): Int =
        scaledHeight(measurable, measurable.minIntrinsicHeight(Constraints.Infinity), width)

    override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurable: IntrinsicMeasurable, width: Int): Int =
        scaledHeight(measurable, measurable.maxIntrinsicHeight(Constraints.Infinity), width)

    private fun scaledHeight(measurable: IntrinsicMeasurable, height: Int, width: Int): Int =
        (height * scaleFor(measurable.maxIntrinsicWidth(Constraints.Infinity), width)).roundToInt()

    private fun scaleFor(contentWidth: Int, maxWidth: Int): Float {
        val widest = maxOf(fullWidth(), contentWidth)
        return if (maxWidth != Constraints.Infinity && widest > maxWidth) maxWidth / widest.toFloat() else 1f
    }
}

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun AmountPreview() {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Amount(2187.0, size = AmountSize.HERO, animated = true)
        Amount(1093.5, size = AmountSize.LARGE)
        Amount(35.0)
        Amount(0.0, size = AmountSize.SMALL)
    }
}
