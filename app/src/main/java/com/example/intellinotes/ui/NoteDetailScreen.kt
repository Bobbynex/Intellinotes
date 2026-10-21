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
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.intellinotes.data.Note
import com.example.intellinotes.util.DateUtils
import com.example.intellinotes.util.SupportedLanguages
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteDetailScreen(
    note: Note,
    detectedLanguage: String,
    onBackClick: () -> Unit,
    onSummarizeClick: () -> Unit,
    onTranslateClick: (String) -> Unit,
    onDeleteClick: () -> Unit,
    onShareClick: () -> Unit,
    onToggleTask: (Int) -> Unit,
    onToggleTranscriptTranslation: () -> Unit = {},
    onToggleSummaryTranslation: () -> Unit = {},
    onToggleActionItemsTranslation: () -> Unit = {},
    isShowingTranslationTranscript: Boolean = false,
    isShowingTranslationSummary: Boolean = false,
    isShowingTranslationActionItems: Boolean = false,
    isSummarizing: Boolean = false,
    isTranslating: Boolean = false,
    translatedTitle: String = "",
    translatedSummary: String = "",
    translatedActionItems: String = ""
) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    var showLanguagePicker by remember { mutableStateOf(false) }

    fun copyText(label: String, text: String) {
        scope.launch {
            val clipData = ClipData.newPlainText(label, text)
            clipboard.setClipEntry(ClipEntry(clipData))
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Note details",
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

            // ── Title + metadata ──────────────────────────────────
            // Title follows transcript toggle
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = if (isShowingTranslationTranscript && translatedTitle.isNotBlank())
                        translatedTitle
                    else note.title,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black,
                    lineHeight = 28.sp
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (detectedLanguage.isNotBlank()) {
                        Surface(
                            color = Color(0xFFE3F2FD),
                            shape = RoundedCornerShape(99.dp),
                            border = BorderStroke(0.5.dp, Color(0xFF90CAF9))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Default.Language,
                                    contentDescription = null,
                                    modifier = Modifier.size(12.dp),
                                    tint = Color(0xFF0C447C)
                                )
                                Text(
                                    text = detectedLanguage,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color(0xFF0C447C)
                                )
                            }
                        }
                    }
                    Text(
                        text = DateUtils.formatFullDate(note.createdAt),
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                }
            }

            // ── AI Summary ────────────────────────────────────────
            // No translate button here — toggle only appears after translation
            DetailSection(
                label = "AI SUMMARY",
                onCopy = {
                    val text = if (isShowingTranslationSummary && translatedSummary.isNotBlank())
                        translatedSummary else note.summary
                    copyText("Summary", text)
                },
                extraAction = if (note.summary.isNotBlank() && translatedSummary.isNotBlank()) ({
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = Color(0xFFF0F0F0),
                        border = BorderStroke(0.5.dp, Color(0xFFE0E0E0))
                    ) {
                        Row {
                            TogglePillOption(
                                label = "Original",
                                selected = !isShowingTranslationSummary,
                                onClick = { if (isShowingTranslationSummary) onToggleSummaryTranslation() }
                            )
                            TogglePillOption(
                                label = "Translated",
                                selected = isShowingTranslationSummary,
                                onClick = { if (!isShowingTranslationSummary) onToggleSummaryTranslation() }
                            )
                        }
                    }
                }) else null
            ) {
                if (note.summary.isNotBlank()) {
                    DetailCard(
                        text = if (isShowingTranslationSummary && translatedSummary.isNotBlank())
                            translatedSummary else note.summary,
                        backgroundColor = Color(0xFFE3F2FD)
                    )
                } else {
                    OutlinedButton(
                        onClick = onSummarizeClick,
                        enabled = !isSummarizing,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, Color(0xFF1565C0))
                    ) {
                        if (isSummarizing) CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                        else Text("Generate summary", color = Color(0xFF1565C0), fontWeight = FontWeight.Medium)
                    }
                }
            }

            // ── Action items ──────────────────────────────────────
            // No translate button here — toggle only appears after translation
            if (note.actionItems.isNotBlank()) {
                DetailSection(
                    label = "ACTION ITEMS",
                    onCopy = {
                        val text = if (isShowingTranslationActionItems && translatedActionItems.isNotBlank())
                            translatedActionItems else note.actionItems
                        copyText("Action items", text)
                    },
                    extraAction = if (translatedActionItems.isNotBlank()) ({
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = Color(0xFFF0F0F0),
                            border = BorderStroke(0.5.dp, Color(0xFFE0E0E0))
                        ) {
                            Row {
                                TogglePillOption(
                                    label = "Original",
                                    selected = !isShowingTranslationActionItems,
                                    onClick = { if (isShowingTranslationActionItems) onToggleActionItemsTranslation() }
                                )
                                TogglePillOption(
                                    label = "Translated",
                                    selected = isShowingTranslationActionItems,
                                    onClick = { if (!isShowingTranslationActionItems) onToggleActionItemsTranslation() }
                                )
                            }
                        }
                    }) else null
                ) {
                    val tasks = if (isShowingTranslationActionItems && translatedActionItems.isNotBlank())
                        translatedActionItems.split("\n").filter { it.isNotBlank() }
                    else
                        note.actionItems.split("\n").filter { it.isNotBlank() }

                    tasks.forEachIndexed { index, task ->
                        val isChecked = task.contains("[x]")
                        val cleanTask = task
                            .replace("- [ ] ", "")
                            .replace("- [x] ", "")
                            .removePrefix("• ")
                            .removePrefix("- ")
                            .trim()

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 6.dp)
                                .clickable { onToggleTask(index) },
                            colors = CardDefaults.cardColors(
                                containerColor = if (isChecked) Color(0xFFF5F5F5) else Color.White
                            ),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(
                                0.5.dp,
                                if (isChecked) Color(0xFFE0E0E0) else Color(0xFFFFCCBC)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = if (isChecked) Icons.Outlined.CheckBox
                                    else Icons.Outlined.CheckBoxOutlineBlank,
                                    contentDescription = null,
                                    tint = if (isChecked) Color.LightGray else Color(0xFFE65100),
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = cleanTask,
                                    fontSize = 14.sp,
                                    color = if (isChecked) Color.Gray else Color.Black,
                                    lineHeight = 20.sp,
                                    fontWeight = FontWeight.Normal,
                                    textDecoration = if (isChecked) TextDecoration.LineThrough
                                    else TextDecoration.None
                                )
                            }
                        }
                    }
                }
            }

            // ── Transcript ────────────────────────────────────────
            // This section has the single Translate button that translates ALL sections
            DetailSection(
                label = "TRANSCRIPT",
                onCopy = {
                    val text = if (isShowingTranslationTranscript && note.englishTranslation.isNotBlank())
                        note.englishTranslation else note.originalText
                    copyText("Transcript", text)
                },
                extraAction = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // ── Single translate button for ALL sections ──
                        Box {
                            Surface(
                                color = Color(0xFFEEEDFE),
                                shape = RoundedCornerShape(99.dp),
                                border = BorderStroke(0.5.dp, Color(0xFFCECBF6)),
                                modifier = Modifier.clickable(enabled = !isTranslating) {
                                    showLanguagePicker = true
                                }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    if (isTranslating) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(11.dp),
                                            strokeWidth = 1.5.dp,
                                            color = Color(0xFF534AB7)
                                        )
                                    } else {
                                        Icon(
                                            Icons.Default.Translate,
                                            contentDescription = null,
                                            modifier = Modifier.size(11.dp),
                                            tint = Color(0xFF534AB7)
                                        )
                                    }
                                    Text(
                                        text = if (isTranslating) "Translating..." else "Translate all",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Color(0xFF534AB7)
                                    )
                                }
                            }
                            DropdownMenu(
                                expanded = showLanguagePicker,
                                onDismissRequest = { showLanguagePicker = false },
                                modifier = Modifier.background(Color.White)
                            ) {
                                SupportedLanguages.items.filter { it.mlKitCode != null }.forEach { language ->
                                    DropdownMenuItem(
                                        text = { Text(language.displayName, color = Color.Black) },
                                        onClick = {
                                            showLanguagePicker = false
                                            language.mlKitCode?.let { onTranslateClick(it) }
                                        }
                                    )
                                }
                            }
                        }

                        // Original/Translated toggle for transcript
                        if (note.englishTranslation.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = Color(0xFFF0F0F0),
                                border = BorderStroke(0.5.dp, Color(0xFFE0E0E0))
                            ) {
                                Row {
                                    TogglePillOption(
                                        label = "Original",
                                        selected = !isShowingTranslationTranscript,
                                        onClick = { if (isShowingTranslationTranscript) onToggleTranscriptTranslation() }
                                    )
                                    TogglePillOption(
                                        label = "Translated",
                                        selected = isShowingTranslationTranscript,
                                        onClick = { if (!isShowingTranslationTranscript) onToggleTranscriptTranslation() }
                                    )
                                }
                            }
                        }
                    }
                }
            ) {
                DetailCard(
                    text = if (isShowingTranslationTranscript && note.englishTranslation.isNotBlank())
                        note.englishTranslation else note.originalText,
                    maxHeight = 280.dp,
                    backgroundColor = if (isShowingTranslationTranscript) Color(0xFFE8F5E9) else Color.White
                )
            }

            // ── Delete ────────────────────────────────────────────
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

