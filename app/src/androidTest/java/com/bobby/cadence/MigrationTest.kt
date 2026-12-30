package com.bobby.cadence

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.bobby.cadence.data.AppDatabase
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Opens a real version-9 database, migrates it, and checks the data survived (P0 R07). Runs on an emulator in CI. */
@RunWith(AndroidJUnit4::class)
class MigrationTest {
    private val name = "migration-test"

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(), AppDatabase::class.java, emptyList(), FrameworkSQLiteOpenHelperFactory(),
    )

    @Test fun habitMarksKeepTheirCountsAndGetAnUnknownGoal() {
        helper.createDatabase(name, 9).apply {
            execSQL("INSERT INTO habit_logs (habitId, day, count) VALUES (1, 20000, 6)")
            execSQL("INSERT INTO habit_logs (habitId, day, count) VALUES (1, 20001, 2)")
            close()
        }
        val db = helper.runMigrationsAndValidate(name, 10, true, AppDatabase.MIGRATION_9_10)
        db.query("SELECT day, count, goal FROM habit_logs ORDER BY day").use { c ->
            assertEquals(2, c.count)
            c.moveToFirst()
            assertEquals(20000L, c.getLong(0)); assertEquals(6, c.getInt(1)); assertEquals(0, c.getInt(2))
            c.moveToNext()
            assertEquals(20001L, c.getLong(0)); assertEquals(2, c.getInt(1)); assertEquals(0, c.getInt(2))
        }
    }

    @Test fun skippedColumnStartsFalseAndTheWholeChainRuns() {
        helper.createDatabase(name, 9).apply {
            execSQL("INSERT INTO habit_logs (habitId, day, count) VALUES (1, 20000, 6)")
            close()
        }
        val db = helper.runMigrationsAndValidate(name, 11, true, AppDatabase.MIGRATION_9_10, AppDatabase.MIGRATION_10_11)
        db.query("SELECT count, goal, skipped FROM habit_logs").use { c ->
            assertEquals(1, c.count)
            c.moveToFirst()
            assertEquals(6, c.getInt(0)); assertEquals(0, c.getInt(1)); assertEquals(0, c.getInt(2))
        }
    }

    @Test fun projectsAndFocusSessionsKeepTheirRowsWithNewDefaults() {
        helper.createDatabase(name, 11).apply {
            execSQL("INSERT INTO projects (id, uuid, name, color, archived, createdAt, updatedAt) VALUES (1, 'p-1', 'Work', -16776961, 0, 5, 6)")
            execSQL("INSERT INTO focus_sessions (id, startedAt, seconds, plannedSeconds, mode, tag, taskId, taskTitle, completed) VALUES (1, 1000, 1500, 1500, 0, 'Study', 0, '', 1)")
            close()
        }
        val db = helper.runMigrationsAndValidate(name, 12, true, AppDatabase.MIGRATION_11_12)
        db.query("SELECT name, color, defaultReminder FROM projects").use { c ->
            assertEquals(1, c.count); c.moveToFirst()
            assertEquals("Work", c.getString(0)); assertEquals(-16776961, c.getInt(1)); assertEquals(-1, c.getInt(2))
        }
        db.query("SELECT tag, seconds, note FROM focus_sessions").use { c ->
            assertEquals(1, c.count); c.moveToFirst()
            assertEquals("Study", c.getString(0)); assertEquals(1500, c.getInt(1)); assertEquals("", c.getString(2))
        }
    }

    @Test fun wholeChainFromNineToFifteenRuns() {
        helper.createDatabase(name, 9).apply {
            execSQL("INSERT INTO habit_logs (habitId, day, count) VALUES (1, 20000, 6)")
            close()
        }
        val db = helper.runMigrationsAndValidate(
            name, 15, true, AppDatabase.MIGRATION_9_10, AppDatabase.MIGRATION_10_11, AppDatabase.MIGRATION_11_12, AppDatabase.MIGRATION_12_13, AppDatabase.MIGRATION_13_14, AppDatabase.MIGRATION_14_15,
        )
        db.query("SELECT count FROM habit_logs").use { c -> assertEquals(1, c.count); c.moveToFirst(); assertEquals(6, c.getInt(0)) }
    }

    @Test fun habitsKeepTheirRowsAndStartWithoutAColour() {
        helper.createDatabase(name, 12).apply {
            execSQL("INSERT INTO habits (id, name, kind, goal, unit, schedule, days, perWeek, reminderMin, showOnTasks, createdAt, position, everyMin, untilMin, icon) VALUES (1, 'Read', 0, 1, '', 0, 127, 3, -1, 0, 5, 0, 0, 1320, '')")
            close()
        }
        val db = helper.runMigrationsAndValidate(name, 13, true, AppDatabase.MIGRATION_12_13)
        db.query("SELECT name, color FROM habits").use { c ->
            assertEquals(1, c.count); c.moveToFirst()
            assertEquals("Read", c.getString(0)); assertEquals(0, c.getInt(1))
        }
    }

    @Test fun habitsKeepTheirRowsAndGetAnEmptyQuestionAndNotes() {
        helper.createDatabase(name, 13).apply {
            execSQL("INSERT INTO habits (id, name, kind, goal, unit, schedule, days, perWeek, reminderMin, showOnTasks, createdAt, position, everyMin, untilMin, icon, color) VALUES (1, 'Read', 0, 1, '', 0, 127, 3, -1, 0, 5, 0, 0, 1320, '', 0)")
            close()
        }
        val db = helper.runMigrationsAndValidate(name, 14, true, AppDatabase.MIGRATION_13_14)
        db.query("SELECT name, question, notes FROM habits").use { c ->
            assertEquals(1, c.count); c.moveToFirst()
            assertEquals("Read", c.getString(0)); assertEquals("", c.getString(1)); assertEquals("", c.getString(2))
        }
    }

    @Test fun habitsAndMarksKeepTheirRowsAndGetArchiveLimitAndNote() {
        helper.createDatabase(name, 14).apply {
            execSQL("INSERT INTO habits (id, name, kind, goal, unit, schedule, days, perWeek, reminderMin, showOnTasks, createdAt, position, everyMin, untilMin, icon, color, question, notes) VALUES (1, 'Read', 1, 3, 'pages', 0, 127, 3, -1, 0, 5, 0, 0, 1320, '', 0, '', '')")
            execSQL("INSERT INTO habit_logs (habitId, day, count, goal, skipped) VALUES (1, 20000, 2, 3, 0)")
            close()
        }
        val db = helper.runMigrationsAndValidate(name, 15, true, AppDatabase.MIGRATION_14_15)
        db.query("SELECT name, goal, archived, atMost FROM habits").use { c ->
            assertEquals(1, c.count); c.moveToFirst()
            assertEquals("Read", c.getString(0)); assertEquals(3, c.getInt(1)); assertEquals(0, c.getInt(2)); assertEquals(0, c.getInt(3))
        }
        db.query("SELECT count, note FROM habit_logs").use { c ->
            assertEquals(1, c.count); c.moveToFirst()
            assertEquals(2, c.getInt(0)); assertEquals("", c.getString(1))
        }
    }
}
