package com.bobby.cadence.widget

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

/**
 * Quick Settings tile: pull down the shade, tap, type a task.
 * It opens the small add card ([WidgetAddActivity]) straight over whatever app you are in. That app stays
 * visible behind it under a light tint, and Cadence's main screen is never opened. No extra permission is needed.
 */
class QuickAddTileService : TileService() {

    override fun onStartListening() {
        qsTile?.let {
            it.icon = android.graphics.drawable.Icon.createWithResource(this, com.bobby.cadence.R.drawable.ic_tile_add)
            it.state = Tile.STATE_INACTIVE
            it.updateTile()
        }
    }

    override fun onClick() {
        // on a locked phone the system asks for the unlock first, then the card appears
        if (isLocked) unlockAndRun { openCard() } else openCard()
    }

    private fun openCard() {
        val intent = Intent(this, WidgetAddActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        if (Build.VERSION.SDK_INT >= 34) {
            startActivityAndCollapse(
                PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT),
            )
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }
}
