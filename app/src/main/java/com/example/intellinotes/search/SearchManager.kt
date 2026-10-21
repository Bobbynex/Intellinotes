package com.example.intellinotes.search

import com.example.intellinotes.data.Note
import com.example.intellinotes.data.OllamaApi
import com.example.intellinotes.data.OllamaRequest
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.TimeUnit

class SearchManager {
    private val ollamaApi: OllamaApi

    init {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }

        val client = OkHttpClient.Builder()
            .addInterceptor(logging)
            .connectTimeout(60, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .build()

        val retrofit = Retrofit.Builder()
            .baseUrl("http://10.131.163.194:11434/")
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

        ollamaApi = retrofit.create(OllamaApi::class.java)
    }

    suspend fun searchNotes(query: String, notes: List<Note>): String {
        if (notes.isEmpty()) {
            return "You don't have any notes yet. Start recording to add some!"
        }

        val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        val today = dateFormat.format(Date())

        val isMedicalQuery = detectMedicalQuery(query)

        // Score notes by keyword overlap with query
        val queryWords = query.lowercase().split(" ").filter { it.length > 2 }.toSet()
        val relevantNotes = notes
            .map { note ->
                val noteText = "${note.title} ${note.originalText} ${note.summary} ${note.actionItems}".lowercase()
                val score = queryWords.count { noteText.contains(it) }
                note to score
            }
            .filter { it.second > 0 }
            .sortedByDescending { it.second }
            .take(if (isMedicalQuery) 5 else 3)
            .map { it.first }
            .ifEmpty { notes.take(2) }

        // Build context — wider truncation for medical queries to capture full prescription
        val context = relevantNotes.joinToString("\n---\n") { note ->
            val date = dateFormat.format(Date(note.updatedAt))
            val truncateLimit = if (isMedicalQuery) 800 else 400
            val truncatedText = if (note.originalText.length > truncateLimit)
                note.originalText.take(truncateLimit) + "..."
            else note.originalText
            val summary = if (note.summary.isNotBlank()) "\nSummary: ${note.summary}" else ""
            val tasks = if (note.actionItems.isNotBlank())
                "\nTasks: ${note.actionItems.replace("- [ ] ", "").replace("- [x] ", "[done] ")}"
            else ""
            "Title: ${note.title} ($date)\n$truncatedText$summary$tasks"
        }

        val prompt = if (isMedicalQuery) {
            buildMedicalPrompt(query, context, today)
        } else {
            buildGeneralPrompt(query, context, today)
        }

        return try {
            val request = OllamaRequest(
                model = "llama3.1:8b",
                prompt = prompt,
                stream = false
            )
            val raw = ollamaApi.generateResponse(request).response.trim()
            cleanResponse(raw)
        } catch (e: Exception) {
            "Can't connect right now. Make sure Ollama is running on your computer."
        }
    }

    // ── Detect if query is medical/health related ─────────────────────────────
    private fun detectMedicalQuery(query: String): Boolean {
        val medicalKeywords = setOf(
            // Symptoms
            "fever", "flu", "cough", "cold", "sick", "pain", "headache", "nausea",
            "vomit", "diarrhea", "dizzy", "tired", "fatigue", "sore", "throat",
            "allergy", "rash", "infection", "swelling", "injury", "wound",
            // Medications
            "medicine", "medication", "drug", "tablet", "pill", "capsule", "syrup",
            "dosage", "dose", "prescription", "prescribed", "antibiotic", "painkiller",
            "supplement", "vitamin", "injection",
            // Medical actions
            "doctor", "clinic", "hospital", "appointment", "checkup", "diagnosis",
            "treatment", "take", "eat medicine", "when to take", "how many",
            // Malay
            "demam", "sakit", "ubat", "dos", "doktor", "klinik", "hospital",
            "pening", "batuk", "selesema", "alahan", "rawatan", "preskripsi",
            // Chinese
            "发烧", "生病", "药", "剂量", "医生", "医院", "诊所", "头痛", "咳嗽", "感冒"
        )
        val lowerQuery = query.lowercase()
        return medicalKeywords.any { lowerQuery.contains(it) }
    }

    // ── Medical-specific prompt ───────────────────────────────────────────────
    private fun buildMedicalPrompt(query: String, context: String, today: String): String {
        return """
You are a personal health note assistant. Your ONLY job is to retrieve and present what the user recorded in their own notes — such as doctor's instructions, prescriptions, or medical reminders.

NOTES:
$context

TODAY: $today

STRICT RULES:
- ONLY use information from the notes above. Never add medical advice from outside knowledge.
- If the notes contain a prescription or doctor's instruction, present it clearly and completely.
- Format medication instructions as a numbered or bulleted list for easy reading.
- If dosage, timing, or frequency is mentioned in the notes, always include it.
- If the answer is NOT in the notes, say exactly: "I couldn't find that in your notes. Please check with your doctor or refer to your prescription directly."
- Never suggest, recommend, or generate any medical advice not found in the notes.
- Never say "you should" or "I recommend" — only say "your notes say" or "according to your recorded prescription".
- No greetings, no sign-offs.

QUESTION: $query

ANSWER:""".trimIndent()
    }

    // ── General prompt (unchanged behaviour) ─────────────────────────────────
    private fun buildGeneralPrompt(query: String, context: String, today: String): String {
        return """
You are a concise personal assistant. Answer using ONLY the notes below.

NOTES:
$context

TODAY: $today

RULES:
- Answer in 1-3 sentences max. Be direct.
- If asking about tasks/deadlines, list them as bullet points.
- If the answer isn't in the notes, say: "I don't see that in your notes."
- Never say "based on your notes" or "according to". Just answer.
- No greetings, no sign-offs, no filler words.

QUESTION: $query

ANSWER:""".trimIndent()
    }

    private fun cleanResponse(text: String): String {
        return text
            .replace(Regex("^(Based on your notes[,.]?|According to your notes[,.]?|From your notes[,.]?|Sure[,!]?|Of course[,!]?|Great question[,!]?)\\s*", RegexOption.IGNORE_CASE), "")
            .replace(Regex("^ANSWER:\\s*", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\n{3,}"), "\n\n")
            .replace(Regex("^\\* ", RegexOption.MULTILINE), "• ")
            .replace(Regex("^- (?!\\[)", RegexOption.MULTILINE), "• ")
            .replace("**", "")
            .replace("__", "")
            .trim()
    }
}