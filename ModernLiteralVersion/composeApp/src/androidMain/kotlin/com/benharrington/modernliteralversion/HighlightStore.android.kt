package com.benharrington.modernliteralversion

import android.content.Context

lateinit var appContext: Context

actual object HighlightStore {
    private const val PREFS_NAME = "mlv_prefs"
    private const val KEY = "highlighted_verses"

    actual fun load(): Set<String> {
        val raw = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY, "") ?: ""
        return if (raw.isEmpty()) emptySet() else raw.split(",").toSet()
    }

    actual fun save(highlights: Set<String>) {
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY, highlights.joinToString(",")).apply()
    }
}
