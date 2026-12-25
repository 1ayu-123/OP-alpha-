package com.example.data.remote

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties

@Keep
@IgnoreExtraProperties
data class FsUserProfile(
    val userId: String = "",
    val callsign: String = "AGENT ALPHA",
    val totalXp: Int = 260,
    val characterClass: String = "STRATEGIST",
    val themeMode: String = "RAW_TACTICAL",
    val streakDays: Int = 1,
    val soundEnabled: Boolean = true,
    val lastActiveDay: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsSyllabusChapter(
    @DocumentId val id: String = "",
    val subjectCode: String = "ALGEBRA",
    val chapterNumber: Int = 1,
    val title: String = "",
    val topics: String = "",
    val status: String = "UNEXPLORED",
    val priorityWeight: Int = 1,
    val notes: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsFocusSession(
    @DocumentId val id: String = "",
    val modeCode: String = "RECON-25",
    val subjectCode: String = "ALGEBRA",
    val chapterTitle: String = "",
    val durationMinutes: Int = 25,
    val debriefNote: String = "",
    val completedAtMillis: Long = 0L,
    val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsScheduleBlock(
    @DocumentId val id: String = "",
    val hourIndex: Int = 0,
    val timeLabel: String = "00:00 - 01:00",
    val missionTitle: String = "",
    val subjectTag: String = "",
    val executed: Boolean = false,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsStickyNote(
    @DocumentId val id: String = "",
    val zone: String = "AMBER_INTEL",
    val subjectCode: String = "ALGEBRA",
    val title: String = "",
    val body: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsStrategyItem(
    @DocumentId val id: String = "",
    val category: String = "Science",
    val ruleTitle: String = "",
    val ruleDetail: String = "",
    val checked: Boolean = false,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsRadarTrack(
    @DocumentId val id: String = "",
    val callsign: String = "TRK-01",
    val title: String = "",
    val subjectCode: String = "ALGEBRA",
    val threatLevel: String = "MODERATE",
    val angleDeg: Double = 0.0,
    val notes: String = "",
    val pingCount: Int = 1,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)
