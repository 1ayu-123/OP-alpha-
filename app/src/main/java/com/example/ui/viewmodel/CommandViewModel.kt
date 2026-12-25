package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.AgentMetaEntity
import com.example.data.local.FocusSessionEntity
import com.example.data.local.RadarTrackEntity
import com.example.data.local.ScheduleBlockEntity
import com.example.data.local.StickyNoteEntity
import com.example.data.local.StrategyItemEntity
import com.example.data.local.SyllabusChapterEntity
import com.example.data.model.AgentProgression
import com.example.data.model.ChapterStatus
import com.example.data.model.CharacterClass
import com.example.data.model.CountdownSnapshot
import com.example.data.model.FocusMode
import com.example.data.model.MissionThemeMode
import com.example.data.model.RadarBlip
import com.example.data.model.RadarBlipSource
import com.example.data.model.RadarThreatLevel
import com.example.data.model.StickyZone
import com.example.data.model.SubjectCode
import com.example.data.repository.CommandRepository
import com.example.util.TacticalAudio
import com.example.util.TimeUtils
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.abs

enum class AppTab(val route: String) {
    COMMAND("command"),
    RADAR("radar"),
    SYLLABUS("syllabus"),
    TAPASYA("tapasya"),
    AI("ai")
}

data class TimerState(
    val mode: FocusMode = FocusMode.STANDARD_RECON,
    val linkedSubject: SubjectCode = SubjectCode.ALGEBRA,
    val linkedChapter: String = "Linear Equations in Two Variables",
    val isRestPhase: Boolean = false,
    val isRunning: Boolean = false,
    val remainingSeconds: Long = FocusMode.STANDARD_RECON.focusMinutes * 60L,
    val totalSeconds: Long = FocusMode.STANDARD_RECON.focusMinutes * 60L,
    val showDebriefDialog: Boolean = false,
    val pendingMinutesToLog: Int = FocusMode.STANDARD_RECON.focusMinutes
)

data class CommandUiState(
    val syllabus: List<SyllabusChapterEntity> = emptyList(),
    val sessions: List<FocusSessionEntity> = emptyList(),
    val scheduleBlocks: List<ScheduleBlockEntity> = emptyList(),
    val stickyNotes: List<StickyNoteEntity> = emptyList(),
    val strategyItems: List<StrategyItemEntity> = emptyList(),
    val radarTracks: List<RadarTrackEntity> = emptyList(),
    val agentMeta: AgentMetaEntity = AgentMetaEntity(),
    val radarBlips: List<RadarBlip> = emptyList(),
    val isLoaded: Boolean = false
) {
    val overallCompletionPercent: Int
        get() {
            if (syllabus.isEmpty()) return 0
            val score = syllabus.sumOf {
                when (it.status) {
                    ChapterStatus.MASTERED.name -> 100
                    ChapterStatus.IN_PROGRESS.name -> 45
                    else -> 0
                }
            }
            return (score / syllabus.size).coerceIn(0, 100)
        }

    val masteredCount: Int
        get() = syllabus.count { it.status == ChapterStatus.MASTERED.name }

    val inProgressCount: Int
        get() = syllabus.count { it.status == ChapterStatus.IN_PROGRESS.name }

    val redAlertCount: Int
        get() = stickyNotes.count { it.zone == StickyZone.RED_ALERT.name } +
            radarTracks.count { it.threatLevel == RadarThreatLevel.CRITICAL.name }

    val todayStudyMinutes: Int
        get() = sessions
            .filter { TimeUtils.isSameLocalDay(it.completedAt) }
            .sumOf { it.durationMinutes }

    val totalStudyMinutes: Int
        get() = sessions.sumOf { it.durationMinutes }

    val themeMode: MissionThemeMode
        get() = runCatching { MissionThemeMode.valueOf(agentMeta.themeMode) }.getOrDefault(MissionThemeMode.RAW_TACTICAL)

    val characterClass: CharacterClass
        get() = runCatching { CharacterClass.valueOf(agentMeta.characterClass) }.getOrDefault(CharacterClass.STRATEGIST)

    val progression: AgentProgression
        get() = AgentProgression.fromXp(agentMeta.totalXp, themeMode)
}

