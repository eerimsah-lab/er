package com.example.study

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

const val XP_PER_LEVEL = 250

enum class StudyPage(val label: String) {
    HOME("Ana"),
    FOCUS("Odak"),
    TASKS("Görevler"),
    REWARDS("Ödüller"),
    STATS("İlerleme"),
}

data class StudyTask(
    val id: String,
    val title: String,
    val subject: String,
    val done: Boolean = false,
)

data class StudyStats(
    val totalMinutes: Int = 0,
    val totalSessions: Int = 0,
    val completedTasks: Int = 0,
    val xp: Int = 0,
    val coins: Int = 0,
    val streak: Int = 0,
    val lastStudyDay: String? = null,
    val dailyMinutes: Map<String, Int> = emptyMap(),
) {
    val level: Int get() = xp / XP_PER_LEVEL + 1
    val levelProgress: Float get() = (xp % XP_PER_LEVEL).toFloat() / XP_PER_LEVEL
}

data class StudyUiState(
    val page: StudyPage = StudyPage.HOME,
    val tasks: List<StudyTask> = defaultStudyTasks,
    val selectedTaskId: String? = defaultStudyTasks.first().id,
    val focusMinutes: Int = 25,
    val remainingSeconds: Int = 25 * 60,
    val isRunning: Boolean = false,
    val isBreak: Boolean = false,
    val stats: StudyStats = StudyStats(),
    val showReward: Boolean = false,
    val rewardTitle: String = "",
    val lastRewardXp: Int = 0,
    val lastRewardCoins: Int = 0,
    val soundEnabled: Boolean = true,
    val funMessagesEnabled: Boolean = true,
) {
    val selectedTask: StudyTask? get() = tasks.firstOrNull { it.id == selectedTaskId }
    val sessionSeconds: Int get() = if (isBreak) BREAK_SECONDS else focusMinutes * 60
    val timerProgress: Float get() {
        if (sessionSeconds <= 0) return 0f
        return (1f - remainingSeconds.toFloat() / sessionSeconds).coerceIn(0f, 1f)
    }
}

data class StudyDay(
    val key: String,
    val label: String,
    val minutes: Int,
)

const val BREAK_SECONDS = 5 * 60

val defaultStudyTasks = listOf(
    StudyTask("math-warmup", "20 soru çöz", "Matematik"),
    StudyTask("english-words", "Kelime kartlarını tekrar et", "İngilizce"),
    StudyTask("science-notes", "Deney notlarını düzenle", "Fen"),
)

fun formatTimer(seconds: Int): String {
    val safeSeconds = seconds.coerceAtLeast(0)
    return String.format(Locale.US, "%02d:%02d", safeSeconds / 60, safeSeconds % 60)
}

fun studyDayKey(daysAgo: Int = 0): String {
    val calendar = Calendar.getInstance()
    calendar.add(Calendar.DAY_OF_YEAR, -daysAgo)
    return SimpleDateFormat("yyyyMMdd", Locale.US).format(calendar.time)
}

fun StudyStats.recordFocusSession(minutes: Int, todayKey: String, yesterdayKey: String): StudyStats {
    val safeMinutes = minutes.coerceAtLeast(0)
    val nextStreak = when (lastStudyDay) {
        todayKey -> streak.coerceAtLeast(1)
        yesterdayKey -> streak + 1
        else -> 1
    }
    return copy(
        totalMinutes = totalMinutes + safeMinutes,
        totalSessions = totalSessions + 1,
        xp = xp + safeMinutes * 2,
        coins = coins + (safeMinutes / 5).coerceAtLeast(1),
        streak = nextStreak,
        lastStudyDay = todayKey,
        dailyMinutes = dailyMinutes + (todayKey to ((dailyMinutes[todayKey] ?: 0) + safeMinutes)),
    )
}

fun StudyStats.recordBreak(): StudyStats = copy(coins = coins + 2)

fun studyWeek(stats: StudyStats): List<StudyDay> {
    val labels = listOf("Paz", "Pzt", "Sal", "Çar", "Per", "Cum", "Cmt")
    return (6 downTo 0).map { daysAgo ->
        val calendar = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -daysAgo) }
        val key = SimpleDateFormat("yyyyMMdd", Locale.US).format(calendar.time)
        StudyDay(
            key = key,
            label = labels[calendar.get(Calendar.DAY_OF_WEEK) - 1],
            minutes = stats.dailyMinutes[key] ?: 0,
        )
    }
}
