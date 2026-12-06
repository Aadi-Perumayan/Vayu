package com.example.vayu.lyrics.session

import com.example.vayu.lyrics.model.LyricsPayload
import com.example.vayu.lyrics.provider.isDefiniteNotFoundHttpStatus
import com.example.vayu.lyrics.provider.isOfflineOrNetworkFailure
import com.example.vayu.lyrics.provider.isTransientHttpStatus
import com.example.vayu.lyrics.provider.isTransientIoFailure
import com.example.vayu.lyrics.repository.LyricsResolutionOutcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.EOFException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLHandshakeException

class LyricsSessionCoordinatorTest {

    @Test
    fun backoffSchedule_hasThreeGrowingPausesThenStops() {
        assertEquals(3, LYRICS_MAX_AUTO_RETRIES)
        assertEquals(1_000L, backoffDelayMsForAttempt(0))
        assertEquals(3_000L, backoffDelayMsForAttempt(1))
        assertEquals(8_000L, backoffDelayMsForAttempt(2))
        assertNull(backoffDelayMsForAttempt(3))
        assertNull(backoffDelayMsForAttempt(-1))
    }

    @Test
    fun transientVsDefiniteClassification_matchesExpectedRules() {
        assertTrue(isTransientHttpStatus(408))
        assertTrue(isTransientHttpStatus(429))
        assertTrue(isTransientHttpStatus(500))
        assertTrue(isTransientHttpStatus(502))
        assertTrue(isTransientHttpStatus(503))
        assertFalse(isTransientHttpStatus(404))
        assertFalse(isTransientHttpStatus(400))

        assertTrue(isDefiniteNotFoundHttpStatus(404))
        assertTrue(isDefiniteNotFoundHttpStatus(410))
        assertFalse(isDefiniteNotFoundHttpStatus(500))

        assertTrue(UnknownHostException("no dns").isOfflineOrNetworkFailure())
        assertTrue(SocketTimeoutException("timeout").isOfflineOrNetworkFailure())
        assertTrue(SSLHandshakeException("tls reset").isOfflineOrNetworkFailure())
        assertTrue(EOFException("truncated").isTransientIoFailure())
        assertFalse(IllegalStateException("bad state").isTransientIoFailure())

        // Retryable outcomes
        assertTrue(
            isRetryableTransientOutcome(
                LyricsResolutionOutcome.TransientError(message = "HTTP 502", incompleteMetadata = false),
                isNetworkConnected = true,
            ),
        )
        assertFalse(
            isRetryableTransientOutcome(
                LyricsResolutionOutcome.TransientError(message = "Missing metadata", incompleteMetadata = true),
                isNetworkConnected = true,
            ),
        )
        assertTrue(
            isRetryableTransientOutcome(
                LyricsResolutionOutcome.Offline,
                isNetworkConnected = true,
            ),
        )
        assertFalse(
            isRetryableTransientOutcome(
                LyricsResolutionOutcome.Offline,
                isNetworkConnected = false,
            ),
        )
        assertFalse(
            isRetryableTransientOutcome(
                LyricsResolutionOutcome.NotFound,
                isNetworkConnected = true,
            ),
        )
        assertFalse(
            isRetryableTransientOutcome(
                LyricsResolutionOutcome.Instrumental,
                isNetworkConnected = true,
            ),
        )
        assertFalse(
            isRetryableTransientOutcome(
                LyricsResolutionOutcome.Loaded(LyricsPayload(plainText = "Hi", sourceId = "lrclib", sourceLabel = "LRCLIB")),
                isNetworkConnected = true,
            ),
        )
    }
}