private data class CoreLists(
    val syllabus: List<SyllabusChapterEntity>,
    val sessions: List<FocusSessionEntity>,
    val schedule: List<ScheduleBlockEntity>,
    val stickyNotes: List<StickyNoteEntity>
)

private data class SecondaryLists(
    val strategy: List<StrategyItemEntity>,
    val tracks: List<RadarTrackEntity>,
    val meta: AgentMetaEntity?
)

class CommandViewModel(private val repository: CommandRepository) : ViewModel() {

    private val coreFlow = combine(
        repository.syllabusFlow,
        repository.focusSessionsFlow,
        repository.scheduleBlocksFlow,
        repository.stickyNotesFlow
    ) { syllabus, sessions, schedule, sticky ->
        CoreLists(syllabus, sessions, schedule, sticky)
    }

    private val secondaryFlow = combine(
        repository.strategyItemsFlow,
        repository.radarTracksFlow,
        repository.agentMetaFlow
    ) { strategy, tracks, meta ->
        SecondaryLists(strategy, tracks, meta)
    }

    val uiState: StateFlow<CommandUiState> = combine(coreFlow, secondaryFlow) { core, sec ->
        val meta = sec.meta ?: AgentMetaEntity()
        val blips = buildRadarBlips(core.syllabus, core.stickyNotes, sec.tracks)
        CommandUiState(
            syllabus = core.syllabus,
            sessions = core.sessions,
            scheduleBlocks = core.schedule,
            stickyNotes = core.stickyNotes,
            strategyItems = sec.strategy,
            radarTracks = sec.tracks,
            agentMeta = meta,
            radarBlips = blips,
            isLoaded = core.syllabus.isNotEmpty()
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = CommandUiState()
    )

    private val _currentTab = MutableStateFlow(AppTab.COMMAND)
    val currentTab: StateFlow<AppTab> = _currentTab.asStateFlow()

    private val _showVault = MutableStateFlow(false)
    val showVault: StateFlow<Boolean> = _showVault.asStateFlow()

    private val _showOps = MutableStateFlow(false)
    val showOps: StateFlow<Boolean> = _showOps.asStateFlow()

    private val _phase1Countdown = MutableStateFlow(TimeUtils.computeCountdown(TimeUtils.phase1TargetMillis))
    val phase1Countdown: StateFlow<CountdownSnapshot> = _phase1Countdown.asStateFlow()

    private val _phase2Countdown = MutableStateFlow(TimeUtils.computeCountdown(TimeUtils.phase2TargetMillis))
    val phase2Countdown: StateFlow<CountdownSnapshot> = _phase2Countdown.asStateFlow()

    private val _liveClock = MutableStateFlow(TimeUtils.formatUtcClock())
    val liveClock: StateFlow<String> = _liveClock.asStateFlow()

    private val _timerState = MutableStateFlow(TimerState())
    val timerState: StateFlow<TimerState> = _timerState.asStateFlow()

    private val _selectedBlipId = MutableStateFlow<String?>(null)
    val selectedBlipId: StateFlow<String?> = _selectedBlipId.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>()
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    private var timerJob: Job? = null

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
        viewModelScope.launch {
            while (true) {
                val now = System.currentTimeMillis()
                _phase1Countdown.value = TimeUtils.computeCountdown(TimeUtils.phase1TargetMillis, now)
                _phase2Countdown.value = TimeUtils.computeCountdown(TimeUtils.phase2TargetMillis, now)
                _liveClock.value = TimeUtils.formatUtcClock(now)
                delay(1000L)
            }
        }
    }

    fun syncOnSignIn() {
        viewModelScope.launch {
            repository.ensureSeeded()
            repository.syncCloudProfileOnSignIn()
        }
    }

    private fun soundEnabled(): Boolean = uiState.value.agentMeta.soundEnabled

    fun selectTab(tab: AppTab) {
        TacticalAudio.playTacticalClick(soundEnabled())
        _showVault.value = false
        _showOps.value = false
        _currentTab.value = tab
    }

