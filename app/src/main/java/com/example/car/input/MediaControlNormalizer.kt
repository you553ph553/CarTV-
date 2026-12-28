package com.example.car.input

/**
 * Normalisation des commandes physiques médias (boutons au volant, autoradio Bluetooth/USB,
 * Android Auto Media3 Session) indépendamment du constructeur du véhicule.
 */
object MediaControlNormalizer {

    enum class TransportAction {
        PLAY,
        PAUSE,
        NEXT,
        PREVIOUS,
        SEEK,
        STOP,
        IGNORED
    }

    data class NormalizedCommand(
        val action: TransportAction,
        val positionMs: Long = 0L
    )

    const val DEFAULT_DEBOUNCE_MS = 120L

    /**
     * Anti-rebond déterministe (horloge injectable pour les tests unitaires JVM).
     */
    class Debouncer(
        private val minIntervalMs: Long = DEFAULT_DEBOUNCE_MS
    ) {
        private var lastAction: TransportAction? = null
        private var lastTimestampMs: Long = -1L

        fun filter(action: TransportAction, nowMs: Long): TransportAction {
            if (action == TransportAction.IGNORED) return TransportAction.IGNORED
            if (lastAction == action && lastTimestampMs >= 0L && (nowMs - lastTimestampMs) in 0 until minIntervalMs) {
                return TransportAction.IGNORED
            }
            lastAction = action
            lastTimestampMs = nowMs
            return action
        }

        fun reset() {
            lastAction = null
            lastTimestampMs = -1L
        }
    }

    fun resolvePlayPause(isCurrentlyPlaying: Boolean): NormalizedCommand {
        return NormalizedCommand(
            action = if (isCurrentlyPlaying) TransportAction.PAUSE else TransportAction.PLAY
        )
    }

    fun normalizeSeek(requestedPositionMs: Long, durationMs: Long): NormalizedCommand {
        val safeRequested = requestedPositionMs.coerceAtLeast(0L)
        if (durationMs <= 0L) {
            return NormalizedCommand(action = TransportAction.IGNORED, positionMs = 0L)
        }
        return NormalizedCommand(
            action = TransportAction.SEEK,
            positionMs = safeRequested.coerceAtMost(durationMs)
        )
    }
}
