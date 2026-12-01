package com.bobby.cadence.alarm

import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import com.bobby.cadence.CadenceApp
import kotlinx.coroutines.launch

/**
 * Priority cards that came due while the phone was off or locked.
 * The notification is posted straight away; the card waits here and is shown once the phone is
 * in use again (screen on and unlocked), so it is never drawn over the lock screen.
 */
object PendingCards {
    private const val FILE = "pending_cards"
    private const val KEY = "ids"
    /** a card older than this is no longer worth interrupting for; the notification is still there */
    private const val MAX_AGE_MS = 6 * 60 * 60 * 1000L

    private fun prefs(ctx: Context) = ctx.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    @Synchronized
    fun add(ctx: Context, id: Long) {
        val p = prefs(ctx)
        val kept = read(p).filter { it.first != id } + (id to System.currentTimeMillis())
        write(p, kept)
    }

    @Synchronized
    fun remove(ctx: Context, id: Long) {
        val p = prefs(ctx)
        write(p, read(p).filter { it.first != id })
    }

    /** Takes every waiting id (newest last) and empties the list. */
    @Synchronized
    fun drain(ctx: Context): List<Long> {
        val p = prefs(ctx)
        val now = System.currentTimeMillis()
        val ids = read(p).filter { now - it.second < MAX_AGE_MS }.map { it.first }
        write(p, emptyList())
        return ids
    }

    private fun read(p: android.content.SharedPreferences): List<Pair<Long, Long>> =
        (p.getString(KEY, "") ?: "").split(',').mapNotNull {
            val parts = it.split(':')
            val id = parts.getOrNull(0)?.toLongOrNull() ?: return@mapNotNull null
            id to (parts.getOrNull(1)?.toLongOrNull() ?: 0L)
        }

    private fun write(p: android.content.SharedPreferences, v: List<Pair<Long, Long>>) {
        p.edit().putString(KEY, v.joinToString(",") { "${it.first}:${it.second}" }).apply()
    }

    /** Called when the phone may have just become usable. Shows the most recent waiting card. */
    fun flush(ctx: Context) {
        val app = ctx.applicationContext as? CadenceApp ?: return
        if (!OverlayService.canDraw(app) || !OverlayService.phoneInUse(app)) return
        val ids = drain(app)
        if (ids.isEmpty()) return
        runAsyncGlobal {
            val tasks = ids.mapNotNull { app.repo.get(it) }.filter { !it.completed }
            val pick = tasks.maxWithOrNull(compareBy({ it.priority }, { ids.indexOf(it.id) })) ?: return@runAsyncGlobal
            OverlayService.show(app, pick)
        }
    }
}

/** Fires when the screen comes on or the phone is unlocked. Registered in code and in the manifest. */
class UnlockReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_USER_PRESENT -> PendingCards.flush(context)
            Intent.ACTION_SCREEN_ON -> {
                // no lock screen set: the phone is usable straight away and USER_PRESENT never comes
                val km = context.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
                if (!km.isKeyguardLocked) PendingCards.flush(context)
            }
        }
    }

    companion object {
        fun register(app: android.app.Application) {
            val f = IntentFilter().apply {
                addAction(Intent.ACTION_USER_PRESENT)
                addAction(Intent.ACTION_SCREEN_ON)
            }
            try {
                androidx.core.content.ContextCompat.registerReceiver(app, UnlockReceiver(), f, androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED)
            } catch (e: Exception) {
            }
        }
    }
}

private val globalScope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.IO)

private fun runAsyncGlobal(block: suspend () -> Unit) {
    globalScope.launch2(block)
}

private fun kotlinx.coroutines.CoroutineScope.launch2(block: suspend () -> Unit) {
    launch { try { block() } catch (e: Exception) { } }
}
