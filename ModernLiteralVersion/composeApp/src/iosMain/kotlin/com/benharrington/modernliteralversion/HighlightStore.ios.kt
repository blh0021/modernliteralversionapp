package com.benharrington.modernliteralversion

import platform.Foundation.NSUserDefaults

actual object HighlightStore {
    private const val KEY = "highlighted_verses"

    actual fun load(): Map<String, String> {
        val raw = NSUserDefaults.standardUserDefaults.stringForKey(KEY) ?: ""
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
        NSUserDefaults.standardUserDefaults.setObject(raw, KEY)
    }
}
