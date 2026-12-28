package com.example.focus

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Night = Color(0xFF101827)
private val DeepBlue = Color(0xFF172338)
private val CardBlue = Color(0xFF182437)
private val SoftText = Color(0xFFB8C5D9)

@Composable
fun FocusApp(
    state: FocusUiState,
    onAddTask: (String) -> Unit,
    onToggleTask: (FocusTaskEntity) -> Unit,
    onDeleteTask: (Long) -> Unit,
    onSelectTask: (Long) -> Unit,
    onClearCompletedTasks: () -> Unit,
    onSelectMode: (FocusMode) -> Unit,
    onStartPause: () -> Unit,
    onResetTimer: () -> Unit,
    onSkipSession: () -> Unit,
) {
    var showAddTask by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Night, DeepBlue, Night),
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 18.dp),
        ) {
            FocusHeader(
                todayMinutes = state.todayFocusSeconds / 60,
                todaySessions = state.todayFocusSessions,
            )
            Spacer(Modifier.height(18.dp))
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                val wideLayout = maxWidth >= 800.dp
                if (wideLayout) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                    ) {
                        FocusTimerCard(
                            state = state,
                            onSelectMode = onSelectMode,
                            onStartPause = onStartPause,
                            onResetTimer = onResetTimer,
                            onSkipSession = onSkipSession,
                            modifier = Modifier
                                .weight(1.15f)
                                .fillMaxSize(),
                            expandHeight = true,
                        )
                        FocusTaskPanel(
                            state = state,
                            onAddTask = { showAddTask = true },
                            onToggleTask = onToggleTask,
                            onDeleteTask = onDeleteTask,
                            onSelectTask = onSelectTask,
                            onClearCompletedTasks = onClearCompletedTasks,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize(),
                            expandTasks = true,
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        FocusTimerCard(
                            state = state,
                            onSelectMode = onSelectMode,
                            onStartPause = onStartPause,
                            onResetTimer = onResetTimer,
                            onSkipSession = onSkipSession,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        FocusTaskPanel(
                            state = state,
                            onAddTask = { showAddTask = true },
                            onToggleTask = onToggleTask,
                            onDeleteTask = onDeleteTask,
                            onSelectTask = onSelectTask,
                            onClearCompletedTasks = onClearCompletedTasks,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }

    if (showAddTask) {
        AddTaskDialog(
            onDismiss = { showAddTask = false },
            onAdd = onAddTask,
        )
    }
}

@Composable
private fun FocusHeader(todayMinutes: Int, todaySessions: Int) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                shape = CircleShape,
                modifier = Modifier.size(44.dp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Timer,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = "ritim",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "tablet'te sakin odak",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SoftText,
                )
            }
        }
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
            shape = RoundedCornerShape(16.dp),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = "BUGÜN",
                        style = MaterialTheme.typography.labelSmall,
                        color = SoftText,
                    )
                    Text(
                        text = "$todayMinutes dk • $todaySessions oturum",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
private fun FocusTimerCard(
    state: FocusUiState,
    onSelectMode: (FocusMode) -> Unit,
    onStartPause: () -> Unit,
    onResetTimer: () -> Unit,
    onSkipSession: () -> Unit,
    modifier: Modifier = Modifier,
    expandHeight: Boolean = false,
) {
    val accent = if (state.mode == FocusMode.FOCUS) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.secondary
    }
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = CardBlue),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.38f)),
    ) {
        val contentModifier = if (expandHeight) Modifier.fillMaxSize() else Modifier.fillMaxWidth()
        Column(
            modifier = contentModifier
                .verticalScroll(rememberScrollState())
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FocusMode.values().forEach { mode ->
                    FilterChip(
                        selected = state.mode == mode,
                        onClick = { onSelectMode(mode) },
                        label = { Text(mode.label) },
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = if (state.mode == FocusMode.FOCUS) {
                    state.selectedTask?.title ?: "Serbest odak"
                } else {
                    "Gözlerini dinlendir"
                },
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (state.mode == FocusMode.FOCUS) {
                    "Tek bir şeye odaklan, gerisi akıp gitsin."
                } else {
                    "Kısa bir nefes al, yeniden başla."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = SoftText,
            )
            Spacer(Modifier.height(12.dp))
            Box(
                modifier = Modifier.size(210.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidth = 14.dp.toPx()
                    drawArc(
                        color = accent.copy(alpha = 0.14f),
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                    )
                    drawArc(
                        color = accent,
                        startAngle = -90f,
                        sweepAngle = 360f * state.progress.coerceIn(0f, 1f),
                        useCenter = false,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = formatFocusTime(state.remainingSeconds),
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 46.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                    )
                    Text(
                        text = if (state.running) "devam ediyor" else "hazır",
                        style = MaterialTheme.typography.bodyMedium,
                        color = accent,
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = "${state.mode.durationSeconds / 60} dakikalık ${state.mode.label.lowercase()}",
                style = MaterialTheme.typography.labelLarge,
                color = accent,
            )
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onStartPause,
                    modifier = Modifier.height(52.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = Night,
                    ),
                ) {
                    Icon(
                        imageVector = if (state.running) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = null,
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (state.running) "Duraklat" else "Başlat")
                }
                OutlinedButton(
                    onClick = onResetTimer,
                    modifier = Modifier.height(52.dp),
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Sıfırla")
                }
            }
            TextButton(onClick = onSkipSession) {
                Icon(Icons.Filled.SkipNext, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Atla")
            }
            if (state.sessions.isNotEmpty()) {
                val lastSession = state.sessions.first()
                Text(
                    text = "Son oturum: ${lastSession.taskTitle} • ${lastSession.durationSeconds / 60} dk",
                    style = MaterialTheme.typography.labelSmall,
                    color = SoftText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun FocusTaskPanel(
    state: FocusUiState,
    onAddTask: () -> Unit,
    onToggleTask: (FocusTaskEntity) -> Unit,
    onDeleteTask: (Long) -> Unit,
    onSelectTask: (Long) -> Unit,
    onClearCompletedTasks: () -> Unit,
    modifier: Modifier = Modifier,
    expandTasks: Boolean = false,
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = CardBlue),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        val contentModifier = if (expandTasks) Modifier.fillMaxSize() else Modifier.fillMaxWidth()
        Column(
            modifier = contentModifier.padding(18.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Görevler",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Odaklanmak istediğin şeyi seç",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SoftText,
                    )
                }
                IconButton(onClick = onAddTask) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "Görev ekle",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            val listModifier = if (expandTasks) {
                Modifier.weight(1f)
            } else {
                Modifier.fillMaxWidth().heightIn(max = 300.dp)
            }
            if (state.tasks.isEmpty()) {
                Column(
                    modifier = listModifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Timer,
                        contentDescription = null,
                        tint = SoftText,
                        modifier = Modifier.size(32.dp),
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Henüz görev yok",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "İlk küçük hedefinle başla.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SoftText,
                    )
                }
            } else {
                Column(
                    modifier = listModifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    state.tasks.forEach { task ->
                        FocusTaskRow(
                            task = task,
                            selected = state.selectedTaskId == task.id,
                            onSelect = { onSelectTask(task.id) },
                            onToggle = { onToggleTask(task) },
                            onDelete = { onDeleteTask(task.id) },
                        )
                    }
                }
            }
            if (state.completedTasks > 0) {
                TextButton(
                    onClick = onClearCompletedTasks,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                ) {
                    Text("Tamamlananları temizle")
                }
            }
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = onAddTask,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Yeni görev")
            }
        }
    }
}

@Composable
private fun FocusTaskRow(
    task: FocusTaskEntity,
    selected: Boolean,
    onSelect: () -> Unit,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
) {
    Surface(
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(
                checked = task.completed,
                onCheckedChange = { onToggle() },
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp),
            ) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (task.completed) SoftText else MaterialTheme.colorScheme.onSurface,
                    textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (selected) "Bu oturumun görevi" else "Seçmek için dokun",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) MaterialTheme.colorScheme.primary else SoftText,
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = "Görevi sil",
                    tint = SoftText,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun AddTaskDialog(
    onDismiss: () -> Unit,
    onAdd: (String) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Yeni bir hedef") },
        text = {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Ne çalışmak istiyorsun?") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    onAdd(title)
                    onDismiss()
                },
                enabled = title.isNotBlank(),
            ) {
                Text("Ekle")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Vazgeç")
            }
        },
    )
}
