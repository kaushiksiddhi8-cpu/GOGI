package com.example.ai

import android.util.Log
import com.example.model.ExplanationLevel
import com.example.model.ExplanationMode
import com.example.model.ExplanationResponse
import com.example.model.QuizQuestion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.UUID
import java.util.concurrent.TimeUnit

/**
 * Free, zero-API-key live knowledge service backed by Wikipedia REST & Search APIs
 * and DuckDuckGo Instant Answer API.
 *
 * Used automatically whenever no Gemini API key is configured (or as a live factual
 * fallback) so users get real, accurate answers to virtually any question.
 */
object PublicKnowledgeService {

    private const val TAG = "PublicKnowledgeService"
    private const val USER_AGENT = "ExplainItAI/1.0 (Android Educational App)"

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    suspend fun fetchExplanation(
        query: String,
        level: ExplanationLevel,
        mode: ExplanationMode,
        actionModifier: String? = null
    ): ExplanationResponse? = withContext(Dispatchers.IO) {
        val searchTerm = cleanQueryForSearch(query)
        if (searchTerm.isBlank()) return@withContext null

        try {
            val wikiResult = fetchFromWikipedia(searchTerm)
            if (wikiResult != null) {
                return@withContext formatWikipediaResponse(
                    originalQuery = query.trim(),
                    title = wikiResult.first,
                    extract = wikiResult.second,
                    description = wikiResult.third,
                    level = level,
                    mode = mode,
                    actionModifier = actionModifier
                )
            }
        } catch (e: Exception) {
            Log.w(TAG, "Wikipedia lookup failed for '$searchTerm': ${e.message}")
        }

        try {
            val ddgResult = fetchFromDuckDuckGo(searchTerm)
            if (ddgResult != null) {
                return@withContext formatWikipediaResponse(
                    originalQuery = query.trim(),
                    title = ddgResult.first,
                    extract = ddgResult.second,
                    description = null,
                    level = level,
                    mode = mode,
                    actionModifier = actionModifier
                )
            }
        } catch (e: Exception) {
            Log.w(TAG, "DuckDuckGo lookup failed for '$searchTerm': ${e.message}")
        }

        null
    }

    suspend fun fetchBriefTopicFact(topic: String): String? = withContext(Dispatchers.IO) {
        val searchTerm = cleanQueryForSearch(topic)
        if (searchTerm.isBlank()) return@withContext null
        try {
            val wiki = fetchFromWikipedia(searchTerm)
            if (wiki != null) {
                val firstSentence = wiki.second
                    .split(Regex("(?<=[.!?])\\s+"))
                    .firstOrNull { it.length > 15 }
                    ?: wiki.second
                return@withContext firstSentence.take(220)
            }
        } catch (_: Exception) {
            // Best-effort offline tolerance
        }
        null
    }

    internal fun cleanQueryForSearch(rawQuery: String): String {
        var q = rawQuery.trim()
            .replace("?", "")
            .replace("!", "")
            .trim()

        val lower = q.lowercase()
        val prefixes = listOf(
            "what is the value of ",
            "what's the value of ",
            "find the value of ",
            "calculate the value of ",
            "tell me the value of ",
            "the value of ",
            "value of ",
            "what is the meaning of ",
            "what does ",
            "what is a ",
            "what is an ",
            "what is ",
            "what's ",
            "what are ",
            "who is ",
            "who was ",
            "where is ",
            "when did ",
            "when was ",
            "why is the ",
            "why is ",
            "why do ",
            "why does ",
            "how does a ",
            "how does ",
            "how do ",
            "how is ",
            "how to ",
            "explain ",
            "tell me about ",
            "define "
        )

        for (prefix in prefixes) {
            if (lower.startsWith(prefix)) {
                q = q.substring(prefix.length).trim()
                break
            }
        }

        // Common homophone/typo cleanup for math/science queries
        if (q.equals("pie", ignoreCase = true) && lower.contains("value")) {
            q = "Pi"
        }

        return q.removeSuffix(" mean").trim()
    }

    private fun fetchFromWikipedia(searchTerm: String): Triple<String, String, String?>? {
        val encodedSearch = URLEncoder.encode(searchTerm, "UTF-8")
        val searchUrl = "https://en.wikipedia.org/w/api.php?action=query&list=search&srsearch=$encodedSearch&srlimit=1&format=json"

        val searchReq = Request.Builder()
            .url(searchUrl)
            .header("User-Agent", USER_AGENT)
            .build()

        var bestTitle: String? = null
        client.newCall(searchReq).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val body = resp.body?.string() ?: return null
            val json = JSONObject(body)
            val searchArr = json.optJSONObject("query")?.optJSONArray("search")
            if (searchArr != null && searchArr.length() > 0) {
                bestTitle = searchArr.getJSONObject(0).optString("title")
            }
        }

        val targetTitle = bestTitle?.takeIf { it.isNotBlank() } ?: searchTerm
        val encodedTitle = URLEncoder.encode(targetTitle.replace(" ", "_"), "UTF-8")
        val summaryUrl = "https://en.wikipedia.org/api/rest_v1/page/summary/$encodedTitle"

        val summaryReq = Request.Builder()
            .url(summaryUrl)
            .header("User-Agent", USER_AGENT)
            .build()

