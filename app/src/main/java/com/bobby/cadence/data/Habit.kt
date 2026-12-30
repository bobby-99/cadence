package com.bobby.cadence.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * A habit: something you do again and again. Two kinds only: tick it off, or count it (glasses of water, pages).
 * Days are never stored on the habit; every day that was done is one row in [HabitLog].
 */
@Entity(tableName = "habits")
data class Habit(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    /** 0 = tick off, 1 = count per day */
    val kind: Int = 0,
    /** the count that makes a day done (always 1 for a tick-off habit) */
    val goal: Int = 1,
    /** what is counted, like "glasses"; only for a counting habit */
    val unit: String = "",
    /** 0 = every day, 1 = some days, 2 = a number of days per week */
    val schedule: Int = 0,
    /** which days, for "some days": bit 0 = Monday ... bit 6 = Sunday */
    val days: Int = 127,
    /** how many days a week, for "per week" */
    val perWeek: Int = 3,
    /** reminder time in minutes after midnight, or -1 for none */
    val reminderMin: Int = -1,
    /** also list this habit on the Tasks page */
    val showOnTasks: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val position: Int = 0,
    /** repeat the reminder every this many minutes after [reminderMin] (0 = ring once a day) */
    val everyMin: Int = 0,
    /** the last minute of the day a repeating reminder may ring (minutes after midnight) */
    val untilMin: Int = 22 * 60,
    /** an emoji shown at the left of the row; empty = the first letter of the name */
    val icon: String = "",
    /** ARGB colour of the habit; 0 = take one from the palette by [id] */
    val color: Int = 0,
    /** the question the habit answers each day, like "Did you exercise today?" */
    val question: String = "",
    val notes: String = "",
    /** Put away: hidden everywhere and silent, but every mark is kept, and it can be brought back. */
    val archived: Boolean = false,
    /** A counting habit with a limit: the day is good while the count stays at or under the goal (cigarettes, coffees). */
    val atMost: Boolean = false,
) {
    companion object {
        const val CHECK = 0
        const val COUNT = 1
        const val DAILY = 0
        const val SOME_DAYS = 1
        const val PER_WEEK = 2
        /** "x times in y days": x is [Habit.perWeek], y is stored in [Habit.days] (the days field is unused for this schedule) */
        const val CUSTOM = 3
        const val ALL_DAYS = 127
    }
}

/** What was done on one day: 1 for a tick-off habit, the count for a counting one. A day with nothing has no row. */
@Entity(tableName = "habit_logs", primaryKeys = ["habitId", "day"])
data class HabitLog(
    val habitId: Long,
    /** epoch day */
    val day: Long,
    val count: Int,
    /** The goal that applied when this day was logged; 0 = not recorded (older marks), so the current goal is used. */
    val goal: Int = 0,
    /** A day the person chose to skip (travel, illness): it neither counts as done nor as missed. */
    val skipped: Boolean = false,
    /** A few words about this day. */
    val note: String = "",
)

@Dao
interface HabitDao {
    @Query("SELECT * FROM habits ORDER BY position, id")
    fun observeHabits(): Flow<List<Habit>>

    @Query("SELECT * FROM habits ORDER BY position, id")
    suspend fun getHabits(): List<Habit>

    @Query("SELECT * FROM habits WHERE id = :id")
    suspend fun get(id: Long): Habit?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(h: Habit): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(list: List<Habit>)

    @Query("DELETE FROM habits WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM habits")
    suspend fun deleteAllHabits()

    @Query("SELECT * FROM habit_logs")
    fun observeLogs(): Flow<List<HabitLog>>

    @Query("SELECT * FROM habit_logs")
    suspend fun getLogs(): List<HabitLog>

    @Query("SELECT * FROM habit_logs WHERE habitId = :id")
    suspend fun logsOf(id: Long): List<HabitLog>

    @Query("SELECT * FROM habit_logs WHERE habitId = :id AND day = :day")
    suspend fun getLog(id: Long, day: Long): HabitLog?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun setLog(l: HabitLog)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLogs(list: List<HabitLog>)

    @Query("UPDATE habit_logs SET note = :note WHERE habitId = :id AND day = :day")
    suspend fun setNote(id: Long, day: Long, note: String)

    @Query("DELETE FROM habit_logs WHERE habitId = :id AND day = :day")
    suspend fun clearLog(id: Long, day: Long)

    @Query("DELETE FROM habit_logs WHERE habitId = :id")
    suspend fun clearLogs(id: Long)

    @Query("DELETE FROM habit_logs")
    suspend fun deleteAllLogs()
}
