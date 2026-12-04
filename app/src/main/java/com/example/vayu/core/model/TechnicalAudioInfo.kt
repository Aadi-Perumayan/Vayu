package com.example.vayu.core.model

import androidx.compose.runtime.Immutable

@Immutable
data class TechnicalAudioInfo(
    val codec: String? = null,
    val container: String? = null,
    val bitDepth: Int? = null,
    val sampleRateHz: Int? = null,
    val channels: Int? = null,
    val bitrateBps: Int? = null,
    val outputRouteLabel: String? = null,
)
