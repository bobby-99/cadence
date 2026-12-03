package com.bobby.cadence.widget

import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Context
import android.graphics.drawable.Icon
import android.os.Build
import android.widget.Toast
import com.bobby.cadence.R

/**
 * Asks the system to add the Quick Settings tile (one tap, Android 13 and newer). Older versions cannot be asked,
 * so they get a short how-to instead.
 */
object TilePrompt {
    fun request(ctx: Context) {
        if (Build.VERSION.SDK_INT < 33) {
            Toast.makeText(ctx, "Pull down twice, tap the pencil, and drag \"New task\" into your panel", Toast.LENGTH_LONG).show()
            return
        }
        try {
            val sbm = ctx.getSystemService(StatusBarManager::class.java)
            sbm.requestAddTileService(
                ComponentName(ctx, QuickAddTileService::class.java),
                ctx.getString(R.string.tile_label),
                Icon.createWithResource(ctx, R.drawable.ic_tile_add),
                ctx.mainExecutor,
            ) { result ->
                val msg = when (result) {
                    StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED -> "Tile added to Quick Settings"
                    StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED -> "The tile is already in Quick Settings"
                    else -> null
                }
                if (msg != null) Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            Toast.makeText(ctx, "Pull down twice, tap the pencil, and drag \"New task\" into your panel", Toast.LENGTH_LONG).show()
        }
    }
}
