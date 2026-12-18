package com.example.vayu.data.local.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "saved_positions",
    indices = [Index(value = ["savedAt"])],
)
data class SavedPositionEntity(
    @PrimaryKey
    val trackId: Long,
    val positionMs: Long,
    val savedAt: Long,
    val title: String,
    val artist: String,
    val durationMs: Long,
)
