package com.example.model

enum class PaperDifficulty(val label: String, val description: String) {
    EASY("Easy", "Focuses on direct definitions, basic recall, and straightforward questions."),
    BALANCED("Balanced", "Mix of recall, conceptual understanding, and application questions."),
    CHALLENGING("Challenging", "Includes higher-order thinking, numericals, and analytical prompts.")
}

enum class QuestionPaperSectionType {
    MCQ,
    SHORT_ANSWER,
    LONG_ANSWER
}

data class SectionBlueprint(
    val sectionLabel: String,
    val title: String,
    val type: QuestionPaperSectionType,
    val questionCount: Int,
    val marksPerQuestion: Int,
    val remainderMarksForLast: Int = 0
) {
    val totalMarks: Int
        get() = if (questionCount <= 0) 0 else (questionCount * marksPerQuestion) + remainderMarksForLast
}

data class QuestionPaperConfig(
    val institutionName: String = "ExplainIt AI Academy",
    val examTitle: String = "Term Assessment Examination",
    val subject: String = "Science",
    val className: String = "Class 10",
    val syllabus: String = "Light - Reflection and Refraction, Electricity, Magnetic Effects of Electric Current",
    val totalMarks: Int = 50,
    val durationMinutes: Int = 90,
    val difficulty: PaperDifficulty = PaperDifficulty.BALANCED,
    val includeAnswerKey: Boolean = true
)

data class PaperQuestion(
    val number: Int,
    val text: String,
    val marks: Int,
    val type: QuestionPaperSectionType,
    val options: List<String> = emptyList(),
    val answerKey: String = ""
)

data class PaperSection(
    val sectionLabel: String,
    val title: String,
    val instructions: String,
    val questions: List<PaperQuestion>
) {
    val sectionTotalMarks: Int
        get() = questions.sumOf { it.marks }
}

data class GeneratedQuestionPaper(
    val id: String,
    val config: QuestionPaperConfig,
    val generalInstructions: List<String>,
    val sections: List<PaperSection>,
    val sourceBadge: String,
    val generatedAt: Long = System.currentTimeMillis()
) {
    fun computedTotalMarks(): Int = sections.sumOf { it.sectionTotalMarks }
}
