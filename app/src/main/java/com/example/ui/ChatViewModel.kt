package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.database.ChatDatabase
import com.example.data.database.ChatMessageEntity
import com.example.data.database.ChatSessionEntity
import com.example.data.repository.ChatRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import java.io.InputStream

class ChatViewModel(
    private val application: Application,
    private val repository: ChatRepository
) : AndroidViewModel(application) {

    // Theme state (default to true for premium black & green)
    var isDarkTheme by mutableStateOf(true)
        private set

    // Active session selection
    var activeSessionId by mutableStateOf<Long?>(null)
        private set

    // Selected image attachment for current input
    var selectedImageUri by mutableStateOf<Uri?>(null)
        private set
    var selectedImageBase64 by mutableStateOf<String?>(null)
        private set
    var selectedImageMimeType by mutableStateOf<String?>(null)
        private set

    // API Loading / Typing animation state
    var isLoading by mutableStateOf(false)
        private set

    // Speech-to-text triggering event
    private val _speechToTextEvent = MutableSharedFlow<Unit>()
    val speechToTextEvent = _speechToTextEvent.asSharedFlow()

    // Voice Output state
    var isTtsEnabled by mutableStateOf(true)

    // Current screen navigation state
    var currentScreen by mutableStateOf(Screen.Splash)

    // Search queries in chat history
    var searchQuery by mutableStateOf("")
        private set

    // Observe all chat sessions from Room
    val sessions: StateFlow<List<ChatSessionEntity>> = repository.allSessions
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Dynamic message list for the selected session
    @OptIn(ExperimentalCoroutinesApi::class)
    val activeMessages: StateFlow<List<ChatMessageEntity>> = snapshotFlow { activeSessionId }
        .flatMapLatest { sessionId ->
            if (sessionId != null) {
                repository.getMessagesForSession(sessionId)
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Search results in history
    @OptIn(ExperimentalCoroutinesApi::class)
    val searchResults: StateFlow<List<ChatMessageEntity>> = snapshotFlow { searchQuery }
        .flatMapLatest { query ->
            if (query.trim().length >= 2) {
                repository.searchMessages(query)
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // TTS voice language selected ("en", "hi", "ur")
    var ttsLanguage by mutableStateOf("en")

    init {
        // Initialize active session on launch if available
        viewModelScope.launch {
            sessions.collectLatest { list ->
                if (activeSessionId == null && list.isNotEmpty()) {
                    activeSessionId = list.first().id
                }
            }
        }
    }

    fun toggleTheme() {
        isDarkTheme = !isDarkTheme
    }

    fun navigateTo(screen: Screen) {
        currentScreen = screen
    }

    fun selectSession(sessionId: Long) {
        activeSessionId = sessionId
    }

    fun createNewChat() {
        viewModelScope.launch {
            val title = "Chat ${sessions.value.size + 1}"
            val newId = repository.createSession(title)
            activeSessionId = newId
            clearImageAttachment()
        }
    }

    fun deleteSession(sessionId: Long) {
        viewModelScope.launch {
            repository.deleteSessionById(sessionId)
            if (activeSessionId == sessionId) {
                activeSessionId = sessions.value.firstOrNull { it.id != sessionId }?.id
            }
        }
    }

    fun updateSearchQuery(query: String) {
        searchQuery = query
    }

    fun triggerSpeechToText() {
        viewModelScope.launch {
            _speechToTextEvent.emit(Unit)
        }
    }

    fun setSpeechInputResult(text: String, currentInputText: String): String {
        return if (currentInputText.isEmpty()) text else "$currentInputText $text"
    }

    fun setAttachedImage(uri: Uri, mimeType: String?) {
        selectedImageUri = uri
        selectedImageMimeType = mimeType ?: "image/jpeg"
        
        viewModelScope.launch {
            try {
                val inputStream: InputStream? = application.contentResolver.openInputStream(uri)
                val bytes = inputStream?.readBytes()
                if (bytes != null) {
                    // Resize to avoid overly large attachments which exceed API boundaries
                    val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    val scaledBitmap = resizeBitmap(bitmap, 800)
                    val outputStream = ByteArrayOutputStream()
                    scaledBitmap.compress(Bitmap.CompressFormat.JPEG, 80, outputStream)
                    val base64 = Base64.encodeToString(outputStream.toByteArray(), Base64.NO_WRAP)
                    selectedImageBase64 = base64
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun resizeBitmap(bitmap: Bitmap, maxSize: Int): Bitmap {
        var width = bitmap.width
        var height = bitmap.height
        val bitmapRatio = width.toFloat() / height.toFloat()
        if (bitmapRatio > 1) {
            width = maxSize
            height = (width / bitmapRatio).toInt()
        } else {
            height = maxSize
            width = (height * bitmapRatio).toInt()
        }
        return Bitmap.createScaledBitmap(bitmap, width, height, true)
    }

    fun clearImageAttachment() {
        selectedImageUri = null
        selectedImageBase64 = null
        selectedImageMimeType = null
    }

    fun sendMessage(inputText: String, onAiResponse: (String) -> Unit = {}) {
        val textToSend = inputText.trim()
        if (textToSend.isEmpty() && selectedImageBase64 == null) return

        viewModelScope.launch {
            // 1. Ensure we have an active session, otherwise create one
            var sessionId = activeSessionId
            if (sessionId == null) {
                val title = if (textToSend.length > 20) textToSend.take(20) + "..." else textToSend.ifEmpty { "Image Analysis" }
                sessionId = repository.createSession(title)
                activeSessionId = sessionId
            } else {
                // If the session title is default "Chat X", rename it to match the first prompt
                val currentSession = sessions.value.find { it.id == sessionId }
                if (currentSession != null && currentSession.title.startsWith("Chat ")) {
                    val newTitle = if (textToSend.length > 20) textToSend.take(20) + "..." else textToSend.ifEmpty { "Image Analysis" }
                    repository.updateSession(currentSession.copy(title = newTitle))
                }
            }

            // 2. Insert User message
            val imgUriString = selectedImageUri?.toString()
            val userMsg = ChatMessageEntity(
                sessionId = sessionId,
                sender = "user",
                text = textToSend,
                imageUrl = imgUriString
            )
            repository.insertMessage(userMsg)

            // Hold current image states for the API call
            val imgMime = selectedImageMimeType
            val imgBase64 = selectedImageBase64

            // Reset image input state for the next turn
            clearImageAttachment()

            // 3. Trigger typing animation / loader
            isLoading = true

            // Get current conversation history for context
            val history = activeMessages.value

            // 4. Call Repository for Gemini AI Response
            val result = repository.getAiResponse(
                prompt = textToSend,
                history = history,
                imageMimeType = imgMime,
                imageBase64 = imgBase64
            )

            isLoading = false

            // 5. Save AI message or handle error
            val replyText = result.getOrElse { error ->
                "Oops! High traffic or connection lost. Let me try again.\nError: ${error.message}"
            }

            val aiMsg = ChatMessageEntity(
                sessionId = sessionId,
                sender = "ai",
                text = replyText
            )
            repository.insertMessage(aiMsg)

            if (result.isSuccess) {
                onAiResponse(replyText)
            }
        }
    }

    fun regenerateLastResponse(onAiResponse: (String) -> Unit = {}) {
        val sessionId = activeSessionId ?: return
        val currentMessages = activeMessages.value
        if (currentMessages.isEmpty()) return

        // Find the last user message to regenerate from
        val lastUserMessage = currentMessages.lastOrNull { it.sender == "user" } ?: return

        // Delete any subsequent AI messages
        val messagesToDelete = currentMessages.filter { it.timestamp > lastUserMessage.timestamp }
        
        viewModelScope.launch {
            // For regenerating, we call the API with the history up to the last user message
            val historyBeforeLastUser = currentMessages.filter { it.timestamp < lastUserMessage.timestamp }
            
            isLoading = true

            val result = repository.getAiResponse(
                prompt = lastUserMessage.text,
                history = historyBeforeLastUser,
                imageMimeType = null, // don't carry over old image binary to avoid overload
                imageBase64 = null
            )

            isLoading = false

            val replyText = result.getOrElse { error ->
                "Connection failed. Try pressing regenerate again!\nError: ${error.message}"
            }

            val aiMsg = ChatMessageEntity(
                sessionId = sessionId,
                sender = "ai",
                text = replyText
            )
            repository.insertMessage(aiMsg)

            if (result.isSuccess) {
                onAiResponse(replyText)
            }
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            repository.clearHistory()
            activeSessionId = null
        }
    }
}

enum class Screen {
    Splash,
    Chat,
    Settings
}

class ChatViewModelFactory(
    private val application: Application,
    private val repository: ChatRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ChatViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return ChatViewModel(application, repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
