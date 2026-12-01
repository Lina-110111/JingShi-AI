package cn.edu.sicnu.cs.hln.jingshiai.data.save

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

data class RecognitionResult(
    val token: String,
    val objectName: String,
    val category: String,
    val confidence: Float
)

data class GameResult(
    val token: String,
    val score: Int,
    val correctCount: Int,
    val totalCount: Int
)

enum class PendingSaveType {
    Recognition,
    Game
}

sealed interface PendingSave {
    val token: String
    val type: PendingSaveType

    data class Recognition(val result: RecognitionResult) : PendingSave {
        override val token: String get() = result.token
        override val type: PendingSaveType = PendingSaveType.Recognition
    }

    data class Game(val result: GameResult) : PendingSave {
        override val token: String get() = result.token
        override val type: PendingSaveType = PendingSaveType.Game
    }
}

data class SaveCompletedEvent(
    val token: String,
    val type: PendingSaveType,
    val autoSaved: Boolean = false
)

/**
 * 保存失败或需要登录时暂存当前结果，避免用户重新识别或重新游戏。
 *
 * 这里只保留最近一次待保存结果；登录成功后会消费一次并写入 Room。
 */
object PendingSaveStore {

    private val lock = Any()
    private var pendingSave: PendingSave? = null

    private val _events = MutableSharedFlow<SaveCompletedEvent>(
        extraBufferCapacity = 8
    )
    val events = _events.asSharedFlow()

    fun stage(save: PendingSave) {
        synchronized(lock) {
            pendingSave = save
        }
    }

    fun peek(): PendingSave? = synchronized(lock) {
        pendingSave
    }

    fun take(): PendingSave? = synchronized(lock) {
        pendingSave.also { pendingSave = null }
    }

    fun restoreIfEmpty(save: PendingSave) {
        synchronized(lock) {
            if (pendingSave == null) {
                pendingSave = save
            }
        }
    }

    fun discard(type: PendingSaveType) {
        synchronized(lock) {
            if (pendingSave?.type == type) {
                pendingSave = null
            }
        }
    }

    fun discard(token: String) {
        synchronized(lock) {
            if (pendingSave?.token == token) {
                pendingSave = null
            }
        }
    }

    fun notifyCompleted(
        token: String,
        type: PendingSaveType,
        autoSaved: Boolean = false
    ) {
        _events.tryEmit(
            SaveCompletedEvent(
                token = token,
                type = type,
                autoSaved = autoSaved
            )
        )
    }

    fun clear() {
        synchronized(lock) {
            pendingSave = null
        }
    }
}
