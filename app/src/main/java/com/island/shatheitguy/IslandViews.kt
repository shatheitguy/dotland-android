package com.island.shatheitguy

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.PlaybackState
import android.os.SystemClock
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.island.shatheitguy.ui.tap
import kotlinx.coroutines.delay

private val Green = Color(0xFF30D158)
private val Red = Color(0xFFFF453A)
private val Orange = Color(0xFFFF9F0A)
private val Grey = Color(0xFF333336)
private val Dim = Color.White.copy(alpha = 0.6f)

// ---------- The small pill ----------

@Composable
internal fun Left(item: LiveItem, h: Dp) {
    when (item.kind) {
        Kind.IncomingCall, Kind.Call -> Row(verticalAlignment = Alignment.CenterVertically) {
            Glyph(Glyphs.Phone, Green, h * 0.85f)
            if (item.kind == Kind.Call) {
                Spacer(Modifier.width(3.dp))
                Small(clock(item), Green)
            }
        }
        Kind.Timer -> Glyph(Glyphs.Timer, Orange, h * 0.9f)
        Kind.Media -> Art(item, h)
        else -> AppIcon(item.pkg, h)
    }
}

@Composable
internal fun Right(item: LiveItem, h: Dp) {
    when (item.kind) {
        Kind.IncomingCall -> Small("Call", Green)
        Kind.Call -> Wave(Green, h)
        Kind.Timer -> Small(clock(item), Orange)
        Kind.Media -> Wave(Color.White, h)
        Kind.Progress -> Ring(item.progress, h)
        Kind.Live -> if (item.chip != null) Small(item.chip, Color.White) else if (item.chrono) Small(clock(item), Color.White) else Ring(null, h)
    }
}

/** The second activity's little bubble. */
@Composable
internal fun Small(item: LiveItem, size: Dp) {
    when (item.kind) {
        Kind.IncomingCall, Kind.Call -> Glyph(Glyphs.Phone, Green, size * 0.8f)
        Kind.Timer -> Glyph(Glyphs.Timer, Orange, size * 0.85f)
        Kind.Media -> Art(item, size)
        Kind.Progress -> Ring(item.progress, size)
        Kind.Live -> AppIcon(item.pkg, size)
    }
}

// ---------- The big card ----------

@Composable
internal fun Card(item: LiveItem, close: () -> Unit) {
    when (item.kind) {
        Kind.IncomingCall -> Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(item, 48.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f).tap { IslandWindow.send(item.content); close() }) {
                Text(appName(item.pkg), color = Dim, fontSize = 14.sp, maxLines = 1)
                Text(item.title, color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(8.dp))
            Round(Glyphs.HangUp, Red, 50.dp) { IslandWindow.send(item.decline ?: item.hangUp); close() }
            Spacer(Modifier.width(12.dp))
            Round(Glyphs.Phone, Green, 50.dp) { IslandWindow.send(item.answer); close() }
        }
        Kind.Call -> Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(item, 46.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(item.title, color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(clock(item), color = Green, fontSize = 15.sp)
                }
                Wave(Green, 22.dp)
            }
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                item.actions.take(3).forEach { a ->
                    val on = a.title.startsWith("Un", true) || a.title.endsWith("Off", true)
                    Labeled(a.title.lowercase(), callGlyph(a.title), if (on) Color.White else Grey, if (on) Color.Black else Color.White) { IslandWindow.send(a.intent) }
                }
                if (item.hangUp != null) Labeled("end", Glyphs.HangUp, Red, Color.White) { IslandWindow.send(item.hangUp); close() }
            }
        }
        Kind.Media -> MediaCard(item)
        Kind.Timer -> Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppIcon(item.pkg, 26.dp)
                Spacer(Modifier.width(10.dp))
                Text(item.title, color = Dim, fontSize = 15.sp, maxLines = 1, modifier = Modifier.weight(1f))
            }
            Text(clock(item), color = Orange, fontSize = 44.sp, fontWeight = FontWeight.Light)
            Buttons(item)
        }
        Kind.Progress, Kind.Live -> Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppIcon(item.pkg, 40.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(item.title, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    item.text?.let { Text(it, color = Dim, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis) }
                }
                if (item.kind == Kind.Live && item.chip != null) Text(item.chip, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            }
            if (item.kind == Kind.Progress) {
                Spacer(Modifier.height(12.dp))
                Bar(item.progress)
                item.progress?.let { Text("${(it * 100).toInt()}%", color = Dim, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp)) }
            }
            Buttons(item)
        }
    }
}

