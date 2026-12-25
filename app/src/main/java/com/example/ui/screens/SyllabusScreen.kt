package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.example.data.local.SyllabusChapterEntity
import com.example.data.model.ChapterStatus
import com.example.data.model.SubjectCode
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.TacticalCard
import com.example.ui.components.TacticalProgressBar
import com.example.ui.components.statusColors
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.RadarSlate
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateElevated
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TacticalAmberContainer
import com.example.ui.theme.TerminalEmerald
import com.example.ui.theme.TerminalEmeraldContainer
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun SyllabusScreen(
    syllabus: List<SyllabusChapterEntity>,
    overallPercent: Int,
    onCycleStatus: (SyllabusChapterEntity) -> Unit,
    onSaveNotes: (Long, String) -> Unit,
    onDeployTapasya: (SubjectCode, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedSubject by remember { mutableStateOf(SubjectCode.ALGEBRA) }
    var searchQuery by remember { mutableStateOf("") }
    var editingChapter by remember { mutableStateOf<SyllabusChapterEntity?>(null) }

    val subjectChapters = remember(syllabus, selectedSubject, searchQuery) {
        syllabus.filter { ch ->
            val matchSubject = if (searchQuery.isBlank()) ch.subjectCode == selectedSubject.name else true
            val matchQuery = searchQuery.isBlank() ||
                ch.title.contains(searchQuery, ignoreCase = true) ||
                ch.topics.contains(searchQuery, ignoreCase = true)
            matchSubject && matchQuery
        }
    }

    val currentSubjectList = remember(syllabus, selectedSubject) {
        syllabus.filter { it.subjectCode == selectedSubject.name }
    }
    val subjectPercent = remember(currentSubjectList) {
        if (currentSubjectList.isEmpty()) 0
        else {
            val pts = currentSubjectList.sumOf {
                when (it.status) {
                    ChapterStatus.MASTERED.name -> 100
                    ChapterStatus.IN_PROGRESS.name -> 45
                    else -> 0
                }
            }
            pts / currentSubjectList.size
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                code = "MODULE 02 // MAHARASHTRA SSC",
                title = "Syllabus Intel Tracker",
                trailingBadge = "$overallPercent% CLEAR",
                badgeColor = TerminalEmerald
            )
        }

        // Subject selector tabs
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SubjectCode.entries.forEach { subj ->
                    val isSelected = selectedSubject == subj && searchQuery.isBlank()
                    val isPractical = subj == SubjectCode.PRACTICAL
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            selectedSubject = subj
                            searchQuery = ""
                        },
                        label = {
                            Text(
                                text = if (isPractical) "PRAC / ORAL" else subj.shortLabel,
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = if (isPractical) TacticalAmberContainer else TerminalEmeraldContainer,
                            selectedLabelColor = if (isPractical) TacticalAmber else TerminalEmerald,
                            containerColor = RadarSlate,
                            labelColor = TextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = SlateBorder,
                            selectedBorderColor = if (isPractical) TacticalAmber else TerminalEmerald
                        ),
                        modifier = Modifier.testTag("subject_tab_${subj.shortLabel}")
                    )
                }
            }
        }

        // Subject Progress Summary Card
        item {
            TacticalCard(borderColor = SlateBorder) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (searchQuery.isBlank()) selectedSubject.displayName else "SEARCH RESULTS",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = if (selectedSubject == SubjectCode.PRACTICAL) {
                                "Deadline: Jan 25, 2027 · Practicals, Journals & Orals"
                            } else {
                                "${currentSubjectList.count { it.status == ChapterStatus.MASTERED.name }} mastered · ${currentSubjectList.count { it.status == ChapterStatus.IN_PROGRESS.name }} active · ${currentSubjectList.size} total"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    StatusBadge(
                        text = "$subjectPercent%",
                        accentColor = if (subjectPercent >= 75) TerminalEmerald else TacticalAmber,
                        containerColor = if (subjectPercent >= 75) TerminalEmeraldContainer else TacticalAmberContainer
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                TacticalProgressBar(
                    progress = subjectPercent / 100f,
                    color = if (subjectPercent >= 75) TerminalEmerald else TacticalAmber
                )
            }
        }

        // Search input
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search any chapter or topic...", style = MaterialTheme.typography.bodyMedium) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = TacticalAmber) },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = TacticalAmber,
                    unfocusedBorderColor = SlateBorder,
                    focusedContainerColor = RadarSlate,
                    unfocusedContainerColor = RadarSlate,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                modifier = Modifier.fillMaxWidth().testTag("syllabus_search_input")
            )
        }

        // Chapter List
        items(subjectChapters, key = { it.id }) { chapter ->
            val status = runCatching { ChapterStatus.valueOf(chapter.status) }.getOrDefault(ChapterStatus.UNEXPLORED)
            val subj = runCatching { SubjectCode.valueOf(chapter.subjectCode) }.getOrDefault(SubjectCode.ALGEBRA)
            val (fg, bg) = statusColors(status.badge)

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("chapter_card_${chapter.id}"),
                shape = RoundedCornerShape(10.dp),
                color = RadarSlate,
                border = BorderStroke(1.dp, if (status == ChapterStatus.MASTERED) TerminalEmerald.copy(alpha = 0.45f) else SlateBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${subj.shortLabel}-${String.format("%02d", chapter.chapterNumber)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TacticalAmber
                        )
                        StatusBadge(
                            text = status.badge,
                            accentColor = fg,
                            containerColor = bg,
                            modifier = Modifier
                                .clickable { onCycleStatus(chapter) }
                                .testTag("chapter_status_${chapter.id}")
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = chapter.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = chapter.topics,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (chapter.notes.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "NOTE: ${chapter.notes}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TacticalAmber,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { editingChapter = chapter }) {
                                Icon(
                                    imageVector = Icons.Default.EditNote,
                                    contentDescription = "Edit chapter notes",
                                    tint = TextSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Text(
                                text = "Tap badge to toggle",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                        TextButton(
                            onClick = { onDeployTapasya(subj, chapter.title) }
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayCircle,
                                contentDescription = null,
                                tint = TerminalEmerald,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("TAPASYA", style = MaterialTheme.typography.labelMedium, color = TerminalEmerald)
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    editingChapter?.let { ch ->
        var noteText by remember(ch.id) { mutableStateOf(ch.notes) }
        AlertDialog(
            onDismissRequest = { editingChapter = null },
            containerColor = SlateElevated,
            title = {
                Text("FIELD NOTES // ${ch.title}", style = MaterialTheme.typography.titleSmall, color = TacticalAmber)
            },
            text = {
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("Formulas, weak areas, PYQ tips") },
                    minLines = 3,
                    maxLines = 6,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = TacticalAmber,
                        unfocusedBorderColor = SlateBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveNotes(ch.id, noteText)
                        editingChapter = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TacticalAmber, contentColor = ObsidianBg)
                ) {
                    Text("SAVE INTEL", style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingChapter = null }) {
                    Text("CANCEL", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                }
            }
        )
    }
}
