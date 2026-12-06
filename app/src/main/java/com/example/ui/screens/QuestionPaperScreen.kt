package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.QuestionPaperEngine
import com.example.model.GeneratedQuestionPaper
import com.example.model.PaperDifficulty
import com.example.model.QuestionPaperConfig
import com.example.model.QuestionPaperSectionType
import com.example.ui.ExplainItViewModel
import com.example.ui.theme.CyanSecondary
import com.example.ui.theme.Emerald500
import com.example.ui.theme.IndigoPrimary
import com.example.util.QuestionPaperPdfGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun QuestionPaperScreen(
    viewModel: ExplainItViewModel,
    modifier: Modifier = Modifier
) {
    val config by viewModel.paperConfig.collectAsState()
    val generatedPaper by viewModel.generatedPaper.collectAsState()
    val isGenerating by viewModel.isGeneratingPaper.collectAsState()
    val statusMessage by viewModel.paperStatusMessage.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showAnswerKeyView by remember { mutableStateOf(false) }

    BackHandler {
        if (generatedPaper != null) {
            viewModel.clearGeneratedPaper()
            showAnswerKeyView = false
        } else {
            viewModel.navigateBackFromPaperBuilder()
        }
    }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val paper = generatedPaper
        if (uri != null && paper != null) {
            scope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            QuestionPaperPdfGenerator.writePdfToStream(paper, out)
                        }
                    }
                    viewModel.setPaperStatusMessage("PDF saved successfully!")
                } catch (e: Exception) {
                    viewModel.setPaperStatusMessage("Failed to save PDF: ${e.message}")
                }
            }
        }
    }

    fun shareGeneratedPdf(paper: GeneratedQuestionPaper) {
        scope.launch {
            try {
                val uri = withContext(Dispatchers.IO) {
                    QuestionPaperPdfGenerator.savePdfToCacheAndGetUri(context, paper)
                }
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/pdf"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, "${paper.config.className} ${paper.config.subject} Question Paper")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(shareIntent, "Share Question Paper PDF"))
            } catch (e: Exception) {
                viewModel.setPaperStatusMessage("Unable to share PDF: ${e.message}")
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(6.dp))

        // Top Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        if (generatedPaper != null) {
                            viewModel.clearGeneratedPaper()
                            showAnswerKeyView = false
                        } else {
                            viewModel.navigateBackFromPaperBuilder()
                        }
                    },
                    modifier = Modifier.testTag("paper_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back"
                    )
                }
                Column {
                    Text(
                        text = "Question Paper PDF",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (generatedPaper != null) "Printable Exam Sheet & PDF Export" else "Build from Syllabus, Class & Marks",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (!statusMessage.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = IndigoPrimary.copy(alpha = 0.1f),
                border = BorderStroke(1.dp, IndigoPrimary.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = Emerald500,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = statusMessage!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (generatedPaper == null) {
            QuestionPaperSetupView(
                config = config,
                isGenerating = isGenerating,
                onConfigChange = { transform -> viewModel.updatePaperConfig(transform) },
                onApplyPreset = { preset -> viewModel.applyPaperPreset(preset) },
                onGenerate = {
                    showAnswerKeyView = false
                    viewModel.generateQuestionPaper()
                }
            )
        } else {
            val paper = generatedPaper!!
            QuestionPaperPreviewView(
                paper = paper,
                isGenerating = isGenerating,
                showAnswerKeyView = showAnswerKeyView,
                onToggleAnswerKey = { showAnswerKeyView = it },
                onEditSetup = {
                    viewModel.clearGeneratedPaper()
                    showAnswerKeyView = false
                },
                onRegenerate = { viewModel.generateQuestionPaper() },
                onSavePdf = {
                    savePdfLauncher.launch(QuestionPaperPdfGenerator.suggestedFileName(paper))
                },
                onSharePdf = { shareGeneratedPdf(paper) },
                onPrintPdf = {
                    try {
                        QuestionPaperPdfGenerator.printQuestionPaper(context, paper)
                    } catch (e: Exception) {
                        viewModel.setPaperStatusMessage("Print service unavailable: ${e.message}")
                    }
                }
            )
        }
    }
}

@Composable
private fun QuestionPaperSetupView(
    config: QuestionPaperConfig,
    isGenerating: Boolean,
    onConfigChange: ((QuestionPaperConfig) -> QuestionPaperConfig) -> Unit,
    onApplyPreset: (QuestionPaperConfig) -> Unit,
    onGenerate: () -> Unit
) {
    var showAdvancedOptions by remember { mutableStateOf(false) }
    var marksInput by remember(config.totalMarks) { mutableStateOf(config.totalMarks.toString()) }
    val blueprint = remember(config.totalMarks) { QuestionPaperEngine.allocateBlueprint(config.totalMarks) }

    val classOptions = listOf("Class 5", "Class 8", "Class 10", "Class 12", "College Year 1")
    val subjectOptions = listOf("Science", "Mathematics", "Physics", "Chemistry", "Biology", "English", "History", "Computer Science")
    val marksOptions = listOf(20, 25, 40, 50, 80, 100)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Quick Templates
        item {
            Text(
                text = "Quick Templates",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(QuestionPaperEngine.presets) { preset ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (config.subject == preset.subject && config.className == preset.className && config.totalMarks == preset.totalMarks) {
                                IndigoPrimary
                            } else {
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                            }
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onApplyPreset(preset) }
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                            Text(
                                text = "${preset.className} • ${preset.subject}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = IndigoPrimary
                            )
                            Text(
                                text = "${preset.totalMarks} Marks • ${preset.durationMinutes}m",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Class & Subject Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "1. Class / Grade & Subject",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = IndigoPrimary
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        classOptions.forEach { cls ->
                            FilterChip(
                                selected = config.className.equals(cls, ignoreCase = true),
                                onClick = { onConfigChange { it.copy(className = cls) } },
                                label = { Text(cls, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = IndigoPrimary.copy(alpha = 0.15f),
                                    selectedLabelColor = IndigoPrimary
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    OutlinedTextField(
                        value = config.className,
                        onValueChange = { valStr -> onConfigChange { it.copy(className = valStr) } },
                        label = { Text("Class / Grade") },
                        placeholder = { Text("e.g., Class 10, Grade 8, B.Sc. Sem 2") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = IndigoPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("paper_class_input")
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        subjectOptions.forEach { subj ->
                            FilterChip(
                                selected = config.subject.equals(subj, ignoreCase = true),
                                onClick = { onConfigChange { it.copy(subject = subj) } },
                                label = { Text(subj, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CyanSecondary.copy(alpha = 0.15f),
                                    selectedLabelColor = CyanSecondary
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    OutlinedTextField(
                        value = config.subject,
                        onValueChange = { subj -> onConfigChange { it.copy(subject = subj) } },
                        label = { Text("Subject") },
                        placeholder = { Text("e.g., Science, Mathematics, History") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = IndigoPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("paper_subject_input")
                    )
                }
            }
        }

        // Syllabus Input Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "2. Syllabus & Chapters",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = IndigoPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "List chapters or key topics separated by commas or new lines.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = config.syllabus,
                        onValueChange = { syl -> onConfigChange { it.copy(syllabus = syl) } },
                        label = { Text("Syllabus Topics") },
                        placeholder = { Text("e.g., Photosynthesis, Electricity, Pythagorean Theorem, World War II") },
                        minLines = 3,
                        maxLines = 6,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = IndigoPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("paper_syllabus_input")
                    )
                }
            }
        }

        // Marks & Blueprint Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "3. Total Marks & Paper Blueprint",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = IndigoPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        marksOptions.forEach { m ->
                            FilterChip(
                                selected = config.totalMarks == m,
                                onClick = {
                                    marksInput = m.toString()
                                    onConfigChange {
                                        it.copy(
                                            totalMarks = m,
                                            durationMinutes = QuestionPaperEngine.suggestDurationMinutes(m)
                                        )
                                    }
                                },
                                label = { Text("$m Marks", fontWeight = FontWeight.SemiBold, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = IndigoPrimary.copy(alpha = 0.15f),
                                    selectedLabelColor = IndigoPrimary
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = marksInput,
                            onValueChange = { text ->
                                val filtered = text.filter { it.isDigit() }.take(3)
                                marksInput = filtered
                                val parsed = filtered.toIntOrNull()
                                if (parsed != null && parsed in 5..200) {
                                    onConfigChange {
                                        it.copy(
                                            totalMarks = parsed,
                                            durationMinutes = QuestionPaperEngine.suggestDurationMinutes(parsed)
                                        )
                                    }
                                }
                            },
                            label = { Text("Custom Marks (5-200)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("paper_marks_input")
                        )

                        OutlinedTextField(
                            value = config.durationMinutes.toString(),
                            onValueChange = { text ->
                                val parsed = text.filter { it.isDigit() }.take(3).toIntOrNull()
                                if (parsed != null && parsed >= 10) {
                                    onConfigChange { it.copy(durationMinutes = parsed) }
                                }
                            },
                            label = { Text("Time (mins)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "Auto-Balanced Paper Blueprint (${blueprint.sumOf { it.totalMarks }} Marks):",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            blueprint.forEach { sec ->
                                Text(
                                    text = "• ${sec.sectionLabel}: ${sec.questionCount} × ${sec.marksPerQuestion}m (${sec.title}) = ${sec.totalMarks}m",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // Optional Institution / Difficulty / Answer Key Settings
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showAdvancedOptions = !showAdvancedOptions },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Exam Header, Difficulty & Answer Key",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${config.difficulty.label} • Answer Key: ${if (config.includeAnswerKey) "Included" else "Off"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = if (showAdvancedOptions) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = "Toggle exam header options"
                        )
                    }

                    AnimatedVisibility(visible = showAdvancedOptions) {
                        Column(
                            modifier = Modifier.padding(top = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = config.institutionName,
                                onValueChange = { inst -> onConfigChange { it.copy(institutionName = inst) } },
                                label = { Text("School / Institution Header") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = config.examTitle,
                                onValueChange = { title -> onConfigChange { it.copy(examTitle = title) } },
                                label = { Text("Examination Title") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            Text(
                                text = "Difficulty Level",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PaperDifficulty.entries.forEach { diff ->
                                    FilterChip(
                                        selected = config.difficulty == diff,
                                        onClick = { onConfigChange { it.copy(difficulty = diff) } },
                                        label = { Text(diff.label, fontSize = 12.sp) }
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Include Answer Key & Marking Scheme",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = "Appends an answer key page to the exported PDF",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = config.includeAnswerKey,
                                    onCheckedChange = { checked -> onConfigChange { it.copy(includeAnswerKey = checked) } }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Generate CTA
        item {
            Button(
                onClick = onGenerate,
                enabled = !isGenerating && config.subject.isNotBlank() && config.className.isNotBlank() && config.syllabus.isNotBlank(),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("paper_generate_button")
            ) {
                if (isGenerating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = Color.White,
                        strokeWidth = 2.5.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Generating PDF Question Paper...", fontWeight = FontWeight.Bold)
                } else {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Generate PDF Question Paper",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
            }
            Spacer(modifier = Modifier.height(28.dp))
        }
    }
}

@Composable
private fun QuestionPaperPreviewView(
    paper: GeneratedQuestionPaper,
    isGenerating: Boolean,
    showAnswerKeyView: Boolean,
    onToggleAnswerKey: (Boolean) -> Unit,
    onEditSetup: () -> Unit,
    onRegenerate: () -> Unit,
    onSavePdf: () -> Unit,
    onSharePdf: () -> Unit,
    onPrintPdf: () -> Unit
) {
    val paperInk = Color(0xFF0F172A)
    val paperMuted = Color(0xFF475569)
    val paperBorder = Color(0xFFCBD5E1)
    val paperTint = Color(0xFFF8FAFC)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Primary PDF Action Buttons
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onSavePdf,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("paper_save_pdf_button")
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save PDF", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }

                OutlinedButton(
                    onClick = onSharePdf,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("paper_share_pdf_button")
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share PDF", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }

                IconButton(
                    onClick = onPrintPdf,
                    modifier = Modifier
                        .size(48.dp)
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                        .testTag("paper_print_pdf_button")
                ) {
                    Icon(Icons.Default.Print, contentDescription = "Print PDF")
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Secondary Toolbar: Edit, Regenerate, Paper vs Answer Key Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = !showAnswerKeyView,
                    onClick = { onToggleAnswerKey(false) },
                    leadingIcon = { Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Question Paper", fontSize = 12.sp) }
                )

                if (paper.config.includeAnswerKey) {
                    FilterChip(
                        selected = showAnswerKeyView,
                        onClick = { onToggleAnswerKey(true) },
                        leadingIcon = { Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Answer Key", fontSize = 12.sp) },
                        modifier = Modifier.testTag("paper_toggle_answer_key")
                    )
                }

                FilterChip(
                    selected = false,
                    onClick = onRegenerate,
                    enabled = !isGenerating,
                    leadingIcon = { Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text(if (isGenerating) "Refreshing..." else "Regenerate", fontSize = 12.sp) }
                )

                FilterChip(
                    selected = false,
                    onClick = onEditSetup,
                    leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Edit Setup", fontSize = 12.sp) },
                    modifier = Modifier.testTag("paper_edit_setup_button")
                )
            }
        }

        // Authentic Printable White A4 Sheet Card
        item {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color.White,
                    shadowElevation = 6.dp,
                    border = BorderStroke(1.dp, paperBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .testTag("paper_sheet_preview")
                ) {
                    Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 22.dp)) {
                        if (!showAnswerKeyView) {
                            // Formal Exam Paper Header
                            Text(
                                text = paper.config.institutionName.uppercase(),
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = paperInk,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = paper.config.examTitle.uppercase(),
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = paperInk,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 2.dp)
                            )

                            Spacer(modifier = Modifier.height(8.dp))
                            HorizontalDivider(thickness = 1.5.dp, color = paperInk)
                            Spacer(modifier = Modifier.height(2.dp))
                            HorizontalDivider(thickness = 0.7.dp, color = paperBorder)
                            Spacer(modifier = Modifier.height(10.dp))

                            // Metadata Grid
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Class: ${paper.config.className}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = paperInk
                                )
                                Text(
                                    text = "Subject: ${paper.config.subject}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = paperInk
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            val hrs = paper.config.durationMinutes / 60
                            val mins = paper.config.durationMinutes % 60
                            val timeStr = buildString {
                                if (hrs > 0) append("${hrs}h ")
                                if (mins > 0 || hrs == 0) append("${mins}m")
                            }.trim()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Time Allowed: $timeStr",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.5.sp,
                                    color = paperMuted
                                )
                                Text(
                                    text = "Max. Marks: ${paper.computedTotalMarks()}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp,
                                    color = paperInk
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // General Instructions Box
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(paperTint)
                                    .border(1.dp, paperBorder, RoundedCornerShape(6.dp))
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = "General Instructions:",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = paperInk
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                paper.generalInstructions.forEachIndexed { idx, inst ->
                                    Text(
                                        text = "${idx + 1}. $inst",
                                        fontSize = 11.sp,
                                        color = paperMuted,
                                        lineHeight = 15.sp
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // Sections
                            paper.sections.forEach { section ->
                                Surface(
                                    color = paperTint,
                                    shape = RoundedCornerShape(4.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "${section.sectionLabel} — ${section.title.uppercase()} (${section.sectionTotalMarks} Marks)",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = IndigoPrimary,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 6.dp, horizontal = 8.dp)
                                    )
                                }
                                Text(
                                    text = section.instructions,
                                    fontStyle = FontStyle.Italic,
                                    fontSize = 11.sp,
                                    color = paperMuted,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp, bottom = 10.dp)
                                )

                                section.questions.forEach { q ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(bottom = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Text(
                                            text = "Q${q.number}. ${q.text}",
                                            fontFamily = FontFamily.Serif,
                                            fontSize = 12.5.sp,
                                            color = paperInk,
                                            lineHeight = 18.sp,
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(end = 10.dp)
                                        )
                                        Text(
                                            text = if (q.marks == 1) "[1]" else "[${q.marks}]",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.5.sp,
                                            color = paperMuted
                                        )
                                    }

                                    if (q.type == QuestionPaperSectionType.MCQ && q.options.isNotEmpty()) {
                                        val tags = listOf("a", "b", "c", "d")
                                        Column(
                                            modifier = Modifier.padding(start = 18.dp, bottom = 10.dp),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            q.options.forEachIndexed { idx, opt ->
                                                Text(
                                                    text = "(${tags.getOrElse(idx) { "${idx + 1}" }}) $opt",
                                                    fontSize = 11.5.sp,
                                                    color = paperInk,
                                                    lineHeight = 16.sp
                                                )
                                            }
                                        }
                                    } else {
                                        Spacer(modifier = Modifier.height(6.dp))
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                            }

                            HorizontalDivider(thickness = 0.8.dp, color = paperBorder)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "*** END OF QUESTION PAPER ***",
                                fontStyle = FontStyle.Italic,
                                fontSize = 11.sp,
                                color = paperMuted,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = "Generated via ${paper.sourceBadge}",
                                fontSize = 10.sp,
                                color = paperMuted.copy(alpha = 0.8f),
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp)
                            )
                        } else {
                            // Answer Key Sheet View
                            Text(
                                text = "MARKING SCHEME & ANSWER KEY",
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = paperInk,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = "${paper.config.examTitle} • ${paper.config.className} • ${paper.config.subject}",
                                fontSize = 11.5.sp,
                                color = paperMuted,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 3.dp, bottom = 10.dp)
                            )
                            HorizontalDivider(thickness = 1.2.dp, color = paperInk)
                            Spacer(modifier = Modifier.height(12.dp))

                            paper.sections.forEach { section ->
                                Text(
                                    text = "${section.sectionLabel} — ${section.title}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = IndigoPrimary,
                                    modifier = Modifier.padding(bottom = 6.dp)
                                )
                                section.questions.forEach { q ->
                                    Column(modifier = Modifier.padding(bottom = 8.dp)) {
                                        Text(
                                            text = "Q${q.number} [${q.marks} Mark${if (q.marks > 1) "s" else ""}]: ${q.answerKey}",
                                            fontSize = 12.sp,
                                            color = paperInk,
                                            lineHeight = 17.sp
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(28.dp))
        }
    }
}
