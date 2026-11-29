package com.fmp.findmyphone.data

import android.content.Context
import android.os.Build
import android.media.RingtoneManager
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "fmp_settings")

class SettingsRepository(private val context: Context) {

    companion object {
        val CLAP_THRESHOLD_FACTOR = floatPreferencesKey("clap_threshold_factor")
        val IS_LISTENING = booleanPreferencesKey("is_listening")
        val RINGTONE_URI = stringPreferencesKey("ringtone_uri")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val FLASHLIGHT_ENABLED = booleanPreferencesKey("flashlight_enabled")
        val AUTO_STOP_MINUTES = intPreferencesKey("auto_stop_minutes")
        val SCHEDULE_START = stringPreferencesKey("schedule_start")
        val SCHEDULE_END = stringPreferencesKey("schedule_end")
        val SCHEDULE_ENABLED = booleanPreferencesKey("schedule_enabled")
        val SMS_KEYWORD = stringPreferencesKey("sms_keyword")
        val PAIRING_CODE = stringPreferencesKey("pairing_code")
        val PAIRED_USER_ID = stringPreferencesKey("paired_user_id")
        val ALARM_VOLUME = intPreferencesKey("alarm_volume")
        val HAS_COMPLETED_AUTH = booleanPreferencesKey("has_completed_auth")
        val DEVICE_NICKNAME = stringPreferencesKey("device_nickname")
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
            clapThresholdFactor = prefs[CLAP_THRESHOLD_FACTOR] ?: 2.7f,
            isListening = prefs[IS_LISTENING] ?: false,
            ringtoneUri = prefs[RINGTONE_URI] ?: defaultAlarmUri,
            vibrationEnabled = prefs[VIBRATION_ENABLED] ?: true,
            flashlightEnabled = prefs[FLASHLIGHT_ENABLED] ?: true,
            autoStopMinutes = prefs[AUTO_STOP_MINUTES] ?: 2,
            scheduleStart = prefs[SCHEDULE_START] ?: "07:00",
            scheduleEnd = prefs[SCHEDULE_END] ?: "23:00",
            scheduleEnabled = prefs[SCHEDULE_ENABLED] ?: false,
            smsKeyword = prefs[SMS_KEYWORD] ?: "FMP RING",
            pairingCode = prefs[PAIRING_CODE] ?: "",
            pairedUserId = prefs[PAIRED_USER_ID] ?: "",
            alarmVolume = prefs[ALARM_VOLUME] ?: 100,
            hasCompletedAuth = prefs[HAS_COMPLETED_AUTH] ?: false,
            deviceNickname = prefs[DEVICE_NICKNAME] ?: Build.MODEL ?: "My Phone"
        )
    }

    suspend fun setClapThresholdFactor(factor: Float) {
        context.dataStore.edit { it[CLAP_THRESHOLD_FACTOR] = factor }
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

    suspend fun setHasCompletedAuth(completed: Boolean) {
        context.dataStore.edit { it[HAS_COMPLETED_AUTH] = completed }
    }

    suspend fun setDeviceNickname(nickname: String) {
        context.dataStore.edit { it[DEVICE_NICKNAME] = nickname }
    }
}

data class AppSettings(
    val clapThresholdFactor: Float,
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
    val alarmVolume: Int,
    val hasCompletedAuth: Boolean,
    val deviceNickname: String
)