    fun openVault() {
        TacticalAudio.playTacticalClick(soundEnabled())
        _showOps.value = false
        _showVault.value = true
    }

    fun closeVault() {
        _showVault.value = false
    }

    fun openOps() {
        TacticalAudio.playTacticalClick(soundEnabled())
        _showVault.value = false
        _showOps.value = true
    }

    fun closeOps() {
        _showOps.value = false
    }

    fun awardXp(delta: Int, message: String) {
        viewModelScope.launch {
            repository.addXp(delta)
            TacticalAudio.playMissionComplete(soundEnabled())
            emitMessage(message)
        }
    }

    fun selectBlip(blipId: String?) {
        if (blipId != null && blipId != _selectedBlipId.value) {
            TacticalAudio.playTargetLock(soundEnabled())
        }
        _selectedBlipId.value = blipId
    }

    fun deployTapasyaFor(subject: SubjectCode, chapterTitle: String) {
        val current = _timerState.value
        timerJob?.cancel()
        val total = current.mode.focusMinutes * 60L
        _timerState.value = current.copy(
            linkedSubject = subject,
            linkedChapter = chapterTitle,
            isRestPhase = false,
            isRunning = false,
            remainingSeconds = total,
            totalSeconds = total,
            showDebriefDialog = false
        )
        _showVault.value = false
        _currentTab.value = AppTab.TAPASYA
        TacticalAudio.playTargetLock(soundEnabled())
    }

    // Syllabus
    fun cycleChapterStatus(chapter: SyllabusChapterEntity) {
        val currentStatus = runCatching { ChapterStatus.valueOf(chapter.status) }.getOrDefault(ChapterStatus.UNEXPLORED)
        val next = currentStatus.next()
        viewModelScope.launch {
            repository.updateChapterStatus(chapter.id, next)
            when (next) {
                ChapterStatus.MASTERED -> {
                    val xpGain = if (uiState.value.characterClass == CharacterClass.SNIPER) 140 else 120
                    repository.addXp(xpGain)
                    TacticalAudio.playMissionComplete(soundEnabled())
                    emitMessage("[INTEL VERIFIED] +$xpGain XP · ${chapter.title} mastered!")
                }
                ChapterStatus.IN_PROGRESS -> {
                    repository.addXp(30)
                    TacticalAudio.playTacticalClick(soundEnabled())
                    emitMessage("+30 XP · Mission active on ${chapter.title}.")
                }
                ChapterStatus.UNEXPLORED -> TacticalAudio.playTacticalClick(soundEnabled())
            }
        }
    }

    fun setChapterStatus(chapterId: Long, status: ChapterStatus) {
        viewModelScope.launch {
            repository.updateChapterStatus(chapterId, status)
            TacticalAudio.playTacticalClick(soundEnabled())
        }
    }

    fun saveChapterNotes(chapterId: Long, notes: String) {
        viewModelScope.launch {
            repository.updateChapterNotes(chapterId, notes)
            emitMessage("Chapter field notes saved.")
        }
    }

    // Tapasya Timer
    fun selectFocusMode(mode: FocusMode) {
        timerJob?.cancel()
        val total = mode.focusMinutes * 60L
        _timerState.value = _timerState.value.copy(
            mode = mode,
            isRestPhase = false,
            isRunning = false,
            remainingSeconds = total,
            totalSeconds = total,
            pendingMinutesToLog = mode.focusMinutes
        )
        TacticalAudio.playTacticalClick(soundEnabled())
    }

    fun setTimerMission(subject: SubjectCode, chapterTitle: String) {
        _timerState.value = _timerState.value.copy(linkedSubject = subject, linkedChapter = chapterTitle)
    }

