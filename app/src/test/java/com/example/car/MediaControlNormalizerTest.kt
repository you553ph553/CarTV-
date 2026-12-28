package com.example.car

import com.example.car.input.MediaControlNormalizer
import com.example.car.input.MediaControlNormalizer.TransportAction
import org.junit.Assert.assertEquals
import org.junit.Test

class MediaControlNormalizerTest {

    @Test
    fun `resolvePlayPause toggles explicitly based on playback state`() {
        assertEquals(TransportAction.PAUSE, MediaControlNormalizer.resolvePlayPause(true).action)
        assertEquals(TransportAction.PLAY, MediaControlNormalizer.resolvePlayPause(false).action)
    }

    @Test
    fun `normalizeSeek ignores live stream seeks and clamps VOD range`() {
        val liveResult = MediaControlNormalizer.normalizeSeek(requestedPositionMs = 15_000L, durationMs = 0L)
        assertEquals(TransportAction.IGNORED, liveResult.action)

        val negativeSeek = MediaControlNormalizer.normalizeSeek(requestedPositionMs = -500L, durationMs = 60_000L)
        assertEquals(TransportAction.SEEK, negativeSeek.action)
        assertEquals(0L, negativeSeek.positionMs)

        val overflowSeek = MediaControlNormalizer.normalizeSeek(requestedPositionMs = 99_000L, durationMs = 60_000L)
        assertEquals(TransportAction.SEEK, overflowSeek.action)
        assertEquals(60_000L, overflowSeek.positionMs)
    }

    @Test
    fun `debouncer drops rapid duplicate steering wheel clicks`() {
        val debouncer = MediaControlNormalizer.Debouncer(minIntervalMs = 120L)
        assertEquals(TransportAction.NEXT, debouncer.filter(TransportAction.NEXT, nowMs = 1_000L))
        assertEquals(TransportAction.IGNORED, debouncer.filter(TransportAction.NEXT, nowMs = 1_050L))
        assertEquals(TransportAction.PREVIOUS, debouncer.filter(TransportAction.PREVIOUS, nowMs = 1_060L))
        assertEquals(TransportAction.PREVIOUS, debouncer.filter(TransportAction.PREVIOUS, nowMs = 1_200L))
    }
}