@Composable
private fun MediaCard(item: LiveItem) {
    val player = IslandService.instance?.player(item.key)
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(item.key) { while (true) { delay(500); tick++ } }
    tick
    val meta = player?.metadata
    val state = player?.playbackState
    val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE) ?: item.title
    val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST) ?: item.text.orEmpty()
    val playing = state?.state == PlaybackState.STATE_PLAYING
    val duration = meta?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L
    val pos = state?.let { s ->
        if (s.state == PlaybackState.STATE_PLAYING) s.position + ((SystemClock.elapsedRealtime() - s.lastPositionUpdateTime) * s.playbackSpeed).toLong()
        else s.position
    } ?: 0L
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Art(item, 60.dp, 14.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(artist, color = Dim, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (playing) Wave(Color.White, 22.dp)
        }
        if (duration > 0) {
            Spacer(Modifier.height(14.dp))
            Bar((pos.toFloat() / duration).coerceIn(0f, 1f), Color.White)
            Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
                Text(mmss(pos), color = Dim, fontSize = 12.sp)
                Spacer(Modifier.weight(1f))
                Text("-" + mmss((duration - pos).coerceAtLeast(0)), color = Dim, fontSize = 12.sp)
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(48.dp).tap { player?.transportControls?.skipToPrevious() }, contentAlignment = Alignment.Center) { Glyph(Glyphs.Prev, Color.White, 30.dp) }
            Box(Modifier.size(56.dp).tap { if (playing) player?.transportControls?.pause() else player?.transportControls?.play() }, contentAlignment = Alignment.Center) {
                Glyph(if (playing) Glyphs.Pause else Glyphs.Play, Color.White, 38.dp)
            }
            Box(Modifier.size(48.dp).tap { player?.transportControls?.skipToNext() }, contentAlignment = Alignment.Center) { Glyph(Glyphs.Next, Color.White, 30.dp) }
        }
    }
}

// ---------- Pieces ----------

