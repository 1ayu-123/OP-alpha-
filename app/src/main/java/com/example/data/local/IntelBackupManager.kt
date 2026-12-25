package com.example.data.local

import com.example.data.model.RadarBlip
import com.example.data.model.RadarBlipSource
import com.example.data.model.RadarThreatLevel
import com.example.data.model.StickyZone
import com.example.data.model.SubjectCode
import org.json.JSONArray
import org.json.JSONObject

object IntelBackupManager {

    fun exportToJson(
        syllabus: List<SyllabusChapterEntity>,
        sessions: List<FocusSessionEntity>,
        schedule: List<ScheduleBlockEntity>,
        stickyNotes: List<StickyNoteEntity>,
        strategyItems: List<StrategyItemEntity>,
        radarTracks: List<RadarTrackEntity>,
        meta: AgentMetaEntity?
    ): String {
        val root = JSONObject()
        root.put("schema", "OPERATION_ALPHA_INTEL_V1")
        root.put("exportedAt", System.currentTimeMillis())

        val syllabusArr = JSONArray()
        syllabus.forEach { ch ->
            syllabusArr.put(JSONObject().apply {
                put("subjectCode", ch.subjectCode)
                put("chapterNumber", ch.chapterNumber)
                put("title", ch.title)
                put("topics", ch.topics)
                put("status", ch.status)
                put("priorityWeight", ch.priorityWeight)
                put("notes", ch.notes)
                put("updatedAt", ch.updatedAt)
            })
        }
        root.put("syllabus", syllabusArr)

        val sessionsArr = JSONArray()
        sessions.forEach { s ->
            sessionsArr.put(JSONObject().apply {
                put("modeCode", s.modeCode)
                put("subjectCode", s.subjectCode)
                put("chapterTitle", s.chapterTitle)
                put("durationMinutes", s.durationMinutes)
                put("debriefNote", s.debriefNote)
                put("completedAt", s.completedAt)
            })
        }
        root.put("focusSessions", sessionsArr)

        val scheduleArr = JSONArray()
        schedule.forEach { b ->
            scheduleArr.put(JSONObject().apply {
                put("hourIndex", b.hourIndex)
                put("timeLabel", b.timeLabel)
                put("missionTitle", b.missionTitle)
                put("subjectTag", b.subjectTag)
                put("isExecuted", b.isExecuted)
            })
        }
        root.put("scheduleBlocks", scheduleArr)

        val notesArr = JSONArray()
        stickyNotes.forEach { n ->
            notesArr.put(JSONObject().apply {
                put("zone", n.zone)
                put("subjectCode", n.subjectCode)
                put("title", n.title)
                put("body", n.body)
                put("updatedAt", n.updatedAt)
            })
        }
        root.put("stickyNotes", notesArr)

        val strategyArr = JSONArray()
        strategyItems.forEach { st ->
            strategyArr.put(JSONObject().apply {
                put("category", st.category)
                put("ruleTitle", st.ruleTitle)
                put("ruleDetail", st.ruleDetail)
                put("isChecked", st.isChecked)
            })
        }
        root.put("strategyItems", strategyArr)

        val tracksArr = JSONArray()
        radarTracks.forEach { t ->
            tracksArr.put(JSONObject().apply {
                put("callsign", t.callsign)
                put("title", t.title)
                put("subjectCode", t.subjectCode)
                put("threatLevel", t.threatLevel)
                put("angleDeg", t.angleDeg.toDouble())
                put("notes", t.notes)
                put("pingCount", t.pingCount)
                put("lastPingAt", t.lastPingAt)
            })
        }
        root.put("radarTracks", tracksArr)

        if (meta != null) {
            root.put("agentMeta", JSONObject().apply {
                put("streakDays", meta.streakDays)
                put("lastActiveDay", meta.lastActiveDay)
                put("soundEnabled", meta.soundEnabled)
                put("callsign", meta.callsign)
                put("totalXp", meta.totalXp)
                put("characterClass", meta.characterClass)
                put("themeMode", meta.themeMode)
            })
        }
        return root.toString(2)
    }

    data class ParsedBackup(
        val syllabus: List<SyllabusChapterEntity>,
        val sessions: List<FocusSessionEntity>,
        val schedule: List<ScheduleBlockEntity>,
        val stickyNotes: List<StickyNoteEntity>,
        val strategyItems: List<StrategyItemEntity>,
        val radarTracks: List<RadarTrackEntity>,
        val meta: AgentMetaEntity
    )

