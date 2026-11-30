package cn.edu.sicnu.cs.hln.jingshiai.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import cn.edu.sicnu.cs.hln.jingshiai.data.remote.dto.AuthData
import cn.edu.sicnu.cs.hln.jingshiai.data.remote.dto.UserProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

// 会话 DataStore：只保存 Token 与用户信息，不保存明文密码
private val Context.sessionDataStore: DataStore<Preferences> by preferencesDataStore(name = "session")

// 当前登录会话
data class SessionInfo(
    val accessToken: String,
    val userId: Long,
    val username: String,
    val nickname: String
)

class SessionManager private constructor(context: Context) {

    private val dataStore = context.sessionDataStore

    // 只有完整会话才会被视为已登录，避免旧版本或损坏数据形成半登录状态
    val session: Flow<SessionInfo?> = dataStore.data
        .catch { error ->
            if (error is IOException) {
                emit(emptyPreferences())
            } else {
                throw error
            }
        }
        .map { preferences -> preferences.toSessionInfo() }

    // 登录成功后写入会话
    suspend fun saveSession(data: AuthData) {
        require(data.accessToken.isNotBlank()) { "登录响应缺少 access_token" }
        require(data.userId > 0L) { "登录响应缺少有效的 user_id" }
        require(data.username.isNotBlank()) { "登录响应缺少 username" }

        dataStore.edit { prefs ->
            prefs[KEY_ACCESS_TOKEN] = data.accessToken
            prefs[KEY_USER_ID] = data.userId
            prefs[KEY_USERNAME] = data.username
            prefs[KEY_NICKNAME] = data.nickname.ifBlank { data.username }
        }
    }

    // 启动校验通过后刷新用户资料，Token 保持不变
    suspend fun updateProfile(profile: UserProfile) {
        dataStore.edit { prefs ->
            if (prefs[KEY_ACCESS_TOKEN].isNullOrBlank()) return@edit
            prefs[KEY_USER_ID] = profile.userId
            prefs[KEY_USERNAME] = profile.username
            prefs[KEY_NICKNAME] = profile.nickname.ifBlank { profile.username }
        }
    }

    // 退出登录或 Token 失效时清除会话
    suspend fun clearSession() {
        dataStore.edit { it.clear() }
    }

    // 获取一次当前会话，供启动校验使用
    suspend fun currentSession(): SessionInfo? = session.first()

    companion object {
        private val KEY_ACCESS_TOKEN = stringPreferencesKey("access_token")
        private val KEY_USER_ID = longPreferencesKey("user_id")
        private val KEY_USERNAME = stringPreferencesKey("username")
        private val KEY_NICKNAME = stringPreferencesKey("nickname")

        @Volatile
        private var instance: SessionManager? = null

        fun getInstance(context: Context): SessionManager =
            instance ?: synchronized(this) {
                instance ?: SessionManager(context.applicationContext).also { instance = it }
            }
    }

    private fun Preferences.toSessionInfo(): SessionInfo? {
        val token = this[KEY_ACCESS_TOKEN]?.takeIf(String::isNotBlank) ?: return null
        val userId = this[KEY_USER_ID]?.takeIf { it > 0L } ?: return null
        val username = this[KEY_USERNAME]?.takeIf(String::isNotBlank) ?: return null
        val nickname = this[KEY_NICKNAME]?.takeIf(String::isNotBlank) ?: username

        return SessionInfo(
            accessToken = token,
            userId = userId,
            username = username,
            nickname = nickname
        )
    }
}
