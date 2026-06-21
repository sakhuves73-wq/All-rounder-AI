package com.example.ui

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.*
import androidx.compose.animation.core.spring
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.model.ChatEntity
import com.example.model.MediaEntity
import com.example.model.TransactionEntity
import com.example.model.AutomationEntity
import com.example.viewmodel.OmniViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class OmniTab(val title: String, val icon: ImageVector, val tag: String) {
    DASHBOARD("Dashboard", Icons.Default.Dashboard, "tab_dashboard"),
    CHAT("AI Chat", Icons.Default.Chat, "tab_chat"),
    MEDIA("Media Creator", Icons.Default.Palette, "tab_media"),
    FILE_MANAGER("Files", Icons.Default.Folder, "tab_files"),
    AUTOMATION("Automation", Icons.Default.Android, "tab_automation"),
    EARNINGS("Earnings", Icons.Default.MonetizationOn, "tab_earnings"),
    ADVANCED_TOOLS("Tools", Icons.Default.Build, "tab_tools")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(viewModel: OmniViewModel) {
    var activeTab by remember { mutableStateOf(OmniTab.DASHBOARD) }
    val context = LocalContext.current
    
    // Poll accessibility status on display
    LaunchedEffect(Unit) {
        while (true) {
            viewModel.checkAccessibilityStatus()
            delay(2000)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "SYSTEM STATUS",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFFA8C8FB),
                            letterSpacing = 1.2.sp
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Nova Intelligence",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 18.sp,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            // Green status dot
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF2EA043))
                            )
                        }
                    }
                },
                actions = {
                    // Header Wallet Balance Indicator
                    val coins by viewModel.totalCoins.collectAsStateWithLifecycle()
                    Surface(
                        onClick = { activeTab = OmniTab.EARNINGS },
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Paid,
                                contentDescription = "Coins",
                                tint = Color(0xFFF1C40F),
                                modifier = Modifier
                                    .size(20.dp)
                                    .padding(end = 4.dp)
                                )
                            Text(
                                text = "$coins CP",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                windowInsets = WindowInsets.navigationBars
            ) {
                OmniTab.values().forEach { tab ->
                    NavigationBarItem(
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        icon = { Icon(tab.icon, contentDescription = tab.title) },
                        label = { Text(tab.title, fontSize = 10.sp, maxLines = 1) },
                        modifier = Modifier.testTag(tab.tag)
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            AnimatedContent(
                targetState = activeTab,
                transitionSpec = {
                    fadeIn(animationSpec = spring()) togetherWith fadeOut(animationSpec = spring())
                },
                label = "TabTransition"
            ) { targetTab ->
                when (targetTab) {
                    OmniTab.DASHBOARD -> MainDashboardLayout(viewModel) { tab -> activeTab = tab }
                    OmniTab.CHAT -> ChatLayout(viewModel)
                    OmniTab.MEDIA -> MediaStudioLayout(viewModel)
                    OmniTab.FILE_MANAGER -> FileManagerLayout(viewModel)
                    OmniTab.AUTOMATION -> AutomationLayout(viewModel)
                    OmniTab.EARNINGS -> EarningsLayout(viewModel)
                    OmniTab.ADVANCED_TOOLS -> AdvancedToolsLayout(viewModel)
                }
            }
        }
    }
}

// ==========================================
// 1. DASHBOARD SCREEN LAYOUT
// ==========================================
@Composable
fun MainDashboardLayout(viewModel: OmniViewModel, onNavigate: (OmniTab) -> Unit) {
    val coins by viewModel.totalCoins.collectAsStateWithLifecycle()
    val isAutomatedActive = viewModel.isAccessibilityActive
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Dynamic Banner with Image Generation Skill principles
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp),
                shape = RoundedCornerShape(24.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    // Modern abstract technical design drawn behind
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .drawBehind {
                                val brush = Brush.linearGradient(
                                    colors = listOf(Color(0xFF004A77), Color(0xFF003151)),
                                    start = Offset(0f, 0f),
                                    end = Offset(size.width, size.height)
                                )
                                drawRect(brush)
                            }
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "Next-Gen AI Workspace",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Text(
                            text = "Automation, Media Synthesis & Smart Earning",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }
        }

        // Operational Overview Stats Widgets
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Icon(Icons.Default.MonetizationOn, "Coins", tint = Color(0xFFECB22E))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Wallet Balance", fontSize = 12.sp, color = Color.Gray)
                        Text("$coins CP", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Icon(
                            Icons.Default.Android, 
                            "Automation", 
                            tint = if (isAutomatedActive) Color(0xFF2EA043) else Color(0xFFFF7B72)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Task Automation", fontSize = 12.sp, color = Color.Gray)
                        Text(
                            text = if (isAutomatedActive) "ACTIVE" else "STANDBY",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isAutomatedActive) Color(0xFF2EA043) else Color(0xFFFF7B72)
                        )
                    }
                }
            }
        }

        // Quick Launch Deck Grid
        item {
            Text("Power Functions", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DashboardActionItem(
                    title = "Interactive GPT Chat Assistant",
                    description = "Voice enabled Hinglish, Hindi and English companion.",
                    icon = Icons.Default.Chat,
                    accentColor = Color(0xFF58A6FF)
                ) { onNavigate(OmniTab.CHAT) }

                DashboardActionItem(
                    title = "Media Synthesis Engines",
                    description = "Write prompts to synthesize HD pictures, short video scripts, or voice clone cloning profiles.",
                    icon = Icons.Default.Palette,
                    accentColor = Color(0xFF00FFC4)
                ) { onNavigate(OmniTab.MEDIA) }

                DashboardActionItem(
                    title = "Simulated Task Automation Rules",
                    description = "Configure auto clicks or coordinates scrolls routines securely.",
                    icon = Icons.Default.Build,
                    accentColor = Color(0xFFFF7B72)
                ) { onNavigate(OmniTab.AUTOMATION) }

                DashboardActionItem(
                    title = "Offline Storage Manager",
                    description = "Manage media creations and local downloadable items.",
                    icon = Icons.Default.Folder,
                    accentColor = Color(0xFFECB22E)
                ) { onNavigate(OmniTab.FILE_MANAGER) }
            }
        }
    }
}

