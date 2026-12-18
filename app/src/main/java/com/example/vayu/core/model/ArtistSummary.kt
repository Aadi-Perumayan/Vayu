package com.example.vayu.core.model

data class ArtistSummary(
    val artistKey: String,
    val name: String,
    val albumCount: Int,
    val songCount: Int,
    val representativeTrack: Track,
)
