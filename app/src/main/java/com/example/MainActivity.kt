package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.example.ui.AppScreen
import com.example.ui.ExplainItViewModel
import com.example.ui.components.ExplainItBottomNavBar
import com.example.ui.screens.AskAiScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LearnScreen
import com.example.ui.screens.QuestionPaperScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.ExplainItTheme

class MainActivity : ComponentActivity() {

    private val viewModel: ExplainItViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val userDarkThemePreference by viewModel.isDarkTheme.collectAsState()
            val useDarkTheme = userDarkThemePreference ?: isSystemInDarkTheme()

            ExplainItTheme(darkTheme = useDarkTheme) {
                MainContent(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun MainContent(viewModel: ExplainItViewModel) {
    val currentScreen by viewModel.currentScreen.collectAsState()

    // Handle back button for secondary screens
    if (currentScreen != AppScreen.HOME && currentScreen != AppScreen.PAPER_BUILDER) {
        BackHandler {
            viewModel.stopReading()
            viewModel.navigateTo(AppScreen.HOME)
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            ExplainItBottomNavBar(
                currentScreen = currentScreen,
                onScreenSelected = { screen ->
                    viewModel.stopReading()
                    viewModel.navigateTo(screen)
                }
            )
        }
    ) { innerPadding ->
        Crossfade(
            targetState = currentScreen,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            label = "screen_crossfade"
        ) { screen ->
            when (screen) {
                AppScreen.HOME -> HomeScreen(viewModel = viewModel)
                AppScreen.ASK_AI -> AskAiScreen(viewModel = viewModel)
                AppScreen.LEARN -> LearnScreen(viewModel = viewModel)
                AppScreen.PAPER_BUILDER -> QuestionPaperScreen(viewModel = viewModel)
                AppScreen.HISTORY -> HistoryScreen(viewModel = viewModel)
                AppScreen.SETTINGS -> SettingsScreen(viewModel = viewModel)
            }
        }
    }
}
