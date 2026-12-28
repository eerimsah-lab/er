package com.example.study

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import java.util.UUID
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class StudyViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = StudyRepository(application)
    private val soundPlayer = StudySoundPlayer()
    private val _uiState = MutableStateFlow(repository.load())
    val uiState: StateFlow<StudyUiState> = _uiState.asStateFlow()
    private var timerJob: Job? = null

    fun navigateTo(page: StudyPage) {
        update({ it.copy(page = page) }, persist = false)
    }

    fun selectTask(taskId: String) {
        update({ it.copy(selectedTaskId = taskId) })
    }

    fun selectDuration(minutes: Int) {
        if (minutes !in DURATION_OPTIONS) return
        update {
            if (it.isRunning || it.isBreak) {
                it
            } else {
                it.copy(focusMinutes = minutes, remainingSeconds = minutes * 60)
            }
        }
    }

    fun toggleTimer() {
        val current = _uiState.value
        if (current.isRunning) {
            timerJob?.cancel()
            update({ it.copy(isRunning = false) }, persist = false)
            return
        }

        update({ state ->
            val base = if (state.remainingSeconds <= 0) {
                state.copy(remainingSeconds = state.sessionSeconds)
            } else {
                state
            }
            base.copy(isRunning = true)
        }, persist = false)

        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000)
                val snapshot = _uiState.value
                if (!snapshot.isRunning) break
                if (snapshot.remainingSeconds <= 1) {
                    completeSession()
                } else {
                    update({ it.copy(remainingSeconds = it.remainingSeconds - 1) }, persist = false)
                }
            }
        }
    }

    fun resetTimer() {
        timerJob?.cancel()
        update {
            it.copy(
                isRunning = false,
                remainingSeconds = if (it.isBreak) BREAK_SECONDS else it.focusMinutes * 60,
            )
        }
    }

    fun startBreak() {
        timerJob?.cancel()
        update {
            it.copy(
                page = StudyPage.FOCUS,
                isRunning = false,
                isBreak = true,
                remainingSeconds = BREAK_SECONDS,
            )
        }
    }

    fun exitBreak() {
        timerJob?.cancel()
        update {
            it.copy(
                isRunning = false,
                isBreak = false,
                remainingSeconds = it.focusMinutes * 60,
            )
        }
    }

    fun dismissReward() {
        update {
            it.copy(
                showReward = false,
                isRunning = false,
                isBreak = false,
                remainingSeconds = it.focusMinutes * 60,
            )
        }
    }

    fun addTask(title: String, subject: String) {
        val cleanTitle = title.trim()
        if (cleanTitle.isBlank()) return
        val task = StudyTask(
            id = UUID.randomUUID().toString(),
            title = cleanTitle,
            subject = subject.ifBlank { "Genel" },
        )
        update { state ->
            state.copy(
                tasks = state.tasks + task,
                selectedTaskId = task.id,
            )
        }
    }

    fun toggleTask(taskId: String) {
        val target = _uiState.value.tasks.firstOrNull { it.id == taskId } ?: return
        val becomingDone = !target.done
        update { state ->
            state.copy(
                tasks = state.tasks.map { task ->
                    if (task.id == taskId) task.copy(done = !task.done) else task
                },
                stats = if (becomingDone) {
                    state.stats.copy(completedTasks = state.stats.completedTasks + 1)
                } else {
                    state.stats
                },
            )
        }
    }

    fun deleteTask(taskId: String) {
        update { state ->
            val tasks = state.tasks.filterNot { it.id == taskId }
            state.copy(
                tasks = tasks,
                selectedTaskId = if (state.selectedTaskId == taskId) tasks.firstOrNull()?.id else state.selectedTaskId,
            )
        }
    }

    fun setSoundEnabled(enabled: Boolean) {
        update { it.copy(soundEnabled = enabled) }
    }

    fun setFunMessagesEnabled(enabled: Boolean) {
        update { it.copy(funMessagesEnabled = enabled) }
    }

    private fun completeSession() {
        val current = _uiState.value
        soundPlayer.play(current.soundEnabled)
        if (current.isBreak) {
            update { state ->
                state.copy(
                    isRunning = false,
                    isBreak = false,
                    remainingSeconds = 0,
                    stats = state.stats.recordBreak(),
                    showReward = true,
                    rewardTitle = "Mola kahramanı!",
                    lastRewardXp = 0,
                    lastRewardCoins = 2,
                )
            }
        } else {
            val minutes = current.focusMinutes
            val earnedXp = minutes * 2
            val earnedCoins = (minutes / 5).coerceAtLeast(1)
            update { state ->
                state.copy(
                    isRunning = false,
                    remainingSeconds = 0,
                    stats = state.stats.recordFocusSession(
                        minutes = minutes,
                        todayKey = studyDayKey(0),
                        yesterdayKey = studyDayKey(1),
                    ),
                    showReward = true,
                    rewardTitle = "Odak rekoru kırdın!",
                    lastRewardXp = earnedXp,
                    lastRewardCoins = earnedCoins,
                )
            }
        }
    }

    private fun update(transform: (StudyUiState) -> StudyUiState) {
        update(transform, persist = true)
    }

    private fun update(transform: (StudyUiState) -> StudyUiState, persist: Boolean) {
        val next = transform(_uiState.value)
        _uiState.value = next
        if (persist) repository.save(next)
    }

    override fun onCleared() {
        timerJob?.cancel()
        super.onCleared()
    }

    private companion object {
        val DURATION_OPTIONS = listOf(15, 25, 45, 60)
    }
}
