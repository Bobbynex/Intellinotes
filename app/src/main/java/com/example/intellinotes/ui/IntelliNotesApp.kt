package com.example.intellinotes.ui

import android.content.Intent
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.intellinotes.AboutActivity
import com.example.intellinotes.data.Note
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalAnimationApi::class)
@Composable
fun IntelliNotesApp(
    viewModel: NotesViewModel,
    onMicClick: () -> Unit,
    onLogout: () -> Unit
) {
    var selectedTabIndex by remember { mutableIntStateOf(0) }
    var isShowingDetail by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var previousTabIndex by remember { mutableIntStateOf(0) }

    LaunchedEffect(viewModel.uiState.message) {
        viewModel.uiState.message?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.clearMessage()
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = Color.White,
                modifier = Modifier.width(300.dp)
            ) {
                // ── Drawer header ─────────────────────────────
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF1565C0))
                        .padding(24.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Person,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "IntelliNotes",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "${viewModel.uiState.notes.size} notes saved",
                            fontSize = 13.sp,
                            color = Color.White.copy(alpha = 0.75f)
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                // ── Navigation items ──────────────────────────
                DrawerSectionLabel("Navigate")

                DrawerNavItem(
                    icon = Icons.Default.Chat,
                    label = "My Notes",
                    selected = selectedTabIndex == 0 && !isShowingDetail,
                    onClick = {
                        scope.launch { drawerState.close() }
                        isShowingDetail = false
                        previousTabIndex = selectedTabIndex
                        selectedTabIndex = 0
                    }
                )
                DrawerNavItem(
                    icon = Icons.Default.Mic,
                    label = "Record",
                    selected = selectedTabIndex == 1 && !isShowingDetail,
                    onClick = {
                        scope.launch { drawerState.close() }
                        isShowingDetail = false
                        previousTabIndex = selectedTabIndex
                        selectedTabIndex = 1
                    }
                )
                DrawerNavItem(
                    icon = Icons.Default.Search,
                    label = "AI Search",
                    selected = selectedTabIndex == 2 && !isShowingDetail,
                    onClick = {
                        scope.launch { drawerState.close() }
                        isShowingDetail = false
                        previousTabIndex = selectedTabIndex
                        selectedTabIndex = 2
                    }
                )

                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    thickness = 0.5.dp,
                    color = Color(0xFFF0F0F0)
                )

                // ── Actions ───────────────────────────────────
                DrawerSectionLabel("Actions")

                DrawerNavItem(
                    icon = Icons.Default.Add,
                    label = "New recording",
                    selected = false,
                    onClick = {
                        scope.launch { drawerState.close() }
                        viewModel.newNote()
                        previousTabIndex = selectedTabIndex
                        selectedTabIndex = 1
                        isShowingDetail = false
                    }
                )
                DrawerNavItem(
                    icon = Icons.Default.Refresh,
                    label = "Refresh notes",
                    selected = false,
                    onClick = {
                        scope.launch { drawerState.close() }
                        viewModel.showMessage("Notes refreshed")
                    }
                )

                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    thickness = 0.5.dp,
                    color = Color(0xFFF0F0F0)
                )

                // ── App ───────────────────────────────────────
                DrawerSectionLabel("App")

                DrawerNavItem(
                    icon = Icons.Default.Info,
                    label = "About IntelliNotes",
                    selected = false,
                    onClick = {
                        scope.launch { drawerState.close() }
                        context.startActivity(
                            Intent(context, com.example.intellinotes.AboutActivity::class.java)
                        )
                    }
                )
                DrawerNavItem(
                    icon = Icons.AutoMirrored.Filled.Logout,
                    label = "Logout",
                    selected = false,
                    tint = Color(0xFFD32F2F),
                    onClick = {
                        scope.launch { drawerState.close() }
                        viewModel.logout()
                        onLogout()
                    }
                )

                Spacer(Modifier.weight(1f))

                // ── Footer ────────────────────────────────────
                Text(
                    text = "IntelliNotes v1.0.0 · UTeM",
                    fontSize = 11.sp,
                    color = Color.LightGray,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(bottom = 16.dp)
                )
            }
        }
    ) {
        val selectedNote = viewModel.uiState.selectedNote

        AnimatedContent(
            targetState = isShowingDetail && selectedNote != null,
            transitionSpec = {
                if (targetState) {
                    slideInHorizontally(
                        initialOffsetX = { it },
                        animationSpec = tween(300, easing = EaseOutCubic)
                    ) togetherWith slideOutHorizontally(
                        targetOffsetX = { -it / 3 },
                        animationSpec = tween(300, easing = EaseOutCubic)
                    )
                } else {
                    slideInHorizontally(
                        initialOffsetX = { -it / 3 },
                        animationSpec = tween(300, easing = EaseOutCubic)
                    ) togetherWith slideOutHorizontally(
                        targetOffsetX = { it },
                        animationSpec = tween(300, easing = EaseOutCubic)
                    )
                }
            },
            label = "detail_transition"
        ) { showingDetail ->
            if (showingDetail && selectedNote != null) {
                NoteDetailScreen(
                    note = selectedNote,
                    detectedLanguage = viewModel.uiState.detectedLanguageName,
                    onBackClick = {
                        isShowingDetail = false
                        viewModel.newNote()
                    },
                    onSummarizeClick = { viewModel.summarizeText() },
                    onTranslateClick = { targetCode -> viewModel.translateAllSections(targetCode) },
                    onDeleteClick = {
                        viewModel.deleteNote(selectedNote)
                        isShowingDetail = false
                    },
                    onShareClick = { viewModel.showMessage("Sharing feature coming soon") },
                    onToggleTask = { index -> viewModel.toggleActionItem(index) },
                    onToggleTranscriptTranslation = { viewModel.toggleTranscriptTranslation() },
                    onToggleSummaryTranslation = { viewModel.toggleSummaryTranslation() },
                    onToggleActionItemsTranslation = { viewModel.toggleActionItemsTranslation() },
                    isShowingTranslationTranscript = viewModel.uiState.isShowingTranslationTranscript,
                    isShowingTranslationSummary = viewModel.uiState.isShowingTranslationSummary,
                    isShowingTranslationActionItems = viewModel.uiState.isShowingTranslationActionItems,
                    isSummarizing = viewModel.uiState.isSummarizing,
                    isTranslating = viewModel.uiState.isTranslating,
                    translatedTitle = viewModel.uiState.translatedTitle,
                    translatedSummary = viewModel.uiState.translatedSummary,
                    translatedActionItems = viewModel.uiState.translatedActionItems
                )
            } else {
                Scaffold(
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    topBar = {
                        Column {
                            TopAppBar(
                                title = {
                                    Text(
                                        text = when (selectedTabIndex) {
                                            0 -> "My Notes"
                                            1 -> "Record"
                                            2 -> "AI Search"
                                            else -> "IntelliNotes"
                                        },
                                        fontWeight = FontWeight.Bold,
                                        color = Color.Black,
                                        fontSize = 18.sp
                                    )
                                },
                                navigationIcon = {
                                    IconButton(onClick = {
                                        scope.launch { drawerState.open() }
                                    }) {
                                        Icon(
                                            Icons.Default.Menu,
                                            contentDescription = "Menu",
                                            tint = Color.Black
                                        )
                                    }
                                },
                                actions = {
                                    when (selectedTabIndex) {
                                        0 -> IconButton(onClick = {
                                            viewModel.newNote()
                                            previousTabIndex = selectedTabIndex
                                            selectedTabIndex = 1
                                        }) {
                                            Icon(
                                                Icons.Default.Add,
                                                contentDescription = "New note",
                                                tint = Color(0xFF1565C0)
                                            )
                                        }
                                        2 -> IconButton(
                                            onClick = { viewModel.clearSearchHistory() }
                                        ) {
                                            Icon(
                                                Icons.Default.DeleteSweep,
                                                contentDescription = "Clear chat",
                                                tint = Color.Gray
                                            )
                                        }
                                        else -> {}
                                    }
                                },
                                colors = TopAppBarDefaults.topAppBarColors(
                                    containerColor = Color.White
                                )
                            )
                            SecondaryTabRow(
                                selectedTabIndex = selectedTabIndex,
                                containerColor = Color.White,
                                contentColor = Color.Black,
                                indicator = {
                                    TabRowDefaults.SecondaryIndicator(
                                        modifier = Modifier.tabIndicatorOffset(selectedTabIndex),
                                        color = Color(0xFF1565C0)
                                    )
                                }
                            ) {
                                listOf(
                                    "Notes" to Icons.Default.Chat,
                                    "Record" to Icons.Default.Mic,
                                    "Search" to Icons.Default.Search
                                ).forEachIndexed { index, (label, icon) ->
                                    Tab(
                                        selected = selectedTabIndex == index,
                                        onClick = {
                                            previousTabIndex = selectedTabIndex
                                            selectedTabIndex = index
                                        },
                                        text = {
                                            Text(
                                                label,
                                                color = if (selectedTabIndex == index)
                                                    Color(0xFF1565C0) else Color.Gray,
                                                fontWeight = if (selectedTabIndex == index)
                                                    FontWeight.Medium else FontWeight.Normal,
                                                fontSize = 13.sp
                                            )
                                        },
                                        icon = {
                                            Icon(
                                                icon,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                                tint = if (selectedTabIndex == index)
                                                    Color(0xFF1565C0) else Color.Gray
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    },
                    containerColor = Color(0xFFF5F5F5)
                ) { paddingValues ->
                    Box(modifier = Modifier.padding(paddingValues)) {
                        AnimatedContent(
                            targetState = selectedTabIndex,
                            transitionSpec = {
                                val goingRight = targetState > previousTabIndex
                                slideInHorizontally(
                                    initialOffsetX = { if (goingRight) it else -it },
                                    animationSpec = tween(250, easing = EaseOutCubic)
                                ) + fadeIn(
                                    animationSpec = tween(200)
                                ) togetherWith slideOutHorizontally(
                                    targetOffsetX = { if (goingRight) -it else it },
                                    animationSpec = tween(250, easing = EaseOutCubic)
                                ) + fadeOut(
                                    animationSpec = tween(150)
                                )
                            },
                            label = "tab_transition"
                        ) { tabIndex ->
                            when (tabIndex) {
                                0 -> ChatScreen(
                                    viewModel = viewModel,
                                    onNewRecordingClick = {
                                        previousTabIndex = selectedTabIndex
                                        selectedTabIndex = 1
                                    },
                                    onNoteClick = { note ->
                                        val isMedical = note.originalText.contains("[Doctor]") ||
                                                note.originalText.contains("[Patient]")
                                        if (isMedical) {
                                            val intent = android.content.Intent(
                                                context,
                                                com.example.intellinotes.MedicalNoteDetailActivity::class.java
                                            )
                                            intent.putExtra("NOTE_ID", note.id)
                                            context.startActivity(intent)
                                        } else {
                                            viewModel.selectNote(note)
                                            isShowingDetail = true
                                        }
                                    }
                                )
                                1 -> RecordingScreen(
                                    viewModel = viewModel,
                                    onMicClick = onMicClick
                                )
                                2 -> SearchScreen(viewModel = viewModel)
                            }
                        }
                    }
                }
            }
        }
    }
}

// ── Drawer section label ──────────────────────────────────────────────────────
@Composable
fun DrawerSectionLabel(label: String) {
    Text(
        text = label.uppercase(),
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        color = Color.Gray,
        letterSpacing = 0.8.sp,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
    )
}

// ── Drawer nav item ───────────────────────────────────────────────────────────
@Composable
fun DrawerNavItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    tint: Color = Color(0xFF1A1A1A),
    onClick: () -> Unit
) {
    NavigationDrawerItem(
        icon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) Color(0xFF1565C0) else tint,
                modifier = Modifier.size(20.dp)
            )
        },
        label = {
            Text(
                text = label,
                fontSize = 14.sp,
                fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                color = if (selected) Color(0xFF1565C0) else tint
            )
        },
        selected = selected,
        onClick = onClick,
        colors = NavigationDrawerItemDefaults.colors(
            selectedContainerColor = Color(0xFFE3F2FD),
            unselectedContainerColor = Color.Transparent
        ),
        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
    )
}