# IntelliNotes 🧠📝

**IntelliNotes** is an AI-powered Android application that eliminates manual note-taking stress by transforming lectures, meetings, and medical consultations into organized, searchable knowledge. Expanded with specialized modules, it evolves from a general productivity tool into a privacy-first, multi-scenario clinical assistant for students and healthcare professionals.

## ✨ Key Features

*   **Real-Time Speech-to-Text:** Utilizes Android's `SpeechRecognizer` with a custom continuous listening mechanism to transcribe speech seamlessly without dropping during natural pauses.
*   **Three Specialized Recording Modes:**
    *   **General Recording:** Standard note-taking for lectures and meetings.
    *   **Medical Recording:** Dual-speaker tagging (color-coded Doctor/Patient segments) designed for clinical consultations.
    *   **AI Consultation:** A safe, chat-style interface providing general health information with built-in medical disclaimers.
*   **Local AI Processing (Ollama):** Integrates a locally hosted Ollama server (Llama 3.1:8b) to automatically generate summaries, smart titles, action items, and safe health information routing.
*   **Semantic Search:** Uses `nomic-embed-text` embeddings to allow users to search notes by *meaning* and context rather than just exact keywords.
*   **Multilingual Support:** On-device language detection and translation (English, Bahasa Malaysia, Chinese) using Google ML Kit.
*   **Privacy-First Architecture:** Sensitive academic, corporate, and medical transcripts are processed locally on your network, never sent to third-party cloud AI providers. 
*   **Cloud Sync & Local Storage:** Offline-first local storage via Android Room, seamlessly synced across devices using Firebase Firestore.

## 🛠️ Tech Stack

*   **Language:** Kotlin
*   **UI Framework:** Jetpack Compose (Material Design 3)
*   **Architecture:** MVVM (Model-View-ViewModel)
*   **Local Database:** Room Persistence Library
*   **Cloud Backend:** Firebase Authentication & Cloud Firestore
*   **AI Processing:** Ollama (Llama 3.1:8b & nomic-embed-text)
*   **APIs & Libraries:** Android SpeechRecognizer, Google ML Kit, Retrofit, Gson, Kotlin Coroutines.

## ⚙️ Setup & Installation

To run this project locally, follow these steps:

### 1. Prerequisites
*   Android Studio (Latest Version)
*   An Android device or emulator running Android 10 (API 29) or higher.
*   [Ollama](https://ollama.com/) installed on a host computer (laptop/PC) connected to the same Wi-Fi network as the Android device.

### 2. Ollama Server Setup
Because IntelliNotes relies on local AI for privacy, you must run the AI models on your host machine:
1. Open your terminal/command prompt on your PC.
2. Pull the required models:
   ```bash
   ollama pull llama3.1:8b
   ollama pull nomic-embed-text
