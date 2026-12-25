package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.FocusSessionEntity
import com.example.data.local.SyllabusChapterEntity
import com.example.data.model.FocusMode
import com.example.data.model.MissionThemeMode
import com.example.data.model.SubjectCode
import com.example.ui.components.FocusMusicDeck
import com.example.ui.components.MandalaFocusTimer
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.TacticalCard
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalMissionTheme
import com.example.ui.viewmodel.TimerState
import com.example.util.TimeUtils

@Composable
fun TapasyaScreen(
    timerState: TimerState,
    syllabus: List<SyllabusChapterEntity>,
    sessions: List<FocusSessionEntity>,
    onSelectMode: (FocusMode) -> Unit,
    onSetMission: (SubjectCode, String) -> Unit,
    onToggleRunning: () -> Unit,
    onReset: () -> Unit,
    onCompleteNow: () -> Unit,
    onSubmitDebrief: (String, Boolean) -> Unit,
    onDismissDebrief: () -> Unit,
    onDeleteSession: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val themeMode = LocalMissionTheme.current
    var showMissionPicker by remember { mutableStateOf(false) }

    val progress = if (timerState.totalSeconds > 0) {
        1f - (timerState.remainingSeconds.toFloat() / timerState.totalSeconds.toFloat())
    } else 0f

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(cs.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header
        item {
            SectionHeader(
                code = if (themeMode == MissionThemeMode.SPACE_MISSION) "MODULE 03 // ORBITAL MANDALA" else "MODULE 03 // MANDALA × R&AW",
                title = "Tapasya Focus Engine",
                trailingBadge = if (timerState.isRestPhase) "[REST CYCLE]" else if (timerState.isRunning) "[LOCKED IN]" else "[STANDBY]",
                badgeColor = if (timerState.isRestPhase) cs.secondary else cs.primary
            )
        }

        // Focus Mode selector cards
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FocusMode.entries.forEach { mode ->
                    val selected = timerState.mode == mode
                    Surface(
                        modifier = Modifier
                            .width(154.dp)
                            .clickable { onSelectMode(mode) }
                            .testTag("focus_mode_${mode.code}"),
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) cs.primaryContainer else cs.surface,
                        border = BorderStroke(1.dp, if (selected) cs.primary else cs.outline)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = mode.code,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) cs.primary else cs.onSurfaceVariant
                            )
                            Text(
                                text = mode.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = cs.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = mode.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Active Mission Link Pill
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showMissionPicker = true }
                    .testTag("tapasya_mission_picker"),
                shape = RoundedCornerShape(10.dp),
                color = cs.surface,
                border = BorderStroke(1.dp, cs.outline)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ACTIVE MISSION LINK // ${timerState.linkedSubject.shortLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.primary
                        )
                        Text(
                            text = timerState.linkedChapter.ifBlank { "Tap to link subject & chapter" },
                            style = MaterialTheme.typography.titleMedium,
                            color = cs.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.SwapHoriz,
                        contentDescription = "Change active mission",
                        tint = cs.secondary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        // Centerpiece Mandala Art x Tactical Timer
        item {
            TacticalCard(
                borderColor = if (timerState.isRunning) cs.primary.copy(alpha = 0.65f) else cs.outline,
                backgroundColor = cs.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    MandalaFocusTimer(
                        progress = progress,
                        isRunning = timerState.isRunning,
                        isRestPhase = timerState.isRestPhase,
                        modifier = Modifier.fillMaxWidth(0.92f)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (timerState.isRestPhase) "RECOVERY" else timerState.mode.code,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (timerState.isRestPhase) cs.secondary else cs.primary,
                                letterSpacing = 1.4.sp
                            )
                            Text(
                                text = TimeUtils.formatDuration(timerState.remainingSeconds),
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = if (timerState.remainingSeconds >= 3600L) 26.sp else 34.sp,
                                color = cs.onSurface
                            )
                            Text(
                                text = if (timerState.isRunning) {
                                    if (themeMode == MissionThemeMode.SPACE_MISSION) "ORBIT LOCK" else "TAPASYA LIVE"
                                } else "READY",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Timer Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onReset,
                        border = BorderStroke(1.dp, cs.outline),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                        modifier = Modifier.testTag("timer_reset_button")
                    ) {
                        Icon(Icons.Default.Replay, contentDescription = "Reset timer", tint = cs.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    }

                    Button(
                        onClick = onToggleRunning,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("timer_play_pause_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (timerState.isRunning) cs.error else cs.primary,
                            contentColor = if (timerState.isRunning) cs.onError else cs.onPrimary
                        ),
                        contentPadding = PaddingValues(vertical = 12.dp)
                    ) {
                        Icon(
                            imageVector = if (timerState.isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (timerState.isRunning) "PAUSE" else "INITIATE",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    OutlinedButton(
                        onClick = onCompleteNow,
                        border = BorderStroke(1.dp, cs.secondary.copy(alpha = 0.65f)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                        modifier = Modifier.testTag("timer_log_button")
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = "Complete and log session", tint = cs.secondary, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // Focus Music & Offline Ambient Soundscapes Deck
        item {
            FocusMusicDeck()
        }

        // Session Log Header
        item {
            SectionHeader(
                code = "PERSISTENT DEBRIEF LOG",
                title = "Completed Missions (${sessions.size})",
                trailingBadge = "${sessions.sumOf { it.durationMinutes }}m",
                badgeColor = cs.secondary
            )
        }

        if (sessions.isEmpty()) {
            item {
                TacticalCard(backgroundColor = cs.surface, borderColor = cs.outline) {
                    Text(
                        text = "No Tapasya sessions logged yet. Start a recon block above to earn XP and build your streak.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
            }
        } else {
            items(sessions, key = { it.id }) { session ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = cs.surface,
                    border = BorderStroke(1.dp, cs.outline)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                StatusBadge(
                                    text = "+${session.durationMinutes}m",
                                    accentColor = cs.secondary,
                                    containerColor = cs.secondaryContainer
                                )
                                Text(
                                    text = "${session.modeCode} · ${TimeUtils.formatShortTimestamp(session.completedAt)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = session.chapterTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = cs.onSurface
                            )
                            Text(
                                text = session.debriefNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onDeleteSession(session.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete session log", tint = cs.error, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (showMissionPicker) {
        MissionLinkDialog(
            currentSubject = timerState.linkedSubject,
            syllabus = syllabus,
            onDismiss = { showMissionPicker = false },
            onSelect = { subj, chTitle ->
                onSetMission(subj, chTitle)
                showMissionPicker = false
            }
        )
    }

    if (timerState.showDebriefDialog) {
        var debrief by remember { mutableStateOf("") }
        val estXp = timerState.pendingMinutesToLog * 2 + when (timerState.mode) {
            FocusMode.MOCK_80 -> 150
            FocusMode.MOCK_40 -> 90
            FocusMode.DEEP_INTERROGATION -> 35
            FocusMode.STANDARD_RECON -> 15
        }
        AlertDialog(
            onDismissRequest = onDismissDebrief,
            containerColor = cs.surfaceVariant,
            title = {
                Text("INTEL DEBRIEF // +$estXp XP", style = MaterialTheme.typography.titleSmall, color = cs.primary)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${timerState.pendingMinutesToLog}m logged for ${timerState.linkedChapter}",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = debrief,
                        onValueChange = { debrief = it },
                        label = { Text("What was learned / mistakes caught?") },
                        minLines = 3,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = cs.primary,
                            unfocusedBorderColor = cs.outline,
                            focusedTextColor = cs.onSurface,
                            unfocusedTextColor = cs.onSurface
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("debrief_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { onSubmitDebrief(debrief, timerState.mode.restMinutes > 0) },
                    colors = ButtonDefaults.buttonColors(containerColor = cs.primary, contentColor = cs.onPrimary),
                    modifier = Modifier.testTag("submit_debrief_button")
                ) {
                    Text(
                        text = if (timerState.mode.restMinutes > 0) "LOG & REST" else "LOG INTEL",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissDebrief) {
                    Text("SKIP", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
                }
            }
        )
    }
}

@Composable
private fun MissionLinkDialog(
    currentSubject: SubjectCode,
    syllabus: List<SyllabusChapterEntity>,
    onDismiss: () -> Unit,
    onSelect: (SubjectCode, String) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    var selectedSubj by remember { mutableStateOf(currentSubject) }
    val chapters = remember(syllabus, selectedSubj) {
        syllabus.filter { it.subjectCode == selectedSubj.name }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = cs.surfaceVariant,
        title = {
            Text("SELECT ACTIVE MISSION", style = MaterialTheme.typography.titleSmall, color = cs.primary)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SubjectCode.entries.forEach { subj ->
                        FilterChip(
                            selected = selectedSubj == subj,
                            onClick = { selectedSubj = subj },
                            label = { Text(subj.shortLabel, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = cs.primaryContainer,
                                selectedLabelColor = cs.primary
                            )
                        )
                    }
                }
                LazyColumn(
                    modifier = Modifier.height(220.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(chapters, key = { it.id }) { ch ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(selectedSubj, ch.title) },
                            shape = RoundedCornerShape(6.dp),
                            color = cs.surface,
                            border = BorderStroke(1.dp, cs.outline)
                        ) {
                            Text(
                                text = "${ch.chapterNumber}. ${ch.title}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = cs.onSurface,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("CLOSE", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
            }
        }
    )
}