@Composable
fun DashboardActionItem(
    title: String,
    description: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = accentColor.copy(alpha = 0.15f),
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = title, tint = accentColor)
                }
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(
                    description, 
                    fontSize = 11.sp, 
                    color = Color.Gray, 
                    maxLines = 2, 
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 14.sp
                )
            }
            Icon(Icons.Default.ChevronRight, "Navigate", tint = Color.Gray)
        }
    }
}


// ==========================================
// 2. AI CHAT ASSISTANT
// ==========================================
@Composable
fun ChatLayout(viewModel: OmniViewModel) {
    val chatHistory by viewModel.chatHistory.collectAsStateWithLifecycle()
    val isChatLoading = viewModel.isChatLoading
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    // Voice to Text launcher integration using Standard Android Recognizer
    val speechRecognizerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
        onResult = { result ->
            val data = result.data
            val results = data?.getStringArrayListExtra(android.speech.RecognizerIntent.EXTRA_RESULTS)
            val spokenText = results?.firstOrNull()
            if (!spokenText.isNullOrEmpty()) {
                viewModel.currentMessage = spokenText
            }
        }
    )

    Column(modifier = Modifier.fillMaxSize()) {
        // Upper Language & TTS Control Shelf
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Language selection pills
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Hinglish", "Hindi", "English").forEach { lang ->
                        val selected = viewModel.selectedLanguage == lang
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.selectedLanguage = lang },
                            label = { Text(lang, fontSize = 11.sp) }
                        )
                    }
                }
                
                // Voice Speaker toggler
                IconButton(onClick = { viewModel.voiceOutputEnabled = !viewModel.voiceOutputEnabled }) {
                    Icon(
                        imageVector = if (viewModel.voiceOutputEnabled) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                        contentDescription = "Voice Output",
                        tint = if (viewModel.voiceOutputEnabled) MaterialTheme.colorScheme.primary else Color.Gray
                    )
                }
            }
        }

        // Messages scrolling log
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            if (chatHistory.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 80.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Default.ChatBubbleOutline, 
                            "Empty Chat", 
                            tint = Color.Gray, 
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "No messages yet.\nAsk me questions in English, Hindi (~नमस्ते), or Hinglish!",
                            color = Color.Gray,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                items(chatHistory) { msg ->
                    val isUser = msg.role == "user"
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart
                    ) {
                        Surface(
                            shape = RoundedCornerShape(
                                topStart = 16.dp,
                                topEnd = 16.dp,
                                bottomStart = if (isUser) 16.dp else 4.dp,
                                bottomEnd = if (isUser) 4.dp else 16.dp
                            ),
                            color = if (isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.widthIn(max = 280.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = msg.text,
                                    color = if (isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }
            }
            if (isChatLoading) {
                item {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 1.5.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Omni Assistant typing...", fontSize = 11.sp, color = Color.Gray)
                    }
                }
            }
        }

        // Lower Message input pad
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shadowElevation = 8.dp,
            color = MaterialTheme.colorScheme.surface
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp)
                    .windowInsetsPadding(WindowInsets.navigationBars),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Speech Input Mic Button
                IconButton(onClick = {
                    val intent = android.content.Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                        putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL, android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
                        putExtra(android.speech.RecognizerIntent.EXTRA_PROMPT, "Boliye, main sun raha hu...")
                    }
                    try {
                        speechRecognizerLauncher.launch(intent)
                    } catch (e: Exception) {
                        Toast.makeText(context, "Voice input not supported on this device", Toast.LENGTH_SHORT).show()
                    }
                }) {
                    Icon(Icons.Default.Mic, "Speech Input", tint = MaterialTheme.colorScheme.primary)
                }

                TextField(
                    value = viewModel.currentMessage,
                    onValueChange = { viewModel.currentMessage = it },
                    placeholder = { Text("Ask Omni...", fontSize = 13.sp) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_input"),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent
                    ),
                    maxLines = 3
                )

                // Send Button
                IconButton(
                    onClick = { viewModel.sendMessage() },
                    enabled = viewModel.currentMessage.isNotBlank() && !isChatLoading,
                    modifier = Modifier.testTag("submit_button")
                ) {
                    Icon(
                        Icons.Default.Send, 
                        "Send", 
                        tint = if (viewModel.currentMessage.isNotBlank()) MaterialTheme.colorScheme.primary else Color.Gray
                    )
                }
            }
        }
    }
}


