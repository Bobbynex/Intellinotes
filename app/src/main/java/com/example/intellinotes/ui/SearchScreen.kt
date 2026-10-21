package com.example.intellinotes.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SearchScreen(viewModel: NotesViewModel) {
    val uiState = viewModel.uiState
    var searchQuery by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(uiState.searchChatHistory.size) {
        if (uiState.searchChatHistory.isNotEmpty()) {
            listState.animateScrollToItem(uiState.searchChatHistory.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF5F5F5))
    ) {
        // ── Chat history or empty state ───────────────────────
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (uiState.searchChatHistory.isEmpty() && !uiState.isSearching) {
                EmptySearchState(
                    hasNotes = uiState.notes.isNotEmpty(),
                    onPromptClick = { viewModel.performAiSearch(it) },
                    onAddDummyNotes = { viewModel.addDummyNotes() }
                )
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(uiState.searchChatHistory) { message ->
                        ChatBubble(message)
                    }
                    if (uiState.isSearching) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Start
                            ) {
                                TypingIndicator()
                            }
                        }
                    }
                }
            }
        }

        // ── Input bar ─────────────────────────────────────────
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = Color.White,
            shadowElevation = 8.dp
        ) {
            Row(
                modifier = Modifier
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .imePadding(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Clear chat button — only visible when there's history
                if (uiState.searchChatHistory.isNotEmpty()) {
                    IconButton(
                        onClick = { viewModel.clearSearchHistory() },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            Icons.Default.DeleteSweep,
                            contentDescription = "Clear chat",
                            tint = Color.Gray,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Add dummy notes button — always visible in input bar
                IconButton(
                    onClick = { viewModel.addDummyNotes() },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        Icons.Default.NoteAdd,
                        contentDescription = "Add sample notes",
                        tint = Color(0xFF2196F3),
                        modifier = Modifier.size(20.dp)
                    )
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.weight(1f),
                    placeholder = {
                        Text(
                            "Ask about your notes...",
                            fontSize = 14.sp,
                            color = Color.Gray
                        )
                    },
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.Black,
                        unfocusedTextColor = Color.Black,
                        focusedContainerColor = Color(0xFFF5F5F5),
                        unfocusedContainerColor = Color(0xFFF5F5F5),
                        unfocusedBorderColor = Color.Transparent,
                        focusedBorderColor = Color(0xFF2196F3)
                    ),
                    maxLines = 3
                )

                IconButton(
                    onClick = {
                        if (searchQuery.isNotBlank() && !uiState.isSearching) {
                            viewModel.performAiSearch(searchQuery.trim())
                            searchQuery = ""
                        }
                    },
                    enabled = searchQuery.isNotBlank() && !uiState.isSearching,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send",
                        tint = if (searchQuery.isNotBlank() && !uiState.isSearching)
                            Color(0xFF2196F3) else Color.LightGray
                    )
                }
            }
        }
    }
}

// ── Empty state ───────────────────────────────────────────────────────────────
@Composable
fun EmptySearchState(
    hasNotes: Boolean,
    onPromptClick: (String) -> Unit,
    onAddDummyNotes: () -> Unit
) {
    val suggestions = listOf(
        "What are my pending tasks?",
        "Summarise my last meeting",
        "What deadlines do I have?",
        "What did my doctor prescribe for fever?"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Ask your notes",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = Color.Black
        )
        Text(
            text = "Get instant answers from everything you've recorded",
            fontSize = 13.sp,
            color = Color.Gray,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 6.dp, bottom = 28.dp)
        )

        suggestions.forEach { suggestion ->
            SuggestionChip(
                text = suggestion,
                onClick = { onPromptClick(suggestion) }
            )
            Spacer(modifier = Modifier.height(8.dp))
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Always shown — label changes based on whether notes exist
        OutlinedButton(
            onClick = onAddDummyNotes,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF2196F3)),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF2196F3)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                Icons.Default.NoteAdd,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (hasNotes) "Add more sample notes (incl. medical)" else "Add sample notes to try",
                fontSize = 13.sp
            )
        }
    }
}

// ── Suggestion chip ───────────────────────────────────────────────────────────
@Composable
fun SuggestionChip(text: String, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        color = Color.White,
        shape = RoundedCornerShape(10.dp),
        border = androidx.compose.foundation.BorderStroke(0.5.dp, Color(0xFFE0E0E0)),
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = text, fontSize = 14.sp, color = Color.Black)
            Text(text = "↗", fontSize = 14.sp, color = Color.LightGray)
        }
    }
}

// ── Chat bubble ───────────────────────────────────────────────────────────────
@Composable
fun ChatBubble(message: SearchMessage) {
    val isUser = message.isUser
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        Surface(
            color = if (isUser) Color(0xFF1565C0) else Color.White,
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (isUser) 16.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 16.dp
            ),
            shadowElevation = 1.dp,
            modifier = Modifier.widthIn(max = 300.dp)
        ) {
            Text(
                text = message.text,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                color = if (isUser) Color.White else Color.Black,
                fontSize = 14.sp,
                lineHeight = 20.sp
            )
        }
    }
}

// ── Typing indicator ──────────────────────────────────────────────────────────
@Composable
fun TypingIndicator() {
    var dotCount by remember { mutableIntStateOf(1) }
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(500)
            dotCount = if (dotCount >= 3) 1 else dotCount + 1
        }
    }
    Surface(
        color = Color.White,
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomEnd = 16.dp, bottomStart = 4.dp),
        shadowElevation = 1.dp
    ) {
        Text(
            text = "●".repeat(dotCount) + "○".repeat(3 - dotCount),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            color = Color.Gray,
            fontSize = 10.sp,
            letterSpacing = 3.sp
        )
    }
}