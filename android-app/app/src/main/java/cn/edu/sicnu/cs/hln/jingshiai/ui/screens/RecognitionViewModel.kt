package cn.edu.sicnu.cs.hln.jingshiai.ui.screens

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cn.edu.sicnu.cs.hln.jingshiai.data.local.JingShiDatabase
import cn.edu.sicnu.cs.hln.jingshiai.data.local.SessionManager
import cn.edu.sicnu.cs.hln.jingshiai.data.repository.JingShiRepository
import cn.edu.sicnu.cs.hln.jingshiai.data.save.PendingSave
import cn.edu.sicnu.cs.hln.jingshiai.data.save.PendingSaveStore
import cn.edu.sicnu.cs.hln.jingshiai.data.save.PendingSaveType
import cn.edu.sicnu.cs.hln.jingshiai.data.save.RecognitionResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RecognitionSaveUiState(
    val isSaving: Boolean = false,
    val savedToken: String? = null,
    val loginRequestToken: String? = null,
    val message: String? = null
)

class RecognitionViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = JingShiRepository(JingShiDatabase.getInstance(application))
    private val sessionManager = SessionManager.getInstance(application)

    private val _uiState = MutableStateFlow(RecognitionSaveUiState())
    val uiState: StateFlow<RecognitionSaveUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            PendingSaveStore.events.collectLatest { event ->
                if (event.type == PendingSaveType.Recognition) {
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            savedToken = event.token,
                            loginRequestToken = null,
                            message = if (event.autoSaved) {
                                "登录成功，识别记录已自动保存"
                            } else {
                                "识别记录已保存"
                            }
                        )
                    }
                }
            }
        }
    }

    fun prepareResult() {
        PendingSaveStore.discard(PendingSaveType.Recognition)
        _uiState.value = RecognitionSaveUiState()
    }

    fun save(result: RecognitionResult) {
        val state = _uiState.value
        if (state.isSaving || state.savedToken == result.token) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSaving = true,
                    loginRequestToken = null,
                    message = null
                )
            }

            val userId = sessionManager.currentSession()?.userId
            if (userId == null) {
                PendingSaveStore.stage(PendingSave.Recognition(result))
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        loginRequestToken = result.token
                    )
                }
                return@launch
            }

            try {
                PendingSaveStore.discard(result.token)
                repository.addRecognition(
                    userId = userId,
                    objectName = result.objectName,
                    category = result.category,
                    confidence = result.confidence
                )
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        savedToken = result.token,
                        message = "识别记录已保存"
                    )
                }
                PendingSaveStore.notifyCompleted(
                    token = result.token,
                    type = PendingSaveType.Recognition
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        message = "保存失败，请稍后重试"
                    )
                }
            }
        }
    }

    fun consumeLoginRequest() {
        _uiState.update { it.copy(loginRequestToken = null) }
    }

    fun clearMessage() {
        _uiState.update { it.copy(message = null) }
    }
}
