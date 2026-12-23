package com.example.core

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileInputStream
import java.io.IOException
import java.util.concurrent.TimeUnit

enum class AmbientPlaybackStatus {
    IDLE,
    LOADING,
    PLAYING,
    ERROR,
}

data class AmbientPlaybackState(
    val status: AmbientPlaybackStatus = AmbientPlaybackStatus.IDLE,
    val soundLabel: String = AmbientSound.RAIN_ON_LEAVES.label,
    val isPreview: Boolean = false,
    val errorMessage: String? = null,
)

/**
 * 10 curated, real, openly-licensed Wikimedia Commons focus soundscapes & calm music.
 * Uses Wikimedia's official MP3 transcodes (audio/mpeg) so every Android device decodes them reliably
 * without Ogg/FLAC MediaPlayer prepare failures (status=0x1).
 */
enum class AmbientSound(
    val id: String,
    val label: String,
    val subtitle: String,
    val category: String,
    val audioUrl: String,
    val licenseNote: String,
) {
    RAIN_ON_LEAVES(
        id = "rain_on_leaves",
        label = "Rain on Leaves",
        subtitle = "Soft raindrops falling in a garden",
        category = "Rain",
        audioUrl = "https://upload.wikimedia.org/wikipedia/commons/transcoded/5/55/Garden_rainfall.ogg/Garden_rainfall.ogg.mp3",
        licenseNote = "FAL",
    ),
    RAIN_ON_WINDOW(
        id = "rain_on_window",
        label = "Rain on Window",
        subtitle = "Steady rain tapping against glass",
        category = "Rain",
        audioUrl = "https://upload.wikimedia.org/wikipedia/commons/transcoded/4/41/Rain_against_the_window.ogg/Rain_against_the_window.ogg.mp3",
        licenseNote = "Public Domain",
    ),
    RAIN_AND_THUNDER(
        id = "rain_and_thunder",
        label = "Rain & Thunder",
        subtitle = "Cozy rainfall with distant thunder",
        category = "Rain",
        audioUrl = "https://upload.wikimedia.org/wikipedia/commons/transcoded/4/42/Rain_and_thunder.ogg/Rain_and_thunder.ogg.mp3",
        licenseNote = "Public Domain",
    ),
    FOREST_RIVER(
        id = "forest_river",
        label = "Forest River",
        subtitle = "Shallow brook over smooth stones",
        category = "Water",
        audioUrl = "https://upload.wikimedia.org/wikipedia/commons/transcoded/2/21/Shallow_small_river_with_stony_riverbed.ogg/Shallow_small_river_with_stony_riverbed.ogg.mp3",
        licenseNote = "Public Domain",
    ),
    OCEAN_WAVES(
        id = "ocean_waves",
        label = "Ocean Waves",
        subtitle = "Rolling shoreline waves",
        category = "Water",
        audioUrl = "https://upload.wikimedia.org/wikipedia/commons/transcoded/f/f1/Oceanwavescrushing.ogg/Oceanwavescrushing.ogg.mp3",
        licenseNote = "CC BY 3.0",
    ),
    CAMPFIRE(
        id = "campfire",
        label = "Campfire",
        subtitle = "Warm crackling wood embers",
        category = "Cozy",
        audioUrl = "https://upload.wikimedia.org/wikipedia/commons/transcoded/b/b1/Campfire_sound_ambience.ogg/Campfire_sound_ambience.ogg.mp3",
        licenseNote = "CC BY 3.0",
    ),
    FOREST_BIRDS(
        id = "forest_birds",
        label = "Forest Birds",
        subtitle = "Calm morning birdsong in the woods",
        category = "Nature",
        audioUrl = "https://upload.wikimedia.org/wikipedia/commons/transcoded/3/38/Birds_forest.ogg/Birds_forest.ogg.mp3",
        licenseNote = "Public Domain",
    ),
    TREES_IN_WIND(
        id = "trees_in_wind",
        label = "Trees in Wind",
        subtitle = "Gentle breeze rustling tall trees",
        category = "Nature",
        audioUrl = "https://upload.wikimedia.org/wikipedia/commons/transcoded/e/eb/Daniel_Birch_-_03_-_Trees_In_The_Wind.ogg/Daniel_Birch_-_03_-_Trees_In_The_Wind.ogg.mp3",
        licenseNote = "CC BY 4.0",
    ),
    NIGHT_CRICKETS(
        id = "night_crickets",
        label = "Night Crickets",
        subtitle = "Peaceful pine forest at night",
        category = "Nature",
        audioUrl = "https://upload.wikimedia.org/wikipedia/commons/transcoded/7/71/Audio_H%C3%B6rbild_Grillenzirpen_-_nachts_um_3_im_F%C3%B6hrenwald_M%C3%B6dling.ogg/Audio_H%C3%B6rbild_Grillenzirpen_-_nachts_um_3_im_F%C3%B6hrenwald_M%C3%B6dling.ogg.mp3",
        licenseNote = "CC BY-SA 4.0",
    ),
    CALM_PIANO(
        id = "calm_piano",
        label = "Calm Piano",
        subtitle = "Erik Satie - Gymnopedie No. 1",
        category = "Music",
        audioUrl = "https://upload.wikimedia.org/wikipedia/commons/transcoded/b/b7/Gymnopedie_No._1..ogg/Gymnopedie_No._1..ogg.mp3",
        licenseNote = "CC0",
    );

    companion object {
        fun fromLabel(label: String): AmbientSound {
            entries.firstOrNull { it.label.equals(label, ignoreCase = true) || it.id == label }?.let { return it }
            return when (label) {
                "Rainy Cafe" -> RAIN_ON_LEAVES
                "Lavender Breeze" -> TREES_IN_WIND
                "Quiet Library" -> FOREST_RIVER
                "Soft Lo-fi" -> CALM_PIANO
                else -> RAIN_ON_LEAVES
            }
        }
    }
}

