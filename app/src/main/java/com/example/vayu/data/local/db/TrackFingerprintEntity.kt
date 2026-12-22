package com.example.vayu.data.local.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "track_fingerprint")
data class TrackFingerprintEntity(
    @PrimaryKey
    val trackId: Long,
    val bassShare: Float,
    val midShare: Float,
    val trebleShare: Float,
    val onsetRate: Float,
    val onsetRegularity: Float,
    val dynamicRange: Float,
    val avgLoudness: Float,
    val version: Int,
    val measuredAt: Long,
)
