package com.island.shatheitguy

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.island.shatheitguy.ui.AppPrefs
import com.island.shatheitguy.ui.AutoUpdatePrompt
import com.island.shatheitguy.ui.IslandTheme
import com.island.shatheitguy.ui.LocalIos
import com.island.shatheitguy.ui.LocalUpdates
import com.island.shatheitguy.ui.SettingsGroup
import com.island.shatheitguy.ui.SettingsRow
import com.island.shatheitguy.ui.SettingsToggle
import com.island.shatheitguy.ui.commonSettings
import com.island.shatheitguy.ui.rememberUpdateCenter
import com.island.shatheitguy.ui.systemAccent
import com.island.shatheitguy.ui.tap

/**
 * Island's settings. There's no app icon: this opens from the Quick Settings tile (long-press),
 * from the app's info page, or from Island's notifications.
 */
class SettingsActivity : ComponentActivity() {
    private var resumed by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent { IslandTheme { Page(resumed) } }
    }

    override fun onResume() {
        super.onResume()
        resumed++
        IslandService.instance?.refresh()
    }
}

@Composable
private fun Page(resumed: Int) {
    val ctx = LocalContext.current
    val c = LocalIos.current
    val prefs = IslandPrefs.get(ctx)
    val updates = rememberUpdateCenter()
    val access = remember(resumed) { IslandService.hasAccess(ctx) }
    val overlay = remember(resumed) { Settings.canDrawOverlays(ctx) }
    val notes = remember(resumed) { Build.VERSION.SDK_INT < 33 || ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED }
    val battery = remember(resumed) { ctx.getSystemService(PowerManager::class.java)?.isIgnoringBatteryOptimizations(ctx.packageName) == true }
    LaunchedEffect(resumed) { updates.tick++ }
    fun open(i: Intent) = runCatching { ctx.startActivity(i) }
    CompositionLocalProvider(LocalUpdates provides updates) {
        LazyColumn(Modifier.fillMaxSize().background(c.grouped).systemBarsPadding(), contentPadding = PaddingValues(bottom = 40.dp)) {
            item {
                Column(Modifier.fillMaxWidth().padding(top = 28.dp, bottom = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    // A little picture of what it does.
                    Row(
                        Modifier.clip(CircleShape).background(Color.Black).padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("0:42", color = Color(0xFF30D158), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.width(34.dp))
                        Box(Modifier.size(12.dp).clip(CircleShape).background(Color(0xFF1C1C1E)))
                        Spacer(Modifier.width(34.dp))
                        Text("▮▮▮", color = Color(0xFF30D158), fontSize = 11.sp)
                    }
                    Spacer(Modifier.height(14.dp))
                    Text("Dot Land", fontSize = 34.sp, fontWeight = FontWeight.Bold, color = c.label)
                    Text(
                        "Calls, music, timers and progress from any app, around your front camera.",
                        fontSize = 15.sp, color = c.secondary, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 36.dp, vertical = 4.dp),
                    )
                }
            }
            item {
                SettingsGroup(header = "Setup", footer = "Dot Land reads what apps show in their notifications to know what's going on. It never sends anything anywhere.") {
                    SettingsRow("Notification Access", value = if (access) "On" else "Turn On", chevron = !access) {
                        open(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                    }
                    SettingsRow("Display Over Other Apps", value = if (overlay) "On" else "Turn On", chevron = !overlay) {
                        open(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${ctx.packageName}")))
                    }
                    SettingsRow("Notifications", value = if (notes) "On" else "Turn On", chevron = !notes) {
                        if (Build.VERSION.SDK_INT >= 33 && !notes) (ctx as? ComponentActivity)?.requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
                        else open(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName))
                    }
                    @Suppress("BatteryLife")
                    SettingsRow("Keep Running in Background", value = if (battery) "On" else "Turn On", chevron = !battery, last = true) {
                        open(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${ctx.packageName}")))
                    }
                }
            }
            item {
                SettingsGroup(footer = "You can also turn Dot Land on and off from Quick Settings: add the Dot Land tile. Long-press the tile to come back here.") {
                    SettingsToggle("Dot Land", prefs.on, last = true) { prefs.on = it; IslandService.instance?.refresh() }
                }
            }
            item {
                SettingsGroup(header = "Show") {
                    SettingsToggle("Calls", prefs.calls) { prefs.calls = it; IslandService.instance?.refresh() }
                    SettingsToggle("Music and Videos", prefs.media) { prefs.media = it; IslandService.instance?.refresh() }
                    SettingsToggle("Timers and Stopwatches", prefs.timers) { prefs.timers = it; IslandService.instance?.refresh() }
                    SettingsToggle("Downloads and Progress", prefs.progress) { prefs.progress = it; IslandService.instance?.refresh() }
                    SettingsToggle("Other Live Updates", prefs.other, last = true) { prefs.other = it; IslandService.instance?.refresh() }
                }
            }
            item {
                SettingsGroup(header = "Position", footer = "Line the island up with your camera. Show Test Island puts a timer there for a few seconds.") {
                    Nudge("Left / Right", prefs.dx) { prefs.dx = it; IslandWindow.reposition(ctx) }
                    Nudge("Up / Down", prefs.dy) { prefs.dy = it; IslandWindow.reposition(ctx) }
                    Nudge("Height", prefs.dh) { prefs.dh = it; IslandWindow.reposition(ctx) }
                    SettingsRow("Show Test Island", titleColor = systemAccent(), chevron = false) { IslandWindow.test(ctx) }
                    SettingsRow("Reset Position", titleColor = c.red, chevron = false, last = true) {
                        prefs.dx = 0f; prefs.dy = 0f; prefs.dh = 0f; IslandWindow.reposition(ctx)
                    }
                }
            }
            commonSettings("Dot Land", AppPrefs.get(ctx))
            item {
                Text(
                    "Made by Sharqan Ahamed", fontSize = 13.sp, color = c.secondary,
                    modifier = Modifier.fillMaxWidth().padding(top = 18.dp), textAlign = TextAlign.Center,
                )
            }
        }
        AutoUpdatePrompt("Dot Land")
    }
}

/** A row with − and + to move something a point at a time. */
@Composable
private fun Nudge(title: String, value: Float, onChange: (Float) -> Unit) {
    val c = LocalIos.current
    SettingsRow(title, chevron = false, trailing = {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Step("−") { onChange((value - 1f).coerceIn(-40f, 40f)) }
            Text(
                (if (value > 0) "+" else "") + value.toInt(), fontSize = 15.sp, color = c.secondary,
                textAlign = TextAlign.Center, modifier = Modifier.width(40.dp),
            )
            Step("+") { onChange((value + 1f).coerceIn(-40f, 40f)) }
        }
    })
}

@Composable
private fun Step(label: String, onClick: () -> Unit) {
    val c = LocalIos.current
    Box(Modifier.size(34.dp).clip(CircleShape).background(c.fill).tap(onClick = onClick), contentAlignment = Alignment.Center) {
        Text(label, fontSize = 20.sp, color = c.label)
    }
}
