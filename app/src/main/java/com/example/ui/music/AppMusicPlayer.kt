package com.example.ui.music

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import androidx.annotation.RawRes
import com.example.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class MusicTrack(
    val id: String,
    val title: String,
    val artist: String,
    val tag: String,
    @RawRes val resId: Int,
)

val APP_MUSIC_TRACKS: List<MusicTrack> = listOf(
    MusicTrack(
        id = "bole_jo_koyal",
        title = "Bole Jo Koyal",
        artist = "Dhoni x EMotorad",
        tag = "CLASSIC",
        resId = R.raw.song_bole_jo_koyal,
    ),
    MusicTrack(
        id = "wavin_flag",
        title = "Wavin' Flag (World Cup Song)",
        artist = "K'NAAN",
        tag = "ANTHEM",
        resId = R.raw.song_wavin_flag,
    ),
    MusicTrack(
        id = "young_dumb_broke",
        title = "Young Dumb & Broke",
        artist = "Khalid",
        tag = "VIBE",
        resId = R.raw.song_young_dumb_broke,
    ),
    MusicTrack(
        id = "suma_suma",
        title = "Suma Suma - Mukha",
        artist = "Zubeen Garg",
        tag = "ASSAMESE",
        resId = R.raw.song_suma_suma,
    ),
    MusicTrack(
        id = "fein",
        title = "FE!N ft. Playboi Carti",
        artist = "Travis Scott",
        tag = "HYPE",
        resId = R.raw.song_fein,
    ),
    MusicTrack(
        id = "anuradha",
        title = "Anuradha (Recreated)",
        artist = "Zubeen Garg & Zublee Baruah",
        tag = "ASSAMESE",
        resId = R.raw.song_anuradha,
    ),
)

data class MusicPlayerState(
    val currentTrackIndex: Int? = null,
    val isPlaying: Boolean = false,
    val positionMs: Int = 0,
    val durationMs: Int = 0,
    val errorMessage: String? = null,
) {
    val currentTrack: MusicTrack?
        get() = currentTrackIndex?.let { APP_MUSIC_TRACKS.getOrNull(it) }
}

/**
 * Process-wide offline MediaPlayer controller so music keeps playing smoothly
 * while switching between Arena, Ranks, Wallet, and Profile tabs.
 */
object AppMusicPlayer {
    private var mediaPlayer: MediaPlayer? = null
    private var appContext: Context? = null

    private val _state = MutableStateFlow(MusicPlayerState())
    val state: StateFlow<MusicPlayerState> = _state.asStateFlow()

    fun playTrack(context: Context, index: Int) {
        if (APP_MUSIC_TRACKS.isEmpty()) return
        val safeIndex = ((index % APP_MUSIC_TRACKS.size) + APP_MUSIC_TRACKS.size) % APP_MUSIC_TRACKS.size
        val track = APP_MUSIC_TRACKS[safeIndex]
        val ctx = context.applicationContext
        appContext = ctx

        releasePlayerOnly()

        try {
            val afd = ctx.resources.openRawResourceFd(track.resId)
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                afd.close()
                prepare()
                setOnCompletionListener {
                    appContext?.let { playNext(it) }
                }
                setOnErrorListener { _, _, _ ->
                    _state.update {
                        it.copy(
                            isPlaying = false,
                            errorMessage = "Could not play ${track.title}.",
                        )
                    }
                    true
                }
                start()
            }
            mediaPlayer = mp
            _state.value = MusicPlayerState(
                currentTrackIndex = safeIndex,
                isPlaying = true,
                positionMs = 0,
                durationMs = mp.duration.coerceAtLeast(0),
                errorMessage = null,
            )
        } catch (_: Exception) {
            releasePlayerOnly()
            _state.value = MusicPlayerState(
                currentTrackIndex = safeIndex,
                isPlaying = false,
                positionMs = 0,
                durationMs = 0,
                errorMessage = "Unable to play ${track.title}. Try another track.",
            )
        }
    }

    fun togglePlayPause(context: Context) {
        val current = _state.value
        val mp = mediaPlayer
        if (mp == null || current.currentTrackIndex == null) {
            playTrack(context, 0)
            return
        }
        try {
            if (mp.isPlaying) {
                mp.pause()
                _state.update {
                    it.copy(
                        isPlaying = false,
                        positionMs = mp.currentPosition.coerceAtLeast(0),
                        errorMessage = null,
                    )
                }
            } else {
                mp.start()
                _state.update {
                    it.copy(
                        isPlaying = true,
                        durationMs = mp.duration.coerceAtLeast(0),
                        errorMessage = null,
                    )
                }
            }
        } catch (_: Exception) {
            playTrack(context, current.currentTrackIndex)
        }
    }

    fun playNext(context: Context) {
        val nextIndex = (_state.value.currentTrackIndex ?: -1) + 1
        playTrack(context, nextIndex)
    }

    fun playPrevious(context: Context) {
        val mp = mediaPlayer
        val currentIdx = _state.value.currentTrackIndex ?: 0
        val pos = try {
            mp?.currentPosition ?: 0
        } catch (_: Exception) {
            0
        }
        if (mp != null && pos > 3000) {
            seekTo(0)
            if (!_state.value.isPlaying) {
                togglePlayPause(context)
            }
        } else {
            playTrack(context, currentIdx - 1)
        }
    }

    fun seekTo(positionMs: Int) {
        val mp = mediaPlayer ?: return
        try {
            val dur = mp.duration.coerceAtLeast(0)
            val target = positionMs.coerceIn(0, dur)
            mp.seekTo(target)
            _state.update { it.copy(positionMs = target, durationMs = dur) }
        } catch (_: Exception) {
            // Ignore transient seek failures
        }
    }

    fun updateProgress() {
        val mp = mediaPlayer ?: return
        try {
            val dur = mp.duration.coerceAtLeast(0)
            val pos = mp.currentPosition.coerceIn(0, dur.coerceAtLeast(0))
            val playing = mp.isPlaying
            _state.update {
                if (it.positionMs == pos && it.durationMs == dur && it.isPlaying == playing) it
                else it.copy(positionMs = pos, durationMs = dur, isPlaying = playing)
            }
        } catch (_: Exception) {
            // Ignore if player was released concurrently
        }
    }

    fun stop() {
        releasePlayerOnly()
        _state.value = MusicPlayerState()
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    private fun releasePlayerOnly() {
        val mp = mediaPlayer
        mediaPlayer = null
        if (mp != null) {
            try {
                if (mp.isPlaying) mp.stop()
            } catch (_: Exception) {
            }
            try {
                mp.release()
            } catch (_: Exception) {
            }
        }
    }
}

fun formatTrackTime(ms: Int): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    val min = totalSec / 60
    val sec = totalSec % 60
    return "$min:${sec.toString().padStart(2, '0')}"
}