// ── Reusable section wrapper ──────────────────────────────────────────────────
@Composable
fun DetailSection(
    label: String,
    onCopy: () -> Unit,
    extraAction: @Composable (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = Color.Gray,
            letterSpacing = 0.8.sp
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                extraAction?.invoke()
            }
            IconButton(
                onClick = onCopy,
                modifier = Modifier.size(28.dp)
            ) {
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

// ── Toggle pill option ────────────────────────────────────────────────────────
@Composable
fun TogglePillOption(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clickable(onClick = onClick)
            .then(
                if (selected) Modifier.background(Color.White, RoundedCornerShape(99.dp))
                else Modifier
            )
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
            color = if (selected) Color.Black else Color.Gray
        )
    }
}

// ── Detail card ───────────────────────────────────────────────────────────────
@Composable
fun DetailCard(
    text: String,
    backgroundColor: Color = Color.White,
    maxHeight: Dp = 200.dp
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp, max = maxHeight),
        colors = CardDefaults.cardColors(containerColor = backgroundColor),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(0.5.dp, Color(0xFFE0E0E0))
    ) {
        Box(
            modifier = Modifier
                .padding(14.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                text = text,
                fontSize = 14.sp,
                lineHeight = 22.sp,
                color = Color.Black,
                fontWeight = FontWeight.Normal
            )
        }
    }
}