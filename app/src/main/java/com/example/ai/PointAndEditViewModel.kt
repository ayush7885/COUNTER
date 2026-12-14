package com.example.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.File
import java.io.FileOutputStream
import kotlin.math.roundToInt

private const val TAG = "PointAndEditVM"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_EDIT_TIMEOUT_MS = 60_000L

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

data class NormalizedPoint(val x: Float, val y: Float)

sealed interface StudioPhase {
    data object Ready : StudioPhase
    data class Listening(val amplitude: Float) : StudioPhase
    data class UnderstandingPoint(val streamedPlan: String) : StudioPhase
    data class EditingWithNanoBanana(val editPlan: String) : StudioPhase
    data class Success(val summary: String) : StudioPhase
    data class Error(val message: String) : StudioPhase
}

class PointAndEditViewModel : ViewModel() {

    private fun createDirectorModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    // Lazy initialization ensures App Check is configured before first Firebase.ai evaluation.
    private val primaryDirector by lazy {
        createDirectorModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackDirector by lazy {
        createDirectorModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    // Nano Banana 2.1 image editing model (minimal safe zero-configuration baseline)
    private val nanoBananaModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
            }
        )
    }

    private val audioRecorder = VoiceAudioRecorder()

    private val _currentBitmap = MutableStateFlow<Bitmap?>(null)
    val currentBitmap: StateFlow<Bitmap?> = _currentBitmap.asStateFlow()

    private val _originalBitmap = MutableStateFlow<Bitmap?>(null)
    val originalBitmap: StateFlow<Bitmap?> = _originalBitmap.asStateFlow()

    private val _history = MutableStateFlow<List<Bitmap>>(emptyList())
    val canUndo: StateFlow<Boolean> = MutableStateFlow(false)

    private val _selectedPoint = MutableStateFlow<NormalizedPoint?>(null)
    val selectedPoint: StateFlow<NormalizedPoint?> = _selectedPoint.asStateFlow()

    private val _phase = MutableStateFlow<StudioPhase>(StudioPhase.Ready)
    val phase: StateFlow<StudioPhase> = _phase.asStateFlow()

    val isRecording: StateFlow<Boolean> = audioRecorder.isRecording
    val micAmplitude: StateFlow<Float> = audioRecorder.amplitude

    fun loadSampleIfNeeded(context: Context) {
        if (_currentBitmap.value != null) return
        viewModelScope.launch(Dispatchers.IO) {
            val bmp = BitmapFactory.decodeResource(context.resources, R.drawable.img_studio_sample_1797264870470)
            if (bmp != null) {
                val scaled = downscaleIfNeeded(bmp, 1280)
                _originalBitmap.value = scaled
                _currentBitmap.value = scaled
                _history.value = listOf(scaled)
                (canUndo as MutableStateFlow).value = false
            }
        }
    }

    fun loadFromUri(context: Context, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream)
                }
            }.onSuccess { bmp ->
                if (bmp != null) {
                    val scaled = downscaleIfNeeded(bmp, 1280)
                    _originalBitmap.value = scaled
                    _currentBitmap.value = scaled
                    _history.value = listOf(scaled)
                    (canUndo as MutableStateFlow).value = false
                    _selectedPoint.value = null
                    _phase.value = StudioPhase.Ready
                } else {
                    _phase.value = StudioPhase.Error("Could not decode the selected image.")
                }
            }.onFailure { err ->
                Log.e(TAG, "Failed to load selected photo", err)
                _phase.value = StudioPhase.Error(err.localizedMessage ?: "Failed to load photo.")
            }
        }
    }

    fun setPoint(point: NormalizedPoint) {
        _selectedPoint.value = NormalizedPoint(
            x = point.x.coerceIn(0f, 1f),
            y = point.y.coerceIn(0f, 1f)
        )
        if (_phase.value is StudioPhase.Error || _phase.value is StudioPhase.Success) {
            _phase.value = StudioPhase.Ready
        }
    }

    fun undo() {
        val stack = _history.value
        if (stack.size > 1) {
            val popped = stack.dropLast(1)
            _history.value = popped
            _currentBitmap.value = popped.last()
            (canUndo as MutableStateFlow).value = popped.size > 1
            _phase.value = StudioPhase.Ready
        }
    }

    fun startVoiceCapture() {
        val result = audioRecorder.startRecording(viewModelScope)
        result.onFailure { err ->
            Log.e(TAG, "Microphone start failed", err)
            _phase.value = StudioPhase.Error(err.localizedMessage ?: "Could not access microphone.")
        }
    }

    fun stopVoiceAndApplyEdit(typedFallbackNote: String = "") {
        val wavBytes = audioRecorder.stopAndBuildWav()
        if (wavBytes == null) {
            if (typedFallbackNote.isNotBlank()) {
                applyEdit(textInstruction = typedFallbackNote, wavAudioBytes = null)
            } else {
                _phase.value = StudioPhase.Error("Recording was too short. Hold or tap the mic and describe the change, or type it below.")
            }
            return
        }
        applyEdit(textInstruction = typedFallbackNote, wavAudioBytes = wavBytes)
    }

    fun applyTextEdit(instruction: String) {
        val trimmed = instruction.trim()
        if (trimmed.isEmpty()) {
            _phase.value = StudioPhase.Error("Describe what you want to change at the pointed spot.")
            return
        }
        applyEdit(textInstruction = trimmed, wavAudioBytes = null)
    }

    private fun applyEdit(textInstruction: String, wavAudioBytes: ByteArray?) {
        val sourceBitmap = _currentBitmap.value
        if (sourceBitmap == null) {
            _phase.value = StudioPhase.Error("Pick a picture first before editing.")
            return
        }
        val pt = _selectedPoint.value ?: NormalizedPoint(0.5f, 0.5f)
        val xPct = (pt.x * 100f).roundToInt()
        val yPct = (pt.y * 100f).roundToInt()
        val regionHint = describeRegion(pt.x, pt.y)

        viewModelScope.launch {
            try {
                // Step 1: Annotated copy with cyan reticle helps the Live/Multimodal Director pinpoint the exact object
                val annotatedBitmap = withContext(Dispatchers.Default) {
                    drawReticleCopy(sourceBitmap, pt.x, pt.y)
                }

                _phase.value = StudioPhase.UnderstandingPoint("Analyzing pointed region ($xPct%, $yPct%)...")

                val directorPrompt = content {
                    image(annotatedBitmap)
                    if (wavAudioBytes != null) {
                        inlineData(wavAudioBytes, "audio/wav")
                    }
                    text(
                        buildString {
                            append("The user pointed at the exact cyan crosshair reticle located at ")
                            append("$xPct% from the left and $yPct% from the top ($regionHint) of this image. ")
                            if (wavAudioBytes != null) {
                                append("Listen carefully to the user's attached voice command describing how to change that pointed object or region. ")
                            }
                            if (textInstruction.isNotBlank()) {
                                append("Additional user instruction: \"$textInstruction\". ")
                            }
                            append(
                                "Output ONLY a concise, ultra-precise localized image-editing instruction (2-3 sentences max) " +
                                    "naming the exact object at the crosshair and describing the requested transformation while " +
                                    "explicitly preserving lighting, perspective, and every other part of the photograph unchanged. " +
                                    "Do not mention any cyan crosshair or coordinates in your final edit instruction."
                            )
                        }
                    )
                }

                val editPlan = runDirectorWithFallback { model ->
                    val buffer = StringBuilder()
                    model.generateContentStream(directorPrompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            buffer.append(delta)
                            _phase.value = StudioPhase.UnderstandingPoint(buffer.toString())
                        }
                    }
                    buffer.toString().trim()
                }

                val resolvedInstruction = editPlan.ifBlank {
                    "Edit only the object located in the $regionHint of the image: $textInstruction. Keep everything else identical."
                }

                // Step 2: Invoke Nano Banana (gemini-nano-banana-2.1) with the clean un-annotated source bitmap
                _phase.value = StudioPhase.EditingWithNanoBanana(resolvedInstruction)

                val editedBitmap = withTimeout(IMAGE_EDIT_TIMEOUT_MS) {
                    val response = nanoBananaModel.generateContent(
                        content {
                            image(sourceBitmap)
                            text(
                                "Apply this precise localized edit to the image and preserve all other regions naturally: $resolvedInstruction"
                            )
                        }
                    )
                    response.candidates.firstOrNull()
                        ?.content?.parts?.filterIsInstance<ImagePart>()
                        ?.firstOrNull()?.image
                }

                if (editedBitmap != null) {
                    val updatedStack = _history.value + editedBitmap
                    _history.value = updatedStack
                    _currentBitmap.value = editedBitmap
                    (canUndo as MutableStateFlow).value = updatedStack.size > 1
                    _phase.value = StudioPhase.Success(resolvedInstruction)
                } else {
                    _phase.value = StudioPhase.Error("Nano Banana did not return an edited image. Try rephrasing your request.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI image edit timed out", e)
                _phase.value = StudioPhase.Error("Editing timed out after 60 seconds. Please try again.")
            } catch (e: QuotaExceededException) {
                Log.e(TAG, "Quota exceeded", e)
                _phase.value = StudioPhase.Error("Rate limit or image quota reached. Please check your Firebase Blaze plan or try again shortly.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Point-and-edit failed", e)
                _phase.value = StudioPhase.Error(e.localizedMessage ?: "Editing failed. Please try again.")
            }
        }
    }

    suspend fun saveCurrentBitmapToAppStorage(context: Context): String? = withContext(Dispatchers.IO) {
        val bmp = _currentBitmap.value ?: return@withContext null
        runCatching {
            val dir = File(context.filesDir, "event_covers").apply { mkdirs() }
            val file = File(dir, "countora_studio_${System.currentTimeMillis()}.jpg")
            FileOutputStream(file).use { out ->
                bmp.compress(Bitmap.CompressFormat.JPEG, 92, out)
            }
            file.absolutePath
        }.getOrNull()
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runDirectorWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryDirector) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary director timed out; falling back to gemini-3.5-flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary director hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackDirector) }
    }

    private fun downscaleIfNeeded(source: Bitmap, maxDim: Int): Bitmap {
        val w = source.width
        val h = source.height
        if (w <= maxDim && h <= maxDim) return source
        val scale = maxDim.toFloat() / maxOf(w, h).toFloat()
        return Bitmap.createScaledBitmap(
            source,
            (w * scale).roundToInt().coerceAtLeast(1),
            (h * scale).roundToInt().coerceAtLeast(1),
            true
        )
    }

    private fun drawReticleCopy(source: Bitmap, nx: Float, ny: Float): Bitmap {
        val copy = source.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(copy)
        val cx = nx * copy.width
        val cy = ny * copy.height
        val radius = (minOf(copy.width, copy.height) * 0.045f).coerceIn(18f, 48f)

        val outerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#22D3EE")
            style = Paint.Style.STROKE
            strokeWidth = (radius * 0.16f).coerceAtLeast(4f)
        }
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, cy, radius, outerPaint)
        canvas.drawLine(cx - radius * 1.4f, cy, cx - radius * 0.55f, cy, outerPaint)
        canvas.drawLine(cx + radius * 0.55f, cy, cx + radius * 1.4f, cy, outerPaint)
        canvas.drawLine(cx, cy - radius * 1.4f, cx, cy - radius * 0.55f, outerPaint)
        canvas.drawLine(cx, cy + radius * 0.55f, cx, cy + radius * 1.4f, outerPaint)
        canvas.drawCircle(cx, cy, radius * 0.2f, dotPaint)
        return copy
    }

    private fun describeRegion(nx: Float, ny: Float): String {
        val v = when {
            ny < 0.33f -> "upper"
            ny > 0.66f -> "lower"
            else -> "middle"
        }
        val h = when {
            nx < 0.33f -> "left"
            nx > 0.66f -> "right"
            else -> "center"
        }
        return "$v-$h area"
    }

    override fun onCleared() {
        super.onCleared()
        audioRecorder.cancel()
    }
}
