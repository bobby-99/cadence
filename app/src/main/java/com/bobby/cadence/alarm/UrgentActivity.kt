package com.bobby.cadence.alarm

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager

/**
 * The full-screen alarm card for High priority tasks. The system starts it from the reminder notification when the phone is
 * locked or the screen is off: it wakes the screen and shows over the lock screen, with the same Done and Snooze buttons
 * as the card that appears over other apps.
 */
class UrgentActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        show(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        show(intent)
    }

    private fun show(i: Intent) {
        val task = i.getTask()
        if (task == null) {
            finish()
            return
        }
        val ctx: Context = this
        val close = {
            // the card was dealt with here, so it must not come back when the phone is unlocked
            PendingCards.remove(ctx, task.id)
            finish()
        }
        setContentView(PriorityCard.build(this, task, PriorityCard.handlers(this, task, close)))
    }
}
