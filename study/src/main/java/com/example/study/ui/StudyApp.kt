package com.example.study.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.study.StudyPage
import com.example.study.StudyViewModel

@Composable
fun StudyApp(viewModel: StudyViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    BackHandler(enabled = state.page != StudyPage.HOME) {
        viewModel.navigateTo(StudyPage.HOME)
    }
    StudyTheme {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(StudyBackground)
                .safeDrawingPadding(),
        ) {
            val wide = maxWidth >= 760.dp
            if (wide) {
                Row(modifier = Modifier.fillMaxSize()) {
                    StudyNavigationRail(
                        selectedPage = state.page,
                        onSelect = viewModel::navigateTo,
                        modifier = Modifier.width(104.dp),
                    )
                    Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        StudyTopBar(state = state, modifier = Modifier.fillMaxWidth())
                        StudyPageContent(
                            state = state,
                            viewModel = viewModel,
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            contentPadding = 24.dp,
                            wide = true,
                        )
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    StudyTopBar(
                        state = state,
                        modifier = Modifier.fillMaxWidth(),
                        compact = true,
                    )
                    StudyPageContent(
                        state = state,
                        viewModel = viewModel,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = 16.dp,
                        wide = false,
                    )
                    StudyBottomNavigation(
                        selectedPage = state.page,
                        onSelect = viewModel::navigateTo,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            if (state.showReward) {
                StudyRewardDialog(state = state, onDismiss = viewModel::dismissReward)
            }
        }
    }
}
