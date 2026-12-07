package com.island.shatheitguy

import android.app.Notification
import android.app.PendingIntent
import android.app.Person
import android.graphics.drawable.Icon
import android.media.session.MediaSession
import android.os.Build
import android.service.notification.StatusBarNotification

/** What kind of thing is going on; higher ranks take the island first, like iPhone. */
enum class Kind(val rank: Int) { IncomingCall(100), Call(90), Timer(60), Progress(50), Live(40), Media(30) }

class Act(val title: String, val intent: PendingIntent?)

/** Something going on in another app, read from its notification. */
class LiveItem(
    val key: String,
    val pkg: String,
    val kind: Kind,
    val title: String,
    val text: String?,
    /** The short status-bar text an app gave (Android 16 Live Updates). */
    val chip: String?,
    val avatar: Icon?,
    /** Chronometer start (calls, stopwatches) or end (timers counting down). */
    val base: Long,
    val countDown: Boolean,
    val chrono: Boolean,
    /** 0..1, or null while it can't tell how far along it is. */
    val progress: Float?,
    val actions: List<Act>,
    val content: PendingIntent?,
    val answer: PendingIntent? = null,
    val decline: PendingIntent? = null,
    val hangUp: PendingIntent? = null,
    val media: MediaSession.Token? = null,
    val posted: Long,
)

object Live {
    private const val FlagPromoted = 0x00040000 // Notification.FLAG_PROMOTED_ONGOING (Android 16)

    @Suppress("DEPRECATION")
    fun parse(sbn: StatusBarNotification, self: String, show: IslandPrefs): LiveItem? {
        if (sbn.packageName == self) return null
        val n = sbn.notification ?: return null
        val e = n.extras ?: return null
        val template = e.getString(Notification.EXTRA_TEMPLATE).orEmpty()
        val ongoing = n.flags and (Notification.FLAG_ONGOING_EVENT or Notification.FLAG_FOREGROUND_SERVICE) != 0
        val title = (e.getCharSequence(Notification.EXTRA_TITLE) ?: e.getCharSequence(Notification.EXTRA_TITLE_BIG))?.toString()?.trim()
        val text = e.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim()?.ifBlank { null }
        val chip = e.getCharSequence("android.shortCriticalText")?.toString()?.ifBlank { null }
        val acts = n.actions?.map { Act(it.title?.toString().orEmpty(), it.actionIntent) }.orEmpty()
        val showChrono = e.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER)
        fun item(kind: Kind, t: String? = title, avatar: Icon? = n.getLargeIcon(), progress: Float? = null, actions: List<Act> = acts,
                 answer: PendingIntent? = null, decline: PendingIntent? = null, hangUp: PendingIntent? = null, media: MediaSession.Token? = null) =
            LiveItem(
                sbn.key, sbn.packageName, kind, t?.ifBlank { null } ?: appLabelFallback(sbn), text, chip, avatar,
                n.`when`, e.getBoolean(Notification.EXTRA_CHRONOMETER_COUNT_DOWN), showChrono, progress, actions, n.contentIntent,
                answer, decline, hangUp, media, sbn.postTime,
            )

        // Calls: Android's call style, or any call notification.
        if (template.endsWith("\$CallStyle") || n.category == Notification.CATEGORY_CALL) {
            if (!show.calls) return null
            val person = if (Build.VERSION.SDK_INT >= 28) e.getParcelable<Person>("android.callPerson") else null
            var answer = e.getParcelable<PendingIntent>("android.answerIntent")
            var decline = e.getParcelable<PendingIntent>("android.declineIntent")
            var hangUp = e.getParcelable<PendingIntent>("android.hangUpIntent")
            // Older dialers: find the buttons by name.
            fun byName(vararg words: String) = acts.firstOrNull { a -> words.any { a.title.contains(it, ignoreCase = true) } }?.intent
            if (answer == null) answer = byName("answer", "accept")
            if (decline == null) decline = byName("decline", "reject")
            if (hangUp == null) hangUp = byName("hang up", "end call", "hang")
            val special = setOfNotNull(answer, decline, hangUp)
            val type = e.getInt("android.callType", 0) // 1 incoming, 2 ongoing, 3 screening
            val incoming = type == 1 || type == 3 || (type == 0 && answer != null && !showChrono)
            val name = person?.name?.toString() ?: title
            val avatar = (if (Build.VERSION.SDK_INT >= 28) person?.icon else null) ?: n.getLargeIcon()
            return item(
                if (incoming) Kind.IncomingCall else Kind.Call, name, avatar,
                actions = acts.filter { it.intent !in special }, answer = answer, decline = decline, hangUp = hangUp,
            )
        }
        // Music and videos.
        e.getParcelable<MediaSession.Token>(Notification.EXTRA_MEDIA_SESSION)?.let { token ->
            return if (show.media) item(Kind.Media, media = token) else null
        }
        // Downloads, copying, uploads…
        val max = e.getInt(Notification.EXTRA_PROGRESS_MAX, 0)
        val indeterminate = e.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE)
        if (ongoing && (max > 0 || indeterminate)) {
            if (!show.progress) return null
            val p = if (indeterminate || max <= 0) null else (e.getInt(Notification.EXTRA_PROGRESS, 0).toFloat() / max).coerceIn(0f, 1f)
            return item(Kind.Progress, progress = p)
        }
        // Timers and stopwatches.
        if (ongoing && showChrono) return if (show.timers) item(Kind.Timer) else null
        // Anything else an app asked Android 16 to show as a Live Update (rides, food, navigation…).
        if (n.flags and FlagPromoted != 0) return if (show.other) item(Kind.Live) else null
        return null
    }

    private fun appLabelFallback(sbn: StatusBarNotification) = sbn.packageName.substringAfterLast('.').replaceFirstChar { it.uppercase() }
}
