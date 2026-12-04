package cn.edu.sicnu.cs.hln.jingshiai.data.remote

import android.util.Log
import cn.edu.sicnu.cs.hln.jingshiai.game.GarbageItem
import cn.edu.sicnu.cs.hln.jingshiai.game.GarbageRepository
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * 题库接口的 Retrofit 客户端。
 *
 * 独立命名，不与队友的 RetrofitClient 重名，合并分支时不会撞文件。
 */
object GameApiClient {

    private const val TAG = "GameApiClient"

    /**
     * 后端地址：
     * - Android 模拟器访问本机电脑：http://10.0.2.2:8084/
     * - 真机同局域网：改成电脑的局域网 IP，例如 http://192.168.1.10:8084/
     */
    const val BASE_URL = "http://10.0.2.2:8084/"

    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build()
    }

    private val retrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    val api: GameApi by lazy { retrofit.create(GameApi::class.java) }

    /**
     * 拉取一局题目。
     *
     * 后端没启动、网络不通、返回异常时统一返回 null，
     * 由调用方回退到本地题库，保证游戏始终能开。
     */
    suspend fun fetchRound(mode: String): List<GarbageItem>? = runCatching {
        api.round(mode).data.items.map { it.toGarbageItem() }
    }.onFailure {
        Log.w(TAG, "拉取题库失败，回退本地题库：${it.message}")
    }.getOrNull()

    /** 后端下发的全量题库缓存；为空时回退到本地 120 条 */
    @Volatile
    private var cachedPool: List<GarbageItem>? = null

    /** 当前可用的抽题池：优先使用后端全量题库，失败回退本地 */
    val pool: List<GarbageItem> get() = cachedPool ?: GarbageRepository.allItems

    /**
     * 拉取并缓存一份全量题库，供本地按"本轮已抽过"去重时抽题。
     *
     * 不直接决定本局题目，只更新抽题池，因此失败也不影响游戏开始。
     */
    suspend fun refreshPool(): List<GarbageItem>? = runCatching {
        api.list().data.items.map { it.toGarbageItem() }
    }.onSuccess {
        if (it.size >= GarbageRepository.totalQuestionCount) {
            cachedPool = it
            Log.i(TAG, "题库来自后端：全量 ${it.size} 条")
        } else {
            Log.w(TAG, "后端题库只有 ${it.size} 条，少于本地 120 条，继续用本地题库")
        }
    }.onFailure {
        Log.w(TAG, "全量题库拉取失败，使用本地题库：${it.message}")
    }.getOrNull()

    /**
     * 把一局成绩同步到后端 MySQL。
     *
     * 本地 Room 已经保存成功才会调用这里，所以失败只记日志：
     * 后端没启动、未登录、令牌过期都不影响本地成绩记录。
     */
    suspend fun submitRecord(
        mode: String,
        score: Int,
        correctCount: Int,
        totalCount: Int,
        token: String
    ): Boolean = runCatching {
        api.saveRecord(
            authorization = "Bearer $token",
            body = SaveRecordRequestDto(
                mode = mode,
                score = score,
                correctCount = correctCount,
                totalCount = totalCount
            )
        ).success
    }.onSuccess {
        Log.i(TAG, "成绩已同步后端：$mode $score 分")
    }.onFailure {
        Log.w(TAG, "成绩同步后端失败，仅保留本地记录：${it.message}")
    }.getOrDefault(false)
}

