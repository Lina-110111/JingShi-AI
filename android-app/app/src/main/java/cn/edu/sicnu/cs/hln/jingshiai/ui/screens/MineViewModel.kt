package cn.edu.sicnu.cs.hln.jingshiai.ui.screens

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cn.edu.sicnu.cs.hln.jingshiai.data.local.JingShiDatabase
import cn.edu.sicnu.cs.hln.jingshiai.data.local.SessionManager
import cn.edu.sicnu.cs.hln.jingshiai.data.local.entity.GameRecordEntity
import cn.edu.sicnu.cs.hln.jingshiai.data.local.entity.RecognitionEntity
import cn.edu.sicnu.cs.hln.jingshiai.data.model.Stats
import cn.edu.sicnu.cs.hln.jingshiai.data.repository.JingShiRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class MineUiState(
    val stats: Stats = Stats(),
    val recognitionRecords: List<RecognitionEntity> = emptyList(),
    val gameRecords: List<GameRecordEntity> = emptyList()
)

// “我的”页面：当前账号的真实统计与个人记录
class MineViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = JingShiRepository(JingShiDatabase.getInstance(application))
    private val sessionManager = SessionManager.getInstance(application)

    val uiState: StateFlow<MineUiState> = sessionManager.session
        .map { session -> session?.userId }
        .distinctUntilChanged()
        .flatMapLatest { userId ->
            if (userId == null) {
                flowOf(MineUiState())
            } else {
                combine(
                    repository.observeStats(userId),
                    repository.observeRecognitionHistory(userId),
                    repository.observeGameHistory(userId)
                ) { stats, recognitionRecords, gameRecords ->
                    MineUiState(
                        stats = stats,
                        recognitionRecords = recognitionRecords,
                        gameRecords = gameRecords
                    )
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = MineUiState()
        )
}
