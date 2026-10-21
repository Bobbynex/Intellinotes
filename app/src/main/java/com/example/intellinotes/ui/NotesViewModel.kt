package com.example.intellinotes.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.intellinotes.data.Note
import com.example.intellinotes.data.NoteDao
import com.example.intellinotes.search.SearchManager
import com.example.intellinotes.speech.SpeechToTextManager
import com.example.intellinotes.summary.TextSummarizer
import com.example.intellinotes.translation.TranslationManager
import com.example.intellinotes.util.DateUtils
import com.example.intellinotes.util.LanguageOption
import com.example.intellinotes.util.SupportedLanguages
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.mlkit.nl.translate.TranslateLanguage
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

class NotesViewModel(
    private val noteDao: NoteDao,
    private val translationManager: TranslationManager,
    private val searchManager: SearchManager,
) : ViewModel() {

    var uiState by mutableStateOf(NotesUiState())
        private set

    private var listeningBaseText = ""
    private var notesJob: Job? = null

    private val firestore = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    init {
        notesJob = viewModelScope.launch {
            noteDao.observeNotes()
                .catch { throwable -> showMessage("Could not load notes: ${throwable.message}") }
                .collect { notes -> uiState = uiState.copy(notes = notes) }
        }
    }

    fun updateTitle(value: String) {
        uiState = uiState.copy(draftTitle = value)
    }

    fun updateText(value: String) {
        uiState = uiState.copy(draftText = value)
    }

    fun updateLanguage(languageOption: LanguageOption) {
        uiState = uiState.copy(selectedLanguage = languageOption)
    }

    fun selectNote(note: Note) {
        val matchedLanguage = SupportedLanguages.items.firstOrNull { it.speechTag == note.languageTag }
            ?: SupportedLanguages.deviceDefault
        uiState = uiState.copy(
            selectedNote = note,
            draftTitle = note.title,
            draftText = note.originalText,
            selectedLanguage = matchedLanguage,
            generatedSummary = note.summary,
            generatedActionItems = note.actionItems,
            translatedText = note.englishTranslation,
            translatedTitle = "",
            translatedSummary = "",
            translatedActionItems = "",
            currentAudioPath = note.audioPath,
            isShowingTranslationTranscript = false,
            isShowingTranslationSummary = false,
            isShowingTranslationActionItems = false,
            message = null
        )
        detectNoteLanguage(note.originalText)
    }

    private fun detectNoteLanguage(text: String) {
        if (text.isBlank()) return
        viewModelScope.launch {
            val tag = translationManager.identifyLanguage(text)
            val displayName = SupportedLanguages.items.find { it.speechTag.startsWith(tag) }?.displayName ?: tag
            uiState = uiState.copy(detectedLanguageName = displayName)
        }
    }

    fun newNote() {
        uiState = uiState.copy(
            selectedNote = null,
            draftTitle = "",
            draftText = "",
            generatedSummary = "",
            generatedActionItems = "",
            translatedText = "",
            translatedTitle = "",
            translatedSummary = "",
            translatedActionItems = "",
            currentAudioPath = null,
            detectedLanguageName = "",
            isShowingTranslationTranscript = false,
            isShowingTranslationSummary = false,
            isShowingTranslationActionItems = false
        )
    }

    fun deleteNote(note: Note) {
        viewModelScope.launch {
            val user = auth.currentUser
            if (user != null) {
                firestore.collection("users").document(user.uid)
                    .collection("notes")
                    .whereEqualTo("createdAt", note.createdAt)
                    .get()
                    .addOnSuccessListener { documents ->
                        for (document in documents) {
                            document.reference.delete()
                        }
                    }
            }

            noteDao.delete(note)

            if (uiState.selectedNote?.id == note.id) {
                newNote()
            }
            showMessage("Note deleted.")
        }
    }

    fun saveNote(customTitle: String? = null) {
        val text = uiState.draftText.trim()
        val user = auth.currentUser

        if (text.isBlank()) {
            showMessage("Write or record some text before saving.")
            return
        }

        val now = System.currentTimeMillis()
        val title = (customTitle ?: uiState.draftTitle).trim().ifBlank { "Voice Note - ${DateUtils.titleTimestamp(now)}" }
        val languageTag = activeSpeechLanguageTag()

        viewModelScope.launch {
            val selected = uiState.selectedNote
            val noteToSave = if (selected == null) {
                Note(
                    title = title,
                    originalText = text,
                    languageTag = languageTag,
                    summary = uiState.generatedSummary,
                    actionItems = uiState.generatedActionItems,
                    englishTranslation = uiState.translatedText,
                    audioPath = uiState.currentAudioPath,
                    createdAt = now,
                    updatedAt = now
                )
            } else {
                selected.copy(
                    title = title,
                    originalText = text,
                    languageTag = languageTag,
                    summary = uiState.generatedSummary,
                    actionItems = uiState.generatedActionItems,
                    englishTranslation = uiState.translatedText,
                    audioPath = uiState.currentAudioPath ?: selected.audioPath,
                    updatedAt = now
                )
            }

            if (user != null) {
                val noteMap = hashMapOf(
                    "title" to noteToSave.title,
                    "originalText" to noteToSave.originalText,
                    "languageTag" to noteToSave.languageTag,
                    "summary" to noteToSave.summary,
                    "actionItems" to noteToSave.actionItems,
                    "englishTranslation" to noteToSave.englishTranslation,
                    "audioPath" to noteToSave.audioPath,
                    "createdAt" to noteToSave.createdAt,
                    "updatedAt" to noteToSave.updatedAt
                )

                firestore.collection("users").document(user.uid)
                    .collection("notes")
                    .document(noteToSave.createdAt.toString())
                    .set(noteMap)
            }

            if (selected == null) {
                val newNoteId = noteDao.insert(noteToSave)
                uiState = uiState.copy(selectedNote = noteToSave.copy(id = newNoteId), draftTitle = title)
            } else {
                noteDao.update(noteToSave)
                uiState = uiState.copy(selectedNote = noteToSave, draftTitle = title)
            }
            showMessage("Note saved.")
        }
    }

    fun generateAiTitle() {
        val text = uiState.draftText.trim()
        if (text.isBlank()) {
            showMessage("No text to generate a title from.")
            return
        }

        viewModelScope.launch {
            uiState = uiState.copy(isSummarizing = true) // reuse loading flag

            val prompt = """
Generate a short, professional title for the following voice note transcript.

RULES:
- Maximum 6 words
- Professional and concise
- Capture the main topic only
- No punctuation at the end
- No quotes, no labels, no explanation
- Just the title, nothing else

TRANSCRIPT:
${text.take(500)}

TITLE:""".trimIndent()

            try {
                val request = com.example.intellinotes.data.OllamaRequest(
                    model = "llama3.1:8b",
                    prompt = prompt,
                    stream = false
                )

                val okHttpClient = okhttp3.OkHttpClient.Builder()
                    .connectTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
                    .readTimeout(60, java.util.concurrent.TimeUnit.SECONDS)
                    .build()

                val retrofit = retrofit2.Retrofit.Builder()
                    .baseUrl("http://10.30.212.192:11434/")
                    .client(okHttpClient)
                    .addConverterFactory(retrofit2.converter.gson.GsonConverterFactory.create())
                    .build()

                val api = retrofit.create(com.example.intellinotes.data.OllamaApi::class.java)
                val raw = api.generateResponse(request).response.trim()

                val cleanTitle = raw
                    .replace(Regex("^(TITLE:|Title:)\\s*", RegexOption.IGNORE_CASE), "")
                    .replace("\"", "")
                    .replace("*", "")
                    .lines().first()
                    .trim()
                    .removeSuffix(".")
                    .removeSuffix("!")
                    .removeSuffix("?")

                uiState = uiState.copy(
                    draftTitle = cleanTitle,
                    isSummarizing = false
                )
            } catch (e: Exception) {
                // Fallback to local summarizer if Ollama unreachable
                val fallback = TextSummarizer.summarize(text, maxSentences = 1)
                    .take(60)
                    .removeSuffix(".")
                    .trim()
                uiState = uiState.copy(
                    draftTitle = fallback.ifBlank { "Voice Note" },
                    isSummarizing = false
                )
                showMessage("Smart title used offline mode.")
            }
        }
    }

    fun summarizeText() {
        val text = uiState.draftText.trim()
        if (text.isBlank()) {
            showMessage("There is no text to analyze.")
            return
        }
        uiState = uiState.copy(isSummarizing = true)

        val summary = TextSummarizer.summarize(text)
        val actionItems = TextSummarizer.extractActionItems(text)

        uiState = uiState.copy(
            generatedSummary = summary,
            generatedActionItems = actionItems,
            isSummarizing = false
        )

        if (uiState.selectedNote != null) {
            saveNote()
        }
    }

    fun toggleActionItem(index: Int) {
        val selected = uiState.selectedNote ?: return
        val lines = selected.actionItems.split("\n").filter { it.isNotBlank() }.toMutableList()
        if (index in lines.indices) {
            val line = lines[index]
            lines[index] = if (line.contains("[ ]")) {
                line.replace("[ ]", "[x]")
            } else if (line.contains("[x]")) {
                line.replace("[x]", "[ ]")
            } else {
                "- [x] ${line.removePrefix("- ").removePrefix("• ").trim()}"
            }

            val updatedActionItems = lines.joinToString("\n")
            val updatedNote = selected.copy(actionItems = updatedActionItems, updatedAt = System.currentTimeMillis())

            viewModelScope.launch {
                noteDao.update(updatedNote)
                uiState = uiState.copy(
                    selectedNote = updatedNote,
                    generatedActionItems = updatedActionItems
                )

                val user = auth.currentUser
                if (user != null) {
                    firestore.collection("users").document(user.uid)
                        .collection("notes")
                        .document(updatedNote.createdAt.toString())
                        .update("actionItems", updatedActionItems)
                }
            }
        }
    }

    fun translateAllSections(targetLanguageCode: String) {
        val text = uiState.draftText.trim()
        if (text.isBlank()) return

        viewModelScope.launch {
            uiState = uiState.copy(isTranslating = true)
            runCatching {
                // Translate transcript
                val transcriptResult = translationManager.translate(
                    text = uiState.draftText,
                    targetLanguageCode = targetLanguageCode,
                    fallbackSourceLanguageTag = activeSpeechLanguageTag()
                )

                // Translate title
                val titleResult = if (uiState.draftTitle.isNotBlank()) {
                    translationManager.translate(
                        text = uiState.draftTitle,
                        targetLanguageCode = targetLanguageCode,
                        fallbackSourceLanguageTag = activeSpeechLanguageTag()
                    ).translatedText
                } else ""

                // Translate summary
                val summaryResult = if (uiState.generatedSummary.isNotBlank()) {
                    translationManager.translate(
                        text = uiState.generatedSummary,
                        targetLanguageCode = targetLanguageCode,
                        fallbackSourceLanguageTag = activeSpeechLanguageTag()
                    ).translatedText
                } else ""

                // Translate action items (strip markers, translate, re-add)
                val actionItemsResult = if (uiState.generatedActionItems.isNotBlank()) {
                    val lines = uiState.generatedActionItems
                        .split("\n")
                        .filter { it.isNotBlank() }
                    val translatedLines = lines.map { line ->
                        val isChecked = line.contains("[x]")
                        val cleanLine = line
                            .replace("- [ ] ", "")
                            .replace("- [x] ", "")
                            .trim()
                        val translated = translationManager.translate(
                            text = cleanLine,
                            targetLanguageCode = targetLanguageCode,
                            fallbackSourceLanguageTag = activeSpeechLanguageTag()
                        ).translatedText
                        if (isChecked) "- [x] $translated" else "- [ ] $translated"
                    }
                    translatedLines.joinToString("\n")
                } else ""

                uiState = uiState.copy(
                    translatedText = transcriptResult.translatedText,
                    translatedTitle = titleResult,
                    translatedSummary = summaryResult,
                    translatedActionItems = actionItemsResult,
                    isTranslating = false,
                    isShowingTranslationTranscript = true,
                    isShowingTranslationSummary = true,
                    isShowingTranslationActionItems = true
                )

                if (uiState.selectedNote != null) saveNote()

            }.onFailure { throwable ->
                uiState = uiState.copy(isTranslating = false)
                showMessage(throwable.message ?: "Translation failed.")
            }
        }
    }

    fun translateTextToEnglish() {
        translateAllSections(TranslateLanguage.ENGLISH)
    }

    // ── Per-section translation toggles ──────────────────────────────────────
    fun toggleTranscriptTranslation() {
        uiState = uiState.copy(isShowingTranslationTranscript = !uiState.isShowingTranslationTranscript)
    }

    fun toggleSummaryTranslation() {
        uiState = uiState.copy(isShowingTranslationSummary = !uiState.isShowingTranslationSummary)
    }

    fun toggleActionItemsTranslation() {
        uiState = uiState.copy(isShowingTranslationActionItems = !uiState.isShowingTranslationActionItems)
    }

    fun startMedicalSegment(speaker: String, triggerMic: () -> Unit) {
        uiState = uiState.copy(currentMedicalSpeaker = speaker)
        triggerMic()
    }

    fun analyseMedicalTranscript() {
        val text = uiState.draftText.trim()
        if (text.isBlank()) return

        viewModelScope.launch {
            uiState = uiState.copy(isSummarizing = true)

            val summaryPrompt = """
You are a medical note assistant. Read the following doctor-patient conversation transcript and extract:
 
1. DIAGNOSIS — What condition or issue the doctor identified
2. MEDICATIONS — Any prescribed medicines, dosage, and how to take them
3. INSTRUCTIONS — What the patient should do (rest, diet, activity, follow-up)
4. WARNINGS — When to return to the clinic or seek emergency care
 
Format your response clearly with these exact headings. Be concise and factual. Only use information from the transcript.
 
TRANSCRIPT:
${text.take(1200)}
 
SUMMARY:""".trimIndent()

            val explanationPrompt = """
You are a health literacy assistant. Read the following doctor-patient transcript and identify any medical terms, drug names, or clinical language used. For each one, write a simple plain-language explanation that a non-medical person can easily understand.
 
Format as a short list. If no complex terms are found, say "No complex medical terms found."
 
TRANSCRIPT:
${text.take(1200)}
 
PLAIN LANGUAGE EXPLANATIONS:""".trimIndent()

            try {
                val okHttpClient = okhttp3.OkHttpClient.Builder()
                    .connectTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
                    .readTimeout(120, java.util.concurrent.TimeUnit.SECONDS)
                    .build()

                val retrofit = retrofit2.Retrofit.Builder()
                    .baseUrl("http://10.30.212.192:11434/")
                    .client(okHttpClient)
                    .addConverterFactory(retrofit2.converter.gson.GsonConverterFactory.create())
                    .build()

                val api = retrofit.create(com.example.intellinotes.data.OllamaApi::class.java)

                // Run both prompts
                val summaryRaw = api.generateResponse(
                    com.example.intellinotes.data.OllamaRequest(model = "llama3.1:8b", prompt = summaryPrompt, stream = false)
                ).response.trim()

                val explanationRaw = api.generateResponse(
                    com.example.intellinotes.data.OllamaRequest(model = "llama3.1:8b", prompt = explanationPrompt, stream = false)
                ).response.trim()

                val actionItems = com.example.intellinotes.summary.TextSummarizer.extractActionItems(text)

                uiState = uiState.copy(
                    generatedSummary = summaryRaw.replace("**", "").replace("__", "").trim(),
                    medicalExplanation = explanationRaw.replace("**", "").replace("__", "").trim(),
                    generatedActionItems = actionItems,
                    isSummarizing = false
                )
            } catch (e: Exception) {
                // Fallback to local summarizer
                val fallback = com.example.intellinotes.summary.TextSummarizer.summarize(text)
                uiState = uiState.copy(
                    generatedSummary = fallback,
                    medicalExplanation = "",
                    isSummarizing = false
                )
                showMessage("Offline mode: basic summary only.")
            }
        }
    }

    fun askHealthQuestion(question: String) {
        if (question.isBlank()) return

        val disclaimer = "\n\n⚠️ This is for informational purposes only. Please confirm with a certified doctor before taking any action."

        val history = uiState.consultationHistory + ConsultationMessage(question, isUser = true)
        uiState = uiState.copy(consultationHistory = history, isConsulting = true)

        val conversationContext = history.takeLast(6).joinToString("\n") {
            if (it.isUser) "Patient: ${it.text}" else "Assistant: ${it.text}"
        }

        val prompt = """
You are a helpful health information assistant. You provide general health information based on symptoms described by the user.
 
STRICT RULES:
- Never diagnose. Never prescribe. Never replace a doctor.
- If symptoms sound serious or emergency-level (chest pain, difficulty breathing, unconscious, heavy bleeding), immediately advise the user to call emergency services or go to hospital.
- Ask one clarifying follow-up question if the symptom description is vague.
- Keep responses concise: 3-5 sentences maximum.
- Do NOT add any disclaimer at the end — it will be added automatically.
 
CONVERSATION:
$conversationContext
 
RESPONSE:""".trimIndent()

        viewModelScope.launch {
            try {
                val okHttpClient = okhttp3.OkHttpClient.Builder()
                    .connectTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
                    .readTimeout(120, java.util.concurrent.TimeUnit.SECONDS)
                    .build()

                val retrofit = retrofit2.Retrofit.Builder()
                    .baseUrl("http://10.30.212.192:11434/")
                    .client(okHttpClient)
                    .addConverterFactory(retrofit2.converter.gson.GsonConverterFactory.create())
                    .build()

                val api = retrofit.create(com.example.intellinotes.data.OllamaApi::class.java)

                val raw = api.generateResponse(
                    com.example.intellinotes.data.OllamaRequest(model = "llama3.1:8b", prompt = prompt, stream = false)
                ).response.trim()

                val cleaned = raw
                    .replace("**", "").replace("__", "")
                    .replace(Regex("^(RESPONSE:|Response:)\\s*", RegexOption.IGNORE_CASE), "")
                    .trim()

                val finalResponse = cleaned + disclaimer

                uiState = uiState.copy(
                    consultationHistory = uiState.consultationHistory + ConsultationMessage(finalResponse, isUser = false),
                    isConsulting = false
                )
            } catch (e: Exception) {
                uiState = uiState.copy(
                    consultationHistory = uiState.consultationHistory + ConsultationMessage(
                        "Unable to connect to AI. Please check your connection and try again.$disclaimer",
                        isUser = false
                    ),
                    isConsulting = false
                )
            }
        }
    }

    fun saveConsultationAsNote(responseText: String) {
        val cleanText = responseText
            .replace("⚠️ This is for informational purposes only. Please confirm with a certified doctor before taking any action.", "")
            .trim()

        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val note = com.example.intellinotes.data.Note(
                title = "AI Consultation – ${com.example.intellinotes.util.DateUtils.titleTimestamp(now)}",
                originalText = cleanText,
                languageTag = "en-US",
                summary = cleanText.take(200),
                createdAt = now,
                updatedAt = now
            )
            noteDao.insert(note)
            showMessage("Consultation saved to notes.")
        }
    }

    fun clearConsultationHistory() {
        uiState = uiState.copy(consultationHistory = emptyList())
    }

    fun startListening(speechManager: SpeechToTextManager) {
        if (!uiState.isListening) {
            uiState = uiState.copy(isListening = true)
        }

        listeningBaseText = uiState.draftText.trim()

        speechManager.startListening(
            languageTag = activeSpeechLanguageTag(),
            onPartialResult = { partial ->
                uiState = uiState.copy(draftText = mergeSpeechText(partial))
            },
            onFinalResult = { final ->
                val speaker = uiState.currentMedicalSpeaker
                val updatedText = if (speaker.isNotBlank()) {
                    // Medical mode — prepend speaker label on its own line
                    val prefix = if (uiState.draftText.isBlank()) "" else "\n"
                    uiState.draftText + "${prefix}[$speaker] $final"
                } else {
                    // General mode — normal merge
                    mergeSpeechText(final)
                }
                uiState = uiState.copy(draftText = updatedText)
                listeningBaseText = updatedText
                detectNoteLanguage(updatedText)
                viewModelScope.launch {
                    kotlinx.coroutines.delay(500)
                    if (uiState.isListening) startListening(speechManager)
                }
            },
            onError = { error ->
                val isFatal = error.contains("permission", ignoreCase = true) ||
                        error.contains("client", ignoreCase = true) ||
                        error.contains("not available", ignoreCase = true) ||
                        error.contains("not supported", ignoreCase = true) ||
                        error.contains("not installed", ignoreCase = true)

                if (isFatal || !uiState.isListening) {
                    uiState = uiState.copy(isListening = false)
                    showMessage(error)
                } else {
                    viewModelScope.launch {
                        kotlinx.coroutines.delay(600)
                        if (uiState.isListening) startListening(speechManager)
                    }
                }
            }
        )
    }

    fun clearSearchHistory() {
        uiState = uiState.copy(searchChatHistory = emptyList())
    }

    fun onMicButtonClicked(speechManager: SpeechToTextManager) {
        if (uiState.isListening) {
            speechManager.stopListening()
            uiState = uiState.copy(isListening = false)
        } else {
            startListening(speechManager)
        }
    }

    fun performAiSearch(query: String) {
        if (query.isBlank()) return
        viewModelScope.launch {
            uiState = uiState.copy(isSearching = true)
            uiState = uiState.copy(searchChatHistory = uiState.searchChatHistory + SearchMessage(query, isUser = true))
            try {
                val response = searchManager.searchNotes(query, uiState.notes)
                uiState = uiState.copy(
                    searchChatHistory = uiState.searchChatHistory + SearchMessage(response, isUser = false),
                    isSearching = false
                )
            } catch (e: Exception) {
                uiState = uiState.copy(
                    searchChatHistory = uiState.searchChatHistory + SearchMessage("Error: ${e.message}", isUser = false),
                    isSearching = false
                )
            }
        }
    }

    fun addDummyNotes() {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val dummyNotes = listOf(

                // ── Existing notes ────────────────────────────────────────────
                Note(
                    title = "Weekly Project Sync",
                    originalText = "We held our weekly synchronization meeting today to discuss the progress of the mobile application development. The team reviewed the current sprint goals and identified a few bottlenecks in the backend integration. John will focus on optimizing the database queries to improve the app's responsiveness. Sarah reported that the UI components for the search feature are now 80% complete and should be ready for testing by Friday. We also briefly discussed the upcoming marketing campaign and the need for high-quality screenshots for the App Store. I need to call the client tomorrow morning to provide a detailed update on the project timeline and address their concerns about the initial release date. Everyone must ensure that the latest code changes are pushed to the main repository by Thursday evening for the end-of-week build.",
                    languageTag = "en-US",
                    createdAt = now - 10000,
                    updatedAt = now - 10000
                ),
                Note(
                    title = "Annual Health Assessment",
                    originalText = "I attended my annual health checkup at the City General Hospital this morning. Dr. Smith reviewed my blood test results and mentioned that my cholesterol levels have improved slightly since last year, but there is still room for further progress. He emphasized the importance of maintaining a balanced diet rich in fiber and reducing the intake of processed sugars. Additionally, he recommended increasing my physical activity to at least 150 minutes of moderate exercise per week. I need to schedule a follow-up appointment with the nutritionist next month to create a more personalized meal plan. I should also remember to take the prescribed multivitamins every morning after breakfast to support my immune system. The hospital staff provided excellent service and the entire process was very efficient.",
                    languageTag = "en-US",
                    createdAt = now - 20000,
                    updatedAt = now - 20000
                ),
                Note(
                    title = "超市购物与准备",
                    originalText = "我们需要去超市购买未来一周的日常用品和食材。清单上首先要买的是牛奶、新鲜鸡蛋、全麦面包和一些当季的水果，比如苹果和香蕉。明天下午下班后记得去附近的超市，因为那时候通常会有新到的新鲜蔬菜和海鲜。我们还需要买一些家庭清洁用品，包括洗衣粉、洗洁精和厨房纸巾。别忘了看看是否有正在打折的洗发水和沐浴露。如果那家超市人太多的话，我们就改去稍微远一点但规模更大的商场，顺便可以买一些零食以备周末追剧时享用。最后，出发前一定要确认一下家里是否还有足够的咖啡豆，因为早上的咖啡对我来说非常重要。",
                    languageTag = "zh-CN",
                    createdAt = now - 30000,
                    updatedAt = now - 30000
                ),
                Note(
                    title = "Mesyuarat Perancangan Projek",
                    originalText = "Kami telah mengadakan satu mesyuarat perancangan projek yang sangat produktif pagi ini untuk membincangkan hala tuju strategik fasa kedua. Dalam sesi ini, setiap ketua pasukan telah membentangkan laporan kemajuan masing-masing serta cabaran yang dihadapi sepanjang bulan lepas. Ali akan bertanggungjawab sepenuhnya untuk menyiapkan draf laporan prestasi tahunan yang komprehensif menjelang hujung minggu ini. Sila pastikan anda menghantar emel rasmi kepada pengurus besar untuk mendapatkan maklum balas segera mengenai cadangan peruntukan bajet tambahan tersebut. Kami juga perlu menyemak semula jadual kerja untuk memastikan semua tarikh akhir bagi modul integrasi dapat dipatuhi dengan tepat. Semua ahli pasukan diminta untuk terus memberikan kerjasama yang erat dan saling membantu demi kejayaan projek ini. Jangan lupa untuk mengemas kini semua fail dokumen dalam pemacu kongsi selepas setiap sesi perbincangan tamat.",
                    languageTag = "ms-MY",
                    createdAt = now - 40000,
                    updatedAt = now - 40000
                ),

                // ── Medical notes (English) ───────────────────────────────────
                Note(
                    title = "Fever & Flu Prescription",
                    originalText = "Doctor prescribed the following for fever and flu. First, Paracetamol 500mg, take two tablets every six hours as needed for fever or body aches, maximum eight tablets per day, do not exceed recommended dose. Second, Clarinase tablet, take one tablet every twelve hours for runny nose and nasal congestion. Third, Dextromethorphan cough syrup, take ten millilitres three times a day after meals for dry cough. Doctor advised to drink at least two litres of water daily, get plenty of rest, and avoid cold drinks and oily food. If fever exceeds 39 degrees Celsius or persists beyond three days, return to clinic immediately. Follow up appointment is next Monday at 10am.",
                    summary = "Prescribed Paracetamol 500mg (2 tabs every 6hrs), Clarinase (1 tab every 12hrs), and cough syrup (10ml 3x daily). Drink 2L water, rest, avoid cold food. Return if fever exceeds 39°C or lasts more than 3 days.",
                    actionItems = "- [ ] Take Paracetamol 500mg — 2 tablets every 6 hours (max 8/day)\n- [ ] Take Clarinase — 1 tablet every 12 hours\n- [ ] Take cough syrup — 10ml, 3 times a day after meals\n- [ ] Drink at least 2 litres of water daily\n- [ ] Follow up appointment next Monday at 10am\n- [ ] Return to clinic if fever exceeds 39°C or lasts more than 3 days",
                    languageTag = "en-US",
                    createdAt = now - 50000,
                    updatedAt = now - 50000
                ),
                Note(
                    title = "Hypertension Medication Routine",
                    originalText = "Dr. Rahman at Klinik Sejahtera prescribed my blood pressure medication during today's visit. My blood pressure reading was 145 over 92 which is slightly elevated. He prescribed Amlodipine 5mg, take one tablet every morning after breakfast, this is for controlling blood pressure. He also prescribed Metformin 500mg for my borderline blood sugar, take one tablet twice a day with meals, morning and night. Doctor reminded me to reduce salt intake, avoid processed food, and walk at least 30 minutes daily. I must not skip the Amlodipine even if I feel fine because high blood pressure usually has no symptoms. Blood test is scheduled for next month to monitor kidney function and cholesterol. Next appointment is in six weeks.",
                    summary = "Prescribed Amlodipine 5mg (1 tab every morning) for blood pressure and Metformin 500mg (1 tab twice daily with meals) for blood sugar. Reduce salt, avoid processed food, walk 30 mins daily. Blood test next month, follow up in 6 weeks.",
                    actionItems = "- [ ] Take Amlodipine 5mg — 1 tablet every morning after breakfast\n- [ ] Take Metformin 500mg — 1 tablet twice daily with meals\n- [ ] Walk at least 30 minutes daily\n- [ ] Reduce salt intake and avoid processed food\n- [ ] Blood test next month\n- [ ] Follow up appointment in 6 weeks",
                    languageTag = "en-US",
                    createdAt = now - 60000,
                    updatedAt = now - 60000
                ),
                Note(
                    title = "Allergy Treatment Notes",
                    originalText = "Visited the specialist clinic today for my skin allergy. Doctor diagnosed me with allergic contact dermatitis, likely triggered by nickel in my watch strap. Prescribed Loratadine 10mg antihistamine, take one tablet once daily in the morning, to be taken for two weeks. Also prescribed Hydrocortisone cream 1 percent, apply a thin layer on the affected area twice daily, morning and night, avoid applying near eyes or broken skin. Doctor advised to stop wearing the metal watch and switch to a silicone or fabric strap. Avoid scratching the rash as it may cause infection. If rash spreads or develops blisters, go to emergency immediately. Use fragrance free soap and moisturiser. Review appointment in two weeks.",
                    summary = "Diagnosed with allergic contact dermatitis from metal watch. Prescribed Loratadine 10mg (1 tab daily, 2 weeks) and Hydrocortisone cream 1% (apply twice daily). Stop wearing metal watch, use fragrance-free products. Review in 2 weeks.",
                    actionItems = "- [ ] Take Loratadine 10mg — 1 tablet every morning for 2 weeks\n- [ ] Apply Hydrocortisone cream 1% — twice daily on affected area\n- [ ] Stop wearing metal watch strap\n- [ ] Use fragrance-free soap and moisturiser\n- [ ] Review appointment in 2 weeks\n- [ ] Go to emergency if rash spreads or blisters develop",
                    languageTag = "en-US",
                    createdAt = now - 70000,
                    updatedAt = now - 70000
                ),

                // ── Medical notes (Malay) ─────────────────────────────────────
                Note(
                    title = "Preskripsi Demam Anak",
                    originalText = "Doktor di klinik kanak-kanak telah memeriksa anak saya yang berusia lima tahun hari ini. Suhu badan adalah 38.5 darjah Celsius. Doktor mengesahkan ia adalah demam biasa disebabkan jangkitan virus. Ubat yang diberikan adalah pertama, Paracetamol suspension 250mg per 5ml, berikan 7.5ml setiap enam jam jika demam melebihi 38 darjah, boleh diberikan menggunakan picagari ubat yang disertakan. Kedua, Loratadine syrup 5mg per 5ml, berikan 5ml sekali sehari pada waktu malam untuk hidung berair. Ketiga, Salbutamol syrup 2mg per 5ml, berikan 5ml tiga kali sehari selepas makan jika ada bunyi nafas. Doktor menasihati supaya pastikan anak minum banyak air, berehat secukupnya, dan lap badan dengan tuala lembap jika suhu tinggi. Bawa balik ke klinik jika demam tidak turun selepas tiga hari atau anak menjadi lembik dan tidak mahu makan langsung.",
                    summary = "Anak didiagnos demam virus. Ubat: Paracetamol suspension 7.5ml setiap 6 jam, Loratadine syrup 5ml malam, Salbutamol syrup 5ml 3x sehari. Pastikan anak minum air dan berehat. Balik klinik jika demam 3 hari atau anak lembik.",
                    actionItems = "- [ ] Berikan Paracetamol suspension 7.5ml setiap 6 jam jika demam\n- [ ] Berikan Loratadine syrup 5ml sekali sehari (malam)\n- [ ] Berikan Salbutamol syrup 5ml tiga kali sehari selepas makan\n- [ ] Pastikan anak minum banyak air\n- [ ] Lap badan dengan tuala lembap jika suhu tinggi\n- [ ] Balik klinik jika demam tidak turun selepas 3 hari",
                    languageTag = "ms-MY",
                    createdAt = now - 80000,
                    updatedAt = now - 80000
                ),
                Note(
                    title = "Rawatan Sakit Belakang",
                    originalText = "Saya berjumpa doktor hari ini kerana sakit belakang yang teruk sejak tiga hari lepas. Doktor mengatakan ia adalah ketegangan otot lumbar dan bukan masalah tulang belakang yang serius. Doktor telah menetapkan ubat berikut. Pertama, Diclofenac sodium 50mg, ambil satu tablet dua kali sehari selepas makan pagi dan malam, untuk mengurangkan keradangan dan sakit, jangan ambil ketika perut kosong. Kedua, Methocarbamol 500mg, ambil dua tablet tiga kali sehari untuk rengangan otot, ubat ini boleh menyebabkan mengantuk jadi jangan memandu. Ketiga, krim Voltaren, sapu pada kawasan yang sakit dua hingga tiga kali sehari dan urut perlahan-lahan. Doktor mengesyorkan supaya saya berehat, elakkan mengangkat benda berat, dan gunakan beg ais atau tuala panas bergilir-gilir selama dua puluh minit. Fisioterapi dicadangkan jika sakit masih berterusan selepas seminggu. Temujanji semula dalam dua minggu.",
                    summary = "Didiagnos ketegangan otot lumbar. Ubat: Diclofenac 50mg (2x sehari selepas makan), Methocarbamol 500mg (3x sehari, boleh mengantuk), krim Voltaren (2-3x sehari). Berehat, elak angkat berat. Fisioterapi jika masih sakit selepas seminggu.",
                    actionItems = "- [ ] Ambil Diclofenac 50mg — 2 kali sehari selepas makan\n- [ ] Ambil Methocarbamol 500mg — 3 kali sehari (jangan memandu)\n- [ ] Sapu krim Voltaren 2-3 kali sehari\n- [ ] Berehat dan elak mengangkat benda berat\n- [ ] Gunakan beg ais atau tuala panas 20 minit bergilir\n- [ ] Temujanji semula dalam 2 minggu",
                    languageTag = "ms-MY",
                    createdAt = now - 90000,
                    updatedAt = now - 90000
                ),

                // ── Medical notes (Chinese) ───────────────────────────────────
                Note(
                    title = "感冒发烧处方记录",
                    originalText = "今天去了社区诊所看病，医生诊断我患了普通感冒伴发烧，体温38.7摄氏度。医生开了以下药物。第一，扑热息痛片500毫克，每六小时服用两片，体温超过38摄氏度时服用，每日最多八片，饭后服用。第二，氯雷他定片10毫克，每天早上服用一片，用于缓解流鼻涕和打喷嚏，连续服用五天。第三，右美沙芬糖浆，每次服用10毫升，每日三次，餐后服用，用于止咳。医生建议多喝热水，每天至少两升，充分休息，避免吹冷风，多吃蔬菜水果。如果发烧超过三天或体温超过39.5摄氏度，立即返回诊所或前往急诊。复诊时间为三天后。",
                    summary = "诊断为普通感冒发烧。处方：扑热息痛500mg（每6小时2片）、氯雷他定10mg（每日早上1片，5天）、止咳糖浆（10ml每日3次）。多喝热水，充分休息。发烧超过3天或39.5°C立即就医。",
                    actionItems = "- [ ] 服用扑热息痛500mg — 每6小时2片（每日最多8片）\n- [ ] 服用氯雷他定10mg — 每日早上1片，连续5天\n- [ ] 服用止咳糖浆 — 每次10ml，每日3次餐后\n- [ ] 每天喝至少2升热水\n- [ ] 充分休息，避免吹冷风\n- [ ] 三天后复诊\n- [ ] 发烧超过39.5°C立即就医",
                    languageTag = "zh-CN",
                    createdAt = now - 100000,
                    updatedAt = now - 100000
                ),
                Note(
                    title = "糖尿病复诊记录",
                    originalText = "今天在医院进行了糖尿病季度复诊。医生告知我的空腹血糖为7.8毫摩尔每升，糖化血红蛋白为7.2%，控制情况有所改善但仍需继续努力。医生继续开了以下药物。第一，二甲双胍缓释片500毫克，每日两次，早晚餐时各服一片，帮助控制血糖，不可空腹服用。第二，格列美脲片2毫克，每日早餐前30分钟服用一片，注意低血糖风险，如出现头晕、出汗、心跳加速应立即进食糖果或饮用果汁。第三，阿托伐他汀钙片20毫克，每晚睡前服用一片，用于控制胆固醇。医生建议减少白米饭和甜食摄入，增加蔬菜和全谷物，坚持每天步行30分钟。下次抽血检查安排在三个月后，下次复诊为两个月后。",
                    summary = "糖尿病季度复诊，血糖控制改善。处方：二甲双胍500mg（早晚餐时各1片）、格列美脲2mg（早餐前30分钟）、阿托伐他汀20mg（睡前）。注意低血糖症状。减少糖分摄入，每日步行30分钟。",
                    actionItems = "- [ ] 服用二甲双胍500mg — 早晚餐时各1片\n- [ ] 服用格列美脲2mg — 早餐前30分钟\n- [ ] 服用阿托伐他汀20mg — 每晚睡前\n- [ ] 注意低血糖症状：头晕、出汗、心跳加速\n- [ ] 减少白米饭和甜食，多吃蔬菜\n- [ ] 每天步行30分钟\n- [ ] 三个月后抽血检查\n- [ ] 两个月后复诊",
                    languageTag = "zh-CN",
                    createdAt = now - 110000,
                    updatedAt = now - 110000
                )
            )
            dummyNotes.forEach { noteDao.insert(it) }
            showMessage("${dummyNotes.size} dummy notes added (including medical records).")
        }
    }

    fun logout() {
        auth.signOut()
        uiState = uiState.copy(message = "Logged out.")
    }

    fun clearMessage() {
        uiState = uiState.copy(message = null)
    }

    fun showMessage(message: String) {
        uiState = uiState.copy(message = message)
    }

    private fun mergeSpeechText(speechText: String): String {
        val cleanSpeech = speechText.trim()
        return when {
            listeningBaseText.isBlank() -> cleanSpeech
            cleanSpeech.isBlank() -> listeningBaseText
            else -> "$listeningBaseText\n$cleanSpeech"
        }
    }

    private fun activeSpeechLanguageTag(): String {
        return uiState.selectedLanguage.speechTag
    }

    override fun onCleared() {
        super.onCleared()
        notesJob?.cancel()
    }
}

