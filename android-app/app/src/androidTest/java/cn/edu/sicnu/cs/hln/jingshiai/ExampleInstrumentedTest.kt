package cn.edu.sicnu.cs.hln.jingshiai

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4
import cn.edu.sicnu.cs.hln.jingshiai.data.local.JingShiDatabase
import cn.edu.sicnu.cs.hln.jingshiai.data.local.entity.GameRecordEntity
import cn.edu.sicnu.cs.hln.jingshiai.data.local.entity.RecognitionEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

import org.junit.Test
import org.junit.runner.RunWith

import org.junit.Assert.*

/**
 * Instrumented test, which will execute on an Android device.
 *
 * See [testing documentation](http://d.android.com/tools/testing).
 */
@RunWith(AndroidJUnit4::class)
class ExampleInstrumentedTest {
    @Test
    fun useAppContext() {
        // Context of the app under test.
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        assertEquals("cn.edu.sicnu.cs.hln.jingshiai", appContext.packageName)
    }

    @Test
    fun recordsAndCountsOnlyIncludeCurrentUser() = runBlocking {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.inMemoryDatabaseBuilder(
            appContext,
            JingShiDatabase::class.java
        ).build()

        try {
            database.recognitionDao().insert(
                RecognitionEntity(
                    userId = USER_A,
                    objectName = "用户A记录",
                    category = "可回收物",
                    confidence = 0.9f,
                    createdAt = 1L
                )
            )
            database.recognitionDao().insert(
                RecognitionEntity(
                    userId = USER_B,
                    objectName = "用户B记录",
                    category = "其他垃圾",
                    confidence = 0.8f,
                    createdAt = 2L
                )
            )
            database.recognitionDao().insert(
                RecognitionEntity(
                    userId = null,
                    objectName = "旧版无归属记录",
                    category = "厨余垃圾",
                    confidence = 0.7f,
                    createdAt = 3L
                )
            )

            database.gameRecordDao().insert(
                GameRecordEntity(
                    userId = USER_A,
                    score = 20,
                    correctCount = 2,
                    totalCount = 2,
                    createdAt = 4L
                )
            )
            database.gameRecordDao().insert(
                GameRecordEntity(
                    userId = USER_B,
                    score = 30,
                    correctCount = 3,
                    totalCount = 3,
                    createdAt = 5L
                )
            )
            database.gameRecordDao().insert(
                GameRecordEntity(
                    userId = USER_A,
                    score = 35,
                    correctCount = 4,
                    totalCount = 4,
                    createdAt = 6L
                )
            )

            val userARecognition =
                database.recognitionDao().observeAllForUser(USER_A).first()
            val userBRecognition =
                database.recognitionDao().observeAllForUser(USER_B).first()
            val userAGames =
                database.gameRecordDao().observeAllForUser(USER_A).first()
            val userBGames =
                database.gameRecordDao().observeAllForUser(USER_B).first()

            assertEquals(
                listOf("用户A记录"),
                userARecognition.map { it.objectName }
            )
            assertEquals(
                listOf("用户B记录"),
                userBRecognition.map { it.objectName }
            )
            assertEquals(
                1,
                database.recognitionDao()
                    .observeCountForUser(USER_A)
                    .first()
            )
            assertEquals(
                2,
                database.gameRecordDao()
                    .observeCountForUser(USER_A)
                    .first()
            )
            assertEquals(
                35,
                database.gameRecordDao()
                    .observeHighestScoreForUser(USER_A)
                    .first()
            )
            assertEquals(
                30,
                database.gameRecordDao()
                    .observeHighestScoreForUser(USER_B)
                    .first()
            )
            assertEquals(listOf(35, 20), userAGames.map { it.score })
            assertEquals(listOf(30), userBGames.map { it.score })
        } finally {
            database.close()
        }
    }

    private companion object {
        const val USER_A = 101L
        const val USER_B = 202L
    }
}
