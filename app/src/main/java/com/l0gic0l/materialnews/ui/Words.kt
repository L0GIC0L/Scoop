package com.l0gic0l.materialnews.ui

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** How long ago [at] was, in as few letters as will do. */
fun ago(at: Long, now: Long, zone: ZoneId = ZoneId.systemDefault()): String {
    val minutes = (now - at).coerceAtLeast(0) / 60
    return when {
        minutes < 1 -> "now"
        minutes < 60 -> "$minutes min"
        minutes < 24 * 60 -> "${minutes / 60} h"
        minutes < 48 * 60 -> "Yesterday"
        else -> Instant.ofEpochSecond(at).atZone(zone).format(DateTimeFormatter.ofPattern("MMM d", Locale.US))
    }
}

fun greeting(hour: Int): String = when (hour) { in 5..11 -> "Good morning"; in 12..17 -> "Good afternoon"; else -> "Good evening" }

fun day(now: Long, zone: ZoneId = ZoneId.systemDefault()): String = Instant.ofEpochSecond(now).atZone(zone).format(DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.US))

/** A [day] before [today], both counted from 1970. */
fun dayBefore(day: Long, today: Long): String = if (day == today - 1) "Yesterday" else java.time.LocalDate.ofEpochDay(day).format(DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.US))

fun clockWords(minutes: Int, h24: Boolean): String =
    java.time.LocalTime.of(minutes / 60 % 24, minutes % 60).format(DateTimeFormatter.ofPattern(if (h24) "HH:mm" else "h:mm a", Locale.US))
