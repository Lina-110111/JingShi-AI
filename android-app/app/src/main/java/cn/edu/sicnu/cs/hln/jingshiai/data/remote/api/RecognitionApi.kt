package cn.edu.sicnu.cs.hln.jingshiai.data.remote.api

import cn.edu.sicnu.cs.hln.jingshiai.data.remote.dto.ApiResponse
import cn.edu.sicnu.cs.hln.jingshiai.data.remote.dto.PredictData
import okhttp3.MultipartBody
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part

// 垃圾图片识别接口，字段名必须与后端保持一致（file）
interface RecognitionApi {

    @Multipart
    @POST("api/v1/recognition/predict")
    suspend fun predict(@Part file: MultipartBody.Part): ApiResponse<PredictData>
}
