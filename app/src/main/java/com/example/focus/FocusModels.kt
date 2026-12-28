package com.example.focus

import java.util.Calendar

enum class FocusMode(val label: String, val durationSeconds: Int) {
    FOCUS("Odak", 25 * 60),
    SHORT_BREAK("Kısa mola", 5 * 60),
    LONG_BREAK("Uzun mola", 15 * 60),
}

fun formatFocusTime(totalSeconds: Int): String {
    val safeSeconds = totalSeconds.coerceAtLeast(0)
    val minutes = safeSeconds / 60
    val seconds = safeSeconds % 60
    return "%02d:%02d".format(minutes, seconds)
}

fun nextBreakMode(completedFocusSessions: Int): FocusMode {
    return if (completedFocusSessions > 0 && completedFocusSessions % 4 == 0) {
        FocusMode.LONG_BREAK
    } else {
        FocusMode.SHORT_BREAK
    }
}

fun isSameDay(timeMillis: Long, nowMillis: Long): Boolean {
    val time = Calendar.getInstance().apply { timeInMillis = timeMillis }
    val now = Calendar.getInstance().apply { timeInMillis = nowMillis }
    return time.get(Calendar.ERA) == now.get(Calendar.ERA) &&
        time.get(Calendar.YEAR) == now.get(Calendar.YEAR) &&
        time.get(Calendar.DAY_OF_YEAR) == now.get(Calendar.DAY_OF_YEAR)
}