data class SearchMessage(
    val text: String,
    val isUser: Boolean
)

data class ConsultationMessage(
    val text: String,
    val isUser: Boolean
)

data class NotesUiState(
    val notes: List<Note> = emptyList(),
    val selectedNote: Note? = null,
    val draftTitle: String = "",
    val draftText: String = "",
    val selectedLanguage: LanguageOption = SupportedLanguages.deviceDefault,
    val detectedLanguageName: String = "",
    val generatedSummary: String = "",
    val generatedActionItems: String = "",
    val translatedText: String = "",
    val translatedTitle: String = "",
    val translatedSummary: String = "",
    val translatedActionItems: String = "",
    val currentAudioPath: String? = null,
    val isListening: Boolean = false,
    val isTranslating: Boolean = false,
    val isSummarizing: Boolean = false,
    val isSearching: Boolean = false,
    val isShowingTranslationTranscript: Boolean = false,
    val isShowingTranslationSummary: Boolean = false,
    val isShowingTranslationActionItems: Boolean = false,
    val searchChatHistory: List<SearchMessage> = emptyList(),
    val message: String? = null,
    val medicalExplanation: String = "",
    val consultationHistory: List<ConsultationMessage> = emptyList(),
    val isConsulting: Boolean = false,
    val currentMedicalSpeaker: String = "",
)