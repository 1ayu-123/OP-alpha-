package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.local.AgentMetaEntity
import com.example.data.local.FocusSessionEntity
import com.example.data.local.RadarTrackEntity
import com.example.data.local.ScheduleBlockEntity
import com.example.data.local.StickyNoteEntity
import com.example.data.local.StrategyItemEntity
import com.example.data.local.SyllabusChapterEntity
import com.example.data.model.ChapterStatus
import com.example.data.model.CharacterClass
import com.example.data.model.MissionThemeMode
import com.example.data.model.RadarThreatLevel
import com.example.data.model.StickyZone
import com.example.data.model.SubjectCode
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Cloud sync repository backed by the provisioned named Firestore database.
 * Uses strict user-scoped paths under /users/{uid}/... matching firestore.rules.
 */
class FirestoreSyncRepository(context: Context) {

    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(
        context.getString(R.string.firestore_database_id)
    )

    private fun requireUserId(): String =
        Firebase.auth.currentUser?.uid
            ?: throw IllegalStateException("Authentication required before accessing cloud intel.")

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private fun safeId(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(100).ifBlank { "item_1" }

    private fun validSubject(raw: String): String =
        SubjectCode.entries.firstOrNull { it.name == raw }?.name ?: SubjectCode.ALGEBRA.name

    private fun validStatus(raw: String): String =
        ChapterStatus.entries.firstOrNull { it.name == raw }?.name ?: ChapterStatus.UNEXPLORED.name

    private fun validZone(raw: String): String =
        StickyZone.entries.firstOrNull { it.name == raw }?.name ?: StickyZone.AMBER_INTEL.name

    private fun validThreat(raw: String): String =
        RadarThreatLevel.entries.firstOrNull { it.name == raw }?.name ?: RadarThreatLevel.MODERATE.name

    private fun validClass(raw: String): String =
        CharacterClass.entries.firstOrNull { it.name == raw }?.name ?: CharacterClass.STRATEGIST.name

    private fun validTheme(raw: String): String =
        MissionThemeMode.entries.firstOrNull { it.name == raw }?.name ?: MissionThemeMode.RAW_TACTICAL.name

    fun observeProfile(uid: String): Flow<FsUserProfile?> {
        val path = "users/$uid"
        return userDoc(uid).snapshots()
            .map { snap ->
                snap.toObject(FsUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                if (error is CancellationException) throw error
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull() ?: error
                handleFirestoreError(fsError, OperationType.GET, path)
                emit(null)
            }
    }

    suspend fun upsertProfile(meta: AgentMetaEntity): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/unauthenticated")
            return Result.failure(e)
        }
        val path = "users/$uid"
        return try {
            val ref = userDoc(uid)
            val existing = ref.get().await()
            if (existing.exists()) {
                val updates = hashMapOf<String, Any>(
                    "callsign" to meta.callsign.trim().ifBlank { "AGENT ALPHA" }.take(40),
                    "totalXp" to meta.totalXp.coerceIn(0, 10_000_000),
                    "characterClass" to validClass(meta.characterClass),
                    "themeMode" to validTheme(meta.themeMode),
                    "streakDays" to meta.streakDays.coerceIn(0, 36_500),
                    "soundEnabled" to meta.soundEnabled,
                    "lastActiveDay" to meta.lastActiveDay.take(20),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.update(updates).await()
            } else {
                val data = hashMapOf<String, Any>(
                    "userId" to uid,
                    "callsign" to meta.callsign.trim().ifBlank { "AGENT ALPHA" }.take(40),
                    "totalXp" to meta.totalXp.coerceIn(0, 10_000_000),
                    "characterClass" to validClass(meta.characterClass),
                    "themeMode" to validTheme(meta.themeMode),
                    "streakDays" to meta.streakDays.coerceIn(0, 36_500),
                    "soundEnabled" to meta.soundEnabled,
                    "lastActiveDay" to meta.lastActiveDay.take(20),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(data).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun syncChapter(chapter: SyllabusChapterEntity): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val docId = safeId("${chapter.subjectCode}_${chapter.chapterNumber}")
        val path = "users/$uid/syllabus/$docId"
        return try {
            val ref = userDoc(uid).collection("syllabus").document(docId)
            val existing = ref.get().await()
            if (existing.exists()) {
                val updates = hashMapOf<String, Any>(
                    "status" to validStatus(chapter.status),
                    "notes" to chapter.notes.take(2000),
                    "priorityWeight" to chapter.priorityWeight.coerceIn(1, 5),
                    "topics" to chapter.topics.take(600),
                    "title" to chapter.title.ifBlank { "Chapter ${chapter.chapterNumber}" }.take(160),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.update(updates).await()
            } else {
                val data = hashMapOf<String, Any>(
                    "subjectCode" to validSubject(chapter.subjectCode),
                    "chapterNumber" to chapter.chapterNumber.coerceIn(1, 100),
                    "title" to chapter.title.ifBlank { "Chapter ${chapter.chapterNumber}" }.take(160),
                    "topics" to chapter.topics.take(600),
                    "status" to validStatus(chapter.status),
                    "priorityWeight" to chapter.priorityWeight.coerceIn(1, 5),
                    "notes" to chapter.notes.take(2000),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(data).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun pushFocusSession(session: FocusSessionEntity): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val docId = safeId("sess_${session.completedAt}_${session.durationMinutes}")
        val path = "users/$uid/focusSessions/$docId"
        return try {
            val data = hashMapOf<String, Any>(
                "modeCode" to session.modeCode.ifBlank { "RECON-25" }.take(32),
                "subjectCode" to validSubject(session.subjectCode),
                "chapterTitle" to session.chapterTitle.ifBlank { "Focus Session" }.take(180),
                "durationMinutes" to session.durationMinutes.coerceIn(1, 600),
                "debriefNote" to session.debriefNote.take(2000),
                "completedAtMillis" to session.completedAt.coerceAtLeast(0L),
                "createdAt" to FieldValue.serverTimestamp()
            )
            userDoc(uid).collection("focusSessions").document(docId).set(data).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteFocusSession(session: FocusSessionEntity): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val docId = safeId("sess_${session.completedAt}_${session.durationMinutes}")
        val path = "users/$uid/focusSessions/$docId"
        return try {
            userDoc(uid).collection("focusSessions").document(docId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun syncScheduleBlock(block: ScheduleBlockEntity): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val docId = safeId("hour_${block.hourIndex}")
        val path = "users/$uid/scheduleBlocks/$docId"
        return try {
            val ref = userDoc(uid).collection("scheduleBlocks").document(docId)
            val existing = ref.get().await()
            if (existing.exists()) {
                val updates = hashMapOf<String, Any>(
                    "timeLabel" to block.timeLabel.ifBlank { "${block.hourIndex}:00" }.take(32),
                    "missionTitle" to block.missionTitle.take(160),
                    "subjectTag" to block.subjectTag.take(40),
                    "executed" to block.isExecuted,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.update(updates).await()
            } else {
                val data = hashMapOf<String, Any>(
                    "hourIndex" to block.hourIndex.coerceIn(0, 23),
                    "timeLabel" to block.timeLabel.ifBlank { "${block.hourIndex}:00" }.take(32),
                    "missionTitle" to block.missionTitle.take(160),
                    "subjectTag" to block.subjectTag.take(40),
                    "executed" to block.isExecuted,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(data).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun syncStickyNote(note: StickyNoteEntity): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val docId = safeId("note_${note.id}")
        val path = "users/$uid/stickyNotes/$docId"
        return try {
            val ref = userDoc(uid).collection("stickyNotes").document(docId)
            val existing = ref.get().await()
            if (existing.exists()) {
                val updates = hashMapOf<String, Any>(
                    "zone" to validZone(note.zone),
                    "subjectCode" to validSubject(note.subjectCode),
                    "title" to note.title.ifBlank { "Intel Note" }.take(140),
                    "body" to note.body.take(1500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.update(updates).await()
            } else {
                val data = hashMapOf<String, Any>(
                    "zone" to validZone(note.zone),
                    "subjectCode" to validSubject(note.subjectCode),
                    "title" to note.title.ifBlank { "Intel Note" }.take(140),
                    "body" to note.body.take(1500),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(data).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteStickyNote(noteId: Long): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val docId = safeId("note_$noteId")
        val path = "users/$uid/stickyNotes/$docId"
        return try {
            userDoc(uid).collection("stickyNotes").document(docId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun syncStrategyItem(item: StrategyItemEntity): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val docId = safeId("strat_${item.id}")
        val path = "users/$uid/strategyItems/$docId"
        return try {
            val ref = userDoc(uid).collection("strategyItems").document(docId)
            val existing = ref.get().await()
            if (existing.exists()) {
                val updates = hashMapOf<String, Any>(
                    "category" to item.category.ifBlank { "Science" }.take(64),
                    "ruleTitle" to item.ruleTitle.ifBlank { "Board Rule" }.take(160),
                    "ruleDetail" to item.ruleDetail.take(1000),
                    "checked" to item.isChecked,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.update(updates).await()
            } else {
                val data = hashMapOf<String, Any>(
                    "category" to item.category.ifBlank { "Science" }.take(64),
                    "ruleTitle" to item.ruleTitle.ifBlank { "Board Rule" }.take(160),
                    "ruleDetail" to item.ruleDetail.take(1000),
                    "checked" to item.isChecked,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(data).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun syncRadarTrack(track: RadarTrackEntity): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val docId = safeId("trk_${track.id}")
        val path = "users/$uid/radarTracks/$docId"
        return try {
            val ref = userDoc(uid).collection("radarTracks").document(docId)
            val existing = ref.get().await()
            if (existing.exists()) {
                val updates = hashMapOf<String, Any>(
                    "callsign" to track.callsign.ifBlank { "TRK-01" }.take(24),
                    "title" to track.title.ifBlank { "Track" }.take(140),
                    "subjectCode" to validSubject(track.subjectCode),
                    "threatLevel" to validThreat(track.threatLevel),
                    "angleDeg" to track.angleDeg.toDouble().coerceIn(0.0, 360.0),
                    "notes" to track.notes.take(1000),
                    "pingCount" to track.pingCount.coerceIn(0, 1_000_000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.update(updates).await()
            } else {
                val data = hashMapOf<String, Any>(
                    "callsign" to track.callsign.ifBlank { "TRK-01" }.take(24),
                    "title" to track.title.ifBlank { "Track" }.take(140),
                    "subjectCode" to validSubject(track.subjectCode),
                    "threatLevel" to validThreat(track.threatLevel),
                    "angleDeg" to track.angleDeg.toDouble().coerceIn(0.0, 360.0),
                    "notes" to track.notes.take(1000),
                    "pingCount" to track.pingCount.coerceIn(0, 1_000_000),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(data).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteRadarTrack(trackId: Long): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val docId = safeId("trk_$trackId")
        val path = "users/$uid/radarTracks/$docId"
        return try {
            userDoc(uid).collection("radarTracks").document(docId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun fetchProfile(): Result<FsUserProfile?> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "users/$uid"
        return try {
            val snap = userDoc(uid).get().await()
            Result.success(
                snap.toObject(FsUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }
}
