package com.example.core

import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.ServiceCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ServiceTimerSnapshot(
    val remainingSeconds: Int = 25 * 60,
    val totalSeconds: Int = 25 * 60,
    val isRunning: Boolean = false,
    val isActive: Boolean = false,
    val taskTitle: String = "Draft your next calm sprint",
    val completedEventId: Long = 0L,
    val completedFull: Boolean = false,
)

/**
 * Foreground Service keeping the Focus Timer countdown and optional ambient sound running accurately in the background.
 */
class FocusTimerService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var tickJob: Job? = null
    private val soundPlayer by lazy { AmbientSoundPlayer(applicationContext) }
    private val soundMixer by lazy { AmbientSoundMixer(applicationContext) }
    private var ambientEnabled = false
    private var ambientSound = AmbientSound.RAIN_ON_LEAVES
    private var ambientVolume = 0.5f
    private var mixerLayersRaw = ""

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val totalSecs = intent.getIntExtra(EXTRA_TOTAL_SECONDS, 25 * 60).coerceAtLeast(1)
                val remainingSecs = intent.getIntExtra(EXTRA_REMAINING_SECONDS, totalSecs).coerceIn(1, totalSecs)
                val taskTitle = intent.getStringExtra(EXTRA_TASK_TITLE).orEmpty().ifBlank { "Focus session" }
                ambientEnabled = intent.getBooleanExtra(EXTRA_AMBIENT_ENABLED, false)
                ambientSound = AmbientSound.fromLabel(intent.getStringExtra(EXTRA_AMBIENT_SOUND).orEmpty())
                ambientVolume = intent.getFloatExtra(EXTRA_AMBIENT_VOLUME, 0.5f).coerceIn(0f, 1f)
                mixerLayersRaw = intent.getStringExtra(EXTRA_MIXER_LAYERS).orEmpty()

                _timerSnapshot.value = _timerSnapshot.value.copy(
                    totalSeconds = totalSecs,
                    remainingSeconds = remainingSecs,
                    isRunning = true,
                    isActive = true,
                    taskTitle = taskTitle,
                )
                promoteForeground()
                applyActiveAudio()
                startCountdownLoop()
            }

            ACTION_PAUSE -> {
                tickJob?.cancel()
                soundPlayer.stop()
                soundMixer.stopAll()
                _timerSnapshot.value = _timerSnapshot.value.copy(isRunning = false)
                updateNotification()
            }

            ACTION_RESUME -> {
                val current = _timerSnapshot.value
                if (current.isActive && current.remainingSeconds > 0) {
                    _timerSnapshot.value = current.copy(isRunning = true)
                    promoteForeground()
                    applyActiveAudio()
                    startCountdownLoop()
                }
            }

            ACTION_UPDATE_AUDIO -> {
                ambientEnabled = intent.getBooleanExtra(EXTRA_AMBIENT_ENABLED, ambientEnabled)
                ambientSound = AmbientSound.fromLabel(intent.getStringExtra(EXTRA_AMBIENT_SOUND).orEmpty())
                ambientVolume = intent.getFloatExtra(EXTRA_AMBIENT_VOLUME, ambientVolume).coerceIn(0f, 1f)
                if (intent.hasExtra(EXTRA_MIXER_LAYERS)) {
                    mixerLayersRaw = intent.getStringExtra(EXTRA_MIXER_LAYERS).orEmpty()
                }
                if (_timerSnapshot.value.isRunning && ambientEnabled) {
                    applyActiveAudio()
                } else {
                    soundPlayer.stop()
                    soundMixer.stopAll()
                }
            }

            ACTION_STOP -> {
                tickJob?.cancel()
                soundPlayer.stop()
                soundMixer.stopAll()
                _timerSnapshot.value = _timerSnapshot.value.copy(
                    isRunning = false,
                    isActive = false,
                )
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    private fun applyActiveAudio() {
        if (!ambientEnabled) {
            soundPlayer.stop()
            soundMixer.stopAll()
            return
        }
        val parsed = MomoPreferences.parseMixerLayers(mixerLayersRaw)
        if (parsed.size > 1) {
            soundPlayer.stop()
            soundMixer.applyMix(parsed, ambientVolume, enabled = true)
        } else {
            soundMixer.stopAll()
            val singleSound = parsed.keys.firstOrNull()?.let { AmbientSound.fromLabel(it) } ?: ambientSound
            val singleVol = parsed.values.firstOrNull()?.let { it * ambientVolume } ?: ambientVolume
            soundPlayer.start(singleSound, singleVol)
        }
    }

    private fun startCountdownLoop() {
        tickJob?.cancel()
        tickJob = serviceScope.launch {
            while (_timerSnapshot.value.isRunning && _timerSnapshot.value.remainingSeconds > 0) {
                delay(1000L)
                val next = (_timerSnapshot.value.remainingSeconds - 1).coerceAtLeast(0)
                _timerSnapshot.value = _timerSnapshot.value.copy(remainingSeconds = next)
                updateNotification()
            }
            if (_timerSnapshot.value.isRunning && _timerSnapshot.value.remainingSeconds == 0) {
                val finished = _timerSnapshot.value
                soundPlayer.stop()
                soundMixer.stopAll()
                val xp = maxOf(10, finished.totalSeconds / 60)
                MomoNotificationHelper.postTimerCompleteNotification(
                    context = applicationContext,
                    taskTitle = finished.taskTitle,
                    xpEarned = xp,
                )
                _timerSnapshot.value = finished.copy(
                    isRunning = false,
                    isActive = false,
                    remainingSeconds = finished.totalSeconds,
                    completedEventId = System.nanoTime(),
                    completedFull = true,
                )
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
    }

    private fun promoteForeground() {
        val snap = _timerSnapshot.value
        val notification = MomoNotificationHelper.buildOngoingTimerNotification(
            context = this,
            taskTitle = snap.taskTitle,
            remainingSeconds = snap.remainingSeconds,
            isPaused = !snap.isRunning,
            pauseResumeAction = buildActionIntent(if (snap.isRunning) ACTION_PAUSE else ACTION_RESUME, 1),
            stopAction = buildActionIntent(ACTION_STOP, 2),
        )
        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
        } else {
            0
        }
        ServiceCompat.startForeground(
            this,
            MomoNotificationHelper.NOTIFICATION_ID_TIMER_ONGOING,
            notification,
            fgsType,
        )
    }

    private fun updateNotification() {
        val snap = _timerSnapshot.value
        val notification = MomoNotificationHelper.buildOngoingTimerNotification(
            context = this,
            taskTitle = snap.taskTitle,
            remainingSeconds = snap.remainingSeconds,
            isPaused = !snap.isRunning,
            pauseResumeAction = buildActionIntent(if (snap.isRunning) ACTION_PAUSE else ACTION_RESUME, 1),
            stopAction = buildActionIntent(ACTION_STOP, 2),
        )
        val manager = getSystemService(android.app.NotificationManager::class.java)
        manager?.notify(MomoNotificationHelper.NOTIFICATION_ID_TIMER_ONGOING, notification)
    }

    private fun buildActionIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(this, FocusTimerService::class.java).apply { this.action = action }
        return PendingIntent.getService(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    override fun onDestroy() {
        tickJob?.cancel()
        soundPlayer.stop()
        soundMixer.stopAll()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.example.action.TIMER_START"
        const val ACTION_PAUSE = "com.example.action.TIMER_PAUSE"
        const val ACTION_RESUME = "com.example.action.TIMER_RESUME"
        const val ACTION_STOP = "com.example.action.TIMER_STOP"
        const val ACTION_UPDATE_AUDIO = "com.example.action.TIMER_UPDATE_AUDIO"

        const val EXTRA_TOTAL_SECONDS = "total_seconds"
        const val EXTRA_REMAINING_SECONDS = "remaining_seconds"
        const val EXTRA_TASK_TITLE = "task_title"
        const val EXTRA_AMBIENT_ENABLED = "ambient_enabled"
        const val EXTRA_AMBIENT_SOUND = "ambient_sound"
        const val EXTRA_AMBIENT_VOLUME = "ambient_volume"
        const val EXTRA_MIXER_LAYERS = "mixer_layers"

        private val _timerSnapshot = MutableStateFlow(ServiceTimerSnapshot())
        val timerSnapshot: StateFlow<ServiceTimerSnapshot> = _timerSnapshot.asStateFlow()

        fun startIntent(
            context: Context,
            totalSeconds: Int,
            remainingSeconds: Int,
            taskTitle: String,
            ambientEnabled: Boolean,
            ambientSound: String,
            ambientVolume: Float,
            mixerLayersRaw: String = "",
        ): Intent = Intent(context, FocusTimerService::class.java).apply {
            action = ACTION_START
            putExtra(EXTRA_TOTAL_SECONDS, totalSeconds)
            putExtra(EXTRA_REMAINING_SECONDS, remainingSeconds)
            putExtra(EXTRA_TASK_TITLE, taskTitle)
            putExtra(EXTRA_AMBIENT_ENABLED, ambientEnabled)
            putExtra(EXTRA_AMBIENT_SOUND, ambientSound)
            putExtra(EXTRA_AMBIENT_VOLUME, ambientVolume)
            putExtra(EXTRA_MIXER_LAYERS, mixerLayersRaw)
        }

        fun pauseIntent(context: Context): Intent =
            Intent(context, FocusTimerService::class.java).apply { action = ACTION_PAUSE }

        fun resumeIntent(context: Context): Intent =
            Intent(context, FocusTimerService::class.java).apply { action = ACTION_RESUME }

        fun stopIntent(context: Context): Intent =
            Intent(context, FocusTimerService::class.java).apply { action = ACTION_STOP }

        fun updateAudioIntent(
            context: Context,
            ambientEnabled: Boolean,
            ambientSound: String,
            ambientVolume: Float,
            mixerLayersRaw: String = "",
        ): Intent = Intent(context, FocusTimerService::class.java).apply {
            action = ACTION_UPDATE_AUDIO
            putExtra(EXTRA_AMBIENT_ENABLED, ambientEnabled)
            putExtra(EXTRA_AMBIENT_SOUND, ambientSound)
            putExtra(EXTRA_AMBIENT_VOLUME, ambientVolume)
            putExtra(EXTRA_MIXER_LAYERS, mixerLayersRaw)
        }
    }
}