    fun toggleTimerRunning() {
        val current = _timerState.value
        if (current.isRunning) {
            timerJob?.cancel()
            _timerState.value = current.copy(isRunning = false)
            TacticalAudio.playTacticalClick(soundEnabled())
        } else {
            _timerState.value = current.copy(isRunning = true)
            TacticalAudio.playRadarPing(soundEnabled())
            timerJob?.cancel()
            timerJob = viewModelScope.launch {
                while (_timerState.value.isRunning && _timerState.value.remainingSeconds > 0L) {
                    delay(1000L)
                    val s = _timerState.value
                    if (!s.isRunning) break
                    val nextRem = (s.remainingSeconds - 1L).coerceAtLeast(0L)
                    if (nextRem == 0L) {
                        TacticalAudio.playMissionComplete(soundEnabled())
                        if (!s.isRestPhase) {
                            _timerState.value = s.copy(
                                isRunning = false,
                                remainingSeconds = 0L,
                                showDebriefDialog = true,
                                pendingMinutesToLog = s.mode.focusMinutes
                            )
                        } else {
                            val resetSec = s.mode.focusMinutes * 60L
                            _timerState.value = s.copy(
                                isRunning = false,
                                isRestPhase = false,
                                remainingSeconds = resetSec,
                                totalSeconds = resetSec
                            )
                            emitMessage("Rest cycle complete. Ready for next recon.")
                        }
                        break
                    } else {
                        _timerState.value = s.copy(remainingSeconds = nextRem)
                    }
                }
            }
        }
    }

    fun resetTimer() {
        timerJob?.cancel()
        val s = _timerState.value
        val total = if (s.isRestPhase && s.mode.restMinutes > 0) s.mode.restMinutes * 60L else s.mode.focusMinutes * 60L
        _timerState.value = s.copy(isRunning = false, remainingSeconds = total, totalSeconds = total)
        TacticalAudio.playTacticalClick(soundEnabled())
    }

    fun completeAndLogNow() {
        timerJob?.cancel()
        val s = _timerState.value
        val elapsedSec = (s.totalSeconds - s.remainingSeconds).coerceAtLeast(0L)
        val elapsedMin = ((elapsedSec + 59L) / 60L).toInt().coerceAtLeast(1)
        _timerState.value = s.copy(
            isRunning = false,
            showDebriefDialog = true,
            pendingMinutesToLog = elapsedMin.coerceAtMost(s.mode.focusMinutes)
        )
    }

    fun dismissDebriefDialog() {
        val s = _timerState.value
        val resetSec = s.mode.focusMinutes * 60L
        _timerState.value = s.copy(
            showDebriefDialog = false,
            isRestPhase = false,
            remainingSeconds = resetSec,
            totalSeconds = resetSec
        )
    }

    fun submitSessionDebrief(debriefNote: String, startRestIfAvailable: Boolean) {
        val s = _timerState.value
        viewModelScope.launch {
            repository.logFocusSession(
                modeCode = s.mode.code,
                subjectCode = s.linkedSubject,
                chapterTitle = s.linkedChapter.ifBlank { "General Recon" },
                durationMinutes = s.pendingMinutesToLog,
                debriefNote = debriefNote.ifBlank { "Session executed without debrief notes." }
            )
            val baseXp = s.pendingMinutesToLog * 2
            val mockBonus = when (s.mode) {
                FocusMode.MOCK_80 -> 150
                FocusMode.MOCK_40 -> 90
                FocusMode.DEEP_INTERROGATION -> 35
                FocusMode.STANDARD_RECON -> 15
            }
            val totalGain = if (uiState.value.characterClass == CharacterClass.COMMANDER && s.pendingMinutesToLog >= 50) {
                ((baseXp + mockBonus) * 1.15f).toInt()
            } else {
                baseXp + mockBonus
            }
            repository.addXp(totalGain)
            emitMessage("[INTEL LOGGED] +${s.pendingMinutesToLog}m · +$totalGain XP earned!")
        }
        if (startRestIfAvailable && s.mode.restMinutes > 0) {
            val restSec = s.mode.restMinutes * 60L
            _timerState.value = s.copy(
                showDebriefDialog = false,
                isRestPhase = true,
                isRunning = false,
                remainingSeconds = restSec,
                totalSeconds = restSec
            )
        } else {
            dismissDebriefDialog()
        }
    }

    fun deleteSession(id: Long) {
        viewModelScope.launch {
            repository.deleteFocusSession(id)
        }
    }

