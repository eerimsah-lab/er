package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.focus.FocusApp
import com.example.focus.FocusViewModel
import com.example.focus.RitimTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RitimTheme {
                val viewModel: FocusViewModel = viewModel()
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                FocusApp(
                    state = state,
                    onAddTask = { viewModel.addTask(it) },
                    onToggleTask = { viewModel.toggleTask(it) },
                    onDeleteTask = { viewModel.deleteTask(it) },
                    onSelectTask = { viewModel.selectTask(it) },
                    onClearCompletedTasks = { viewModel.clearCompletedTasks() },
                    onSelectMode = { viewModel.selectMode(it) },
                    onStartPause = { viewModel.startPause() },
                    onResetTimer = { viewModel.resetTimer() },
                    onSkipSession = { viewModel.skipSession() },
                )
            }
        }
    }
}
