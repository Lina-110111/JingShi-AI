package cn.edu.sicnu.cs.hln.jingshiai.ui.session

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cn.edu.sicnu.cs.hln.jingshiai.data.local.SessionInfo
import cn.edu.sicnu.cs.hln.jingshiai.data.local.SessionManager
import cn.edu.sicnu.cs.hln.jingshiai.data.remote.RetrofitClient
import cn.edu.sicnu.cs.hln.jingshiai.data.save.PendingSaveStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException

// 本地会话与在线校验结果是两件事，页面不能只凭本地 Token 判断登录有效
enum class SessionValidationStatus {
    Guest,
    Checking,
    Verified,
    Unverified
}

data class SessionUiState(
    val session: SessionInfo? = null,
    val validationStatus: SessionValidationStatus = SessionValidationStatus.Checking
)

// App 级别的会话状态：启动校验、后续登录/退出都会反映在这里
class SessionViewModel(application: Application) : AndroidViewModel(application) {

    private val sessionManager = SessionManager.getInstance(application)
    private val authApi = RetrofitClient.authApi
    private val validationStatus =
        MutableStateFlow(SessionValidationStatus.Checking)

    val uiState: StateFlow<SessionUiState> = combine(
        sessionManager.session,
        validationStatus
    ) { session, status ->
        SessionUiState(
            session = session,
            validationStatus = if (session == null) {
                SessionValidationStatus.Guest
            } else {
                status
            }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = SessionUiState()
    )

    init {
        observeSession()
    }

    // 退出登录：只清除本机会话，不删除 Room 中任何账号的记录
    fun logout() {
        viewModelScope.launch {
            // 丢弃尚未保存到个人记录的暂存结果，避免退出后仍以旧身份入库
            PendingSaveStore.clear()
            sessionManager.clearSession()
        }
    }

    // 启动、登录成功和切换账号后，只要 Token 发生变化就重新进行在线校验
    private fun observeSession() {
        viewModelScope.launch {
            sessionManager.session
                .distinctUntilChangedBy { it?.accessToken }
                .collectLatest { current ->
                    if (current == null) {
                        validationStatus.value = SessionValidationStatus.Guest
                    } else {
                        validateSession(current)
                    }
                }
        }
    }

    // 用本地 Token 调用 /auth/me 校验；Token 失效或过期时清除会话
    private suspend fun validateSession(current: SessionInfo) {
        validationStatus.value = SessionValidationStatus.Checking
        try {
            val response = authApi.me("Bearer ${current.accessToken}")
            val profile = response.data
            when {
                !response.success || profile == null -> {
                    sessionManager.clearSession()
                }

                profile.userId != current.userId -> {
                    // Token 与本地用户 ID 不匹配时拒绝沿用旧身份
                    sessionManager.clearSession()
                }

                else -> {
                    // 校验通过，顺带刷新昵称等资料
                    sessionManager.updateProfile(profile)
                    validationStatus.value = SessionValidationStatus.Verified
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: HttpException) {
            // 仅在 Token 无效/过期（401/403）时清除，其他服务端错误保留本地会话
            if (e.code() == 401 || e.code() == 403) {
                sessionManager.clearSession()
            } else {
                validationStatus.value = SessionValidationStatus.Unverified
            }
        } catch (e: IOException) {
            // 离线启动时保留会话，但状态明确标记为尚未通过在线校验
            validationStatus.value = SessionValidationStatus.Unverified
        } catch (e: Exception) {
            // 解析等异常不影响本地会话，也不把未确认的会话标记为已验证
            validationStatus.value = SessionValidationStatus.Unverified
        }
    }
}
