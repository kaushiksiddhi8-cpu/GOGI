package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShortText
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AmberTertiary
import com.example.ui.theme.CyanSecondary
import com.example.ui.theme.Emerald500
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.Rose500
import com.example.ui.theme.Violet500

@Composable
fun ActionButtonsRow(
    isSpeaking: Boolean,
    onActionClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val actions = listOf(
        ActionButtonItem("simpler", "Explain Simpler", Icons.AutoMirrored.Filled.TrendingDown, Emerald500),
        ActionButtonItem("deeper", "Explain Deeper", Icons.AutoMirrored.Filled.TrendingUp, Violet500),
        ActionButtonItem("example", "Give an Example", Icons.Default.Lightbulb, AmberTertiary),
        ActionButtonItem("summarize", "Summarize", Icons.AutoMirrored.Filled.ShortText, CyanSecondary),
        ActionButtonItem("quiz", "Quiz Me", Icons.Default.Quiz, IndigoPrimary),
        ActionButtonItem(
            "read_aloud",
            if (isSpeaking) "Stop Reading" else "Read Aloud",
            if (isSpeaking) Icons.Default.Stop else Icons.AutoMirrored.Filled.VolumeUp,
            if (isSpeaking) Rose500 else CyanSecondary
        )
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        actions.forEach { item ->
            val isTtsActive = item.id == "read_aloud" && isSpeaking
            val btnColor by animateColorAsState(
                targetValue = if (isTtsActive) Rose500 else item.color,
                label = "btn_${item.id}"
            )

            OutlinedButton(
                onClick = { onActionClick(item.id) },
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = if (isTtsActive) Rose500.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surface,
                    contentColor = btnColor
                ),
                border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(
                    brush = androidx.compose.ui.graphics.SolidColor(btnColor.copy(alpha = 0.7f))
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                modifier = Modifier.testTag("action_btn_${item.id}")
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = item.label,
                    modifier = Modifier
                        .size(16.dp)
                        .padding(end = 4.dp),
                    tint = btnColor
                )
                Text(
                    text = item.label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp
                )
            }
        }
    }
}

private data class ActionButtonItem(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val color: Color
)
