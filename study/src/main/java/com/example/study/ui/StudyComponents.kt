package com.example.study.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.study.StudyPage
import com.example.study.StudyUiState
import com.example.study.formatTimer

@Composable
fun StudyCard(
    modifier: Modifier = Modifier,
    containerColor: Color = StudySurface,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            content = content,
        )
    }
}

@Composable
fun StudyProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color = StudyPurple,
    trackColor: Color = StudyLavender,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(trackColor),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .fillMaxHeight()
                .background(color, RoundedCornerShape(50)),
        )
    }
}

@Composable
fun StudyPill(
    text: String,
    modifier: Modifier = Modifier,
    containerColor: Color = StudyLavender,
    contentColor: Color = StudyPurpleDark,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(containerColor)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = contentColor,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
fun StudySectionTitle(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    action: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = StudyInk,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = StudyMuted,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
        if (action != null) action()
    }
}

@Composable
fun StudyTimerRing(
    remainingSeconds: Int,
    progress: Float,
    modifier: Modifier = Modifier,
    accent: Color = StudyPurple,
) {
    Box(
        modifier = modifier.size(260.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.matchParentSize().rotate(-90f)) {
            val strokeWidth = 18.dp.toPx()
            drawArc(
                color = StudyLavenderDeep,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
            )
            if (progress > 0f) {
                drawArc(
                    color = accent,
                    startAngle = 0f,
                    sweepAngle = 360f * progress,
                    useCenter = false,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = formatTimer(remainingSeconds),
                color = StudyInk,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 52.sp,
                    fontWeight = FontWeight.Bold,
                ),
            )
            Text(
                text = "kaldı",
                color = StudyMuted,
                style = MaterialTheme.typography.bodyLarge,
            )
        }
    }
}

