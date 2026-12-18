package com.example.vayu.core.model

enum class AudioOutputKind {
    WIRED_OR_USB,
    BLUETOOTH,
}

data class PendingAutoResumeState(
    val kind: AudioOutputKind,
    val disconnectedAtElapsedMs: Long,
)

object AutoResumePolicy {
    const val RECONNECT_WINDOW_MS = 5L * 60_000L

    fun onDeviceDisconnected(
        kind: AudioOutputKind,
        nowElapsedMs: Long,
        enabled: Boolean,
    ): PendingAutoResumeState? {
        if (!enabled) return null
        return PendingAutoResumeState(
            kind = kind,
            disconnectedAtElapsedMs = nowElapsedMs,
        )
    }

    fun shouldResumeOnReconnect(
        pending: PendingAutoResumeState?,
        reconnectedKind: AudioOutputKind,
        nowElapsedMs: Long,
        enabled: Boolean,
    ): Boolean {
        if (!enabled || pending == null) return false
        if (pending.kind != reconnectedKind) return false
        val elapsed = nowElapsedMs - pending.disconnectedAtElapsedMs
        return elapsed in 0L..RECONNECT_WINDOW_MS
    }

    fun isExpired(
        pending: PendingAutoResumeState?,
        nowElapsedMs: Long,
    ): Boolean {
        if (pending == null) return false
        return (nowElapsedMs - pending.disconnectedAtElapsedMs) > RECONNECT_WINDOW_MS
    }
}
