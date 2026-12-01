package cn.edu.sicnu.cs.hln.jingshiai.ui.screens.login

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cn.edu.sicnu.cs.hln.jingshiai.data.local.JingShiDatabase
import cn.edu.sicnu.cs.hln.jingshiai.data.local.SessionManager
import cn.edu.sicnu.cs.hln.jingshiai.data.remote.RetrofitClient
import cn.edu.sicnu.cs.hln.jingshiai.data.remote.dto.ApiErrorBody
import cn.edu.sicnu.cs.hln.jingshiai.data.remote.dto.AuthData
import cn.edu.sicnu.cs.hln.jingshiai.data.remote.dto.AuthRequest
import cn.edu.sicnu.cs.hln.jingshiai.data.repository.JingShiRepository
import cn.edu.sicnu.cs.hln.jingshiai.data.save.PendingSave
import cn.edu.sicnu.cs.hln.jingshiai.data.save.PendingSaveStore
import cn.edu.sicnu.cs.hln.jingshiai.data.save.PendingSaveType
import com.google.gson.Gson
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException

// 登录/注册页面的统一状态
data class AuthUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    // 登录成功后带回的会话数据，页面消费后清空
    val loginResult: AuthData? = null,
    // 登录成功后的提示，包含待保存记录是否补存成功
    val loginMessage: String? = null,
    // 注册成功标记，页面消费后清空
    val registerSucceeded: Boolean = false
)

class AuthViewModel(application: Application) : AndroidViewModel(application) {

    private val authApi = RetrofitClient.authApi
    private val sessionManager = SessionManager.getInstance(application)
    private val repository = JingShiRepository(JingShiDatabase.getInstance(application))
    private val gson = Gson()

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    // 登录：本地校验在页面完成，这里只负责网络请求与错误转换
    fun login(username: String, password: String) {
        if (_uiState.value.isLoading) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val response = authApi.login(AuthRequest(username = username, password = password))
                val data = response.data
                if (response.success && data != null) {
                    // 登录成功立即写入 DataStore，App 重启后可恢复会话
                    try {
                        sessionManager.saveSession(data)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                errorMessage = "登录状态保存失败，请稍后重试"
                            )
                        }
                        return@launch
                    }
                    val loginMessage = savePendingRecord(data.userId)
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            loginResult = data,
                            loginMessage = loginMessage
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = response.message?.takeIf(String::isNotBlank)
                                ?: "登录失败，请稍后重试"
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: HttpException) {
                val fallback = when (e.code()) {
                    400, 401 -> "用户名或密码错误"
                    else -> "登录失败（${e.code()}）"
                }
                _uiState.update { it.copy(isLoading = false, errorMessage = parseErrorMessage(e, fallback)) }
            } catch (e: IOException) {
                _uiState.update { it.copy(isLoading = false, errorMessage = CONNECT_ERROR) }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, errorMessage = "登录失败，请稍后重试") }
            }
        }
    }

    // 注册：成功后由页面返回登录页，会话保存将在后续阶段接入
    fun register(username: String, password: String) {
        if (_uiState.value.isLoading) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val response = authApi.register(AuthRequest(username = username, password = password))
                if (response.success) {
                    _uiState.update { it.copy(isLoading = false, registerSucceeded = true) }
                } else {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = response.message?.takeIf(String::isNotBlank)
                                ?: "注册失败，请稍后重试"
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: HttpException) {
                val fallback = when (e.code()) {
                    400, 409 -> "该用户名已被注册"
                    else -> "注册失败（${e.code()}）"
                }
                _uiState.update { it.copy(isLoading = false, errorMessage = parseErrorMessage(e, fallback)) }
            } catch (e: IOException) {
                _uiState.update { it.copy(isLoading = false, errorMessage = CONNECT_ERROR) }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, errorMessage = "注册失败，请稍后重试") }
            }
        }
    }

    // 用户重新输入时清除旧的错误提示
    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun consumeLoginResult() {
        _uiState.update { it.copy(loginResult = null, loginMessage = null) }
    }

    fun consumeRegisterResult() {
        _uiState.update { it.copy(registerSucceeded = false) }
    }

    // 优先使用后端返回的错误信息，取不到时用本地兜底文案
    private fun parseErrorMessage(e: HttpException, fallback: String): String {
        val body = runCatching { e.response()?.errorBody()?.string() }.getOrNull()
        if (!body.isNullOrBlank()) {
            val parsed = runCatching { gson.fromJson(body, ApiErrorBody::class.java) }.getOrNull()
            val message = parsed?.message?.takeIf(String::isNotBlank)
                ?: parsed?.detail?.takeIf(String::isNotBlank)
            if (message != null) return message
        }
        return fallback
    }

    private suspend fun savePendingRecord(userId: Long): String {
        val pending = PendingSaveStore.take() ?: return "登录成功"
        return try {
            when (pending) {
                is PendingSave.Recognition -> {
                    repository.addRecognition(
                        userId = userId,
                        objectName = pending.result.objectName,
                        category = pending.result.category,
                        confidence = pending.result.confidence
                    )
                    PendingSaveStore.notifyCompleted(
                        token = pending.token,
                        type = PendingSaveType.Recognition,
                        autoSaved = true
                    )
                    "登录成功，识别记录已自动保存"
                }

                is PendingSave.Game -> {
                    repository.addGameRecord(
                        userId = userId,
                        score = pending.result.score,
                        correctCount = pending.result.correctCount,
                        totalCount = pending.result.totalCount
                    )
                    PendingSaveStore.notifyCompleted(
                        token = pending.token,
                        type = PendingSaveType.Game,
                        autoSaved = true
                    )
                    "登录成功，游戏成绩已自动保存"
                }
            }
        } catch (e: CancellationException) {
            PendingSaveStore.restoreIfEmpty(pending)
            throw e
        } catch (e: Exception) {
            PendingSaveStore.restoreIfEmpty(pending)
            "登录成功，但待保存记录写入失败，请返回后重试"
        }
    }

    private companion object {
        const val CONNECT_ERROR = "无法连接服务器，请确认后端已启动且网络正常"
    }
}
