package com.island.shatheitguy

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.media.session.MediaController
import android.media.session.PlaybackState
import android.net.Uri
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.service.quicksettings.TileService
import com.island.shatheitguy.ui.Updater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Island runs here, in the background, with no app icon: Android keeps a notification listener
 * alive by itself. It reads what other apps are doing from their notifications and hands the most
 * important thing to the pill around the camera.
 */
class IslandService : NotificationListenerService() {
    private val all = LinkedHashMap<String, LiveItem>()
    private val players = HashMap<String, MediaController>()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    override fun onListenerConnected() {
        instance = this
        IslandWindow.start(this)
        reload()
        if (!Settings.canDrawOverlays(this)) askOverlay()
        TileService.requestListeningState(this, ComponentName(this, IslandTile::class.java))
        scope.launch { while (isActive) { checkForUpdate(); delay(24 * 60 * 60 * 1000L) } }
    }

    override fun onListenerDisconnected() {
        if (instance === this) instance = null
        scope.coroutineContext[kotlinx.coroutines.Job]?.children?.forEach { it.cancel() }
        players.values.forEach { runCatching { it.unregisterCallback(mediaWatch) } }
        players.clear()
        IslandWindow.show(this, emptyList())
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) { take(sbn); publish() }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        all.remove(sbn.key)
        players.remove(sbn.key)?.let { runCatching { it.unregisterCallback(mediaWatch) } }
        publish()
    }

    /** Turning the phone sideways moves (or hides) the camera hole. */
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        IslandWindow.reposition(this)
    }

    fun reload() {
        all.clear()
        runCatching { activeNotifications }.getOrNull()?.forEach { take(it) }
        publish()
    }

    private fun take(sbn: StatusBarNotification) {
        val item = runCatching { Live.parse(sbn, packageName, IslandPrefs.get(this)) }.getOrNull()
        if (item == null) {
            all.remove(sbn.key)
            return
        }
        all[sbn.key] = item
        item.media?.let { token ->
            if (players[sbn.key]?.sessionToken != token) {
                players.remove(sbn.key)?.let { runCatching { it.unregisterCallback(mediaWatch) } }
                runCatching { MediaController(this, token).also { it.registerCallback(mediaWatch); players[sbn.key] = it } }
            }
        }
    }

    private val mediaWatch = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) = publish()
        override fun onMetadataChanged(metadata: android.media.MediaMetadata?) = publish()
    }

    fun player(key: String): MediaController? = players[key]

    private fun publish() {
        if (!IslandPrefs.get(this).on) { IslandWindow.show(this, emptyList()); return }
        // Music only while it's playing, like iPhone.
        val shown = all.values.filter { it.kind != Kind.Media || players[it.key]?.playbackState?.state == PlaybackState.STATE_PLAYING }
            .sortedWith(compareByDescending<LiveItem> { it.kind.rank }.thenByDescending { it.posted })
        IslandWindow.show(this, shown)
    }

    fun refresh() = reload()

    // ---------- Asking for what it needs ----------

    private fun channel(): NotificationManager? {
        val nm = getSystemService(NotificationManager::class.java) ?: return null
        nm.createNotificationChannel(NotificationChannel(Ch, "Dot Land", NotificationManager.IMPORTANCE_DEFAULT))
        return nm
    }

    private fun askOverlay() {
        val nm = channel() ?: return
        val open = PendingIntent.getActivity(
            this, 1,
            Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE,
        )
        runCatching {
            nm.notify(
                NoteOverlay,
                Notification.Builder(this, Ch).setSmallIcon(R.drawable.ic_stat_app)
                    .setContentTitle("Let Dot Land show over apps")
                    .setContentText("Tap and turn on Display over other apps, so the island can appear around the camera.")
                    .setContentIntent(open).setAutoCancel(true).build(),
            )
        }
    }

    /** Island has no icon to open, so a new version arrives as a notification. */
    private suspend fun checkForUpdate() {
        val prefs = IslandPrefs.get(this)
        val r = runCatching { Updater.latest(packageName) }.getOrNull() ?: return
        if (!Updater.isNewer(r.version, Updater.installedVersion(this, packageName))) return
        if (prefs.lastUpdateNotice == r.version) return
        prefs.lastUpdateNotice = r.version
        val nm = channel() ?: return
        val open = PendingIntent.getActivity(
            this, 2, Intent(this, SettingsActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE,
        )
        runCatching {
            nm.notify(
                NoteUpdate,
                Notification.Builder(this, Ch).setSmallIcon(R.drawable.ic_stat_app)
                    .setContentTitle("Dot Land ${r.version} is available")
                    .setContentText("Tap to update.")
                    .setContentIntent(open).setAutoCancel(true).build(),
            )
        }
    }

    companion object {
        private const val Ch = "island"
        private const val NoteOverlay = 1
        private const val NoteUpdate = 2
        var instance: IslandService? = null
            private set

        fun hasAccess(ctx: Context): Boolean {
            val flat = Settings.Secure.getString(ctx.contentResolver, "enabled_notification_listeners").orEmpty()
            return flat.split(':').any { ComponentName.unflattenFromString(it)?.packageName == ctx.packageName }
        }
    }
}
