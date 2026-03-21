package com.benharrington.modernliteralversion

expect object HighlightStore {
    fun load(): Set<String>
    fun save(highlights: Set<String>)
}
