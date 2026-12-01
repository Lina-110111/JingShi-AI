package cn.edu.sicnu.cs.hln.jingshiai.data.repository

import cn.edu.sicnu.cs.hln.jingshiai.data.local.JingShiDatabase
import cn.edu.sicnu.cs.hln.jingshiai.data.local.entity.GameRecordEntity
import cn.edu.sicnu.cs.hln.jingshiai.data.local.entity.RecognitionEntity
import cn.edu.sicnu.cs.hln.jingshiai.data.local.entity.UserEntity
import cn.edu.sicnu.cs.hln.jingshiai.data.model.Stats
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

// 统一的数据访问入口：页面只与 Repository 交互，不直接操作 DAO
class JingShiRepository(private val database: JingShiDatabase) {

    // 当前用户的识别次数、游戏完成次数和个人最高分
    fun observeStats(userId: Long): Flow<Stats> = combine(
        database.recognitionDao().observeCountForUser(userId),
        database.gameRecordDao().observeCountForUser(userId),
        database.gameRecordDao().observeHighestScoreForUser(userId)
    ) { recognitionCount, gameCount, highestGameScore ->
        Stats(
            recognitionCount = recognitionCount,
            gameCount = gameCount,
            highestGameScore = highestGameScore
        )
    }

    fun observeUser(): Flow<UserEntity?> = database.userDao().observeUser()

    fun observeRecognitionHistory(userId: Long): Flow<List<RecognitionEntity>> =
        database.recognitionDao().observeAllForUser(userId)

    fun observeGameHistory(userId: Long): Flow<List<GameRecordEntity>> =
        database.gameRecordDao().observeAllForUser(userId)

    // 识别成功后写入识别记录
    suspend fun addRecognition(
        userId: Long,
        objectName: String,
        category: String,
        confidence: Float
    ) {
        require(userId > 0L) { "识别记录必须关联有效用户" }
        database.recognitionDao().insert(
            RecognitionEntity(
                userId = userId,
                objectName = objectName,
                category = category,
                confidence = confidence,
                createdAt = System.currentTimeMillis()
            )
        )
    }

    // 完成一局游戏后写入成绩
    suspend fun addGameRecord(
        userId: Long,
        score: Int,
        correctCount: Int,
        totalCount: Int
    ) {
        require(userId > 0L) { "游戏记录必须关联有效用户" }
        database.gameRecordDao().insert(
            GameRecordEntity(
                userId = userId,
                score = score,
                correctCount = correctCount,
                totalCount = totalCount,
                createdAt = System.currentTimeMillis()
            )
        )
    }
}
