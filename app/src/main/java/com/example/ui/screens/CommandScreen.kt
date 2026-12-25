package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.data.model.CharacterClass
import com.example.data.model.CountdownSnapshot
import com.example.data.model.MissionThemeMode
import com.example.data.model.RadarThreatLevel
import com.example.data.model.StickyZone
import com.example.ui.components.LiveSignalDot
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.TacticalCard
import com.example.ui.components.TacticalProgressBar
import com.example.ui.components.TacticalRadarScope
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalMissionTheme
import com.example.ui.viewmodel.CommandUiState
import java.util.Locale

@Composable
fun CommandScreen(
    uiState: CommandUiState,
    phase1: CountdownSnapshot,
    phase2: CountdownSnapshot,
    liveClock: String,
    onOpenRadar: () -> Unit,
    onOpenVault: () -> Unit,
    onOpenOps: () -> Unit,
    onOpenAi: () -> Unit,
    onOpenSyllabus: () -> Unit,
    onOpenTapasya: () -> Unit,
    onToggleSound: () -> Unit,
    onSelectClass: (CharacterClass) -> Unit,
    onUpdateCallsign: (String) -> Unit,
    onSetThemeMode: (MissionThemeMode) -> Unit,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    onResetAll: () -> Unit,
    cloudEmail: String? = null,
    onSignOut: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val themeMode = LocalMissionTheme.current
    val isSpace = themeMode == MissionThemeMode.SPACE_MISSION
    val heroRes = if (isSpace) R.drawable.img_space_hero_1798209632563 else R.drawable.img_command_hero_1798209396955

    var showResetConfirm by remember { mutableStateOf(false) }
    var showCharacterDialog by remember { mutableStateOf(false) }

    val previewPainter = if (LocalInspectionMode.current) painterResource(heroRes) else null

    val criticalAlerts = remember(uiState.stickyNotes, uiState.radarTracks) {
        val fromSticky = uiState.stickyNotes
            .filter { it.zone == StickyZone.RED_ALERT.name }
            .map { Triple("ALERT", it.title, it.subjectCode) }
        val fromTracks = uiState.radarTracks
            .filter { it.threatLevel == RadarThreatLevel.CRITICAL.name }
            .map { Triple(it.callsign, it.title, it.subjectCode) }
        (fromTracks + fromSticky).take(4)
    }

    val progression = uiState.progression
    val strategyDone = uiState.strategyItems.count { it.isChecked }
    val strategyTotal = uiState.strategyItems.size.coerceAtLeast(1)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(cs.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Header Card (switches artwork between R&AW Tactical and Space Mission!)
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(cs.surface)
            ) {
                AsyncImage(
                    model = heroRes,
                    contentDescription = stringResource(R.string.cd_command_hero),
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    cs.background.copy(alpha = 0.94f),
                                    cs.background.copy(alpha = 0.72f),
                                    cs.background.copy(alpha = 0.28f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            LiveSignalDot(color = cs.secondary)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "LOCAL · $liveClock",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.secondary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Default.CloudOff,
                                contentDescription = "Offline ready",
                                tint = cs.secondary,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            StatusBadge(
                                text = if (isSpace) "[ORBITAL-1]" else "[OFFLINE READY]",
                                accentColor = cs.primary,
                                containerColor = cs.primaryContainer
                            )
                            IconButton(
                                onClick = onToggleSound,
                                modifier = Modifier.testTag("sound_toggle_button")
                            ) {
                                Icon(
                                    imageVector = if (uiState.agentMeta.soundEnabled) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                                    contentDescription = stringResource(R.string.cd_sound_toggle),
                                    tint = if (uiState.agentMeta.soundEnabled) cs.primary else cs.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (isSpace) "ORBITAL ALPHA" else stringResource(R.string.mission_title),
                        style = MaterialTheme.typography.headlineLarge,
                        color = cs.onSurface,
                        letterSpacing = 1.6.sp
                    )
                    Text(
                        text = if (isSpace) "SPACE MISSION CONTROL · SSC 2027" else stringResource(R.string.mission_subtitle),
                        style = MaterialTheme.typography.labelMedium,
                        color = cs.primary,
                        letterSpacing = 1.2.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "100% Offline · Maharashtra SSC Class 10 Prep",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
            }
        }

        // Character & XP Progression Dossier Card
        item {
            TacticalCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showCharacterDialog = true }
                    .testTag("character_dossier_card"),
                borderColor = cs.primary.copy(alpha = 0.55f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Operative / Astronaut Level Crest
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(cs.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = if (isSpace) Icons.Default.RocketLaunch else Icons.Default.MilitaryTech,
                                contentDescription = null,
                                tint = cs.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "L${progression.level}",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = cs.primary
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = uiState.agentMeta.callsign,
                                style = MaterialTheme.typography.titleMedium,
                                color = cs.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(Icons.Default.Edit, contentDescription = "Customize character", tint = cs.onSurfaceVariant, modifier = Modifier.size(14.dp))
                        }
                        Text(
                            text = "${progression.rankTitle} · ${uiState.characterClass.displayTitle(themeMode)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        TacticalProgressBar(
                            progress = progression.progressFraction,
                            color = cs.primary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${progression.currentLevelXp} / ${progression.xpForNextLevel} XP",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant
                            )
                            Text(
                                text = "TOTAL ${progression.totalXp} XP",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.secondary
                            )
                        }
                    }
                }
            }
        }

        // Theme Mode Switcher Section: R&AW Tactical ↔ Space Mission
        item {
            TacticalCard(borderColor = cs.outline) {
                SectionHeader(
                    code = "INTERFACE THEME",
                    title = "Command Deck Mode",
                    trailingBadge = themeMode.code,
                    badgeColor = cs.secondary
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MissionThemeMode.entries.forEach { mode ->
                        val active = themeMode == mode
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onSetThemeMode(mode) }
                                .testTag("theme_mode_${mode.name}"),
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) cs.primaryContainer else cs.background,
                            border = BorderStroke(1.dp, if (active) cs.primary else cs.outline)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (mode == MissionThemeMode.SPACE_MISSION) Icons.Default.RocketLaunch else Icons.Default.Shield,
                                        contentDescription = null,
                                        tint = if (active) cs.primary else cs.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = mode.title,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (active) cs.primary else cs.onSurface,
                                        maxLines = 1
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = if (mode == MissionThemeMode.SPACE_MISSION) "Orbital cyan & violet" else "Charcoal, amber & emerald",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Quick Ops Launch Row: 24h Planner & Sticky Wall + AI Doubt / Checker Suite
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onOpenOps() }
                        .testTag("open_ops_tile"),
                    shape = RoundedCornerShape(10.dp),
                    color = cs.surface,
                    border = BorderStroke(1.dp, cs.secondary.copy(alpha = 0.55f))
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        StatusBadge("24H + STICKY", cs.secondary, cs.secondaryContainer)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Ops Planner", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                        Text("${uiState.scheduleBlocks.count { it.isExecuted }}/24 done · ${uiState.stickyNotes.size} notes", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                    }
                }
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onOpenAi() }
                        .testTag("open_ai_tile"),
                    shape = RoundedCornerShape(10.dp),
                    color = cs.surface,
                    border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.55f))
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        StatusBadge(if (isSpace) "ASTRA-X AI" else "ORACLE-X AI", cs.primary, cs.primaryContainer)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Doubt & Check", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                        Text("AI tutor & paper grader", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                    }
                }
            }
        }

        // Live Dual Countdown Cards
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                CountdownCard(
                    phaseCode = if (isSpace) "LAUNCH WINDOW 1 // PRACTICALS" else stringResource(R.string.phase1_label),
                    targetDateLabel = stringResource(R.string.phase1_date),
                    snapshot = phase1,
                    accentColor = cs.error,
                    containerColor = cs.errorContainer,
                    badge = if (phase1.days <= 35) "[PRIORITY]" else "[ACTIVE]"
                )
                CountdownCard(
                    phaseCode = if (isSpace) "LAUNCH WINDOW 2 // SSC THEORY" else stringResource(R.string.phase2_label),
                    targetDateLabel = stringResource(R.string.phase2_date),
                    snapshot = phase2,
                    accentColor = cs.primary,
                    containerColor = cs.primaryContainer,
                    badge = "[BOARD TARGET]"
                )
            }
        }

        // Agent Status Bar (Hours, Completion %, Streak)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val hoursStr = String.format(Locale.US, "%.1fh", uiState.todayStudyMinutes / 60f)
                AgentStatTile(
                    label = "TODAY",
                    value = hoursStr,
                    sub = "${uiState.totalStudyMinutes / 60}h total",
                    icon = Icons.Default.Schedule,
                    accent = cs.primary,
                    modifier = Modifier.weight(1f).clickable { onOpenTapasya() }
                )
                AgentStatTile(
                    label = "SYLLABUS",
                    value = "${uiState.overallCompletionPercent}%",
                    sub = "${uiState.masteredCount}/${uiState.syllabus.size} done",
                    icon = Icons.Default.Shield,
                    accent = cs.secondary,
                    modifier = Modifier.weight(1f).clickable { onOpenSyllabus() }
                )
                AgentStatTile(
                    label = "STREAK",
                    value = "${uiState.agentMeta.streakDays}d",
                    sub = "${uiState.redAlertCount} alerts",
                    icon = Icons.Default.LocalFireDepartment,
                    accent = if (uiState.redAlertCount > 0) cs.error else cs.secondary,
                    modifier = Modifier.weight(1f).clickable { onOpenRadar() }
                )
            }
        }

        // Mini Interactive Tactical Radar Preview Card
        item {
            TacticalCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenRadar() }
                    .testTag("command_radar_preview"),
                borderColor = cs.secondary.copy(alpha = 0.45f)
            ) {
                SectionHeader(
                    code = if (isSpace) "ORBITAL TELEMETRY // ASTROLABE" else "LIVE TELEMETRY // RADAR-ALPHA",
                    title = if (isSpace) "Orbital Tracking Scope" else "Target Tracking Radar",
                    trailingBadge = "${uiState.radarBlips.size} BLIPS",
                    badgeColor = cs.secondary
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(modifier = Modifier.size(136.dp)) {
                        TacticalRadarScope(
                            blips = uiState.radarBlips,
                            selectedBlipId = null,
                            onBlipSelected = { onOpenRadar() },
                            showLabels = false,
                            sweepEnabled = true,
                            sweepSpeedMultiplier = 1f,
                            alertMode = false
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val critCount = uiState.radarBlips.count { it.threat == RadarThreatLevel.CRITICAL }
                        val activeCount = uiState.radarBlips.count { it.threat == RadarThreatLevel.HIGH }
                        val securedCount = uiState.radarBlips.count { it.threat == RadarThreatLevel.SECURED }

                        MiniRadarMetric("CRITICAL", "$critCount", cs.error)
                        MiniRadarMetric("ACTIVE / HIGH", "$activeCount", cs.primary)
                        MiniRadarMetric("SECURED", "$securedCount", cs.secondary)

                        Spacer(modifier = Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Radar, contentDescription = null, tint = cs.secondary, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("OPEN FULL SCOPE", style = MaterialTheme.typography.labelMedium, color = cs.secondary)
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = cs.secondary, modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }
        }

        // Priority Red Alert Queue
        if (criticalAlerts.isNotEmpty()) {
            item {
                SectionHeader(
                    code = "PRIORITY QUEUE",
                    title = "Active Red Alerts",
                    trailingBadge = stringResource(R.string.badge_alert),
                    badgeColor = cs.error
                )
            }
            items(criticalAlerts) { (code, title, subj) ->
                Surface(
                    modifier = Modifier.fillMaxWidth().clickable { onOpenRadar() },
                    color = cs.errorContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, cs.error.copy(alpha = 0.4f))
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = cs.error, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(title, style = MaterialTheme.typography.bodyMedium, color = cs.onSurface, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("$code · $subj", style = MaterialTheme.typography.labelSmall, color = cs.error)
                        }
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = cs.error.copy(alpha = 0.8f), modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        // Paper Presentation & Strategy Vault Launch Card
        item {
            TacticalCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenVault() }
                    .testTag("open_vault_card"),
                borderColor = cs.primary.copy(alpha = 0.45f)
            ) {
                SectionHeader(
                    code = "MODULE 05 // DOSSIER",
                    title = "Paper Presentation Vault",
                    trailingBadge = "$strategyDone/$strategyTotal",
                    badgeColor = cs.primary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "SSC scoring rules for Science diagrams, balanced equations, Algebra/Geometry boxing, and Language formats.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                TacticalProgressBar(progress = strategyDone.toFloat() / strategyTotal.toFloat(), color = cs.primary)
            }
        }

        // Cloud Sync, Offline Backup & Reset Protocol
        item {
            TacticalCard(modifier = Modifier.fillMaxWidth()) {
                SectionHeader(
                    code = "CLOUD SYNC + OFFLINE JSON BACKUP",
                    title = "Backup & Account Protocol",
                    trailingBadge = if (cloudEmail != null) "[SYNCED]" else "[LOCAL]",
                    badgeColor = if (cloudEmail != null) cs.secondary else cs.onSurfaceVariant
                )
                if (cloudEmail != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(cs.background)
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.CloudDone, contentDescription = "Cloud synced", tint = cs.secondary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = cloudEmail,
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        TextButton(
                            onClick = onSignOut,
                            modifier = Modifier.testTag("sign_out_button"),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Default.Logout, contentDescription = null, tint = cs.error, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("SIGN OUT", style = MaterialTheme.typography.labelSmall, color = cs.error)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onExportJson,
                        modifier = Modifier.weight(1f).testTag("export_intel_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = cs.secondaryContainer, contentColor = cs.secondary),
                        border = BorderStroke(1.dp, cs.secondary.copy(alpha = 0.5f)),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                    ) {
                        Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("EXPORT", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onImportJson,
                        modifier = Modifier.weight(1f).testTag("import_intel_button"),
                        border = BorderStroke(1.dp, cs.outline),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp), tint = cs.primary)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("IMPORT", style = MaterialTheme.typography.labelMedium, color = cs.primary, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { showResetConfirm = true },
                        modifier = Modifier.weight(1f).testTag("reset_intel_button"),
                        border = BorderStroke(1.dp, cs.error.copy(alpha = 0.5f)),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp), tint = cs.error)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("RESET", style = MaterialTheme.typography.labelMedium, color = cs.error, maxLines = 1)
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    if (showCharacterDialog) {
        CharacterDialog(
            currentCallsign = uiState.agentMeta.callsign,
            currentClass = uiState.characterClass,
            themeMode = themeMode,
            onDismiss = { showCharacterDialog = false },
            onSave = { name, cls ->
                onUpdateCallsign(name)
                onSelectClass(cls)
                showCharacterDialog = false
            }
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            containerColor = cs.surfaceVariant,
            title = { Text("CONFIRM SYSTEM RESET", style = MaterialTheme.typography.titleSmall, color = cs.error) },
            text = {
                Text(
                    "This clears all local sessions, XP, syllabus progress, custom radar tracks, and sticky notes, then restores default SSC templates. Export a JSON backup first to save your progress.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurface
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetConfirm = false
                        onResetAll()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = cs.error, contentColor = cs.onError)
                ) { Text("RESET ALL", style = MaterialTheme.typography.labelLarge) }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("CANCEL", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
                }
            }
        )
    }
}

@Composable
private fun CharacterDialog(
    currentCallsign: String,
    currentClass: CharacterClass,
    themeMode: MissionThemeMode,
    onDismiss: () -> Unit,
    onSave: (String, CharacterClass) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    var name by remember { mutableStateOf(currentCallsign) }
    var selected by remember { mutableStateOf(currentClass) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = cs.surfaceVariant,
        title = { Text("OPERATIVE DOSSIER // CHARACTER", style = MaterialTheme.typography.titleSmall, color = cs.primary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Callsign / Codename") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = cs.primary,
                        unfocusedBorderColor = cs.outline,
                        focusedTextColor = cs.onSurface,
                        unfocusedTextColor = cs.onSurface
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Text("SPECIALIST CLASS", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                CharacterClass.entries.forEach { cls ->
                    val isSelected = selected == cls
                    Surface(
                        modifier = Modifier.fillMaxWidth().clickable { selected = cls },
                        shape = RoundedCornerShape(8.dp),
                        color = if (isSelected) cs.primaryContainer else cs.surface,
                        border = BorderStroke(1.dp, if (isSelected) cs.primary else cs.outline)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(cls.displayTitle(themeMode), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = if (isSelected) cs.primary else cs.onSurface)
                                Text(cls.code, style = MaterialTheme.typography.labelSmall, color = cs.secondary)
                            }
                            Text(cls.bonusLabel, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, selected) },
                colors = ButtonDefaults.buttonColors(containerColor = cs.primary, contentColor = cs.onPrimary)
            ) { Text("DEPLOY", style = MaterialTheme.typography.labelLarge) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCEL", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
            }
        }
    )
}

@Composable
private fun CountdownCard(
    phaseCode: String,
    targetDateLabel: String,
    snapshot: CountdownSnapshot,
    accentColor: Color,
    containerColor: Color,
    badge: String
) {
    val cs = MaterialTheme.colorScheme
    TacticalCard(
        borderColor = accentColor.copy(alpha = 0.45f),
        backgroundColor = cs.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(phaseCode, style = MaterialTheme.typography.labelSmall, color = accentColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("TARGET: $targetDateLabel", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
            }
            StatusBadge(text = badge, accentColor = accentColor, containerColor = containerColor)
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            CountdownUnit(snapshot.days.toString().padStart(2, '0'), "DAYS", accentColor, Modifier.weight(1f))
            CountdownUnit(snapshot.hours.toString().padStart(2, '0'), "HRS", cs.onSurface, Modifier.weight(1f))
            CountdownUnit(snapshot.minutes.toString().padStart(2, '0'), "MIN", cs.onSurface, Modifier.weight(1f))
            CountdownUnit(snapshot.seconds.toString().padStart(2, '0'), "SEC", accentColor.copy(alpha = 0.85f), Modifier.weight(1f))
        }
    }
}

@Composable
private fun CountdownUnit(value: String, unit: String, color: Color, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .padding(horizontal = 3.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(cs.background)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, fontSize = 22.sp, color = color)
        Text(unit, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
    }
}

@Composable
private fun AgentStatTile(
    label: String,
    value: String,
    sub: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = cs.surface,
        border = BorderStroke(1.dp, cs.outline)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(label, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, maxLines = 1)
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(value, fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = accent, maxLines = 1)
            Text(sub, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun MiniRadarMetric(label: String, count: String, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(count, fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = color)
    }
}
