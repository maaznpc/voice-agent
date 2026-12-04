package com.example.heykali

/**
 * Local-only wake-word boundary. Implementations must not upload or persist
 * pre-wake audio. The service provides PCM frames to this interface.
 */
interface WakeWordDetector {
    fun acceptPcm16(samples: ShortArray, sampleRateHz: Int): Boolean
    fun reset()
}

/** Placeholder used when the Vosk model is absent or invalid. */
class PlaceholderWakeWordDetector : WakeWordDetector {
    override fun acceptPcm16(samples: ShortArray, sampleRateHz: Int): Boolean = false
    override fun reset() = Unit
}
