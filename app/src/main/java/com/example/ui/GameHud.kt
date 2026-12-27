package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.GameEngine
import com.example.game.HudState
import com.example.game.WeaponId
import com.example.ui.theme.AcidCyan
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.BarlowCondensedFamily
import com.example.ui.theme.KaymakAmber
import com.example.ui.theme.KaymakBronzeSurface
import com.example.ui.theme.KaymakGold
import com.example.ui.theme.KaymakGoldBright
import com.example.ui.theme.KaymakIvory
import com.example.ui.theme.KaymakObsidian
import com.example.ui.theme.SafeEmerald
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

@Composable
fun GameHudOverlay(
    hud: HudState,
    engine: GameEngine,
    paused: Boolean,
    sensitivity: Float,
    onSensitivityChange: (Float) -> Unit,
    onTogglePause: () -> Unit,
    onRestart: () -> Unit,
    onExitMenu: () -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        // Right-side full-height touch look drag pad (sits behind thumb action buttons!)
        if (!paused) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(0.62f)
                    .align(Alignment.CenterEnd)
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            engine.addLookDelta(dragAmount.x, dragAmount.y)
                        }
                    }
            )
        }

        // Screen-edge damage vignette & low-health crimson pulse
        val dmgAlpha = (hud.damageFlashAlpha * 0.55f + hud.lowHealthPulse * 0.25f).coerceIn(0f, 0.7f)
        if (dmgAlpha > 0.02f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.Transparent, AlertCrimson.copy(alpha = dmgAlpha)),
                        center = Offset(size.width / 2f, size.height / 2f),
                        radius = size.maxDimension * 0.65f,
                    )
                )
            }
        }

        // Golden speed lines during KAYMAK SLIDE!
        if (hud.isSliding) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                for (i in 0 until 14) {
                    val angle = i / 14f * 6.28318f
                    val r0 = size.minDimension * 0.34f
                    val r1 = size.maxDimension * 0.62f
                    drawLine(
                        color = KaymakGoldBright.copy(alpha = 0.28f),
                        start = Offset(cx + cos(angle) * r0, cy + sin(angle) * r0),
                        end = Offset(cx + cos(angle) * r1, cy + sin(angle) * r1),
                        strokeWidth = 3f,
                        cap = StrokeCap.Round,
                    )
                }
            }
        }

        // KEHRIBAR sniper scope vignette when ADS
        if (hud.isAds && hud.weapon == WeaponId.KEHRIBAR) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = size.minDimension * 0.42f
                drawCircle(
                    color = KaymakObsidian.copy(alpha = 0.85f),
                    radius = size.maxDimension,
                    style = Stroke(width = (size.maxDimension - r) * 2f),
                )
                drawCircle(
                    color = AcidCyan.copy(alpha = 0.75f),
                    radius = r,
                    style = Stroke(width = 3f),
                )
                drawLine(AcidCyan.copy(alpha = 0.55f), Offset(0f, size.height / 2f), Offset(size.width, size.height / 2f), 1.5f)
                drawLine(AcidCyan.copy(alpha = 0.55f), Offset(size.width / 2f, 0f), Offset(size.width / 2f, size.height), 1.5f)
            }
        }

        // Dynamic Tactical Crosshair + Hit-Marker X
        if (!paused) {
            TacticalCrosshair(
                spread = hud.crosshairSpread,
                onTarget = hud.enemyOnCrosshair,
                isAds = hud.isAds,
                hitAlpha = hud.hitMarkerAlpha,
                headshot = hud.hitMarkerHeadshot,
                kill = hud.hitMarkerKill,
                modifier = Modifier.align(Alignment.Center),
            )
        }

        // Main safe-area HUD chrome
        androidx.compose.foundation.layout.BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            val isNarrow = maxWidth < 560.dp

            // Top bar: Objective pill + Score + Pause button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                // Objective & Wave pill
                Surface(
                    color = KaymakObsidian.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.border(1.dp, KaymakGold.copy(alpha = 0.4f), RoundedCornerShape(10.dp)),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                        Text(
                            text = if (hud.isArena) "DALGA ${hud.currentWave}" else "HEDEF • ${hud.currentWave}/${hud.totalWaves}",
                            style = MaterialTheme.typography.labelSmall,
                            color = KaymakGoldBright,
                            letterSpacing = 1.2.sp,
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = hud.objectiveText,
                                style = MaterialTheme.typography.labelLarge,
                                color = KaymakIvory,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (hud.objectiveDistance > 0) {
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "${hud.objectiveDistance}m",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = KaymakAmber,
                                )
                            }
                        }
                    }
                }

                // Right top: Score + Pause
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = KaymakObsidian.copy(alpha = 0.68f),
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(
                            text = "${hud.score}",
                            style = MaterialTheme.typography.titleLarge,
                            color = KaymakGoldBright,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    IconButton(
                        onClick = onTogglePause,
                        modifier = Modifier
                            .background(KaymakObsidian.copy(alpha = 0.72f), CircleShape)
                            .border(1.dp, KaymakGold.copy(alpha = 0.4f), CircleShape)
                            .testTag("pause_button"),
                    ) {
                        Icon(Icons.Filled.Pause, contentDescription = "Duraklat", tint = KaymakIvory)
                    }
                }
            }

            // Boss Health Bar
            if (hud.bossHpFraction >= 0f) {
                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 60.dp)
                        .fillMaxWidth(0.65f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = hud.bossName,
                        style = MaterialTheme.typography.labelLarge,
                        color = AlertCrimson,
                        letterSpacing = 1.5.sp,
                    )
                    Spacer(Modifier.height(3.dp))
                    LinearProgressIndicator(
                        progress = { hud.bossHpFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = AlertCrimson,
                        trackColor = KaymakObsidian.copy(alpha = 0.8f),
                    )
                }
            }

            // Radio Dispatch Subtitle Banner
            AnimatedVisibility(
                visible = hud.radioText != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = if (hud.bossHpFraction >= 0f) 94.dp else 58.dp),
            ) {
                Surface(
                    color = KaymakObsidian.copy(alpha = 0.82f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.border(1.dp, KaymakGold.copy(alpha = 0.5f), RoundedCornerShape(10.dp)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${hud.radioSpeaker ?: "TELSİZ"}:",
                            style = MaterialTheme.typography.labelLarge,
                            color = KaymakGoldBright,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = hud.radioText ?: "",
                            style = MaterialTheme.typography.bodyMedium,
                            color = KaymakIvory,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Kill-feed badge
            AnimatedVisibility(
                visible = hud.killFeedText != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(bottom = 120.dp),
            ) {
                Surface(
                    color = KaymakObsidian.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(6.dp),
                ) {
                    Text(
                        text = hud.killFeedText ?: "",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (hud.killFeedText?.contains("KAFA") == true) KaymakGoldBright else AcidCyan,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            // Contextual Interact button (Valve / Lore Terminal)
            AnimatedVisibility(
                visible = hud.canInteractLabel != null && !paused,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(top = 120.dp),
            ) {
                Button(
                    onClick = { engine.interactQueued = true },
                    colors = ButtonDefaults.buttonColors(containerColor = KaymakGold, contentColor = KaymakObsidian),
                    modifier = Modifier.testTag("interact_button"),
                ) {
                    Icon(Icons.Filled.TouchApp, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(hud.canInteractLabel ?: "", style = MaterialTheme.typography.labelLarge)
                }
            }

            // Bottom-Center: Health, Shield, Stamina & Weapon Quick-Switcher
            // Shifts above thumb controls on narrow portrait screens so nothing ever overlaps!
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = if (isNarrow) 160.dp else 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Reload progress bar
                if (hud.isReloading) {
                    LinearProgressIndicator(
                        progress = { hud.reloadProgress },
                        modifier = Modifier
                            .width(120.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp)),
                        color = KaymakGoldBright,
                        trackColor = KaymakObsidian.copy(alpha = 0.7f),
                    )
                    Spacer(Modifier.height(4.dp))
                }

                // Health / Shield bars + Ammo readout
                Surface(
                    color = KaymakObsidian.copy(alpha = 0.76f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.border(1.dp, KaymakIvory.copy(alpha = 0.14f), RoundedCornerShape(10.dp)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.width(110.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Shield, contentDescription = null, tint = AcidCyan, modifier = Modifier.size(13.dp))
                                Spacer(Modifier.width(4.dp))
                                LinearProgressIndicator(
                                    progress = { (hud.shield / hud.maxShield).coerceIn(0f, 1f) },
                                    modifier = Modifier.weight(1f).height(5.dp).clip(RoundedCornerShape(3.dp)),
                                    color = AcidCyan,
                                    trackColor = KaymakBronzeSurface,
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "${hud.health.toInt()}",
                                    fontFamily = BarlowCondensedFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = if (hud.health < 35f) AlertCrimson else KaymakIvory,
                                    modifier = Modifier.width(26.dp),
                                )
                                LinearProgressIndicator(
                                    progress = { (hud.health / hud.maxHealth).coerceIn(0f, 1f) },
                                    modifier = Modifier.weight(1f).height(7.dp).clip(RoundedCornerShape(3.dp)),
                                    color = if (hud.health < 35f) AlertCrimson else SafeEmerald,
                                    trackColor = KaymakBronzeSurface,
                                )
                            }
                        }

                        Spacer(Modifier.width(14.dp))

                        // Ammo readout
                        Column(horizontalAlignment = Alignment.End) {
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = "${hud.ammoInMag}",
                                    fontFamily = BarlowCondensedFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 24.sp,
                                    color = if (hud.ammoInMag <= 3) AlertCrimson else KaymakGoldBright,
                                )
                                Text(
                                    text = "/${hud.ammoReserve}",
                                    fontFamily = BarlowCondensedFamily,
                                    fontSize = 14.sp,
                                    color = KaymakIvory.copy(alpha = 0.65f),
                                    modifier = Modifier.padding(bottom = 2.dp),
                                )
                            }
                            Text(
                                text = hud.weapon.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                color = KaymakAmber,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))

                // Quick weapon slots (4 weapons)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    WeaponId.entries.forEachIndexed { idx, w ->
                        val active = w == hud.weapon
                        Surface(
                            color = if (active) KaymakGold else KaymakObsidian.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier
                                .padding(horizontal = 2.dp)
                                .clickable { engine.switchWeapon(w) }
                                .height(48.dp)
                                .width(48.dp)
                                .border(
                                    1.dp,
                                    if (active) KaymakGoldBright else KaymakIvory.copy(alpha = 0.2f),
                                    RoundedCornerShape(6.dp),
                                )
                                .testTag("weapon_slot_$idx"),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                                Text(
                                    text = "${idx + 1}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) KaymakObsidian else KaymakIvory,
                                )
                            }
                        }
                    }
                }
            }

            // Bottom-Left: Silky Virtual Movement Joystick
            if (!paused) {
                VirtualJoystick(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 8.dp, bottom = 14.dp),
                    onMove = { mx, my ->
                        engine.moveX = mx
                        engine.moveY = my
                    },
                )
            }

            // Bottom-Right: Ergonomic Action Cluster (Fire, ADS, Jump, Slide, Reload)
            if (!paused) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 6.dp, bottom = 10.dp),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Upper row: Reload & ADS
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        HoldActionCircle(
                            label = "DOLDUR",
                            icon = Icons.Filled.Refresh,
                            size = 50,
                            active = hud.isReloading,
                            onPress = { engine.reloadQueued = true },
                            onRelease = {},
                            tag = "reload_button",
                        )
                        HoldActionCircle(
                            label = "NİŞAN",
                            icon = Icons.Filled.CenterFocusStrong,
                            size = 56,
                            active = hud.isAds,
                            accent = AcidCyan,
                            onPress = { engine.adsHeld = true },
                            onRelease = { engine.adsHeld = false },
                            tag = "ads_button",
                        )
                    }
                    // Lower row: Slide, Jump, Primary Fire
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        HoldActionCircle(
                            label = "KAY",
                            icon = Icons.Filled.FlashOn,
                            size = 52,
                            active = hud.isSliding,
                            accent = KaymakGoldBright,
                            onPress = { engine.slideQueued = true },
                            onRelease = {},
                            tag = "slide_button",
                        )
                        HoldActionCircle(
                            label = "ZIPLA",
                            icon = Icons.Filled.ArrowUpward,
                            size = 52,
                            active = false,
                            onPress = { engine.jumpQueued = true },
                            onRelease = {},
                            tag = "jump_button",
                        )
                        // Big tactile Fire Trigger!
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(76.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        listOf(KaymakGoldBright.copy(alpha = 0.92f), KaymakAmber.copy(alpha = 0.88f))
                                    )
                                )
                                .border(2.dp, KaymakIvory.copy(alpha = 0.85f), CircleShape)
                                .testTag("fire_button")
                                .pointerInput(Unit) {
                                    awaitPointerEventScope {
                                        while (true) {
                                            val event = awaitPointerEvent(PointerEventPass.Initial)
                                            for (change in event.changes) {
                                                if (change.changedToDownIgnoreConsumed()) {
                                                    engine.firingHeld = true
                                                    engine.fireQueued = true
                                                    change.consume()
                                                } else if (change.changedToUpIgnoreConsumed()) {
                                                    engine.firingHeld = false
                                                    change.consume()
                                                }
                                            }
                                        }
                                    }
                                },
                        ) {
                            Icon(
                                Icons.Rounded.LocalFireDepartment,
                                contentDescription = "Ateş Et",
                                tint = KaymakObsidian,
                                modifier = Modifier.size(34.dp),
                            )
                        }
                    }
                }
            }
        }

        // Pause Overlay
        if (paused) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(KaymakObsidian.copy(alpha = 0.84f))
                    .pointerInput(Unit) { detectTapGestures {} },
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    color = KaymakBronzeSurface,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .width(300.dp)
                        .border(1.dp, KaymakGold.copy(alpha = 0.5f), RoundedCornerShape(18.dp)),
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = stringResource(R.string.menu_paused),
                            style = MaterialTheme.typography.headlineLarge,
                            color = KaymakGoldBright,
                        )
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = "Nişan Hassasiyeti: ${String.format("%.1fx", sensitivity)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = KaymakIvory,
                        )
                        Slider(
                            value = sensitivity,
                            onValueChange = onSensitivityChange,
                            valueRange = 0.4f..2.2f,
                            colors = SliderDefaults.colors(thumbColor = KaymakGold, activeTrackColor = KaymakGold),
                        )
                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = onTogglePause,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("resume_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = KaymakGold, contentColor = KaymakObsidian),
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.menu_resume), style = MaterialTheme.typography.labelLarge)
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = onRestart,
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                        ) {
                            Text(stringResource(R.string.menu_restart), style = MaterialTheme.typography.labelLarge, color = KaymakIvory)
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = onExitMenu,
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                        ) {
                            Text(stringResource(R.string.menu_exit_to_menu), style = MaterialTheme.typography.labelLarge, color = KaymakAmber)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VirtualJoystick(
    modifier: Modifier = Modifier,
    onMove: (Float, Float) -> Unit,
) {
    var knob by remember { mutableStateOf(Offset.Zero) }
    val radiusPx = 110f

    Box(
        modifier = modifier
            .size(124.dp)
            .clip(CircleShape)
            .background(KaymakObsidian.copy(alpha = 0.46f))
            .border(1.5.dp, KaymakGold.copy(alpha = 0.42f), CircleShape)
            .testTag("movement_joystick")
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = {
                        knob = Offset.Zero
                        onMove(0f, 0f)
                    },
                    onDragCancel = {
                        knob = Offset.Zero
                        onMove(0f, 0f)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val next = knob + dragAmount
                        val len = sqrt(next.x * next.x + next.y * next.y)
                        val clamped = if (len > radiusPx) Offset(next.x / len * radiusPx, next.y / len * radiusPx) else next
                        knob = clamped
                        onMove(clamped.x / radiusPx, -clamped.y / radiusPx)
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            drawCircle(
                color = KaymakGold.copy(alpha = 0.22f),
                radius = 22.dp.toPx(),
                center = center,
                style = Stroke(width = 2f),
            )
            drawCircle(
                color = KaymakGoldBright.copy(alpha = 0.85f),
                radius = 20.dp.toPx(),
                center = center + knob * 0.6f,
            )
        }
    }
}

@Composable
private fun HoldActionCircle(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    size: Int,
    active: Boolean,
    accent: Color = KaymakGold,
    onPress: () -> Unit,
    onRelease: () -> Unit,
    tag: String,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(size.dp)
                .clip(CircleShape)
                .background(if (active) accent.copy(alpha = 0.90f) else KaymakObsidian.copy(alpha = 0.64f))
                .border(1.5.dp, if (active) KaymakIvory else accent.copy(alpha = 0.55f), CircleShape)
                .testTag(tag)
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            for (change in event.changes) {
                                if (change.changedToDownIgnoreConsumed()) {
                                    onPress()
                                    change.consume()
                                } else if (change.changedToUpIgnoreConsumed()) {
                                    onRelease()
                                    change.consume()
                                }
                            }
                        }
                    }
                },
        ) {
            Icon(
                icon,
                contentDescription = label,
                tint = if (active) KaymakObsidian else KaymakIvory,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

@Composable
private fun TacticalCrosshair(
    spread: Float,
    onTarget: Boolean,
    isAds: Boolean,
    hitAlpha: Float,
    headshot: Boolean,
    kill: Boolean,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(72.dp)) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val gap = (if (isAds) 4.dp else 9.dp).toPx() * spread
        val len = (if (isAds) 6.dp else 8.dp).toPx()
        val col = if (onTarget) AlertCrimson else KaymakIvory.copy(alpha = 0.88f)

        // 4 ticks
        drawLine(col, Offset(cx - gap - len, cy), Offset(cx - gap, cy), 2.2f, StrokeCap.Round)
        drawLine(col, Offset(cx + gap, cy), Offset(cx + gap + len, cy), 2.2f, StrokeCap.Round)
        drawLine(col, Offset(cx, cy - gap - len), Offset(cx, cy - gap), 2.2f, StrokeCap.Round)
        drawLine(col, Offset(cx, cy + gap), Offset(cx, cy + gap + len), 2.2f, StrokeCap.Round)
        // Center dot
        drawCircle(if (onTarget) KaymakGoldBright else col, radius = 2.5f, center = Offset(cx, cy))

        // Hit-marker diagonal X!
        if (hitAlpha > 0.02f) {
            val hCol = when {
                headshot -> KaymakGoldBright.copy(alpha = hitAlpha)
                kill -> AlertCrimson.copy(alpha = hitAlpha)
                else -> KaymakIvory.copy(alpha = hitAlpha)
            }
            val d0 = 5.dp.toPx()
            val d1 = 13.dp.toPx()
            val sw = if (headshot || kill) 3.5f else 2.4f
            drawLine(hCol, Offset(cx - d1, cy - d1), Offset(cx - d0, cy - d0), sw, StrokeCap.Round)
            drawLine(hCol, Offset(cx + d0, cy - d0), Offset(cx + d1, cy - d1), sw, StrokeCap.Round)
            drawLine(hCol, Offset(cx - d1, cy + d1), Offset(cx - d0, cy + d0), sw, StrokeCap.Round)
            drawLine(hCol, Offset(cx + d0, cy + d0), Offset(cx + d1, cy + d1), sw, StrokeCap.Round)
        }
    }
}
