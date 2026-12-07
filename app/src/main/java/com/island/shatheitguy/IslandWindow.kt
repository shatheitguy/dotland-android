package com.island.shatheitguy

import android.app.ActivityOptions
import android.app.PendingIntent
import android.content.Context
import android.graphics.PixelFormat
import android.graphics.Rect
import android.hardware.display.DisplayManager
import android.os.Build
import android.provider.Settings
import android.view.Display
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner

/** The black pill around the front camera, drawn over every app. */
object IslandWindow {
    private var app: Context? = null
    private var wctx: Context? = null
    private var root: FrameLayout? = null
    private var owner: OverlayOwner? = null

    var items by mutableStateOf<List<LiveItem>>(emptyList())
        private set
    /** The item opened into the big card, if any. */
    var open by mutableStateOf<String?>(null)
    private var demo by mutableStateOf<List<LiveItem>>(emptyList())

    fun start(ctx: Context) { app = ctx.applicationContext }

    fun show(ctx: Context, list: List<LiveItem>) {
        start(ctx)
        val prevIncoming = items.firstOrNull { it.kind == Kind.IncomingCall }?.key
        items = list
        val shown = demo + list
        // A call coming in opens straight away, like iPhone.
        val incoming = shown.firstOrNull { it.kind == Kind.IncomingCall }
        if (incoming != null && incoming.key != prevIncoming) open = incoming.key
        if (open != null && shown.none { it.key == open }) open = null
        if (shown.isEmpty()) detach() else attach()
    }

