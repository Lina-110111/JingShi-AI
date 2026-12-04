package cn.edu.sicnu.cs.hln.jingshiai.game

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cn.edu.sicnu.cs.hln.jingshiai.data.local.JingShiDatabase
import cn.edu.sicnu.cs.hln.jingshiai.data.local.SessionManager
import cn.edu.sicnu.cs.hln.jingshiai.data.remote.GameApiClient
import cn.edu.sicnu.cs.hln.jingshiai.data.repository.JingShiRepository
import cn.edu.sicnu.cs.hln.jingshiai.data.save.GameResult
import cn.edu.sicnu.cs.hln.jingshiai.data.save.PendingSave
import cn.edu.sicnu.cs.hln.jingshiai.data.save.PendingSaveStore
import cn.edu.sicnu.cs.hln.jingshiai.data.save.PendingSaveType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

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

    /** 三档全部完成，展示三轮得分结算 */
    Summary,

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
    val lastCorrect: Boolean? = null,
    /** 当前这一局唯一的保存标识，用于防止重复入库 */
    val saveToken: String = "",
    val isSaving: Boolean = false,
    val savedToken: String? = null,
    val loginRequestToken: String? = null,
    val saveError: String? = null,
    /** 本轮三档各自通关时的得分，用于全部通关后的结算展示 */
    val roundScores: Map<GarbageMode, Int> = emptyMap()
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
    private val sessionManager = SessionManager.getInstance(application)

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    /** 当前一局的题目列表，按抽题顺序排列 */
    private var round: List<GarbageItem> = emptyList()

    init {
        observeSaveCompletion()
    }

    /**
     * 点击"开始游戏"进入第一关。
     *
     * 进入游戏页时不再自动发牌，等玩家自己点开始，结算返回后也停在这个待开始状态。
     */
    fun startGame() {
        startRound(GarbageMode.EASY)
    }

    private fun observeSaveCompletion() {
        viewModelScope.launch {
            PendingSaveStore.events.collectLatest { event ->
                if (
                    event.type == PendingSaveType.Game &&
                    event.token == _uiState.value.saveToken
                ) {
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            savedToken = event.token,
                            loginRequestToken = null,
                            saveError = null
                        )
                    }
                }
            }
        }
    }

    /**
     * 开始某一关。未解锁的关卡直接忽略，由界面负责提示。
     */
    fun startRound(mode: GarbageMode) {
        if (!_uiState.value.isLevelUnlocked(mode.ordinal)) return
        PendingSaveStore.discard(PendingSaveType.Game)

        val context = getApplication<Application>()
        val used = GameRoundUsage.usedNames(context)
        val result = GarbageRepository.buildRound(mode, used, GameApiClient.pool)

        if (result.reset) {
            Log.i(TAG, "本轮 120 题已抽完，自动开启新一轮")
        } else {
            Log.i(TAG, "本局 ${result.items.size} 题，本轮已抽 ${result.usedNames.size}/120")
        }
        Log.i(TAG, "本局题目：${result.items.joinToString("、") { it.name }}")
        GameRoundUsage.save(context, result.usedNames)
        round = result.items

        _uiState.value = _uiState.value.copy(
            mode = mode,
            score = 0,
            wrongCount = 0,
            answered = 0,
            current = round.firstOrNull(),
            phase = GamePhase.Playing,
            feedback = null,
            lastCorrect = null,
            saveToken = UUID.randomUUID().toString(),
            isSaving = false,
            savedToken = null,
            loginRequestToken = null,
            saveError = null
        )

        // 后台刷新一次后端全量题库，供下一次开局抽题时使用，失败则继续用本地题库
        viewModelScope.launch { GameApiClient.refreshPool() }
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
                lastCorrect = correct,
                roundScores = state.roundScores + (state.mode to newScore)
            )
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

    /** 全部通关后选择"再来一局"：重玩当前（困难）模式 */
    fun replay() {
        startRound(_uiState.value.mode)
    }

    /**
     * 全部通关后选择"结束并结算"：展示本轮三档得分。
     */
    fun finishGame() {
        val state = _uiState.value
        if (state.phase != GamePhase.AllPassed) return
        _uiState.value = state.copy(phase = GamePhase.Summary, current = null)
    }

    /**
     * 结算确认后回到游戏起始界面：简单模式、后两档重新上锁。
     */
    fun backToStart() {
        PendingSaveStore.discard(PendingSaveType.Game)
        round = emptyList()
        _uiState.value = GameUiState(
            mode = GarbageMode.EASY,
            unlockedLevel = 0,
            phase = GamePhase.Idle,
            saveToken = UUID.randomUUID().toString()
        )
    }

    /**
     * 手动保存本局成绩。游客先暂存并请求登录，登录成功后自动补存。
     */
    fun saveCurrentResult() {
        val result = currentGameResult() ?: return
        val state = _uiState.value
        if (state.isSaving || state.savedToken == result.token) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSaving = true,
                    loginRequestToken = null,
                    saveError = null
                )
            }

            val session = sessionManager.currentSession()
            val userId = session?.userId
            if (userId == null) {
                PendingSaveStore.stage(PendingSave.Game(result))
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
                repository.addGameRecord(
                    userId = userId,
                    score = result.score,
                    correctCount = result.correctCount,
                    totalCount = result.totalCount
                )
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        savedToken = result.token,
                        saveError = null
                    )
                }
                PendingSaveStore.notifyCompleted(
                    token = result.token,
                    type = PendingSaveType.Game
                )
                // 本地已保存成功，再把这一局同步到后端 MySQL；失败只记日志，不干扰玩家
                session?.accessToken?.let { token ->
                    GameApiClient.submitRecord(
                        mode = state.mode.name,
                        score = result.score,
                        correctCount = result.correctCount,
                        totalCount = result.totalCount,
                        token = token
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        saveError = "保存失败，请稍后重试"
                    )
                }
            }
        }
    }

    fun consumeLoginRequest() {
        _uiState.update { it.copy(loginRequestToken = null) }
    }

    private fun currentGameResult(): GameResult? {
        val state = _uiState.value
        if (
            state.phase != GamePhase.Passed &&
            state.phase != GamePhase.AllPassed &&
            state.phase != GamePhase.Failed
        ) {
            return null
        }
        return GameResult(
            token = state.saveToken,
            score = state.score,
            correctCount = state.correctCount,
            totalCount = state.totalCount
        )
    }

    companion object {
        private const val TAG = "GameViewModel"

        /** 答对得分 */
        const val SCORE_CORRECT = 10

        /** 答错扣分，最低 0 分 */
        const val SCORE_WRONG = 5
    }
}
