package com.example.data.repository

import com.example.data.local.AgentMetaEntity
import com.example.data.local.AppDatabase
import com.example.data.local.FocusSessionEntity
import com.example.data.local.IntelBackupManager
import com.example.data.local.RadarTrackEntity
import com.example.data.local.ScheduleBlockEntity
import com.example.data.local.SeedData
import com.example.data.local.StickyNoteEntity
import com.example.data.local.StrategyItemEntity
import com.example.data.local.SyllabusChapterEntity
import com.example.data.model.ChapterStatus
import com.example.data.model.RadarThreatLevel
import com.example.data.model.StickyZone
import com.example.data.model.SubjectCode
import com.example.data.remote.FirestoreSyncRepository
import com.example.util.TimeUtils
import kotlinx.coroutines.flow.Flow

class CommandRepository(
    private val db: AppDatabase,
    private val cloud: FirestoreSyncRepository? = null
) {

    val syllabusFlow: Flow<List<SyllabusChapterEntity>> = db.syllabusDao().observeAll()
    val focusSessionsFlow: Flow<List<FocusSessionEntity>> = db.focusSessionDao().observeAll()
    val scheduleBlocksFlow: Flow<List<ScheduleBlockEntity>> = db.scheduleBlockDao().observeAll()
    val stickyNotesFlow: Flow<List<StickyNoteEntity>> = db.stickyNoteDao().observeAll()
    val strategyItemsFlow: Flow<List<StrategyItemEntity>> = db.strategyDao().observeAll()
    val radarTracksFlow: Flow<List<RadarTrackEntity>> = db.radarTrackDao().observeAll()
    val agentMetaFlow: Flow<AgentMetaEntity?> = db.agentMetaDao().observe()

    suspend fun ensureSeeded() {
        if (db.syllabusDao().count() == 0) {
            db.syllabusDao().insertAll(SeedData.syllabusChapters())
        }
        if (db.scheduleBlockDao().count() == 0) {
            db.scheduleBlockDao().insertAll(SeedData.scheduleBlocks())
        }
        if (db.stickyNoteDao().count() == 0) {
            db.stickyNoteDao().insertAll(SeedData.stickyNotes())
        }
        if (db.strategyDao().count() == 0) {
            db.strategyDao().insertAll(SeedData.strategyItems())
        }
        if (db.radarTrackDao().count() == 0) {
            db.radarTrackDao().insertAll(SeedData.radarTracks())
        }
        val today = TimeUtils.todayKey()
        val existingMeta = db.agentMetaDao().get()
        if (existingMeta == null) {
            db.agentMetaDao().upsert(AgentMetaEntity(id = 1, streakDays = 1, lastActiveDay = today, soundEnabled = true))
        } else if (existingMeta.lastActiveDay != today) {
            val newStreak = if (TimeUtils.isYesterday(existingMeta.lastActiveDay, today)) {
                existingMeta.streakDays + 1
            } else {
                1
            }
            db.agentMetaDao().upsert(existingMeta.copy(streakDays = newStreak, lastActiveDay = today))
        }
    }

    suspend fun syncCloudProfileOnSignIn() {
        val remote = cloud ?: return
        val localMeta = db.agentMetaDao().get() ?: AgentMetaEntity(lastActiveDay = TimeUtils.todayKey())
        val fetched = remote.fetchProfile().getOrNull()
        if (fetched != null) {
            val merged = localMeta.copy(
                callsign = fetched.callsign.ifBlank { localMeta.callsign },
                totalXp = maxOf(localMeta.totalXp, fetched.totalXp),
                characterClass = fetched.characterClass.ifBlank { localMeta.characterClass },
                themeMode = fetched.themeMode.ifBlank { localMeta.themeMode },
                streakDays = maxOf(localMeta.streakDays, fetched.streakDays),
                soundEnabled = fetched.soundEnabled
            )
            db.agentMetaDao().upsert(merged)
            remote.upsertProfile(merged)
        } else {
            remote.upsertProfile(localMeta)
        }
    }

    suspend fun updateChapterStatus(chapterId: Long, status: ChapterStatus) {
        db.syllabusDao().updateStatus(chapterId, status.name, System.currentTimeMillis())
        db.syllabusDao().getAll().find { it.id == chapterId }?.let { cloud?.syncChapter(it) }
    }

    suspend fun updateChapterNotes(chapterId: Long, notes: String) {
        db.syllabusDao().updateNotes(chapterId, notes, System.currentTimeMillis())
        db.syllabusDao().getAll().find { it.id == chapterId }?.let { cloud?.syncChapter(it) }
    }

    suspend fun logFocusSession(
        modeCode: String,
        subjectCode: SubjectCode,
        chapterTitle: String,
        durationMinutes: Int,
        debriefNote: String
    ) {
        val entity = FocusSessionEntity(
            modeCode = modeCode,
            subjectCode = subjectCode.name,
            chapterTitle = chapterTitle,
            durationMinutes = durationMinutes,
            debriefNote = debriefNote.trim(),
            completedAt = System.currentTimeMillis()
        )
        db.focusSessionDao().insert(entity)
        cloud?.pushFocusSession(entity)
    }

    suspend fun deleteFocusSession(id: Long) {
        val target = db.focusSessionDao().getAll().find { it.id == id }
        db.focusSessionDao().deleteById(id)
        if (target != null) cloud?.deleteFocusSession(target)
    }

    suspend fun toggleScheduleExecuted(hourIndex: Int, executed: Boolean) {
        db.scheduleBlockDao().setExecuted(hourIndex, executed)
        db.scheduleBlockDao().getAll().find { it.hourIndex == hourIndex }?.let { cloud?.syncScheduleBlock(it) }
    }

    suspend fun updateScheduleBlock(block: ScheduleBlockEntity) {
        db.scheduleBlockDao().upsert(block)
        cloud?.syncScheduleBlock(block)
    }

    suspend fun addStickyNote(zone: StickyZone, subjectCode: SubjectCode, title: String, body: String) {
        val entity = StickyNoteEntity(
            zone = zone.name,
            subjectCode = subjectCode.name,
            title = title.trim(),
            body = body.trim(),
            updatedAt = System.currentTimeMillis()
        )
        val insertedId = db.stickyNoteDao().insert(entity)
        cloud?.syncStickyNote(entity.copy(id = insertedId))
    }

    suspend fun moveStickyZone(id: Long, zone: StickyZone) {
        db.stickyNoteDao().moveZone(id, zone.name, System.currentTimeMillis())
        db.stickyNoteDao().getAll().find { it.id == id }?.let { cloud?.syncStickyNote(it) }
    }

    suspend fun deleteStickyNote(id: Long) {
        db.stickyNoteDao().deleteById(id)
        cloud?.deleteStickyNote(id)
    }

    suspend fun setStrategyChecked(id: Long, checked: Boolean) {
        db.strategyDao().setChecked(id, checked)
        db.strategyDao().getAll().find { it.id == id }?.let { cloud?.syncStrategyItem(it) }
    }

    suspend fun addRadarTrack(
        callsign: String,
        title: String,
        subjectCode: SubjectCode,
        threatLevel: RadarThreatLevel,
        angleDeg: Float,
        notes: String
    ) {
        val entity = RadarTrackEntity(
            callsign = callsign.trim().ifBlank { "TRK-${(10..99).random()}" }.uppercase(),
            title = title.trim(),
            subjectCode = subjectCode.name,
            threatLevel = threatLevel.name,
            angleDeg = ((angleDeg % 360f) + 360f) % 360f,
            notes = notes.trim(),
            pingCount = 1,
            lastPingAt = System.currentTimeMillis()
        )
        val insertedId = db.radarTrackDao().insert(entity)
        cloud?.syncRadarTrack(entity.copy(id = insertedId))
    }

    suspend fun updateRadarTrackThreat(id: Long, threatLevel: RadarThreatLevel) {
        db.radarTrackDao().updateThreat(id, threatLevel.name, System.currentTimeMillis())
        db.radarTrackDao().getAll().find { it.id == id }?.let { cloud?.syncRadarTrack(it) }
    }

    suspend fun pingRadarTrack(id: Long) {
        db.radarTrackDao().recordPing(id, System.currentTimeMillis())
        db.radarTrackDao().getAll().find { it.id == id }?.let { cloud?.syncRadarTrack(it) }
    }

    suspend fun deleteRadarTrack(id: Long) {
        db.radarTrackDao().deleteById(id)
        cloud?.deleteRadarTrack(id)
    }

    suspend fun toggleSound(enabled: Boolean) {
        val current = db.agentMetaDao().get() ?: AgentMetaEntity(lastActiveDay = TimeUtils.todayKey())
        val next = current.copy(soundEnabled = enabled)
        db.agentMetaDao().upsert(next)
        cloud?.upsertProfile(next)
    }

    suspend fun addXp(delta: Int): Int {
        if (delta == 0) return db.agentMetaDao().get()?.totalXp ?: 0
        val current = db.agentMetaDao().get() ?: AgentMetaEntity(lastActiveDay = TimeUtils.todayKey())
        val updated = (current.totalXp + delta).coerceAtLeast(0)
        val next = current.copy(totalXp = updated)
        db.agentMetaDao().upsert(next)
        cloud?.upsertProfile(next)
        return updated
    }

    suspend fun setCharacterClass(characterClass: String) {
        val current = db.agentMetaDao().get() ?: AgentMetaEntity(lastActiveDay = TimeUtils.todayKey())
        val next = current.copy(characterClass = characterClass)
        db.agentMetaDao().upsert(next)
        cloud?.upsertProfile(next)
    }

    suspend fun setCallsign(callsign: String) {
        val current = db.agentMetaDao().get() ?: AgentMetaEntity(lastActiveDay = TimeUtils.todayKey())
        val next = current.copy(callsign = callsign.trim().ifBlank { "AGENT ALPHA" }.uppercase())
        db.agentMetaDao().upsert(next)
        cloud?.upsertProfile(next)
    }

    suspend fun setThemeMode(themeMode: String) {
        val current = db.agentMetaDao().get() ?: AgentMetaEntity(lastActiveDay = TimeUtils.todayKey())
        val next = current.copy(themeMode = themeMode)
        db.agentMetaDao().upsert(next)
        cloud?.upsertProfile(next)
    }

    suspend fun exportBackupJson(): String {
        return IntelBackupManager.exportToJson(
            syllabus = db.syllabusDao().getAll(),
            sessions = db.focusSessionDao().getAll(),
            schedule = db.scheduleBlockDao().getAll(),
            stickyNotes = db.stickyNoteDao().getAll(),
            strategyItems = db.strategyDao().getAll(),
            radarTracks = db.radarTrackDao().getAll(),
            meta = db.agentMetaDao().get()
        )
    }

    suspend fun importBackupJson(jsonText: String): Result<Unit> {
        val parsed = IntelBackupManager.parseFromJson(jsonText)
        return parsed.map { backup ->
            db.syllabusDao().clearAll()
            db.focusSessionDao().clearAll()
            db.scheduleBlockDao().clearAll()
            db.stickyNoteDao().clearAll()
            db.strategyDao().clearAll()
            db.radarTrackDao().clearAll()
            db.agentMetaDao().clearAll()

            db.syllabusDao().insertAll(backup.syllabus.ifEmpty { SeedData.syllabusChapters() })
            if (backup.sessions.isNotEmpty()) db.focusSessionDao().insertAll(backup.sessions)
            db.scheduleBlockDao().insertAll(backup.schedule.ifEmpty { SeedData.scheduleBlocks() })
            if (backup.stickyNotes.isNotEmpty()) db.stickyNoteDao().insertAll(backup.stickyNotes)
            db.strategyDao().insertAll(backup.strategyItems.ifEmpty { SeedData.strategyItems() })
            if (backup.radarTracks.isNotEmpty()) db.radarTrackDao().insertAll(backup.radarTracks)
            db.agentMetaDao().upsert(backup.meta)
            cloud?.upsertProfile(backup.meta)
        }
    }

    suspend fun resetAllToDefaults() {
        db.syllabusDao().clearAll()
        db.focusSessionDao().clearAll()
        db.scheduleBlockDao().clearAll()
        db.stickyNoteDao().clearAll()
        db.strategyDao().clearAll()
        db.radarTrackDao().clearAll()
        db.agentMetaDao().clearAll()
        ensureSeeded()
        db.agentMetaDao().get()?.let { cloud?.upsertProfile(it) }
    }
}
