package cn.edu.sicnu.cs.hln.jingshiai.data.remote.api

import cn.edu.sicnu.cs.hln.jingshiai.data.remote.dto.ApiResponse
import cn.edu.sicnu.cs.hln.jingshiai.data.remote.dto.AuthData
import cn.edu.sicnu.cs.hln.jingshiai.data.remote.dto.AuthRequest
import cn.edu.sicnu.cs.hln.jingshiai.data.remote.dto.UserProfile
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST

// 认证相关接口，路径与后端 /api/v1/auth/* 约定保持一致
interface AuthApi {

    @POST("api/v1/auth/register")
    suspend fun register(@Body body: AuthRequest): ApiResponse<AuthData>

    @POST("api/v1/auth/login")
    suspend fun login(@Body body: AuthRequest): ApiResponse<AuthData>

    // 使用 Bearer Token 校验当前会话并获取用户信息
    @GET("api/v1/auth/me")
    suspend fun me(@Header("Authorization") authorization: String): ApiResponse<UserProfile>
}
