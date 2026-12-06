package com.example.model

enum class ExplanationLevel(val id: String, val label: String, val promptInstruction: String) {
    VERY_SIMPLE(
        "very_simple",
        "Very Simple",
        "Explain as if to a young child (around 6-7 years old). Use simple everyday comparisons, friendly words, and zero technical jargon."
    ),
    SIMPLE(
        "simple",
        "Simple",
        "Use short sentences and easy vocabulary. Focus on the core idea without complicated terminology."
    ),
    NORMAL(
        "normal",
        "Normal",
        "Provide a balanced, clear, and engaging explanation suitable for general curious readers."
    ),
    DETAILED(
        "detailed",
        "Detailed",
        "Provide a thorough, comprehensive explanation with underlying mechanisms, cause-and-effect, and scientific or contextual depth."
    ),
    ADVANCED(
        "advanced",
        "Advanced",
        "Provide an in-depth, rigorous, and nuanced explanation with academic principles, technical terminology, and precision."
    );

    companion object {
        fun fromId(id: String): ExplanationLevel {
            return entries.find { it.id == id } ?: NORMAL
        }
    }
}

enum class ExplanationMode(
    val id: String,
    val title: String,
    val shortLabel: String,
    val iconEmoji: String,
    val description: String,
    val systemTone: String
) {
    KID(
        "kid",
        "Kid Mode",
        "Kid",
        "🧒",
        "Very easy language and safe, age-appropriate explanations.",
        "Talk like a warm, fun, and kind storyteller for children. Use friendly analogies (toys, animals, magic of nature) and keep everything safe and positive."
    ),
    STUDENT(
        "student",
        "Student Mode",
        "Student",
        "🎓",
        "Educational explanations, examples, important points, formulas, and practice questions.",
        "Talk like an encouraging tutor or professor. Highlight academic concepts, formulas, scientific laws, key definitions, and exam-friendly takeaways."
    ),
    STANDARD(
        "standard",
        "Standard Mode",
        "Standard",
        "⚖️",
        "Balanced explanations for general users.",
        "Provide clear, conversational, articulate, and well-rounded explanations for curious adults."
    ),
    SIMPLE(
        "simple",
        "Simple Mode",
        "Simple",
        "📖",
        "Short sentences and easy vocabulary for beginners.",
        "Use very short, direct sentences, bullet points, and plain everyday vocabulary. Avoid complex idioms or metaphors."
    );

    companion object {
        fun fromId(id: String): ExplanationMode {
            return entries.find { it.id == id } ?: STANDARD
        }
    }
}

enum class AiSource(
    val id: String,
    val displayName: String,
    val modelTag: String,
    val description: String,
    val iconEmoji: String,
    val badgeLabel: String
) {
    GEMINI_FLASH(
        "gemini_flash",
        "Google Gemini 3.5 Flash",
        "gemini-3.5-flash",
        "Fast, state-of-the-art educational reasoning directly from Google's Gemini API.",
        "✨",
        "✨ Google Gemini 3.5 Flash"
    ),
    GEMINI_PRO(
        "gemini_pro",
        "Google Gemini 3.1 Pro",
        "gemini-3.1-pro-preview",
        "Deep reasoning, academic rigor, and advanced concept analysis from Gemini Pro.",
        "🧠",
        "🧠 Google Gemini 3.1 Pro"
    ),
    GEMINI_STYLE_ENGINE(
        "gemini_style_engine",
        "ExplainIt Gemini Engine",
        "gemini-neural-offline",
        "Built-in Gemini-styled pedagogical engine with rich breakdown and instant responses, no key required.",
        "⚡",
        "⚡ Gemini Adaptive Engine"
    );

    companion object {
        fun fromId(id: String): AiSource {
            return entries.find { it.id == id } ?: GEMINI_FLASH
        }
    }
}

data class QuizQuestion(
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

data class ExplanationResponse(
    val id: String,
    val question: String,
    val level: ExplanationLevel,
    val mode: ExplanationMode,
    val quickAnswer: String,
    val easyExplanation: String,
    val example: String,
    val keyPoints: List<String>,
    val quizQuestion: QuizQuestion? = null,
    val quizQuestions: List<QuizQuestion> = emptyList(),
    val sourceBadge: String = "✨ Google Gemini 3.5 Flash",
    val timestamp: Long = System.currentTimeMillis()
) {
    fun getResolvedQuizQuestions(): List<QuizQuestion> {
        if (quizQuestions.isNotEmpty()) return quizQuestions
        return if (quizQuestion != null) listOf(quizQuestion) else emptyList()
    }
}

data class CategoryItem(
    val id: String,
    val title: String,
    val iconEmoji: String,
    val description: String,
    val sampleQuestions: List<String>
)
