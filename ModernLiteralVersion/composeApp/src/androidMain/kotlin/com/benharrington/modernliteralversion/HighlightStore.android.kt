package com.benharrington.modernliteralversion

import android.content.Context

lateinit var appContext: Context

actual object HighlightStore {
    private const val PREFS_NAME = "mlv_prefs"
    private const val KEY = "highlighted_verses"

    actual fun load(): Map<String, String> {
        val raw = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY, "") ?: ""
        if (raw.isEmpty()) return emptyMap()
        return raw.split(",").mapNotNull { entry ->
            if (entry.contains("=")) {
                val idx = entry.indexOf("=")
                entry.substring(0, idx) to entry.substring(idx + 1)
            } else {
                entry to "YELLOW" // migrate highlights from previous version
            }
        }.toMap()
    }

    actual fun save(highlights: Map<String, String>) {
        val raw = highlights.entries.joinToString(",") { "${it.key}=${it.value}" }
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY, raw).apply()
    }
}
