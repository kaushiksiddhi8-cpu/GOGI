package com.example.data

import com.example.model.ExplanationLevel
import com.example.model.ExplanationMode
import com.example.model.ExplanationResponse
import com.example.model.QuizQuestion

data class HistoryEntity(
    val id: String,
    val question: String,
    val levelId: String,
    val modeId: String,
    val quickAnswer: String,
    val easyExplanation: String,
    val example: String,
    val keyPointsJson: String,
    val quizQuestionJson: String?,
    val sourceBadge: String,
    val timestamp: Long
) {
    fun toExplanationResponse(): ExplanationResponse {
        val points = if (keyPointsJson.isBlank()) {
            emptyList()
        } else {
            keyPointsJson.split("|||").filter { it.isNotBlank() }
        }

        val allQuizQuestions = mutableListOf<QuizQuestion>()
        quizQuestionJson?.let { raw ->
            val questionBlocks = raw.split("###")
            for (block in questionBlocks) {
                val parts = block.split(";;;")
                if (parts.size >= 4) {
                    val q = parts[0]
                    val opts = parts[1].split("|||")
                    val ans = parts[2].toIntOrNull() ?: 0
                    val expl = parts[3]
                    allQuizQuestions.add(QuizQuestion(q, opts, ans, expl))
                }
            }
        }

        return ExplanationResponse(
            id = id,
            question = question,
            level = ExplanationLevel.fromId(levelId),
            mode = ExplanationMode.fromId(modeId),
            quickAnswer = quickAnswer,
            easyExplanation = easyExplanation,
            example = example,
            keyPoints = points,
            quizQuestion = allQuizQuestions.firstOrNull(),
            quizQuestions = allQuizQuestions,
            sourceBadge = sourceBadge,
            timestamp = timestamp
        )
    }

    companion object {
        fun fromExplanationResponse(res: ExplanationResponse): HistoryEntity {
            val keyPointsString = res.keyPoints.joinToString("|||")
            val questionsToSerialize = res.getResolvedQuizQuestions()
            val quizString = if (questionsToSerialize.isNotEmpty()) {
                questionsToSerialize.joinToString("###") { q ->
                    "${q.question};;;${q.options.joinToString("|||")};;;${q.correctIndex};;;${q.explanation}"
                }
            } else null

            return HistoryEntity(
                id = res.id,
                question = res.question,
                levelId = res.level.id,
                modeId = res.mode.id,
                quickAnswer = res.quickAnswer,
                easyExplanation = res.easyExplanation,
                example = res.example,
                keyPointsJson = keyPointsString,
                quizQuestionJson = quizString,
                sourceBadge = res.sourceBadge,
                timestamp = res.timestamp
            )
        }
    }
}
