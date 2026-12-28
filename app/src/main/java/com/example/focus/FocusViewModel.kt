package com.example.focus

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

data class FocusUiState(
    val tasks: List<FocusTaskEntity> = emptyList(),
    val sessions: List<FocusSessionEntity> = emptyList(),
    val selectedTaskId: Long? = null,
    val mode: FocusMode = FocusMode.FOCUS,
    val remainingSeconds: Int = FocusMode.FOCUS.durationSeconds,
    val running: Boolean = false,
    val todayFocusSeconds: Int = 0,
    val todayFocusSessions: Int = 0,
    val completedTasks: Int = 0,
) {
    val totalSeconds: Int
        get() = mode.durationSeconds

    val selectedTask: FocusTaskEntity?
        get() = tasks.firstOrNull { it.id == selectedTaskId }

    val progress: Float
        get() = if (totalSeconds == 0) 0f else 1f - remainingSeconds.toFloat() / totalSeconds
}

class FocusViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = FocusRepository(application)
    private val _uiState = MutableStateFlow(FocusUiState())
    val uiState: StateFlow<FocusUiState> = _uiState.asStateFlow()
    private var timerJob: Job? = null

    init {
        viewModelScope.launch {
            repository.tasks.collectLatest { tasks ->
                val current = _uiState.value
                val selectedTaskId = current.selectedTaskId?.takeIf { id -> tasks.any { it.id == id } }
                    ?: tasks.firstOrNull { !it.completed }?.id
                _uiState.value = current.copy(
                    tasks = tasks,
                    selectedTaskId = selectedTaskId,
                    completedTasks = tasks.count { it.completed },
                )
            }
        }
        viewModelScope.launch {
            repository.sessions.collectLatest { sessions ->
                val now = System.currentTimeMillis()
                val today = sessions.filter { isSameDay(it.completedAt, now) }
                _uiState.value = _uiState.value.copy(
                    sessions = sessions,
                    todayFocusSeconds = today
                        .filter { it.mode == FocusMode.FOCUS.name }
                        .sumOf { it.durationSeconds },
                    todayFocusSessions = today.count { it.mode == FocusMode.FOCUS.name },
                )
            }
        }
    }

    fun selectTask(id: Long) {
        _uiState.value = _uiState.value.copy(selectedTaskId = id)
    }

    fun addTask(title: String) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        viewModelScope.launch {
            val id = repository.addTask(cleanTitle)
            _uiState.value = _uiState.value.copy(selectedTaskId = id)
        }
    }

    fun toggleTask(task: FocusTaskEntity) {
        viewModelScope.launch {
            repository.setTaskCompleted(task.id, !task.completed)
        }
    }

    fun deleteTask(id: Long) {
        viewModelScope.launch { repository.deleteTask(id) }
    }

    fun clearCompletedTasks() {
        viewModelScope.launch { repository.deleteCompletedTasks() }
    }

    fun selectMode(mode: FocusMode) {
        timerJob?.cancel()
        timerJob = null
        _uiState.value = _uiState.value.copy(
            mode = mode,
            remainingSeconds = mode.durationSeconds,
            running = false,
        )
    }

    fun resetTimer() {
        timerJob?.cancel()
        timerJob = null
        _uiState.value = _uiState.value.copy(
            remainingSeconds = _uiState.value.totalSeconds,
            running = false,
        )
    }

    fun startPause() {
        val state = _uiState.value
        if (state.running) {
            pauseTimer()
            return
        }
        if (state.remainingSeconds <= 0) {
            _uiState.value = state.copy(remainingSeconds = state.totalSeconds)
        }
        _uiState.value = _uiState.value.copy(running = true)
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000)
                tick()
            }
        }
    }

    fun skipSession() {
        val nextMode = if (_uiState.value.mode == FocusMode.FOCUS) {
            FocusMode.SHORT_BREAK
        } else {
            FocusMode.FOCUS
        }
        selectMode(nextMode)
    }

    private fun pauseTimer() {
        timerJob?.cancel()
        timerJob = null
        _uiState.value = _uiState.value.copy(running = false)
    }

    private fun tick() {
        val state = _uiState.value
        if (!state.running) return
        if (state.remainingSeconds <= 1) {
            completeCurrentSession()
        } else {
            _uiState.value = state.copy(remainingSeconds = state.remainingSeconds - 1)
        }
    }

    private fun completeCurrentSession() {
        timerJob?.cancel()
        timerJob = null
        val state = _uiState.value
        val now = System.currentTimeMillis()
        if (state.mode == FocusMode.FOCUS) {
            val task = state.selectedTask
            viewModelScope.launch {
                repository.addSession(
                    FocusSessionEntity(
                        taskId = task?.id,
                        taskTitle = task?.title ?: "Serbest odak",
                        mode = FocusMode.FOCUS.name,
                        startedAt = now - state.totalSeconds * 1000L,
                        completedAt = now,
                        durationSeconds = state.totalSeconds,
                    )
                )
            }
            val nextMode = nextBreakMode(state.todayFocusSessions + 1)
            _uiState.value = state.copy(
                mode = nextMode,
                remainingSeconds = nextMode.durationSeconds,
                running = false,
            )
        } else {
            _uiState.value = state.copy(
                mode = FocusMode.FOCUS,
                remainingSeconds = FocusMode.FOCUS.durationSeconds,
                running = false,
            )
        }
    }

    override fun onCleared() {
        timerJob?.cancel()
        super.onCleared()
    }
}
