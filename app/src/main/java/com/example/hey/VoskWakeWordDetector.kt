package com.example.heykali

import org.vosk.Model
import org.vosk.Recognizer
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale

/** Offline Vosk recognizer constrained to the Hey Kali wake phrase. */
class VoskWakeWordDetector(
    private val model: Model,
    sampleRateHz: Int = 16_000,
    private val wakePhrase: String = "hey kali",
    private val requiredConsecutiveHits: Int = 1,
    private val cooldownFrames: Int = 40
) : WakeWordDetector, AutoCloseable {
    private val recognizer = Recognizer(model, sampleRateHz.toFloat(), GRAMMAR)
    private val phrase = wakePhrase.normalizePhrase()
    private var consecutiveHits = 0
    private var cooldownRemaining = 0

    override fun acceptPcm16(samples: ShortArray, sampleRateHz: Int): Boolean {
        require(sampleRateHz == SAMPLE_RATE) { "Vosk wake-word detector expects 16 kHz audio" }
        if (samples.isEmpty()) return false
        if (cooldownRemaining > 0) {
            cooldownRemaining--
            return false
        }

        val bytes = ByteBuffer.allocate(samples.size * 2).order(ByteOrder.LITTLE_ENDIAN)
        samples.forEach(bytes::putShort)
        val result = if (recognizer.acceptWaveForm(bytes.array(), bytes.position())) {
            recognizer.result
        } else {
            recognizer.partialResult
        }
        val detected = result.extractText().normalizePhrase().contains(phrase)
        consecutiveHits = if (detected) consecutiveHits + 1 else 0
        if (consecutiveHits < requiredConsecutiveHits) return false

        consecutiveHits = 0
        cooldownRemaining = cooldownFrames
        return true
    }

    override fun reset() {
        recognizer.reset()
        consecutiveHits = 0
        cooldownRemaining = 0
    }

    override fun close() {
        recognizer.close()
        model.close()
    }

    private fun String.extractText(): String {
        val match = Regex("\\\"(?:text|partial)\\\"\\s*:\\s*\\\"([^\\\"]*)\\\"").find(this)
        return match?.groupValues?.getOrNull(1).orEmpty()
    }

    private fun String.normalizePhrase(): String = lowercase(Locale.US)
        .replace(Regex("[^a-z0-9 ]"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()

    companion object {
        private const val SAMPLE_RATE = 16_000
        private const val GRAMMAR = "[\"hey kali\", \"[unk]\"]"
    }
}
