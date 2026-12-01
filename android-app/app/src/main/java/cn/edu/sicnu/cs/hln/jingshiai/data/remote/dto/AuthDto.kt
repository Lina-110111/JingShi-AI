package cn.edu.sicnu.cs.hln.jingshiai.data.remote.dto

import com.google.gson.annotations.SerializedName

// 后端统一响应结构：{ "success": true, "data": {...}, "message": "..." }
data class ApiResponse<T>(
    val success: Boolean,
    val data: T?,
    val message: String?
)

// 登录、注册请求体
data class AuthRequest(
    val username: String,
    val password: String
)

// 登录、注册成功后的会话数据
data class AuthData(
    @SerializedName("user_id")
    val userId: Long,
    val username: String,
    val nickname: String,
    @SerializedName("access_token")
    val accessToken: String,
    @SerializedName("token_type")
    val tokenType: String
)

// GET /api/v1/auth/me 返回的当前用户信息
data class UserProfile(
    @SerializedName("user_id")
    val userId: Long,
    val username: String,
    val nickname: String
)

// 后端错误响应兜底解析：兼容项目约定的 message 与常见框架的 detail 字段
data class ApiErrorBody(
    val message: String?,
    val detail: String?
)
