package com.example.study.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.study.StudyPage
import com.example.study.StudyTask
import com.example.study.StudyUiState
import com.example.study.StudyViewModel
import com.example.study.XP_PER_LEVEL
import com.example.study.studyDayKey
import com.example.study.studyWeek

@Composable
fun StudyPageContent(
    state: StudyUiState,
    viewModel: StudyViewModel,
    modifier: Modifier = Modifier,
    contentPadding: Dp = 24.dp,
    wide: Boolean = true,
) {
    when (state.page) {
        StudyPage.HOME -> StudyHomePage(state, viewModel, modifier, contentPadding, wide)
        StudyPage.FOCUS -> StudyFocusPage(state, viewModel, modifier, contentPadding, wide)
        StudyPage.TASKS -> StudyTasksPage(state, viewModel, modifier, contentPadding, wide)
        StudyPage.REWARDS -> StudyRewardsPage(state, viewModel, modifier, contentPadding, wide)
        StudyPage.STATS -> StudyStatsPage(state, modifier, contentPadding, wide)
    }
}

@Composable
private fun StudyHomePage(
    state: StudyUiState,
    viewModel: StudyViewModel,
    modifier: Modifier,
    contentPadding: Dp,
    wide: Boolean,
) {
    val todayMinutes = state.stats.dailyMinutes[studyDayKey()] ?: 0
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding),
    ) {
        StudySectionTitle(
            title = "Bugün ne başarmak istersin?",
            subtitle = "Küçük adımlar, büyük kahramanlar yaratır.",
            action = { StudyPill("👋 Merhaba!", containerColor = StudyYellowLight, contentColor = StudyInk) },
        )
        Spacer(modifier = Modifier.height(20.dp))
        if (wide) {
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                StudyFocusHero(
                    state = state,
                    todayMinutes = todayMinutes,
                    onOpenFocus = { viewModel.navigateTo(StudyPage.FOCUS) },
                    modifier = Modifier.weight(1.25f),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    StudyDailyGoalCard(todayMinutes = todayMinutes, modifier = Modifier.fillMaxWidth())
                    StudyQuickTasksCard(
                        state = state,
                        onToggleTask = viewModel::toggleTask,
                        onOpenTasks = { viewModel.navigateTo(StudyPage.TASKS) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                StudyFocusHero(
                    state = state,
                    todayMinutes = todayMinutes,
                    onOpenFocus = { viewModel.navigateTo(StudyPage.FOCUS) },
                    modifier = Modifier.fillMaxWidth(),
                )
                StudyDailyGoalCard(todayMinutes = todayMinutes, modifier = Modifier.fillMaxWidth())
                StudyQuickTasksCard(
                    state = state,
                    onToggleTask = viewModel::toggleTask,
                    onOpenTasks = { viewModel.navigateTo(StudyPage.TASKS) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
        StudySectionTitle(
            title = "Derslerine göre seç",
            subtitle = "Bugünün görevlerini derslerine göre toparla.",
        )
        Spacer(modifier = Modifier.height(12.dp))
        val subjects = listOf(
            Triple("Matematik", "📐", StudyLavender),
            Triple("İngilizce", "🌍", StudyBlueLight),
            Triple("Fen", "🔬", StudyMintLight),
        )
        if (wide) {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                subjects.forEach { (name, emoji, color) ->
                    StudySubjectCard(
                        name = name,
                        emoji = emoji,
                        color = color,
                        taskCount = state.tasks.count { it.subject == name },
                        onClick = { viewModel.navigateTo(StudyPage.TASKS) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                subjects.forEach { (name, emoji, color) ->
                    StudySubjectCard(
                        name = name,
                        emoji = emoji,
                        color = color,
                        taskCount = state.tasks.count { it.subject == name },
                        onClick = { viewModel.navigateTo(StudyPage.TASKS) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun StudyFocusHero(
    state: StudyUiState,
    todayMinutes: Int,
    onOpenFocus: () -> Unit,
    modifier: Modifier = Modifier,
) {
    androidx.compose.material3.Card(
        modifier = modifier,
        shape = RoundedCornerShape(32.dp),
        colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = StudyPurple),
        elevation = androidx.compose.material3.CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier
                .background(Brush.linearGradient(listOf(StudyPurple, StudyPurpleDark)))
                .padding(26.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                StudyPill(
                    text = "ODAK ISTASYONU",
                    containerColor = Color.White.copy(alpha = 0.2f),
                    contentColor = Color.White,
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(text = "🚀", fontSize = 34.sp)
            }
            Text(
                text = "Bugünün süper gücü:\nodak!",
                color = Color.White,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 20.dp),
            )
            Text(
                text = "Sevdiğin bir görevi seç, geri kalanını bize bırak.",
                color = Color.White.copy(alpha = 0.78f),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 8.dp),
            )
            Spacer(modifier = Modifier.height(22.dp))
            StudyProgressBar(
                progress = todayMinutes.coerceAtMost(60).toFloat() / 60f,
                color = StudyYellow,
                trackColor = Color.White.copy(alpha = 0.25f),
                modifier = Modifier.fillMaxWidth().height(10.dp),
            )
            Row(
                modifier = Modifier.padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "$todayMinutes / 60 dk",
                    color = Color.White.copy(alpha = 0.85f),
                    style = MaterialTheme.typography.labelLarge,
                )
                Spacer(modifier = Modifier.weight(1f))
                Button(
                    onClick = onOpenFocus,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = StudyYellow, contentColor = StudyInk),
                ) {
                    Text("Odaklan", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun StudyDailyGoalCard(
    todayMinutes: Int,
    modifier: Modifier = Modifier,
) {
    StudyCard(modifier = modifier, containerColor = StudyYellowLight) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(44.dp).clip(CircleShape).background(StudyYellow),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = "🎯", fontSize = 23.sp)
            }
            Column(modifier = Modifier.padding(start = 12.dp)) {
                Text("Günlük hedef", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("60 dakika yeter, ritmini yakala!", style = MaterialTheme.typography.bodySmall, color = StudyMuted)
            }
        }
        Spacer(modifier = Modifier.height(18.dp))
        StudyProgressBar(
            progress = (todayMinutes.coerceAtMost(60)).toFloat() / 60f,
            color = StudyPurple,
            trackColor = Color.White,
            modifier = Modifier.fillMaxWidth().height(10.dp),
        )
        Text(
            text = "$todayMinutes dk tamamlandı",
            style = MaterialTheme.typography.labelLarge,
            color = StudyInk,
            modifier = Modifier.padding(top = 10.dp),
        )
    }
}

@Composable
private fun StudyQuickTasksCard(
    state: StudyUiState,
    onToggleTask: (String) -> Unit,
    onOpenTasks: () -> Unit,
    modifier: Modifier = Modifier,
) {
    StudyCard(modifier = modifier) {
        StudySectionTitle(
            title = "Hızlı görevler",
            action = {
                TextButton(onClick = onOpenTasks) {
                    Text("Tümü", color = StudyPurple, fontWeight = FontWeight.Bold)
                }
            },
        )
        if (state.tasks.isEmpty()) {
            Text("Henüz görev yok. İlk görevini ekle!", color = StudyMuted, style = MaterialTheme.typography.bodyMedium)
        } else {
            state.tasks.take(3).forEach { task ->
                QuickTaskRow(task = task, onToggle = { onToggleTask(task.id) })
            }
        }
    }
}

@Composable
private fun QuickTaskRow(task: StudyTask, onToggle: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onToggle)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(25.dp)
                .clip(CircleShape)
                .background(if (task.done) StudyMint else StudyLavender),
            contentAlignment = Alignment.Center,
        ) {
            if (task.done) {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
            }
        }
        Column(modifier = Modifier.padding(start = 10.dp)) {
            Text(
                text = task.title,
                color = if (task.done) StudyMuted else StudyInk,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                textDecoration = if (task.done) TextDecoration.LineThrough else TextDecoration.None,
            )
            Text(text = task.subject, color = StudyMuted, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun StudySubjectCard(
    name: String,
    emoji: String,
    color: Color,
    taskCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    StudyCard(
        modifier = modifier.clickable(onClick = onClick),
        containerColor = color,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text = emoji, fontSize = 30.sp)
            Spacer(modifier = Modifier.weight(1f))
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = StudyMuted)
        }
        Text(
            text = name,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 16.dp),
        )
        Text(
            text = "$taskCount görev",
            color = StudyMuted,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

@Composable
private fun StudyFocusPage(
    state: StudyUiState,
    viewModel: StudyViewModel,
    modifier: Modifier,
    contentPadding: Dp,
    wide: Boolean,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding),
    ) {
        StudySectionTitle(
            title = if (state.isBreak) "Mola istasyonu" else "Odak istasyonu",
            subtitle = if (state.isBreak) "Gözlerini dinlendir, yeniden başla." else "Bir görev seç ve zamanı kendi ritmine göre ayarla.",
            action = { StudyPill(if (state.isBreak) "☕ Mola" else "🚀 Odak", containerColor = StudyLavender) },
        )
        Spacer(modifier = Modifier.height(20.dp))
        if (wide) {
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                StudyTimerCard(state, viewModel, Modifier.weight(1.2f))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                    StudyTaskPicker(state, viewModel, Modifier.fillMaxWidth())
                    StudyFocusTipCard(state, Modifier.fillMaxWidth())
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                StudyTimerCard(state, viewModel, Modifier.fillMaxWidth())
                StudyTaskPicker(state, viewModel, Modifier.fillMaxWidth())
                StudyFocusTipCard(state, Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun StudyTimerCard(
    state: StudyUiState,
    viewModel: StudyViewModel,
    modifier: Modifier = Modifier,
) {
    StudyCard(modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            StudyPill(
                text = if (state.isBreak) "DİNLENME ZAMANI" else "ODAK ZAMANI",
                containerColor = if (state.isBreak) StudyYellowLight else StudyLavender,
                contentColor = if (state.isBreak) StudyInk else StudyPurpleDark,
            )
            Text(
                text = state.selectedTask?.title ?: "Görev seçmeden de başlayabilirsin",
                color = StudyMuted,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 12.dp),
            )
            StudyTimerRing(
                remainingSeconds = state.remainingSeconds,
                progress = state.timerProgress,
                accent = if (state.isBreak) StudyYellow else StudyPurple,
                modifier = Modifier.padding(vertical = 18.dp),
            )
            if (!state.isBreak) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(15, 25, 45, 60).forEach { minutes ->
                        FilterChip(
                            selected = state.focusMinutes == minutes,
                            onClick = { viewModel.selectDuration(minutes) },
                            label = { Text("$minutes dk") },
                            enabled = !state.isRunning,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = StudyLavender,
                                selectedLabelColor = StudyPurpleDark,
                            ),
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.padding(top = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = viewModel::resetTimer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.height(52.dp),
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Sıfırla")
                }
                Button(
                    onClick = viewModel::toggleTimer,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (state.isRunning) StudyCoral else StudyPurple,
                        contentColor = if (state.isRunning) StudyInk else Color.White,
                    ),
                    modifier = Modifier.height(52.dp),
                ) {
                    Icon(
                        imageVector = if (state.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = when {
                            state.isRunning -> "Duraklat"
                            state.remainingSeconds < state.sessionSeconds -> "Devam et"
                            else -> "Başla"
                        },
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            TextButton(
                onClick = if (state.isBreak) viewModel::exitBreak else viewModel::startBreak,
                modifier = Modifier.padding(top = 8.dp),
            ) {
                Text(
                    text = if (state.isBreak) "Molayı bitir ve odağa dön" else "5 dk mola ver ☕",
                    color = StudyPurple,
                    fontWeight = FontWeight.Bold,
                )
            }
            Text(
                text = focusMessage(state),
                color = StudyMuted,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}

private fun focusMessage(state: StudyUiState): String {
    if (!state.funMessagesEnabled) return "Sakin ve kararlı devam et."
    return when {
        state.isBreak -> "Su iç, gerin ve ekrana biraz ara ver."
        state.isRunning && state.remainingSeconds < 60 -> "Çizi bitmek üzere! Son bir itiş."
        state.isRunning -> "Harika gidiyorsun, dikkatin sende."
        else -> "Başlamak en zor kısım; ilk dakikayı birlikte verelim."
    }
}

@Composable
private fun StudyTaskPicker(
    state: StudyUiState,
    viewModel: StudyViewModel,
    modifier: Modifier = Modifier,
) {
    StudyCard(modifier = modifier) {
        StudySectionTitle(title = "Bugünkü görevler", subtitle = "Odaklanmak istediğini seç.")
        Spacer(modifier = Modifier.height(10.dp))
        if (state.tasks.isEmpty()) {
            Text("Görev listeni Tasks sayfasından doldur.", color = StudyMuted, style = MaterialTheme.typography.bodyMedium)
        } else {
            state.tasks.forEach { task ->
                val selected = task.id == state.selectedTaskId
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { viewModel.selectTask(task.id) }
                        .background(if (selected) StudyLavender else Color.Transparent)
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(if (selected) StudyPurple else StudyLavenderDeep),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (selected) Box(Modifier.size(8.dp).clip(CircleShape).background(Color.White))
                    }
                    Column(modifier = Modifier.padding(start = 10.dp)) {
                        Text(task.title, color = StudyInk, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text(task.subject, color = StudyMuted, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun StudyFocusTipCard(state: StudyUiState, modifier: Modifier = Modifier) {
    StudyCard(modifier = modifier, containerColor = StudyYellowLight) {
        Text(text = "💡 Küçük bir sır", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(
            text = if (state.stats.streak > 0) {
                "${state.stats.streak} günlük serin var. Bugünü de sayalım!"
            } else {
                "Her oturum bir yıldızdır. İlk yıldızını toplamaya hazır mısın?"
            },
            color = StudyInk,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

@Composable
private fun StudyTasksPage(
    state: StudyUiState,
    viewModel: StudyViewModel,
    modifier: Modifier,
    contentPadding: Dp,
    wide: Boolean,
) {
    var title by rememberSaveable { mutableStateOf("") }
    var subject by rememberSaveable { mutableStateOf("Matematik") }
    val subjects = listOf("Matematik", "İngilizce", "Fen", "Genel")
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding),
    ) {
        StudySectionTitle(
            title = "Görev haritam",
            subtitle = "Yapılacakları küçük parçalara böl, ilerlemeyi kutla.",
            action = { StudyPill("${state.tasks.count { it.done }}/${state.tasks.size} tamam", containerColor = StudyMintLight, contentColor = StudyInk) },
        )
        Spacer(modifier = Modifier.height(20.dp))
        StudyCard(modifier = Modifier.fillMaxWidth(), containerColor = StudyLavender) {
            Text("Yeni bir görev ekle", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(14.dp))
            if (wide) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Ne çalışacaksın?") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                    )
                    Button(
                        onClick = {
                            viewModel.addTask(title, subject)
                            title = ""
                        },
                        enabled = title.isNotBlank(),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = StudyPurple),
                        modifier = Modifier.height(56.dp),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Ekle", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Ne çalışacaksın?") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                )
                Button(
                    onClick = {
                        viewModel.addTask(title, subject)
                        title = ""
                    },
                    enabled = title.isNotBlank(),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = StudyPurple),
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Görevi ekle", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text("Ders", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier.padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                subjects.forEach { item ->
                    FilterChip(
                        selected = subject == item,
                        onClick = { subject = item },
                        label = { Text(item) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = StudyPurple,
                            selectedLabelColor = Color.White,
                        ),
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(20.dp))
        if (state.tasks.isEmpty()) {
            StudyEmptyState(
                emoji = "🗺️",
                title = "Harita boş",
                message = "Yukarıdan ilk görevini ekle ve macera başlasın.",
            )
        } else {
            state.tasks.forEach { task ->
                StudyTaskCard(
                    task = task,
                    onToggle = { viewModel.toggleTask(task.id) },
                    onDelete = { viewModel.deleteTask(task.id) },
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                )
            }
        }
    }
}

@Composable
private fun StudyTaskCard(
    task: StudyTask,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    StudyCard(modifier = modifier, containerColor = if (task.done) StudyMintLight else StudySurface) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onToggle)
                    .background(if (task.done) StudyMint else StudyLavender),
                contentAlignment = Alignment.Center,
            ) {
                if (task.done) Icon(Icons.Rounded.Check, contentDescription = "Tamamla", tint = Color.White, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(
                    text = task.title,
                    color = if (task.done) StudyMuted else StudyInk,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    textDecoration = if (task.done) TextDecoration.LineThrough else TextDecoration.None,
                )
                Text(text = task.subject, color = StudyMuted, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.Delete, contentDescription = "Görevi sil", tint = StudyMuted)
            }
        }
    }
}

@Composable
private fun StudyRewardsPage(
    state: StudyUiState,
    viewModel: StudyViewModel,
    modifier: Modifier,
    contentPadding: Dp,
    wide: Boolean,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding),
    ) {
        StudySectionTitle(
            title = "Ödül köşesi",
            subtitle = "Her odak oturumu seni bir seviye yukarı taşır.",
            action = { StudyPill("⭐ Seviye ${state.stats.level}", containerColor = StudyYellowLight, contentColor = StudyInk) },
        )
        Spacer(modifier = Modifier.height(20.dp))
        if (wide) {
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                StudyCard(modifier = Modifier.weight(1f), containerColor = StudyPurple) {
                    Text("Toplam XP", color = Color.White.copy(alpha = 0.75f), style = MaterialTheme.typography.labelLarge)
                    Text("${state.stats.xp}", color = Color.White, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
                    Text("Seviye ${state.stats.level} yolcusu", color = Color.White.copy(alpha = 0.75f), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
                }
                StudyCard(modifier = Modifier.weight(1f), containerColor = StudyMintLight) {
                    Text("Biriktirdiğin coin", color = StudyMuted, style = MaterialTheme.typography.labelLarge)
                    Text("🪙 ${state.stats.coins}", color = StudyInk, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
                    Text("Odaklandıkça büyüyor", color = StudyMuted, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                StudyCard(containerColor = StudyPurple) {
                    Text("Toplam XP", color = Color.White.copy(alpha = 0.75f), style = MaterialTheme.typography.labelLarge)
                    Text("${state.stats.xp}", color = Color.White, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                }
                StudyCard(containerColor = StudyMintLight) {
                    Text("🪙 ${state.stats.coins} coin", color = StudyInk, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                }
            }
        }
        Spacer(modifier = Modifier.height(18.dp))
        StudyCard(containerColor = StudyYellowLight, modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Seviye ${state.stats.level}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.weight(1f))
                Text("${state.stats.xp % XP_PER_LEVEL}/$XP_PER_LEVEL XP", color = StudyMuted, style = MaterialTheme.typography.labelLarge)
            }
            StudyProgressBar(
                progress = state.stats.levelProgress,
                color = StudyPurple,
                trackColor = Color.White,
                modifier = Modifier.fillMaxWidth().padding(top = 14.dp).height(12.dp),
            )
        }
        Spacer(modifier = Modifier.height(24.dp))
        StudySectionTitle(title = "Rozet koleksiyonu", subtitle = "Kilitli rozetleri açmak için çalışmaya devam et.")
        Spacer(modifier = Modifier.height(12.dp))
        val badges = listOf(
            BadgeData("🌱", "İlk adım", "1 oturum", state.stats.totalSessions >= 1),
            BadgeData("🦸", "Odak ustası", "5 oturum", state.stats.totalSessions >= 5),
            BadgeData("🎯", "Görev kahramanı", "10 görev", state.stats.completedTasks >= 10),
            BadgeData("🔥", "Seri canavarı", "3 gün seri", state.stats.streak >= 3),
        )
        if (wide) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                badges.forEach { badge ->
                    StudyBadgeCard(badge, Modifier.weight(1f))
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                badges.forEach { badge -> StudyBadgeCard(badge, Modifier.fillMaxWidth()) }
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
        StudyCard(modifier = Modifier.fillMaxWidth()) {
            Text("Uygulama hissi", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            SettingsRow(
                title = "Eğlenceli mesajlar",
                subtitle = "Odak anlarında motive edici notlar göster.",
                checked = state.funMessagesEnabled,
                onCheckedChange = viewModel::setFunMessagesEnabled,
            )
            SettingsRow(
                title = "Ses efektleri",
                subtitle = "Başarı anlarını daha keyifli yap.",
                checked = state.soundEnabled,
                onCheckedChange = viewModel::setSoundEnabled,
            )
        }
    }
}

private data class BadgeData(val emoji: String, val title: String, val requirement: String, val unlocked: Boolean)

@Composable
private fun StudyBadgeCard(badge: BadgeData, modifier: Modifier = Modifier) {
    StudyCard(
        modifier = modifier.alpha(if (badge.unlocked) 1f else 0.62f),
        containerColor = if (badge.unlocked) StudyYellowLight else StudyLavender,
    ) {
        Text(text = badge.emoji, fontSize = 30.sp)
        Text(badge.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 12.dp))
        Text(badge.requirement, color = StudyMuted, style = MaterialTheme.typography.bodySmall)
        StudyPill(
            text = if (badge.unlocked) "Açık ✓" else "Kilitli",
            modifier = Modifier.padding(top = 12.dp),
            containerColor = if (badge.unlocked) StudyMintLight else Color.White,
            contentColor = StudyInk,
        )
    }
}

@Composable
private fun SettingsRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = StudyMuted, style = MaterialTheme.typography.bodySmall)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun StudyStatsPage(
    state: StudyUiState,
    modifier: Modifier,
    contentPadding: Dp,
    wide: Boolean,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding),
    ) {
        StudySectionTitle(
            title = "İlerleme defteri",
            subtitle = "Rakamların değil, attığın adımların hikâyesi.",
            action = { StudyPill("📈 Büyüyor", containerColor = StudyBlueLight, contentColor = StudyInk) },
        )
        Spacer(modifier = Modifier.height(20.dp))
        val cards = listOf(
            StatData("⏱️", "${state.stats.totalMinutes}", "toplam dakika", StudyLavender),
            StatData("🚀", "${state.stats.totalSessions}", "odak oturumu", StudyBlueLight),
            StatData("✅", "${state.stats.completedTasks}", "tamamlanan görev", StudyMintLight),
            StatData("🔥", "${state.stats.streak}", "günlük seri", StudyCoralLight),
        )
        if (wide) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                cards.forEach { card -> StudyStatCard(card, Modifier.weight(1f)) }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                cards.forEach { card -> StudyStatCard(card, Modifier.fillMaxWidth()) }
            }
        }
        Spacer(modifier = Modifier.height(18.dp))
        StudyCard(modifier = Modifier.fillMaxWidth()) {
            Text("Son 7 gün", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("Her çubuk bir küçük zafer.", color = StudyMuted, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                studyWeek(state.stats).forEach { day ->
                    StudyDayBar(day.label, day.minutes, Modifier.weight(1f))
                }
            }
        }
        Spacer(modifier = Modifier.height(18.dp))
        StudyCard(modifier = Modifier.fillMaxWidth(), containerColor = StudyMintLight) {
            Text("Bugünün notu 💛", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                text = if (state.stats.totalSessions == 0) {
                    "İlk odak oturumunu tamamladığında burada süper bir not belirecek."
                } else {
                    "${state.stats.totalSessions} oturum ve ${state.stats.totalMinutes} dakika. Kendinle gurur duy!"
                },
                color = StudyInk,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}

private data class StatData(val emoji: String, val value: String, val label: String, val color: Color)

@Composable
private fun StudyStatCard(stat: StatData, modifier: Modifier = Modifier) {
    StudyCard(modifier = modifier, containerColor = stat.color) {
        Text(stat.emoji, fontSize = 26.sp)
        Text(stat.value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 12.dp))
        Text(stat.label, color = StudyMuted, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun StudyDayBar(label: String, minutes: Int, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.height(160.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Bottom,
    ) {
        Text(if (minutes > 0) "$minutes" else "–", color = StudyMuted, style = MaterialTheme.typography.labelSmall)
        Box(
            modifier = Modifier
                .padding(vertical = 8.dp)
                .width(24.dp)
                .height((8 + minutes.coerceAtMost(60) * 1.7f).dp)
                .clip(RoundedCornerShape(8.dp))
                .background(if (minutes > 0) StudyPurple else StudyLavenderDeep),
        )
        Text(label, color = StudyMuted, style = MaterialTheme.typography.labelSmall)
    }
}
