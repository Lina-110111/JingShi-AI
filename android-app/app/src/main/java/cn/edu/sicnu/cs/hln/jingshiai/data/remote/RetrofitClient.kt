package cn.edu.sicnu.cs.hln.jingshiai.data.remote

import cn.edu.sicnu.cs.hln.jingshiai.data.remote.api.AuthApi
import cn.edu.sicnu.cs.hln.jingshiai.data.remote.api.RecognitionApi
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

// 统一网络客户端：模拟器通过 192.168.43.24 访问电脑本机的 8084 端口后端
object RetrofitClient {

    private const val BASE_URL = "http://192.168.43.24:8084/"

    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    private val retrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    val authApi: AuthApi by lazy { retrofit.create(AuthApi::class.java) }

    val recognitionApi: RecognitionApi by lazy { retrofit.create(RecognitionApi::class.java) }
}
