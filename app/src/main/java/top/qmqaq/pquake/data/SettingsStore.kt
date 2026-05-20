package top.qmqaq.pquake.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import top.qmqaq.pquake.core.AppLog
import top.qmqaq.pquake.core.time.NtpDefaults

private val Context.dataStore by preferencesDataStore(name = "pocketquake_settings")

class SettingsStore(private val context: Context) {

    val mockMode: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[MOCK_MODE] ?: true
    }

    val notificationsEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[NOTIFICATIONS_ENABLED] ?: true
    }

    val vibrationEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[VIBRATION_ENABLED] ?: true
    }

    val soundEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[SOUND_ENABLED] ?: false
    }

    val userLatitude: Flow<Double> = context.dataStore.data.map { prefs ->
        prefs[USER_LATITUDE] ?: Double.NaN
    }

    val userLongitude: Flow<Double> = context.dataStore.data.map { prefs ->
        prefs[USER_LONGITUDE] ?: Double.NaN
    }

    val debugMode: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[DEBUG_MODE] ?: false
    }

    val ntpEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[NTP_ENABLED] ?: true
    }

    val ntpServer: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[NTP_SERVER]?.takeIf { it.isNotBlank() } ?: NtpDefaults.DEFAULT_SERVER
    }

    suspend fun setMockMode(enabled: Boolean) {
        context.dataStore.edit { prefs -> prefs[MOCK_MODE] = enabled }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs -> prefs[NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setVibrationEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs -> prefs[VIBRATION_ENABLED] = enabled }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs -> prefs[SOUND_ENABLED] = enabled }
    }

    suspend fun setUserLocation(latitude: Double, longitude: Double) {
        context.dataStore.edit { prefs ->
            prefs[USER_LATITUDE] = latitude
            prefs[USER_LONGITUDE] = longitude
        }
    }

    suspend fun setDebugMode(enabled: Boolean) {
        AppLog.debugMode = enabled
        context.dataStore.edit { prefs -> prefs[DEBUG_MODE] = enabled }
    }

    suspend fun setNtpEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs -> prefs[NTP_ENABLED] = enabled }
    }

    suspend fun setNtpServer(server: String) {
        context.dataStore.edit { prefs ->
            prefs[NTP_SERVER] = server.trim().ifBlank { NtpDefaults.DEFAULT_SERVER }
        }
    }

    companion object {
        private val MOCK_MODE = booleanPreferencesKey("mock_mode")
        private val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        private val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        private val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        private val USER_LATITUDE = doublePreferencesKey("user_latitude")
        private val USER_LONGITUDE = doublePreferencesKey("user_longitude")
        private val DEBUG_MODE = booleanPreferencesKey("debug_mode")
        private val NTP_ENABLED = booleanPreferencesKey("ntp_enabled")
        private val NTP_SERVER = stringPreferencesKey("ntp_server")
    }
}
