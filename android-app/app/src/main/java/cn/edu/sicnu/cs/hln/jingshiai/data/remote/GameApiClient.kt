package cn.edu.sicnu.cs.hln.jingshiai.data.remote

import android.util.Log
import cn.edu.sicnu.cs.hln.jingshiai.game.GarbageItem
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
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
            .addInterceptor(
                HttpLoggingInterceptor().apply {
                    level = HttpLoggingInterceptor.Level.BASIC
                }
            )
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
}
