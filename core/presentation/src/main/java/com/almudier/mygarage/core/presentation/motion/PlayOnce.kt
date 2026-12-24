package com.almudier.mygarage.core.presentation.motion

import android.animation.ValueAnimator
import android.content.Context
import android.os.Build
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode

/**
 * True only while the caller is on screen for the first time, so an entrance animation does not
 * play again on scroll, tab switch or rotation. The answer is stable for as long as the caller
 * stays in the composition. A new [key] (for example another car) counts as a new first time.
 *
 * It is false when the phone has animations turned off, and in previews: both show the end state
 * from the first frame.
 */
@Composable
fun rememberPlayOnce(key: Any? = Unit): Boolean {
    val animated = rememberAnimationsEnabled()
    var played by rememberSaveable(key) { mutableStateOf(false) }
    val play = remember(key) { animated && !played }

    LaunchedEffect(key) { played = true }

    return play
}

@Composable
private fun rememberAnimationsEnabled(): Boolean {
    val context = LocalContext.current
    val inPreview = LocalInspectionMode.current

    return remember(context, inPreview) { !inPreview && animationsEnabled(context) }
}

private fun animationsEnabled(context: Context): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        ValueAnimator.areAnimatorsEnabled()
    } else {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f
    }
