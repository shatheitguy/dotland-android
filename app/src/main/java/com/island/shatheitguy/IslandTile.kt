package com.island.shatheitguy

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

/**
 * The Island tile in Quick Settings: tap to turn the island on or off, long-press for its
 * settings. Island has no app icon, so this is its front door.
 */
class IslandTile : TileService() {
    override fun onStartListening() {
        val t = qsTile ?: return
        val ready = IslandService.hasAccess(this) && Settings.canDrawOverlays(this)
        val on = ready && IslandPrefs.get(this).on
        t.state = if (on) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        if (Build.VERSION.SDK_INT >= 29) t.subtitle = if (!ready) "Set up" else if (on) "On" else "Off"
        t.updateTile()
    }

    override fun onClick() {
        if (!IslandService.hasAccess(this) || !Settings.canDrawOverlays(this)) {
            val i = Intent(this, SettingsActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (Build.VERSION.SDK_INT >= 34) {
                startActivityAndCollapse(PendingIntent.getActivity(this, 0, i, PendingIntent.FLAG_IMMUTABLE))
            } else {
                @Suppress("DEPRECATION", "StartActivityAndCollapseDeprecated")
                startActivityAndCollapse(i)
            }
            return
        }
        val prefs = IslandPrefs.get(this)
        prefs.on = !prefs.on
        IslandService.instance?.refresh()
        onStartListening()
    }
}
