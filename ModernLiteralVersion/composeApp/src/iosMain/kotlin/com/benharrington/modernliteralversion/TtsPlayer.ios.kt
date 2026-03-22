package com.benharrington.modernliteralversion

import kotlinx.cinterop.ExperimentalForeignApi
import platform.AVFAudio.AVSpeechBoundary
import platform.AVFAudio.AVSpeechSynthesizer
import platform.AVFAudio.AVSpeechSynthesizerDelegateProtocol
import platform.AVFAudio.AVSpeechUtterance
import platform.darwin.NSObject

@OptIn(ExperimentalForeignApi::class)
actual object TtsPlayer {
    private val synthesizer = AVSpeechSynthesizer()
    private var delegate: SynthDelegate? = null

    actual fun speak(text: String, onDone: () -> Unit) {
        stop()
        val utterance = AVSpeechUtterance.speechUtteranceWithString(text)
        utterance.rate = 0.5f
        delegate = SynthDelegate(onDone)
        synthesizer.delegate = delegate
        synthesizer.speakUtterance(utterance)
    }

    actual fun stop() {
        synthesizer.stopSpeakingAtBoundary(AVSpeechBoundary.AVSpeechBoundaryImmediate)
    }
}

private class SynthDelegate(private val onDone: () -> Unit) : NSObject(),
    AVSpeechSynthesizerDelegateProtocol {
    override fun speechSynthesizer(
        synthesizer: AVSpeechSynthesizer,
        didFinishSpeechUtterance: AVSpeechUtterance
    ) {
        onDone()
    }
}
