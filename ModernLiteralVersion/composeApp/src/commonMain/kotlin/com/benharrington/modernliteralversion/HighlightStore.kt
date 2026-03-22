package com.benharrington.modernliteralversion

expect object HighlightStore {
    fun load(): Map<String, String>
    fun save(highlights: Map<String, String>)
}