        client.newCall(summaryReq).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val body = resp.body?.string() ?: return null
            val json = JSONObject(body)
            val type = json.optString("type")
            if (type == "disambiguation") {
                return null
            }
            val title = json.optString("title", targetTitle)
            val extract = json.optString("extract").trim()
            val description = json.optString("description").trim().takeIf { it.isNotBlank() }
            if (extract.isBlank()) return null
            return Triple(title, extract, description)
        }
    }

    private fun fetchFromDuckDuckGo(searchTerm: String): Pair<String, String>? {
        val encoded = URLEncoder.encode(searchTerm, "UTF-8")
        val url = "https://api.duckduckgo.com/?q=$encoded&format=json&no_html=1&skip_disambig=1"
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .build()

        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val body = resp.body?.string() ?: return null
            val json = JSONObject(body)
            val heading = json.optString("Heading", searchTerm).ifBlank { searchTerm }
            val abstractText = json.optString("AbstractText").trim()
            if (abstractText.isNotBlank()) {
                return heading to abstractText
            }
            val answer = json.optString("Answer").trim()
            if (answer.isNotBlank()) {
                return heading to answer
            }
            return null
        }
    }

    private fun formatWikipediaResponse(
        originalQuery: String,
        title: String,
        extract: String,
        description: String?,
        level: ExplanationLevel,
        mode: ExplanationMode,
        actionModifier: String?
    ): ExplanationResponse {
        val sentences = extract
            .split(Regex("(?<=[.!?])\\s+"))
            .map { it.trim() }
            .filter { it.length > 15 }

        val firstSentence = sentences.firstOrNull() ?: extract
        val remainingText = if (sentences.size > 1) {
            sentences.drop(1).joinToString(" ")
        } else {
            extract
        }

        val quickAnswer = when {
            actionModifier == "summarize" -> "In short: $firstSentence"
            mode == ExplanationMode.KID -> "Let's explore $title! $firstSentence"
            mode == ExplanationMode.SIMPLE -> firstSentence
            else -> firstSentence
        }

        val easyExplanation = when {
            actionModifier == "simpler" || level == ExplanationLevel.VERY_SIMPLE -> {
                "Here is the simple idea behind $title: $firstSentence" +
                    if (!description.isNullOrBlank()) " Think of it as $description." else ""
            }
            actionModifier == "deeper" || level == ExplanationLevel.DETAILED || level == ExplanationLevel.ADVANCED -> {
                extract
            }
            level == ExplanationLevel.SIMPLE -> {
                sentences.take(2).joinToString(" ")
            }
            else -> {
                if (remainingText.isNotBlank()) remainingText else extract
            }
        }

        val example = when {
            !description.isNullOrBlank() ->
                "Think of $title in everyday terms as $description. Whenever you encounter '$originalQuery' in school, news, or daily life, it connects directly to this core idea."
            else ->
                "For example, if someone asks you about $title, you can summarize it directly as: \"$firstSentence\""
        }

        val keyPoints = buildList {
            if (!description.isNullOrBlank()) {
                add("Topic Summary: $title — $description.")
            }
            sentences.take(3).forEach { s ->
                add(s)
            }
            if (isEmpty()) {
                add("$title: $extract")
            }
        }.distinct().take(4)

        val quizzes = buildTopicQuizzes(title, firstSentence, description, sentences)

        return ExplanationResponse(
            id = UUID.randomUUID().toString(),
            question = originalQuery,
            level = level,
            mode = mode,
            quickAnswer = quickAnswer,
            easyExplanation = easyExplanation,
            example = example,
            keyPoints = keyPoints,
            quizQuestion = quizzes.firstOrNull(),
            quizQuestions = quizzes,
            sourceBadge = "🌐 Wikipedia Knowledge Engine",
            timestamp = System.currentTimeMillis()
        )
    }

    private fun buildTopicQuizzes(
        title: String,
        firstSentence: String,
        description: String?,
        sentences: List<String>
    ): List<QuizQuestion> {
        val factOne = firstSentence.take(110)
        val factTwo = sentences.getOrNull(1)?.take(110)
            ?: description?.let { "$title is described as $it" }
            ?: "$title is a well-documented concept in human knowledge"

        return listOf(
            QuizQuestion(
                question = "Which statement accurately describes $title?",
                options = listOf(
                    factOne,
                    "It is a fictional city from an ancient novel",
                    "It is a type of tropical weather storm",
                    "It was invented last week as a mobile game"
                ),
                correctIndex = 0,
                explanation = firstSentence
            ),
            QuizQuestion(
                question = "What else is true about $title?",
                options = listOf(
                    "It has no connection to science, history, or everyday life",
                    factTwo,
                    "It only exists at the bottom of the Mariana Trench",
                    "It cannot be measured or described in words"
                ),
                correctIndex = 1,
                explanation = factTwo
            ),
            QuizQuestion(
                question = "If you were explaining $title to a friend, what is the best starting point?",
                options = listOf(
                    "Focus on what $title is: ${description ?: firstSentence.take(70)}",
                    "Avoid defining what $title means",
                    "Claim that nobody has ever studied $title",
                    "Confuse it with an unrelated random topic"
                ),
                correctIndex = 0,
                explanation = "Starting with a clear definition makes $title easy to grasp."
            )
        )
    }
}
