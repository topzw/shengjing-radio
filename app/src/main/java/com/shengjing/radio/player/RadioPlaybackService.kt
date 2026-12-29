package com.shengjing.radio.player

import android.os.Bundle
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Metadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.extractor.metadata.icy.IcyInfo
import androidx.media3.extractor.metadata.id3.TextInformationFrame
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService

@OptIn(UnstableApi::class)
class RadioPlaybackService : MediaSessionService() {
    private var mediaSession: MediaSession? = null
    private var exoPlayer: ExoPlayer? = null
    private var lastMediaId: String? = null
    private var lastProgramTitle: String? = null

    private val metadataListener = object : Player.Listener {
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val newId = mediaItem?.mediaId
            if (newId != lastMediaId) {
                lastMediaId = newId
                lastProgramTitle = null
                publishLiveProgram(newId, null)
            }
        }

        override fun onMetadata(metadata: Metadata) {
            val currentItem = exoPlayer?.currentMediaItem ?: return
            val stationName = currentItem.mediaMetadata.station?.toString()
                ?: currentItem.mediaMetadata.albumTitle?.toString()
                ?: currentItem.mediaMetadata.title?.toString()

            val extracted = extractProgramFromMetadata(metadata, stationName)
            if (extracted.found) {
                val cleaned = extracted.program
                if (cleaned != lastProgramTitle || currentItem.mediaId != lastMediaId) {
                    lastMediaId = currentItem.mediaId
                    lastProgramTitle = cleaned
                    publishLiveProgram(currentItem.mediaId, cleaned)
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        val audioAttributes = AudioAttributes.Builder()
            .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
            .setUsage(C.USAGE_MEDIA)
            .build()

        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build()
        player.addListener(metadataListener)
        exoPlayer = player

        mediaSession = MediaSession.Builder(this, player).build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onDestroy() {
        exoPlayer?.removeListener(metadataListener)
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        exoPlayer = null
        super.onDestroy()
    }

    private fun publishLiveProgram(mediaId: String?, program: String?) {
        val extras = Bundle().apply {
            putString(EXTRA_MEDIA_ID, mediaId)
            putString(EXTRA_LIVE_PROGRAM, program)
        }
        mediaSession?.setSessionExtras(extras)
    }

    private data class ExtractResult(val found: Boolean, val program: String?)

    private fun extractProgramFromMetadata(metadata: Metadata, stationName: String?): ExtractResult {
        var id3Title: String? = null
        var id3Artist: String? = null
        var sawId3 = false

        for (i in 0 until metadata.length()) {
            when (val entry = metadata.get(i)) {
                is IcyInfo -> {
                    // Explicit ICY StreamTitle frame (empty string means station cleared it)
                    if (entry.title != null) {
                        return ExtractResult(
                            found = true,
                            program = cleanProgramTitle(entry.title, stationName)
                        )
                    }
                }
                is TextInformationFrame -> {
                    when (entry.id) {
                        "TIT2" -> {
                            sawId3 = true
                            id3Title = entry.values.firstOrNull()
                        }
                        "TPE1" -> {
                            sawId3 = true
                            id3Artist = entry.values.firstOrNull()
                        }
                    }
                }
            }
        }

        if (sawId3) {
            val combined = when {
                !id3Artist.isNullOrBlank() && !id3Title.isNullOrBlank() -> "$id3Artist - $id3Title"
                !id3Title.isNullOrBlank() -> id3Title
                else -> id3Artist
            }
            return ExtractResult(
                found = true,
                program = cleanProgramTitle(combined, stationName)
            )
        }

        return ExtractResult(found = false, program = null)
    }

    companion object {
        const val EXTRA_MEDIA_ID = "com.shengjing.radio.EXTRA_MEDIA_ID"
        const val EXTRA_LIVE_PROGRAM = "com.shengjing.radio.EXTRA_LIVE_PROGRAM"

        fun cleanProgramTitle(raw: String?, stationName: String?): String? {
            if (raw == null) return null
            val cleaned = raw
                .replace(Regex("[\\u0000-\\u001F]"), " ")
                .trim()
                .trimStart('-', '–', '—', '·', '|', '/', ':')
                .trimEnd('-', '–', '—', '·', '|', '/')
                .replace(Regex("\\s+"), " ")
                .trim()
            if (cleaned.isEmpty()) return null
            if (stationName != null && cleaned.equals(stationName.trim(), ignoreCase = true)) return null
            return cleaned
        }
    }
}
