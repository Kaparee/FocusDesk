package com.example.focusdesk.ui.components

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun formatMMSS(totalSeconds: Long): String {
    val safe = totalSeconds.coerceAtLeast(0L)
    val mins = safe / 60L
    val secs = safe % 60L
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}

fun formatTimeHHMM(millis: Long): String {
    return SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(millis))
}

fun formatShortDate(millis: Long): String {
    return SimpleDateFormat("dd.MM", Locale.getDefault()).format(Date(millis))
}

fun formatFullDate(millis: Long): String {
    return SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(Date(millis))
}

fun pluralizePl(count: Int, one: String, few: String, many: String): String {
    val abs = kotlin.math.abs(count)
    val mod10 = abs % 10
    val mod100 = abs % 100
    val form = when {
        abs == 1 -> one
        mod10 in 2..4 && mod100 !in 12..14 -> few
        else -> many
    }
    return "$count $form"
}
