package cn.edu.sicnu.cs.hln.jingshiai.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import cn.edu.sicnu.cs.hln.jingshiai.data.local.entity.RecognitionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RecognitionDao {

    @Insert
    suspend fun insert(record: RecognitionEntity): Long

    // 只读取当前用户自己的识别历史
    @Query(
        "SELECT * FROM recognition_record " +
            "WHERE user_id = :userId ORDER BY created_at DESC"
    )
    fun observeAllForUser(userId: Long): Flow<List<RecognitionEntity>>

    // 只统计当前用户自己的识别次数
    @Query(
        "SELECT COUNT(*) FROM recognition_record WHERE user_id = :userId"
    )
    fun observeCountForUser(userId: Long): Flow<Int>

    @Query("DELETE FROM recognition_record WHERE user_id = :userId")
    suspend fun clearForUser(userId: Long)
}
