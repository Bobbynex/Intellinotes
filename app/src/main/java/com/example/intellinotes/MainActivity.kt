package com.example.intellinotes

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.intellinotes.data.NotesDatabase
import com.example.intellinotes.search.SearchManager
import com.example.intellinotes.speech.SpeechToTextManager
import com.example.intellinotes.translation.TranslationManager
import com.example.intellinotes.ui.IntelliNotesApp
import com.example.intellinotes.ui.NotesViewModel
import com.example.intellinotes.ui.NotesViewModelFactory
import com.example.intellinotes.ui.theme.IntelliNotesTheme

class MainActivity : ComponentActivity() {
    private lateinit var speechToTextManager: SpeechToTextManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        speechToTextManager = SpeechToTextManager(this)
        speechToTextManager.initialize()

        setContent {
            val database = remember { NotesDatabase.getDatabase(applicationContext) }
            val factory = remember {
                NotesViewModelFactory(
                    noteDao = database.noteDao(),
                    translationManager = TranslationManager(),
                    searchManager = SearchManager(),
                )
            }
            val notesViewModel: NotesViewModel = viewModel(factory = factory)

            // Mic permission launcher (existing)
            val permissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission(),
                onResult = { granted ->
                    if (granted) {
                        notesViewModel.startListening(speechToTextManager)
                    }
                }
            )

            // ── New: launcher for the extra Sanbot/iFlytek permissions ──
            val extraPermissionsLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestMultiplePermissions(),
                onResult = { /* no-op — just needed once at startup */ }
            )

            // ── New: request READ_PHONE_STATE and storage permissions once on launch ──
            LaunchedEffect(Unit) {
                val permissionsToRequest = mutableListOf<String>()

                if (ContextCompat.checkSelfPermission(
                        this@MainActivity, Manifest.permission.READ_PHONE_STATE
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    permissionsToRequest.add(Manifest.permission.READ_PHONE_STATE)
                }

                if (ContextCompat.checkSelfPermission(
                        this@MainActivity, Manifest.permission.WRITE_EXTERNAL_STORAGE
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    permissionsToRequest.add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                }

                if (permissionsToRequest.isNotEmpty()) {
                    extraPermissionsLauncher.launch(permissionsToRequest.toTypedArray())
                }
            }

            IntelliNotesTheme {
                IntelliNotesApp(
                    viewModel = notesViewModel,
                    onMicClick = {
                        val hasPermission = ContextCompat.checkSelfPermission(
                            this,
                            Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED

                        if (hasPermission) {
                            notesViewModel.onMicButtonClicked(speechToTextManager)
                        } else {
                            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    onLogout = {
                        val intent = Intent(this@MainActivity, LoginActivity::class.java)
                        startActivity(intent)
                        finish()
                    }
                )
            }
        }
    }

    override fun onDestroy() {
        speechToTextManager.destroy()
        super.onDestroy()
    }
}