    /** "Show Test Island" in settings. */
    fun test(ctx: Context) {
        start(ctx)
        val now = System.currentTimeMillis()
        demo = listOf(
            LiveItem(
                "demo", ctx.packageName, Kind.Timer, "Test Island", "Lines up with your camera?", "0:05", null,
                now + 6000, countDown = true, chrono = true, progress = null, actions = emptyList(), content = null, posted = now,
            ),
        )
        show(ctx, items)
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ demo = emptyList(); show(ctx, items) }, 6000)
    }

    fun reposition(ctx: Context) {
        detach()
        if ((demo + items).isNotEmpty()) attach()
    }

    // ---------- The window ----------

    private fun windowContext(ctx: Context): Context {
        wctx?.let { return it }
        val w = if (Build.VERSION.SDK_INT >= 30) {
            val d = ctx.getSystemService(DisplayManager::class.java).getDisplay(Display.DEFAULT_DISPLAY)
            ctx.createWindowContext(d, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, null)
        } else ctx
        wctx = w
        return w
    }

    /** Where the front camera is, in pixels; null when the phone is sideways. */
    private fun hole(ctx: Context): Pair<Rect, Int>? {
        val wm = ctx.getSystemService(WindowManager::class.java) ?: return null
        if (Build.VERSION.SDK_INT < 30) return null
        val m = wm.currentWindowMetrics
        val w = m.bounds.width()
        if (w > m.bounds.height()) return null
        val cut = m.windowInsets.displayCutout?.boundingRectTop?.takeIf { !it.isEmpty && it.width() < w / 3 }
        val dp = ctx.resources.displayMetrics.density
        // No camera hole (or a wide notch): a small pill at the top middle instead.
        val r = cut ?: Rect(w / 2 - (12 * dp).toInt(), (8 * dp).toInt(), w / 2 + (12 * dp).toInt(), (32 * dp).toInt())
        return r to w
    }

    private fun attach() {
        if (root != null) return
        val a = app ?: return
        if (!Settings.canDrawOverlays(a)) return
        val ctx = windowContext(a)
        val wm = ctx.getSystemService(WindowManager::class.java) ?: return
        val (hole, screenW) = hole(ctx) ?: return
        val prefs = IslandPrefs.get(a)
        val dp = ctx.resources.displayMetrics.density
        val o = OverlayOwner()
        val frame = object : FrameLayout(ctx) {
            override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
                // A tap anywhere else closes the card (but not a ringing call).
                if (ev.actionMasked == MotionEvent.ACTION_OUTSIDE) {
                    val k = open
                    if (k != null && (demo + items).firstOrNull { it.key == k }?.kind != Kind.IncomingCall) open = null
                    return false
                }
                return super.dispatchTouchEvent(ev)
            }
        }
        frame.setViewTreeLifecycleOwner(o)
        frame.setViewTreeSavedStateRegistryOwner(o)
        frame.setViewTreeViewModelStoreOwner(o)
        frame.addView(ComposeView(ctx).apply { setContent { Root(hole, screenW) } })
        val pad = (4 * dp).toInt()
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            x = hole.centerX() - screenW / 2 + (prefs.dx * dp).toInt()
            y = (hole.top - pad + (prefs.dy * dp).toInt()).coerceAtLeast(0)
            layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            title = "Dot Land"
        }
        if (runCatching { wm.addView(frame, lp) }.isSuccess) { root = frame; owner = o } else o.destroy()
    }

    private fun detach() {
        val r = root ?: return
        root = null
        runCatching { r.context.getSystemService(WindowManager::class.java)?.removeView(r) }
        owner?.destroy(); owner = null
    }

    /** Opens what a button or the card points at, from over another app. */
    fun send(pi: PendingIntent?) {
        pi ?: return
        val opts = ActivityOptions.makeBasic()
        if (Build.VERSION.SDK_INT >= 34) opts.setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED)
        runCatching { pi.send(app, 0, null, null, null, null, opts.toBundle()) }
            .onFailure { runCatching { pi.send() } }
    }

    // ---------- Drawing ----------

    @Composable
    private fun Root(hole: Rect, screenW: Int) {
        val all = demo + items
        if (all.isEmpty()) return
        val ctx = app ?: return
        val prefs = IslandPrefs.get(ctx)
        val d = LocalDensity.current
        val holeW = with(d) { hole.width().toDp() }
        // Just a little taller than the camera hole, never taller than the status bar's icons, so it
        // doesn't cover them. Some phones report a camera area as tall as the whole status bar.
        val pillH = (minOf(with(d) { hole.height().toDp() } + 6.dp, 30.dp) + prefs.dh.dp).coerceIn(24.dp, 40.dp)
        val offset = with(d) { kotlin.math.abs(hole.centerX() - screenW / 2).toDp() } + kotlin.math.abs(prefs.dx).dp
        val cardW = with(d) { screenW.toDp() } - 20.dp - offset * 2
        val main = all.first()
        val second = all.getOrNull(1)
        val opened = all.firstOrNull { it.key == open }
        AnimatedContent(
            opened, label = "island",
            transitionSpec = { fadeIn(tween(160, 60)) togetherWith fadeOut(tween(80)) },
            contentKey = { it?.key },
        ) { o ->
            if (o != null) {
                Box(
                    Modifier.width(cardW).animateContentSize(spring(dampingRatio = 0.75f, stiffness = 500f))
                        .clip(RoundedCornerShape(42.dp)).background(Color.Black)
                        .pointerInput(o.key) { detectTapGestures(onTap = { if (o.kind != Kind.IncomingCall) { send(o.content); open = null } }) }
                        .padding(start = 20.dp, end = 20.dp, top = pillH, bottom = 18.dp),
                ) { Card(o) { open = null } }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // A second activity sits in its own little bubble, like iPhone; the pill stays centred.
                    if (second != null) Spacer(Modifier.width(pillH + 6.dp))
                    Pill(main, holeW, pillH)
                    if (second != null) {
                        Spacer(Modifier.width(6.dp))
                        Box(
                            Modifier.size(pillH).clip(RoundedCornerShape(pillH / 2)).background(Color.Black)
                                .pointerInput(second.key) { detectTapGestures(onTap = { open = second.key }) },
                            contentAlignment = Alignment.Center,
                        ) { Small(second, minOf(pillH - 10.dp, 18.dp)) }
                    }
                }
            }
        }
    }

    @Composable
    private fun Pill(item: LiveItem, holeW: Dp, h: Dp) {
        // Room for what goes on each side of the camera: an icon on the left, a short bit of text
        // (a call or timer clock) on the right.
        val side = when (item.kind) {
            Kind.Media -> 34.dp
            Kind.Call, Kind.Timer, Kind.IncomingCall -> 46.dp
            Kind.Live -> if (item.chip != null || item.chrono) 50.dp else 34.dp
            Kind.Progress -> 34.dp
        }
        val icon = minOf(h - 10.dp, 18.dp)
        Row(
            Modifier.width(holeW + 8.dp + side * 2).height(h).clip(RoundedCornerShape(h / 2)).background(Color.Black)
                .pointerInput(item.key) {
                    detectTapGestures(
                        onTap = { open = item.key },
                        onLongPress = { send(item.content) },
                    )
                }
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) { Left(item, icon) }
            Spacer(Modifier.width(holeW + 2.dp))
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) { Right(item, icon) }
        }
    }

    private class OverlayOwner : LifecycleOwner, SavedStateRegistryOwner, ViewModelStoreOwner {
        private val reg = LifecycleRegistry(this)
        private val saved = SavedStateRegistryController.create(this)
        override val lifecycle: Lifecycle get() = reg
        override val savedStateRegistry: SavedStateRegistry get() = saved.savedStateRegistry
        override val viewModelStore = ViewModelStore()
        init { saved.performRestore(null); reg.currentState = Lifecycle.State.RESUMED }
        fun destroy() { reg.currentState = Lifecycle.State.DESTROYED; viewModelStore.clear() }
    }
}
