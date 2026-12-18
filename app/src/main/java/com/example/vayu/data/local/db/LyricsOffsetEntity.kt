package com.example.vayu.data.local.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "lyrics_offsets")
data class LyricsOffsetEntity(
    @PrimaryKey
    val trackId: Long,
    val offsetMs: Long,
    val title: String,
    val artist: String,
    val durationMs: Long,
)
