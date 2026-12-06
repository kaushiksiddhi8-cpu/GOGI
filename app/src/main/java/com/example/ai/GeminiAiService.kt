package com.example.ai

import android.content.Context
import android.util.Log
import com.example.BuildConfig
import com.example.model.AiSource
import com.example.model.ExplanationLevel
import com.example.model.ExplanationMode
import com.example.model.ExplanationResponse
import com.example.model.GeneratedQuestionPaper
import com.example.model.PaperQuestion
import com.example.model.PaperSection
import com.example.model.QuestionPaperConfig
import com.example.model.QuestionPaperSectionType
import com.example.model.QuizQuestion
import com.example.util.UserPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.TimeUnit

/**
 * GeminiAiService handles communication with Google Gemini Generative AI models
 * (gemini-3.5-flash and gemini-3.1-pro-preview) and provides seamless fallback
 * to the built-in Gemini Adaptive Engine.
 *
 * HOW IT CONNECTS TO GEMINI:
 * 1. AI Studio Secrets panel: injects GEMINI_API_KEY into BuildConfig.GEMINI_API_KEY.
 * 2. In-App Key Configuration: Users can also enter and validate their Gemini API key
 *    directly inside the app Settings UI (stored safely in UserPreferences).
 * 3. Endpoint used:
 *    https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent?key={API_KEY}
 */
