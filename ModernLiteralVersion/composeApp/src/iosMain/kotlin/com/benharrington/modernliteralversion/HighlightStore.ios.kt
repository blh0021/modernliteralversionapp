package com.benharrington.modernliteralversion

import platform.Foundation.NSUserDefaults

actual object HighlightStore {
    private const val KEY = "highlighted_verses"

    actual fun load(): Set<String> {
        val raw = NSUserDefaults.standardUserDefaults.stringForKey(KEY) ?: ""
        return if (raw.isEmpty()) emptySet() else raw.split(",").toSet()
    }

    actual fun save(highlights: Set<String>) {
        NSUserDefaults.standardUserDefaults.setObject(highlights.joinToString(","), KEY)
    }
}
