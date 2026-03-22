package com.benharrington.modernliteralversion

import platform.AVFAudio.AVSpeechSynthesizer
import platform.AVFAudio.AVSpeechSynthesizerDelegateProtocol
import platform.AVFAudio.AVSpeechUtterance
import platform.AVFAudio.AVSpeechBoundaryImmediate
import platform.darwin.NSObject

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
        synthesizer.stopSpeakingAtBoundary(AVSpeechBoundaryImmediate)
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
