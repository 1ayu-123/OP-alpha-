package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SyllabusDao {
    @Query("SELECT * FROM syllabus_chapters ORDER BY subjectCode ASC, chapterNumber ASC")
    fun observeAll(): Flow<List<SyllabusChapterEntity>>

    @Query("SELECT * FROM syllabus_chapters ORDER BY subjectCode ASC, chapterNumber ASC")
    suspend fun getAll(): List<SyllabusChapterEntity>

    @Query("SELECT COUNT(*) FROM syllabus_chapters")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<SyllabusChapterEntity>)

    @Update
    suspend fun update(item: SyllabusChapterEntity)

    @Query("UPDATE syllabus_chapters SET status = :status, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateStatus(id: Long, status: String, updatedAt: Long)

    @Query("UPDATE syllabus_chapters SET notes = :notes, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateNotes(id: Long, notes: String, updatedAt: Long)

    @Query("DELETE FROM syllabus_chapters")
    suspend fun clearAll()
}

@Dao
interface FocusSessionDao {
    @Query("SELECT * FROM focus_sessions ORDER BY completedAt DESC")
    fun observeAll(): Flow<List<FocusSessionEntity>>

    @Query("SELECT * FROM focus_sessions ORDER BY completedAt DESC")
    suspend fun getAll(): List<FocusSessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: FocusSessionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(sessions: List<FocusSessionEntity>)

    @Query("DELETE FROM focus_sessions WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM focus_sessions")
    suspend fun clearAll()
}

@Dao
interface ScheduleBlockDao {
    @Query("SELECT * FROM schedule_blocks ORDER BY hourIndex ASC")
    fun observeAll(): Flow<List<ScheduleBlockEntity>>

    @Query("SELECT * FROM schedule_blocks ORDER BY hourIndex ASC")
    suspend fun getAll(): List<ScheduleBlockEntity>

    @Query("SELECT COUNT(*) FROM schedule_blocks")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(blocks: List<ScheduleBlockEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(block: ScheduleBlockEntity)

    @Query("UPDATE schedule_blocks SET isExecuted = :executed WHERE hourIndex = :hourIndex")
    suspend fun setExecuted(hourIndex: Int, executed: Boolean)

    @Query("DELETE FROM schedule_blocks")
    suspend fun clearAll()
}

@Dao
interface StickyNoteDao {
    @Query("SELECT * FROM sticky_notes ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<StickyNoteEntity>>

    @Query("SELECT * FROM sticky_notes ORDER BY updatedAt DESC")
    suspend fun getAll(): List<StickyNoteEntity>

    @Query("SELECT COUNT(*) FROM sticky_notes")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(note: StickyNoteEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(notes: List<StickyNoteEntity>)

    @Query("UPDATE sticky_notes SET zone = :zone, updatedAt = :updatedAt WHERE id = :id")
    suspend fun moveZone(id: Long, zone: String, updatedAt: Long)

    @Query("DELETE FROM sticky_notes WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM sticky_notes")
    suspend fun clearAll()
}

@Dao
interface StrategyDao {
    @Query("SELECT * FROM strategy_items ORDER BY category ASC, id ASC")
    fun observeAll(): Flow<List<StrategyItemEntity>>

    @Query("SELECT * FROM strategy_items ORDER BY category ASC, id ASC")
    suspend fun getAll(): List<StrategyItemEntity>

    @Query("SELECT COUNT(*) FROM strategy_items")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<StrategyItemEntity>)

    @Query("UPDATE strategy_items SET isChecked = :checked WHERE id = :id")
    suspend fun setChecked(id: Long, checked: Boolean)

    @Query("DELETE FROM strategy_items")
    suspend fun clearAll()
}

@Dao
interface RadarTrackDao {
    @Query("SELECT * FROM radar_tracks ORDER BY lastPingAt DESC")
    fun observeAll(): Flow<List<RadarTrackEntity>>

    @Query("SELECT * FROM radar_tracks ORDER BY lastPingAt DESC")
    suspend fun getAll(): List<RadarTrackEntity>

    @Query("SELECT COUNT(*) FROM radar_tracks")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(track: RadarTrackEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(tracks: List<RadarTrackEntity>)

    @Query("UPDATE radar_tracks SET threatLevel = :threatLevel, lastPingAt = :pingAt WHERE id = :id")
    suspend fun updateThreat(id: Long, threatLevel: String, pingAt: Long)

    @Query("UPDATE radar_tracks SET pingCount = pingCount + 1, lastPingAt = :pingAt WHERE id = :id")
    suspend fun recordPing(id: Long, pingAt: Long)

    @Query("DELETE FROM radar_tracks WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM radar_tracks")
    suspend fun clearAll()
}

@Dao
interface AgentMetaDao {
    @Query("SELECT * FROM agent_meta WHERE id = 1")
    fun observe(): Flow<AgentMetaEntity?>

    @Query("SELECT * FROM agent_meta WHERE id = 1")
    suspend fun get(): AgentMetaEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(meta: AgentMetaEntity)

    @Query("DELETE FROM agent_meta")
    suspend fun clearAll()
}