// ==========================================
// 3. AI MEDIA CREATOR & STUDIO (Image/Video/Voice)
// ==========================================
@Composable
fun MediaStudioLayout(viewModel: OmniViewModel) {
    var selectedStudioTab by remember { mutableStateOf("IMAGE") } // IMAGE, VIDEO, VOICE

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(
            selectedTabIndex = when (selectedStudioTab) {
                "IMAGE" -> 0
                "VIDEO" -> 1
                else -> 2
            },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Tab(
                selected = selectedStudioTab == "IMAGE",
                onClick = { selectedStudioTab = "IMAGE" },
                text = { Text("Image Generator", fontSize = 12.sp) }
            )
            Tab(
                selected = selectedStudioTab == "VIDEO",
                onClick = { selectedStudioTab = "VIDEO" },
                text = { Text("Video Creator", fontSize = 12.sp) }
            )
            Tab(
                selected = selectedStudioTab == "VOICE",
                onClick = { selectedStudioTab = "VOICE" },
                text = { Text("Voice Synth", fontSize = 12.sp) }
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            when (selectedStudioTab) {
                "IMAGE" -> ImageGenLayout(viewModel)
                "VIDEO" -> VideoCreatorLayout(viewModel)
                "VOICE" -> VoiceGenLayout(viewModel)
            }
        }
    }
}

