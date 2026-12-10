package com.pass.hype.utils

/** "just now", "5 minutes ago", "yesterday", "3 weeks ago", … (replaces the timeago library). */
fun timeAgo(timeMillis: Long, now: Long = System.currentTimeMillis()): String {
    val seconds = (now - timeMillis).coerceAtLeast(0) / 1000
    val minutes = seconds / 60
    val hours = minutes / 60
    val days = hours / 24
    fun plural(n: Long, unit: String) = if (n == 1L) "1 $unit ago" else "$n ${unit}s ago"
    return when {
        seconds < 60 -> "just now"
        minutes < 60 -> plural(minutes, "minute")
        hours < 24 -> plural(hours, "hour")
        days == 1L -> "yesterday"
        days < 7 -> plural(days, "day")
        days < 30 -> plural(days / 7, "week")
        days < 365 -> plural(days / 30, "month")
        else -> plural(days / 365, "year")
    }
}
