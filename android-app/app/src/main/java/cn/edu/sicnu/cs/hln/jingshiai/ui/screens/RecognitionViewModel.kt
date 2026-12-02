package cn.edu.sicnu.cs.hln.jingshiai.ui.screens

import android.app.Application
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cn.edu.sicnu.cs.hln.jingshiai.data.local.JingShiDatabase
import cn.edu.sicnu.cs.hln.jingshiai.data.local.SessionManager
import cn.edu.sicnu.cs.hln.jingshiai.data.remote.RetrofitClient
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
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.HttpException
import java.io.IOException
import java.util.UUID

// 后端返回的识别结果，用于页面展示
data class RecognitionOutcome(
    val token: String,
    val category: String,
    val confidence: Float,
    val suggestion: String
)

data class RecognitionSaveUiState(
    val isSaving: Boolean = false,
    val savedToken: String? = null,
    val loginRequestToken: String? = null,
    val message: String? = null,
    // 已选择的图片，放在 ViewModel 中保证切换底部 Tab 后不丢失
    val preview: ImageBitmap? = null,
    // 真实识别：加载中、识别结果与错误提示
    val isRecognizing: Boolean = false,
    val outcome: RecognitionOutcome? = null,
    val recognizeError: String? = null
)

class RecognitionViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = JingShiRepository(JingShiDatabase.getInstance(application))
    private val sessionManager = SessionManager.getInstance(application)
    private val recognitionApi = RetrofitClient.recognitionApi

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

    // 选择新图片：清空上一次的识别结果与暂存内容
    fun selectImage(bitmap: ImageBitmap) {
        PendingSaveStore.discard(PendingSaveType.Recognition)
        _uiState.value = RecognitionSaveUiState(preview = bitmap)
    }

    // 上传图片到后端识别接口，全程在协程中完成
    fun recognize(imageBytes: ByteArray) {
        if (_uiState.value.isRecognizing) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isRecognizing = true,
                    outcome = null,
                    recognizeError = null,
                    savedToken = null,
                    message = null
                )
            }
            try {
                val part = MultipartBody.Part.createFormData(
                    name = "file",
                    filename = "recognition.jpg",
                    body = imageBytes.toRequestBody("image/jpeg".toMediaType())
                )
                val response = recognitionApi.predict(part)
                val data = response.data
                if (response.success && data != null) {
                    _uiState.update {
                        it.copy(
                            isRecognizing = false,
                            outcome = RecognitionOutcome(
                                token = UUID.randomUUID().toString(),
                                category = data.category,
                                confidence = data.confidence.toFloat(),
                                suggestion = data.suggestion
                            )
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isRecognizing = false,
                            recognizeError = response.message?.takeIf(String::isNotBlank)
                                ?: "识别失败，请重试"
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: HttpException) {
                val message = when (e.code()) {
                    503 -> "识别模型未就绪，请稍后再试"
                    else -> "识别服务异常（${e.code()}）"
                }
                _uiState.update { it.copy(isRecognizing = false, recognizeError = message) }
            } catch (e: IOException) {
                _uiState.update {
                    it.copy(
                        isRecognizing = false,
                        recognizeError = "无法连接识别服务，请检查网络或后端是否启动"
                    )
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isRecognizing = false, recognizeError = "识别失败，请稍后重试") }
            }
        }
    }

    // 错误提示展示后清除，避免重复弹出
    fun clearRecognizeError() {
        _uiState.update { it.copy(recognizeError = null) }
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
