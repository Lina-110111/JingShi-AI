package cn.edu.sicnu.cs.hln.jingshiai.data.remote

import cn.edu.sicnu.cs.hln.jingshiai.game.GarbageItem
import com.google.gson.annotations.SerializedName
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * 后端题库接口，对应 FastAPI 里 /api/v1/garbage 下的两个接口。
 *
 * 后端的 category 就是 [GarbageItem.type]（0-3），level 同名，
 * image_key 对应 trash_<image_key>.png，本地拿不到图片时界面仍用 emoji。
 */
interface GameApi {

    /** 按难度随机抽一局题：EASY 8 题 / NORMAL 12 题 / HARD 16 题 */
    @GET("api/v1/garbage/round")
    suspend fun round(@Query("mode") mode: String): RoundResponse

    /** 全部题库，可选按分类、难度筛选 */
    @GET("api/v1/garbage/list")
    suspend fun list(@Query("category") category: Int? = null, @Query("level") level: Int? = null): ListResponse
}

data class GarbageItemDto(
    val id: Int,
    val name: String,
    val emoji: String,
    val category: Int,
    val level: Int,
    @SerializedName("image_key") val imageKey: String = ""
) {
    /** 转成游戏页使用的本地模型，category 对应 type */
    fun toGarbageItem(): GarbageItem = GarbageItem(
        name = name,
        emoji = emoji,
        type = category,
        level = level,
        imageKey = imageKey
    )
}

data class RoundData(
    val mode: String,
    @SerializedName("total_count") val totalCount: Int,
    val items: List<GarbageItemDto>
)

data class RoundResponse(
    val success: Boolean,
    val message: String,
    val data: RoundData
)

data class GarbageListData(
    val total: Int,
    val items: List<GarbageItemDto>
)

data class ListResponse(
    val success: Boolean,
    val message: String,
    val data: GarbageListData
)
