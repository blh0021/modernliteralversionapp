package com.benharrington.modernliteralversion

expect object TtsPlayer {
    fun speak(text: String, onDone: () -> Unit)
    fun stop()
}