@Composable
fun ImageGenLayout(viewModel: OmniViewModel) {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("AI HD Image Engine", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        
        OutlinedTextField(
            value = viewModel.imagePrompt,
            onValueChange = { viewModel.imagePrompt = it },
            label = { Text("Art Prompt description") },
            modifier = Modifier.fillMaxWidth(),
            maxLines = 4
        )

        Button(
            onClick = { viewModel.generateImage() },
            modifier = Modifier.fillMaxWidth(),
            enabled = !viewModel.isGeneratingImage
        ) {
            if (viewModel.isGeneratingImage) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White)
                Spacer(modifier = Modifier.width(10.dp))
                Text("Synthesizing Canvas...")
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.PhotoLibrary, "Synthesize")
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Generate HD Art")
                }
            }
        }

        // Preview Render Area
        if (viewModel.latestImageUrl.isNotEmpty()) {
            Text("Latest Generated Artwork", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    AsyncImage(
                        model = viewModel.latestImageUrl,
                        contentDescription = "Latest Generated Image",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    
                    // Saving parameters overlay
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth(),
                        color = Color.Black.copy(alpha = 0.6f)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("omni_art_1080p.png", color = Color.White, fontSize = 12.sp)
                            IconButton(onClick = {
                                Toast.makeText(context, "Saved mock rendering to local downloads gallery successfully!", Toast.LENGTH_LONG).show()
                            }) {
                                Icon(Icons.Default.Save, "Save to Gallery", tint = Color.White)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun VideoCreatorLayout(viewModel: OmniViewModel) {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("AI Cinematic Video & Auto Subtitles Engine", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

        OutlinedTextField(
            value = viewModel.videoPrompt,
            onValueChange = { viewModel.videoPrompt = it },
            placeholder = { Text("A red Ferrari racing under neon rainy city sky, drone overhead, 4k ultra realistic.") },
            label = { Text("Video Action Prompt") },
            modifier = Modifier.fillMaxWidth(),
            maxLines = 3
        )

        Button(
            onClick = { viewModel.generateVideo() },
            modifier = Modifier.fillMaxWidth(),
            enabled = !viewModel.isGeneratingVideo
        ) {
            if (viewModel.isGeneratingVideo) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White)
                Spacer(modifier = Modifier.width(10.dp))
                Text("Rendering Video Frames (Veo Fast)...")
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.MovieCreation, "Generate")
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Synthesize Action Video")
                }
            }
        }

        // Subtitles Real-time tracking Console log
        if (viewModel.generatedSubtitles.isNotEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("Auto Subtitle Synchronizer Status:", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    viewModel.generatedSubtitles.forEach { sub ->
                        Text(sub, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        // Preview Video Area using Android Native Media Player or Simulation
        if (viewModel.latestVideoUrl.isNotEmpty()) {
            Text("Cinematic Output Render (Full HD)", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Black)
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.PlayCircleFilled, "Play Video", tint = Color.White, modifier = Modifier.size(64.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(viewModel.videoPrompt.ifEmpty { "Ferrari Neon Street" }, color = Color.White, fontSize = 12.sp, maxLines = 1)
                        Text("[Auto Subtitles On]", color = Color.Green, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }

                    // Direct Download controller
                    IconButton(
                        onClick = {
                            Toast.makeText(context, "Direct download started. File package saved inside Internal Storage -> Downloads folder.", Toast.LENGTH_LONG).show()
                        },
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                    ) {
                        Icon(Icons.Default.Download, "Download", tint = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
fun VoiceGenLayout(viewModel: OmniViewModel) {
    var activeSubOption by remember { mutableStateOf("TTS") } // TTS or CLONE
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { activeSubOption = "TTS" },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (activeSubOption == "TTS") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = if (activeSubOption == "TTS") MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            ) {
                Text("Text To Speech")
            }
            Button(
                onClick = { activeSubOption = "CLONE" },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (activeSubOption == "CLONE") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = if (activeSubOption == "CLONE") MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            ) {
                Text("Voice Clone")
            }
        }

        if (activeSubOption == "TTS") {
            Text("Voice Synthesis Engine", fontWeight = FontWeight.Bold)
            OutlinedTextField(
                value = viewModel.ttsInputText,
                onValueChange = { viewModel.ttsInputText = it },
                label = { Text("Generate Speech text inputs") },
                placeholder = { Text("Namaste! Swagat hai aapka instant AI Voice assistant mein.") },
                modifier = Modifier.fillMaxWidth(),
                maxLines = 3
            )

            Text("Selected Voice Gender Model:", fontSize = 12.sp, color = Color.Gray)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                listOf("Male", "Female").forEach { gender ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(
                            selected = viewModel.voiceGender == gender,
                            onClick = { viewModel.voiceGender = gender }
                        )
                        Text(gender, fontSize = 12.sp)
                    }
                }
            }

            Button(
                onClick = { viewModel.generateTTSVoice() },
                modifier = Modifier.fillMaxWidth(),
                enabled = !viewModel.isPlayingVoice
            ) {
                if (viewModel.isPlayingVoice) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Speaking aloud...")
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.VolumeUp, "Speak")
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Synthesize & Play Speech")
                    }
                }
            }
        } else {
            // Voice cloning interface
            Text("AI Voice Cloning Room", fontWeight = FontWeight.Bold)
            Text("Import 10 seconds of clear recorded mic audio to clone dynamic sound vocal vectors instantly.", fontSize = 12.sp, color = Color.Gray)

            OutlinedTextField(
                value = viewModel.clonableVoiceName,
                onValueChange = { viewModel.clonableVoiceName = it },
                label = { Text("Custom cloned speaker identification name") },
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = { viewModel.cloneVoiceAction() },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary),
                enabled = !viewModel.isVoiceCloning
            ) {
                if (viewModel.isVoiceCloning) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Extracting Vocal Vectors...")
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.MicNone, "Mic")
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Simulate Cloned Input Record")
                    }
                }
            }
        }
    }
}


