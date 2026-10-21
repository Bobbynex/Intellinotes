package com.example.intellinotes.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.intellinotes.data.NoteDao
import com.example.intellinotes.search.SearchManager
import com.example.intellinotes.translation.TranslationManager

class NotesViewModelFactory(
    private val noteDao: NoteDao,
    private val translationManager: TranslationManager,
    private val searchManager: SearchManager,

) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return NotesViewModel(
            noteDao = noteDao,
            translationManager = translationManager,
            searchManager = searchManager,
        ) as T
    }
}
