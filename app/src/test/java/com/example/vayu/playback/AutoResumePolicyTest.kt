package com.example.vayu.playback

import com.example.vayu.core.model.AudioOutputKind
import com.example.vayu.core.model.AutoResumePolicy
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoResumePolicyTest {

    @Test
    fun disabledSetting_neverRecordsOrResumes() {
        assertNull(AutoResumePolicy.onDeviceDisconnected(AudioOutputKind.BLUETOOTH, 1_000L, enabled = false))
        val pending = AutoResumePolicy.onDeviceDisconnected(AudioOutputKind.BLUETOOTH, 1_000L, enabled = true)
        assertNotNull(pending)
        assertFalse(
            AutoResumePolicy.shouldResumeOnReconnect(
                pending = pending,
                reconnectedKind = AudioOutputKind.BLUETOOTH,
                nowElapsedMs = 2_000L,
                enabled = false,
            ),
        )
    }

    @Test
    fun reconnectWithinFiveMinutes_requiresSameDeviceKind() {
        val pending = AutoResumePolicy.onDeviceDisconnected(AudioOutputKind.BLUETOOTH, 10_000L, enabled = true)
        assertFalse(
            AutoResumePolicy.shouldResumeOnReconnect(
                pending = pending,
                reconnectedKind = AudioOutputKind.WIRED_OR_USB,
                nowElapsedMs = 20_000L,
                enabled = true,
            ),
        )
        assertTrue(
            AutoResumePolicy.shouldResumeOnReconnect(
                pending = pending,
                reconnectedKind = AudioOutputKind.BLUETOOTH,
                nowElapsedMs = 10_000L + AutoResumePolicy.RECONNECT_WINDOW_MS,
                enabled = true,
            ),
        )
    }

    @Test
    fun reconnectAfterFiveMinutes_doesNotResume() {
        val pending = AutoResumePolicy.onDeviceDisconnected(AudioOutputKind.WIRED_OR_USB, 10_000L, enabled = true)
        val afterWindow = 10_000L + AutoResumePolicy.RECONNECT_WINDOW_MS + 1L
        assertTrue(AutoResumePolicy.isExpired(pending, afterWindow))
        assertFalse(
            AutoResumePolicy.shouldResumeOnReconnect(
                pending = pending,
                reconnectedKind = AudioOutputKind.WIRED_OR_USB,
                nowElapsedMs = afterWindow,
                enabled = true,
            ),
        )
    }
}
