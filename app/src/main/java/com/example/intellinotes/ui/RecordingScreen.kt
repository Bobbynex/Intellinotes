package com.example.intellinotes.ui

import android.content.ClipData
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.intellinotes.util.SupportedLanguages
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// ── Recording mode enum ───────────────────────────────────────────────────────
enum class RecordingMode(
    val label: String,
    val icon: ImageVector,
    val description: String
) {
    GENERAL(
        label = "General Recording",
        icon = Icons.Default.Mic,
        description = "Record notes, meetings, lectures"
    ),
    MEDICAL(
        label = "Medical Recording",
        icon = Icons.Default.LocalHospital,
        description = "Record your doctor consultation"
    ),
    CONSULTATION(
        label = "AI Consultation",
        icon = Icons.Default.HealthAndSafety,
        description = "Chat with AI about your health"
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordingScreen(
    viewModel: NotesViewModel,
    onMicClick: () -> Unit
) {
    var selectedMode by remember { mutableStateOf(RecordingMode.GENERAL) }
    var showModeDropdown by remember { mutableStateOf(false) }

    // Medical speaker state lives here so it persists across recompositions
    var activeSpeaker by remember { mutableStateOf(ActiveSpeaker.NONE) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF5F5F5))
    ) {
        // ── Mode selector ─────────────────────────────────────
        Surface(
            color = Color.White,
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                ExposedDropdownMenuBox(
                    expanded = showModeDropdown,
                    onExpandedChange = { showModeDropdown = !showModeDropdown },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = selectedMode.label,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Recording Mode", fontSize = 11.sp, color = Color.Gray) },
                        leadingIcon = {
                            Icon(
                                selectedMode.icon,
                                contentDescription = null,
                                tint = Color(0xFF1565C0),
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = showModeDropdown)
                        },
                        modifier = Modifier
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.Black,
                            unfocusedTextColor = Color.Black,
                            unfocusedContainerColor = Color(0xFFF5F5F5),
                            focusedContainerColor = Color(0xFFF5F5F5),
                            focusedBorderColor = Color(0xFF1565C0),
                            unfocusedBorderColor = Color(0xFFE0E0E0)
                        ),
                        textStyle = LocalTextStyle.current.copy(
                            fontWeight = FontWeight.Medium,
                            fontSize = 15.sp
                        )
                    )
                    ExposedDropdownMenu(
                        expanded = showModeDropdown,
                        onDismissRequest = { showModeDropdown = false },
                        modifier = Modifier.background(Color.White)
                    ) {
                        RecordingMode.entries.forEach { mode ->
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(
                                            text = mode.label,
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 14.sp,
                                            color = if (mode == selectedMode) Color(0xFF1565C0) else Color.Black
                                        )
                                        Text(
                                            text = mode.description,
                                            fontSize = 11.sp,
                                            color = Color.Gray
                                        )
                                    }
                                },
                                leadingIcon = {
                                    Icon(
                                        mode.icon,
                                        contentDescription = null,
                                        tint = if (mode == selectedMode) Color(0xFF1565C0) else Color.Gray,
                                        modifier = Modifier.size(20.dp)
                                    )
                                },
                                onClick = {
                                    selectedMode = mode
                                    showModeDropdown = false
                                    // Reset speaker state when switching modes
                                    activeSpeaker = ActiveSpeaker.NONE
                                    viewModel.updateLanguage(SupportedLanguages.deviceDefault)
                                },
                                modifier = Modifier.background(
                                    if (mode == selectedMode) Color(0xFFE3F2FD) else Color.White
                                )
                            )
                        }
                    }
                }
            }
        }

        // ── Page content swaps by mode ────────────────────────
        AnimatedContent(
            targetState = selectedMode,
            transitionSpec = {
                fadeIn(tween(200)) togetherWith fadeOut(tween(150))
            },
            label = "recording_mode_transition",
            modifier = Modifier.weight(1f)
        ) { mode ->
            when (mode) {
                RecordingMode.GENERAL -> GeneralRecordingContent(
                    viewModel = viewModel,
                    onMicClick = onMicClick
                )
                RecordingMode.MEDICAL -> MedicalRecordingScreen(
                    viewModel = viewModel,
                    activeSpeaker = activeSpeaker,
                    onDoctorMicClick = {
                        activeSpeaker = ActiveSpeaker.DOCTOR
                        viewModel.startMedicalSegment("Doctor", onMicClick)
                    },
                    onPatientMicClick = {
                        activeSpeaker = ActiveSpeaker.PATIENT
                        viewModel.startMedicalSegment("Patient", onMicClick)
                    },
                    onStopClick = {
                        activeSpeaker = ActiveSpeaker.NONE
                        onMicClick()
                    }
                )
                RecordingMode.CONSULTATION -> AiConsultationScreen(
                    viewModel = viewModel
                )
            }
        }
    }
}

