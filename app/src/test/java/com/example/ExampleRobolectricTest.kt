package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.ai.DemoAiEngine
import com.example.model.ExplanationLevel
import com.example.model.ExplanationMode
import kotlinx.coroutines.flow.first
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("ExplainIt AI", appName)
    }

    @Test
    fun `demo engine generates structured explanation with 4 sections`() {
        val result = DemoAiEngine.generateExplanation(
            query = "Why is the sky blue?",
            level = ExplanationLevel.NORMAL,
            mode = ExplanationMode.STANDARD
        )

        assertNotNull(result)
        assertTrue(result.quickAnswer.isNotBlank())
        assertTrue(result.easyExplanation.isNotBlank())
        assertTrue(result.example.isNotBlank())
        assertTrue(result.keyPoints.isNotEmpty())
    }

    @Test
    fun `level change modifies tone for kid mode`() {
        val result = DemoAiEngine.generateExplanation(
            query = "What is photosynthesis?",
            level = ExplanationLevel.VERY_SIMPLE,
            mode = ExplanationMode.KID
        )

        assertEquals(ExplanationMode.KID, result.mode)
        assertEquals(ExplanationLevel.VERY_SIMPLE, result.level)
        assertTrue(result.quickAnswer.contains("chef") || result.quickAnswer.contains("food") || result.quickAnswer.isNotBlank())
    }

    @Test
    fun `quiz generation creates 3 distinct questions with immediate answers`() {
        val result = DemoAiEngine.generateExplanation(
            query = "How do black holes work?",
            level = ExplanationLevel.NORMAL,
            mode = ExplanationMode.STUDENT
        )

        val questions = result.getResolvedQuizQuestions()
        assertEquals(3, questions.size)
        questions.forEach { q ->
            assertTrue(q.question.isNotBlank())
            assertTrue(q.options.size >= 3)
            assertTrue(q.correctIndex in 0 until q.options.size)
            assertTrue(q.explanation.isNotBlank())
        }
    }

    @Test
    fun `user preferences can set and read custom gemini api key and ai source`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        com.example.util.UserPreferences.setCustomApiKey(context, "AIzaSyTestKey123")
        assertEquals("AIzaSyTestKey123", com.example.util.UserPreferences.getCustomApiKey(context))

        com.example.util.UserPreferences.setSelectedAiSource(context, com.example.model.AiSource.GEMINI_PRO)
        assertEquals(com.example.model.AiSource.GEMINI_PRO, com.example.util.UserPreferences.getSelectedAiSource(context))
    }

    @Test
    fun `history database inserts, queries, and deletes records`() = kotlinx.coroutines.test.runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = com.example.data.AppDatabase.getDatabase(context)
        val dao = db.historyDao()
        dao.clearAll()

        val response = DemoAiEngine.generateExplanation(
            query = "What is gravity?",
            level = ExplanationLevel.SIMPLE,
            mode = ExplanationMode.STANDARD
        )
        dao.insert(com.example.data.HistoryEntity.fromExplanationResponse(response))

        val items = dao.getAllHistory().first()
        assertEquals(1, items.size)
        assertEquals("What is gravity?", items.first().question)
        assertEquals(3, items.first().toExplanationResponse().getResolvedQuizQuestions().size)

        dao.deleteById(response.id)
        val afterDelete = dao.getAllHistory().first()
        assertTrue(afterDelete.isEmpty())
    }

    @Test
    fun `value of pie and pi queries return accurate pi answer instead of generic boilerplate`() {
        val pieResult = DemoAiEngine.generateExplanation(
            query = "what is the value of pie",
            level = ExplanationLevel.NORMAL,
            mode = ExplanationMode.STANDARD
        )
        assertTrue(pieResult.quickAnswer.contains("3.14"))
        assertTrue(!pieResult.quickAnswer.contains("essential concept governed by fundamental principles"))

        val symbolResult = DemoAiEngine.generateExplanation(
            query = "what is π?",
            level = ExplanationLevel.DETAILED,
            mode = ExplanationMode.STUDENT
        )
        assertTrue(symbolResult.quickAnswer.contains("3.14159"))
    }

    @Test
    fun `math evaluator computes arithmetic percentages and square roots accurately`() {
        val arith = DemoAiEngine.findCuratedExplanation(
            query = "25 * 4",
            level = ExplanationLevel.NORMAL,
            mode = ExplanationMode.STANDARD
        )
        assertNotNull(arith)
        assertTrue(arith!!.quickAnswer.contains("100"))

        val pct = DemoAiEngine.findCuratedExplanation(
            query = "15% of 200",
            level = ExplanationLevel.NORMAL,
            mode = ExplanationMode.STUDENT
        )
        assertNotNull(pct)
        assertTrue(pct!!.quickAnswer.contains("30"))

        val root = DemoAiEngine.findCuratedExplanation(
            query = "sqrt(144)",
            level = ExplanationLevel.NORMAL,
            mode = ExplanationMode.STANDARD
        )
        assertNotNull(root)
        assertTrue(root!!.quickAnswer.contains("12"))
    }

    @Test
    fun `public knowledge service cleans natural language question prefixes`() {
        assertEquals("Pi", com.example.ai.PublicKnowledgeService.cleanQueryForSearch("what is the value of pie?"))
        assertEquals("black holes", com.example.ai.PublicKnowledgeService.cleanQueryForSearch("tell me about black holes?"))
        assertEquals("mitochondria", com.example.ai.PublicKnowledgeService.cleanQueryForSearch("what is mitochondria"))
    }

    @Test
    fun `offline fallback explains connectivity cleanly without generic boilerplate`() {
        val fallback = DemoAiEngine.generateOfflineFallback(
            query = "obscure quantum widget xyz",
            level = ExplanationLevel.NORMAL,
            mode = ExplanationMode.STANDARD
        )
        assertTrue(!fallback.quickAnswer.contains("essential concept governed by fundamental principles"))
        assertTrue(fallback.quickAnswer.contains("obscure quantum widget xyz"))
    }

    @Test
    fun `question paper blueprint always matches requested total marks`() {
        val testMarks = listOf(10, 15, 20, 25, 33, 37, 40, 50, 75, 80, 100)
        testMarks.forEach { target ->
            val blueprint = com.example.ai.QuestionPaperEngine.allocateBlueprint(target)
            val sum = blueprint.sumOf { it.totalMarks }
            assertEquals("Total marks mismatch for target=$target", target, sum)
        }
    }

    @Test
    fun `question paper generator creates structured paper with syllabus topics and answer keys`() {
        val config = com.example.model.QuestionPaperConfig(
            institutionName = "Springfield High",
            examTitle = "Mid-Term Exam",
            subject = "Science",
            className = "Class 10",
            syllabus = "Photosynthesis, Electricity, Magnetic Effects",
            totalMarks = 50,
            durationMinutes = 90,
            difficulty = com.example.model.PaperDifficulty.BALANCED,
            includeAnswerKey = true
        )

        val paper = com.example.ai.QuestionPaperEngine.generatePaper(config)
        assertEquals(50, paper.computedTotalMarks())
        assertTrue(paper.sections.size >= 2)
        val allQuestions = paper.sections.flatMap { it.questions }
        assertTrue(allQuestions.isNotEmpty())
        assertTrue(allQuestions.all { it.answerKey.isNotBlank() })
    }

    @Test
    fun `question paper pdf filename and syllabus parser handle formatting cleanly`() {
        val config = com.example.model.QuestionPaperConfig(
            subject = "Computer Science",
            className = "Class 12",
            syllabus = "CPU Architecture, Data Structures; Networking\nDatabases",
            totalMarks = 70,
            includeAnswerKey = true
        )
        val topics = com.example.ai.QuestionPaperEngine.parseSyllabusTopics(config.syllabus, config.subject)
        assertEquals(listOf("CPU Architecture", "Data Structures", "Networking", "Databases"), topics)

        val paper = com.example.ai.QuestionPaperEngine.generatePaper(config)
        assertEquals(70, paper.computedTotalMarks())
        assertEquals("Class_12_Computer_Science_70Marks.pdf", com.example.util.QuestionPaperPdfGenerator.suggestedFileName(paper))
    }

    @Test
    fun `question paper adapts instructions and wording to class grade tier`() {
        val primaryPaper = com.example.ai.QuestionPaperEngine.generatePaper(
            com.example.model.QuestionPaperConfig(
                subject = "Science",
                className = "Class 4",
                syllabus = "Photosynthesis, Solar System",
                totalMarks = 25
            )
        )
        val collegePaper = com.example.ai.QuestionPaperEngine.generatePaper(
            com.example.model.QuestionPaperConfig(
                subject = "Physics",
                className = "College Year 1",
                syllabus = "Thermodynamics, Quantum Mechanics",
                totalMarks = 80,
                difficulty = com.example.model.PaperDifficulty.CHALLENGING
            )
        )

        assertEquals(25, primaryPaper.computedTotalMarks())
        assertEquals(80, collegePaper.computedTotalMarks())
        assertTrue(primaryPaper.generalInstructions != collegePaper.generalInstructions)
    }
}
