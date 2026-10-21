package com.example.intellinotes.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class FirebaseManager {
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    /**
     * Saves the note text data to Firestore. 
     * Audio is kept local to avoid Firebase Storage costs.
     */
    suspend fun saveNoteToCloud(title: String, text: String, summary: String) {
        val user = auth.currentUser ?: return
        
        val note = FirebaseNote(
            userId = user.uid,
            title = title,
            content = text,
            summary = summary,
            audioUrl = null // Audio is local only
        )
        
        try {
            db.collection("users").document(user.uid)
                .collection("notes")
                .add(note)
                .await()
        } catch (e: Exception) {
            e.printStackTrace()
            throw e
        }
    }

    suspend fun getNotesFromCloud(): List<FirebaseNote> {
        val user = auth.currentUser ?: return emptyList()
        return try {
            val snapshot = db.collection("users").document(user.uid)
                .collection("notes")
                .get()
                .await()
            snapshot.toObjects(FirebaseNote::class.java)
        } catch (e: Exception) {
            emptyList()
        }
    }
}
