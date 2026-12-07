package com.island.shatheitguy.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

fun Modifier.tap(enabled: Boolean = true, onClick: () -> Unit): Modifier = composed {
    clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
        enabled = enabled,
        onClick = onClick,
    )
}

fun Modifier.blockTouches(): Modifier = pointerInput(Unit) {
    awaitPointerEventScope { while (true) awaitPointerEvent() }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
fun Modifier.combinedTap(onClick: () -> Unit, onLongClick: (() -> Unit)?): Modifier = composed {
    combinedClickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
        onClick = onClick,
        onLongClick = onLongClick,
    )
}

object Fmt {
    private fun cal(ms: Long) = Calendar.getInstance().apply { timeInMillis = ms }
    private fun dayDiff(ms: Long): Int {
        val now = cal(System.currentTimeMillis())
        val c = cal(ms)
        if (now.get(Calendar.YEAR) != c.get(Calendar.YEAR)) {
            val d = ((startOfDay(now) - startOfDay(c)) / 86_400_000L).toInt()
            return d
        }
        return now.get(Calendar.DAY_OF_YEAR) - c.get(Calendar.DAY_OF_YEAR)
    }
    private fun startOfDay(c: Calendar): Long = (c.clone() as Calendar).apply {
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    fun time(ms: Long): String = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(ms))

    /** Conversation list: "9:41 AM", "Yesterday", "Tuesday", "12/03/2025". */
    fun list(ms: Long): String {
        val d = dayDiff(ms)
        return when {
            d <= 0 -> time(ms)
            d == 1 -> "Yesterday"
            d < 7 -> SimpleDateFormat("EEEE", Locale.getDefault()).format(Date(ms))
            else -> java.text.DateFormat.getDateInstance(java.text.DateFormat.SHORT).format(Date(ms))
        }
    }

    /** Header above bubbles: "Today 9:41 AM", "Yesterday 9:41 AM", "Tue 9:41 AM", "Tue, 3 Dec at 9:41 AM". */
    fun header(ms: Long): String {
        val d = dayDiff(ms)
        return when {
            d <= 0 -> "Today " + time(ms)
            d == 1 -> "Yesterday " + time(ms)
            d < 7 -> SimpleDateFormat("EEEE", Locale.getDefault()).format(Date(ms)) + " " + time(ms)
            else -> SimpleDateFormat("EEE, d MMM yyyy 'at' h:mm a", Locale.getDefault()).format(Date(ms))
        }
    }

    fun full(ms: Long): String = SimpleDateFormat("d MMMM yyyy 'at' h:mm a", Locale.getDefault()).format(Date(ms))

    fun size(b: Long): String = when {
        b >= 1_000_000 -> "%.1f MB".format(b / 1_000_000.0)
        b >= 1_000 -> "%.0f KB".format(b / 1_000.0)
        else -> "$b bytes"
    }
}

@Composable
fun glass(): Triple<Color, Color, Color> {
    val c = LocalIos.current
    return if (c.dark) Triple(Color(0xF22A2A2D), Color(0x26FFFFFF), Color.White)
    else Triple(Color(0xF8FFFFFF), Color(0x14000000), Color.Black)
}

@Composable
fun GlassCircle(icon: ImageVector, size: Dp = 46.dp, tint: Color? = null, enabled: Boolean = true, onClick: () -> Unit) {
    val (bg, border, fg) = glass()
    val col = tint ?: fg
    Box(
        Modifier.size(size).shadow(8.dp, CircleShape, clip = false).clip(CircleShape).background(bg)
            .border(0.5.dp, border, CircleShape).tap(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, tint = if (enabled) col else col.copy(alpha = 0.3f), modifier = Modifier.size(size * 0.5f))
    }
}

@Composable
fun GlassPill(text: String, color: Color? = null, enabled: Boolean = true, height: Dp = 46.dp, onClick: () -> Unit) {
    val (bg, border, fg) = glass()
    val col = color ?: fg
    Box(
        Modifier.height(height).shadow(8.dp, CircleShape, clip = false).clip(CircleShape).background(bg)
            .border(0.5.dp, border, CircleShape).tap(enabled = enabled, onClick = onClick).padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = if (enabled) col else col.copy(alpha = 0.3f), fontSize = 17.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

@Composable
fun SelectCircle(selected: Boolean, modifier: Modifier = Modifier) {
    val c = LocalIos.current
    if (selected) {
        Box(modifier.size(24.dp).clip(CircleShape).background(systemAccent()), contentAlignment = Alignment.Center) {
            Icon(IosIcons.Check, null, tint = Color.White, modifier = Modifier.size(15.dp))
        }
    } else {
        Box(modifier.size(24.dp).clip(CircleShape).border(1.5.dp, c.tertiary, CircleShape))
    }
}

@Composable
fun ConfirmDialog(title: String, message: String, confirm: String, destructive: Boolean = true, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    val c = LocalIos.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (c.dark) Color(0xFF2C2C2E) else Color(0xFFF2F2F7),
        shape = RoundedCornerShape(16.dp),
        title = { Text(title, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = c.label) },
        text = { Text(message, fontSize = 14.sp, color = c.secondary) },
        confirmButton = {
            Text(
                confirm, color = if (destructive) c.red else systemAccent(), fontSize = 17.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.tap(onClick = onConfirm).padding(10.dp),
            )
        },
        dismissButton = {
            Text("Cancel", color = c.label, fontSize = 17.sp, modifier = Modifier.tap(onClick = onDismiss).padding(10.dp))
        },
    )
}

/** The rounded grey search field from iOS. */
@Composable
fun SearchField(value: String, onChange: (String) -> Unit, placeholder: String = "Search", modifier: Modifier = Modifier, onFocus: (Boolean) -> Unit = {}) {
    val c = LocalIos.current
    Row(
        modifier.height(38.dp).clip(RoundedCornerShape(12.dp)).background(if (c.dark) Color(0xFF1C1C1E) else Color(0xFFE9E9EC))
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(IosIcons.Search, null, tint = c.secondary, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) Text(placeholder, color = c.secondary, fontSize = 17.sp)
            BasicTextField(
                value, onChange, singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 17.sp, color = c.label),
                cursorBrush = SolidColor(systemAccent()),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = {}),
                modifier = Modifier.fillMaxWidth().onFocusChanged { onFocus(it.isFocused) },
            )
        }
        if (value.isNotEmpty()) {
            Box(Modifier.size(18.dp).clip(CircleShape).background(c.secondary.copy(alpha = 0.6f)).tap { onChange("") }, contentAlignment = Alignment.Center) {
                Icon(IosIcons.Close, null, tint = if (c.dark) Color.Black else Color.White, modifier = Modifier.size(11.dp))
            }
        }
    }
}

