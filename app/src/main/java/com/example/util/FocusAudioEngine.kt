package com.example.util

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.net.Uri
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

enum class AmbientSoundscape(val title: String, val subtitle: String, val code: String) {
    NONE("Silent Ops", "No ambient layer", "MUTE"),
    ALPHA_DRONE("40Hz Alpha Drone", "Deep focus harmonic waves", "ALPHA"),
    TANPURA_MANDALA("Mandala Tanpura", "Sacred Sa-Pa-Sa meditation drone", "OM-SA"),
    TACTICAL_RAIN("Midnight Rain", "Soft filtered rain noise", "RAIN"),
    SPACE_CABIN("Orbital Cabin", "Deep cosmic low-pass hum", "ORBIT")
}

data class FocusTrack(
    val id: String,
    val title: String,
    val artist: String,
    val localUri: String? = null
)

data class FocusAudioState(
    val activeSoundscape: AmbientSoundscape = AmbientSoundscape.NONE,
    val isAmbientPlaying: Boolean = false,
    val ambientVolume: Float = 0.45f,
    val playlist: List<FocusTrack> = listOf(
        FocusTrack(
            id = "kahe_mose",
            title = "Kahe Mose",
            artist = "Garvit & Priyansh",
            localUri = null
        )
    ),
    val currentTrackId: String? = "kahe_mose",
    val isTrackPlaying: Boolean = false,
    val trackError: String? = null
)

/**
 * 100% offline Focus Audio Engine:
 * - Synthesizes real ambient soundscapes via AudioTrack PCM (no network or files needed)
 * - Plays user-selected local audio files (MP3/M4A/WAV) via MediaPlayer
 */
object FocusAudioEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var ambientJob: Job? = null
    private var audioTrack: AudioTrack? = null
    private var mediaPlayer: MediaPlayer? = null

    private val _state = MutableStateFlow(FocusAudioState())
    val state: StateFlow<FocusAudioState> = _state.asStateFlow()

    fun selectSoundscape(soundscape: AmbientSoundscape) {
        if (soundscape == AmbientSoundscape.NONE) {
            stopAmbient()
            _state.value = _state.value.copy(activeSoundscape = AmbientSoundscape.NONE, isAmbientPlaying = false)
            return
        }
        if (_state.value.activeSoundscape == soundscape && _state.value.isAmbientPlaying) {
            stopAmbient()
            _state.value = _state.value.copy(isAmbientPlaying = false)
            return
        }
        startAmbient(soundscape)
    }

    fun setAmbientVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        _state.value = _state.value.copy(ambientVolume = clamped)
        try {
            audioTrack?.setVolume(clamped)
        } catch (_: Throwable) {
        }
    }

    private fun startAmbient(soundscape: AmbientSoundscape) {
        stopAmbient()
        _state.value = _state.value.copy(activeSoundscape = soundscape, isAmbientPlaying = true)

        ambientJob = scope.launch {
            val sampleRate = 22050
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)

            val track = try {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            } catch (_: Throwable) {
                return@launch
            }

            audioTrack = track
            try {
                track.setVolume(_state.value.ambientVolume)
                track.play()
            } catch (_: Throwable) {
                return@launch
            }

            val chunkSize = 1024
            val buffer = ShortArray(chunkSize)
            var sampleIdx = 0L
            var b0 = 0.0
            var b1 = 0.0
            var b2 = 0.0
            var lp = 0.0

            while (isActive) {
                val vol = _state.value.ambientVolume
                for (i in 0 until chunkSize) {
                    val t = sampleIdx.toDouble() / sampleRate.toDouble()
                    val sample = when (soundscape) {
                        AmbientSoundscape.ALPHA_DRONE -> {
                            val w1 = sin(2.0 * PI * 140.0 * t)
                            val w2 = sin(2.0 * PI * 180.0 * t) * 0.45
                            val sub = sin(2.0 * PI * 70.0 * t) * 0.35
                            val breath = 0.72 + 0.28 * sin(2.0 * PI * 0.12 * t)
                            (w1 * 0.42 + w2 + sub) * 0.32 * breath
                        }
                        AmbientSoundscape.TANPURA_MANDALA -> {
                            // Classic Sa (130.8Hz C3), Pa (196Hz G3), Sa (261.6Hz C4) gentle shimmer
                            val saLow = sin(2.0 * PI * 130.81 * t) * 0.42
                            val pa = sin(2.0 * PI * 196.00 * t) * (0.24 + 0.10 * sin(2.0 * PI * 0.18 * t))
                            val saHigh = sin(2.0 * PI * 261.63 * t) * (0.22 + 0.08 * sin(2.0 * PI * 0.11 * t))
                            val fifth = sin(2.0 * PI * 392.00 * t) * (0.09 + 0.05 * sin(2.0 * PI * 0.25 * t))
                            (saLow + pa + saHigh + fifth) * 0.42
                        }
                        AmbientSoundscape.TACTICAL_RAIN -> {
                            // Soft pink-ish filtered rain noise
                            val white = Random.nextDouble(-1.0, 1.0)
                            b0 = 0.997 * b0 + white * 0.029
                            b1 = 0.985 * b1 + white * 0.032
                            b2 = 0.950 * b2 + white * 0.048
                            val pink = (b0 + b1 + b2 + white * 0.12) * 0.55
                            lp = lp * 0.85 + pink * 0.15
                            lp * 1.4
                        }
                        AmbientSoundscape.SPACE_CABIN -> {
                            // Warm deep rumble + subtle harmonic hum
                            val white = Random.nextDouble(-1.0, 1.0)
                            lp = lp * 0.96 + white * 0.04
                            val hum = sin(2.0 * PI * 64.0 * t) * 0.25 + sin(2.0 * PI * 96.0 * t) * 0.10
                            (lp * 0.85 + hum) * 0.48
                        }
                        AmbientSoundscape.NONE -> 0.0
                    }
                    val scaled = (sample * vol * 18000.0).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    buffer[i] = scaled.toShort()
                    sampleIdx++
                }
                try {
                    track.write(buffer, 0, chunkSize)
                } catch (_: Throwable) {
                    break
                }
            }

            try {
                track.stop()
                track.release()
            } catch (_: Throwable) {
            }
            if (audioTrack === track) audioTrack = null
        }
    }

    fun stopAmbient() {
        ambientJob?.cancel()
        ambientJob = null
        try {
            audioTrack?.stop()
            audioTrack?.release()
        } catch (_: Throwable) {
        }
        audioTrack = null
    }

    fun addOrLinkLocalTrack(trackId: String?, title: String, artist: String, uri: Uri) {
        val list = _state.value.playlist.toMutableList()
        if (trackId != null) {
            val idx = list.indexOfFirst { it.id == trackId }
            if (idx >= 0) {
                list[idx] = list[idx].copy(localUri = uri.toString())
                _state.value = _state.value.copy(playlist = list, currentTrackId = trackId, trackError = null)
                return
            }
        }
        val newTrack = FocusTrack(
            id = "local_${System.currentTimeMillis()}",
            title = title.ifBlank { "Focus Track" },
            artist = artist.ifBlank { "Local Audio" },
            localUri = uri.toString()
        )
        list.add(newTrack)
        _state.value = _state.value.copy(playlist = list, currentTrackId = newTrack.id, trackError = null)
    }

    fun addSongEntry(title: String, artist: String) {
        if (title.isBlank()) return
        val newTrack = FocusTrack(
            id = "song_${System.currentTimeMillis()}",
            title = title.trim(),
            artist = artist.trim().ifBlank { "Unknown Artist" },
            localUri = null
        )
        _state.value = _state.value.copy(playlist = _state.value.playlist + newTrack, currentTrackId = newTrack.id)
    }

    fun toggleTrackPlayback(context: Context, track: FocusTrack) {
        val current = _state.value
        if (current.currentTrackId == track.id && current.isTrackPlaying) {
            try {
                mediaPlayer?.pause()
            } catch (_: Throwable) {
            }
            _state.value = current.copy(isTrackPlaying = false)
            return
        }

        val uriStr = track.localUri
        if (uriStr.isNullOrBlank()) {
            _state.value = current.copy(
                currentTrackId = track.id,
                isTrackPlaying = false,
                trackError = "Attach an offline MP3/audio file for \"${track.title}\" or open externally."
            )
            return
        }

        stopTrack()
        try {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(context, Uri.parse(uriStr))
                isLooping = true
                prepare()
                start()
            }
            mediaPlayer = mp
            _state.value = _state.value.copy(currentTrackId = track.id, isTrackPlaying = true, trackError = null)
        } catch (e: Exception) {
            _state.value = _state.value.copy(
                currentTrackId = track.id,
                isTrackPlaying = false,
                trackError = "Unable to play local file: ${e.localizedMessage ?: "Unsupported format"}"
            )
        }
    }

    fun removeTrack(trackId: String) {
        if (_state.value.currentTrackId == trackId) stopTrack()
        _state.value = _state.value.copy(
            playlist = _state.value.playlist.filterNot { it.id == trackId },
            currentTrackId = _state.value.currentTrackId?.takeIf { it != trackId }
        )
    }

    fun clearError() {
        _state.value = _state.value.copy(trackError = null)
    }

    fun stopTrack() {
        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        } catch (_: Throwable) {
        }
        mediaPlayer = null
        _state.value = _state.value.copy(isTrackPlaying = false)
    }
}
