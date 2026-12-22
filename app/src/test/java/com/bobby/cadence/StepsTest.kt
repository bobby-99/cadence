package com.bobby.cadence

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import com.bobby.cadence.alarm.ReminderScheduler
import com.bobby.cadence.data.AppDatabase
import com.bobby.cadence.data.BackupManager
import com.bobby.cadence.data.Prefs
import com.bobby.cadence.data.SyncSql
import com.bobby.cadence.data.SubDraft
import com.bobby.cadence.data.Task
import com.bobby.cadence.data.TaskRepository
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Steps typed in the editor stay with their task after saving (4.8.0 bug: the new task lost its uuid). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class StepsTest {
    private lateinit var ctx: Context
    private lateinit var db: AppDatabase
    private lateinit var repo: TaskRepository

    @Before fun setUp() {
        ctx = ApplicationProvider.getApplicationContext()
        File(ctx.filesDir, TaskRepository.SAFETY_FILE).delete()
        db = Room.inMemoryDatabaseBuilder(ctx, AppDatabase::class.java)
            .allowMainThreadQueries()
            .addCallback(object : RoomDatabase.Callback() {
                override fun onOpen(db: SupportSQLiteDatabase) { SyncSql.installTriggers(db) }
            })
            .build()
        val prefs = Prefs(ctx)
        repo = TaskRepository(ctx, db.taskDao(), ReminderScheduler(ctx, prefs), prefs, db.focusDao(), db.projectDao(), db.subtaskDao())
        repo.database = db
    }

    @After fun tearDown() { db.close() }

    @Test fun aNewTaskKeepsItsUuidAndItsSteps() = runBlocking {
        val id = repo.add(Task(title = "T", projectUuid = "p"))
        val t = db.taskDao().get(id)!!
        assertTrue(t.uuid.isNotEmpty())
        repo.saveSubtasks(t.uuid, listOf(SubDraft(null, "task 1", false), SubDraft(null, "task 2", false)))
        val steps = db.subtaskDao().forParent(t.uuid)
        assertEquals(listOf("task 1", "task 2"), steps.sortedBy { it.position }.map { it.title })
        // editing and saving again keeps them
        repo.saveSubtasks(t.uuid, steps.map { SubDraft(it.uuid, it.title, it.done) })
        assertEquals(2, db.subtaskDao().forParent(t.uuid).size)
    }
}

