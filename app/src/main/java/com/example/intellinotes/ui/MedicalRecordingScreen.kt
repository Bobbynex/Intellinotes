package com.example.intellinotes.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

// Who is currently speaking
enum class ActiveSpeaker { NONE, DOCTOR, PATIENT }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MedicalRecordingScreen(
    viewModel: NotesViewModel,
    onDoctorMicClick: () -> Unit,
    onPatientMicClick: () -> Unit,
    activeSpeaker: ActiveSpeaker,
    onStopClick: () -> Unit
) {
    val uiState = viewModel.uiState

    // Timer — runs when either speaker is active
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
        val mins = (seconds % 3600) / 60
        val secs = seconds % 60
        "%02d:%02d".format(mins, secs)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF5F5F5))
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {

        // ── Info banner ───────────────────────────────────────
        Surface(
            color = Color(0xFFE8F5E9),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(0.5.dp, Color(0xFF81C784))
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    Icons.Default.Info,
                    contentDescription = null,
                    tint = Color(0xFF2E7D32),
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Tap the Doctor or Patient button before each person speaks. Each segment will be labelled separately in the transcript.",
                    fontSize = 12.sp,
                    color = Color(0xFF2E7D32),
                    lineHeight = 18.sp
                )
            }
        }

        // ── Status + timer ────────────────────────────────────
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val statusColor = when (activeSpeaker) {
                        ActiveSpeaker.DOCTOR -> Color(0xFF1565C0)
                        ActiveSpeaker.PATIENT -> Color(0xFF6A1B9A)
                        ActiveSpeaker.NONE -> if (uiState.draftText.isNotBlank()) Color(0xFF2E7D32) else Color.Gray
                    }
                    val statusText = when (activeSpeaker) {
                        ActiveSpeaker.DOCTOR -> "● Doctor speaking..."
                        ActiveSpeaker.PATIENT -> "● Patient speaking..."
                        ActiveSpeaker.NONE -> if (uiState.draftText.isNotBlank()) "● Paused" else "● Ready"
                    }
                    Text(
                        text = statusText,
                        color = statusColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
                Text(
                    text = timerText,
                    color = Color(0xFF1B5E20),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 24.sp
                )
            }
        }

        // ── Two mic buttons + stop ────────────────────────────
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Doctor button
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    onClick = onDoctorMicClick,
                    modifier = Modifier.size(80.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (activeSpeaker == ActiveSpeaker.DOCTOR)
                            Color(0xFF0D47A1) else Color(0xFF1565C0)
                    ),
                    elevation = ButtonDefaults.buttonElevation(
                        defaultElevation = if (activeSpeaker == ActiveSpeaker.DOCTOR) 12.dp else 4.dp
                    ),
                    border = if (activeSpeaker == ActiveSpeaker.DOCTOR)
                        BorderStroke(3.dp, Color.White) else null
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.LocalHospital,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp),
                            tint = Color.White
                        )
                        Text("DOC", fontSize = 10.sp, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
                Text(
                    text = "Doctor",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (activeSpeaker == ActiveSpeaker.DOCTOR) Color(0xFF1565C0) else Color.Gray,
                    textAlign = TextAlign.Center
                )
            }

            // Stop button — centre
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilledIconButton(
                    onClick = onStopClick,
                    modifier = Modifier.size(56.dp),
                    enabled = uiState.isListening,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = if (uiState.isListening) Color(0xFFC62828) else Color(0xFFE0E0E0)
                    )
                ) {
                    Icon(
                        Icons.Default.Stop,
                        contentDescription = "Stop",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Text(
                    text = "Stop",
                    fontSize = 12.sp,
                    color = if (uiState.isListening) Color(0xFFC62828) else Color.Gray
                )
            }

            // Patient button
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    onClick = onPatientMicClick,
                    modifier = Modifier.size(80.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (activeSpeaker == ActiveSpeaker.PATIENT)
                            Color(0xFF4A148C) else Color(0xFF6A1B9A)
                    ),
                    elevation = ButtonDefaults.buttonElevation(
                        defaultElevation = if (activeSpeaker == ActiveSpeaker.PATIENT) 12.dp else 4.dp
                    ),
                    border = if (activeSpeaker == ActiveSpeaker.PATIENT)
                        BorderStroke(3.dp, Color.White) else null
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.Person,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp),
                            tint = Color.White
                        )
                        Text("PAT", fontSize = 10.sp, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
                Text(
                    text = "Patient",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (activeSpeaker == ActiveSpeaker.PATIENT) Color(0xFF6A1B9A) else Color.Gray,
                    textAlign = TextAlign.Center
                )
            }
        }

        // ── Legend ────────────────────────────────────────────
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = Color(0xFFE3F2FD),
                shape = RoundedCornerShape(99.dp),
                border = BorderStroke(0.5.dp, Color(0xFF90CAF9))
            ) {
                Text(
                    "🔵 Doctor",
                    fontSize = 11.sp,
                    color = Color(0xFF1565C0),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            Spacer(Modifier.width(8.dp))
            Surface(
                color = Color(0xFFF3E5F5),
                shape = RoundedCornerShape(99.dp),
                border = BorderStroke(0.5.dp, Color(0xFFCE93D8))
            ) {
                Text(
                    "🟣 Patient",
                    fontSize = 11.sp,
                    color = Color(0xFF6A1B9A),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        // ── Title ─────────────────────────────────────────────
        Text(
            text = "📌 Consultation Title",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = Color.Black
        )
        OutlinedTextField(
            value = uiState.draftTitle,
            onValueChange = { viewModel.updateTitle(it) },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("e.g. Dr. Ahmad – Fever Follow-up", color = Color.LightGray) },
            shape = RoundedCornerShape(8.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.Black,
                unfocusedTextColor = Color.Black,
                unfocusedContainerColor = Color.White,
                focusedContainerColor = Color.White,
                focusedBorderColor = Color(0xFF2E7D32)
            ),
            singleLine = true
        )

        // ── Transcript card ───────────────────────────────────
        Text(
            text = "🎙️ Conversation Transcript",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = Color.Black
        )
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 180.dp, max = 260.dp),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, Color.LightGray)
        ) {
            Box(
                modifier = Modifier
                    .padding(12.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                if (uiState.draftText.isBlank()) {
                    Text(
                        text = when (activeSpeaker) {
                            ActiveSpeaker.DOCTOR -> "Listening to doctor..."
                            ActiveSpeaker.PATIENT -> "Listening to patient..."
                            ActiveSpeaker.NONE -> "Tap DOC or PAT to start recording each speaker..."
                        },
                        fontSize = 14.sp,
                        color = Color.LightGray,
                        lineHeight = 22.sp
                    )
                } else {
                    // Render transcript with colour-coded speaker labels
                    val lines = uiState.draftText.split("\n")
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        lines.forEach { line ->
                            when {
                                line.startsWith("[Doctor]") -> Text(
                                    text = line,
                                    fontSize = 13.sp,
                                    color = Color(0xFF1565C0),
                                    fontWeight = FontWeight.Medium,
                                    lineHeight = 20.sp
                                )
                                line.startsWith("[Patient]") -> Text(
                                    text = line,
                                    fontSize = 13.sp,
                                    color = Color(0xFF6A1B9A),
                                    fontWeight = FontWeight.Medium,
                                    lineHeight = 20.sp
                                )
                                else -> Text(
                                    text = line,
                                    fontSize = 13.sp,
                                    color = Color.Black,
                                    lineHeight = 20.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // ── Analyse button ────────────────────────────────────
        AnimatedVisibility(
            visible = uiState.draftText.isNotBlank() && !uiState.isListening,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Button(
                onClick = { viewModel.analyseMedicalTranscript() },
                enabled = !uiState.isSummarizing,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF1565C0),
                    disabledContainerColor = Color(0xFFBBDEFB)
                )
            ) {
                if (uiState.isSummarizing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = Color.White
                    )
                    Spacer(Modifier.width(10.dp))
                    Text("Analysing...", color = Color.White, fontWeight = FontWeight.Bold)
                } else {
                    Icon(Icons.Default.Psychology, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Analyse Consultation", fontWeight = FontWeight.Bold)
                }
            }
        }

        // ── Doctor's Instructions card ────────────────────────
        AnimatedVisibility(visible = uiState.generatedSummary.isNotBlank()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "📋 Doctor's Instructions",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 80.dp, max = 200.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFE3F2FD)),
                    border = BorderStroke(1.dp, Color(0xFF1565C0))
                ) {
                    Box(
                        modifier = Modifier
                            .padding(14.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Text(
                            text = uiState.generatedSummary,
                            fontSize = 14.sp,
                            color = Color.Black,
                            lineHeight = 22.sp
                        )
                    }
                }
            }
        }

        // ── Plain language explanation card ───────────────────
        AnimatedVisibility(visible = uiState.medicalExplanation.isNotBlank()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "💡 What This Means (Plain Language)",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 80.dp, max = 200.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF8E1)),
                    border = BorderStroke(1.dp, Color(0xFFFFB300))
                ) {
                    Box(
                        modifier = Modifier
                            .padding(14.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Text(
                            text = uiState.medicalExplanation,
                            fontSize = 14.sp,
                            color = Color.Black,
                            lineHeight = 22.sp
                        )
                    }
                }
            }
        }

        // ── Follow-up actions card ────────────────────────────
        AnimatedVisibility(visible = uiState.generatedActionItems.isNotBlank()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "✅ Follow-up Actions",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9)),
                    border = BorderStroke(1.dp, Color(0xFF81C784))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        uiState.generatedActionItems
                            .split("\n")
                            .filter { it.isNotBlank() }
                            .forEach { item ->
                                val clean = item
                                    .replace("- [ ] ", "")
                                    .replace("- [x] ", "")
                                    .trim()
                                Row(
                                    modifier = Modifier.padding(vertical = 3.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text("•", color = Color(0xFF2E7D32), fontWeight = FontWeight.Bold)
                                    Text(clean, fontSize = 14.sp, color = Color.Black, lineHeight = 20.sp)
                                }
                            }
                    }
                }
            }
        }

        // ── Save button — always visible when there is transcript ─
        AnimatedVisibility(visible = uiState.draftText.isNotBlank()) {
            Button(
                onClick = { viewModel.saveNote() },
                enabled = !uiState.isListening,
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF2E7D32),
                    disabledContainerColor = Color(0xFFE0E0E0)
                )
            ) {
                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (uiState.generatedSummary.isNotBlank())
                        "Save Consultation Note" else "Save Transcript",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}