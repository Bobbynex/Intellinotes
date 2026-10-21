package com.example.intellinotes.ui

import android.content.ClipData
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.intellinotes.data.Note
import com.example.intellinotes.util.DateUtils
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MedicalNoteDetailScreen(
    note: Note,
    onBackClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onShareClick: () -> Unit,
    isSummarizing: Boolean = false,
    onReanalyseClick: () -> Unit = {}
) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()

    fun copyText(label: String, text: String) {
        scope.launch {
            val clipData = ClipData.newPlainText(label, text)
            clipboard.setClipEntry(ClipEntry(clipData))
        }
    }

    val rawText = note.originalText
    val allLines = rawText.split("\n").filter { it.isNotBlank() }

// Collect text under each speaker label
    val doctorLines = mutableListOf<String>()
    val patientLines = mutableListOf<String>()
    var currentSpeaker = ""

    allLines.forEach { line ->
        when {
            line.startsWith("[Doctor]") -> {
                currentSpeaker = "doctor"
                val remainder = line.removePrefix("[Doctor]").trim()
                if (remainder.isNotBlank()) doctorLines.add(remainder)
            }
            line.startsWith("[Patient]") -> {
                currentSpeaker = "patient"
                val remainder = line.removePrefix("[Patient]").trim()
                if (remainder.isNotBlank()) patientLines.add(remainder)
            }
            else -> {
                // Line belongs to the last active speaker
                when (currentSpeaker) {
                    "doctor" -> doctorLines.add(line.trim())
                    "patient" -> patientLines.add(line.trim())
                }
            }
        }
    }

    val hasLabelledTranscript = doctorLines.isNotEmpty() || patientLines.isNotEmpty()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Medical Consultation",
                        color = Color.Black,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Color.Black)
                    }
                },
                actions = {
                    IconButton(onClick = onShareClick) {
                        Icon(Icons.Default.Share, "Share", tint = Color.Black)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(Color(0xFFF5F5F5))
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {

            // ── Title + date ──────────────────────────────────
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = note.title,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black,
                    lineHeight = 28.sp
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = Color(0xFFE8F5E9),
                        shape = RoundedCornerShape(99.dp),
                        border = BorderStroke(0.5.dp, Color(0xFF81C784))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Default.LocalHospital,
                                contentDescription = null,
                                modifier = Modifier.size(12.dp),
                                tint = Color(0xFF2E7D32)
                            )
                            Text(
                                text = "Medical Consultation",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFF2E7D32)
                            )
                        }
                    }
                    Text(
                        text = DateUtils.formatFullDate(note.createdAt),
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                }
            }

            // ── Doctor's transcript ───────────────────────────
            if (hasLabelledTranscript) {
                MedicalDetailSection(
                    label = "DOCTOR",
                    labelColor = Color(0xFF1565C0),
                    labelBgColor = Color(0xFFE3F2FD),
                    borderColor = Color(0xFF90CAF9),
                    icon = Icons.Default.LocalHospital,
                    onCopy = {
                        copyText("Doctor transcript", doctorLines.joinToString("\n"))
                    }
                ) {
                    if (doctorLines.isEmpty()) {
                        Text(
                            "No doctor speech recorded.",
                            fontSize = 13.sp,
                            color = Color.Gray,
                            modifier = Modifier.padding(4.dp)
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            doctorLines.forEach { line ->
                                Surface(
                                    color = Color(0xFFE3F2FD),
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(0.5.dp, Color(0xFFBBDEFB))
                                ) {
                                    Text(
                                        text = line,
                                        fontSize = 14.sp,
                                        color = Color(0xFF0D47A1),
                                        lineHeight = 21.sp,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // ── Patient's transcript ──────────────────────
                MedicalDetailSection(
                    label = "PATIENT",
                    labelColor = Color(0xFF6A1B9A),
                    labelBgColor = Color(0xFFF3E5F5),
                    borderColor = Color(0xFFCE93D8),
                    icon = Icons.Default.Person,
                    onCopy = {
                        copyText("Patient transcript", patientLines.joinToString("\n"))
                    }
                ) {
                    if (patientLines.isEmpty()) {
                        Text(
                            "No patient speech recorded.",
                            fontSize = 13.sp,
                            color = Color.Gray,
                            modifier = Modifier.padding(4.dp)
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            patientLines.forEach { line ->
                                Surface(
                                    color = Color(0xFFF3E5F5),
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(0.5.dp, Color(0xFFE1BEE7))
                                ) {
                                    Text(
                                        text = line,
                                        fontSize = 14.sp,
                                        color = Color(0xFF4A148C),
                                        lineHeight = 21.sp,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // Fallback: note was saved without speaker labels (single REC)
                MedicalDetailSection(
                    label = "TRANSCRIPT",
                    labelColor = Color(0xFF1565C0),
                    labelBgColor = Color(0xFFE3F2FD),
                    borderColor = Color(0xFF90CAF9),
                    icon = Icons.Default.Mic,
                    onCopy = { copyText("Transcript", note.originalText) }
                ) {
                    DetailCard(text = note.originalText, maxHeight = 260.dp)
                }
            }

            // ── Doctor's Instructions (AI Summary) ────────────
            if (note.summary.isNotBlank()) {
                MedicalDetailSection(
                    label = "DOCTOR'S INSTRUCTIONS",
                    labelColor = Color(0xFF1565C0),
                    labelBgColor = Color(0xFFE3F2FD),
                    borderColor = Color(0xFF90CAF9),
                    icon = Icons.Default.Assignment,
                    onCopy = { copyText("Doctor's Instructions", note.summary) }
                ) {
                    DetailCard(
                        text = note.summary,
                        backgroundColor = Color(0xFFE3F2FD),
                        maxHeight = 220.dp
                    )
                }
            }

            // ── What This Means ───────────────────────────────
            if (note.englishTranslation.isNotBlank()) {
                MedicalDetailSection(
                    label = "WHAT THIS MEANS",
                    labelColor = Color(0xFFE65100),
                    labelBgColor = Color(0xFFFFF8E1),
                    borderColor = Color(0xFFFFCC80),
                    icon = Icons.Default.Lightbulb,
                    onCopy = { copyText("Plain Language Explanation", note.englishTranslation) }
                ) {
                    DetailCard(
                        text = note.englishTranslation,
                        backgroundColor = Color(0xFFFFF8E1),
                        maxHeight = 220.dp
                    )
                }
            }

            // ── Follow-up Actions ─────────────────────────────
            if (note.actionItems.isNotBlank()) {
                MedicalDetailSection(
                    label = "FOLLOW-UP ACTIONS",
                    labelColor = Color(0xFF2E7D32),
                    labelBgColor = Color(0xFFE8F5E9),
                    borderColor = Color(0xFF81C784),
                    icon = Icons.Default.CheckCircle,
                    onCopy = { copyText("Follow-up Actions", note.actionItems) }
                ) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9)),
                        border = BorderStroke(0.5.dp, Color(0xFF81C784))
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            note.actionItems
                                .split("\n")
                                .filter { it.isNotBlank() }
                                .forEach { item ->
                                    val isChecked = item.contains("[x]")
                                    val clean = item
                                        .replace("- [ ] ", "")
                                        .replace("- [x] ", "")
                                        .trim()
                                    Row(
                                        modifier = Modifier.padding(vertical = 4.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Icon(
                                            imageVector = if (isChecked) Icons.Default.CheckCircle
                                            else Icons.Default.RadioButtonUnchecked,
                                            contentDescription = null,
                                            tint = if (isChecked) Color(0xFF2E7D32) else Color(0xFF81C784),
                                            modifier = Modifier.size(16.dp).padding(top = 2.dp)
                                        )
                                        Text(
                                            text = clean,
                                            fontSize = 14.sp,
                                            color = if (isChecked) Color.Gray else Color.Black,
                                            lineHeight = 20.sp
                                        )
                                    }
                                }
                        }
                    }
                }
            }

            // ── Re-analyse button ─────────────────────────────
            if (note.summary.isBlank()) {
                OutlinedButton(
                    onClick = onReanalyseClick,
                    enabled = !isSummarizing,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Color(0xFF1565C0))
                ) {
                    if (isSummarizing) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Analysing...", color = Color(0xFF1565C0))
                    } else {
                        Icon(
                            Icons.Default.Psychology,
                            null,
                            modifier = Modifier.size(16.dp),
                            tint = Color(0xFF1565C0)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Analyse This Consultation", color = Color(0xFF1565C0), fontWeight = FontWeight.Medium)
                    }
                }
            }

            // ── Delete ────────────────────────────────────────
            Spacer(modifier = Modifier.height(4.dp))
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onDeleteClick() },
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFFFCEBEB),
                border = BorderStroke(0.5.dp, Color(0xFFF7C1C1))
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = null,
                        tint = Color(0xFFA32D2D),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Delete note",
                        color = Color(0xFFA32D2D),
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

// ── Medical section wrapper ───────────────────────────────────────────────────
@Composable
fun MedicalDetailSection(
    label: String,
    labelColor: Color,
    labelBgColor: Color,
    borderColor: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onCopy: () -> Unit,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                color = labelBgColor,
                shape = RoundedCornerShape(99.dp),
                border = BorderStroke(0.5.dp, borderColor)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        icon,
                        contentDescription = null,
                        modifier = Modifier.size(12.dp),
                        tint = labelColor
                    )
                    Text(
                        text = label,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = labelColor,
                        letterSpacing = 0.6.sp
                    )
                }
            }
            IconButton(onClick = onCopy, modifier = Modifier.size(28.dp)) {
                Icon(
                    Icons.Default.ContentCopy,
                    contentDescription = "Copy",
                    tint = Color.Gray,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        content()
    }
}