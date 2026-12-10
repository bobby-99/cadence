package com.bobby.cadence.widget

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import com.bobby.cadence.CadenceApp
import com.bobby.cadence.MainActivity
import com.bobby.cadence.data.Actions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Invisible stop for taps inside the widget list: completes the task or opens it in the app,
 * then closes at once. Activities (unlike broadcasts) may always start the app from a widget tap.
 */
class WidgetActionActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val id = intent?.getLongExtra(EXTRA_ID, -1L) ?: -1L
        val kind = intent?.getStringExtra(EXTRA_KIND)
        if (id > 0) {
            val app = applicationContext as CadenceApp
            when (kind) {
                KIND_DONE -> scope.launch {
                    withContext(NonCancellable) {
                        try { app.repo.completeById(id, "widget tick") } catch (e: Exception) { }
                        try { QuickWidgetProvider.refreshNow(app) } catch (e: Exception) { }
                    }
                }
                KIND_OPEN -> startActivity(
                    Intent(this, MainActivity::class.java)
                        .setAction(Intent.ACTION_VIEW)
                        .putExtra(Actions.EXTRA_TASK_ID, id)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                )
            }
        }
        finish()
    }

    companion object {
        const val EXTRA_ID = "task_id"
        const val EXTRA_KIND = "kind"
        const val KIND_DONE = "done"
        const val KIND_OPEN = "open"
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    }
}
