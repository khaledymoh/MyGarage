package com.almudier.mygarage.core.presentation.text

import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val DISPLAY_DATE_FORMATTER = DateTimeFormatter.ofPattern("dd MMM yyyy")

fun formatNumber(value: Int): String = NumberFormat.getIntegerInstance().format(value)

/** Formats a stored ISO date (yyyy-MM-dd) for display; falls back to the raw value if it can't be parsed. */
fun formatDate(isoDate: String): String =
    runCatching { LocalDate.parse(isoDate).format(DISPLAY_DATE_FORMATTER) }.getOrDefault(isoDate)
