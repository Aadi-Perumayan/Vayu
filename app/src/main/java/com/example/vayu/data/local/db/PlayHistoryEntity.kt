package com.example.vayu.data.local.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import com.example.vayu.core.model.StatsPlayHistoryRow
import com.example.vayu.playback.SessionEndReason

class PlayHistoryConverters {
    @TypeConverter
    fun fromSessionEndReason(reason: SessionEndReason): String = reason.name

    @TypeConverter
    fun toSessionEndReason(raw: String): SessionEndReason =
        SessionEndReason.entries.firstOrNull { it.name == raw } ?: SessionEndReason.STOPPED
}

@Entity(
    tableName = "play_history",
    indices = [
        Index(value = ["startedAt"]),
        Index(value = ["trackId"]),
    ],
)
data class PlayHistoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val trackId: Long?,
    val title: String?,
    val artist: String?,
    val album: String?,
    val genre: String?,
    val trackAddedAt: Long?,
    val startedAt: Long,
    val utcOffsetMinutes: Int,
    val listenedMs: Long,
    val durationMs: Long,
    val endReason: SessionEndReason,
    val counted: Boolean,
)

data class PlayHistoryStatsProjection(
    val trackId: Long?,
    val title: String?,
    val artist: String?,
    val genre: String?,
    val trackAddedAt: Long?,
    val startedAt: Long,
    val utcOffsetMinutes: Int,
    val listenedMs: Long,
    val endReason: SessionEndReason,
    val counted: Boolean,
)

fun PlayHistoryStatsProjection.toStatsRow(): StatsPlayHistoryRow = StatsPlayHistoryRow(
    trackId = trackId,
    title = title,
    artist = artist,
    genre = genre,
    trackAddedAt = trackAddedAt,
    startedAt = startedAt,
    utcOffsetMinutes = utcOffsetMinutes,
    listenedMs = listenedMs,
    endReason = endReason,
    counted = counted,
)