@Composable
private fun Buttons(item: LiveItem) {
    val acts = item.actions.filter { it.title.isNotBlank() && it.intent != null }.take(3)
    if (acts.isEmpty()) return
    Spacer(Modifier.height(14.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        acts.forEach { a ->
            Box(
                Modifier.weight(1f).height(44.dp).clip(CircleShape).background(Grey).tap { IslandWindow.send(a.intent) },
                contentAlignment = Alignment.Center,
            ) { Text(a.title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
    }
}

@Composable
private fun Labeled(label: String, glyph: Glyphs, bg: Color, fg: Color, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Round(glyph, bg, 56.dp, fg, onClick)
        Spacer(Modifier.height(5.dp))
        Text(label, color = Color.White, fontSize = 13.sp)
    }
}

@Composable
private fun Round(glyph: Glyphs, bg: Color, size: Dp, fg: Color = Color.White, onClick: () -> Unit) {
    Box(Modifier.size(size).clip(CircleShape).background(bg).tap(onClick = onClick), contentAlignment = Alignment.Center) {
        Glyph(glyph, fg, size * 0.5f)
    }
}

@Composable
private fun Small(text: String, color: Color) {
    Text(text, color = color, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
}

private fun callGlyph(label: String) = when {
    label.contains("mute", true) -> Glyphs.Mic
    label.contains("speaker", true) -> Glyphs.Speaker
    label.contains("hold", true) -> Glyphs.Pause
    else -> Glyphs.Dot
}

@Composable
private fun clock(item: LiveItem): String {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(item.key) { while (true) { now = System.currentTimeMillis(); delay(500) } }
    val ms = if (item.countDown) item.base - now else now - item.base
    val s = (kotlin.math.abs(ms) / 1000)
    val t = if (s >= 3600) "%d:%02d:%02d".format(s / 3600, s / 60 % 60, s % 60) else "%d:%02d".format(s / 60, s % 60)
    return if (ms < 0 && item.countDown) "-$t" else t
}

private fun mmss(ms: Long): String { val s = ms / 1000; return "%d:%02d".format(s / 60, s % 60) }

@Composable
private fun Bar(p: Float?, color: Color = Color(0xFF0A84FF)) {
    Box(Modifier.fillMaxWidth().height(5.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.2f))) {
        if (p != null) Box(Modifier.fillMaxWidth(p).fillMaxHeight().clip(CircleShape).background(color))
    }
}

@Composable
private fun Ring(progress: Float?, size: Dp) {
    val spin = androidx.compose.animation.core.rememberInfiniteTransition(label = "spin")
    val turn by spin.animateFloat(
        0f, 360f, androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(900, easing = androidx.compose.animation.core.LinearEasing)),
        label = "turn",
    )
    Canvas(Modifier.size(size)) {
        val st = Stroke(width = size.toPx() * 0.14f, cap = StrokeCap.Round)
        val inset = st.width / 2
        val arc = Size(this.size.width - st.width, this.size.height - st.width)
        drawArc(Color.White.copy(alpha = 0.2f), 0f, 360f, false, Offset(inset, inset), arc, style = st)
        if (progress == null) drawArc(Color(0xFF0A84FF), turn, 90f, false, Offset(inset, inset), arc, style = st)
        else drawArc(Color(0xFF0A84FF), -90f, 360f * progress, false, Offset(inset, inset), arc, style = st)
    }
}

@Composable
private fun Wave(color: Color, h: Dp) {
    val t = androidx.compose.animation.core.rememberInfiniteTransition(label = "wave")
    val phase by t.animateFloat(
        0f, 1f, androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(900, easing = androidx.compose.animation.core.LinearEasing)),
        label = "p",
    )
    Canvas(Modifier.size(width = h * 1.4f, height = h)) {
        val n = 5
        val bw = size.width / (n * 1.9f)
        val gap = (size.width - n * bw) / (n - 1)
        for (i in 0 until n) {
            val k = 0.3f + 0.7f * kotlin.math.abs(kotlin.math.sin((phase + i * 0.19f) * Math.PI.toFloat() * 2f))
            val x = i * (bw + gap) + bw / 2
            drawLine(color, Offset(x, size.height * (1 - k) / 2), Offset(x, size.height * (1 + k) / 2), bw, StrokeCap.Round)
        }
    }
}

// ---------- Pictures ----------

private val icons = HashMap<String, Bitmap?>()

private fun appName(pkg: String): String = runCatching {
    val pm = IslandService.instance?.packageManager ?: return pkg
    pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
}.getOrDefault(pkg)

@Composable
private fun AppIcon(pkg: String, size: Dp) {
    val ctx = LocalContext.current
    val bmp = remember(pkg) { icons.getOrPut(pkg) { runCatching { ctx.packageManager.getApplicationIcon(pkg).toBitmap(96, 96) }.getOrNull() } }
    if (bmp != null) Image(bmp.asImageBitmap(), null, Modifier.size(size).clip(RoundedCornerShape(size * 0.23f)))
    else Box(Modifier.size(size).clip(CircleShape).background(Grey))
}

@Composable
private fun Avatar(item: LiveItem, size: Dp) {
    val ctx = LocalContext.current
    val bmp = remember(item.key, item.avatar) { runCatching { item.avatar?.loadDrawable(ctx)?.toBitmap(144, 144) }.getOrNull() }
    if (bmp != null) Image(bmp.asImageBitmap(), null, Modifier.size(size).clip(CircleShape), contentScale = ContentScale.Crop)
    else Box(Modifier.size(size).clip(CircleShape).background(Color(0xFF8E8E93)), contentAlignment = Alignment.Center) {
        Text(initials(item.title), color = Color.White, fontSize = (size.value * 0.38f).sp, fontWeight = FontWeight.Medium)
    }
}

private fun initials(name: String): String {
    if (name.none { it.isLetter() }) return ""
    return name.split(' ').filter { it.firstOrNull()?.isLetter() == true }.take(2).joinToString("") { it.first().uppercase() }
}

@Composable
private fun Art(item: LiveItem, size: Dp, radius: Dp = size * 0.25f) {
    val player = IslandService.instance?.player(item.key)
    val m = player?.metadata
    val art = m?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART) ?: m?.getBitmap(MediaMetadata.METADATA_KEY_ART)
        ?: m?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
    if (art != null) Image(art.asImageBitmap(), null, Modifier.size(size).clip(RoundedCornerShape(radius)), contentScale = ContentScale.Crop)
    else AppIcon(item.pkg, size)
}

// ---------- Glyphs, drawn so they stay sharp at any size ----------

internal enum class Glyphs { Phone, HangUp, Mic, Speaker, Timer, Play, Pause, Next, Prev, Dot }

@Composable
private fun Glyph(g: Glyphs, color: Color, size: Dp) {
    Canvas(Modifier.size(size).let { if (g == Glyphs.HangUp) it.rotate(135f) else it }) { drawGlyph(g, color) }
}