    fun parseFromJson(jsonText: String): Result<ParsedBackup> = runCatching {
        val root = JSONObject(jsonText)
        require(root.has("syllabus") || root.has("focusSessions") || root.has("radarTracks")) {
            "Unrecognized Operation Alpha intel format."
        }

        val syllabus = mutableListOf<SyllabusChapterEntity>()
        root.optJSONArray("syllabus")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                syllabus.add(
                    SyllabusChapterEntity(
                        subjectCode = o.optString("subjectCode", SubjectCode.ALGEBRA.name),
                        chapterNumber = o.optInt("chapterNumber", i + 1),
                        title = o.getString("title"),
                        topics = o.optString("topics", ""),
                        status = o.optString("status", "UNEXPLORED"),
                        priorityWeight = o.optInt("priorityWeight", 2),
                        notes = o.optString("notes", ""),
                        updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
            }
        }

        val sessions = mutableListOf<FocusSessionEntity>()
        root.optJSONArray("focusSessions")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                sessions.add(
                    FocusSessionEntity(
                        modeCode = o.optString("modeCode", "RECON-25"),
                        subjectCode = o.optString("subjectCode", SubjectCode.ALGEBRA.name),
                        chapterTitle = o.optString("chapterTitle", ""),
                        durationMinutes = o.optInt("durationMinutes", 25),
                        debriefNote = o.optString("debriefNote", ""),
                        completedAt = o.optLong("completedAt", System.currentTimeMillis())
                    )
                )
            }
        }

        val schedule = mutableListOf<ScheduleBlockEntity>()
        root.optJSONArray("scheduleBlocks")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                schedule.add(
                    ScheduleBlockEntity(
                        hourIndex = o.getInt("hourIndex"),
                        timeLabel = o.optString("timeLabel", ""),
                        missionTitle = o.optString("missionTitle", ""),
                        subjectTag = o.optString("subjectTag", "OPS"),
                        isExecuted = o.optBoolean("isExecuted", false)
                    )
                )
            }
        }

        val notes = mutableListOf<StickyNoteEntity>()
        root.optJSONArray("stickyNotes")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                notes.add(
                    StickyNoteEntity(
                        zone = o.optString("zone", StickyZone.AMBER_INTEL.name),
                        subjectCode = o.optString("subjectCode", SubjectCode.ALGEBRA.name),
                        title = o.getString("title"),
                        body = o.optString("body", ""),
                        updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
            }
        }

        val strategy = mutableListOf<StrategyItemEntity>()
        root.optJSONArray("strategyItems")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                strategy.add(
                    StrategyItemEntity(
                        category = o.optString("category", "Science"),
                        ruleTitle = o.getString("ruleTitle"),
                        ruleDetail = o.optString("ruleDetail", ""),
                        isChecked = o.optBoolean("isChecked", false)
                    )
                )
            }
        }

        val tracks = mutableListOf<RadarTrackEntity>()
        root.optJSONArray("radarTracks")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                tracks.add(
                    RadarTrackEntity(
                        callsign = o.optString("callsign", "TRK-${i + 1}"),
                        title = o.getString("title"),
                        subjectCode = o.optString("subjectCode", SubjectCode.ALGEBRA.name),
                        threatLevel = o.optString("threatLevel", RadarThreatLevel.HIGH.name),
                        angleDeg = o.optDouble("angleDeg", (i * 47.0) % 360.0).toFloat(),
                        notes = o.optString("notes", ""),
                        pingCount = o.optInt("pingCount", 1),
                        lastPingAt = o.optLong("lastPingAt", System.currentTimeMillis())
                    )
                )
            }
        }

        val metaObj = root.optJSONObject("agentMeta")
        val meta = AgentMetaEntity(
            id = 1,
            streakDays = metaObj?.optInt("streakDays", 1) ?: 1,
            lastActiveDay = metaObj?.optString("lastActiveDay", "") ?: "",
            soundEnabled = metaObj?.optBoolean("soundEnabled", true) ?: true,
            callsign = metaObj?.optString("callsign", "AGENT ALPHA") ?: "AGENT ALPHA",
            totalXp = metaObj?.optInt("totalXp", 260) ?: 260,
            characterClass = metaObj?.optString("characterClass", "STRATEGIST") ?: "STRATEGIST",
            themeMode = metaObj?.optString("themeMode", "RAW_TACTICAL") ?: "RAW_TACTICAL"
        )

        ParsedBackup(syllabus, sessions, schedule, notes, strategy, tracks, meta)
    }
}
