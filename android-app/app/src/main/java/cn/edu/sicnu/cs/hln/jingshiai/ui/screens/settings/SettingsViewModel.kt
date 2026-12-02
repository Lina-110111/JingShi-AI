package cn.edu.sicnu.cs.hln.jingshiai.ui.screens.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cn.edu.sicnu.cs.hln.jingshiai.data.local.AppSettings
import cn.edu.sicnu.cs.hln.jingshiai.data.local.SettingsManager
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

// 设置页状态：开关值来自 DataStore，Composable 不直接读写
class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsManager = SettingsManager.getInstance(application)

    val settings: StateFlow<AppSettings> = settingsManager.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AppSettings()
    )

    fun setShowConfidence(enabled: Boolean) {
        viewModelScope.launch { settingsManager.setShowConfidence(enabled) }
    }

    fun setVibrateOnSuccess(enabled: Boolean) {
        viewModelScope.launch { settingsManager.setVibrateOnSuccess(enabled) }
    }
}
