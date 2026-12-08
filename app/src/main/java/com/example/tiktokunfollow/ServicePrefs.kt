package com.example.tiktokunfollow

import android.content.Context

object ServicePrefs {
    private const val PREFS_NAME = "tiktok_unfollow_prefs"
    private const val KEY_MAX_LIMIT = "max_limit"
    private const val KEY_DELAY_MS = "delay_ms"

    fun getMaxLimit(context: Context): Int {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_MAX_LIMIT, 30)
            .coerceIn(1, 30)
    }

    fun getDelayMs(context: Context): Long {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getLong(KEY_DELAY_MS, 2500L)
            .coerceAtLeast(3000L)
    }

    fun save(context: Context, maxLimit: Int, delayMs: Long) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_MAX_LIMIT, maxLimit.coerceIn(1, 30))
            .putLong(KEY_DELAY_MS, delayMs.coerceAtLeast(3000L))
            .apply()
    }
}