@Composable
fun StudyTopBar(
    state: StudyUiState,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = if (compact) 16.dp else 24.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Brush.linearGradient(listOf(StudyPurple, StudyPurpleDark))),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "K",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
            )
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 12.dp),
        ) {
            Text(
                text = "KAYMAK Çalışma",
                color = StudyInk,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            if (!compact) {
                Text(
                    text = "Odaklan. Başar. Eğlen.",
                    color = StudyMuted,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
        if (state.isRunning) {
            StudyPill(
                text = formatTimer(state.remainingSeconds),
                containerColor = StudyYellowLight,
                contentColor = StudyInk,
            )
        }
        if (!compact) {
            StudyPill(
                text = "🔥 ${state.stats.streak}",
                modifier = Modifier.padding(start = 8.dp),
                containerColor = StudyCoralLight,
                contentColor = StudyInk,
            )
            Box(
                modifier = Modifier
                    .padding(start = 12.dp)
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(StudyYellow),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = "😎", fontSize = 21.sp)
            }
        }
    }
}

@Composable
fun StudyNavigationRail(
    selectedPage: StudyPage,
    onSelect: (StudyPage) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxHeight()
            .background(StudySurface)
            .padding(vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        StudyNavItem(
            icon = Icons.Rounded.Home,
            label = StudyPage.HOME.label,
            selected = selectedPage == StudyPage.HOME,
            onClick = { onSelect(StudyPage.HOME) },
            modifier = Modifier.padding(horizontal = 10.dp).fillMaxWidth(),
        )
        StudyNavItem(
            icon = Icons.Rounded.Timer,
            label = StudyPage.FOCUS.label,
            selected = selectedPage == StudyPage.FOCUS,
            onClick = { onSelect(StudyPage.FOCUS) },
            modifier = Modifier.padding(horizontal = 10.dp).fillMaxWidth(),
        )
        StudyNavItem(
            icon = Icons.Rounded.CheckCircle,
            label = StudyPage.TASKS.label,
            selected = selectedPage == StudyPage.TASKS,
            onClick = { onSelect(StudyPage.TASKS) },
            modifier = Modifier.padding(horizontal = 10.dp).fillMaxWidth(),
        )
        StudyNavItem(
            icon = Icons.Rounded.CardGiftcard,
            label = StudyPage.REWARDS.label,
            selected = selectedPage == StudyPage.REWARDS,
            onClick = { onSelect(StudyPage.REWARDS) },
            modifier = Modifier.padding(horizontal = 10.dp).fillMaxWidth(),
        )
        StudyNavItem(
            icon = Icons.Rounded.BarChart,
            label = StudyPage.STATS.label,
            selected = selectedPage == StudyPage.STATS,
            onClick = { onSelect(StudyPage.STATS) },
            modifier = Modifier.padding(horizontal = 10.dp).fillMaxWidth(),
        )
        Spacer(modifier = Modifier.weight(1f))
        Text(text = "🌱", fontSize = 30.sp)
        Text(
            text = "bugün\nilerle",
            color = StudyMuted,
            style = MaterialTheme.typography.labelSmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

@Composable
fun StudyBottomNavigation(
    selectedPage: StudyPage,
    onSelect: (StudyPage) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(StudySurface)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        StudyNavItem(
            icon = Icons.Rounded.Home,
            label = StudyPage.HOME.label,
            selected = selectedPage == StudyPage.HOME,
            onClick = { onSelect(StudyPage.HOME) },
            modifier = Modifier.weight(1f),
        )
        StudyNavItem(
            icon = Icons.Rounded.Timer,
            label = StudyPage.FOCUS.label,
            selected = selectedPage == StudyPage.FOCUS,
            onClick = { onSelect(StudyPage.FOCUS) },
            modifier = Modifier.weight(1f),
        )
        StudyNavItem(
            icon = Icons.Rounded.CheckCircle,
            label = StudyPage.TASKS.label,
            selected = selectedPage == StudyPage.TASKS,
            onClick = { onSelect(StudyPage.TASKS) },
            modifier = Modifier.weight(1f),
        )
        StudyNavItem(
            icon = Icons.Rounded.CardGiftcard,
            label = StudyPage.REWARDS.label,
            selected = selectedPage == StudyPage.REWARDS,
            onClick = { onSelect(StudyPage.REWARDS) },
            modifier = Modifier.weight(1f),
        )
        StudyNavItem(
            icon = Icons.Rounded.BarChart,
            label = StudyPage.STATS.label,
            selected = selectedPage == StudyPage.STATS,
            onClick = { onSelect(StudyPage.STATS) },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun StudyNavItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .background(if (selected) StudyLavender else Color.Transparent)
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        androidx.compose.material3.Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) StudyPurple else StudyMuted,
        )
        Text(
            text = label,
            color = if (selected) StudyPurpleDark else StudyMuted,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

@Composable
fun StudyRewardDialog(
    state: StudyUiState,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Text(
                text = if (state.lastRewardXp > 0) "🏆" else "☕",
                fontSize = 38.sp,
            )
        },
        title = {
            Text(
                text = state.rewardTitle,
                color = StudyInk,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column {
                Text(
                    text = if (state.lastRewardXp > 0) {
                        "Harika iş! Odaklandın ve süper yıldız puanları kazandın."
                    } else {
                        "İyi bir mola verdin. Şimdi yeniden enerji dolu!"
                    },
                    color = StudyMuted,
                    style = MaterialTheme.typography.bodyLarge,
                )
                Row(
                    modifier = Modifier.padding(top = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (state.lastRewardXp > 0) {
                        StudyPill("+${state.lastRewardXp} XP", containerColor = StudyYellowLight, contentColor = StudyInk)
                    }
                    StudyPill("+${state.lastRewardCoins} coin", containerColor = StudyMintLight, contentColor = StudyInk)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = StudyPurple),
            ) {
                Text("Harika! 🎉", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        containerColor = StudySurface,
        shape = RoundedCornerShape(28.dp),
    )
}

@Composable
fun StudyEmptyState(
    emoji: String,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = emoji, fontSize = 44.sp)
        Text(
            text = title,
            color = StudyInk,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 12.dp),
        )
        Text(
            text = message,
            color = StudyMuted,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

@Composable
fun StudySpacer(height: Dp) {
    Spacer(modifier = Modifier.height(height))
}
