package com.example.intellinotes

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Image
import com.example.intellinotes.ui.theme.IntelliNotesTheme

class AboutActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            IntelliNotesTheme {
                AboutScreen(onBackClick = { finish() })
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(onBackClick: () -> Unit) {
    val context = LocalContext.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "About",
                        color = Color.Black,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.Black
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.White
                )
            )
        },
        containerColor = Color(0xFFF5F5F5)
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            // ── App identity card ─────────────────────────────
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(0.5.dp, Color(0xFFE0E0E0))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.intellinotes),
                        contentDescription = "App Logo",
                        modifier = Modifier
                            .width(160.dp)
                            .height(70.dp)
                    )
                    Surface(
                        color = Color(0xFFE3F2FD),
                        shape = RoundedCornerShape(99.dp),
                        border = BorderStroke(0.5.dp, Color(0xFF90CAF9))
                    ) {
                        Text(
                            text = "Version 1.0.0",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF0C447C),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = "AI-powered voice notes for students and professionals",
                        fontSize = 13.sp,
                        color = Color.Gray,
                        textAlign = TextAlign.Center,
                        lineHeight = 18.sp
                    )
                }
            }

            // ── Features ──────────────────────────────────────
            SectionCard(title = "Features") {
                val features = listOf(
                    Triple(Icons.Default.Mic, "Live Transcription", "Real-time speech-to-text in 14 languages"),
                    Triple(Icons.Default.AutoFixHigh, "AI Summary", "Instantly summarise long recordings"),
                    Triple(Icons.Default.CheckBox, "Action Items", "Automatically extract tasks from your notes"),
                    Triple(Icons.Default.Translate, "Translation", "Translate notes into any supported language"),
                    Triple(Icons.Default.Search, "Smart Search", "Ask questions and get answers from your notes"),
                    Triple(Icons.Default.Cloud, "Cloud Backup", "Notes synced to Firebase across devices")
                )
                features.forEach { (icon, title, desc) ->
                    FeatureRow(icon = icon, title = title, description = desc)
                    if (features.last().first != icon) {
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 44.dp),
                            thickness = 0.5.dp,
                            color = Color(0xFFF0F0F0)
                        )
                    }
                }
            }

            // ── Tech stack ────────────────────────────────────
            SectionCard(title = "Built With") {
                val techs = listOf(
                    "Jetpack Compose" to "UI framework",
                    "Android SpeechRecognizer" to "Speech-to-text engine",
                    "ML Kit" to "Translation & language detection",
                    "Ollama (llama3.1:8b)" to "Local AI chatbot",
                    "Firebase Auth & Firestore" to "Authentication & cloud sync",
                    "Room Database" to "Local note storage",
                    "Retrofit" to "API networking"
                )
                techs.forEach { (name, role) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = name,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.Black
                        )
                        Text(
                            text = role,
                            fontSize = 12.sp,
                            color = Color.Gray
                        )
                    }
                    if (techs.last().first != name) {
                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = Color(0xFFF0F0F0)
                        )
                    }
                }
            }

            // ── Supported languages ───────────────────────────
            SectionCard(title = "Supported Languages") {
                val languages = listOf(
                    "🇬🇧 English", "🇲🇾 Malay", "🇨🇳 Chinese",
                    "🇸🇦 Arabic", "🇫🇷 French", "🇪🇸 Spanish",
                    "🇩🇪 German", "🇮🇹 Italian", "🇵🇹 Portuguese",
                    "🇹🇷 Turkish", "🇮🇳 Hindi", "🇯🇵 Japanese",
                    "🇰🇷 Korean", "🇷🇺 Russian"
                )
                // 2-column grid
                val chunked = languages.chunked(2)
                chunked.forEach { row ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        row.forEach { lang ->
                            Text(
                                text = lang,
                                fontSize = 13.sp,
                                color = Color.Black,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        // Fill empty cell if odd number
                        if (row.size == 1) Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }

            // ── Developer card ────────────────────────────────
            SectionCard(title = "Developer") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Avatar initials
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF1565C0)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "NS",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Nexcamroon Sinnaso",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black
                        )
                        Text(
                            text = "B032410842",
                            fontSize = 13.sp,
                            color = Color.Gray
                        )
                        Text(
                            text = "Universiti Teknikal Malaysia Melaka",
                            fontSize = 12.sp,
                            color = Color.Gray
                        )
                    }
                }
            }

            // ── Feedback / contact ────────────────────────────
            SectionCard(title = "Feedback") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Found a bug or have a suggestion? Reach out.",
                        fontSize = 13.sp,
                        color = Color.Gray
                    )
                    OutlinedButton(
                        onClick = {
                            val intent = Intent(Intent.ACTION_SENDTO).apply {
                                data = Uri.parse("mailto:")
                                putExtra(Intent.EXTRA_EMAIL, arrayOf("nexcamroon@gmail.com"))
                                putExtra(Intent.EXTRA_SUBJECT, "IntelliNotes Feedback")
                            }
                            context.startActivity(
                                Intent.createChooser(intent, "Send feedback")
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, Color(0xFF1565C0)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = Color(0xFF1565C0)
                        )
                    ) {
                        Icon(
                            Icons.Default.Email,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Send feedback",
                            fontWeight = FontWeight.Medium,
                            fontSize = 14.sp
                        )
                    }
                }
            }

            // ── Footer ────────────────────────────────────────
            Text(
                text = "© 2026 IntelliNotes · UTeM Final Year Project",
                fontSize = 11.sp,
                color = Color.LightGray,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }
    }
}

// ── Reusable section card ─────────────────────────────────────────────────────
@Composable
fun SectionCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(0.5.dp, Color(0xFFE0E0E0))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title.uppercase(),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = Color.Gray,
                letterSpacing = 0.8.sp,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            content()
        }
    }
}

// ── Feature row ───────────────────────────────────────────────────────────────
@Composable
fun FeatureRow(icon: ImageVector, title: String, description: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFFE3F2FD)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color(0xFF1565C0),
                modifier = Modifier.size(18.dp)
            )
        }
        Column {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = Color.Black
            )
            Text(
                text = description,
                fontSize = 12.sp,
                color = Color.Gray,
                lineHeight = 16.sp
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun AboutScreenPreview() {
    IntelliNotesTheme {
        AboutScreen(onBackClick = {})
    }
}