    // 24h Schedule
    fun toggleScheduleExecuted(block: ScheduleBlockEntity) {
        val willExecute = !block.isExecuted
        viewModelScope.launch {
            repository.toggleScheduleExecuted(block.hourIndex, willExecute)
            if (willExecute) {
                val xpGain = if (uiState.value.characterClass == CharacterClass.STRATEGIST) 25 else 20
                repository.addXp(xpGain)
                emitMessage("[EXECUTED] +$xpGain XP logged.")
            }
            TacticalAudio.playTacticalClick(soundEnabled())
        }
    }

    fun updateScheduleBlock(hourIndex: Int, title: String, tag: String) {
        val start = String.format("%02d:00", hourIndex)
        val end = String.format("%02d:00", (hourIndex + 1) % 24)
        viewModelScope.launch {
            val existing = uiState.value.scheduleBlocks.find { it.hourIndex == hourIndex }
            repository.updateScheduleBlock(
                ScheduleBlockEntity(
                    hourIndex = hourIndex,
                    timeLabel = "$start - $end",
                    missionTitle = title.trim().ifBlank { "Standby / Rest Protocol" },
                    subjectTag = tag.trim().ifBlank { "OPS" }.uppercase(),
                    isExecuted = existing?.isExecuted ?: false
                )
            )
            emitMessage("Schedule block $start updated.")
        }
    }

