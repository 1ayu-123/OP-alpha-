package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ChapterStatus
import com.example.data.model.RadarBlip
import com.example.data.model.RadarBlipSource
import com.example.data.model.RadarThreatLevel
import com.example.data.model.StickyZone
import com.example.data.model.SubjectCode
import com.example.ui.components.LiveSignalDot
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.TacticalCard
import com.example.ui.components.TacticalRadarScope
import com.example.ui.components.statusColors
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AlertCrimsonContainer
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.RadarSlate
import com.example.ui.theme.ReconCyan
import com.example.ui.theme.ReconCyanContainer
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateElevated
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TacticalAmberContainer
import com.example.ui.theme.TerminalEmerald
import com.example.ui.theme.TerminalEmeraldContainer
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.CommandUiState
import java.util.Locale

private enum class RadarFilter(val label: String) {
    ALL("ALL"),
    CUSTOM("CUSTOM"),
    CRITICAL("CRITICAL"),
    ACTIVE("HIGH/ACTIVE"),
    SECURED("SECURED")
}

@Composable
fun RadarScreen(
    uiState: CommandUiState,
    selectedBlipId: String?,
    onSelectBlip: (String?) -> Unit,
    onAddTrack: (String, String, SubjectCode, RadarThreatLevel, Float?, String) -> Unit,
    onPingTrack: (Long) -> Unit,
    onUpdateTrackThreat: (Long, RadarThreatLevel) -> Unit,
    onDeleteTrack: (Long) -> Unit,
    onCycleChapterStatus: (Long) -> Unit,
    onMoveStickyZone: (Long, StickyZone) -> Unit,
    onDeployTapasya: (SubjectCode, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeFilter by remember { mutableStateOf(RadarFilter.ALL) }
    var sectorFilter by remember { mutableStateOf<SubjectCode?>(null) }
    var sweepEnabled by remember { mutableStateOf(true) }
    var sweepSpeed by remember { mutableFloatStateOf(1f) }
    var showAddDialog by remember { mutableStateOf(false) }

    val filteredBlips = remember(uiState.radarBlips, activeFilter, sectorFilter) {
        uiState.radarBlips.filter { blip ->
            val matchFilter = when (activeFilter) {
                RadarFilter.ALL -> true
                RadarFilter.CUSTOM -> blip.source == RadarBlipSource.CUSTOM_TRACK
                RadarFilter.CRITICAL -> blip.threat == RadarThreatLevel.CRITICAL
                RadarFilter.ACTIVE -> blip.threat == RadarThreatLevel.HIGH
                RadarFilter.SECURED -> blip.threat == RadarThreatLevel.SECURED
            }
            val matchSector = sectorFilter == null || blip.subjectCode == sectorFilter
            matchFilter && matchSector
        }.sortedWith(compareBy({ it.threat.ordinal }, { it.radiusFraction }))
    }

    val selectedBlip = remember(uiState.radarBlips, selectedBlipId) {
        uiState.radarBlips.find { it.id == selectedBlipId }
    }

    val criticalCount = uiState.radarBlips.count { it.threat == RadarThreatLevel.CRITICAL }
    val highCount = uiState.radarBlips.count { it.threat == RadarThreatLevel.HIGH }
    val customCount = uiState.radarBlips.count { it.source == RadarBlipSource.CUSTOM_TRACK }
    val securedCount = uiState.radarBlips.count { it.threat == RadarThreatLevel.SECURED }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = ObsidianBg,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = TacticalAmber,
                contentColor = ObsidianBg,
                modifier = Modifier.testTag("add_radar_track_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add custom radar target")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            LiveSignalDot(color = if (sweepEnabled) TerminalEmerald else TacticalAmber)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (sweepEnabled) "RADAR SWEEP ACTIVE · ${sweepSpeed.toInt()}X" else "RADAR STANDBY",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (sweepEnabled) TerminalEmerald else TacticalAmber
                            )
                        }
                        Text(
                            text = "Tactical Tracking Radar",
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { sweepSpeed = if (sweepSpeed >= 2f) 1f else 2f },
                            modifier = Modifier.testTag("radar_speed_button")
                        ) {
                            Text(
                                text = "${sweepSpeed.toInt()}X",
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = TacticalAmber
                            )
                        }
                        IconButton(
                            onClick = { sweepEnabled = !sweepEnabled },
                            modifier = Modifier.testTag("radar_pause_button")
                        ) {
                            Icon(
                                imageVector = if (sweepEnabled) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (sweepEnabled) "Pause radar sweep" else "Resume radar sweep",
                                tint = TerminalEmerald
                            )
                        }
                    }
                }
            }

            // Signal Counters Strip
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RadarCountPill("CRIT", criticalCount, AlertCrimson, Modifier.weight(1f))
                    RadarCountPill("HIGH", highCount, TacticalAmber, Modifier.weight(1f))
                    RadarCountPill("TRACKS", customCount, ReconCyan, Modifier.weight(1f))
                    RadarCountPill("CLEAR", securedCount, TerminalEmerald, Modifier.weight(1f))
                }
            }

            // Radar Scope Container
            item {
                TacticalCard(
                    borderColor = if (selectedBlip != null) TacticalAmber.copy(alpha = 0.65f) else SlateBorder,
                    backgroundColor = RadarSlate,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "AZIMUTH 000°–359° · ${filteredBlips.size} SIGNALS",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        StatusBadge(
                            text = if (selectedBlip != null) "[TARGET LOCKED]" else "[SCANNING]",
                            accentColor = if (selectedBlip != null) TacticalAmber else TerminalEmerald,
                            containerColor = if (selectedBlip != null) TacticalAmberContainer else TerminalEmeraldContainer
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    TacticalRadarScope(
                        blips = filteredBlips,
                        selectedBlipId = selectedBlipId,
                        onBlipSelected = { onSelectBlip(it?.id) },
                        sweepEnabled = sweepEnabled,
                        sweepSpeedMultiplier = sweepSpeed,
                        showLabels = true,
                        alertMode = activeFilter == RadarFilter.CRITICAL
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        LegendItem("Chapter", TerminalEmerald, "●")
                        LegendItem("Alert", AlertCrimson, "▲")
                        LegendItem("Track", ReconCyan, "◆")
                    }
                }
            }

            // Target Lock Dossier Card (animated when a blip is selected!)
            item {
                AnimatedVisibility(visible = selectedBlip != null) {
                    selectedBlip?.let { blip ->
                        TargetLockCard(
                            blip = blip,
                            onPing = {
                                if (blip.source == RadarBlipSource.CUSTOM_TRACK) {
                                    onPingTrack(blip.entityId)
                                }
                            },
                            onAdvanceStatus = {
                                when (blip.source) {
                                    RadarBlipSource.CUSTOM_TRACK -> {
                                        val nextThreat = when (blip.threat) {
                                            RadarThreatLevel.CRITICAL -> RadarThreatLevel.HIGH
                                            RadarThreatLevel.HIGH -> RadarThreatLevel.MODERATE
                                            RadarThreatLevel.MODERATE -> RadarThreatLevel.SECURED
                                            RadarThreatLevel.SECURED -> RadarThreatLevel.CRITICAL
                                        }
                                        onUpdateTrackThreat(blip.entityId, nextThreat)
                                    }
                                    RadarBlipSource.SYLLABUS -> onCycleChapterStatus(blip.entityId)
                                    RadarBlipSource.STICKY_NOTE -> {
                                        val nextZone = when (blip.statusBadge) {
                                            StickyZone.RED_ALERT.badge -> StickyZone.AMBER_INTEL
                                            StickyZone.AMBER_INTEL.badge -> StickyZone.GREEN_CLEARED
                                            else -> StickyZone.RED_ALERT
                                        }
                                        onMoveStickyZone(blip.entityId, nextZone)
                                    }
                                }
                            },
                            onDeployTapasya = {
                                onDeployTapasya(blip.subjectCode, blip.title)
                            },
                            onDelete = if (blip.source == RadarBlipSource.CUSTOM_TRACK) {
                                { onDeleteTrack(blip.entityId) }
                            } else null
                        )
                    }
                }
            }

            // Filter Chips
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RadarFilter.entries.forEach { filter ->
                            val selected = activeFilter == filter
                            FilterChip(
                                selected = selected,
                                onClick = { activeFilter = filter },
                                label = { Text(filter.label, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = TacticalAmberContainer,
                                    selectedLabelColor = TacticalAmber,
                                    containerColor = RadarSlate,
                                    labelColor = TextSecondary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = SlateBorder,
                                    selectedBorderColor = TacticalAmber.copy(alpha = 0.6f)
                                )
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = sectorFilter == null,
                            onClick = { sectorFilter = null },
                            label = { Text("ALL SECTORS", style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = TerminalEmeraldContainer,
                                selectedLabelColor = TerminalEmerald,
                                containerColor = ObsidianBg,
                                labelColor = TextSecondary
                            )
                        )
                        SubjectCode.entries.forEach { sector ->
                            val selected = sectorFilter == sector
                            FilterChip(
                                selected = selected,
                                onClick = { sectorFilter = if (selected) null else sector },
                                label = { Text(sector.shortLabel, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = TerminalEmeraldContainer,
                                    selectedLabelColor = TerminalEmerald,
                                    containerColor = ObsidianBg,
                                    labelColor = TextSecondary
                                )
                            )
                        }
                    }
                }
            }

            // Tracked Contacts Manifest
            item {
                SectionHeader(
                    code = "SIGNAL MANIFEST",
                    title = "Tracked Contacts (${filteredBlips.size})",
                    badgeColor = ReconCyan
                )
            }

            if (filteredBlips.isEmpty()) {
                item {
                    TacticalCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Default.Radar, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(32.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("No radar contacts match this filter.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                    }
                }
            } else {
                items(filteredBlips.take(35), key = { it.id }) { blip ->
                    val isLocked = blip.id == selectedBlipId
                    val (fg, bg) = statusColors(blip.statusBadge)
                    val bearing = String.format(Locale.US, "%03.0f°", blip.angleDeg)
                    val distKm = String.format(Locale.US, "%.1f", blip.radiusFraction * 100f)

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectBlip(blip.id) }
                            .testTag("radar_contact_${blip.id}"),
                        shape = RoundedCornerShape(8.dp),
                        color = if (isLocked) SlateElevated else RadarSlate,
                        border = BorderStroke(1.dp, if (isLocked) TacticalAmber else SlateBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .width(56.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(ObsidianBg)
                                    .padding(vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(bearing, fontFamily = JetBrainsMonoFamily, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (isLocked) TacticalAmber else ReconCyan)
                                Text("R$distKm", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${blip.callsign} · ${blip.title}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${blip.subjectCode.shortLabel} · ${blip.lastPingLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            StatusBadge(text = blip.statusBadge, accentColor = fg, containerColor = bg)
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(72.dp)) }
        }
    }

    if (showAddDialog) {
        AddRadarTrackDialog(
            onDismiss = { showAddDialog = false },
            onSave = { callsign, title, subject, threat, notes ->
                onAddTrack(callsign, title, subject, threat, null, notes)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun RadarCountPill(label: String, count: Int, accent: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = RadarSlate,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = count.toString().padStart(2, '0'),
                fontFamily = JetBrainsMonoFamily,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = accent
            )
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1)
        }
    }
}

@Composable
private fun LegendItem(label: String, color: Color, symbol: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(symbol, color = color, fontSize = 11.sp)
        Spacer(modifier = Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    }
}

@Composable
private fun TargetLockCard(
    blip: RadarBlip,
    onPing: () -> Unit,
    onAdvanceStatus: () -> Unit,
    onDeployTapasya: () -> Unit,
    onDelete: (() -> Unit)?
) {
    val (fg, bg) = statusColors(blip.statusBadge)
    val bearing = String.format(Locale.US, "%03.1f°", blip.angleDeg)
    val range = String.format(Locale.US, "%.0f%%", blip.radiusFraction * 100f)

    TacticalCard(
        borderColor = TacticalAmber,
        backgroundColor = SlateElevated,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.GpsFixed, contentDescription = null, tint = TacticalAmber, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "${blip.callsign} · BRG $bearing · RNG $range",
                    style = MaterialTheme.typography.labelSmall,
                    color = TacticalAmber
                )
            }
            if (onDelete != null) {
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Remove target track", tint = AlertCrimson, modifier = Modifier.size(18.dp))
                }
            }
        }
        Text(
            text = blip.title,
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = blip.detail,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatusBadge(text = blip.statusBadge, accentColor = fg, containerColor = bg)
            StatusBadge(text = blip.subjectCode.shortLabel, accentColor = ReconCyan, containerColor = ReconCyanContainer)
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onAdvanceStatus,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = TacticalAmber, contentColor = ObsidianBg),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
            ) {
                Text("UPDATE", style = MaterialTheme.typography.labelMedium, maxLines = 1)
            }
            if (blip.source == RadarBlipSource.CUSTOM_TRACK) {
                OutlinedButton(
                    onClick = onPing,
                    border = BorderStroke(1.dp, ReconCyan),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                ) {
                    Text("PING", style = MaterialTheme.typography.labelMedium, color = ReconCyan)
                }
            }
            OutlinedButton(
                onClick = onDeployTapasya,
                modifier = Modifier.weight(1f),
                border = BorderStroke(1.dp, TerminalEmerald),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
            ) {
                Icon(Icons.Default.Timer, contentDescription = null, tint = TerminalEmerald, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("FOCUS", style = MaterialTheme.typography.labelMedium, color = TerminalEmerald, maxLines = 1)
            }
        }
    }
}

