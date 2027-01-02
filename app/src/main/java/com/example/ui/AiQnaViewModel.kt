package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import java.util.UUID

private const val TAG = "AiQnaViewModel"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

sealed interface AiUiState {
    data object Idle : AiUiState
    data object Loading : AiUiState
    data class Streaming(val text: String) : AiUiState
    data class Success(val text: String) : AiUiState
    data class Error(val message: String) : AiUiState
}

data class AiChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String,
    val contextLabel: String? = null
)

class AiQnaViewModel : ViewModel() {

    private val tutorSystemInstruction = content {
        text(
            "You are an encouraging, clear academic tutor inside EduWorld, an e-learning app for school students. " +
                "Explain concepts step-by-step using simple language, clear bullet points, and short examples. " +
                "When formulas or exam tips apply (for Half-Yearly or Annual exams), highlight them cleanly. " +
                "Keep answers concise and well-structured for mobile reading (plain text, avoid heavy markdown tables)."
        )
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = tutorSystemInstruction
        )

    private val primaryModel by lazy {
        // gemini-4-hydrogen defaults to HIGH and rejects MINIMAL with HTTP 400; LOW keeps latency low.
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private val _messages = MutableStateFlow<List<AiChatMessage>>(emptyList())
    val messages: StateFlow<List<AiChatMessage>> = _messages.asStateFlow()

    private val _chatState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val chatState: StateFlow<AiUiState> = _chatState.asStateFlow()

    private val _questionAiStates = MutableStateFlow<Map<String, AiUiState>>(emptyMap())
    val questionAiStates: StateFlow<Map<String, AiUiState>> = _questionAiStates.asStateFlow()

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    fun askTutor(promptText: String, contextLabel: String? = null) {
        val cleanPrompt = promptText.trim()
        if (cleanPrompt.isEmpty() || _chatState.value is AiUiState.Loading || _chatState.value is AiUiState.Streaming) {
            return
        }

        val recentHistory = _messages.value.takeLast(6).joinToString("\n") { msg ->
            if (msg.isUser) "Student: ${msg.text}" else "Tutor: ${msg.text}"
        }
        val contextualPrompt = buildString {
            if (!contextLabel.isNullOrBlank()) {
                append("Course/Chapter Context: ").append(contextLabel).append("\n")
            }
            if (recentHistory.isNotBlank()) {
                append("Recent Conversation:\n").append(recentHistory).append("\n\n")
            }
            append("Student Question: ").append(cleanPrompt)
        }

        _messages.update { it + AiChatMessage(isUser = true, text = cleanPrompt, contextLabel = contextLabel) }
        _chatState.value = AiUiState.Loading

        viewModelScope.launch {
            try {
                val fullText = runWithFallback { model ->
                    _chatState.value = AiUiState.Loading
                    val accumulated = StringBuilder()
                    model.generateContentStream(contextualPrompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            accumulated.append(delta)
                            _chatState.value = AiUiState.Streaming(accumulated.toString())
                        }
                    }
                    accumulated.toString()
                }

                if (fullText.isNotBlank()) {
                    _messages.update { it + AiChatMessage(isUser = false, text = fullText.trim()) }
                    _chatState.value = AiUiState.Success(fullText.trim())
                } else {
                    _chatState.value = AiUiState.Error("The AI tutor returned an empty response. Please try again.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI tutor stream timed out after fallback", e)
                _chatState.value = AiUiState.Error("The request timed out. Please check your connection and try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI tutor request failed", e)
                _chatState.value = AiUiState.Error(formatAiError(e, "Unable to reach AI tutor right now."))
            }
        }
    }

    private fun formatAiError(e: Exception, fallback: String): String {
        val raw = (e.localizedMessage ?: e.message ?: e::class.java.simpleName).trim()
        val lower = raw.lowercase()
        return when {
            "app check" in lower || "attestation" in lower || "appcheck" in lower ->
                "AI verification (App Check) failed: $raw"
            "403" in lower || "permission" in lower || "forbidden" in lower ->
                "AI access blocked (403). Check App Check/Firebase AI config. ($raw)"
            "404" in lower || "not found" in lower ->
                "AI model unavailable right now. ($raw)"
            raw.isNotBlank() -> raw
            else -> fallback
        }
    }

    fun clearChat() {
        _messages.value = emptyList()
        _chatState.value = AiUiState.Idle
    }

    fun clearChatError() {
        if (_chatState.value is AiUiState.Error) {
            _chatState.value = AiUiState.Idle
        }
    }

    fun generateAnswerForQuestion(
        questionId: String,
        title: String,
        body: String,
        courseTitle: String? = null,
        chapterTitle: String? = null
    ) {
        val existing = _questionAiStates.value[questionId]
        if (existing is AiUiState.Loading || existing is AiUiState.Streaming) return

        val prompt = buildString {
            if (!courseTitle.isNullOrBlank()) append("Course: ").append(courseTitle).append("\n")
            if (!chapterTitle.isNullOrBlank()) append("Chapter: ").append(chapterTitle).append("\n")
            append("Question Title: ").append(title.trim()).append("\n")
            append("Details: ").append(body.trim()).append("\n\n")
            append("Provide a clear, accurate answer for a student preparing for exams.")
        }

        _questionAiStates.update { it + (questionId to AiUiState.Loading) }

        viewModelScope.launch {
            try {
                val fullText = runWithFallback { model ->
                    _questionAiStates.update { it + (questionId to AiUiState.Loading) }
                    val accumulated = StringBuilder()
                    model.generateContentStream(prompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            accumulated.append(delta)
                            _questionAiStates.update {
                                it + (questionId to AiUiState.Streaming(accumulated.toString()))
                            }
                        }
                    }
                    accumulated.toString()
                }
                if (fullText.isNotBlank()) {
                    _questionAiStates.update { it + (questionId to AiUiState.Success(fullText.trim())) }
                } else {
                    _questionAiStates.update {
                        it + (questionId to AiUiState.Error("Received an empty AI answer. Please try again."))
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI question answer timed out for $questionId", e)
                _questionAiStates.update {
                    it + (questionId to AiUiState.Error("Timed out generating answer. Please try again."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI question answer failed for $questionId", e)
                _questionAiStates.update {
                    it + (questionId to AiUiState.Error(formatAiError(e, "Failed to generate AI answer.")))
                }
            }
        }
    }

    fun generateAdminDraftReply(
        title: String,
        body: String,
        courseTitle: String? = null,
        chapterTitle: String? = null,
        onResult: (Result<String>) -> Unit
    ) {
        val prompt = buildString {
            if (!courseTitle.isNullOrBlank()) append("Course: ").append(courseTitle).append("\n")
            if (!chapterTitle.isNullOrBlank()) append("Chapter: ").append(chapterTitle).append("\n")
            append("Student Question: ").append(title.trim()).append("\n")
            append("Details: ").append(body.trim()).append("\n\n")
            append("Write a concise, clear, accurate verified reply that an educator can publish directly (plain text, under 180 words).")
        }
        viewModelScope.launch {
            try {
                val text = runWithFallback { model ->
                    val resp = model.generateContent(prompt)
                    resp.text.orEmpty().trim()
                }
                if (text.isNotBlank()) onResult(Result.success(text))
                else onResult(Result.failure(IllegalStateException("Empty draft received.")))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Admin AI draft reply failed", e)
                onResult(Result.failure(e))
            }
        }
    }
}

