package com.almudier.mygarage.core.presentation.components.input

import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import com.almudier.mygarage.core.presentation.motion.shakeOnAttempt

/**
 * The missing fields of a form, how to mark them and how to reach each of them. [F] names the
 * form's fields. Create it with [rememberFieldMarks], put [placeOf] on the row of a field and
 * [marks] on the field itself.
 */
@Stable
class FieldMarks<F : Any> internal constructor() {
    internal var missing by mutableStateOf(emptyList<F>())
    internal var showMissing by mutableStateOf(false)
    internal var refusedSaves by mutableIntStateOf(0)
    private val places = HashMap<F, FieldPlace>()

    /** The field is missing and the user has tried to save. */
    fun isMarked(field: F): Boolean = showMissing && field in missing

    internal fun place(field: F): FieldPlace = places.getOrPut(field, ::FieldPlace)
}

internal class FieldPlace {
    val view = BringIntoViewRequester()
    val focus = FocusRequester()
    var size = Size.Zero
}

/**
 * @param missing what stops the form from being saved, in screen order. It is only marked when [showMissing] is set.
 * @param refusedSaves how often saving was refused. When it grows, the missing fields shake and the
 * first one is scrolled into view and focused.
 * @param canType false for a field that opens a sheet: there is nothing to type into, so it gets no focus.
 */
@Composable
fun <F : Any> rememberFieldMarks(
    missing: List<F>,
    showMissing: Boolean,
    refusedSaves: Int,
    canType: (F) -> Boolean = { true },
): FieldMarks<F> {
    val marks = remember { FieldMarks<F>() }
    marks.missing = missing
    marks.showMissing = showMissing
    marks.refusedSaves = refusedSaves

    RevealFirstMissing(marks, canType)
    return marks
}

/** For the row of [field], so it can be scrolled into view. */
fun <F : Any> Modifier.placeOf(marks: FieldMarks<F>, field: F): Modifier {
    val place = marks.place(field)
    return bringIntoViewRequester(place.view).onSizeChanged { place.size = it.toSize() }
}

/** For [field] itself: focus, and the shake when saving is refused because of it. */
@Composable
fun <F : Any> Modifier.marks(marks: FieldMarks<F>, field: F): Modifier =
    focusRequester(marks.place(field).focus).shakeOnAttempt(marks.refusedSaves, invalid = field in marks.missing)

@Composable
private fun <F : Any> RevealFirstMissing(marks: FieldMarks<F>, canType: (F) -> Boolean) {
    val haptics = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    // The message opens under the field while the page scrolls, so leave room for it.
    val room = with(LocalDensity.current) { 56.dp.toPx() }

    LaunchedEffect(marks.refusedSaves) {
        val first = marks.missing.firstOrNull()
        if (marks.refusedSaves == 0 || first == null) return@LaunchedEffect
        haptics.performHapticFeedback(HapticFeedbackType.Reject)
        val place = marks.place(first)
        if (canType(first)) place.focus.requestFocus() else focusManager.clearFocus()
        val row = place.size.toRect()
        place.view.bringIntoView(Rect(row.left, row.top - room / 2, row.right, row.bottom + room))
    }
}
