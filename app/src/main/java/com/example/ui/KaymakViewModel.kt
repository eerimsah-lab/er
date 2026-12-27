package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ChapterProgressEntity
import com.example.data.GameRepository
import com.example.data.GameSettingsEntity
import com.example.data.UnlockedLoreEntity
import com.example.game.AudioEngine
import com.example.game.GameEngine
import com.example.game.GameOutcome
import com.example.game.HudState
import com.example.game.StoryCatalog
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

enum class AppScreen {
    MAIN_MENU,
    CAMPAIGN,
    BRIEFING,
    PLAYING,
    CHAPTER_COMPLETE,
    GAME_OVER,
    CODEX,
    SETTINGS,
}

data class UiState(
    val screen: AppScreen = AppScreen.MAIN_MENU,
    val selectedChapterIndex: Int = 0,
    val paused: Boolean = false,
    val progress: List<ChapterProgressEntity> = emptyList(),
    val settings: GameSettingsEntity = GameSettingsEntity(),
    val unlockedLoreIds: Set<String> = emptySet(),
    val hud: HudState = HudState(),
    val lastStars: Int = 0,
    val lastIsArena: Boolean = false,
)

class KaymakViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = GameRepository(application)
    val audio = AudioEngine()
    val engine = GameEngine(application, audio)

    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private var outcomeHandled = false

    init {
        viewModelScope.launch {
            repo.ensureDefaults()
        }
        viewModelScope.launch {
            repo.progressFlow.collectLatest { list ->
                _uiState.value = _uiState.value.copy(progress = list)
            }
        }
        viewModelScope.launch {
            repo.settingsFlow.collectLatest { s ->
                val active = s ?: GameSettingsEntity()
                applySettingsToEngine(active)
                _uiState.value = _uiState.value.copy(settings = active)
            }
        }
        viewModelScope.launch {
            repo.loreFlow.collectLatest { list: List<UnlockedLoreEntity> ->
                _uiState.value = _uiState.value.copy(unlockedLoreIds = list.map { it.loreId }.toSet())
            }
        }
        // Poll engine HudState snapshot smoothly while playing
        viewModelScope.launch {
            while (true) {
                delay(40)
                val state = _uiState.value
                if (state.screen == AppScreen.PLAYING) {
                    val hud = engine.hudState
                    if (hud.discoveredLoreId != null && hud.discoveredLoreId !in state.unlockedLoreIds) {
                        repo.unlockLore(hud.discoveredLoreId)
                    }
                    if (!outcomeHandled && hud.outcome == GameOutcome.VICTORY) {
                        outcomeHandled = true
                        onChapterVictory(hud)
                    } else if (!outcomeHandled && hud.outcome == GameOutcome.DEFEAT) {
                        outcomeHandled = true
                        if (hud.isArena) {
                            repo.recordArenaResult(hud.score, hud.currentWave)
                        }
                        audio.stopAmbient()
                        _uiState.value = state.copy(
                            hud = hud,
                            screen = AppScreen.GAME_OVER,
                            lastIsArena = hud.isArena,
                        )
                    } else {
                        _uiState.value = state.copy(hud = hud)
                    }
                }
            }
        }
    }

    private fun applySettingsToEngine(s: GameSettingsEntity) {
        engine.lookSensitivity = s.lookSensitivity
        engine.invertY = s.invertY
        engine.aimAssist = s.aimAssist
        engine.autoFire = s.autoFire
        engine.vibrationEnabled = s.vibrationEnabled
        audio.masterVolume = s.masterVolume
        audio.ambientEnabled = s.ambientEnabled
        audio.updateAmbientVolume()
    }

    fun navigateTo(screen: AppScreen) {
        if (screen != AppScreen.PLAYING) {
            engine.paused = true
            audio.stopAmbient()
        }
        _uiState.value = _uiState.value.copy(screen = screen, paused = false)
    }

    fun selectChapterForBriefing(index: Int) {
        _uiState.value = _uiState.value.copy(
            selectedChapterIndex = index.coerceIn(0, StoryCatalog.chapters.lastIndex),
            screen = AppScreen.BRIEFING,
        )
    }

    fun continueCampaign() {
        val next = _uiState.value.progress
            .filter { it.unlocked }
            .sortedBy { it.chapterIndex }
            .let { unlocked ->
                unlocked.firstOrNull { !it.completed }?.chapterIndex ?: unlocked.lastOrNull()?.chapterIndex ?: 0
            }
        selectChapterForBriefing(next)
    }

    fun startChapter(index: Int) {
        outcomeHandled = false
        engine.startMission(index, arena = false)
        audio.startAmbient()
        _uiState.value = _uiState.value.copy(
            selectedChapterIndex = index,
            screen = AppScreen.PLAYING,
            paused = false,
            lastIsArena = false,
            hud = engine.hudState,
        )
    }

    fun startArena() {
        outcomeHandled = false
        engine.startMission(7, arena = true)
        audio.startAmbient()
        _uiState.value = _uiState.value.copy(
            screen = AppScreen.PLAYING,
            paused = false,
            lastIsArena = true,
            hud = engine.hudState,
        )
    }

    fun togglePause() {
        val next = !_uiState.value.paused
        engine.paused = next
        _uiState.value = _uiState.value.copy(paused = next)
    }

    fun restartCurrentMission() {
        if (_uiState.value.lastIsArena) startArena()
        else startChapter(_uiState.value.selectedChapterIndex)
    }

    fun nextChapter() {
        val nextIdx = (_uiState.value.selectedChapterIndex + 1).coerceAtMost(StoryCatalog.chapters.lastIndex)
        selectChapterForBriefing(nextIdx)
    }

    fun updateSettings(transform: (GameSettingsEntity) -> GameSettingsEntity) {
        val updated = transform(_uiState.value.settings)
        applySettingsToEngine(updated)
        _uiState.value = _uiState.value.copy(settings = updated)
        viewModelScope.launch {
            repo.saveSettings(updated)
        }
    }

    fun resetProgress() {
        viewModelScope.launch {
            repo.resetCampaign()
        }
    }

    private fun onChapterVictory(hud: HudState) {
        val accuracy = if (hud.shotsFired > 0) hud.shotsHit.toFloat() / hud.shotsFired else 0f
        val stars = when {
            accuracy >= 0.55f && hud.headshots >= 3 -> 3
            accuracy >= 0.35f || hud.headshots >= 1 -> 2
            else -> 1
        }
        viewModelScope.launch {
            repo.recordChapterVictory(
                chapterIndex = hud.chapterIndex,
                score = hud.score,
                timeSeconds = hud.elapsedSeconds,
                headshots = hud.headshots,
                stars = stars,
            )
            // Always unlock chapter lore upon completion as reward
            repo.unlockLore(StoryCatalog.chapters[hud.chapterIndex].loreId)
        }
        audio.stopAmbient()
        _uiState.value = _uiState.value.copy(
            hud = hud,
            screen = AppScreen.CHAPTER_COMPLETE,
            lastStars = stars,
        )
    }

    override fun onCleared() {
        super.onCleared()
        audio.release()
    }
}
