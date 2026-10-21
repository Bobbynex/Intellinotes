package com.example.intellinotes.data

import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

/**
 * Model representing a note stored in Firebase Firestore.
 */
data class FirebaseNote(
    val id: String = "",
    val userId: String = "",
    val title: String = "",
    val content: String = "",
    val summary: String = "",
    val audioUrl: String? = null,
    @ServerTimestamp val createdAt: Date? = null
)

/**
 * Model representing a chat message for the Gemini/Ollama search interface.
 */
data class FirebaseChatMessage(
    val role: String = "user", // "user" or "model"
    val text: String = "",
    @ServerTimestamp val sentAt: Date? = null
)
