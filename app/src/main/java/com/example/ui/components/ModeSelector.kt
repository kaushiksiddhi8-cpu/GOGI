package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ExplanationMode
import com.example.ui.theme.KidThemeColor
import com.example.ui.theme.SimpleThemeColor
import com.example.ui.theme.StandardThemeColor
import com.example.ui.theme.StudentThemeColor

@Composable
fun ModeSelector(
    selectedMode: ExplanationMode,
    onModeSelected: (ExplanationMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = "Learning Mode",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ExplanationMode.entries.forEach { mode ->
                val isSelected = mode == selectedMode
                val modeColor = when (mode) {
                    ExplanationMode.KID -> KidThemeColor
                    ExplanationMode.STUDENT -> StudentThemeColor
                    ExplanationMode.STANDARD -> StandardThemeColor
                    ExplanationMode.SIMPLE -> SimpleThemeColor
                }

                val backgroundColor by animateColorAsState(
                    targetValue = if (isSelected) modeColor.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant,
                    label = "mode_bg_${mode.id}"
                )
                val borderColor by animateColorAsState(
                    targetValue = if (isSelected) modeColor else Color.Transparent,
                    label = "mode_border_${mode.id}"
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("mode_card_${mode.id}")
                        .clip(RoundedCornerShape(14.dp))
                        .background(backgroundColor)
                        .border(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = borderColor,
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable { onModeSelected(mode) }
                        .padding(vertical = 10.dp, horizontal = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = mode.iconEmoji,
                            fontSize = 20.sp
                        )
                        Text(
                            text = mode.shortLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) modeColor else MaterialTheme.colorScheme.onSurface,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
            }
        }
    }
}
