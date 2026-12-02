package cn.edu.sicnu.cs.hln.jingshiai.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

// 设置 DataStore：只保存本地偏好开关
private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

// 应用设置项
data class AppSettings(
    val showConfidence: Boolean = true,
    val vibrateOnSuccess: Boolean = true
)

class SettingsManager private constructor(context: Context) {

    private val dataStore = context.settingsDataStore

    val settings: Flow<AppSettings> = dataStore.data
        .catch { error ->
            if (error is IOException) {
                emit(emptyPreferences())
            } else {
                throw error
            }
        }
        .map { prefs ->
            AppSettings(
                showConfidence = prefs[KEY_SHOW_CONFIDENCE] ?: true,
                vibrateOnSuccess = prefs[KEY_VIBRATE_ON_SUCCESS] ?: true
            )
        }

    suspend fun setShowConfidence(enabled: Boolean) {
        dataStore.edit { it[KEY_SHOW_CONFIDENCE] = enabled }
    }

    suspend fun setVibrateOnSuccess(enabled: Boolean) {
        dataStore.edit { it[KEY_VIBRATE_ON_SUCCESS] = enabled }
    }

    companion object {
        private val KEY_SHOW_CONFIDENCE = booleanPreferencesKey("show_confidence")
        private val KEY_VIBRATE_ON_SUCCESS = booleanPreferencesKey("vibrate_on_success")

        @Volatile
        private var instance: SettingsManager? = null

        fun getInstance(context: Context): SettingsManager =
            instance ?: synchronized(this) {
                instance ?: SettingsManager(context.applicationContext).also { instance = it }
            }
    }
}
