package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ChapterProgressEntity
import com.example.data.GameSettingsEntity
import com.example.game.HudState
import com.example.game.StoryCatalog
import com.example.ui.theme.AcidCyan
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.KaymakAmber
import com.example.ui.theme.KaymakBronzeSurface
import com.example.ui.theme.KaymakGold
import com.example.ui.theme.KaymakGoldBright
import com.example.ui.theme.KaymakIvory
import com.example.ui.theme.KaymakMutedText
import com.example.ui.theme.KaymakObsidian
import com.example.ui.theme.SafeEmerald

@Composable
private fun HeroDrawableImage(
    resId: Int,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    val preview = if (LocalInspectionMode.current) painterResource(resId) else null
    AsyncImage(
        model = resId,
        contentDescription = contentDescription,
        placeholder = preview,
        error = preview,
        contentScale = ContentScale.Crop,
        modifier = modifier,
    )
}

@Composable
fun MainMenuScreen(
    progress: List<ChapterProgressEntity>,
    settings: GameSettingsEntity,
    onContinue: () -> Unit,
    onOpenCampaign: () -> Unit,
    onStartArena: () -> Unit,
    onOpenCodex: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val completedCount = progress.count { it.completed }
    Box(modifier = Modifier.fillMaxSize().background(KaymakObsidian)) {
        // Full-bleed atmospheric generated hero artwork
        HeroDrawableImage(
            resId = R.drawable.img_menu_hero_1798408534244,
            contentDescription = "Kaymak Kalesi",
            modifier = Modifier.fillMaxSize(),
        )
        // Rich dark cinema gradient scrim
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to KaymakObsidian.copy(alpha = 0.45f),
                        0.45f to KaymakObsidian.copy(alpha = 0.58f),
                        1.0f to KaymakObsidian.copy(alpha = 0.96f),
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 20.dp)
                .widthIn(max = 560.dp)
                .align(Alignment.Center),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top bar: crest pill + Settings icon
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    color = KaymakObsidian.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, KaymakGold.copy(alpha = 0.45f)),
                ) {
                    Text(
                        text = stringResource(R.string.menu_duration_badge),
                        style = MaterialTheme.typography.labelMedium,
                        color = KaymakGoldBright,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .background(KaymakObsidian.copy(alpha = 0.72f), CircleShape)
                        .border(1.dp, KaymakGold.copy(alpha = 0.35f), CircleShape)
                        .testTag("settings_button"),
                ) {
                    Icon(Icons.Filled.Settings, contentDescription = "Ayarlar", tint = KaymakIvory)
                }
            }

            // Bottom dramatic title + primary actions
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.app_subtitle),
                    style = MaterialTheme.typography.labelLarge,
                    color = KaymakGold,
                    letterSpacing = 4.sp,
                )
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.displayLarge,
                    color = KaymakIvory,
                )
                Text(
                    text = if (completedCount > 0) "İlerleme: $completedCount / 8 Bölüm Tamamlandı" else "Kaymak gibi akıcı mekanikler • 8 Bölümlük 3D FPS Destanı",
                    style = MaterialTheme.typography.bodyMedium,
                    color = KaymakMutedText,
                )
                Spacer(Modifier.height(22.dp))

                Button(
                    onClick = onContinue,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("continue_button"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = KaymakGold, contentColor = KaymakObsidian),
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (completedCount > 0) stringResource(R.string.menu_continue) else "HİKÂYEYE BAŞLA",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onOpenCampaign,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("campaign_button"),
                        border = BorderStroke(1.dp, KaymakGold.copy(alpha = 0.55f)),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Icon(Icons.Filled.Map, contentDescription = null, tint = KaymakGoldBright, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.menu_campaign), style = MaterialTheme.typography.labelLarge, color = KaymakIvory)
                    }
                    OutlinedButton(
                        onClick = onStartArena,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("arena_button"),
                        border = BorderStroke(1.dp, AcidCyan.copy(alpha = 0.55f)),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Icon(Icons.Filled.Whatshot, contentDescription = null, tint = AcidCyan, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.menu_arena), style = MaterialTheme.typography.labelLarge, color = KaymakIvory)
                    }
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = onOpenCodex,
                        modifier = Modifier.height(48.dp).testTag("codex_button"),
                        border = BorderStroke(1.dp, KaymakIvory.copy(alpha = 0.25f)),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Icon(Icons.Filled.Book, contentDescription = null, tint = KaymakGold, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.menu_codex), style = MaterialTheme.typography.labelLarge, color = KaymakIvory)
                    }
                    if (settings.arenaBestWave > 0) {
                        Text(
                            text = "Arena Rekor: Dalga ${settings.arenaBestWave} • ${settings.arenaBestScore} P",
                            style = MaterialTheme.typography.labelMedium,
                            color = AcidCyan,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CampaignScreen(
    progress: List<ChapterProgressEntity>,
    onSelectChapter: (Int) -> Unit,
    onBack: () -> Unit,
) {
    val progressMap = progress.associateBy { it.chapterIndex }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(KaymakObsidian)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        ScreenHeader(title = "ALTIN SIZINTI • 120 DK", onBack = onBack)
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(StoryCatalog.chapters) { ch ->
                val p = progressMap[ch.index]
                val unlocked = ch.index == 0 || p?.unlocked == true
                val completed = p?.completed == true
                Card(
                    colors = CardDefaults.cardColors(containerColor = if (unlocked) KaymakBronzeSurface else KaymakObsidian),
                    border = BorderStroke(
                        1.dp,
                        when {
                            completed -> SafeEmerald.copy(alpha = 0.6f)
                            unlocked -> KaymakGold.copy(alpha = 0.45f)
                            else -> KaymakIvory.copy(alpha = 0.12f)
                        },
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = unlocked) { onSelectChapter(ch.index) }
                        .testTag("chapter_card_${ch.index}"),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .width(92.dp)
                                .aspectRatio(16f / 10f)
                                .clip(RoundedCornerShape(8.dp)),
                        ) {
                            HeroDrawableImage(
                                resId = ch.artResId,
                                contentDescription = ch.title,
                                modifier = Modifier.fillMaxSize(),
                            )
                            if (!unlocked) {
                                Box(
                                    modifier = Modifier.fillMaxSize().background(KaymakObsidian.copy(alpha = 0.72f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Filled.Lock, contentDescription = "Kilitli", tint = KaymakMutedText)
                                }
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "BÖLÜM ${ch.romanNumeral}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = KaymakGold,
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "${ch.estimatedMinutes} dk",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = KaymakMutedText,
                                )
                                if (completed) {
                                    Spacer(Modifier.width(6.dp))
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = SafeEmerald, modifier = Modifier.size(14.dp))
                                }
                            }
                            Text(
                                text = ch.title,
                                style = MaterialTheme.typography.titleLarge,
                                color = if (unlocked) KaymakIvory else KaymakMutedText,
                            )
                            Text(
                                text = ch.location,
                                style = MaterialTheme.typography.bodyMedium,
                                color = KaymakMutedText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if ((p?.stars ?: 0) > 0) {
                                Row(modifier = Modifier.padding(top = 4.dp)) {
                                    repeat(3) { sIdx ->
                                        Icon(
                                            Icons.Filled.Star,
                                            contentDescription = null,
                                            tint = if (sIdx < (p?.stars ?: 0)) KaymakGoldBright else KaymakIvory.copy(alpha = 0.16f),
                                            modifier = Modifier.size(15.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BriefingScreen(
    chapterIndex: Int,
    onStart: () -> Unit,
    onBack: () -> Unit,
) {
    val ch = StoryCatalog.chapters.getOrElse(chapterIndex) { StoryCatalog.chapters[0] }
    Box(modifier = Modifier.fillMaxSize().background(KaymakObsidian)) {
        HeroDrawableImage(
            resId = ch.artResId,
            contentDescription = ch.title,
            modifier = Modifier.fillMaxWidth().aspectRatio(16f / 10f).align(Alignment.TopCenter),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to KaymakObsidian.copy(alpha = 0.25f),
                        0.38f to KaymakObsidian.copy(alpha = 0.94f),
                        1.0f to KaymakObsidian,
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(20.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.background(KaymakObsidian.copy(alpha = 0.72f), CircleShape),
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri", tint = KaymakIvory)
            }

            Column {
                Text(
                    text = "BÖLÜM ${ch.romanNumeral} • ${ch.estimatedMinutes} DK HİKÂYE",
                    style = MaterialTheme.typography.labelLarge,
                    color = KaymakGold,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = ch.title,
                    style = MaterialTheme.typography.displayMedium,
                    color = KaymakIvory,
                )
                Text(
                    text = ch.location,
                    style = MaterialTheme.typography.titleMedium,
                    color = KaymakAmber,
                )
                Spacer(Modifier.height(16.dp))
                Surface(
                    color = KaymakBronzeSurface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, KaymakGold.copy(alpha = 0.35f)),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = ch.briefing,
                            style = MaterialTheme.typography.bodyLarge,
                            color = KaymakIvory,
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "BİRİNCİL HEDEF: ${ch.objectiveTitle.uppercase()}",
                            style = MaterialTheme.typography.labelLarge,
                            color = KaymakGoldBright,
                        )
                    }
                }
                Spacer(Modifier.height(22.dp))
                Button(
                    onClick = onStart,
                    modifier = Modifier.fillMaxWidth().height(54.dp).testTag("start_mission_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = KaymakGold, contentColor = KaymakObsidian),
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.menu_start_mission), style = MaterialTheme.typography.titleLarge)
                }
            }
        }
    }
}

@Composable
fun ChapterResultScreen(
    victory: Boolean,
    hud: HudState,
    stars: Int,
    isArena: Boolean,
    onPrimaryAction: () -> Unit,
    onRetry: () -> Unit,
    onMenu: () -> Unit,
) {
    val accuracy = if (hud.shotsFired > 0) (hud.shotsHit * 100 / hud.shotsFired) else 0
    val mins = hud.elapsedSeconds / 60
    val secs = hud.elapsedSeconds % 60
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(KaymakObsidian)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            color = KaymakBronzeSurface,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.5.dp, if (victory) KaymakGold else AlertCrimson),
            modifier = Modifier.padding(24.dp).widthIn(max = 420.dp).fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = if (victory) stringResource(R.string.status_chapter_complete) else stringResource(R.string.status_game_over),
                    style = MaterialTheme.typography.headlineLarge,
                    color = if (victory) KaymakGoldBright else AlertCrimson,
                )
                if (victory) {
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        repeat(3) { i ->
                            Icon(
                                Icons.Filled.Star,
                                contentDescription = null,
                                tint = if (i < stars) KaymakGoldBright else KaymakIvory.copy(alpha = 0.16f),
                                modifier = Modifier.size(34.dp),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
                ResultStatRow("Puan", "${hud.score}")
                ResultStatRow("Kafa Vuruşu", "${hud.headshots}")
                ResultStatRow("İsabet", "%$accuracy")
                ResultStatRow("Süre", String.format("%02d:%02d", mins, secs))
                if (isArena) ResultStatRow("Ulaşılan Dalga", "${hud.currentWave}")
                Spacer(Modifier.height(20.dp))
                if (victory && hud.chapterIndex < StoryCatalog.chapters.lastIndex) {
                    Button(
                        onClick = onPrimaryAction,
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = KaymakGold, contentColor = KaymakObsidian),
                    ) {
                        Text(stringResource(R.string.menu_next_chapter), style = MaterialTheme.typography.labelLarge)
                    }
                    Spacer(Modifier.height(8.dp))
                }
                OutlinedButton(onClick = onRetry, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, tint = KaymakIvory)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.menu_restart), style = MaterialTheme.typography.labelLarge, color = KaymakIvory)
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = onMenu, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    Text(stringResource(R.string.menu_exit_to_menu), style = MaterialTheme.typography.labelLarge, color = KaymakAmber)
                }
            }
        }
    }
}

