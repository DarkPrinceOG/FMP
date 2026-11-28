package com.fmp.findmyphone.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import com.fmp.findmyphone.MainActivity
import com.fmp.findmyphone.R
import com.fmp.findmyphone.data.SettingsRepository
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import java.util.Calendar

class ClapListenerService : Service() {

    private val serviceJob = SupervisorJob()
    private val serviceScope = CoroutineScope(Dispatchers.IO + serviceJob)
    private var isListening = false
    private var audioRecord: AudioRecord? = null
    private var recordingJob: Job? = null

    companion object {
        const val CHANNEL_ID = "fmp_clap_channel"
        const val NOTIFICATION_ID = 1001
        var isServiceRunning = false
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val notification = createNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        isServiceRunning = true
        startListening()

        return START_STICKY
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Clap Listener Service",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Listens for sharp claps in background to find phone"
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    private fun createNotification(): Notification {
        val intent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Find My Phone Active")
            .setContentText("Listening for double claps...")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
    }

    private fun startListening() {
        if (isListening) return
        isListening = true

        recordingJob = serviceScope.launch {
            val settingsRepo = SettingsRepository(applicationContext)
            val sampleRate = 16000
            val channelConfig = AudioFormat.CHANNEL_IN_MONO
            val audioFormat = AudioFormat.ENCODING_PCM_16BIT
            val bufferSize = AudioRecord.getMinBufferSize(sampleRate, channelConfig, audioFormat) * 2

            try {
                val record = AudioRecord(
                    MediaRecorder.AudioSource.MIC,
                    sampleRate,
                    channelConfig,
                    audioFormat,
                    bufferSize
                )

                if (record.state != AudioRecord.STATE_INITIALIZED) {
                    Log.e("ClapService", "AudioRecord initialization failed")
                    return@launch
                }

                audioRecord = record
                record.startRecording()

                val buffer = ShortArray(bufferSize / 2)
                var lastClapTime = 0L
                val minClapInterval = 250L
                val maxClapInterval = 700L

                while (isListening && isActive) {
                    // Check active schedule window
                    val settings = settingsRepo.settingsFlow.first()
                    if (settings.scheduleEnabled) {
                        if (!isWithinSchedule(settings.scheduleStart, settings.scheduleEnd)) {
                            delay(5000)
                            continue
                        }
                    }

                    val readSize = record.read(buffer, 0, buffer.size)
                    if (readSize > 0) {
                        var maxAmplitude = 0.0
                        for (i in 0 until readSize) {
                            val abs = kotlin.math.abs(buffer[i].toInt())
                            if (abs > maxAmplitude) {
                                maxAmplitude = abs.toDouble()
                            }
                        }

                        // Sensitivity threshold: Low=28000, Medium=22000, High=15000
                        val threshold = when (settings.clapSensitivity) {
                            1 -> 28000.0
                            3 -> 15000.0
                            else -> 22000.0
                        }

                        if (maxAmplitude > threshold) {
                            val now = System.currentTimeMillis()
                            if (lastClapTime == 0L) {
                                lastClapTime = now
                            } else {
                                val gap = now - lastClapTime
                                if (gap in minClapInterval..maxClapInterval) {
                                    Log.d("ClapService", "Double clap detected! Triggering alarm.")
                                    triggerAlarm()
                                    lastClapTime = 0L
                                    delay(2000) // Cooldown
                                } else if (gap > maxClapInterval) {
                                    lastClapTime = now
                                } else {
                                    // Too fast, ignore or reset
                                    lastClapTime = now
                                }
                            }
                        }
                    }
                    delay(50) // CPU friendly polling
                }

                record.stop()
                record.release()
            } catch (e: SecurityException) {
                Log.e("ClapService", "Microphone permission missing", e)
            } catch (e: Exception) {
                Log.e("ClapService", "Error in audio recording loop", e)
            }
        }
    }

    private fun isWithinSchedule(startStr: String, endStr: String): Boolean {
        try {
            val now = Calendar.getInstance()
            val currentMinutes = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)

            val startParts = startStr.split(":")
            val startMinutes = startParts[0].toInt() * 60 + startParts[1].toInt()

            val endParts = endStr.split(":")
            val endMinutes = endParts[0].toInt() * 60 + endParts[1].toInt()

            return if (startMinutes <= endMinutes) {
                currentMinutes in startMinutes..endMinutes
            } else {
                currentMinutes >= startMinutes || currentMinutes <= endMinutes
            }
        } catch (e: Exception) {
            return true
        }
    }

    private fun triggerAlarm() {
        val intent = Intent(this, AlarmService::class.java).apply {
            action = "ACTION_START_ALARM"
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }
    }

    override fun onDestroy() {
        isListening = false
        recordingJob?.cancel()
        serviceJob.cancel()
        audioRecord?.release()
        audioRecord = null
        isServiceRunning = false
        super.onDestroy()
    }
}
