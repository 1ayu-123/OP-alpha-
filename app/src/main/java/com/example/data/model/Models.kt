package com.example.data.model

enum class MissionThemeMode(val title: String, val code: String, val tagline: String) {
    RAW_TACTICAL(
        title = "R&AW Tactical",
        code = "RAW-OPS",
        tagline = "Obsidian charcoal, classified amber & radar emerald"
    ),
    SPACE_MISSION(
        title = "Space Mission",
        code = "ORBITAL-1",
        tagline = "Deep cosmic void, orbital cyan & nebula violet"
    )
}

enum class CharacterClass(
    val title: String,
    val spaceTitle: String,
    val bonusLabel: String,
    val code: String
) {
    STRATEGIST("Tactical Strategist", "Flight Navigator", "+15% Vault & Planner Focus", "STR"),
    SNIPER("Precision Sniper", "Telemetry Specialist", "+15% Math & Sci Mastery", "SNP"),
    RECON("Shadow Recon", "Orbital Scout", "+15% Radar Ping Speed", "RCN"),
    COMMANDER("Mission Commander", "Station Director", "+15% Long Mock Bonus", "CMD");

    fun displayTitle(themeMode: MissionThemeMode): String =
        if (themeMode == MissionThemeMode.SPACE_MISSION) spaceTitle else title
}

data class AgentProgression(
    val totalXp: Int,
    val level: Int,
    val currentLevelXp: Int,
    val xpForNextLevel: Int,
    val progressFraction: Float,
    val rankTitle: String
) {
    companion object {
        fun fromXp(totalXp: Int, themeMode: MissionThemeMode): AgentProgression {
            val safeXp = totalXp.coerceAtLeast(0)
            var level = 1
            var remaining = safeXp
            var needed = 200
            while (remaining >= needed && level < 99) {
                remaining -= needed
                level++
                needed = 200 + (level - 1) * 75
            }
            val rankTitle = when {
                themeMode == MissionThemeMode.SPACE_MISSION -> when {
                    level >= 20 -> "ORBITAL DIRECTOR"
                    level >= 14 -> "FLIGHT COMMANDER"
                    level >= 9 -> "MISSION SPECIALIST"
                    level >= 5 -> "FLIGHT ENGINEER"
                    level >= 2 -> "ORBITAL CADET"
                    else -> "STAR RECRUIT"
                }
                else -> when {
                    level >= 20 -> "ALPHA DIRECTOR"
                    level >= 14 -> "STATION CHIEF"
                    level >= 9 -> "SHADOW OPERATIVE"
                    level >= 5 -> "FIELD ANALYST"
                    level >= 2 -> "JUNIOR AGENT"
                    else -> "RECRUIT"
                }
            }
            return AgentProgression(
                totalXp = safeXp,
                level = level,
                currentLevelXp = remaining,
                xpForNextLevel = needed,
                progressFraction = (remaining.toFloat() / needed.toFloat()).coerceIn(0f, 1f),
                rankTitle = rankTitle
            )
        }
    }
}

enum class SubjectCode(
    val shortLabel: String,
    val displayName: String,
    val sectorStartDeg: Float,
    val sectorEndDeg: Float
) {
    ALGEBRA("ALG", "Mathematics I (Algebra)", 0f, 60f),
    GEOMETRY("GEO", "Mathematics II (Geometry)", 60f, 120f),
    SCIENCE_1("SCI-1", "Science & Tech I", 120f, 180f),
    SCIENCE_2("SCI-2", "Science & Tech II", 180f, 240f),
    LANG_SS("L&SS", "Languages & Social Studies", 240f, 300f),
    PRACTICAL("PRAC", "Practicals & Orals", 300f, 360f)
}

enum class ChapterStatus(val badge: String, val label: String) {
    UNEXPLORED("[UNEXPLORED]", "Unexplored"),
    IN_PROGRESS("[IN PROGRESS]", "In Progress"),
    MASTERED("[MASTERED]", "Mastered");

    fun next(): ChapterStatus = when (this) {
        UNEXPLORED -> IN_PROGRESS
        IN_PROGRESS -> MASTERED
        MASTERED -> UNEXPLORED
    }
}

enum class StickyZone(val badge: String, val title: String) {
    RED_ALERT("[RED ALERT]", "Weak Topics & Mistakes"),
    AMBER_INTEL("[AMBER INTEL]", "Pending Tasks / PYQs"),
    GREEN_CLEARED("[GREEN CLEARED]", "Mastered")
}

enum class FocusMode(
    val title: String,
    val subtitle: String,
    val focusMinutes: Int,
    val restMinutes: Int,
    val code: String
) {
    STANDARD_RECON("Standard Intel Recon", "25m Focus / 5m Rest", 25, 5, "RECON-25"),
    DEEP_INTERROGATION("Deep Interrogation", "50m Focus / 10m Rest", 50, 10, "PAPER-50"),
    MOCK_40("40-Mark Board Sim", "120m Continuous", 120, 0, "SIM-40M"),
    MOCK_80("80-Mark Board Sim", "180m Continuous", 180, 0, "SIM-80M")
}

enum class RadarBlipSource {
    SYLLABUS,
    STICKY_NOTE,
    CUSTOM_TRACK
}

enum class RadarThreatLevel(val label: String, val ringRadiusFraction: Float) {
    CRITICAL("CRITICAL", 0.28f),
    HIGH("HIGH", 0.52f),
    MODERATE("MODERATE", 0.74f),
    SECURED("SECURED", 0.90f)
}

data class RadarBlip(
    val id: String,
    val callsign: String,
    val title: String,
    val detail: String,
    val subjectCode: SubjectCode,
    val angleDeg: Float,
    val radiusFraction: Float,
    val threat: RadarThreatLevel,
    val source: RadarBlipSource,
    val statusBadge: String,
    val entityId: Long,
    val lastPingLabel: String = "LIVE"
)

data class CountdownSnapshot(
    val days: Long,
    val hours: Long,
    val minutes: Long,
    val seconds: Long,
    val isComplete: Boolean
)
