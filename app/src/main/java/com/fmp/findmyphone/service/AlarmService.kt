package com.fmp.findmyphone.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.hardware.camera2.CameraManager
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import androidx.core.app.NotificationCompat
import com.fmp.findmyphone.R
import com.fmp.findmyphone.data.SettingsRepository
import com.fmp.findmyphone.ui.alarm.AlarmActiveActivity
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first

class AlarmService : Service() {

    private val serviceJob = SupervisorJob()
    private val serviceScope = CoroutineScope(Dispatchers.IO + serviceJob)
    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private var cameraManager: CameraManager? = null
    private var cameraId: String? = null
    private var strobeJob: Job? = null
    private var autoStopJob: Job? = null

    private var previousAlarmVolume = 0
    private var previousRingVolume = 0

    companion object {
        const val CHANNEL_ID = "fmp_alarm_channel"
        const val NOTIFICATION_ID = 2002
        var isAlarmActive = false
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vm.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        cameraManager = getSystemService(Context.CAMERA_SERVICE) as CameraManager
        try {
            cameraId = cameraManager?.cameraIdList?.firstOrNull()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action

        if (action == "ACTION_STOP_ALARM") {
            stopAlarmAndRestore()
            stopSelf()
            return START_NOT_STICKY
        }

        val isTest = action == "ACTION_TEST_ALARM"

        val notification = createAlarmNotification(isTest)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        if (!isAlarmActive) {
            isAlarmActive = true
            startAlarmSequence(isTest)
        }

        // Only launch full screen activity for real alarms, not for 5-sec tests
        if (!isTest) {
            val fullScreenIntent = Intent(this, AlarmActiveActivity::class.java).apply {
                setFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            startActivity(fullScreenIntent)
        }

        return START_STICKY
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Emergency Alarm",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Plays high volume alarm bypassing DND"
                setSound(null, null)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    private fun createAlarmNotification(isTest: Boolean): Notification {
        val stopIntent = Intent(this, AlarmService::class.java).apply {
            action = "ACTION_STOP_ALARM"
        }
        val stopPendingIntent = PendingIntent.getService(
            this, 0, stopIntent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(if (isTest) "FMP - TESTING ALARM (5s)" else "FIND MY PHONE - ALARM RINGING")
            .setContentText("Tap to stop alarm")
            .setSmallIcon(android.R.drawable.ic_lock_silent_mode_off)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "STOP", stopPendingIntent)
            .setOngoing(true)
            .build()
    }

    private fun startAlarmSequence(isTest: Boolean) {
        serviceScope.launch {
            val settingsRepo = SettingsRepository(applicationContext)
            val settings = settingsRepo.settingsFlow.first()

            // 1. Set volume based on alarmVolume setting (0-100%)
            val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
            previousAlarmVolume = audioManager.getStreamVolume(AudioManager.STREAM_ALARM)
            previousRingVolume = audioManager.getStreamVolume(AudioManager.STREAM_RING)

            val maxAlarmVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM)
            val targetAlarmVol = ((maxAlarmVol * settings.alarmVolume) / 100f).toInt().coerceIn(0, maxAlarmVol)
            audioManager.setStreamVolume(AudioManager.STREAM_ALARM, targetAlarmVol, 0)

            val maxRingVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_RING)
            val targetRingVol = ((maxRingVol * settings.alarmVolume) / 100f).toInt().coerceIn(0, maxRingVol)
            audioManager.setStreamVolume(AudioManager.STREAM_RING, targetRingVol, 0)

            // 2. Play Audio
            try {
                val uri = if (settings.ringtoneUri.isNotBlank()) {
                    Uri.parse(settings.ringtoneUri)
                } else {
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM) ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                }

                mediaPlayer = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    setDataSource(applicationContext, uri)
                    isLooping = true
                    prepare()
                    start()
                }
            } catch (e: Exception) {
                Log.e("AlarmService", "Error playing ringtone, falling back", e)
                try {
                    val defaultUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                    mediaPlayer = MediaPlayer.create(applicationContext, defaultUri)?.apply {
                        isLooping = true
                        start()
                    }
                } catch (ex: Exception) {
                    ex.printStackTrace()
                }
            }

            // 3. Vibration
            if (settings.vibrationEnabled) {
                try {
                    val timings = longArrayOf(0, 500, 200, 500, 200, 1000)
                    val amplitudes = intArrayOf(0, 255, 0, 255, 0, 255)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        vibrator?.vibrate(VibrationEffect.createWaveform(timings, amplitudes, 0))
                    } else {
                        @Suppress("DEPRECATION")
                        vibrator?.vibrate(timings, 0)
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }

            // 4. Flashlight Strobe
            if (settings.flashlightEnabled && cameraId != null) {
                strobeJob = serviceScope.launch {
                    try {
                        while (isActive) {
                            cameraManager?.setTorchMode(cameraId!!, true)
                            delay(150)
                            cameraManager?.setTorchMode(cameraId!!, false)
                            delay(150)
                        }
                    } catch (e: Exception) {
                        Log.e("AlarmService", "Flashlight strobe error", e)
                    }
                }
            }

            // 5. Auto-stop timer (5 seconds for test, or user setting for real alarm)
            val stopMillis = if (isTest) 5000L else settings.autoStopMinutes * 60 * 1000L
            autoStopJob = serviceScope.launch {
                delay(stopMillis)
                stopAlarmAndRestore()
                stopSelf()
            }
        }
    }

    private fun stopAlarmAndRestore() {
        isAlarmActive = false
        autoStopJob?.cancel()
        strobeJob?.cancel()

        try {
            if (cameraId != null) {
                cameraManager?.setTorchMode(cameraId!!, false)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        try {
            vibrator?.cancel()
        } catch (e: Exception) {
            e.printStackTrace()
        }

        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
            mediaPlayer = null
        } catch (e: Exception) {
            e.printStackTrace()
        }

        try {
            val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
            audioManager.setStreamVolume(AudioManager.STREAM_ALARM, previousAlarmVolume, 0)
            audioManager.setStreamVolume(AudioManager.STREAM_RING, previousRingVolume, 0)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onDestroy() {
        stopAlarmAndRestore()
        serviceJob.cancel()
        super.onDestroy()
    }
}