@Composable
private fun ResultStatRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = KaymakMutedText)
        Text(value, style = MaterialTheme.typography.titleLarge, color = KaymakIvory)
    }
}

@Composable
fun CodexScreen(
    unlockedIds: Set<String>,
    onBack: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(KaymakObsidian)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        ScreenHeader(title = stringResource(R.string.codex_title), onBack = onBack)
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(StoryCatalog.loreEntries) { entry ->
                val unlocked = entry.id in unlockedIds
                Card(
                    colors = CardDefaults.cardColors(containerColor = KaymakBronzeSurface),
                    border = BorderStroke(1.dp, if (unlocked) KaymakGold.copy(alpha = 0.45f) else KaymakIvory.copy(alpha = 0.1f)),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                if (unlocked) Icons.Filled.AutoAwesome else Icons.Filled.Lock,
                                contentDescription = null,
                                tint = if (unlocked) KaymakGoldBright else KaymakMutedText,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (unlocked) entry.title else "Bölüm ${entry.chapterIndex + 1} Arşiv Kaydı",
                                style = MaterialTheme.typography.titleLarge,
                                color = if (unlocked) KaymakGoldBright else KaymakMutedText,
                            )
                        }
                        if (unlocked) {
                            Text(entry.author, style = MaterialTheme.typography.labelSmall, color = KaymakAmber)
                            Spacer(Modifier.height(8.dp))
                            Text(entry.body, style = MaterialTheme.typography.bodyMedium, color = KaymakIvory)
                        } else {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Bölüm ${entry.chapterIndex + 1}'deki altın terminali bularak veya bölümü tamamlayarak aç.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = KaymakMutedText,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    settings: GameSettingsEntity,
    onUpdate: ((GameSettingsEntity) -> GameSettingsEntity) -> Unit,
    onReset: () -> Unit,
    onBack: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(KaymakObsidian)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        ScreenHeader(title = stringResource(R.string.settings_title), onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SliderSetting(
                label = "${stringResource(R.string.settings_sensitivity)}: ${String.format("%.1fx", settings.lookSensitivity)}",
                value = settings.lookSensitivity,
                range = 0.4f..2.2f,
                onChange = { v -> onUpdate { it.copy(lookSensitivity = v) } },
            )
            SliderSetting(
                label = "${stringResource(R.string.settings_volume)}: ${(settings.masterVolume * 100).toInt()}%",
                value = settings.masterVolume,
                range = 0f..1f,
                onChange = { v -> onUpdate { it.copy(masterVolume = v) } },
            )
            ToggleSetting(stringResource(R.string.settings_music), settings.ambientEnabled) { v -> onUpdate { it.copy(ambientEnabled = v) } }
            ToggleSetting(stringResource(R.string.settings_aim_assist), settings.aimAssist) { v -> onUpdate { it.copy(aimAssist = v) } }
            ToggleSetting(stringResource(R.string.settings_auto_fire), settings.autoFire) { v -> onUpdate { it.copy(autoFire = v) } }
            ToggleSetting(stringResource(R.string.settings_invert_y), settings.invertY) { v -> onUpdate { it.copy(invertY = v) } }
            ToggleSetting(stringResource(R.string.settings_vibration), settings.vibrationEnabled) { v -> onUpdate { it.copy(vibrationEnabled = v) } }

            Column {
                Text(stringResource(R.string.settings_graphics), style = MaterialTheme.typography.titleMedium, color = KaymakIvory)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Düşük", "Orta", "Yüksek").forEachIndexed { idx, lbl ->
                        val active = settings.graphicsQuality == idx
                        Button(
                            onClick = { onUpdate { it.copy(graphicsQuality = idx) } },
                            modifier = Modifier.weight(1f).height(48.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (active) KaymakGold else KaymakBronzeSurface,
                                contentColor = if (active) KaymakObsidian else KaymakIvory,
                            ),
                        ) {
                            Text(lbl, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = onReset,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                border = BorderStroke(1.dp, AlertCrimson.copy(alpha = 0.7f)),
            ) {
                Text(stringResource(R.string.settings_reset_progress), style = MaterialTheme.typography.labelLarge, color = AlertCrimson)
            }
        }
    }
}

@Composable
private fun ScreenHeader(title: String, onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(KaymakBronzeSurface)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("back_button")) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri", tint = KaymakIvory)
        }
        Spacer(Modifier.width(6.dp))
        Text(text = title, style = MaterialTheme.typography.headlineLarge, color = KaymakGoldBright)
    }
}

@Composable
private fun SliderSetting(label: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    Surface(color = KaymakBronzeSurface, shape = RoundedCornerShape(12.dp)) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(label, style = MaterialTheme.typography.titleMedium, color = KaymakIvory)
            Slider(
                value = value,
                onValueChange = onChange,
                valueRange = range,
                colors = SliderDefaults.colors(thumbColor = KaymakGold, activeTrackColor = KaymakGold),
            )
        }
    }
}

@Composable
private fun ToggleSetting(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Surface(color = KaymakBronzeSurface, shape = RoundedCornerShape(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, style = MaterialTheme.typography.titleMedium, color = KaymakIvory)
            Switch(
                checked = checked,
                onCheckedChange = onChange,
                colors = SwitchDefaults.colors(checkedThumbColor = KaymakObsidian, checkedTrackColor = KaymakGold),
            )
        }
    }
}
