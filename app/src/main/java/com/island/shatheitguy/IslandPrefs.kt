package com.island.shatheitguy

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Island's switches and where the pill sits. */
class IslandPrefs private constructor(ctx: Context) {
    private val p = ctx.getSharedPreferences("island", Context.MODE_PRIVATE)

    private fun flag(key: String, def: Boolean) = mutableStateOf(p.getBoolean(key, def))
    private fun num(key: String) = mutableFloatStateOf(p.getFloat(key, 0f))

    private val _on = flag("on", true)
    var on: Boolean get() = _on.value; set(v) { _on.value = v; p.edit().putBoolean("on", v).apply() }
    private val _calls = flag("calls", true)
    var calls: Boolean get() = _calls.value; set(v) { _calls.value = v; p.edit().putBoolean("calls", v).apply() }
    private val _media = flag("media", true)
    var media: Boolean get() = _media.value; set(v) { _media.value = v; p.edit().putBoolean("media", v).apply() }
    private val _timers = flag("timers", true)
    var timers: Boolean get() = _timers.value; set(v) { _timers.value = v; p.edit().putBoolean("timers", v).apply() }
    private val _progress = flag("progress", true)
    var progress: Boolean get() = _progress.value; set(v) { _progress.value = v; p.edit().putBoolean("progress", v).apply() }
    private val _other = flag("other", true)
    var other: Boolean get() = _other.value; set(v) { _other.value = v; p.edit().putBoolean("other", v).apply() }

    /** Nudges, in dp, to line the pill up with the camera. */
    private val _dx = num("dx")
    var dx: Float get() = _dx.floatValue; set(v) { _dx.floatValue = v; p.edit().putFloat("dx", v).apply() }
    private val _dy = num("dy")
    var dy: Float get() = _dy.floatValue; set(v) { _dy.floatValue = v; p.edit().putFloat("dy", v).apply() }
    private val _dh = num("dh")
    var dh: Float get() = _dh.floatValue; set(v) { _dh.floatValue = v; p.edit().putFloat("dh", v).apply() }

    var lastUpdateNotice: String?
        get() = p.getString("lastUpdateNotice", null)
        set(v) { p.edit().putString("lastUpdateNotice", v).apply() }

    companion object {
        @Volatile private var inst: IslandPrefs? = null
        fun get(ctx: Context): IslandPrefs = inst ?: synchronized(this) { inst ?: IslandPrefs(ctx.applicationContext).also { inst = it } }
    }
}
