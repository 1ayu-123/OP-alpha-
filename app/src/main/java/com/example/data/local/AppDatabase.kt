package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        SyllabusChapterEntity::class,
        FocusSessionEntity::class,
        ScheduleBlockEntity::class,
        StickyNoteEntity::class,
        StrategyItemEntity::class,
        RadarTrackEntity::class,
        AgentMetaEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun syllabusDao(): SyllabusDao
    abstract fun focusSessionDao(): FocusSessionDao
    abstract fun scheduleBlockDao(): ScheduleBlockDao
    abstract fun stickyNoteDao(): StickyNoteDao
    abstract fun strategyDao(): StrategyDao
    abstract fun radarTrackDao(): RadarTrackDao
    abstract fun agentMetaDao(): AgentMetaDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "operation_alpha_intel.db"
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
