package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.GeminiAiService
import com.example.ai.QuestionPaperEngine
import com.example.data.AppDatabase
import com.example.data.HistoryEntity
import com.example.model.AiSource
import com.example.model.ExplanationLevel
import com.example.model.ExplanationMode
import com.example.model.ExplanationResponse
import com.example.model.GeneratedQuestionPaper
import com.example.model.QuestionPaperConfig
import com.example.model.QuizQuestion
import com.example.util.SpeechHelper
import com.example.util.UserPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppScreen(val label: String) {
    HOME("Home"),
    ASK_AI("Ask AI"),
    LEARN("Learn"),
    PAPER_BUILDER("Exam Paper"),
    HISTORY("History"),
    SETTINGS("Settings")
}

class ExplainItViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val historyDao = db.historyDao()
    private val aiService = GeminiAiService(application)
    val speechHelper = SpeechHelper(application)

    private val _currentScreen = MutableStateFlow(AppScreen.HOME)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _currentLevel = MutableStateFlow(ExplanationLevel.NORMAL)
    val currentLevel: StateFlow<ExplanationLevel> = _currentLevel.asStateFlow()

    private val _currentMode = MutableStateFlow(ExplanationMode.STANDARD)
    val currentMode: StateFlow<ExplanationMode> = _currentMode.asStateFlow()

    private val _selectedAiSource = MutableStateFlow(UserPreferences.getSelectedAiSource(application))
    val selectedAiSource: StateFlow<AiSource> = _selectedAiSource.asStateFlow()

    private val _customApiKey = MutableStateFlow(UserPreferences.getCustomApiKey(application))
    val customApiKey: StateFlow<String> = _customApiKey.asStateFlow()

    private val _apiKeyTestStatus = MutableStateFlow<String?>(null)
    val apiKeyTestStatus: StateFlow<String?> = _apiKeyTestStatus.asStateFlow()

    private val _isTestingKey = MutableStateFlow(false)
    val isTestingKey: StateFlow<Boolean> = _isTestingKey.asStateFlow()

    private val _currentExplanation = MutableStateFlow<ExplanationResponse?>(null)
    val currentExplanation: StateFlow<ExplanationResponse?> = _currentExplanation.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _activeQuizQuestions = MutableStateFlow<List<QuizQuestion>>(emptyList())
    val activeQuizQuestions: StateFlow<List<QuizQuestion>> = _activeQuizQuestions.asStateFlow()

    private val _isDarkTheme = MutableStateFlow<Boolean?>(null)
    val isDarkTheme: StateFlow<Boolean?> = _isDarkTheme.asStateFlow()

    private val _speechRate = MutableStateFlow(1.0f)
    val speechRate: StateFlow<Float> = _speechRate.asStateFlow()

    private val _paperConfig = MutableStateFlow(QuestionPaperEngine.presets.first())
    val paperConfig: StateFlow<QuestionPaperConfig> = _paperConfig.asStateFlow()

    private val _generatedPaper = MutableStateFlow<GeneratedQuestionPaper?>(null)
    val generatedPaper: StateFlow<GeneratedQuestionPaper?> = _generatedPaper.asStateFlow()

    private val _isGeneratingPaper = MutableStateFlow(false)
    val isGeneratingPaper: StateFlow<Boolean> = _isGeneratingPaper.asStateFlow()

    private val _paperStatusMessage = MutableStateFlow<String?>(null)
    val paperStatusMessage: StateFlow<String?> = _paperStatusMessage.asStateFlow()

    private var returnTabFromPaper: AppScreen = AppScreen.HOME

    val historyList: StateFlow<List<ExplanationResponse>> = historyDao.getAllHistory()
        .map { list -> list.map { it.toExplanationResponse() } }
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    fun navigateTo(screen: AppScreen) {
        if (screen == AppScreen.PAPER_BUILDER && _currentScreen.value != AppScreen.PAPER_BUILDER) {
            returnTabFromPaper = _currentScreen.value
        }
        _currentScreen.value = screen
    }

    fun navigateBackFromPaperBuilder() {
        _currentScreen.value = returnTabFromPaper
    }

    fun updatePaperConfig(transform: (QuestionPaperConfig) -> QuestionPaperConfig) {
        _paperConfig.value = transform(_paperConfig.value)
    }

    fun applyPaperPreset(preset: QuestionPaperConfig) {
        _paperConfig.value = preset
        _paperStatusMessage.value = null
    }

    fun clearGeneratedPaper() {
        _generatedPaper.value = null
        _paperStatusMessage.value = null
    }

    fun setPaperStatusMessage(msg: String?) {
        _paperStatusMessage.value = msg
    }

    fun generateQuestionPaper() {
        val cfg = _paperConfig.value
        if (cfg.subject.isBlank() || cfg.className.isBlank() || cfg.syllabus.isBlank()) {
            _paperStatusMessage.value = "Please fill in Class, Subject, and Syllabus topics."
            return
        }
        _isGeneratingPaper.value = true
        _paperStatusMessage.value = null

        viewModelScope.launch {
            try {
                val paper = aiService.generateQuestionPaper(cfg, _selectedAiSource.value)
                _generatedPaper.value = paper
            } catch (e: Exception) {
                _paperStatusMessage.value = "Unable to generate question paper: ${e.message}"
            } finally {
                _isGeneratingPaper.value = false
            }
        }
    }

    fun updateQuery(text: String) {
        _searchQuery.value = text
    }

    fun selectAiSource(source: AiSource) {
        _selectedAiSource.value = source
        UserPreferences.setSelectedAiSource(getApplication(), source)
        val current = _currentExplanation.value
        if (current != null) {
            rewriteExplanation(current.question, _currentLevel.value, _currentMode.value, null)
        }
    }

    fun saveCustomApiKey(key: String) {
        val trimmed = key.trim()
        _customApiKey.value = trimmed
        UserPreferences.setCustomApiKey(getApplication(), trimmed)
        _apiKeyTestStatus.value = "API key saved."
    }

    fun testApiKey(key: String) {
        viewModelScope.launch {
            _isTestingKey.value = true
            _apiKeyTestStatus.value = "Testing connection with Gemini 3.5 Flash..."
            val result = aiService.validateApiKey(key)
            result.fold(
                onSuccess = { message ->
                    _apiKeyTestStatus.value = "✅ $message"
                    saveCustomApiKey(key)
                },
                onFailure = { err ->
                    _apiKeyTestStatus.value = "❌ ${err.message}"
                }
            )
            _isTestingKey.value = false
        }
    }

    fun selectLevel(level: ExplanationLevel) {
        _currentLevel.value = level
        val current = _currentExplanation.value
        if (current != null && current.level != level) {
            rewriteExplanation(current.question, level, _currentMode.value, null)
        }
    }

    fun selectMode(mode: ExplanationMode) {
        _currentMode.value = mode
        val current = _currentExplanation.value
        if (current != null && current.mode != mode) {
            rewriteExplanation(current.question, _currentLevel.value, mode, null)
        }
    }

    fun askQuestion(
        questionText: String = _searchQuery.value,
        level: ExplanationLevel = _currentLevel.value,
        mode: ExplanationMode = _currentMode.value
    ) {
        val trimmed = questionText.trim()
        if (trimmed.isBlank()) return

        stopReading()
        _isLoading.value = true
        _errorMessage.value = null
        _currentScreen.value = AppScreen.ASK_AI

        viewModelScope.launch {
            try {
                val response = aiService.getExplanation(
                    query = trimmed,
                    level = level,
                    mode = mode,
                    actionModifier = null,
                    targetSource = _selectedAiSource.value
                )
                _currentExplanation.value = response
                historyDao.insert(HistoryEntity.fromExplanationResponse(response))
            } catch (e: Exception) {
                _errorMessage.value = "Unable to generate explanation: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    private fun rewriteExplanation(
        questionText: String,
        level: ExplanationLevel,
        mode: ExplanationMode,
        actionModifier: String?
    ) {
        stopReading()
        _isLoading.value = true
        _errorMessage.value = null

        viewModelScope.launch {
            try {
                val response = aiService.getExplanation(
                    query = questionText,
                    level = level,
                    mode = mode,
                    actionModifier = actionModifier,
                    targetSource = _selectedAiSource.value
                )
                _currentExplanation.value = response
                historyDao.insert(HistoryEntity.fromExplanationResponse(response))
            } catch (e: Exception) {
                _errorMessage.value = "Failed to update explanation: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun executeAction(action: String) {
        val current = _currentExplanation.value ?: return

        when (action) {
            "simpler" -> {
                val nextLevel = when (current.level) {
                    ExplanationLevel.ADVANCED -> ExplanationLevel.DETAILED
                    ExplanationLevel.DETAILED -> ExplanationLevel.NORMAL
                    ExplanationLevel.NORMAL -> ExplanationLevel.SIMPLE
                    ExplanationLevel.SIMPLE, ExplanationLevel.VERY_SIMPLE -> ExplanationLevel.VERY_SIMPLE
                }
                _currentLevel.value = nextLevel
                rewriteExplanation(current.question, nextLevel, _currentMode.value, "simpler")
            }
            "deeper" -> {
                val nextLevel = when (current.level) {
                    ExplanationLevel.VERY_SIMPLE -> ExplanationLevel.SIMPLE
                    ExplanationLevel.SIMPLE -> ExplanationLevel.NORMAL
                    ExplanationLevel.NORMAL -> ExplanationLevel.DETAILED
                    ExplanationLevel.DETAILED, ExplanationLevel.ADVANCED -> ExplanationLevel.ADVANCED
                }
                _currentLevel.value = nextLevel
                rewriteExplanation(current.question, nextLevel, _currentMode.value, "deeper")
            }
            "example" -> {
                rewriteExplanation(current.question, _currentLevel.value, _currentMode.value, "example")
            }
            "summarize" -> {
                rewriteExplanation(current.question, _currentLevel.value, _currentMode.value, "summarize")
            }
            "quiz" -> {
                _activeQuizQuestions.value = current.getResolvedQuizQuestions()
            }
            "read_aloud" -> {
                toggleReadAloud(current)
            }
        }
    }

    private fun toggleReadAloud(response: ExplanationResponse) {
        if (_isSpeaking.value) {
            stopReading()
        } else {
            val textToRead = StringBuilder().apply {
                append("Quick Answer: ").append(response.quickAnswer).append(". ")
                append("Easy Explanation: ").append(response.easyExplanation).append(". ")
                append("Example: ").append(response.example).append(". ")
                append("Key Points: ").append(response.keyPoints.joinToString(", ")).append(".")
            }.toString()

            speechHelper.setSpeechRate(_speechRate.value)
            speechHelper.speak(textToRead) { isPlaying ->
                _isSpeaking.value = isPlaying
            }
        }
    }

    fun stopReading() {
        speechHelper.stop()
        _isSpeaking.value = false
    }

    fun dismissQuiz() {
        _activeQuizQuestions.value = emptyList()
    }

    fun deleteHistoryItem(id: String) {
        viewModelScope.launch {
            historyDao.deleteById(id)
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            historyDao.clearAll()
        }
    }

    fun selectHistoryItem(item: ExplanationResponse) {
        _currentExplanation.value = item
        _currentLevel.value = item.level
        _currentMode.value = item.mode
        _searchQuery.value = item.question
        _currentScreen.value = AppScreen.ASK_AI
    }

    fun setSpeechRate(rate: Float) {
        _speechRate.value = rate
        speechHelper.setSpeechRate(rate)
    }

    fun setDarkTheme(darkTheme: Boolean?) {
        _isDarkTheme.value = darkTheme
    }

    fun toggleDarkTheme() {
        _isDarkTheme.value = when (_isDarkTheme.value) {
            null -> true
            true -> false
            false -> null
        }
    }

    override fun onCleared() {
        super.onCleared()
        speechHelper.destroy()
    }
}
