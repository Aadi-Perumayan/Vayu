package com.example.vayu.data.local.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "lyrics_content",
    indices = [
        Index(value = ["contentHash"], unique = true),
    ],
)
data class LyricsContentEntity(
    @PrimaryKey(autoGenerate = true)
    val contentId: Long = 0L,
    val contentHash: String,
    val plainText: String? = null,
    val syncedLrc: String? = null,
    val isInstrumental: Boolean = false,
    val sourceId: String,
    val sourceLabel: String,
    val isUserProvided: Boolean = false,
    val createdAtMs: Long,
)

@Entity(
    tableName = "track_lyrics",
    foreignKeys = [
        ForeignKey(
            entity = LyricsContentEntity::class,
            parentColumns = ["contentId"],
            childColumns = ["contentId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index(value = ["contentId"]),
    ],
)
data class TrackLyricsEntity(
    @PrimaryKey
    val mediaStoreId: Long,
    val contentId: Long? = null,
    val status: String,
    val lastCheckedAtMs: Long,
    val matchQuality: String? = null,
)

data class TrackLyricsJoined(
    val mediaStoreId: Long,
    val status: String,
    val lastCheckedAtMs: Long,
    val matchQuality: String? = null,
    val contentId: Long? = null,
    val plainText: String? = null,
    val syncedLrc: String? = null,
    val isInstrumental: Boolean? = null,
    val sourceId: String? = null,
    val sourceLabel: String? = null,
    val isUserProvided: Boolean? = null,
    val createdAtMs: Long? = null,
)
