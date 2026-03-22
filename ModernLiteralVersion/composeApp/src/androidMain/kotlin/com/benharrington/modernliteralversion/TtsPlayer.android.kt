package com.benharrington.modernliteralversion

import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

actual object TtsPlayer {
    private var tts: TextToSpeech? = null
    private var ready = false

    private fun ensureInit(onReady: () -> Unit) {
        if (ready && tts != null) {
            onReady()
            return
        }
        tts = TextToSpeech(appContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.US
                ready = true
                onReady()
            }
        }
    }

    actual fun speak(text: String, onDone: () -> Unit) {
        ensureInit {
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {}
                override fun onDone(utteranceId: String?) { onDone() }
                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) { onDone() }
            })
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "bible_tts")
        }
    }

    actual fun stop() {
        tts?.stop()
    }
}
