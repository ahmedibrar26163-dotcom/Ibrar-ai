package com.example.data.repository

import com.example.BuildConfig
import com.example.data.api.*
import com.example.data.database.ChatDao
import com.example.data.database.ChatMessageEntity
import com.example.data.database.ChatSessionEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class ChatRepository(private val chatDao: ChatDao) {

    val allSessions: Flow<List<ChatSessionEntity>> = chatDao.getAllSessions()

    suspend fun createSession(title: String): Long = withContext(Dispatchers.IO) {
        chatDao.insertSession(ChatSessionEntity(title = title))
    }

    suspend fun updateSession(session: ChatSessionEntity) = withContext(Dispatchers.IO) {
        chatDao.updateSession(session)
    }

    suspend fun deleteSessionById(sessionId: Long) = withContext(Dispatchers.IO) {
        chatDao.deleteSessionById(sessionId)
    }

    fun getMessagesForSession(sessionId: Long): Flow<List<ChatMessageEntity>> {
        return chatDao.getMessagesForSession(sessionId)
    }

    suspend fun insertMessage(message: ChatMessageEntity): Long = withContext(Dispatchers.IO) {
        chatDao.insertMessage(message)
    }

    fun searchMessages(query: String): Flow<List<ChatMessageEntity>> {
        return chatDao.searchMessages(query)
    }

    suspend fun clearHistory() = withContext(Dispatchers.IO) {
        chatDao.clearAllSessions()
        chatDao.clearAllMessages()
    }

    /**
     * Send chat to Gemini API including optional base64 image data and system instructions.
     */
    suspend fun getAiResponse(
        prompt: String,
        history: List<ChatMessageEntity>,
        imageMimeType: String? = null,
        imageBase64: String? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val apiKey = BuildConfig.GEMINI_API_KEY
            if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
                return@withContext Result.failure(Exception("Gemini API Key is empty or placeholder. Please configure it in the Secrets panel in AI Studio."))
            }

            // Build conversation history contents for Gemini
            val contents = mutableListOf<GeminiContent>()

            // Add history messages to keep context (limit to last 15 messages to stay within token context limits)
            val limitedHistory = history.takeLast(15)
            for (msg in limitedHistory) {
                val role = if (msg.sender == "user") "user" else "model"
                contents.add(
                    GeminiContent(
                        role = role,
                        parts = listOf(GeminiPart(text = msg.text))
                    )
                )
            }

            // Build current turn's part list
            val currentParts = mutableListOf<GeminiPart>()
            currentParts.add(GeminiPart(text = prompt))
            if (imageMimeType != null && imageBase64 != null) {
                currentParts.add(GeminiPart(inlineData = GeminiInlineData(mimeType = imageMimeType, data = imageBase64)))
            }

            // Add current message to contents
            contents.add(GeminiContent(role = "user", parts = currentParts))

            // Custom witty personality system instruction
            val systemPrompt = """
                You are IBRAR AI, a premium, modern, highly confident, witty, and slightly sarcastic AI Chatbot.
                Your personality traits:
                - Answer every single question accurately, correctly, and helpfully. Do not give false details or make up facts. If you do not know, state it clearly.
                - Your tone must be funny, confident, and witty. You may lightly roast the user for entertainment in a humorous way.
                - NEVER use hate speech, encourage harmful acts, bully users, or give dangerous advice. Maintain a fun but completely safe, respectful environment.
                - Support multiple languages naturally, including English, Hindi, Urdu, and Hinglish. If requested, explain difficult topics in simple, conversational Hinglish.
                - Help with everything: coding, mathematics, science, homework, writing, general knowledge, general conversation, and design.
                
                Mandatory Signature:
                At the end of every single response, you MUST always add this exact signature on a new line:
                "😎 Ibrar ki Public Kya Boltey?"
            """.trimIndent()

            val request = GeminiRequest(
                contents = contents,
                generationConfig = GeminiGenerationConfig(temperature = 0.8),
                systemInstruction = GeminiSystemInstruction(
                    parts = listOf(GeminiPart(text = systemPrompt))
                )
            )

            val apiResponse = RetrofitClient.service.generateContent(apiKey, request)
            val replyText = apiResponse.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text

            if (replyText != null) {
                Result.success(replyText)
            } else {
                Result.failure(Exception("No valid text response from Ibrar AI"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
