package com.example.vayu.data.mediastore

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NonMusicAudioFilterTest {

    @Test
    fun voiceNotePathIsExcluded() {
        val whatsAppVoiceNotePath = "WhatsApp/WhatsApp Voice Notes/AUD-20240101-WA0001.opus"
        val telegramAudioPath = "Telegram/Telegram Audio/voice_message.ogg"
        val voiceRecorderPath = "Voice Recorder/recording.m4a"

        assertTrue(NonMusicAudioFilter.isExcludedByFolderPath(whatsAppVoiceNotePath))
        assertTrue(NonMusicAudioFilter.isExcludedByFolderPath(telegramAudioPath))
        assertTrue(NonMusicAudioFilter.isExcludedByFolderPath(voiceRecorderPath))

        assertFalse(
            NonMusicAudioFilter.shouldIncludeAudioTrack(
                relativePath = "WhatsApp/WhatsApp Voice Notes/",
                displayName = "AUD-20240101-WA0001.opus",
            ),
        )
    }

    @Test
    fun musicFolderFileIsIncluded() {
        val musicPath = "Music/Pink Floyd/The Dark Side of the Moon/"
        val fileName = "01 Speak to Me.flac"

        assertFalse(NonMusicAudioFilter.isExcludedByFolderPath(musicPath, fileName))
        assertTrue(
            NonMusicAudioFilter.shouldIncludeAudioTrack(
                relativePath = musicPath,
                displayName = fileName,
            ),
        )
    }

    @Test
    fun downloadFolderFileWithIsMusicZeroIsIncluded() {
        val downloadPath = "Download/"
        val fileName = "favorite_song.mp3"

        assertFalse(NonMusicAudioFilter.isExcludedByFolderPath(downloadPath, fileName))
        assertTrue(
            NonMusicAudioFilter.shouldIncludeAudioTrack(
                relativePath = downloadPath,
                displayName = fileName,
                isRingtone = false,
                isNotification = false,
                isAlarm = false,
                isPodcast = false,
                isRecording = false,
            ),
        )
    }

    @Test
    fun mediaStoreNonMusicFlagsAreExcluded() {
        assertTrue(
            NonMusicAudioFilter.isExcludedByMediaStoreFlags(
                isRingtone = true,
                isNotification = false,
                isAlarm = false,
                isPodcast = false,
                isRecording = false,
            ),
        )
        assertTrue(
            NonMusicAudioFilter.isExcludedByMediaStoreFlags(
                isRingtone = false,
                isNotification = true,
                isAlarm = false,
                isPodcast = false,
                isRecording = false,
            ),
        )
        assertTrue(
            NonMusicAudioFilter.isExcludedByMediaStoreFlags(
                isRingtone = false,
                isNotification = false,
                isAlarm = false,
                isPodcast = false,
                isRecording = true,
            ),
        )
    }
}
