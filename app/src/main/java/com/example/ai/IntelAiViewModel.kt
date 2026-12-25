package com.example.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.MissionThemeMode
import com.example.data.model.SubjectCode
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "IntelAiViewModel"

data class DoubtChatMessage(
    val id: Long,
    val isUser: Boolean,
    val text: String,
    val hasImage: Boolean = false,
    val isError: Boolean = false
)

sealed interface PaperCheckUiState {
    data object Idle : PaperCheckUiState
    data object Checking : PaperCheckUiState
    data class Success(val result: BoardEvaluationResult) : PaperCheckUiState
    data class Error(val message: String) : PaperCheckUiState
}

class IntelAiViewModel : ViewModel() {

    private val repository = IntelAiRepository()
    private val geminiHistory = mutableListOf<Content>()
    private var nextId = 1L

    private val _messages = MutableStateFlow(
        listOf(
            DoubtChatMessage(
                id = 0L,
                isUser = false,
                text = "Online and calibrated for Maharashtra SSC Class 10. Ask any Algebra, Geometry, Science 1/2, Language, or Practical doubt — or attach a textbook problem photo."
            )
        )
    )
    val messages: StateFlow<List<DoubtChatMessage>> = _messages.asStateFlow()

    private val _isChatLoading = MutableStateFlow(false)
    val isChatLoading: StateFlow<Boolean> = _isChatLoading.asStateFlow()

    private val _selectedSubject = MutableStateFlow(SubjectCode.SCIENCE_1)
    val selectedSubject: StateFlow<SubjectCode> = _selectedSubject.asStateFlow()

    private val _chatAttachedUri = MutableStateFlow<Uri?>(null)
    val chatAttachedUri: StateFlow<Uri?> = _chatAttachedUri.asStateFlow()

    // Strict Board Paper Checker state
    private val _checkerSubject = MutableStateFlow(SubjectCode.SCIENCE_1)
    val checkerSubject: StateFlow<SubjectCode> = _checkerSubject.asStateFlow()

    private val _checkerTotalMarks = MutableStateFlow(40)
    val checkerTotalMarks: StateFlow<Int> = _checkerTotalMarks.asStateFlow()

    private val _questionUris = MutableStateFlow<List<Uri>>(emptyList())
    val questionUris: StateFlow<List<Uri>> = _questionUris.asStateFlow()

    private val _answerUris = MutableStateFlow<List<Uri>>(emptyList())
    val answerUris: StateFlow<List<Uri>> = _answerUris.asStateFlow()

    private val _paperCheckState = MutableStateFlow<PaperCheckUiState>(PaperCheckUiState.Idle)
    val paperCheckState: StateFlow<PaperCheckUiState> = _paperCheckState.asStateFlow()

    fun setChatSubject(subject: SubjectCode) {
        _selectedSubject.value = subject
    }

    fun setChatAttachment(uri: Uri?) {
        _chatAttachedUri.value = uri
    }

    fun clearChat() {
        geminiHistory.clear()
        _messages.value = listOf(
            DoubtChatMessage(
                id = nextId++,
                isUser = false,
                text = "Session cleared. Ready for your next SSC doubt."
            )
        )
    }