private fun DrawScope.drawGlyph(g: Glyphs, c: Color) {
    val w = size.width
    fun p(x: Float, y: Float) = Offset(x * w / 24f, y * w / 24f)
    when (g) {
        Glyphs.Phone, Glyphs.HangUp -> {
            // A handset, in 24-unit space.
            val path = Path().apply {
                moveTo(6.6f * w / 24, 10.8f * w / 24)
                cubicTo(8f * w / 24, 13.6f * w / 24, 10.4f * w / 24, 16f * w / 24, 13.2f * w / 24, 17.4f * w / 24)
                lineTo(15.4f * w / 24, 15.2f * w / 24)
                cubicTo(15.7f * w / 24, 14.9f * w / 24, 16.1f * w / 24, 14.8f * w / 24, 16.4f * w / 24, 14.9f * w / 24)
                cubicTo(17.5f * w / 24, 15.3f * w / 24, 18.7f * w / 24, 15.5f * w / 24, 20f * w / 24, 15.5f * w / 24)
                cubicTo(20.6f * w / 24, 15.5f * w / 24, 21f * w / 24, 15.9f * w / 24, 21f * w / 24, 16.5f * w / 24)
                lineTo(21f * w / 24, 20f * w / 24)
                cubicTo(21f * w / 24, 20.6f * w / 24, 20.6f * w / 24, 21f * w / 24, 20f * w / 24, 21f * w / 24)
                cubicTo(10.6f * w / 24, 21f * w / 24, 3f * w / 24, 13.4f * w / 24, 3f * w / 24, 4f * w / 24)
                cubicTo(3f * w / 24, 3.4f * w / 24, 3.4f * w / 24, 3f * w / 24, 4f * w / 24, 3f * w / 24)
                lineTo(7.5f * w / 24, 3f * w / 24)
                cubicTo(8.1f * w / 24, 3f * w / 24, 8.5f * w / 24, 3.4f * w / 24, 8.5f * w / 24, 4f * w / 24)
                cubicTo(8.5f * w / 24, 5.3f * w / 24, 8.7f * w / 24, 6.5f * w / 24, 9.1f * w / 24, 7.6f * w / 24)
                cubicTo(9.2f * w / 24, 7.9f * w / 24, 9.1f * w / 24, 8.3f * w / 24, 8.8f * w / 24, 8.6f * w / 24)
                close()
            }
            drawPath(path, c)
        }
        Glyphs.Mic -> {
            drawRoundRect(c, p(9f, 3f), Size(6f * w / 24, 11f * w / 24), androidx.compose.ui.geometry.CornerRadius(3f * w / 24))
            val st = Stroke(1.8f * w / 24, cap = StrokeCap.Round)
            drawArc(c, 0f, 180f, false, p(5.5f, 6f), Size(13f * w / 24, 11f * w / 24), style = st)
            drawLine(c, p(12f, 17f), p(12f, 21f), 1.8f * w / 24, StrokeCap.Round)
        }
        Glyphs.Speaker -> {
            drawPath(Path().apply { moveTo(3f * w / 24, 9f * w / 24); lineTo(7f * w / 24, 9f * w / 24); lineTo(12f * w / 24, 4.5f * w / 24); lineTo(12f * w / 24, 19.5f * w / 24); lineTo(7f * w / 24, 15f * w / 24); lineTo(3f * w / 24, 15f * w / 24); close() }, c)
            val st = Stroke(1.8f * w / 24, cap = StrokeCap.Round)
            drawArc(c, -45f, 90f, false, p(9f, 8f), Size(8f * w / 24, 8f * w / 24), style = st)
            drawArc(c, -50f, 100f, false, p(7f, 4.5f), Size(14f * w / 24, 15f * w / 24), style = st)
        }
        Glyphs.Timer -> {
            val st = Stroke(2f * w / 24, cap = StrokeCap.Round)
            drawCircle(c, 8.5f * w / 24, p(12f, 13f), style = st)
            drawLine(c, p(12f, 13f), p(12f, 8.5f), 2f * w / 24, StrokeCap.Round)
            drawLine(c, p(9.5f, 2.5f), p(14.5f, 2.5f), 2f * w / 24, StrokeCap.Round)
        }
        Glyphs.Play -> drawPath(Path().apply { moveTo(7f * w / 24, 4f * w / 24); lineTo(20f * w / 24, 12f * w / 24); lineTo(7f * w / 24, 20f * w / 24); close() }, c)
        Glyphs.Pause -> {
            drawRoundRect(c, p(6f, 4f), Size(4f * w / 24, 16f * w / 24), androidx.compose.ui.geometry.CornerRadius(1f * w / 24))
            drawRoundRect(c, p(14f, 4f), Size(4f * w / 24, 16f * w / 24), androidx.compose.ui.geometry.CornerRadius(1f * w / 24))
        }
        Glyphs.Next, Glyphs.Prev -> {
            val flip = g == Glyphs.Prev
            fun x(v: Float) = (if (flip) 24f - v else v) * w / 24
            drawPath(Path().apply { moveTo(x(2f), 6f * w / 24); lineTo(x(11.5f), 12f * w / 24); lineTo(x(2f), 18f * w / 24); close() }, c)
            drawPath(Path().apply { moveTo(x(11.5f), 6f * w / 24); lineTo(x(21f), 12f * w / 24); lineTo(x(11.5f), 18f * w / 24); close() }, c)
        }
        Glyphs.Dot -> drawCircle(c, 3f * w / 24, p(12f, 12f))
    }
}
