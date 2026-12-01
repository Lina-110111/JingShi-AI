package cn.edu.sicnu.cs.hln.jingshiai.data.remote.dto

import com.google.gson.annotations.SerializedName

// POST /api/v1/recognition/predict 返回的识别结果
data class PredictData(
    // 预测类别：可回收物 / 有害垃圾 / 厨余垃圾 / 其他垃圾
    val category: String,
    // 该类别置信度，0~1
    val confidence: Double,
    // 四类概率分布，字段名即类别名
    val probabilities: Map<String, Double>?,
    // 模型推理耗时（毫秒）
    @SerializedName("latency_ms")
    val latencyMs: Double?,
    // 按类别给出的投放建议
    val suggestion: String
)
