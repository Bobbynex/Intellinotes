package com.example.intellinotes.util

import com.google.mlkit.nl.translate.TranslateLanguage
import java.util.Locale

data class LanguageOption(
    val displayName: String,
    val speechTag: String,
    val mlKitCode: String?
)

object SupportedLanguages {
    val deviceDefault = LanguageOption(
        displayName = "Device default",
        speechTag = Locale.getDefault().toLanguageTag(),
        mlKitCode = null
    )

    val items = listOf(
        deviceDefault,
        LanguageOption("English", "en-US", TranslateLanguage.ENGLISH),
        LanguageOption("Arabic", "ar-SA", TranslateLanguage.ARABIC),
        LanguageOption("Chinese", "zh-CN", TranslateLanguage.CHINESE),
        LanguageOption("Malay", "ms-MY", TranslateLanguage.MALAY),
        LanguageOption("French", "fr-FR", TranslateLanguage.FRENCH),
        LanguageOption("Spanish", "es-ES", TranslateLanguage.SPANISH),
        LanguageOption("German", "de-DE", TranslateLanguage.GERMAN),
        LanguageOption("Italian", "it-IT", TranslateLanguage.ITALIAN),
        LanguageOption("Portuguese", "pt-PT", TranslateLanguage.PORTUGUESE),
        LanguageOption("Turkish", "tr-TR", TranslateLanguage.TURKISH),
        LanguageOption("Hindi", "hi-IN", TranslateLanguage.HINDI),
        LanguageOption("Japanese", "ja-JP", TranslateLanguage.JAPANESE),
        LanguageOption("Korean", "ko-KR", TranslateLanguage.KOREAN),
        LanguageOption("Russian", "ru-RU", TranslateLanguage.RUSSIAN)
    )
}
