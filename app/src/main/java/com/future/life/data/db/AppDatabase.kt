package com.future.life.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        HabitEntity::class,
        HabitLogEntity::class,
        TaskEntity::class,
        SubtaskEntity::class,
        EventEntity::class,
        ActivityEntity::class,
        RoutineEntity::class,
        RoutineItemEntity::class,
        GoalEntity::class,
        MilestoneEntity::class,
        GoalUpdateEntity::class,
        TrackerEntity::class,
        TrackerEntryEntity::class,
        NoteEntity::class,
        FocusSessionEntity::class
    ],
    version = 2,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun habitDao(): HabitDao
    abstract fun taskDao(): TaskDao
    abstract fun eventDao(): EventDao
    abstract fun activityDao(): ActivityDao
    abstract fun routineDao(): RoutineDao
    abstract fun goalDao(): GoalDao
    abstract fun trackerDao(): TrackerDao
    abstract fun noteDao(): NoteDao
    abstract fun focusDao(): FocusDao
    abstract fun dashboardDao(): DashboardDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE INDEX IF NOT EXISTS index_habit_logs_date ON habit_logs(date)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_habit_logs_completed_date ON habit_logs(completed, date)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_habit_logs_missed_date ON habit_logs(missed, date)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_tasks_completedAt ON tasks(completedAt)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_tasks_archived_completed_dueAt ON tasks(archived, completed, dueAt)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_tasks_archived_completed_scheduledStart ON tasks(archived, completed, scheduledStart)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_events_startAt_recurrence ON events(startAt, recurrence)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_tracker_entries_date ON tracker_entries(date)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_focus_sessions_mode_startedAt ON focus_sessions(mode, startedAt)")
            }
        }

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "future.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { instance = it }
            }
    }
}
