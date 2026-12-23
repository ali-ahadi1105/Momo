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
import java.io.FileInputStream
import java.util.concurrent.ConcurrentHashMap

data class SoundRecipe(
    val id: String,
    val name: String,
    val layers: Map<String, Float>,
    val isBuiltIn: Boolean = false,
) {
    fun layerSummary(): String = layers.entries.joinToString(" + ") { (id, vol) ->
        "${AmbientSound.fromLabel(id).label} ${(vol * 100).toInt()}%"
    }

    companion object {
        const val MAX_LAYERS = 3

        val builtInPresets: List<SoundRecipe> = listOf(
            SoundRecipe(
                id = "preset_rainy_reading",
                name = "Rainy Reading",
                layers = mapOf(
                    AmbientSound.RAIN_ON_LEAVES.id to 0.70f,
                    AmbientSound.RAIN_AND_THUNDER.id to 0.28f,
                    AmbientSound.CALM_PIANO.id to 0.42f,
                ),
                isBuiltIn = true,
            ),
            SoundRecipe(
                id = "preset_cozy_cabin",
                name = "Cozy Cabin",
                layers = mapOf(
                    AmbientSound.RAIN_ON_WINDOW.id to 0.58f,
                    AmbientSound.CAMPFIRE.id to 0.65f,
                ),
                isBuiltIn = true,
            ),
            SoundRecipe(
                id = "preset_morning_stream",
                name = "Morning Stream",
                layers = mapOf(
                    AmbientSound.FOREST_RIVER.id to 0.62f,
                    AmbientSound.FOREST_BIRDS.id to 0.45f,
                    AmbientSound.TREES_IN_WIND.id to 0.30f,
                ),
                isBuiltIn = true,
            ),
        )

        fun serializeCustomRecipes(recipes: List<SoundRecipe>): String =
            recipes.filter { !it.isBuiltIn }.joinToString(";;") { r ->
                val cleanName = r.name.replace("||", " ").replace(";;", " ").trim().take(32)
                "$cleanName||${MomoPreferences.serializeMixerLayers(r.layers)}"
            }

        fun parseCustomRecipes(raw: String): List<SoundRecipe> {
            if (raw.isBlank()) return emptyList()
            return raw.split(";;").mapIndexedNotNull { idx, entry ->
                val segs = entry.split("||")
                if (segs.size != 2) return@mapIndexedNotNull null
                val name = segs[0].trim()
                val layers = MomoPreferences.parseMixerLayers(segs[1])
                if (name.isEmpty() || layers.isEmpty()) null
                else SoundRecipe(
                    id = "custom_$idx",
                    name = name,
                    layers = layers,
                    isBuiltIn = false,
                )
            }
        }
    }
}

data class MixerState(
    val isPlaying: Boolean = false,
    val loadingIds: Set<String> = emptySet(),
    val errorMessage: String? = null,
)

/**
 * Plays up to 3 concurrent looping MP3 ambient soundscape layers with independent volume sliders.
 */
class AmbientSoundMixer(private val appContext: Context? = null) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private class LayerHandle(
        val sound: AmbientSound,
        var player: MediaPlayer? = null,
        var fis: FileInputStream? = null,
        var loadJob: Job? = null,
        @Volatile var volume: Float = 0.6f,
        @Volatile var token: Long = 0L,
    )

    private val handles = ConcurrentHashMap<String, LayerHandle>()

    fun applyMix(layers: Map<String, Float>, masterVolume: Float, enabled: Boolean) {
        val context = appContext ?: return
        if (!enabled || layers.isEmpty()) {
            stopAll()
            return
        }
        val capped = layers.entries.take(SoundRecipe.MAX_LAYERS).associate { (id, vol) ->
            AmbientSound.fromLabel(id).id to (vol.coerceIn(0f, 1f) * masterVolume.coerceIn(0f, 1f))
        }

        // Remove deselected layers
        val toRemove = handles.keys.filter { it !in capped.keys }
        toRemove.forEach { id -> stopLayer(id) }

        capped.forEach { (id, effectiveVol) ->
            val existing = handles[id]
            if (existing != null) {
                existing.volume = effectiveVol
                try {
                    existing.player?.setVolume(effectiveVol, effectiveVol)
                } catch (_: Exception) {
                }
            } else {
                startLayer(context, AmbientSound.fromLabel(id), effectiveVol)
            }
        }
    }

    private fun startLayer(context: Context, sound: AmbientSound, effectiveVol: Float) {
        val handle = LayerHandle(sound = sound, volume = effectiveVol)
        val token = System.nanoTime()
        handle.token = token
        handles[sound.id] = handle

        _mixerState.value = _mixerState.value.copy(
            loadingIds = _mixerState.value.loadingIds + sound.id,
            errorMessage = null,
        )

        handle.loadJob = scope.launch {
            try {
                val file = AmbientSoundCache.fetchOrGetCached(context, sound)
                if (handle.token != token) return@launch

                val fis = FileInputStream(file)
                handle.fis = fis
                val player = MediaPlayer()
                handle.player = player
                player.apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    setDataSource(fis.fd)
                    isLooping = true
                    setVolume(handle.volume, handle.volume)
                    setOnPreparedListener { mp ->
                        if (handle.token != token) return@setOnPreparedListener
                        try {
                            mp.start()
                            _mixerState.value = _mixerState.value.copy(
                                isPlaying = true,
                                loadingIds = _mixerState.value.loadingIds - sound.id,
                            )
                        } catch (_: Exception) {
                            stopLayer(sound.id)
                        }
                    }
                    setOnErrorListener { _, _, _ ->
                        if (handle.token != token) return@setOnErrorListener true
                        AmbientSoundCache.clearCorruptFile(context, sound)
                        stopLayer(sound.id)
                        _mixerState.value = _mixerState.value.copy(
                            loadingIds = _mixerState.value.loadingIds - sound.id,
                            errorMessage = "Couldn't mix ${sound.label}. Tap to retry.",
                        )
                        true
                    }
                    prepareAsync()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (handle.token != token) return@launch
                stopLayer(sound.id)
                _mixerState.value = _mixerState.value.copy(
                    loadingIds = _mixerState.value.loadingIds - sound.id,
                    errorMessage = e.localizedMessage ?: "Couldn't load ${sound.label}.",
                )
            }
        }
    }

    private fun stopLayer(id: String) {
        val handle = handles.remove(id) ?: return
        handle.token = -1L
        handle.loadJob?.cancel()
        handle.player?.let { mp ->
            try {
                mp.setOnPreparedListener(null)
                mp.setOnErrorListener(null)
                if (mp.isPlaying) mp.stop()
            } catch (_: Exception) {
            }
            try {
                mp.release()
            } catch (_: Exception) {
            }
        }
        handle.fis?.let { fis ->
            try {
                fis.close()
            } catch (_: Exception) {
            }
        }
        _mixerState.value = _mixerState.value.copy(
            isPlaying = handles.isNotEmpty(),
            loadingIds = _mixerState.value.loadingIds - id,
        )
    }

    fun stopAll() {
        val ids = handles.keys.toList()
        ids.forEach { stopLayer(it) }
        _mixerState.value = MixerState()
    }

    companion object {
        private val _mixerState = MutableStateFlow(MixerState())
        val mixerState: StateFlow<MixerState> = _mixerState.asStateFlow()
    }
}
