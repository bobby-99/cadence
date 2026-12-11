package com.bobby.cadence.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

@Entity(tableName = "tasks")
data class Task(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val notes: String = "",
    /** epoch day, null = no date */
    val dueDate: Long? = null,
    /** minutes from midnight, null = all-day */
    val dueTime: Int? = null,
    /** 0 none, 1 low, 2 medium, 3 high */
    val priority: Int = 0,
    val completed: Boolean = false,
    val completedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    /** comma separated "minutes before due" offsets; empty = no reminder */
    val reminders: String = "",
    /** JSON of [Recurrence], null = does not repeat */
    val recurrence: String? = null,
    /** which occurrence of the series this row is (1-based) */
    val occurrence: Int = 1,
    val seriesId: Long = 0,
    val snoozedUntil: Long? = null,
    /** id of the matching event in the phone calendar, if the task was added to it */
    val calendarEventId: Long? = null,
    /** planned length in minutes; used for calendar blocks and focus sessions */
    val durationMin: Int? = null,
    /** identity that is the same on every device; filled in by a database trigger when left empty */
    val uuid: String = "",
    /** epoch millis of the last change to the synced fields; kept up to date by a database trigger */
    val updatedAt: Long = 0L,
    /** uuid of the project this task belongs to, null = none */
    val projectUuid: String? = null,
    /** a calendar event: a block of time with no checkbox. Kept out of Home, shown in the calendar. */
    val isEvent: Boolean = false,
)

/** Remembers that a task was deleted, so the deletion can reach the other devices. */
@Entity(tableName = "deleted_tasks")
data class Tombstone(
    @PrimaryKey val uuid: String,
    val deletedAt: Long,
)

val Task.date: LocalDate? get() = dueDate?.let { LocalDate.ofEpochDay(it) }
val Task.time: LocalTime? get() = dueTime?.let { LocalTime.of(it / 60, it % 60) }
val Task.reminderOffsets: List<Int>
    get() = if (reminders.isBlank()) emptyList() else reminders.split(',').mapNotNull { it.trim().toIntOrNull() }
val Task.rule: Recurrence? get() = recurrence?.let { RecurrenceJson.parse(it) }

object RecurrenceJson {
    fun toJson(r: Recurrence): String = JSONObject().apply {
        put("u", r.unit.name)
        put("i", r.interval)
        put("wd", JSONArray(r.weekDays.map { it.value }))
        put("mm", r.monthMode.name)
        put("dom", r.dayOfMonth)
        put("nth", r.nth)
        put("nwd", r.nthWeekday.value)
        put("et", r.endType.name)
        r.endDate?.let { put("ed", it.toEpochDay()) }
        put("ec", r.endCount)
        put("b", r.basis.name)
    }.toString()

    fun parse(s: String): Recurrence? = try {
        val o = JSONObject(s)
        val days = HashSet<DayOfWeek>()
        val arr = o.optJSONArray("wd")
        if (arr != null) for (i in 0 until arr.length()) days.add(DayOfWeek.of(arr.getInt(i)))
        Recurrence(
            unit = RepeatUnit.valueOf(o.optString("u", "DAY")),
            interval = o.optInt("i", 1).coerceAtLeast(1),
            weekDays = days,
            monthMode = MonthMode.valueOf(o.optString("mm", "DAY_OF_MONTH")),
            dayOfMonth = o.optInt("dom", 0),
            nth = o.optInt("nth", 1),
            nthWeekday = DayOfWeek.of(o.optInt("nwd", 1)),
            endType = EndType.valueOf(o.optString("et", "NEVER")),
            endDate = if (o.has("ed")) LocalDate.ofEpochDay(o.getLong("ed")) else null,
            endCount = o.optInt("ec", 0),
            basis = RepeatBasis.valueOf(o.optString("b", "FROM_DUE")),
        )
    } catch (e: Exception) {
        null
    }
}

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks")
    fun observeAll(): Flow<List<Task>>

    @Query("SELECT * FROM tasks")
    suspend fun getAll(): List<Task>

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun get(id: Long): Task?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(task: Task): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(tasks: List<Task>)

    @Update
    suspend fun update(task: Task)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM tasks WHERE uuid = :uuid")
    suspend fun deleteByUuid(uuid: String)

    @Query("UPDATE tasks SET updatedAt = :at WHERE id = :id")
    suspend fun setUpdatedAt(id: Long, at: Long)

    @Query("UPDATE tasks SET seriesId = :series WHERE id = :id")
    suspend fun setSeries(id: Long, series: Long)

    @Query("DELETE FROM deleted_tasks WHERE uuid = :uuid")
    suspend fun deleteTombstone(uuid: String)

    @Query("SELECT * FROM deleted_tasks")
    suspend fun getTombstones(): List<Tombstone>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putTombstone(t: Tombstone)

    @Query("DELETE FROM deleted_tasks WHERE deletedAt < :before")
    suspend fun pruneTombstones(before: Long)

    @Query("DELETE FROM tasks")
    suspend fun deleteAll()

    /** a deleted project leaves its tasks behind, with no project */
    @Query("UPDATE tasks SET projectUuid = NULL WHERE projectUuid = :uuid")
    suspend fun clearProject(uuid: String)

    @Query("DELETE FROM tasks WHERE completed = 1 AND completedAt IS NOT NULL AND completedAt < :before")
    suspend fun deleteCompletedBefore(before: Long): Int

    /** events that ended long ago are not worth keeping */
    @Query("DELETE FROM tasks WHERE isEvent = 1 AND dueDate IS NOT NULL AND dueDate < :day")
    suspend fun deleteEventsBefore(day: Long)

    @Query("DELETE FROM tasks WHERE completed = 1")
    suspend fun deleteAllCompleted(): Int
}

