package cn.edu.sicnu.cs.hln.jingshiai.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import cn.edu.sicnu.cs.hln.jingshiai.data.local.dao.GameRecordDao
import cn.edu.sicnu.cs.hln.jingshiai.data.local.dao.RecognitionDao
import cn.edu.sicnu.cs.hln.jingshiai.data.local.dao.UserDao
import cn.edu.sicnu.cs.hln.jingshiai.data.local.entity.GameRecordEntity
import cn.edu.sicnu.cs.hln.jingshiai.data.local.entity.RecognitionEntity
import cn.edu.sicnu.cs.hln.jingshiai.data.local.entity.UserEntity

/**
 * v1 -> v2：为个人记录增加可空 userId。
 *
 * 旧数据不设置默认用户，迁移后 user_id 保持 NULL，因此不会错误归属给
 * 后续注册或登录的任意账号。
 */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "ALTER TABLE recognition_record ADD COLUMN user_id INTEGER"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS index_recognition_record_user_id " +
                "ON recognition_record (user_id)"
        )

        db.execSQL("ALTER TABLE game_record ADD COLUMN user_id INTEGER")
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS index_game_record_user_id " +
                "ON game_record (user_id)"
        )
    }
}

@Database(
    entities = [
        RecognitionEntity::class,
        GameRecordEntity::class,
        UserEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class JingShiDatabase : RoomDatabase() {

    abstract fun recognitionDao(): RecognitionDao

    abstract fun gameRecordDao(): GameRecordDao

    abstract fun userDao(): UserDao

    companion object {
        private const val DB_NAME = "jingshi_ai.db"

        @Volatile
        private var instance: JingShiDatabase? = null

        fun getInstance(context: Context): JingShiDatabase =
            instance ?: synchronized(this) {
                instance ?: create(context).also { instance = it }
            }

        private fun create(context: Context): JingShiDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                JingShiDatabase::class.java,
                DB_NAME
            )
                .addMigrations(MIGRATION_1_2)
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        // 首次创建数据库时写入默认本地用户资料
                        db.execSQL(
                            "INSERT INTO user_profile (id, nickname, bio, created_at) " +
                                "VALUES (1, '净识用户', '让垃圾分类更简单', 0)"
                        )
                    }
                })
                .build()
    }
}
