package com.almudier.mygarage.core.presentation.theme

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.almudier.mygarage.core.presentation.R

/** Figtree in the only three weights the design uses. Scripts it lacks fall back to the system font. */
val GARAGE_FONT = FontFamily(
    Font(R.font.figtree_regular, FontWeight.Normal),
    Font(R.font.figtree_medium, FontWeight.Medium),
    Font(R.font.figtree_semi_bold, FontWeight.SemiBold),
)
