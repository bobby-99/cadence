package com.bobby.cadence

import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import android.app.Application
import com.bobby.cadence.alarm.Notifier
import com.bobby.cadence.alarm.RescheduleWorker
import com.bobby.cadence.alarm.ReminderScheduler
import com.bobby.cadence.data.AppDatabase
import com.bobby.cadence.data.Prefs
import com.bobby.cadence.data.TaskRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class CadenceApp : Application() {
    lateinit var prefs: Prefs
        private set
    lateinit var db: AppDatabase
        private set
    lateinit var scheduler: ReminderScheduler
        private set
    lateinit var repo: TaskRepository
        private set
    lateinit var habits: com.bobby.cadence.data.HabitRepository
        private set
    lateinit var focus: com.bobby.cadence.alarm.FocusEngine
        private set

    // a failure in background work must never take the whole app (and its reminders) down
    private val appScope = CoroutineScope(
        SupervisorJob() + Dispatchers.IO + kotlinx.coroutines.CoroutineExceptionHandler { _, _ -> },
    )

    /** Redraws the home-screen widgets now, in the background. */
    fun refreshWidgets() {
        appScope.launch {
            try {
                com.bobby.cadence.widget.QuickWidgetProvider.refreshNow(this@CadenceApp)
            } catch (e: Exception) {
            }
        }
    }

    /** Syncs now, in the background. */
    fun syncNow() {
        appScope.launch {
            try {
                com.bobby.cadence.data.SyncRunner.run(this@CadenceApp)
            } catch (e: Exception) {
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        prefs = Prefs(this)
        db = AppDatabase.build(this)
        scheduler = ReminderScheduler(this, prefs)
        repo = TaskRepository(this, db.taskDao(), scheduler, prefs, db.focusDao(), db.projectDao(), db.subtaskDao())
        habits = com.bobby.cadence.data.HabitRepository(this, db.habitDao())
        repo.habitRepo = habits
        focus = com.bobby.cadence.alarm.FocusEngine(this, db.focusDao(), prefs)
        Notifier.ensureChannel(this)
        com.bobby.cadence.alarm.UnlockReceiver.register(this)
        appScope.launch {
            try {
                repo.cleanup()
                repo.rescheduleAll()
                focus.onBoot()
            } catch (e: Exception) {
            }
        }
        // keep the home-screen widget in step with the task list
        appScope.launch {
            db.taskDao().observeAll().collect {
                kotlinx.coroutines.delay(80)
                try {
                    com.bobby.cadence.widget.QuickWidgetProvider.refresh(this@CadenceApp)
                } catch (e: Exception) {
                }
            }
        }
        // widgets follow the accent colour and the typeface
        appScope.launch {
            prefs.state.map { listOf(it.accent, it.accentSeed, it.font, it.customFontName) }.distinctUntilChanged().collect {
                try {
                    com.bobby.cadence.widget.QuickWidgetProvider.refresh(this@CadenceApp, true)
                } catch (e: Exception) {
                }
            }
        }
        // optional quick-add notification (also brought back after a reboot, since the app starts then)
        appScope.launch {
            prefs.state.map { it.quickNotif }.distinctUntilChanged().collect { on ->
                try {
                    com.bobby.cadence.alarm.QuickAddNotification.update(this@CadenceApp, on)
                } catch (e: Exception) {
                }
            }
        }
        // sync with the shared folder a few seconds after any change to the list (and once at start)
        appScope.launch {
            db.taskDao().observeAll().collectLatest {
                kotlinx.coroutines.delay(4000)
                try {
                    com.bobby.cadence.data.SyncRunner.run(this@CadenceApp)
                } catch (e: Exception) {
                }
            }
        }
        try {
            RescheduleWorker.enqueue(this)
        } catch (e: Exception) {
        }
    }
}