// ==========================================
// 4. STORAGE & FILE MANAGER LAYOUT (Offline manager)
// ==========================================
@Composable
fun FileManagerLayout(viewModel: OmniViewModel) {
    val mediaItems by viewModel.mediaItems.collectAsStateWithLifecycle()
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("File Explorer & Download Manager", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            // Simulates creating a new file layout
            IconButton(onClick = {
                Toast.makeText(context, "Scanning local memory for new media files completed successfully!", Toast.LENGTH_SHORT).show()
            }) {
                Icon(Icons.Default.Refresh, "Refresh Directory")
            }
        }

        if (mediaItems.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 80.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Default.FolderOpen, "Empty Explorer", tint = Color.Gray, modifier = Modifier.size(64.dp))
                Spacer(modifier = Modifier.height(12.dp))
                Text("No files downloaded yet.\nUse Media creator engines to generate some!", color = Color.Gray, fontSize = 12.sp, textAlign = TextAlign.Center)
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(mediaItems) { item ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = when (item.type) {
                                    "IMAGE" -> Icons.Default.Image
                                    "VIDEO" -> Icons.Default.VideoFile
                                    "VOICE" -> Icons.Default.Hearing
                                    else -> Icons.Default.InsertDriveFile
                                },
                                contentDescription = "File Type",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.fileName, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(item.fileSize, fontSize = 11.sp, color = Color.Gray)
                                    Text("•", fontSize = 11.sp, color = Color.Gray)
                                    Text(item.type, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                }
                            }
                            // Delete button
                            IconButton(onClick = { viewModel.deleteMedia(item) }) {
                                Icon(Icons.Default.Delete, "Delete", tint = Color.Red.copy(alpha = 0.7f))
                            }
                        }
                    }
                }
            }
        }
    }
}


// ==========================================
// 5. SCREEN AUTOMATION AGENT
// ==========================================
@Composable
fun AutomationLayout(viewModel: OmniViewModel) {
    val context = LocalContext.current
    val isServiceActive = viewModel.isAccessibilityActive

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("AI Robotic Screen Automation Agent", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

        // Accessibility Settings Guide Warning Banner
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = if (isServiceActive) Color(0xFF2EA043).copy(alpha = 0.15f) else Color(0xFFFF7B72).copy(alpha = 0.15f)
            ),
            border = BorderStroke(1.dp, if (isServiceActive) Color(0xFF2EA043) else Color(0xFFFF7B72))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (isServiceActive) Icons.Default.CheckCircle else Icons.Default.Warning,
                        contentDescription = "Status",
                        tint = if (isServiceActive) Color(0xFF2EA043) else Color(0xFFFF7B72)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isServiceActive) "Omni Automation Service Active" else "Service Authorization Missing",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = if (isServiceActive) Color(0xFF2EA043) else Color(0xFFFF7B72)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (isServiceActive) {
                        "Accessibility core handles custom scripting clicks and scrolls cleanly. Trigger automation rules below."
                    } else {
                        "Omni AI needs Accessibility Authorization to perform automated gestures (Clicks & Scrolls) on your screen.\n\n👉 Go to Settings -> Accessibility -> Installed Services -> Turn on 'Omni AI'"
                    },
                    fontSize = 11.sp
                )
                if (!isServiceActive) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            val intent = android.content.Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)
                            context.startActivity(intent)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF7B72))
                    ) {
                        Text("Authorise Service in Settings", fontSize = 11.sp, color = Color.White)
                    }
                }
            }
        }

        // Click script setting layout
        Text("Routines Configurator", fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Task: Automated Clicker", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = viewModel.autoClickX,
                        onValueChange = { viewModel.autoClickX = it },
                        label = { Text("X Coordinate", fontSize = 10.sp) },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    OutlinedTextField(
                        value = viewModel.autoClickY,
                        onValueChange = { viewModel.autoClickY = it },
                        label = { Text("Y Coordinate", fontSize = 10.sp) },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }
                
                Button(
                    onClick = {
                        val posX = viewModel.autoClickX.toFloatOrNull() ?: 360f
                        val posY = viewModel.autoClickY.toFloatOrNull() ?: 640f
                        viewModel.executeAutomation("CLICK", posX, posY, 1)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Trigger Robotic Click Simulation")
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Task: Automated Content Scroll Down", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Button(
                    onClick = {
                        viewModel.executeAutomation("SCROLL", 0f, 0f, 1)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Trigger Robotic Screen Scroll")
                }
            }
        }

        // Live Log Terminal
        Text("Console Activity Log", fontWeight = FontWeight.Bold, fontSize = 12.sp)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp),
            shape = RoundedCornerShape(8.dp),
            color = Color.Black
        ) {
            LazyColumn(modifier = Modifier.padding(8.dp)) {
                item {
                    Text(
                        text = viewModel.automationLogs,
                        color = Color.Green,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                    )
                }
            }
        }
    }
}


