package com.example.study

import android.content.Context
import androidx.core.content.edit
import org.json.JSONArray
import org.json.JSONObject

class StudyRepository(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    fun load(): StudyUiState {
        val tasks = if (preferences.contains(KEY_TASKS)) readTasks() else defaultStudyTasks
        val savedSelectedId = preferences.getString(KEY_SELECTED_TASK, null)
        val selectedTaskId = if (tasks.any { it.id == savedSelectedId }) savedSelectedId else tasks.firstOrNull()?.id
        return StudyUiState(
            tasks = tasks,
            selectedTaskId = selectedTaskId,
            stats = readStats(),
            soundEnabled = preferences.getBoolean(KEY_SOUND, true),
            funMessagesEnabled = preferences.getBoolean(KEY_FUN_MESSAGES, true),
        )
    }

    fun save(state: StudyUiState) {
        preferences.edit {
            putString(KEY_TASKS, writeTasks(state.tasks))
            putString(KEY_SELECTED_TASK, state.selectedTaskId)
            putInt(KEY_TOTAL_MINUTES, state.stats.totalMinutes)
            putInt(KEY_TOTAL_SESSIONS, state.stats.totalSessions)
            putInt(KEY_COMPLETED_TASKS, state.stats.completedTasks)
            putInt(KEY_XP, state.stats.xp)
            putInt(KEY_COINS, state.stats.coins)
            putInt(KEY_STREAK, state.stats.streak)
            putString(KEY_LAST_STUDY_DAY, state.stats.lastStudyDay)
            putString(KEY_DAILY_MINUTES, writeDailyMinutes(state.stats.dailyMinutes))
            putBoolean(KEY_SOUND, state.soundEnabled)
            putBoolean(KEY_FUN_MESSAGES, state.funMessagesEnabled)
        }
    }

    private fun readTasks(): List<StudyTask> = runCatching {
        val array = JSONArray(preferences.getString(KEY_TASKS, "[]") ?: "[]")
        (0 until array.length()).mapNotNull { index ->
            val item = array.optJSONObject(index) ?: return@mapNotNull null
            val id = item.optString("id")
            val title = item.optString("title")
            if (id.isBlank() || title.isBlank()) {
                null
            } else {
                StudyTask(
                    id = id,
                    title = title,
                    subject = item.optString("subject", "Genel"),
                    done = item.optBoolean("done", false),
                )
            }
        }
    }.getOrDefault(defaultStudyTasks)

    private fun writeTasks(tasks: List<StudyTask>): String = JSONArray().apply {
        tasks.forEach { task ->
            put(
                JSONObject()
                    .put("id", task.id)
                    .put("title", task.title)
                    .put("subject", task.subject)
                    .put("done", task.done),
            )
        }
    }.toString()

    private fun readStats(): StudyStats {
        val dailyMinutes = runCatching {
            val obj = JSONObject(preferences.getString(KEY_DAILY_MINUTES, "{}") ?: "{}")
            val result = mutableMapOf<String, Int>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                result[key] = obj.optInt(key, 0)
            }
            result
        }.getOrDefault(emptyMap<String, Int>())
        return StudyStats(
            totalMinutes = preferences.getInt(KEY_TOTAL_MINUTES, 0),
            totalSessions = preferences.getInt(KEY_TOTAL_SESSIONS, 0),
            completedTasks = preferences.getInt(KEY_COMPLETED_TASKS, 0),
            xp = preferences.getInt(KEY_XP, 0),
            coins = preferences.getInt(KEY_COINS, 0),
            streak = preferences.getInt(KEY_STREAK, 0),
            lastStudyDay = preferences.getString(KEY_LAST_STUDY_DAY, null),
            dailyMinutes = dailyMinutes,
        )
    }

    private fun writeDailyMinutes(minutes: Map<String, Int>): String = JSONObject().apply {
        minutes.forEach { (key, value) -> put(key, value) }
    }.toString()

    private companion object {
        const val PREFERENCES_NAME = "kaymak_study_preferences"
        const val KEY_TASKS = "tasks"
        const val KEY_SELECTED_TASK = "selected_task"
        const val KEY_TOTAL_MINUTES = "total_minutes"
        const val KEY_TOTAL_SESSIONS = "total_sessions"
        const val KEY_COMPLETED_TASKS = "completed_tasks"
        const val KEY_XP = "xp"
        const val KEY_COINS = "coins"
        const val KEY_STREAK = "streak"
        const val KEY_LAST_STUDY_DAY = "last_study_day"
        const val KEY_DAILY_MINUTES = "daily_minutes"
        const val KEY_SOUND = "sound"
        const val KEY_FUN_MESSAGES = "fun_messages"
    }
}
