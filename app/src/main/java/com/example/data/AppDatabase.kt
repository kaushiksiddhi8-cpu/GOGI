package com.example.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

class AppDatabase private constructor(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DATABASE_NAME, null, DATABASE_VERSION) {

    private val historyFlow = MutableStateFlow<List<HistoryEntity>>(emptyList())
    private val daoImpl = SqliteHistoryDao()

    init {
        historyFlow.value = queryAllSync()
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_NAME (
                id TEXT PRIMARY KEY NOT NULL,
                question TEXT NOT NULL,
                levelId TEXT NOT NULL,
                modeId TEXT NOT NULL,
                quickAnswer TEXT NOT NULL,
                easyExplanation TEXT NOT NULL,
                example TEXT NOT NULL,
                keyPointsJson TEXT NOT NULL,
                quizQuestionJson TEXT,
                sourceBadge TEXT NOT NULL,
                timestamp INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_NAME")
        onCreate(db)
    }

    fun historyDao(): HistoryDao = daoImpl

    @Synchronized
    private fun queryAllSync(): List<HistoryEntity> {
        val result = mutableListOf<HistoryEntity>()
        val db = readableDatabase
        db.query(
            TABLE_NAME,
            null,
            null,
            null,
            null,
            null,
            "timestamp DESC"
        ).use { cursor ->
            val idIdx = cursor.getColumnIndexOrThrow("id")
            val questionIdx = cursor.getColumnIndexOrThrow("question")
            val levelIdIdx = cursor.getColumnIndexOrThrow("levelId")
            val modeIdIdx = cursor.getColumnIndexOrThrow("modeId")
            val quickAnswerIdx = cursor.getColumnIndexOrThrow("quickAnswer")
            val easyExplanationIdx = cursor.getColumnIndexOrThrow("easyExplanation")
            val exampleIdx = cursor.getColumnIndexOrThrow("example")
            val keyPointsJsonIdx = cursor.getColumnIndexOrThrow("keyPointsJson")
            val quizQuestionJsonIdx = cursor.getColumnIndexOrThrow("quizQuestionJson")
            val sourceBadgeIdx = cursor.getColumnIndexOrThrow("sourceBadge")
            val timestampIdx = cursor.getColumnIndexOrThrow("timestamp")

            while (cursor.moveToNext()) {
                result.add(
                    HistoryEntity(
                        id = cursor.getString(idIdx),
                        question = cursor.getString(questionIdx),
                        levelId = cursor.getString(levelIdIdx),
                        modeId = cursor.getString(modeIdIdx),
                        quickAnswer = cursor.getString(quickAnswerIdx),
                        easyExplanation = cursor.getString(easyExplanationIdx),
                        example = cursor.getString(exampleIdx),
                        keyPointsJson = cursor.getString(keyPointsJsonIdx),
                        quizQuestionJson = if (cursor.isNull(quizQuestionJsonIdx)) null else cursor.getString(quizQuestionJsonIdx),
                        sourceBadge = cursor.getString(sourceBadgeIdx),
                        timestamp = cursor.getLong(timestampIdx)
                    )
                )
            }
        }
        return result
    }

    private inner class SqliteHistoryDao : HistoryDao {
        override suspend fun insert(entity: HistoryEntity) = withContext(Dispatchers.IO) {
            synchronized(this@AppDatabase) {
                val values = ContentValues().apply {
                    put("id", entity.id)
                    put("question", entity.question)
                    put("levelId", entity.levelId)
                    put("modeId", entity.modeId)
                    put("quickAnswer", entity.quickAnswer)
                    put("easyExplanation", entity.easyExplanation)
                    put("example", entity.example)
                    put("keyPointsJson", entity.keyPointsJson)
                    if (entity.quizQuestionJson != null) {
                        put("quizQuestionJson", entity.quizQuestionJson)
                    } else {
                        putNull("quizQuestionJson")
                    }
                    put("sourceBadge", entity.sourceBadge)
                    put("timestamp", entity.timestamp)
                }
                writableDatabase.insertWithOnConflict(TABLE_NAME, null, values, SQLiteDatabase.CONFLICT_REPLACE)
                historyFlow.value = queryAllSync()
            }
        }

        override fun getAllHistory(): Flow<List<HistoryEntity>> = historyFlow.asStateFlow()

        override suspend fun deleteById(id: String) = withContext(Dispatchers.IO) {
            synchronized(this@AppDatabase) {
                writableDatabase.delete(TABLE_NAME, "id = ?", arrayOf(id))
                historyFlow.value = queryAllSync()
            }
        }

        override suspend fun clearAll() = withContext(Dispatchers.IO) {
            synchronized(this@AppDatabase) {
                writableDatabase.delete(TABLE_NAME, null, null)
                historyFlow.value = emptyList()
            }
        }
    }

    companion object {
        private const val DATABASE_NAME = "explainit_database"
        private const val DATABASE_VERSION = 1
        private const val TABLE_NAME = "question_history"

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = AppDatabase(context.applicationContext)
                INSTANCE = instance
                instance
            }
        }
    }
}
