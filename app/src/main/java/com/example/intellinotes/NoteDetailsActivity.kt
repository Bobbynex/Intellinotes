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
import com.example.intellinotes.ui.NoteDetailScreen
import com.example.intellinotes.ui.NotesViewModel
import com.example.intellinotes.ui.NotesViewModelFactory
import com.example.intellinotes.ui.theme.IntelliNotesTheme

class NoteDetailsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Get the note ID from the Intent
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
            
            // Observe the notes from the database to find the specific one by ID
            val notes by database.noteDao().observeNotes().collectAsState(initial = emptyList())
            val note = notes.find { it.id == noteId }

            // Sync the selected note with the ViewModel whenever it changes in the database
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
                        NoteDetailScreen(
                            note = currentNote,
                            detectedLanguage = viewModel.uiState.detectedLanguageName,
                            onBackClick = { finish() },
                            onSummarizeClick = { viewModel.summarizeText() },
                            onTranslateClick = { viewModel.translateTextToEnglish() },
                            onDeleteClick = {
                                viewModel.deleteNote(currentNote)
                                finish() // Close activity after deletion
                            },
                            onShareClick = {
                                shareNote(currentNote)
                            },
                            onToggleTask = { index ->
                                viewModel.toggleActionItem(index)
                            },
                            isSummarizing = viewModel.uiState.isSummarizing,
                            isTranslating = viewModel.uiState.isTranslating
                        )
                    } else {
                        // Loading state or Note not found (e.g. if deleted)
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
        val shareText = "Title: ${note.title}\n\nTranscript:\n${note.originalText}\n\nSummary:\n${note.summary}"
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, note.title)
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        startActivity(Intent.createChooser(intent, "Share Note via"))
    }
}