@Composable
private fun AddRadarTrackDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, SubjectCode, RadarThreatLevel, String) -> Unit
) {
    var callsign by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var selectedSubject by remember { mutableStateOf(SubjectCode.SCIENCE_1) }
    var selectedThreat by remember { mutableStateOf(RadarThreatLevel.CRITICAL) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = TacticalAmber,
        unfocusedBorderColor = SlateBorder,
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary,
        focusedLabelColor = TacticalAmber,
        unfocusedLabelColor = TextSecondary
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SlateElevated,
        title = {
            Text("ACQUIRE RADAR TARGET", style = MaterialTheme.typography.titleSmall, color = TacticalAmber)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Target Objective *") },
                    placeholder = { Text("e.g., Lenses Ray Diagrams") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth().testTag("track_title_input")
                )
                OutlinedTextField(
                    value = callsign,
                    onValueChange = { callsign = it },
                    label = { Text("Callsign (Optional)") },
                    placeholder = { Text("TRK-05") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("SUBJECT SECTOR", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SubjectCode.entries.forEach { subj ->
                        FilterChip(
                            selected = selectedSubject == subj,
                            onClick = { selectedSubject = subj },
                            label = { Text(subj.shortLabel, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Text("THREAT RING (PROXIMITY)", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RadarThreatLevel.entries.forEach { level ->
                        FilterChip(
                            selected = selectedThreat == level,
                            onClick = { selectedThreat = level },
                            label = { Text(level.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Intel Notes") },
                    colors = fieldColors,
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(callsign, title, selectedSubject, selectedThreat, notes) },
                enabled = title.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = TacticalAmber, contentColor = ObsidianBg),
                modifier = Modifier.testTag("save_track_button")
            ) {
                Text("TRACK TARGET", style = MaterialTheme.typography.labelLarge)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCEL", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
            }
        }
    )
}