    fun sendDoubt(
        context: Context,
        promptText: String,
        themeMode: MissionThemeMode,
        onAwardXp: (Int) -> Unit
    ) {
        val trimmed = promptText.trim()
        val attachedUri = _chatAttachedUri.value
        if (trimmed.isBlank() && attachedUri == null) return
        if (_isChatLoading.value) return

        val finalPrompt = trimmed.ifBlank { "Solve the problem shown in this image step by step with SSC Board presentation tips." }
        val userMsgId = nextId++
        val botMsgId = nextId++

        _messages.value = _messages.value + listOf(
            DoubtChatMessage(id = userMsgId, isUser = true, text = finalPrompt, hasImage = attachedUri != null),
            DoubtChatMessage(id = botMsgId, isUser = false, text = "")
        )
        _chatAttachedUri.value = null
        _isChatLoading.value = true

        viewModelScope.launch {
            try {
                val bitmap = attachedUri?.let { uri ->
                    withContext(Dispatchers.IO) { decodeScaledBitmap(context, uri, 1280) }
                }

                val reply = repository.streamDoubtReply(
                    history = geminiHistory.toList(),
                    userQuestion = finalPrompt,
                    attachedImage = bitmap,
                    subject = _selectedSubject.value,
                    themeMode = themeMode,
                    onDelta = { partial ->
                        _messages.value = _messages.value.map { msg ->
                            if (msg.id == botMsgId) msg.copy(text = partial) else msg
                        }
                    }
                )

                if (reply.isNotBlank()) {
                    geminiHistory.add(content("user") { text(finalPrompt) })
                    geminiHistory.add(content("model") { text(reply) })
                    onAwardXp(15)
                } else {
                    _messages.value = _messages.value.map { msg ->
                        if (msg.id == botMsgId) {
                            msg.copy(text = "No response received from AI. Please try again.", isError = true)
                        } else msg
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Doubt solver timed out", e)
                _messages.value = _messages.value.map { msg ->
                    if (msg.id == botMsgId) {
                        msg.copy(text = "Request timed out. Check your internet connection and retry.", isError = true)
                    } else msg
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Doubt solver failed", e)
                _messages.value = _messages.value.map { msg ->
                    if (msg.id == botMsgId) {
                        msg.copy(
                            text = e.localizedMessage ?: "Failed to reach AI. Ensure internet is connected.",
                            isError = true
                        )
                    } else msg
                }
            } finally {
                _isChatLoading.value = false
            }
        }
    }

    // Strict Board Paper Checker controls
    fun setCheckerSubject(subject: SubjectCode) {
        _checkerSubject.value = subject
    }

    fun setCheckerTotalMarks(marks: Int) {
        _checkerTotalMarks.value = marks
    }

    fun addQuestionUris(uris: List<Uri>) {
        _questionUris.value = (_questionUris.value + uris).distinct().take(4)
    }

    fun removeQuestionUri(uri: Uri) {
        _questionUris.value = _questionUris.value.filterNot { it == uri }
    }

    fun addAnswerUris(uris: List<Uri>) {
        _answerUris.value = (_answerUris.value + uris).distinct().take(6)
    }

    fun removeAnswerUri(uri: Uri) {
        _answerUris.value = _answerUris.value.filterNot { it == uri }
    }

    fun evaluatePaper(
        context: Context,
        extraInstructions: String,
        onAwardXp: (Int) -> Unit
    ) {
        val ansUris = _answerUris.value
        if (ansUris.isEmpty()) {
            _paperCheckState.value = PaperCheckUiState.Error("Attach at least one answer sheet photo first.")
            return
        }

        _paperCheckState.value = PaperCheckUiState.Checking
        viewModelScope.launch {
            try {
                val (qBitmaps, aBitmaps) = withContext(Dispatchers.IO) {
                    val qs = _questionUris.value.mapNotNull { decodeScaledBitmap(context, it, 1280) }
                    val ans = ansUris.mapNotNull { decodeScaledBitmap(context, it, 1280) }
                    qs to ans
                }
                if (aBitmaps.isEmpty()) {
                    _paperCheckState.value = PaperCheckUiState.Error("Could not read selected answer sheet image(s).")
                    return@launch
                }

                val result = repository.checkBoardPaper(
                    subject = _checkerSubject.value,
                    totalMarks = _checkerTotalMarks.value,
                    questionImages = qBitmaps,
                    answerImages = aBitmaps,
                    extraInstructions = extraInstructions.trim()
                )
                _paperCheckState.value = PaperCheckUiState.Success(result)
                onAwardXp(45)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Board paper checker timed out", e)
                _paperCheckState.value = PaperCheckUiState.Error("Evaluation timed out. Try attaching fewer/clearer pages and retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Board paper checker failed", e)
                _paperCheckState.value = PaperCheckUiState.Error(
                    e.localizedMessage ?: "Failed to check paper. Verify internet connection and try again."
                )
            }
        }
    }

    private fun decodeScaledBitmap(context: Context, uri: Uri, maxDim: Int): Bitmap? {
        return try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, boundsOpts)
            }
            val srcW = boundsOpts.outWidth
            val srcH = boundsOpts.outHeight
            if (srcW <= 0 || srcH <= 0) return null

            var sampleSize = 1
            while (srcW / sampleSize > maxDim || srcH / sampleSize > maxDim) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val raw = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return null

            // Further cap exact dimension so multimodal payload stays nimble (<20MB)
            val maxSide = maxOf(raw.width, raw.height)
            if (maxSide > maxDim) {
                val scale = maxDim.toFloat() / maxSide.toFloat()
                Bitmap.createScaledBitmap(raw, (raw.width * scale).toInt(), (raw.height * scale).toInt(), true)
            } else {
                raw
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed decoding image URI", e)
            null
        }
    }
}
