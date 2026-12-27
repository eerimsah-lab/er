package com.example

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.game.KaymakGLView
import com.example.ui.AppScreen
import com.example.ui.BriefingScreen
import com.example.ui.CampaignScreen
import com.example.ui.ChapterResultScreen
import com.example.ui.CodexScreen
import com.example.ui.GameHudOverlay
import com.example.ui.KaymakViewModel
import com.example.ui.MainMenuScreen
import com.example.ui.SettingsScreen
import com.example.ui.theme.KaymakTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        // Immersive edge-to-edge game bars
        WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.statusBars())
        }

        setContent {
            KaymakTheme {
                val vm: KaymakViewModel = viewModel()
                val state by vm.uiState.collectAsStateWithLifecycle()

                // Secondary-screen BackHandler
                BackHandler(enabled = state.screen != AppScreen.MAIN_MENU) {
                    when (state.screen) {
                        AppScreen.PLAYING -> vm.togglePause()
                        AppScreen.BRIEFING -> vm.navigateTo(AppScreen.CAMPAIGN)
                        AppScreen.CAMPAIGN,
                        AppScreen.CODEX,
                        AppScreen.SETTINGS,
                        AppScreen.CHAPTER_COMPLETE,
                        AppScreen.GAME_OVER -> vm.navigateTo(AppScreen.MAIN_MENU)
                        AppScreen.MAIN_MENU -> Unit
                    }
                }

                when (state.screen) {
                    AppScreen.MAIN_MENU -> MainMenuScreen(
                        progress = state.progress,
                        settings = state.settings,
                        onContinue = { vm.continueCampaign() },
                        onOpenCampaign = { vm.navigateTo(AppScreen.CAMPAIGN) },
                        onStartArena = { vm.startArena() },
                        onOpenCodex = { vm.navigateTo(AppScreen.CODEX) },
                        onOpenSettings = { vm.navigateTo(AppScreen.SETTINGS) },
                    )

                    AppScreen.CAMPAIGN -> CampaignScreen(
                        progress = state.progress,
                        onSelectChapter = { idx -> vm.selectChapterForBriefing(idx) },
                        onBack = { vm.navigateTo(AppScreen.MAIN_MENU) },
                    )

                    AppScreen.BRIEFING -> BriefingScreen(
                        chapterIndex = state.selectedChapterIndex,
                        onStart = { vm.startChapter(state.selectedChapterIndex) },
                        onBack = { vm.navigateTo(AppScreen.CAMPAIGN) },
                    )

                    AppScreen.PLAYING -> {
                        val context = LocalContext.current
                        val lifecycleOwner = LocalLifecycleOwner.current
                        val glView = remember {
                            KaymakGLView(
                                context = context,
                                engine = vm.engine,
                                graphicsQuality = { state.settings.graphicsQuality },
                            )
                        }

                        DisposableEffect(lifecycleOwner, glView) {
                            val observer = LifecycleEventObserver { _, event ->
                                when (event) {
                                    Lifecycle.Event.ON_RESUME -> glView.onResume()
                                    Lifecycle.Event.ON_PAUSE -> glView.onPause()
                                    else -> Unit
                                }
                            }
                            lifecycleOwner.lifecycle.addObserver(observer)
                            onDispose {
                                lifecycleOwner.lifecycle.removeObserver(observer)
                                glView.queueEvent { glView.renderer.release() }
                            }
                        }

                        Box(modifier = Modifier.fillMaxSize()) {
                            AndroidView(
                                factory = { glView },
                                modifier = Modifier.fillMaxSize(),
                            )
                            GameHudOverlay(
                                hud = state.hud,
                                engine = vm.engine,
                                paused = state.paused,
                                sensitivity = state.settings.lookSensitivity,
                                onSensitivityChange = { v -> vm.updateSettings { it.copy(lookSensitivity = v) } },
                                onTogglePause = { vm.togglePause() },
                                onRestart = { vm.restartCurrentMission() },
                                onExitMenu = { vm.navigateTo(AppScreen.MAIN_MENU) },
                            )
                        }
                    }

                    AppScreen.CHAPTER_COMPLETE -> ChapterResultScreen(
                        victory = true,
                        hud = state.hud,
                        stars = state.lastStars,
                        isArena = state.lastIsArena,
                        onPrimaryAction = { vm.nextChapter() },
                        onRetry = { vm.restartCurrentMission() },
                        onMenu = { vm.navigateTo(AppScreen.MAIN_MENU) },
                    )

                    AppScreen.GAME_OVER -> ChapterResultScreen(
                        victory = false,
                        hud = state.hud,
                        stars = 0,
                        isArena = state.lastIsArena,
                        onPrimaryAction = { vm.restartCurrentMission() },
                        onRetry = { vm.restartCurrentMission() },
                        onMenu = { vm.navigateTo(AppScreen.MAIN_MENU) },
                    )

                    AppScreen.CODEX -> CodexScreen(
                        unlockedIds = state.unlockedLoreIds,
                        onBack = { vm.navigateTo(AppScreen.MAIN_MENU) },
                    )

                    AppScreen.SETTINGS -> SettingsScreen(
                        settings = state.settings,
                        onUpdate = { transform -> vm.updateSettings(transform) },
                        onReset = { vm.resetProgress() },
                        onBack = { vm.navigateTo(AppScreen.MAIN_MENU) },
                    )
                }
            }
        }
    }
}
