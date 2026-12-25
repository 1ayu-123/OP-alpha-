package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.ScheduleBlockEntity
import com.example.data.local.StickyNoteEntity
import com.example.data.model.StickyZone
import com.example.data.model.SubjectCode
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.statusColors
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.util.TimeUtils

@Composable
fun PlannerBoardScreen(
    scheduleBlocks: List<ScheduleBlockEntity>,
    stickyNotes: List<StickyNoteEntity>,
    onToggleScheduleExecuted: (ScheduleBlockEntity) -> Unit,
    onUpdateScheduleBlock: (Int, String, String) -> Unit,
    onAddStickyNote: (StickyZone, SubjectCode, String, String) -> Unit,
    onMoveStickyZone: (Long, StickyZone) -> Unit,
    onDeleteStickyNote: (Long) -> Unit,
    onOpenVault: () -> Unit,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    if (onBack != null) {
        BackHandler { onBack() }
    }
    var selectedSection by remember { mutableIntStateOf(0) } // 0 = 24h Timeline, 1 = Sticky Board
    var selectedZone by remember { mutableStateOf(StickyZone.RED_ALERT) }
    var editingBlock by remember { mutableStateOf<ScheduleBlockEntity?>(null) }
    var showAddStickyDialog by remember { mutableStateOf(false) }

    val currentHour = remember { TimeUtils.currentHourIndex() }
    val filteredNotes = remember(stickyNotes, selectedZone) {
        stickyNotes.filter { it.zone == selectedZone.name }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = cs.background,
        floatingActionButton = {
            if (selectedSection == 1) {
                FloatingActionButton(
                    onClick = { showAddStickyDialog = true },
                    containerColor = cs.primary,
                    contentColor = cs.onPrimary,
                    modifier = Modifier.testTag("add_sticky_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add sticky intel note")
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = cs.primary)
                        }
                    }
                    SectionHeader(
                        code = "MODULE 04 // TACTICAL OPS",
                        title = "Daily Planner & Sticky Wall",
                        trailingBadge = "${scheduleBlocks.count { it.isExecuted }}/24",
                        badgeColor = cs.primary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Segmented Switch: 24h Timeline vs Sticky Wall
            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = selectedSection == 0,
                        onClick = { selectedSection = 0 },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = cs.primaryContainer,
                            activeContentColor = cs.primary,
                            inactiveContainerColor = cs.surface,
                            inactiveContentColor = cs.onSurfaceVariant
                        )
                    ) {
                        Text("24H TIMELINE", style = MaterialTheme.typography.labelMedium)
                    }
                    SegmentedButton(
                        selected = selectedSection == 1,
                        onClick = { selectedSection = 1 },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = cs.primaryContainer,
                            activeContentColor = cs.primary,
                            inactiveContainerColor = cs.surface,
                            inactiveContentColor = cs.onSurfaceVariant
                        )
                    ) {
                        Text("STICKY WALL", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            // Quick link to Strategy Vault
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenVault() },
                    shape = RoundedCornerShape(8.dp),
                    color = cs.surfaceVariant,
                    border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Shield, contentDescription = null, tint = cs.primary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Open Paper Presentation & Strategy Vault", style = MaterialTheme.typography.bodyMedium, color = cs.onSurface)
                        }
                        StatusBadge("VAULT", cs.primary, cs.primaryContainer)
                    }
                }
            }

            if (selectedSection == 0) {
                items(scheduleBlocks, key = { it.hourIndex }) { block ->
                    val isNow = block.hourIndex == currentHour
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("schedule_block_${block.hourIndex}"),
                        shape = RoundedCornerShape(10.dp),
                        color = if (isNow) cs.surfaceVariant else cs.surface,
                        border = BorderStroke(
                            1.dp,
                            when {
                                block.isExecuted -> cs.secondary.copy(alpha = 0.6f)
                                isNow -> cs.primary
                                else -> cs.outline
                            }
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { onToggleScheduleExecuted(block) },
                                modifier = Modifier.testTag("toggle_schedule_${block.hourIndex}")
                            ) {
                                Icon(
                                    imageVector = if (block.isExecuted) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                    contentDescription = if (block.isExecuted) "Mark pending" else "Mark executed",
                                    tint = if (block.isExecuted) cs.secondary else cs.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = block.timeLabel,
                                        fontFamily = JetBrainsMonoFamily,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isNow) cs.primary else cs.onSurfaceVariant
                                    )
                                    if (isNow) {
                                        StatusBadge("[NOW]", cs.primary, cs.primaryContainer)
                                    }
                                    if (block.isExecuted) {
                                        StatusBadge("[EXECUTED]", cs.secondary, cs.secondaryContainer)
                                    }
                                }
                                Text(
                                    text = block.missionTitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = if (block.isExecuted) cs.onSurfaceVariant else cs.onSurface
                                )
                                Text(
                                    text = "TAG: ${block.subjectTag}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.tertiary
                                )
                            }
                            IconButton(onClick = { editingBlock = block }) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit schedule block", tint = cs.onSurfaceVariant, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            } else {
                // Sticky Zone Filter Tabs
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StickyZone.entries.forEach { zone ->
                            val count = stickyNotes.count { it.zone == zone.name }
                            val selected = selectedZone == zone
                            val accent = when (zone) {
                                StickyZone.RED_ALERT -> cs.error
                                StickyZone.AMBER_INTEL -> cs.primary
                                StickyZone.GREEN_CLEARED -> cs.secondary
                            }
                            FilterChip(
                                selected = selected,
                                onClick = { selectedZone = zone },
                                label = { Text("${zone.badge} ($count)", style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = accent.copy(alpha = 0.2f),
                                    selectedLabelColor = accent,
                                    containerColor = cs.surface,
                                    labelColor = cs.onSurfaceVariant
                                )
                            )
                        }
                    }
                }

                if (filteredNotes.isEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = cs.surface,
                            border = BorderStroke(1.dp, cs.outline)
                        ) {
                            Text(
                                text = "No notes in ${selectedZone.title}. Tap + to pin formulas, weak topics, or pending PYQs.",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    items(filteredNotes, key = { it.id }) { note ->
                        val (fg, bg) = statusColors(selectedZone.badge)
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = bg.copy(alpha = 0.5f),
                            border = BorderStroke(1.dp, fg.copy(alpha = 0.5f))
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    StatusBadge("${selectedZone.badge} · ${note.subjectCode}", fg, bg)
                                    IconButton(onClick = { onDeleteStickyNote(note.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete note", tint = cs.error, modifier = Modifier.size(18.dp))
                                    }
                                }
                                Text(
                                    text = note.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = cs.onSurface
                                )
                                if (note.body.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = note.body,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    StickyZone.entries.filter { it != selectedZone }.forEach { dest ->
                                        TextButton(onClick = { onMoveStickyZone(note.id, dest) }) {
                                            Text(
                                                text = "→ ${dest.name.substringBefore("_")}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = when (dest) {
                                                    StickyZone.RED_ALERT -> cs.error
                                                    StickyZone.AMBER_INTEL -> cs.primary
                                                    StickyZone.GREEN_CLEARED -> cs.secondary
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(76.dp)) }
        }
    }

    editingBlock?.let { blk ->
        var title by remember(blk.hourIndex) { mutableStateOf(blk.missionTitle) }
        var tag by remember(blk.hourIndex) { mutableStateOf(blk.subjectTag) }
        AlertDialog(
            onDismissRequest = { editingBlock = null },
            containerColor = cs.surfaceVariant,
            title = { Text("EDIT BLOCK ${blk.timeLabel}", style = MaterialTheme.typography.titleSmall, color = cs.primary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Mission Objective") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = cs.primary, unfocusedBorderColor = cs.outline),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = tag,
                        onValueChange = { tag = it },
                        label = { Text("Subject Tag (e.g., ALG, SCI-1)") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = cs.primary, unfocusedBorderColor = cs.outline),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateScheduleBlock(blk.hourIndex, title, tag)
                        editingBlock = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = cs.primary, contentColor = cs.onPrimary)
                ) { Text("SAVE", style = MaterialTheme.typography.labelLarge) }
            },
            dismissButton = {
                TextButton(onClick = { editingBlock = null }) { Text("CANCEL", style = MaterialTheme.typography.labelLarge) }
            }
        )
    }

    if (showAddStickyDialog) {
        var title by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        var zone by remember { mutableStateOf(selectedZone) }
        var subj by remember { mutableStateOf(SubjectCode.ALGEBRA) }
        AlertDialog(
            onDismissRequest = { showAddStickyDialog = false },
            containerColor = cs.surfaceVariant,
            title = { Text("PIN INTEL STICKY NOTE", style = MaterialTheme.typography.titleSmall, color = cs.primary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Headline *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = body,
                        onValueChange = { body = it },
                        label = { Text("Formula / Task / Mistake Detail") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StickyZone.entries.forEach { z ->
                            FilterChip(
                                selected = zone == z,
                                onClick = { zone = z },
                                label = { Text(z.name.substringBefore("_"), style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SubjectCode.entries.forEach { s ->
                            FilterChip(
                                selected = subj == s,
                                onClick = { subj = s },
                                label = { Text(s.shortLabel, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddStickyNote(zone, subj, title, body)
                        selectedZone = zone
                        showAddStickyDialog = false
                    },
                    enabled = title.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = cs.primary, contentColor = cs.onPrimary)
                ) { Text("PIN NOTE", style = MaterialTheme.typography.labelLarge) }
            },
            dismissButton = {
                TextButton(onClick = { showAddStickyDialog = false }) { Text("CANCEL", style = MaterialTheme.typography.labelLarge) }
            }
        )
    }
}
