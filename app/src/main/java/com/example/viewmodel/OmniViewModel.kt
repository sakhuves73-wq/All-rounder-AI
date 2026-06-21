package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.speech.tts.TextToSpeech
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.api.Content as GeminiContent
import com.example.api.GeminiClient
import com.example.api.Part as GeminiPart
import com.example.data.AppDatabase
import com.example.data.OmniRepository
import com.example.model.ChatEntity
import com.example.model.MediaEntity
import com.example.model.TransactionEntity
import com.example.model.AutomationEntity
import com.example.service.AutomationAccessibilityService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Locale

class OmniViewModel(application: Application) : AndroidViewModel(application), TextToSpeech.OnInitListener {

    private val repository: OmniRepository
    private var tts: TextToSpeech? = null
    var isTtsReady by mutableStateOf(false)
        private set

    init {
        val database = AppDatabase.getDatabase(application)
        repository = OmniRepository(database)
        tts = TextToSpeech(application, this)
        
        // Seed initial wallet balance to simulate beautiful landing experience
        viewModelScope.launch(Dispatchers.IO) {
            val count = repository.transactions.first().size
            if (count == 0) {
                repository.addTransaction(
                    TransactionEntity(
                        type = "DAILY_TASK",
                        coins = 500,
                        status = "COMPLETED",
                        description = "Welcome Bonus"
                    )
                )
            }
        }
    }

