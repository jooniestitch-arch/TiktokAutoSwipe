package com.example.tiktokautoswipe

import android.content.Context
import android.content.SharedPreferences

/**
 * Small wrapper around SharedPreferences holding the user-configurable
 * swipe interval, the on/off state, and a rolling log of swipe events.
 */
object PrefsStore {

    private const val PREFS_NAME = "tiktok_auto_swipe_prefs"
    private const val KEY_INTERVAL_SECONDS = "interval_seconds"
    private const val KEY_ENABLED = "enabled"
    private const val KEY_LOG = "log"

    private const val DEFAULT_INTERVAL_SECONDS = 15
    private const val MAX_LOG_LINES = 200

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getIntervalSeconds(context: Context): Int =
        prefs(context).getInt(KEY_INTERVAL_SECONDS, DEFAULT_INTERVAL_SECONDS)

    fun setIntervalSeconds(context: Context, seconds: Int) {
        prefs(context).edit().putInt(KEY_INTERVAL_SECONDS, seconds.coerceAtLeast(1)).apply()
    }

    fun isEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_ENABLED, false)

    fun setEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_ENABLED, enabled).apply()
    }

    fun appendLog(context: Context, line: String) {
        val existing = getLog(context)
        val updated = (listOf(line) + existing).take(MAX_LOG_LINES)
        prefs(context).edit().putString(KEY_LOG, updated.joinToString("\n")).apply()
    }

    fun getLog(context: Context): List<String> {
        val raw = prefs(context).getString(KEY_LOG, "") ?: ""
        return if (raw.isBlank()) emptyList() else raw.split("\n")
    }
}
