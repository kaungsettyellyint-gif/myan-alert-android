package com.myanalert.android.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.myanalert.android.core.model.InputSanitizer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.UUID

private val Context.myanAlertDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "myanalert_user_settings",
)

data class LocalUserSettings(
    val deviceId: String = "",
    val primaryRegion: String = "Yangon Region",
    val primaryTownship: String = "Kyauktada",
    val primaryVillage: String = "",
    val notificationEnabled: Boolean = true,
    val alarmSound: String = "siren",
    val vibrationEnabled: Boolean = true,
    val repeatAlarm: Boolean = false,
    val shakeSosEnabled: Boolean = false,
    val lastFcmTokenMasked: String = "",
    val lastFcmSyncStatus: String = "pending",
    val lastFcmSyncTime: String = "",
)

class UserPreferencesStore(context: Context) {
    private val dataStore = context.applicationContext.myanAlertDataStore

    val settingsFlow: Flow<LocalUserSettings> = dataStore.data.map { p ->
        LocalUserSettings(
            deviceId = p[KEY_DEVICE_ID].orEmpty(),
            primaryRegion = p[KEY_REGION] ?: "Yangon Region",
            primaryTownship = p[KEY_TOWNSHIP] ?: "Kyauktada",
            primaryVillage = p[KEY_VILLAGE].orEmpty(),
            notificationEnabled = p[KEY_NOTIF_ENABLED] ?: true,
            alarmSound = p[KEY_ALARM_SOUND] ?: "siren",
            vibrationEnabled = p[KEY_VIBRATION] ?: true,
            repeatAlarm = p[KEY_REPEAT_ALARM] ?: false,
            shakeSosEnabled = p[KEY_SHAKE_SOS] ?: false,
            lastFcmTokenMasked = p[KEY_FCM_MASKED].orEmpty(),
            lastFcmSyncStatus = p[KEY_FCM_STATUS] ?: "pending",
            lastFcmSyncTime = p[KEY_FCM_TIME].orEmpty(),
        )
    }

    suspend fun getOrCreateDeviceId(): String {
        val existing = dataStore.data.first()[KEY_DEVICE_ID].orEmpty()
        if (InputSanitizer.isValidDeviceId(existing)) return existing
        val generated = "and_${UUID.randomUUID().toString().replace("-", "").take(20)}"
        dataStore.edit { it[KEY_DEVICE_ID] = generated }
        return generated
    }

    suspend fun updateLocation(region: String, township: String, village: String) {
        dataStore.edit {
            it[KEY_REGION] = region.trim().ifBlank { "Yangon Region" }
            it[KEY_TOWNSHIP] = township.trim().ifBlank { "Kyauktada" }
            it[KEY_VILLAGE] = village.trim()
        }
    }

    suspend fun updateNotificationPrefs(
        enabled: Boolean,
        alarmSound: String,
        vibration: Boolean,
        repeatAlarm: Boolean,
    ) {
        dataStore.edit {
            it[KEY_NOTIF_ENABLED] = enabled
            it[KEY_ALARM_SOUND] = alarmSound
            it[KEY_VIBRATION] = vibration
            it[KEY_REPEAT_ALARM] = repeatAlarm
        }
    }

    suspend fun setShakeSosEnabled(enabled: Boolean) {
        dataStore.edit { it[KEY_SHAKE_SOS] = enabled }
    }

    suspend fun recordFcmSyncStatus(token: String?, status: String, timestampIso: String) {
        dataStore.edit {
            it[KEY_FCM_MASKED] = InputSanitizer.maskToken(token)
            it[KEY_FCM_STATUS] = status
            it[KEY_FCM_TIME] = timestampIso
        }
    }

    companion object {
        private val KEY_DEVICE_ID = stringPreferencesKey("device_id")
        private val KEY_REGION = stringPreferencesKey("primary_region")
        private val KEY_TOWNSHIP = stringPreferencesKey("primary_township")
        private val KEY_VILLAGE = stringPreferencesKey("primary_village")
        private val KEY_NOTIF_ENABLED = booleanPreferencesKey("notification_enabled")
        private val KEY_ALARM_SOUND = stringPreferencesKey("alarm_sound")
        private val KEY_VIBRATION = booleanPreferencesKey("vibration_enabled")
        private val KEY_REPEAT_ALARM = booleanPreferencesKey("repeat_alarm")
        private val KEY_SHAKE_SOS = booleanPreferencesKey("shake_sos_enabled")
        private val KEY_FCM_MASKED = stringPreferencesKey("last_fcm_token_masked")
        private val KEY_FCM_STATUS = stringPreferencesKey("last_fcm_sync_status")
        private val KEY_FCM_TIME = stringPreferencesKey("last_fcm_sync_time")
    }
}