// ==========================================
// 6. EARNING SYSTEM WORKSPACE
// ==========================================
@Composable
fun EarningsLayout(viewModel: OmniViewModel) {
    val coins by viewModel.totalCoins.collectAsStateWithLifecycle()
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var isReferralCodeUsed by remember { mutableStateOf(false) }
    var referralInputText by remember { mutableStateOf("") }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Vault Score
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("YOUR TOTAL EARNINGS", fontSize = 12.sp, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f))
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Paid, "Coins", tint = Color(0xFFECB22E), modifier = Modifier.size(32.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("$coins Coins", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
                Spacer(modifier = Modifier.height(4.dp))
                val rupeeEquivalent = coins / 100.0
                Text("Estimated Value: ₹$rupeeEquivalent INR", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
        }

        // Action claim cards
        Text("Daily Earning Tasks", fontWeight = FontWeight.Bold, fontSize = 14.sp)

        // 1. Daily checkin card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Daily Login Bonus", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text("+100 Coins reward", fontSize = 11.sp, color = Color.Gray)
                }
                Button(
                    onClick = { viewModel.claimDailyBonus() },
                    enabled = !viewModel.dailyTaskClaimed
                ) {
                    Text(if (viewModel.dailyTaskClaimed) "Claimed" else "Check In")
                }
            }
        }

        // 2. Watch Ad card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Watch Video Sponsor Ad", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text("+50 Coins reward", fontSize = 11.sp, color = Color.Gray)
                }
                Button(
                    onClick = { viewModel.watchVideoAd() },
                    enabled = !viewModel.isWatchingAd
                ) {
                    if (viewModel.isWatchingAd) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White)
                    } else {
                        Text("Watch Ad")
                    }
                }
            }
        }

        // Referral Box
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Referral System", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text("Enter referral invite code to acquire instant +250 Coins balance bonus immediately", fontSize = 11.sp, color = Color.Gray)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = referralInputText,
                        onValueChange = { referralInputText = it },
                        placeholder = { Text("Invite Code e.g OMNI999") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    Button(
                        onClick = {
                            viewModel.applyReferral(referralInputText)
                            isReferralCodeUsed = true
                            referralInputText = ""
                        },
                        enabled = referralInputText.isNotBlank() && !isReferralCodeUsed
                    ) {
                        Text("Apply")
                    }
                }
            }
        }

        // Withdrawal Panel
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Instant Withdrawal Panel", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text("Submit withdrawal directly using UPI (VPA) address or PayPal account. (Minimum: 2000 Coins)", fontSize = 11.sp, color = Color.Gray)

                OutlinedTextField(
                    value = viewModel.upiIdInput,
                    onValueChange = { viewModel.upiIdInput = it },
                    placeholder = { Text("e.g. name@upi or email@paypal.com") },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Transfer Coordinates") }
                )

                Button(
                    onClick = {
                        val toWithdraw = if (coins >= 2000) 2000 else coins
                        viewModel.requestWithdrawal(toWithdraw, viewModel.upiIdInput)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF1C40F), contentColor = Color.Black),
                    enabled = viewModel.upiIdInput.isNotBlank() && coins >= 2000
                ) {
                    Text("Request Secure Withdrawal (2000 CP)")
                }

                if (viewModel.withdrawalStatus == "SUCCESS") {
                    Text("✓ Withdrawal requested submitted successfully! Pending approval (ETA 12H).", color = Color(0xFF2EA043), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Ledger History
        Text("Transaction History", fontWeight = FontWeight.Bold, fontSize = 13.sp)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            transactions.take(5).forEach { ledger ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(ledger.description, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text(ledger.type, fontSize = 10.sp, color = Color.Gray)
                        }
                        Text(
                            text = if (ledger.coins >= 0) "+${ledger.coins} CP" else "${ledger.coins} CP",
                            color = if (ledger.coins >= 0) Color(0xFF2EA043) else Color.Red,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }
    }
}


// ==========================================
// 7. ADVANCED TOOLS WORKSPACE
// ==========================================
@Composable
fun AdvancedToolsLayout(viewModel: OmniViewModel) {
    var activeSubTool by remember { mutableStateOf("QR") } // QR, WRITER, CODE, WEB, SOCIAL
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    Column(modifier = Modifier.fillMaxSize()) {
        ScrollableTabRow(
            selectedTabIndex = when (activeSubTool) {
                "QR" -> 0
                "WRITER" -> 1
                "CODE" -> 2
                "WEB" -> 3
                else -> 4
            },
            containerColor = MaterialTheme.colorScheme.surface,
            edgePadding = 8.dp
        ) {
            Tab(selected = activeSubTool == "QR", onClick = { activeSubTool = "QR" }, text = { Text("QR Scanner", fontSize = 12.sp) })
            Tab(selected = activeSubTool == "WRITER", onClick = { activeSubTool = "WRITER" }, text = { Text("Writer", fontSize = 12.sp) })
            Tab(selected = activeSubTool == "CODE", onClick = { activeSubTool = "CODE" }, text = { Text("Code Gen", fontSize = 12.sp) })
            Tab(selected = activeSubTool == "WEB", onClick = { activeSubTool = "WEB" }, text = { Text("Web Builder", fontSize = 12.sp) })
            Tab(selected = activeSubTool == "SOCIAL", onClick = { activeSubTool = "SOCIAL" }, text = { Text("Social Post", fontSize = 12.sp) })
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            when (activeSubTool) {
                "QR" -> QRScannerWorkspace(viewModel)
                "WRITER" -> AIWriterWorkspace(viewModel)
                "CODE" -> AICodeGenWorkspace(viewModel)
                "WEB" -> WebsiteBuilderWorkspace(viewModel)
                "SOCIAL" -> SocialPostWorkspace(viewModel)
            }
        }
    }
}

@Composable
fun QRScannerWorkspace(viewModel: OmniViewModel) {
    val context = LocalContext.current
    var hasCameraPermission by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted -> hasCameraPermission = granted }
    )

    LaunchedEffect(Unit) {
        permissionLauncher.launch(Manifest.permission.CAMERA)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("AI Augmented QR Code Reader", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

        if (hasCameraPermission) {
            // Live camera view preview wrapper
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        val previewView = PreviewView(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                        }
                        val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                        cameraProviderFuture.addListener({
                            val cameraProvider = cameraProviderFuture.get()
                            val preview = Preview.Builder().build().also {
                                it.setSurfaceProvider(previewView.surfaceProvider)
                            }
                            val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
                            try {
                                cameraProvider.unbindAll()
                                cameraProvider.bindToLifecycle(
                                    ctx as androidx.lifecycle.LifecycleOwner,
                                    cameraSelector,
                                    preview
                                )
                            } catch (e: Exception) {
                                e.printStackTrace()
                            }
                        }, ContextCompat.getMainExecutor(ctx))
                        
                        previewView
                    }
                )
            }
        } else {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Camera Authorization Required", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }) {
                            Text("Request Permission", fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = { viewModel.scanQRCodeSimulation("https://omni-ai.io/join/referral_999") },
                modifier = Modifier.weight(1f),
                enabled = !viewModel.isScanningQR
            ) {
                Text("Analyze Code Frame")
            }
        }

        if (viewModel.isScanningQR) {
            CircularProgressIndicator()
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("SCANNED DECODED VALUE", fontSize = 10.sp, color = Color.Gray, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        viewModel.qrResult, 
                        fontWeight = FontWeight.Bold, 
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val clip = ClipData.newPlainText("Decoded QR", viewModel.qrResult)
                        clipboard.setPrimaryClip(clip)
                        Toast.makeText(context, "Copied qr code successfully!", Toast.LENGTH_SHORT).show()
                    }) {
                        Icon(Icons.Default.ContentCopy, "Copy")
                    }
                }
            }
        }
    }
}

