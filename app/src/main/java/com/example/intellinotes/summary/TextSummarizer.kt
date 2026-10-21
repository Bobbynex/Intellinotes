package com.example.intellinotes.summary

import java.util.Locale
import kotlin.math.sqrt

object TextSummarizer {
    private val stopWords = setOf(
        // English
        "the", "and", "or", "but", "if", "then", "with", "from", "this", "that", "these", "those",
        "are", "was", "were", "will", "can", "could", "would", "should", "have", "has", "had",
        "for", "to", "of", "in", "on", "at", "by", "as", "is", "it", "be", "a", "an",
        "i", "you", "he", "she", "we", "they", "them", "my", "your", "our",
        // Arabic (existing)
        "و", "في", "من", "على", "إلى", "الى", "عن", "أن", "ان", "إن", "كان", "كانت", "هذا", "هذه",
        "ذلك", "تلك", "هو", "هي", "هم", "كما", "لقد", "قد", "مع", "او", "أو",
        // Chinese
        "的", "了", "在", "是", "我", "有", "和", "就", "不", "人", "都", "一", "一个", "上", "也", "很", "到", "说", "要", "去", "你", "会", "着", "没有", "看", "好", "自己", "这",
        // Malay
        "yang", "dan", "di", "itu", "untuk", "dengan", "ia", "ini", "ada", "saya", "kita", "kamu", "mereka", "dia", "adalah", "pada", "oleh", "dari", "daripada", "juga", "sebagai", "telah"
    )

    fun summarize(text: String, maxSentences: Int = 3): String {
        val cleanText = text.trim()
        if (cleanText.isBlank()) return ""

        val sentences = splitSentences(cleanText)
        if (sentences.size <= maxSentences) return cleanText

        val frequencies = mutableMapOf<String, Int>()
        sentences.flatMap { tokenize(it) }
            .filter { it.length >= 1 && it !in stopWords } // length >= 1 for Chinese characters
            .forEach { word -> frequencies[word] = (frequencies[word] ?: 0) + 1 }

        if (frequencies.isEmpty()) return sentences.take(maxSentences).joinToString(" ")

        val rankedSentences = sentences.mapIndexed { index, sentence ->
            val words = tokenize(sentence).filter { it.length >= 1 && it !in stopWords }
            val score = if (words.isEmpty()) {
                0.0
            } else {
                words.sumOf { frequencies[it] ?: 0 }.toDouble() / sqrt(words.size.toDouble())
            }
            SentenceScore(index, sentence, score)
        }

        return rankedSentences
            .sortedWith(compareByDescending<SentenceScore> { it.score }.thenBy { it.index })
            .take(maxSentences)
            .sortedBy { it.index }
            .joinToString(" ") { it.sentence }
    }

    fun extractActionItems(text: String): String {
        val cleanText = text.trim()
        if (cleanText.isBlank()) return ""

        val actionKeywords = setOf(
            // English
            "must", "should", "need", "will", "shall", "to-do", "task",
            "remember", "remind", "action", "deadline", "by", "until",
            "call", "email", "send", "meet", "buy", "get", "prepare", "finish", "complete",
            "don't forget", "do not forget", "please",
            // Chinese
            "必须", "应该", "需要", "将", "任务", "记住", "提醒", "截止日期", "打电话", "发邮件", "发送", "见面", "买", "准备", "完成", "请", "不要忘记",
            // Malay
            "mesti", "patut", "perlu", "akan", "tugasan", "ingat", "peringatan", "tarikh akhir", "panggil", "emel", "hantar", "berjumpa", "beli", "sediakan", "siapkan", "sila", "jangan lupa"
        )

        val sentences = splitSentences(cleanText)
        val items = sentences.filter { sentence ->
            val lower = sentence.lowercase()
            actionKeywords.any { keyword -> 
                lower.contains(keyword) || lower.startsWith(keyword)
            }
        }

        return if (items.isEmpty()) {
            ""
        } else {
            items.joinToString("\n") { "- [ ] $it" }
        }
    }

    private fun splitSentences(text: String): List<String> {
        return text
            .replace("\n", " ")
            // Improved regex to handle Chinese punctuation and potential lack of spaces
            .split(Regex("(?<=[.!?؟。！])\\s*"))
            .map { it.trim() }
            .filter { it.isNotBlank() }
    }

    private fun tokenize(sentence: String): List<String> {
        // For Chinese, this simple tokenizer still splits by non-letters. 
        // We'll use a regex that matches individual CJK characters as well.
        val tokens = mutableListOf<String>()
        
        // Match words in Latin scripts or individual CJK characters
        val regex = Regex("[\\p{L}\\p{N}]+|\\p{InCJK_Unified_Ideographs}")
        regex.findAll(sentence.lowercase(Locale.getDefault())).forEach {
            tokens.add(it.value)
        }
        return tokens
    }

    private data class SentenceScore(
        val index: Int,
        val sentence: String,
        val score: Double
    )
}