class GeminiAiService(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    companion object {
        private const val TAG = "GeminiAiService"
        private const val GEMINI_BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models"
    }

    suspend fun validateApiKey(apiKey: String): Result<String> = withContext(Dispatchers.IO) {
        val trimmed = apiKey.trim()
        if (trimmed.isBlank() || trimmed == "MY_GEMINI_API_KEY") {
            return@withContext Result.failure(IllegalArgumentException("Please enter a non-empty Gemini API key."))
        }

        try {
            val testJson = JSONObject().apply {
                val contents = JSONArray().apply {
                    put(JSONObject().apply {
                        put("parts", JSONArray().apply {
                            put(JSONObject().apply { put("text", "Hello, please confirm you are working.") })
                        })
                    })
                }
                put("contents", contents)
            }

            val url = "$GEMINI_BASE_URL/gemini-3.5-flash:generateContent?key=$trimmed"
            val body = testJson.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
            val request = Request.Builder().url(url).post(body).build()

            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    Result.success("Connection successful! Gemini 3.5 Flash is ready.")
                } else {
                    val errorBody = response.body?.string().orEmpty()
                    Result.failure(Exception("API Error (${response.code}): $errorBody"))
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getExplanation(
        query: String,
        level: ExplanationLevel,
        mode: ExplanationMode,
        actionModifier: String? = null,
        targetSource: AiSource = UserPreferences.getSelectedAiSource(context)
    ): ExplanationResponse = withContext(Dispatchers.IO) {
        val customKey = UserPreferences.getCustomApiKey(context)
        val buildKey = try {
            BuildConfig.GEMINI_API_KEY
        } catch (e: Exception) {
            ""
        }

        val effectiveApiKey = if (customKey.isNotBlank()) customKey else buildKey
        val hasValidKey = effectiveApiKey.isNotBlank() &&
                effectiveApiKey != "MY_GEMINI_API_KEY" &&
                !effectiveApiKey.contains("PLACEHOLDER")

        // If user explicitly chose Gemini Style Engine or has no key, resolve via math/curated topics + free live lookup
        if (targetSource == AiSource.GEMINI_STYLE_ENGINE || !hasValidKey) {
            val badge = if (targetSource == AiSource.GEMINI_STYLE_ENGINE) {
                targetSource.badgeLabel
            } else {
                "⚡ Gemini Adaptive Engine (Demo)"
            }
            Log.d(TAG, "Resolving without Gemini API key. (hasKey=$hasValidKey, source=${targetSource.name})")
            return@withContext resolveLocalOrPublicKnowledge(query, level, mode, actionModifier, badge)
        }

        val modelName = when (targetSource) {
            AiSource.GEMINI_PRO -> "gemini-3.1-pro-preview"
            else -> "gemini-3.5-flash"
        }

        try {
            val responseJson = callGeminiApi(effectiveApiKey, modelName, query, level, mode, actionModifier)
            if (responseJson != null) {
                parseResponse(query, level, mode, targetSource, responseJson)
            } else {
                Log.w(TAG, "Gemini API returned null response. Falling back to curated/public knowledge.")
                resolveLocalOrPublicKnowledge(query, level, mode, actionModifier, "${targetSource.badgeLabel} (Fallback)")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error calling Gemini API: ${e.message}. Falling back to curated/public knowledge.", e)
            resolveLocalOrPublicKnowledge(query, level, mode, actionModifier, "${targetSource.badgeLabel} (Fallback)")
        }
    }

    private suspend fun resolveLocalOrPublicKnowledge(
        query: String,
        level: ExplanationLevel,
        mode: ExplanationMode,
        actionModifier: String?,
        badge: String
    ): ExplanationResponse {
        // 1. Instant local match for math expressions and curated multi-level topics (e.g. value of Pi/pie)
        DemoAiEngine.findCuratedExplanation(query, level, mode, actionModifier, badge)?.let {
            return it
        }

        // 2. Live, zero-key public knowledge lookup (Wikipedia + DuckDuckGo)
        PublicKnowledgeService.fetchExplanation(query, level, mode, actionModifier)?.let {
            return it
        }

        // 3. Honest offline fallback (never returns generic fake definitions)
        return DemoAiEngine.generateOfflineFallback(query, level, mode, actionModifier, "$badge (Offline)")
    }

    private fun callGeminiApi(
        apiKey: String,
        modelName: String,
        query: String,
        level: ExplanationLevel,
        mode: ExplanationMode,
        actionModifier: String?
    ): String? {
        val promptBuilder = StringBuilder()
        promptBuilder.append("User Question: \"$query\"\n\n")
        promptBuilder.append("Target Understanding Level: ${level.label} (${level.promptInstruction})\n")
        promptBuilder.append("Mode: ${mode.title} (${mode.systemTone})\n")

        when (actionModifier) {
            "simpler" -> promptBuilder.append("Action instruction: Simplify the explanation even further. Use even simpler metaphors and shorter phrases.\n")
            "deeper" -> promptBuilder.append("Action instruction: Explain deeper with more scientific, technical, or structural detail.\n")
            "example" -> promptBuilder.append("Action instruction: Focus heavily on relatable, vivid, real-world examples and analogies.\n")
            "summarize" -> promptBuilder.append("Action instruction: Provide a crisp, punchy summary highlighting just the core essential facts.\n")
        }

        promptBuilder.append("\nReturn a strictly valid JSON object matching this schema:\n")
        promptBuilder.append("{\n")
        promptBuilder.append("  \"quickAnswer\": \"1-2 punchy sentences summarizing the core idea\",\n")
        promptBuilder.append("  \"easyExplanation\": \"Clear explanation tailored to the requested level and mode\",\n")
        promptBuilder.append("  \"example\": \"A vivid, memorable, everyday example or analogy\",\n")
        promptBuilder.append("  \"keyPoints\": [\"Point 1\", \"Point 2\", \"Point 3\", \"Point 4\"],\n")
        promptBuilder.append("  \"quizzes\": [\n")
        promptBuilder.append("    {\n")
        promptBuilder.append("      \"question\": \"Question 1 testing core mechanism\",\n")
        promptBuilder.append("      \"options\": [\"Option A\", \"Option B\", \"Option C\", \"Option D\"],\n")
        promptBuilder.append("      \"correctIndex\": 0,\n")
        promptBuilder.append("      \"explanation\": \"Brief explanation\"\n")
        promptBuilder.append("    },\n")
        promptBuilder.append("    {\n")
        promptBuilder.append("      \"question\": \"Question 2 testing real-world application\",\n")
        promptBuilder.append("      \"options\": [\"Option A\", \"Option B\", \"Option C\", \"Option D\"],\n")
        promptBuilder.append("      \"correctIndex\": 1,\n")
        promptBuilder.append("      \"explanation\": \"Brief explanation\"\n")
        promptBuilder.append("    },\n")
        promptBuilder.append("    {\n")
        promptBuilder.append("      \"question\": \"Question 3 testing key takeaway\",\n")
        promptBuilder.append("      \"options\": [\"Option A\", \"Option B\", \"Option C\", \"Option D\"],\n")
        promptBuilder.append("      \"correctIndex\": 2,\n")
        promptBuilder.append("      \"explanation\": \"Brief explanation\"\n")
        promptBuilder.append("    }\n")
        promptBuilder.append("  ]\n")
        promptBuilder.append("}\n")

        val systemPrompt = "You are ExplainIt AI, powered by Google Gemini. Tagline: 'Ask Anything. Understand Everything.' You explain any topic at the user's chosen understanding level (${level.label}) and mode (${mode.title}). Provide 3 distinct multiple-choice quiz questions. Always output pure valid JSON without markdown wrapping."

        val requestBodyJson = JSONObject().apply {
            val contentsArray = JSONArray().apply {
                val userContent = JSONObject().apply {
                    val partsArray = JSONArray().apply {
                        put(JSONObject().apply { put("text", promptBuilder.toString()) })
                    }
                    put("parts", partsArray)
                }
                put(userContent)
            }
            put("contents", contentsArray)

            val systemInstructionObj = JSONObject().apply {
                val parts = JSONArray().apply {
                    put(JSONObject().apply { put("text", systemPrompt) })
                }
                put("parts", parts)
            }
            put("systemInstruction", systemInstructionObj)

            val generationConfig = JSONObject().apply {
                put("responseMimeType", "application/json")
                put("temperature", 0.7)
            }
            put("generationConfig", generationConfig)
        }

        val requestUrl = "$GEMINI_BASE_URL/$modelName:generateContent?key=$apiKey"
        val mediaType = "application/json; charset=utf-8".toMediaType()
        val requestBody = requestBodyJson.toString().toRequestBody(mediaType)

        val request = Request.Builder()
            .url(requestUrl)
            .post(requestBody)
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                Log.e(TAG, "Gemini API HTTP Error code: ${response.code}, body: ${response.body?.string()}")
                return null
            }
            val bodyString = response.body?.string() ?: return null
            val root = JSONObject(bodyString)
            val candidates = root.optJSONArray("candidates") ?: return null
            if (candidates.length() == 0) return null
            val candidate = candidates.getJSONObject(0)
            val content = candidate.optJSONObject("content") ?: return null
            val parts = content.optJSONArray("parts") ?: return null
            if (parts.length() == 0) return null
            return parts.getJSONObject(0).optString("text")
        }
    }

    private fun parseResponse(
        query: String,
        level: ExplanationLevel,
        mode: ExplanationMode,
        source: AiSource,
        rawJson: String
    ): ExplanationResponse {
        var cleanJson = rawJson.trim()
        if (cleanJson.startsWith("```json")) {
            cleanJson = cleanJson.removePrefix("```json").trim()
        }
        if (cleanJson.startsWith("```")) {
            cleanJson = cleanJson.removePrefix("```").trim()
        }
        if (cleanJson.endsWith("```")) {
            cleanJson = cleanJson.removeSuffix("```").trim()
        }

        val obj = JSONObject(cleanJson)
        val quickAnswer = obj.optString("quickAnswer", "Here is a quick answer about $query.")
        val easyExplanation = obj.optString("easyExplanation", "Here is an explanation of $query.")
        val example = obj.optString("example", "For example, imagine how this works in everyday life.")

        val keyPoints = mutableListOf<String>()
        val keyPointsArray = obj.optJSONArray("keyPoints")
        if (keyPointsArray != null) {
            for (i in 0 until keyPointsArray.length()) {
                keyPoints.add(keyPointsArray.getString(i))
            }
        }
        if (keyPoints.isEmpty()) {
            keyPoints.add("Key concept behind $query")
        }

        val quizzes = mutableListOf<QuizQuestion>()
        val quizzesArray = obj.optJSONArray("quizzes")
        if (quizzesArray != null && quizzesArray.length() > 0) {
            for (i in 0 until quizzesArray.length()) {
                val qObj = quizzesArray.getJSONObject(i)
                val qText = qObj.optString("question")
                val optsArray = qObj.optJSONArray("options")
                val opts = mutableListOf<String>()
                if (optsArray != null) {
                    for (j in 0 until optsArray.length()) {
                        opts.add(optsArray.getString(j))
                    }
                }
                val correctIdx = qObj.optInt("correctIndex", 0)
                val expl = qObj.optString("explanation", "Correct based on the explanation.")
                if (qText.isNotBlank() && opts.isNotEmpty()) {
                    quizzes.add(QuizQuestion(qText, opts, correctIdx, expl))
                }
            }
        }

        // Support fallback single "quiz" field if model returns that format
        if (quizzes.isEmpty()) {
            val quizObj = obj.optJSONObject("quiz")
            if (quizObj != null) {
                val qText = quizObj.optString("question", "What did we learn about $query?")
                val optsArray = quizObj.optJSONArray("options")
                val opts = mutableListOf<String>()
                if (optsArray != null) {
                    for (i in 0 until optsArray.length()) {
                        opts.add(optsArray.getString(i))
                    }
                }
                val correctIdx = quizObj.optInt("correctIndex", 0)
                val expl = quizObj.optString("explanation", "Correct based on the explanation.")
                if (opts.isNotEmpty()) {
                    quizzes.add(QuizQuestion(qText, opts, correctIdx, expl))
                }
            }
        }

        return ExplanationResponse(
            id = UUID.randomUUID().toString(),
            question = query,
            level = level,
            mode = mode,
            quickAnswer = quickAnswer,
            easyExplanation = easyExplanation,
            example = example,
            keyPoints = keyPoints,
            quizQuestion = quizzes.firstOrNull(),
            quizQuestions = quizzes,
            sourceBadge = source.badgeLabel,
            timestamp = System.currentTimeMillis()
        )
    }

    suspend fun generateQuestionPaper(
        config: QuestionPaperConfig,
        targetSource: AiSource = UserPreferences.getSelectedAiSource(context)
    ): GeneratedQuestionPaper = withContext(Dispatchers.IO) {
        val customKey = UserPreferences.getCustomApiKey(context)
        val buildKey = try {
            BuildConfig.GEMINI_API_KEY
        } catch (e: Exception) {
            ""
        }

        val effectiveApiKey = if (customKey.isNotBlank()) customKey else buildKey
        val hasValidKey = effectiveApiKey.isNotBlank() &&
            effectiveApiKey != "MY_GEMINI_API_KEY" &&
            !effectiveApiKey.contains("PLACEHOLDER")

        if (targetSource != AiSource.GEMINI_STYLE_ENGINE && hasValidKey) {
            val modelName = when (targetSource) {
                AiSource.GEMINI_PRO -> "gemini-3.1-pro-preview"
                else -> "gemini-3.5-flash"
            }
            try {
                val rawJson = callGeminiForPaper(effectiveApiKey, modelName, config)
                if (rawJson != null) {
                    return@withContext parseQuestionPaperResponse(config, targetSource, rawJson)
                }
            } catch (e: Exception) {
                Log.w(TAG, "Gemini paper generation failed: ${e.message}. Using Smart Syllabus Engine fallback.")
            }
        }

        // Best-effort live fact enrichment for custom syllabus topics when no Gemini key is active
        val parsedTopics = QuestionPaperEngine.parseSyllabusTopics(config.syllabus, config.subject).take(4)
        val factMap = try {
            coroutineScope {
                parsedTopics.map { topic ->
                    async { topic to PublicKnowledgeService.fetchBriefTopicFact(topic) }
                }.awaitAll()
            }.mapNotNull { (k, v) -> if (v != null) k to v else null }.toMap()
        } catch (_: Exception) {
            emptyMap()
        }

        val badge = if (factMap.isNotEmpty()) {
            "🌐 Syllabus + Wikipedia Engine"
        } else if (targetSource == AiSource.GEMINI_STYLE_ENGINE) {
            targetSource.badgeLabel
        } else {
            "⚡ Smart Syllabus Engine"
        }

        QuestionPaperEngine.generatePaper(
            config = config,
            sourceBadge = badge,
            topicFacts = factMap
        )
    }

    private fun callGeminiForPaper(
        apiKey: String,
        modelName: String,
        config: QuestionPaperConfig
    ): String? {
        val blueprint = QuestionPaperEngine.allocateBlueprint(config.totalMarks)
        val blueprintDesc = blueprint.joinToString("\n") { sec ->
            "- ${sec.sectionLabel} (${sec.title}): EXACTLY ${sec.questionCount} questions of type ${sec.type.name}, ${sec.marksPerQuestion} mark(s) each (subtotal = ${sec.totalMarks} marks)."
        }

        val prompt = """
            Create a formal printable school/college examination question paper with the following specification:
            - Institution: ${config.institutionName}
            - Exam Title: ${config.examTitle}
            - Class / Grade Level: ${config.className}
            - Subject: ${config.subject}
            - Syllabus / Topics: ${config.syllabus}
            - Total Marks: ${config.totalMarks} (the sum of all question marks MUST equal ${config.totalMarks})
            - Time Allowed: ${config.durationMinutes} minutes
            - Difficulty: ${config.difficulty.label} (${config.difficulty.description})

            REQUIRED SECTION BLUEPRINT:
            $blueprintDesc

            Return a strictly valid JSON object with this schema:
            {
              "generalInstructions": ["Instruction 1", "Instruction 2", "Instruction 3"],
              "sections": [
                {
                  "sectionLabel": "SECTION A",
                  "title": "Multiple Choice Questions",
                  "instructions": "Attempt all questions.",
                  "questions": [
                    {
                      "number": 1,
                      "text": "Question prompt...",
                      "marks": 1,
                      "type": "MCQ",
                      "options": ["Option A", "Option B", "Option C", "Option D"],
                      "answerKey": "(a) Option A - brief marking note"
                    }
                  ]
                }
              ]
            }
            For SHORT_ANSWER and LONG_ANSWER questions, set "options": []. Ensure every question matches the requested Class level and Syllabus topics.
        """.trimIndent()

        val requestBodyJson = JSONObject().apply {
            put("contents", JSONArray().apply {
                put(JSONObject().apply {
                    put("parts", JSONArray().apply {
                        put(JSONObject().apply { put("text", prompt) })
                    })
                })
            })
            put("systemInstruction", JSONObject().apply {
                put("parts", JSONArray().apply {
                    put(JSONObject().apply {
                        put("text", "You are an expert academic examiner. Output strictly valid JSON with no markdown code fences. Ensure total marks across all questions equal ${config.totalMarks}.")
                    })
                })
            })
            put("generationConfig", JSONObject().apply {
                put("responseMimeType", "application/json")
                put("temperature", 0.5)
            })
        }

        val requestUrl = "$GEMINI_BASE_URL/$modelName:generateContent?key=$apiKey"
        val requestBody = requestBodyJson.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
        val request = Request.Builder().url(requestUrl).post(requestBody).build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            val bodyString = response.body?.string() ?: return null
            val root = JSONObject(bodyString)
            val candidates = root.optJSONArray("candidates") ?: return null
            if (candidates.length() == 0) return null
            val parts = candidates.getJSONObject(0).optJSONObject("content")?.optJSONArray("parts") ?: return null
            if (parts.length() == 0) return null
            return parts.getJSONObject(0).optString("text")
        }
    }

    private fun parseQuestionPaperResponse(
        config: QuestionPaperConfig,
        source: AiSource,
        rawJson: String
    ): GeneratedQuestionPaper {
        var cleanJson = rawJson.trim()
        if (cleanJson.startsWith("```json")) cleanJson = cleanJson.removePrefix("```json").trim()
        if (cleanJson.startsWith("```")) cleanJson = cleanJson.removePrefix("```").trim()
        if (cleanJson.endsWith("```")) cleanJson = cleanJson.removeSuffix("```").trim()

        val obj = JSONObject(cleanJson)
        val instructions = mutableListOf<String>()
        val instArr = obj.optJSONArray("generalInstructions")
        if (instArr != null) {
            for (i in 0 until instArr.length()) {
                instructions.add(instArr.getString(i))
            }
        }
        if (instructions.isEmpty()) {
            instructions.add("All questions are compulsory.")
            instructions.add("Marks are indicated against each question in brackets.")
        }

        val sections = mutableListOf<PaperSection>()
        val secArr = obj.optJSONArray("sections")
        var fallbackCounter = 1
        if (secArr != null) {
            for (i in 0 until secArr.length()) {
                val secObj = secArr.getJSONObject(i)
                val label = secObj.optString("sectionLabel", "SECTION ${'A' + i}")
                val title = secObj.optString("title", "Questions")
                val secInst = secObj.optString("instructions", "Attempt all questions in this section.")
                val qArr = secObj.optJSONArray("questions")
                val questions = mutableListOf<PaperQuestion>()
                if (qArr != null) {
                    for (j in 0 until qArr.length()) {
                        val qObj = qArr.getJSONObject(j)
                        val typeStr = qObj.optString("type", "SHORT_ANSWER")
                        val type = when (typeStr.uppercase()) {
                            "MCQ" -> QuestionPaperSectionType.MCQ
                            "LONG_ANSWER" -> QuestionPaperSectionType.LONG_ANSWER
                            else -> QuestionPaperSectionType.SHORT_ANSWER
                        }
                        val opts = mutableListOf<String>()
                        val optArr = qObj.optJSONArray("options")
                        if (optArr != null) {
                            for (k in 0 until optArr.length()) {
                                opts.add(optArr.getString(k))
                            }
                        }
                        val qNum = qObj.optInt("number", fallbackCounter)
                        fallbackCounter = maxOf(fallbackCounter + 1, qNum + 1)
                        val qText = qObj.optString("text").trim()
                        val marks = qObj.optInt("marks", 1).coerceAtLeast(1)
                        val ansKey = qObj.optString("answerKey", "See marking scheme.")
                        if (qText.isNotBlank()) {
                            questions.add(
                                PaperQuestion(
                                    number = qNum,
                                    text = qText,
                                    marks = marks,
                                    type = type,
                                    options = opts,
                                    answerKey = ansKey
                                )
                            )
                        }
                    }
                }
                if (questions.isNotEmpty()) {
                    sections.add(PaperSection(label, title, secInst, questions))
                }
            }
        }

        if (sections.isEmpty()) {
            return QuestionPaperEngine.generatePaper(config, "${source.badgeLabel} (Fallback)")
        }

        return GeneratedQuestionPaper(
            id = UUID.randomUUID().toString(),
            config = config,
            generalInstructions = instructions,
            sections = sections,
            sourceBadge = source.badgeLabel
        )
    }
}