@Composable
fun AIWriterWorkspace(viewModel: OmniViewModel) {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("AI Smart Written Copywriter", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        OutlinedTextField(
            value = viewModel.writerPrompt,
            onValueChange = { viewModel.writerPrompt = it },
            placeholder = { Text("Write a professional apology email to clients for minor service maintenance delay") },
            label = { Text("Topic or Briefing Instructions") },
            modifier = Modifier.fillMaxWidth(),
            maxLines = 3
        )

        Button(
            onClick = { viewModel.generateWrittenContent() },
            modifier = Modifier.fillMaxWidth(),
            enabled = !viewModel.isWriterLoading && viewModel.writerPrompt.isNotBlank()
        ) {
            if (viewModel.isWriterLoading) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White)
            } else {
                Text("Generate Copies")
            }
        }

        if (viewModel.writerOutput.isNotEmpty()) {
            Text("Suggested Copywriter Matches", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(viewModel.writerOutput, fontSize = 12.sp, lineHeight = 16.sp)
                    Spacer(modifier = Modifier.height(10.dp))
                    IconButton(
                        onClick = {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cb.setPrimaryClip(ClipData.newPlainText("Copied Text", viewModel.writerOutput))
                            Toast.makeText(context, "Copied content writer", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Icon(Icons.Default.ContentCopy, "Copy text output")
                    }
                }
            }
        }
    }
}

