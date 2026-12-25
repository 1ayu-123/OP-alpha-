package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "syllabus_chapters")
data class SyllabusChapterEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subjectCode: String, // SubjectCode.name
    val chapterNumber: Int,
    val title: String,
    val topics: String,
    val status: String, // ChapterStatus.name
    val priorityWeight: Int, // 1..3 (3 = high weightage)
    val notes: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "focus_sessions")
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val modeCode: String,
    val subjectCode: String,
    val chapterTitle: String,
    val durationMinutes: Int,
    val debriefNote: String,
    val completedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "schedule_blocks")
data class ScheduleBlockEntity(
    @PrimaryKey val hourIndex: Int, // 0..23
    val timeLabel: String, // e.g. "05:00 - 06:00"
    val missionTitle: String,
    val subjectTag: String,
    val isExecuted: Boolean = false
)

@Entity(tableName = "sticky_notes")
data class StickyNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val zone: String, // StickyZone.name
    val subjectCode: String,
    val title: String,
    val body: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "strategy_items")
data class StrategyItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: String, // "Science", "Algebra & Geometry", "Languages"
    val ruleTitle: String,
    val ruleDetail: String,
    val isChecked: Boolean = false
)

@Entity(tableName = "radar_tracks")
data class RadarTrackEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val callsign: String,
    val title: String,
    val subjectCode: String,
    val threatLevel: String, // RadarThreatLevel.name
    val angleDeg: Float,
    val notes: String = "",
    val pingCount: Int = 1,
    val lastPingAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "agent_meta")
data class AgentMetaEntity(
    @PrimaryKey val id: Int = 1,
    val streakDays: Int = 1,
    val lastActiveDay: String = "",
    val soundEnabled: Boolean = true,
    val callsign: String = "AGENT ALPHA",
    val totalXp: Int = 260,
    val characterClass: String = "STRATEGIST",
    val themeMode: String = "RAW_TACTICAL"
)