@Database(
    entities = [Task::class, FocusSession::class, Tombstone::class, Project::class, Subtask::class, Habit::class, HabitLog::class],
    version = 8, exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
    abstract fun focusDao(): FocusDao
    abstract fun projectDao(): ProjectDao
    abstract fun subtaskDao(): SubtaskDao
    abstract fun habitDao(): HabitDao

    companion object {
        fun build(ctx: android.content.Context): AppDatabase =
            Room.databaseBuilder(ctx.applicationContext, AppDatabase::class.java, "cadence.db")
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8)
                .addCallback(object : RoomDatabase.Callback() {
                    // triggers are not part of Room's schema, so make sure they exist on every open
                    override fun onOpen(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                        SyncSql.installTriggers(db)
                    }
                })
                .build()

        private val MIGRATION_7_8 = object : androidx.room.migration.Migration(7, 8) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE habits ADD COLUMN everyMin INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE habits ADD COLUMN untilMin INTEGER NOT NULL DEFAULT 1320")
            }
        }

        private val MIGRATION_6_7 = object : androidx.room.migration.Migration(6, 7) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `habits` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, " +
                        "`kind` INTEGER NOT NULL, `goal` INTEGER NOT NULL, `unit` TEXT NOT NULL, `schedule` INTEGER NOT NULL, " +
                        "`days` INTEGER NOT NULL, `perWeek` INTEGER NOT NULL, `reminderMin` INTEGER NOT NULL, " +
                        "`showOnTasks` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `position` INTEGER NOT NULL)",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `habit_logs` (`habitId` INTEGER NOT NULL, `day` INTEGER NOT NULL, " +
                        "`count` INTEGER NOT NULL, PRIMARY KEY(`habitId`, `day`))",
                )
            }
        }

        private val MIGRATION_5_6 = object : androidx.room.migration.Migration(5, 6) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN isEvent INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_4_5 = object : androidx.room.migration.Migration(4, 5) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN projectUuid TEXT")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `projects` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`uuid` TEXT NOT NULL, `name` TEXT NOT NULL, `color` INTEGER NOT NULL, `archived` INTEGER NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL)",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `subtasks` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`uuid` TEXT NOT NULL, `parentUuid` TEXT NOT NULL, `title` TEXT NOT NULL, `done` INTEGER NOT NULL, " +
                        "`position` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL)",
                )
            }
        }

        private val MIGRATION_3_4 = object : androidx.room.migration.Migration(3, 4) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN uuid TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE tasks ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT 0")
                db.execSQL("CREATE TABLE IF NOT EXISTS `deleted_tasks` (`uuid` TEXT NOT NULL, `deletedAt` INTEGER NOT NULL, PRIMARY KEY(`uuid`))")
                // every existing task gets its own identity and counts as changed now
                db.execSQL("UPDATE tasks SET uuid = lower(hex(randomblob(16))), updatedAt = (strftime('%s','now') * 1000)")
            }
        }

        private val MIGRATION_2_3 = object : androidx.room.migration.Migration(2, 3) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN durationMin INTEGER")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS focus_sessions (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, startedAt INTEGER NOT NULL, " +
                        "seconds INTEGER NOT NULL, plannedSeconds INTEGER NOT NULL, mode INTEGER NOT NULL, " +
                        "tag TEXT NOT NULL, taskId INTEGER NOT NULL, taskTitle TEXT NOT NULL, completed INTEGER NOT NULL)",
                )
            }
        }

        private val MIGRATION_1_2 = object : androidx.room.migration.Migration(1, 2) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN calendarEventId INTEGER")
            }
        }
    }
}