@Composable
fun AICodeGenWorkspace(viewModel: OmniViewModel) {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("AI Smart Code & Program Synthesizer", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Kotlin", "HTML/CSS", "Python", "SQL").forEach { lang ->
                FilterChip(
                    selected = viewModel.codeGenLanguage == lang,
                    onClick = { viewModel.codeGenLanguage = lang },
                    label = { Text(lang) }
                )
            }
        }

        OutlinedTextField(
            value = viewModel.codeGenPrompt,
            onValueChange = { viewModel.codeGenPrompt = it },
            placeholder = { Text("An algorithm to sort list of users based on daily coins ledger descending") },
            label = { Text("Developer task description") },
            modifier = Modifier.fillMaxWidth(),
            maxLines = 3
        )

        Button(
            onClick = { viewModel.generateCodeSnippet() },
            modifier = Modifier.fillMaxWidth(),
            enabled = !viewModel.isCodeGenLoading && viewModel.codeGenPrompt.isNotBlank()
        ) {
            if (viewModel.isCodeGenLoading) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White)
            } else {
                Text("Compile Snippet")
            }
        }

        if (viewModel.codeGenOutput.isNotEmpty()) {
            Text("Engine Code Compiler Output", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                color = Color.Black
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        viewModel.codeGenOutput, 
                        color = Color.Green, 
                        fontSize = 11.sp,
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    IconButton(
                        onClick = {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cb.setPrimaryClip(ClipData.newPlainText("Generated Code", viewModel.codeGenOutput))
                            Toast.makeText(context, "Copied snippet successfully!", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Icon(Icons.Default.ContentCopy, "Copy code output", tint = Color.LightGray)
                    }
                }
            }
        }
    }
}

@Composable
fun WebsiteBuilderWorkspace(viewModel: OmniViewModel) {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("AI Instant Website Layout Generator", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

        OutlinedTextField(
            value = viewModel.websiteTopic,
            onValueChange = { viewModel.websiteTopic = it },
            placeholder = { Text("A tech startup single page portfolio representing cloud storage automation") },
            label = { Text("Website Theme topic") },
            modifier = Modifier.fillMaxWidth(),
            maxLines = 3
        )

        Button(
            onClick = { viewModel.buildWebCode() },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary, contentColor = Color.Black),
            enabled = !viewModel.isWebLoading && viewModel.websiteTopic.isNotBlank()
        ) {
            if (viewModel.isWebLoading) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.Black)
            } else {
                Text("Generate Website Template")
            }
        }

        if (viewModel.websiteHtmlOutput.isNotEmpty()) {
            Text("Generated HTML Output Preview", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                color = Color(0xFF1E1E1E)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        viewModel.websiteHtmlOutput, 
                        color = Color(0xFFE3C878), 
                        fontSize = 10.sp,
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                        maxLines = 15,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    IconButton(
                        onClick = {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cb.setPrimaryClip(ClipData.newPlainText("Web HTML", viewModel.websiteHtmlOutput))
                            Toast.makeText(context, "Website layout code copied instantly!", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Icon(Icons.Default.ContentCopy, "Copy index.html Output", tint = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
fun SocialPostWorkspace(viewModel: OmniViewModel) {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("AI High Engagement Social Post Synthesizer", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

        OutlinedTextField(
            value = viewModel.socialPostTopic,
            onValueChange = { viewModel.socialPostTopic = it },
            placeholder = { Text("We just launched Omni AI! A robotic digital Android assistant with daily task rewards.") },
            modifier = Modifier.fillMaxWidth(),
            maxLines = 3,
            label = { Text("Post Campaign Theme") }
        )

        Button(
            onClick = { viewModel.generateSocialMediaPost() },
            modifier = Modifier.fillMaxWidth(),
            enabled = !viewModel.isSocialLoading && viewModel.socialPostTopic.isNotBlank()
        ) {
            if (viewModel.isSocialLoading) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White)
            } else {
                Text("Generate Social Media post")
            }
        }

        if (viewModel.socialPostOutput.isNotEmpty()) {
            Text("Recommended High Engagement Output", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(viewModel.socialPostOutput, fontSize = 12.sp, lineHeight = 16.sp)
                    Spacer(modifier = Modifier.height(10.dp))
                    IconButton(
                        onClick = {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cb.setPrimaryClip(ClipData.newPlainText("Social Media", viewModel.socialPostOutput))
                            Toast.makeText(context, "Post template copied successfully!", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Icon(Icons.Default.ContentCopy, "Copy post output")
                    }
                }
            }
        }
    }
}