// ── General Recording content ─────────────────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GeneralRecordingContent(
    viewModel: NotesViewModel,
    onMicClick: () -> Unit
) {
    val uiState = viewModel.uiState
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    var showLanguagePicker by remember { mutableStateOf(false) }

    var seconds by remember { mutableIntStateOf(0) }
    LaunchedEffect(uiState.isListening) {
        if (uiState.isListening) {
            while (true) {
                delay(1000)
                seconds++
            }
        } else {
            seconds = 0
        }
    }
    val timerText = remember(seconds) {
        val hrs = seconds / 3600
        val mins = (seconds % 3600) / 60
        val secs = seconds % 60
        if (hrs > 0) "%02d:%02d:%02d".format(hrs, mins, secs)
        else "%02d:%02d".format(mins, secs)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF5F5F5))
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        // Timer and Status Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (uiState.isListening) "● Recording" else "● Ready",
                    color = if (uiState.isListening) Color.Red else Color(0xFF2E7D32),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp
                )
                Text(
                    text = timerText,
                    color = Color(0xFF0D47A1),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 24.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Language Selection
        var expanded by remember { mutableStateOf(false) }
        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = !expanded },
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = uiState.selectedLanguage.displayName,
                onValueChange = {},
                readOnly = true,
                label = { Text("Recording Language", fontWeight = FontWeight.ExtraBold, color = Color.Black) },
                leadingIcon = {
                    Icon(Icons.Default.Language, contentDescription = null, tint = Color(0xFF0D47A1))
                },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                modifier = Modifier
                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                textStyle = LocalTextStyle.current.copy(
                    color = Color(0xFF0D47A1),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color(0xFF0D47A1),
                    unfocusedTextColor = Color(0xFF0D47A1),
                    unfocusedContainerColor = Color.White,
                    focusedContainerColor = Color.White,
                    focusedBorderColor = Color(0xFF0D47A1),
                    unfocusedBorderColor = Color(0xFF0D47A1),
                    unfocusedLabelColor = Color.Black,
                    focusedLabelColor = Color(0xFF0D47A1)
                )
            )
            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier.background(Color.White)
            ) {
                SupportedLanguages.items.forEach { option ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                option.displayName,
                                color = Color.Black,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp
                            )
                        },
                        onClick = { viewModel.updateLanguage(option); expanded = false },
                        modifier = Modifier.background(Color.White)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Record Button
        Button(
            onClick = onMicClick,
            modifier = Modifier.size(110.dp).align(Alignment.CenterHorizontally),
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (uiState.isListening) Color(0xFFC62828) else Color(0xFF1565C0)
            ),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp)
        ) {
            Text(
                text = if (uiState.isListening) "STOP" else "REC",
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 20.sp
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Title
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("📌 Note Title", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = Color.Black)
            if (uiState.draftText.isNotBlank()) {
                TextButton(
                    onClick = { viewModel.generateAiTitle() },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    modifier = Modifier.height(28.dp)
                ) {
                    Icon(
                        Icons.Default.AutoFixHigh,
                        null,
                        tint = Color(0xFF1565C0),
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        "Smart title",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1565C0)
                    )
                }
            }
        }
        OutlinedTextField(
            value = uiState.draftTitle,
            onValueChange = { viewModel.updateTitle(it) },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Enter title...", color = Color.LightGray) },
            shape = RoundedCornerShape(8.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.Black,
                unfocusedTextColor = Color.Black,
                unfocusedContainerColor = Color.White,
                focusedContainerColor = Color.White,
                focusedBorderColor = Color(0xFF1565C0)
            ),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Transcription header
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("📝 Transcription", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = Color.Black)
            if (uiState.draftText.isNotBlank()) {
                TextButton(onClick = { viewModel.updateText("") }) {
                    Text("Clear", color = Color.Red, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Detected language + translate row
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
        ) {
            if (uiState.detectedLanguageName.isNotBlank()) {
                Surface(
                    color = Color(0xFFE3F2FD),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Color(0xFF2196F3).copy(alpha = 0.2f))
                ) {
                    Text(
                        text = "Detected: ${uiState.detectedLanguageName}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1565C0),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            if (uiState.draftText.isNotBlank() && !uiState.isListening) {
                Box {
                    TextButton(
                        onClick = { showLanguagePicker = true },
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Icon(
                            Icons.Default.Translate,
                            null,
                            modifier = Modifier.size(16.dp),
                            tint = Color(0xFF4A148C)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            "Translate to...",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF4A148C)
                        )
                    }
                    DropdownMenu(
                        expanded = showLanguagePicker,
                        onDismissRequest = { showLanguagePicker = false }
                    ) {
                        SupportedLanguages.items.filter { it.mlKitCode != null }.forEach { language ->
                            DropdownMenuItem(
                                text = { Text(language.displayName) },
                                onClick = {
                                    showLanguagePicker = false
                                    language.mlKitCode?.let { viewModel.translateAllSections(it) }
                                }
                            )
                        }
                    }
                }
                if (uiState.isTranslating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = Color(0xFF4A148C)
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            if (uiState.translatedText.isNotBlank()) {
                TextButton(
                    onClick = { viewModel.toggleTranscriptTranslation() },
                    modifier = Modifier.height(32.dp)
                ) {
                    Text(
                        if (uiState.isShowingTranslationTranscript) "Show Original" else "Show Translation",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1565C0)
                    )
                }
            }
        }

        // Transcription card
        Card(
            modifier = Modifier.fillMaxWidth().height(180.dp),
            shape = RoundedCornerShape(12.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (uiState.isShowingTranslationTranscript) Color(0xFFE8F5E9) else Color.White
            ),
            border = BorderStroke(
                1.dp,
                if (uiState.isShowingTranslationTranscript) Color(0xFF2E7D32) else Color.LightGray
            )
        ) {
            Box(modifier = Modifier.padding(12.dp).verticalScroll(rememberScrollState())) {
                val displayText = if (uiState.isShowingTranslationTranscript)
                    uiState.translatedText else uiState.draftText
                Text(
                    text = displayText.ifBlank {
                        if (uiState.isListening) "Listening..." else "Tap REC to start transcribing..."
                    },
                    fontSize = 16.sp,
                    color = if (displayText.isBlank() && !uiState.isListening) Color.LightGray else Color.Black,
                    lineHeight = 22.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        // AI Summary
        if (uiState.draftText.isNotBlank()) {
            Spacer(modifier = Modifier.height(24.dp))
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("🤖 AI Summary", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = Color.Black)
                if (uiState.generatedSummary.isNotBlank()) {
                    IconButton(onClick = {
                        scope.launch {
                            val clipData = ClipData.newPlainText("Summary", uiState.generatedSummary)
                            clipboard.setClipEntry(ClipEntry(clipData))
                            viewModel.showMessage("Summary copied")
                        }
                    }) {
                        Icon(
                            Icons.Default.ContentCopy,
                            null,
                            tint = Color(0xFF1565C0),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            if (uiState.generatedSummary.isNotBlank()) {
                Card(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 80.dp, max = 150.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFE3F2FD)),
                    border = BorderStroke(1.dp, Color(0xFF1565C0))
                ) {
                    Box(modifier = Modifier.padding(12.dp).verticalScroll(rememberScrollState())) {
                        Text(
                            uiState.generatedSummary,
                            fontSize = 14.sp,
                            color = Color.Black,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            } else {
                OutlinedButton(
                    onClick = { viewModel.summarizeText() },
                    enabled = !uiState.isSummarizing && !uiState.isListening,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, Color(0xFF1565C0))
                ) {
                    if (uiState.isSummarizing) CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp
                    )
                    else Text("Generate Summary", color = Color(0xFF1565C0), fontWeight = FontWeight.Bold)
                }
            }
        }

        // Action Items
        if (uiState.generatedActionItems.isNotBlank()) {
            Spacer(modifier = Modifier.height(24.dp))
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("✅ Action Needed", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = Color.Black)
                IconButton(onClick = {
                    scope.launch {
                        val clipData = ClipData.newPlainText("Tasks", uiState.generatedActionItems)
                        clipboard.setClipEntry(ClipEntry(clipData))
                        viewModel.showMessage("Tasks copied")
                    }
                }) {
                    Icon(
                        Icons.Default.ContentCopy,
                        null,
                        tint = Color(0xFFE65100),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            uiState.generatedActionItems.split("\n").filter { it.isNotBlank() }.forEach { task ->
                val clean = task.removePrefix("• ").removePrefix("- ").trim()
                Card(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3E0)),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, Color(0xFFE65100))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Outlined.CheckBoxOutlineBlank,
                            null,
                            tint = Color(0xFFE65100),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            clean,
                            fontSize = 14.sp,
                            color = Color.Black,
                            lineHeight = 20.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        // Save button
        Button(
            onClick = { viewModel.saveNote() },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF0D47A1),
                contentColor = Color.White,
                disabledContainerColor = Color(0xFFE0E0E0)
            ),
            shape = RoundedCornerShape(12.dp),
            enabled = uiState.draftText.isNotBlank() && !uiState.isListening
        ) {
            Text("Save", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
        }

        Spacer(modifier = Modifier.height(40.dp))
    }
}