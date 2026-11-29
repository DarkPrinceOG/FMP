package com.fmp.findmyphone.data

import android.content.Context
import android.media.RingtoneManager
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "fmp_settings")

class SettingsRepository(private val context: Context) {

    companion object {
        val CLAP_SENSITIVITY = intPreferencesKey("clap_sensitivity") // 1: Low, 2: Medium, 3: High
        val IS_LISTENING = booleanPreferencesKey("is_listening")
        val RINGTONE_URI = stringPreferencesKey("ringtone_uri")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val FLASHLIGHT_ENABLED = booleanPreferencesKey("flashlight_enabled")
        val AUTO_STOP_MINUTES = intPreferencesKey("auto_stop_minutes") // 1, 2, 5
        val SCHEDULE_START = stringPreferencesKey("schedule_start") // e.g. "07:00"
        val SCHEDULE_END = stringPreferencesKey("schedule_end") // e.g. "23:00"
        val SCHEDULE_ENABLED = booleanPreferencesKey("schedule_enabled")
        val SMS_KEYWORD = stringPreferencesKey("sms_keyword")
        val PAIRING_CODE = stringPreferencesKey("pairing_code")
        val PAIRED_USER_ID = stringPreferencesKey("paired_user_id")
        val ALARM_VOLUME = intPreferencesKey("alarm_volume") // 0 to 100
    }

    private val defaultAlarmUri by lazy {
        try {
            (RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE))?.toString() ?: ""
        } catch (e: Exception) {
            ""
        }
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            clapSensitivity = prefs[CLAP_SENSITIVITY] ?: 2,
            isListening = prefs[IS_LISTENING] ?: false, // Default OFF for the first time
            ringtoneUri = prefs[RINGTONE_URI] ?: defaultAlarmUri, // Default built-in alarm sound selected from start
            vibrationEnabled = prefs[VIBRATION_ENABLED] ?: true,
            flashlightEnabled = prefs[FLASHLIGHT_ENABLED] ?: true,
            autoStopMinutes = prefs[AUTO_STOP_MINUTES] ?: 2,
            scheduleStart = prefs[SCHEDULE_START] ?: "07:00",
            scheduleEnd = prefs[SCHEDULE_END] ?: "23:00",
            scheduleEnabled = prefs[SCHEDULE_ENABLED] ?: false,
            smsKeyword = prefs[SMS_KEYWORD] ?: "FMP RING",
            pairingCode = prefs[PAIRING_CODE] ?: "",
            pairedUserId = prefs[PAIRED_USER_ID] ?: "",
            alarmVolume = prefs[ALARM_VOLUME] ?: 100
        )
    }

    suspend fun setClapSensitivity(value: Int) {
        context.dataStore.edit { it[CLAP_SENSITIVITY] = value }
    }

    suspend fun setIsListening(value: Boolean) {
        context.dataStore.edit { it[IS_LISTENING] = value }
    }

    suspend fun setRingtoneUri(uri: String) {
        context.dataStore.edit { it[RINGTONE_URI] = uri }
    }

    suspend fun setVibrationEnabled(value: Boolean) {
        context.dataStore.edit { it[VIBRATION_ENABLED] = value }
    }

    suspend fun setFlashlightEnabled(value: Boolean) {
        context.dataStore.edit { it[FLASHLIGHT_ENABLED] = value }
    }

    suspend fun setAutoStopMinutes(value: Int) {
        context.dataStore.edit { it[AUTO_STOP_MINUTES] = value }
    }

    suspend fun setSchedule(enabled: Boolean, start: String, end: String) {
        context.dataStore.edit {
            it[SCHEDULE_ENABLED] = enabled
            it[SCHEDULE_START] = start
            it[SCHEDULE_END] = end
        }
    }

    suspend fun setSmsKeyword(keyword: String) {
        context.dataStore.edit { it[SMS_KEYWORD] = keyword }
    }

    suspend fun setPairingData(code: String, pairedUserId: String) {
        context.dataStore.edit {
            it[PAIRING_CODE] = code
            it[PAIRED_USER_ID] = pairedUserId
        }
    }

    suspend fun setAlarmVolume(volume: Int) {
        context.dataStore.edit { it[ALARM_VOLUME] = volume }
    }
}

data class AppSettings(
    val clapSensitivity: Int,
    val isListening: Boolean,
    val ringtoneUri: String,
    val vibrationEnabled: Boolean,
    val flashlightEnabled: Boolean,
    val autoStopMinutes: Int,
    val scheduleStart: String,
    val scheduleEnd: String,
    val scheduleEnabled: Boolean,
    val smsKeyword: String,
    val pairingCode: String,
    val pairedUserId: String,
    val alarmVolume: Int
)
