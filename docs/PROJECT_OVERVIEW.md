# Intelli Notes - Functional Overview

## User Flow

1. User chooses the spoken language or enters a custom BCP-47 language tag.
2. User taps **Start Recording**.
3. Android speech recognition converts speech into text.
4. User can edit the recognized text manually.
5. User taps **Summarize** to create a short local summary.
6. User taps **Translate to English** to detect the text language and translate it.
7. User taps **Save Note** to store the note, summary, and translation in Room.
8. User can select any saved note to edit or delete it.

## Important Classes

- `MainActivity.kt`: App entry point, permission handling, ViewModel creation.
- `SpeechToTextManager.kt`: Wraps Android `SpeechRecognizer`.
- `TranslationManager.kt`: Uses ML Kit Language ID and Translate.
- `TextSummarizer.kt`: Local sentence-ranking summarizer.
- `NotesViewModel.kt`: App state and business logic.
- `NoteDao.kt`: Room database operations.
- `IntelliNotesApp.kt`: Compose UI.

## Permissions

- `RECORD_AUDIO`: Required for voice-to-text.
- `INTERNET`: Required for first-time ML Kit translation model download.
- `ACCESS_NETWORK_STATE`: Useful for model download checks.
