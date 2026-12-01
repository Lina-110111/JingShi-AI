package cn.edu.sicnu.cs.hln.jingshiai.ui.screens

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cn.edu.sicnu.cs.hln.jingshiai.data.local.JingShiDatabase
import cn.edu.sicnu.cs.hln.jingshiai.data.local.SessionManager
import cn.edu.sicnu.cs.hln.jingshiai.data.local.entity.GameRecordEntity
import cn.edu.sicnu.cs.hln.jingshiai.data.repository.JingShiRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

// 游戏记录：观察 Room 中按时间倒序的成绩
class GameHistoryViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = JingShiRepository(JingShiDatabase.getInstance(application))
    private val sessionManager = SessionManager.getInstance(application)

    val records: StateFlow<List<GameRecordEntity>> = sessionManager.session
        .map { session -> session?.userId }
        .distinctUntilChanged()
        .flatMapLatest { userId ->
            if (userId == null) {
                flowOf(emptyList())
            } else {
                repository.observeGameHistory(userId)
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )
}