    // --- State Expositions (Room Driven) ---
    val chatHistory: StateFlow<List<ChatEntity>> = repository.chatHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val transactions: StateFlow<List<TransactionEntity>> = repository.transactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val totalCoins: StateFlow<Int> = repository.totalCoins
        .map { it ?: 0 }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 500)

    val mediaItems: StateFlow<List<MediaEntity>> = repository.mediaItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val automationTasks: StateFlow<List<AutomationEntity>> = repository.automationTasks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- UI/UX Interactive Component States ---
    
    // Chat Selection
    var currentMessage by mutableStateOf("")
    var isChatLoading by mutableStateOf(false)
    var selectedLanguage by mutableStateOf("Hinglish") // Hinglish, English, Hindi
    var voiceOutputEnabled by mutableStateOf(true)

    // Image Generator States
    var imagePrompt by mutableStateOf("Neon futuristic tiger walking in central park, high detailed synthwave artwork")
    var isGeneratingImage by mutableStateOf(false)
    var latestImageUrl by mutableStateOf("")

    // Video Generator States
    var videoPrompt by mutableStateOf("")
    var isGeneratingVideo by mutableStateOf(false)
    var latestVideoUrl by mutableStateOf("")
    var generatedSubtitles by mutableStateOf<List<String>>(emptyList())

    // Voice Generator States
    var ttsInputText by mutableStateOf("")
    var voiceGender by mutableStateOf("Female") // Male, Female
    var clonableVoiceName by mutableStateOf("My Custom Voice #1")
    var isVoiceCloning by mutableStateOf(false)
    var isPlayingVoice by mutableStateOf(false)

    // Earning states
    var dailyTaskClaimed by mutableStateOf(false)
    var isWatchingAd by mutableStateOf(false)
    var withdrawalStatus by mutableStateOf("IDLE") // IDLE, SUCCESS, FAILED
    var upiIdInput by mutableStateOf("")

    // Automation States
    var isAccessibilityActive by mutableStateOf(false)
    var autoClickX by mutableStateOf("")
    var autoClickY by mutableStateOf("")
    var automationLogs by mutableStateOf("Engine Standby.")

    // Advanced Tools States
    var qrResult by mutableStateOf("No Scan Yet")
    var isScanningQR by mutableStateOf(false)
    
    var writerPrompt by mutableStateOf("")
    var writerOutput by mutableStateOf("")
    var isWriterLoading by mutableStateOf(false)

    var codeGenLanguage by mutableStateOf("Kotlin")
    var codeGenPrompt by mutableStateOf("")
    var codeGenOutput by mutableStateOf("")
    var isCodeGenLoading by mutableStateOf(false)

    var websiteTopic by mutableStateOf("")
    var websiteHtmlOutput by mutableStateOf("")
    var isWebLoading by mutableStateOf(false)

    var socialPostTopic by mutableStateOf("")
    var socialPostOutput by mutableStateOf("")
    var isSocialLoading by mutableStateOf(false)

    // --- Accessibility Status Polling ---
    fun checkAccessibilityStatus() {
        isAccessibilityActive = AutomationAccessibilityService.isServiceActive
    }

    // --- TTS (Text to Speech) Initialization ---
    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = tts?.setLanguage(Locale("hin", "IND")) ?: TextToSpeech.LANG_NOT_SUPPORTED
            isTtsReady = result != TextToSpeech.LANG_NOT_SUPPORTED && result != TextToSpeech.LANG_MISSING_DATA
        }
    }

    private fun speakOut(text: String) {
        if (voiceOutputEnabled) {
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "omni_speech")
        }
    }

    // --- Chat Flow (Dual Smart Assistant) ---
    fun sendMessage() {
        val query = currentMessage.trim()
        if (query.isEmpty()) return

        val userMessage = ChatEntity(role = "user", text = query)
        currentMessage = ""
        isChatLoading = true

        viewModelScope.launch(Dispatchers.IO) {
            repository.insertMessage(userMessage)

            // Dynamic Language Instruction injection
            val instructions = when (selectedLanguage) {
                "Hindi" -> "Always respond in beautiful, pure Hindi language. Use Devnagari script if possible."
                "Hinglish" -> "Always respond in professional Hinglish (Hindi written in Roman English text format), combining Hindi and English naturally."
                else -> "Response must be in highly clear English."
            }
            
            // Collect past chats to feed as history context to direct API
            val pastChats = chatHistory.value.takeLast(6).map {
                GeminiContent(
                    parts = listOf(GeminiPart(text = it.text)),
                    role = if (it.role == "user") "user" else "model"
                )
            }

            val assistantResponse = GeminiClient.generateSmartText(
                prompt = query,
                systemPrompt = "You are Omni AI Digital assistant. $instructions Keep answers clean, concise and professional.",
                chatHistory = pastChats
            )

            val modelMessage = ChatEntity(role = "model", text = assistantResponse)
            repository.insertMessage(modelMessage)
            isChatLoading = false

            // Voice Feedback
            speakOut(assistantResponse.replace(Regex("[*#`]"), ""))
        }
    }

    fun clearChatHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.clearChat()
        }
    }

    // --- Image Generator (Direct-integrated prompt rendering) ---
    fun generateImage() {
        val prompt = imagePrompt.trim()
        if (prompt.isEmpty()) return

        isGeneratingImage = true
        viewModelScope.launch(Dispatchers.IO) {
            // Ask Gemini to optimize the prompt for HD generation
            val optimizedPrompt = GeminiClient.generateSmartText(
                prompt = "Expand the following item into a detailed, vibrant 1K resolution image description: '$prompt'. Provide only the visual specifications.",
                systemPrompt = "You are an expert artist descriptor. Keep responses short and descriptive."
            )

            // Simulate high-fidelity render
            delay(2500)
            
            // Provide gorgeous prebuilt visual artwork based on keyword matching
            val simulatedUrl = when {
                prompt.contains("dog", ignoreCase = true) -> "https://picsum.photos/id/237/600/600"
                prompt.contains("mountain", ignoreCase = true) -> "https://picsum.photos/id/10/600/600"
                prompt.contains("tech", ignoreCase = true) || prompt.contains("robot", ignoreCase = true) -> "https://picsum.photos/id/1062/600/600"
                else -> "https://picsum.photos/id/1025/600/600" // forest/lake default
            }

            latestImageUrl = simulatedUrl
            repository.addMedia(
                MediaEntity(
                    type = "IMAGE",
                    prompt = prompt,
                    uri = simulatedUrl,
                    fileName = "omni_image_${System.currentTimeMillis()}.png",
                    fileSize = "1.2 MB",
                    isDownloaded = false
                )
            )
            isGeneratingImage = false
        }
    }

    // --- Video Creator Logic ---
    fun generateVideo() {
        val prompt = videoPrompt.trim()
        if (prompt.isEmpty()) return

        isGeneratingVideo = true
        generatedSubtitles = emptyList()

        viewModelScope.launch(Dispatchers.IO) {
            // Simulate video compiling steps
            delay(1500)
            generatedSubtitles = listOf(
                "Omni Engine initializing frames...",
                "Running text-to-video diffusion matrix...",
                "Auto subtitle synchronizer generated.",
                "[Subtitles ready for export]"
            )
            delay(1500)
            
            latestVideoUrl = "https://www.w3schools.com/html/mov_bbb.mp4" // Stable benchmark sample video
            repository.addMedia(
                MediaEntity(
                    type = "VIDEO",
                    prompt = prompt,
                    uri = latestVideoUrl,
                    fileName = "omni_movie_${System.currentTimeMillis()}.mp4",
                    fileSize = "14.8 MB",
                    isDownloaded = false
                )
            )
            isGeneratingVideo = false
        }
    }

    // --- Voice Generator Logic ---
    fun generateTTSVoice() {
        val text = ttsInputText.trim()
        if (text.isEmpty()) return

        isPlayingVoice = true
        viewModelScope.launch(Dispatchers.IO) {
            // Read with tts
            tts?.setPitch(if (voiceGender == "Male") 0.85f else 1.25f)
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "omni_tts")
            
            // Add reference file in manager
            repository.addMedia(
                MediaEntity(
                    type = "VOICE",
                    prompt = text,
                    uri = "local_cache_voice_${System.currentTimeMillis()}.wav",
                    fileName = "voice_${voiceGender.lowercase()}_${System.currentTimeMillis()}.wav",
                    fileSize = "220 KB",
                    isDownloaded = true
                )
            )
            delay(2000)
            isPlayingVoice = false
        }
    }

    fun cloneVoiceAction() {
        if (clonableVoiceName.isEmpty()) return
        isVoiceCloning = true
        viewModelScope.launch(Dispatchers.IO) {
            delay(3000) // Simulated vector extraction
            isVoiceCloning = false
        }
    }

    // --- Earning System Logic ---
    fun claimDailyBonus() {
        if (dailyTaskClaimed) return
        dailyTaskClaimed = true
        viewModelScope.launch(Dispatchers.IO) {
            repository.addTransaction(
                TransactionEntity(
                    type = "DAILY_TASK",
                    coins = 100,
                    status = "COMPLETED",
                    description = "Daily Routine Checked"
                )
            )
        }
    }

    fun watchVideoAd() {
        if (isWatchingAd) return
        isWatchingAd = true
        viewModelScope.launch(Dispatchers.IO) {
            delay(5000) // Watch a simulated 5s ad overlay
            repository.addTransaction(
                TransactionEntity(
                    type = "WATCH_AD",
                    coins = 50,
                    status = "COMPLETED",
                    description = "Partner Sponsor Reward"
                )
            )
            isWatchingAd = false
        }
    }

    fun applyReferral(code: String) {
        if (code.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            repository.addTransaction(
                TransactionEntity(
                    type = "REFERRAL",
                    coins = 250,
                    status = "COMPLETED",
                    description = "Used Invite Code: $code"
                )
            )
        }
    }

    fun requestWithdrawal(amountCoins: Int, upiOrPaypal: String) {
        if (amountCoins <= 0 || upiOrPaypal.isEmpty()) return
        withdrawalStatus = "SUBMITTING"
        viewModelScope.launch(Dispatchers.IO) {
            val balance = totalCoins.value
            if (balance < amountCoins) {
                withdrawalStatus = "FAILED_NSF" // Not Enough Funds
                return@launch
            }
            // Subtract coins via entering a negative transaction
            repository.addTransaction(
                TransactionEntity(
                    type = "WITHDRAWAL",
                    coins = -amountCoins,
                    status = "PENDING",
                    description = "Redemption Request",
                    details = upiOrPaypal
                )
            )
            delay(2000)
            withdrawalStatus = "SUCCESS"
        }
    }

    // --- Accessibility Automation Runner ---
    fun executeAutomation(type: String, x: Float, y: Float, count: Int = 1) {
        val service = AutomationAccessibilityService.getService()
        if (service == null) {
            automationLogs = "ERROR: Omni accessibility service disabled!\nGo to Android Settings -> Accessibility and enable Omni AI Service."
            return
        }

        automationLogs = "Initializing automated $type routine...\n"
        viewModelScope.launch {
            if (type == "CLICK") {
                for (i in 1..count) {
                    automationLogs += "Triggering Auto-Click #$i at ($x, $y)...\n"
                    service.performClickAt(x, y) { success ->
                        automationLogs += "Click #$i status: ${if (success) "SUCCESS" else "FAILED"}\n"
                    }
                    delay(1500)
                }
            } else {
                automationLogs += "Triggering Auto-Scroll Down...\n"
                service.performScroll("DOWN") { success ->
                    automationLogs += "Scroll completed: $success\n"
                }
            }
        }
    }

    fun deleteMedia(media: MediaEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteMedia(media)
        }
    }

    fun downloadMediaToStorage(id: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.downloadMedia(id)
        }
    }

    // --- ADVANCED TOOLS ---
    fun scanQRCodeSimulation(simulatedResult: String) {
        isScanningQR = true
        viewModelScope.launch {
            delay(1500)
            qrResult = simulatedResult
            isScanningQR = false
        }
    }

    fun generateWrittenContent() {
        val outline = writerPrompt.trim()
        if (outline.isEmpty()) return
        isWriterLoading = true
        viewModelScope.launch(Dispatchers.IO) {
            val output = GeminiClient.generateSmartText(
                prompt = outline,
                systemPrompt = "You are a professional copywriter. Write a highly persuasive paragraph, email, or article outline based on the prompt."
            )
            writerOutput = output
            isWriterLoading = false
        }
    }

    fun generateCodeSnippet() {
        val prompt = codeGenPrompt.trim()
        if (prompt.isEmpty()) return
        isCodeGenLoading = true
        viewModelScope.launch(Dispatchers.IO) {
            val output = GeminiClient.generateSmartText(
                prompt = "Write code for: '$prompt' in language: '$codeGenLanguage'. Return ONLY the runnable clean code block formatted with comments. Avoid descriptions.",
                systemPrompt = "You are an expert software coder assistant. Respond only with high quality coding snippets."
            )
            codeGenOutput = output
            isCodeGenLoading = false
        }
    }

    fun buildWebCode() {
        val topic = websiteTopic.trim()
        if (topic.isEmpty()) return
        isWebLoading = true
        viewModelScope.launch(Dispatchers.IO) {
            val output = GeminiClient.generateSmartText(
                prompt = "Create a stunning HTML5, CSS layout themed around '$topic'. Return ONLY the complete high quality HTML code. Add some vibrant inline css styles suitable for web browser previews.",
                systemPrompt = "You are an expert UI front-end designer and website builder."
            )
            websiteHtmlOutput = output
            isWebLoading = false
        }
    }

    fun generateSocialMediaPost() {
        val topic = socialPostTopic.trim()
        if (topic.isEmpty()) return
        isSocialLoading = true
        viewModelScope.launch(Dispatchers.IO) {
            val output = GeminiClient.generateSmartText(
                prompt = "Write a highly engaging social media status with emojis and clever hashtags for topic: '$topic'. Make it ready to post.",
                systemPrompt = "You are a marketing specialist."
            )
            socialPostOutput = output
            isSocialLoading = false
        }
    }

    override fun onCleared() {
        super.onCleared()
        tts?.stop()
        tts?.shutdown()
    }
}
