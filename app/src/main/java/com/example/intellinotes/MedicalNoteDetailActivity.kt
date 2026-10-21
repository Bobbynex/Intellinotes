package com.example.intellinotes

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.intellinotes.data.Note
import com.example.intellinotes.data.NotesDatabase
import com.example.intellinotes.search.SearchManager
import com.example.intellinotes.translation.TranslationManager
import com.example.intellinotes.ui.MedicalNoteDetailScreen
import com.example.intellinotes.ui.NotesViewModel
import com.example.intellinotes.ui.NotesViewModelFactory
import com.example.intellinotes.ui.theme.IntelliNotesTheme

class MedicalNoteDetailActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val noteId = intent.getLongExtra("NOTE_ID", -1L)
        if (noteId == -1L) {
            Toast.makeText(this, "Error: Invalid Note ID", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        setContent {
            val database = remember { NotesDatabase.getDatabase(applicationContext) }
            val factory = remember {
                NotesViewModelFactory(
                    noteDao = database.noteDao(),
                    translationManager = TranslationManager(),
                    searchManager = SearchManager(),
                )
            }
            val viewModel: NotesViewModel = viewModel(factory = factory)

            val notes by database.noteDao().observeNotes().collectAsState(initial = emptyList())
            val note = notes.find { it.id == noteId }

            LaunchedEffect(note) {
                note?.let { viewModel.selectNote(it) }
            }

            IntelliNotesTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val currentNote = viewModel.uiState.selectedNote ?: note

                    if (currentNote != null) {
                        MedicalNoteDetailScreen(
                            note = currentNote,
                            isSummarizing = viewModel.uiState.isSummarizing,
                            onBackClick = { finish() },
                            onDeleteClick = {
                                viewModel.deleteNote(currentNote)
                                finish()
                            },
                            onShareClick = { shareNote(currentNote) },
                            onReanalyseClick = { viewModel.analyseMedicalTranscript() }
                        )
                    } else {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                }
            }
        }
    }

    private fun shareNote(note: Note) {
        val shareText = buildString {
            appendLine("=== Medical Consultation ===")
            appendLine("Title: ${note.title}")
            appendLine()
            if (note.summary.isNotBlank()) {
                appendLine("--- Doctor's Instructions ---")
                appendLine(note.summary)
                appendLine()
            }
            if (note.englishTranslation.isNotBlank()) {
                appendLine("--- What This Means ---")
                appendLine(note.englishTranslation)
                appendLine()
            }
            if (note.actionItems.isNotBlank()) {
                appendLine("--- Follow-up Actions ---")
                appendLine(note.actionItems)
                appendLine()
            }
            appendLine("--- Full Transcript ---")
            appendLine(note.originalText)
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, note.title)
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        startActivity(Intent.createChooser(intent, "Share Consultation Note via"))
    }
}