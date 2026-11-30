package cn.edu.sicnu.cs.hln.jingshiai.game

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cn.edu.sicnu.cs.hln.jingshiai.data.local.JingShiDatabase
import cn.edu.sicnu.cs.hln.jingshiai.data.remote.GameApiClient
import cn.edu.sicnu.cs.hln.jingshiai.data.repository.JingShiRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * 一局游戏所处的阶段。
 */
enum class GamePhase {
    /** 首帧，尚未开始答题 */
    Idle,

    /** 答题中 */
    Playing,

    /** 本关通过，已解锁下一关 */
    Passed,

    /** 最后一关（困难）通过，全部通关 */
    AllPassed,

    /** 本关错误次数超过上限，整局失败 */
    Failed
}

/**
 * 游戏页的完整 UI 状态，Compose 只读这份状态渲染界面。
 */
data class GameUiState(
    val mode: GarbageMode = GarbageMode.EASY,
    /** 已解锁的最高关卡序号：0 简单、1 中等、2 困难 */
    val unlockedLevel: Int = 0,
    val score: Int = 0,
    val wrongCount: Int = 0,
    /** 已作答的题数，同时是题目的索引 */
    val answered: Int = 0,
    /** 当前待分类的卡片，结算时为 null */
    val current: GarbageItem? = null,
    val phase: GamePhase = GamePhase.Idle,
    /** 上一题的对错提示 */
    val feedback: String? = null,
    val lastCorrect: Boolean? = null
) {
    val totalCount: Int get() = mode.totalCount
    val wrongLimit: Int get() = mode.maxWrong
    val correctCount: Int get() = answered - wrongCount

    fun isLevelUnlocked(level: Int): Boolean = level <= unlockedLevel
}

/**
 * 垃圾分类游戏的业务状态机：
 * 抽题、判分、错误次数上限、顺序解锁、通关后写 Room。
 *
 * 解锁进度只存在内存里（任务要求：每次重新进入应用都从简单模式开始）。
 */
class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = JingShiRepository(JingShiDatabase.getInstance(application))

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    /** 当前一局的题目列表，按抽题顺序排列 */
    private var round: List<GarbageItem> = emptyList()

    init {
        startRound(GarbageMode.EASY)
    }

    /**
     * 开始某一关。未解锁的关卡直接忽略，由界面负责提示。
     */
    fun startRound(mode: GarbageMode) {
        if (!_uiState.value.isLevelUnlocked(mode.ordinal)) return

        // 先用本地题库立刻开局：后端没启动或断网时也能正常玩
        round = GarbageRepository.buildRound(mode)
        _uiState.value = _uiState.value.copy(
            mode = mode,
            score = 0,
            wrongCount = 0,
            answered = 0,
            current = round.firstOrNull(),
            phase = GamePhase.Playing,
            feedback = null,
            lastCorrect = null
        )

        // 再向后端要一局：成功且玩家还没开始答题时，用后端下发的题目替换
        viewModelScope.launch {
            val remote = GameApiClient.fetchRound(mode.name) ?: return@launch
            if (remote.size < mode.totalCount) return@launch
            val state = _uiState.value
            if (state.mode == mode && state.answered == 0 && state.phase == GamePhase.Playing) {
                round = remote
                _uiState.value = state.copy(current = remote.firstOrNull())
                Log.i(TAG, "题库来自后端：${remote.size} 题")
            }
        }
    }

    /**
     * 把当前卡片投进某一类垃圾桶。
     *
     * @param type 投放的桶类型，取值见 [GarbageType]
     */
    fun submit(type: Int) {
        val state = _uiState.value
        if (state.phase != GamePhase.Playing) return
        val item = state.current ?: return

        val correct = item.type == type
        val newScore = if (correct) state.score + SCORE_CORRECT else maxOf(0, state.score - SCORE_WRONG)
        val newWrong = state.wrongCount + if (correct) 0 else 1
        val newAnswered = state.answered + 1

        val feedback = if (correct) {
            "✅ 答对了！${item.name} 属于${GarbageType.displayName(item.type)}"
        } else {
            "❌ 答错了，${item.name} 应该放进${GarbageType.displayName(item.type)}"
        }

        // 错误次数超过本关额度：整局失败
        if (newWrong > state.mode.maxWrong) {
            _uiState.value = state.copy(
                score = newScore,
                wrongCount = newWrong,
                answered = newAnswered,
                current = null,
                phase = GamePhase.Failed,
                feedback = feedback,
                lastCorrect = false
            )
            saveRecord(newScore, newAnswered - newWrong, state.mode.totalCount)
            return
        }

        // 本关题目全部答完：通过，解锁下一关
        if (newAnswered >= state.mode.totalCount) {
            val allPassed = state.mode.next() == null
            val unlocked = minOf(state.mode.ordinal + 1, GarbageMode.entries.last().ordinal)
            _uiState.value = state.copy(
                score = newScore,
                wrongCount = newWrong,
                answered = newAnswered,
                current = null,
                phase = if (allPassed) GamePhase.AllPassed else GamePhase.Passed,
                unlockedLevel = maxOf(state.unlockedLevel, unlocked),
                feedback = feedback,
                lastCorrect = correct
            )
            saveRecord(newScore, newAnswered - newWrong, state.mode.totalCount)
            return
        }

        // 还有题目：换下一张卡片
        _uiState.value = state.copy(
            score = newScore,
            wrongCount = newWrong,
            answered = newAnswered,
            current = round.getOrNull(newAnswered),
            phase = GamePhase.Playing,
            feedback = feedback,
            lastCorrect = correct
        )
    }

    /** 本关失败后重来一局 */
    fun retry() {
        startRound(_uiState.value.mode)
    }

    /** 通过本关后进入下一关 */
    fun goNextLevel() {
        val next = _uiState.value.mode.next() ?: return
        startRound(next)
    }

    /** 全部通关后回到简单模式再玩一局 */
    fun replay() {
        startRound(GarbageMode.EASY)
    }

    /** 成绩入库，供"我的 - 游戏记录"读取 */
    private fun saveRecord(score: Int, correctCount: Int, totalCount: Int) {
        viewModelScope.launch {
            repository.addGameRecord(
                score = score,
                correctCount = correctCount,
                totalCount = totalCount
            )
        }
    }

    companion object {
        private const val TAG = "GameViewModel"

        /** 答对得分 */
        const val SCORE_CORRECT = 10

        /** 答错扣分，最低 0 分 */
        const val SCORE_WRONG = 5
    }
}
