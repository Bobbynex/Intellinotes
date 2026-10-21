package com.example.intellinotes.translation

import com.google.android.gms.tasks.Task
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.nl.languageid.LanguageIdentification
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class TranslationManager {
    suspend fun translate(
        text: String,
        targetLanguageCode: String,
        fallbackSourceLanguageTag: String? = null
    ): TranslationResult {
        val cleanText = text.trim()
        require(cleanText.isNotBlank()) { "There is no text to translate." }

        val detectedLanguage = identifyLanguage(cleanText)
        val sourceLanguage = when {
            detectedLanguage != "und" -> TranslateLanguage.fromLanguageTag(detectedLanguage)
            !fallbackSourceLanguageTag.isNullOrBlank() -> TranslateLanguage.fromLanguageTag(fallbackSourceLanguageTag)
            else -> null
        }

        if (sourceLanguage == targetLanguageCode) {
            return TranslationResult(
                translatedText = cleanText,
                detectedLanguageTag = detectedLanguage,
                sourceLanguageCode = sourceLanguage,
                targetLanguageCode = targetLanguageCode
            )
        }

        val safeSourceLanguage = sourceLanguage ?: throw IllegalArgumentException(
            "The app could not detect a supported source language for translation."
        )

        val options = TranslatorOptions.Builder()
            .setSourceLanguage(safeSourceLanguage)
            .setTargetLanguage(targetLanguageCode)
            .build()

        val translator = Translation.getClient(options)
        return try {
            translator.downloadModelIfNeeded(DownloadConditions.Builder().build()).awaitUnit()
            val translated = translator.translate(cleanText).awaitResult()
            TranslationResult(
                translatedText = translated,
                detectedLanguageTag = detectedLanguage,
                sourceLanguageCode = safeSourceLanguage,
                targetLanguageCode = targetLanguageCode
            )
        } finally {
            translator.close()
        }
    }

    suspend fun translateToEnglish(text: String, fallbackSourceLanguageTag: String? = null): TranslationResult {
        return translate(text, TranslateLanguage.ENGLISH, fallbackSourceLanguageTag)
    }

    suspend fun identifyLanguage(text: String): String {
        val languageIdentifier = LanguageIdentification.getClient()
        return try {
            languageIdentifier.identifyLanguage(text).awaitResult()
        } finally {
            languageIdentifier.close()
        }
    }

    private suspend fun Task<Void>.awaitUnit(): Unit = suspendCancellableCoroutine { continuation ->
        addOnSuccessListener { continuation.resume(Unit) }
        addOnFailureListener { exception -> continuation.resumeWithException(exception) }
        addOnCanceledListener { continuation.cancel() }
    }

    private suspend fun <T> Task<T>.awaitResult(): T = suspendCancellableCoroutine { continuation ->
        addOnSuccessListener { result -> continuation.resume(result) }
        addOnFailureListener { exception -> continuation.resumeWithException(exception) }
        addOnCanceledListener { continuation.cancel() }
    }
}

data class TranslationResult(
    val translatedText: String,
    val detectedLanguageTag: String,
    val sourceLanguageCode: String,
    val targetLanguageCode: String
)