object AmbientSoundCache {
    private const val USER_AGENT = "MomoFocusApp/1.0 (https://github.com/momo-focus-app; support@momofocus.app)"
    private const val MIN_VALID_BYTES = 4096L

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    fun cacheFileFor(context: Context, sound: AmbientSound): File {
        // Dedicated MP3 cache folder so stale Ogg/FLAC files are never reused.
        val dir = File(context.applicationContext.cacheDir, "ambient_sounds_mp3")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "${sound.id}.mp3")
    }

    fun isValidMp3Header(header: ByteArray, length: Int): Boolean {
        if (length < 3) return false
        // ID3v2 tag header
        if (header[0] == 'I'.code.toByte() && header[1] == 'D'.code.toByte() && header[2] == '3'.code.toByte()) {
            return true
        }
        // Raw MPEG audio frame sync (11 set bits: 0xFF followed by 0xE0 mask)
        val b0 = header[0].toInt() and 0xFF
        val b1 = header[1].toInt() and 0xFF
        return b0 == 0xFF && (b1 and 0xE0) == 0xE0
    }

    fun isCached(context: Context, sound: AmbientSound): Boolean {
        val file = cacheFileFor(context, sound)
        if (!file.exists() || file.length() < MIN_VALID_BYTES) return false
        return try {
            FileInputStream(file).use { fis ->
                val header = ByteArray(4)
                val read = fis.read(header)
                isValidMp3Header(header, read)
            }
        } catch (_: Exception) {
            false
        }
    }

    fun clearCorruptFile(context: Context, sound: AmbientSound) {
        try {
            val file = cacheFileFor(context, sound)
            if (file.exists()) file.delete()
        } catch (_: Exception) {
        }
    }

    suspend fun fetchOrGetCached(context: Context, sound: AmbientSound): File = withContext(Dispatchers.IO) {
        val target = cacheFileFor(context, sound)
        if (isCached(context, sound)) {
            return@withContext target
        } else if (target.exists()) {
            target.delete()
        }

        val temp = File(target.parentFile, "${sound.id}.mp3.part")
        if (temp.exists()) temp.delete()

        val request = Request.Builder()
            .url(sound.audioUrl)
            .header("User-Agent", USER_AGENT)
            .header("Accept", "audio/mpeg, audio/*;q=0.9")
            .build()

        httpClient.newCall(request).execute().use { response ->
            if (response.code == 429) {
                throw IOException("Audio server is busy right now. Please wait a few seconds and tap Play again.")
            }
            if (!response.isSuccessful) {
                throw IOException("Couldn't download ${sound.label} (HTTP ${response.code}).")
            }
            val body = response.body ?: throw IOException("Empty audio response for ${sound.label}.")
            body.byteStream().use { input ->
                temp.outputStream().use { output ->
                    input.copyTo(output, bufferSize = 16 * 1024)
                }
            }
        }

        if (temp.length() < MIN_VALID_BYTES) {
            temp.delete()
            throw IOException("Downloaded audio for ${sound.label} was incomplete. Please try again.")
        }

        val headerOk = FileInputStream(temp).use { fis ->
            val header = ByteArray(4)
            isValidMp3Header(header, fis.read(header))
        }
        if (!headerOk) {
            temp.delete()
            throw IOException("Received unsupported audio format for ${sound.label}.")
        }

        if (!temp.renameTo(target)) {
            temp.copyTo(target, overwrite = true)
            temp.delete()
        }
        target
    }
}

