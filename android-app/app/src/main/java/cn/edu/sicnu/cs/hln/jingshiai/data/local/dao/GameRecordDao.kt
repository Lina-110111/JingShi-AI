package cn.edu.sicnu.cs.hln.jingshiai.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import cn.edu.sicnu.cs.hln.jingshiai.data.local.entity.GameRecordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface GameRecordDao {

    @Insert
    suspend fun insert(record: GameRecordEntity): Long

    // 只读取当前用户自己的游戏记录
    @Query(
        "SELECT * FROM game_record " +
            "WHERE user_id = :userId ORDER BY created_at DESC"
    )
    fun observeAllForUser(userId: Long): Flow<List<GameRecordEntity>>

    // 只统计当前用户自己的游戏次数
    @Query("SELECT COUNT(*) FROM game_record WHERE user_id = :userId")
    fun observeCountForUser(userId: Long): Flow<Int>

    // 当前用户的个人最高分；没有记录时返回 0
    @Query(
        "SELECT COALESCE(MAX(score), 0) FROM game_record " +
            "WHERE user_id = :userId"
    )
    fun observeHighestScoreForUser(userId: Long): Flow<Int>

    @Query("DELETE FROM game_record WHERE user_id = :userId")
    suspend fun clearForUser(userId: Long)
}