    // Sticky notes
    fun addStickyNote(zone: StickyZone, subjectCode: SubjectCode, title: String, body: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.addStickyNote(zone, subjectCode, title, body)
            TacticalAudio.playRadarPing(soundEnabled())
            emitMessage("${zone.badge} pinned to board & radar.")
        }
    }

    fun moveStickyNote(id: Long, zone: StickyZone) {
        viewModelScope.launch {
            repository.moveStickyZone(id, zone)
            if (zone == StickyZone.GREEN_CLEARED) {
                repository.addXp(40)
                TacticalAudio.playMissionComplete(soundEnabled())
                emitMessage("[GREEN CLEARED] +40 XP earned!")
            } else {
                TacticalAudio.playTacticalClick(soundEnabled())
            }
        }
    }

    fun deleteStickyNote(id: Long) {
        viewModelScope.launch {
            repository.deleteStickyNote(id)
        }
    }

    // Strategy Vault
    fun toggleStrategyItem(item: StrategyItemEntity) {
        val checking = !item.isChecked
        viewModelScope.launch {
            repository.setStrategyChecked(item.id, checking)
            if (checking) repository.addXp(15)
            TacticalAudio.playTacticalClick(soundEnabled())
        }
    }

    // Custom Radar Tracks
    fun addRadarTrack(
        callsign: String,
        title: String,
        subjectCode: SubjectCode,
        threatLevel: RadarThreatLevel,
        angleDeg: Float?,
        notes: String
    ) {
        if (title.isBlank()) return
        val resolvedAngle = angleDeg ?: run {
            val span = (subjectCode.sectorEndDeg - subjectCode.sectorStartDeg - 14f).coerceAtLeast(10f)
            subjectCode.sectorStartDeg + 7f + ((System.currentTimeMillis() % 1000L) / 1000f) * span
        }
        viewModelScope.launch {
            repository.addRadarTrack(callsign, title, subjectCode, threatLevel, resolvedAngle, notes)
            TacticalAudio.playRadarPing(soundEnabled())
            emitMessage("[TARGET TRACKED] $title acquired on radar.")
        }
    }

    fun updateRadarTrackThreat(id: Long, threatLevel: RadarThreatLevel) {
        viewModelScope.launch {
            repository.updateRadarTrackThreat(id, threatLevel)
            if (threatLevel == RadarThreatLevel.SECURED) {
                repository.addXp(60)
                TacticalAudio.playMissionComplete(soundEnabled())
                emitMessage("[TARGET SECURED] +60 XP earned!")
            } else {
                TacticalAudio.playTacticalClick(soundEnabled())
            }
        }
    }

    fun pingRadarTrack(id: Long) {
        viewModelScope.launch {
            repository.pingRadarTrack(id)
            val xpGain = if (uiState.value.characterClass == CharacterClass.RECON) 15 else 10
            repository.addXp(xpGain)
            TacticalAudio.playRadarPing(soundEnabled())
            emitMessage("[PING LOGGED] +$xpGain XP · Telemetry refreshed.")
        }
    }

    fun deleteRadarTrack(id: Long) {
        viewModelScope.launch {
            repository.deleteRadarTrack(id)
            _selectedBlipId.value = null
            emitMessage("Target track removed from radar.")
        }
    }

    // Character & Theme Switcher
    fun selectCharacterClass(characterClass: CharacterClass) {
        viewModelScope.launch {
            repository.setCharacterClass(characterClass.name)
            TacticalAudio.playTargetLock(soundEnabled())
            emitMessage("Class active: ${characterClass.displayTitle(uiState.value.themeMode)}")
        }
    }

    fun updateCallsign(callsign: String) {
        viewModelScope.launch {
            repository.setCallsign(callsign)
            emitMessage("Callsign updated.")
        }
    }

    fun setThemeMode(mode: MissionThemeMode) {
        viewModelScope.launch {
            repository.setThemeMode(mode.name)
            TacticalAudio.playRadarPing(soundEnabled())
            emitMessage("Switched to ${mode.title} mode.")
        }
    }

    // Settings & Backup
    fun toggleSound() {
        val next = !soundEnabled()
        viewModelScope.launch {
            repository.toggleSound(next)
            if (next) TacticalAudio.playRadarPing(true)
        }
    }

    suspend fun exportIntelJson(): String = repository.exportBackupJson()

    fun importIntelJson(jsonText: String) {
        viewModelScope.launch {
            val res = repository.importBackupJson(jsonText)
            if (res.isSuccess) {
                TacticalAudio.playMissionComplete(soundEnabled())
                emitMessage("[INTEL RESTORED] Backup imported successfully.")
            } else {
                emitMessage("Import failed: ${res.exceptionOrNull()?.message ?: "Invalid JSON"}")
            }
        }
    }

    fun resetAllIntel() {
        viewModelScope.launch {
            repository.resetAllToDefaults()
            _selectedBlipId.value = null
            TacticalAudio.playTacticalClick(soundEnabled())
            emitMessage("[SYSTEM RESET] Command center restored to defaults.")
        }
    }

    fun emitMessage(msg: String) {
        viewModelScope.launch {
            _snackbarEvents.emit(msg)
        }
    }

    private fun buildRadarBlips(
        syllabus: List<SyllabusChapterEntity>,
        stickyNotes: List<StickyNoteEntity>,
        tracks: List<RadarTrackEntity>
    ): List<RadarBlip> {
        val blips = mutableListOf<RadarBlip>()

        // 1) Custom tracked targets
        tracks.forEach { t ->
            val subj = runCatching { SubjectCode.valueOf(t.subjectCode) }.getOrDefault(SubjectCode.ALGEBRA)
            val threat = runCatching { RadarThreatLevel.valueOf(t.threatLevel) }.getOrDefault(RadarThreatLevel.HIGH)
            val jitter = ((abs(t.id.hashCode()) % 7) - 3) * 0.015f
            blips.add(
                RadarBlip(
                    id = "TRK-${t.id}",
                    callsign = t.callsign,
                    title = t.title,
                    detail = t.notes.ifBlank { "Custom tracked objective · ${t.pingCount} pings logged" },
                    subjectCode = subj,
                    angleDeg = t.angleDeg,
                    radiusFraction = (threat.ringRadiusFraction + jitter).coerceIn(0.16f, 0.92f),
                    threat = threat,
                    source = RadarBlipSource.CUSTOM_TRACK,
                    statusBadge = "[${threat.label}]",
                    entityId = t.id,
                    lastPingLabel = TimeUtils.formatRelativePing(t.lastPingAt)
                )
            )
        }

        // 2) Sticky Note Red Alerts & Amber Intel
        stickyNotes.forEachIndexed { idx, n ->
            val zone = runCatching { StickyZone.valueOf(n.zone) }.getOrDefault(StickyZone.AMBER_INTEL)
            val subj = runCatching { SubjectCode.valueOf(n.subjectCode) }.getOrDefault(SubjectCode.ALGEBRA)
            val threat = when (zone) {
                StickyZone.RED_ALERT -> RadarThreatLevel.CRITICAL
                StickyZone.AMBER_INTEL -> RadarThreatLevel.HIGH
                StickyZone.GREEN_CLEARED -> RadarThreatLevel.SECURED
            }
            val sectorWidth = subj.sectorEndDeg - subj.sectorStartDeg - 16f
            val angle = subj.sectorStartDeg + 8f + ((idx * 19 + abs(n.title.hashCode())) % sectorWidth.toInt().coerceAtLeast(1))
            val radiusBase = when (zone) {
                StickyZone.RED_ALERT -> 0.22f
                StickyZone.AMBER_INTEL -> 0.48f
                StickyZone.GREEN_CLEARED -> 0.88f
            }
            val offset = ((idx % 4) * 0.032f)
            blips.add(
                RadarBlip(
                    id = "STK-${n.id}",
                    callsign = "${subj.shortLabel}-S${idx + 1}",
                    title = n.title,
                    detail = n.body.ifBlank { zone.title },
                    subjectCode = subj,
                    angleDeg = angle,
                    radiusFraction = (radiusBase + offset).coerceIn(0.15f, 0.93f),
                    threat = threat,
                    source = RadarBlipSource.STICKY_NOTE,
                    statusBadge = zone.badge,
                    entityId = n.id,
                    lastPingLabel = TimeUtils.formatRelativePing(n.updatedAt)
                )
            )
        }

        // 3) SSC Syllabus Chapters arranged cleanly inside each Subject Sector wedge
        val grouped = syllabus.groupBy { runCatching { SubjectCode.valueOf(it.subjectCode) }.getOrDefault(SubjectCode.ALGEBRA) }
        grouped.forEach { (subj, chapters) ->
            val count = chapters.size.coerceAtLeast(1)
            val sectorSpan = (subj.sectorEndDeg - subj.sectorStartDeg) - 12f
            chapters.forEachIndexed { idx, ch ->
                val status = runCatching { ChapterStatus.valueOf(ch.status) }.getOrDefault(ChapterStatus.UNEXPLORED)
                val threat = when {
                    status == ChapterStatus.MASTERED -> RadarThreatLevel.SECURED
                    status == ChapterStatus.IN_PROGRESS -> RadarThreatLevel.HIGH
                    ch.priorityWeight >= 3 -> RadarThreatLevel.CRITICAL
                    else -> RadarThreatLevel.MODERATE
                }
                val fraction = if (count == 1) 0.5f else idx.toFloat() / (count - 1).toFloat()
                val angle = subj.sectorStartDeg + 6f + (fraction * sectorSpan)
                val radius = when (status) {
                    ChapterStatus.MASTERED -> 0.86f + ((idx % 2) * 0.045f)
                    ChapterStatus.IN_PROGRESS -> 0.44f + ((idx % 3) * 0.055f)
                    ChapterStatus.UNEXPLORED -> if (ch.priorityWeight >= 3) 0.30f + ((idx % 2) * 0.06f) else 0.66f + ((idx % 3) * 0.045f)
                }
                blips.add(
                    RadarBlip(
                        id = "SYL-${ch.id}",
                        callsign = "${subj.shortLabel}-${String.format("%02d", ch.chapterNumber)}",
                        title = ch.title,
                        detail = ch.topics,
                        subjectCode = subj,
                        angleDeg = angle,
                        radiusFraction = radius.coerceIn(0.16f, 0.93f),
                        threat = threat,
                        source = RadarBlipSource.SYLLABUS,
                        statusBadge = status.badge,
                        entityId = ch.id,
                        lastPingLabel = "CH ${ch.chapterNumber}"
                    )
                )
            }
        }

        return blips
    }

    class Factory(private val repository: CommandRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CommandViewModel(repository) as T
        }
    }
}