/**
 * Loops real recorded ambient MP3 soundscapes using MediaPlayer.prepareAsync() with FileDescriptor.
 */
class AmbientSoundPlayer(private val appContext: Context? = null) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var loadJob: Job? = null
    private var mediaPlayer: MediaPlayer? = null
    private var currentFis: FileInputStream? = null

    @Volatile
    private var currentVolume: Float = 0.6f

    @Volatile
    private var currentSound: AmbientSound = AmbientSound.RAIN_ON_LEAVES

    @Volatile
    private var activeIsPreview: Boolean = false

    @Volatile
    private var playbackToken: Long = 0L

    fun setVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        currentVolume = clamped
        try {
            mediaPlayer?.setVolume(clamped, clamped)
        } catch (_: Exception) {
        }
    }

    fun setSound(sound: AmbientSound) {
        currentSound = sound
    }

    fun start(sound: AmbientSound, volume: Float, isPreview: Boolean = false) {
        val context = appContext ?: return
        val clampedVol = volume.coerceIn(0f, 1f)
        val sameRunning = mediaPlayer != null && currentSound == sound && activeIsPreview == isPreview &&
            _playbackState.value.status == AmbientPlaybackStatus.PLAYING
        currentSound = sound
        currentVolume = clampedVol
        activeIsPreview = isPreview

        if (sameRunning) {
            setVolume(clampedVol)
            return
        }

        stopPlayerOnly()
        loadJob?.cancel()
        val token = ++playbackToken

        _playbackState.value = AmbientPlaybackState(
            status = AmbientPlaybackStatus.LOADING,
            soundLabel = sound.label,
            isPreview = isPreview,
        )

        loadJob = scope.launch {
            try {
                val file = AmbientSoundCache.fetchOrGetCached(context, sound)
                if (token != playbackToken) return@launch

                val fis = FileInputStream(file)
                currentFis = fis
                val player = MediaPlayer()
                mediaPlayer = player

                player.apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    setDataSource(fis.fd)
                    isLooping = true
                    setVolume(currentVolume, currentVolume)
                    setOnPreparedListener { mp ->
                        if (token != playbackToken) return@setOnPreparedListener
                        try {
                            mp.start()
                            _playbackState.value = AmbientPlaybackState(
                                status = AmbientPlaybackStatus.PLAYING,
                                soundLabel = sound.label,
                                isPreview = isPreview,
                            )
                        } catch (e: Exception) {
                            _playbackState.value = AmbientPlaybackState(
                                status = AmbientPlaybackStatus.ERROR,
                                soundLabel = sound.label,
                                isPreview = isPreview,
                                errorMessage = "Couldn't start ${sound.label}.",
                            )
                        }
                    }
                    setOnErrorListener { _, what, extra ->
                        if (token != playbackToken) return@setOnErrorListener true
                        // Clear corrupt cache file so next tap re-fetches cleanly
                        AmbientSoundCache.clearCorruptFile(context, sound)
                        stopPlayerOnly()
                        _playbackState.value = AmbientPlaybackState(
                            status = AmbientPlaybackStatus.ERROR,
                            soundLabel = sound.label,
                            isPreview = isPreview,
                            errorMessage = "Couldn't play ${sound.label} (code $what/$extra). Tap Play to retry.",
                        )
                        true
                    }
                    prepareAsync()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (token != playbackToken) return@launch
                stopPlayerOnly()
                _playbackState.value = AmbientPlaybackState(
                    status = AmbientPlaybackStatus.ERROR,
                    soundLabel = sound.label,
                    isPreview = isPreview,
                    errorMessage = e.localizedMessage ?: "Couldn't load ${sound.label}. Check connection.",
                )
            }
        }
    }

    private fun stopPlayerOnly() {
        val player = mediaPlayer
        mediaPlayer = null
        if (player != null) {
            try {
                player.setOnPreparedListener(null)
                player.setOnErrorListener(null)
                if (player.isPlaying) player.stop()
            } catch (_: Exception) {
            }
            try {
                player.release()
            } catch (_: Exception) {
            }
        }
        val fis = currentFis
        currentFis = null
        if (fis != null) {
            try {
                fis.close()
            } catch (_: Exception) {
            }
        }
    }

    fun stop() {
        playbackToken++
        loadJob?.cancel()
        loadJob = null
        stopPlayerOnly()
        _playbackState.value = AmbientPlaybackState(
            status = AmbientPlaybackStatus.IDLE,
            soundLabel = currentSound.label,
            isPreview = false,
        )
    }

    companion object {
        private val _playbackState = MutableStateFlow(AmbientPlaybackState())
        val playbackState: StateFlow<AmbientPlaybackState> = _playbackState.asStateFlow()
    }
}
