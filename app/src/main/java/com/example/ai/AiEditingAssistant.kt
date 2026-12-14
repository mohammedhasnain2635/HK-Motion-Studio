package com.example.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.Log
import com.example.editor.engine.StudioFilterCatalog
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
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
import org.json.JSONObject

private const val TAG = "AiEditingAssistant"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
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

data class AiDirectorPlan(
    val filterId: String,
    val faceSmooth: Float,
    val faceBrighten: Float,
    val blurMode: String,
    val blurIntensity: Float,
    val transitionIn: String,
    val motionPreset: String,
    val cinemaLetterbox: Boolean,
    val titleText: String,
    val directorNote: String
)

data class AiCaptionSuggestion(
    val title: String,
    val subtitle: String,
    val animationStyle: String
)

sealed interface AiStudioUiState {
    data object Idle : AiStudioUiState
    data object Loading : AiStudioUiState
    data class StreamingText(val text: String) : AiStudioUiState
    data class DirectorReady(val plan: AiDirectorPlan, val analyzedFrame: Boolean) : AiStudioUiState
    data class ScriptReady(val script: String, val hookLine: String) : AiStudioUiState
    data class CaptionsReady(val captions: List<AiCaptionSuggestion>, val hashtags: List<String>) : AiStudioUiState
    data class Error(val message: String) : AiStudioUiState
}

class AiEditingAssistant(
    private val context: Context,
    private val scope: CoroutineScope
) {
    private val _uiState = MutableStateFlow<AiStudioUiState>(AiStudioUiState.Idle)
    val uiState: StateFlow<AiStudioUiState> = _uiState.asStateFlow()

    private val availableFilterIds = StudioFilterCatalog.presets.map { it.id }

    private val directorSchema = Schema.obj(
        properties = mapOf(
            "filterId" to Schema.enumeration(
                values = availableFilterIds,
                description = "Exact color grade or beauty preset ID"
            ),
            "faceSmooth" to Schema.double("Skin smoothing intensity 0.0 to 0.85"),
            "faceBrighten" to Schema.double("Face brightness lift 0.0 to 0.65"),
            "blurMode" to Schema.enumeration(
                values = listOf("none", "portrait_bokeh", "reels_backdrop", "gaussian_soft"),
                description = "Background blur style"
            ),
            "blurIntensity" to Schema.double("Background blur intensity 0.0 to 0.85"),
            "transitionIn" to Schema.enumeration(
                values = listOf("none", "fade_black", "zoom_in", "slide_left", "glitch_cut", "flash_white"),
                description = "Opening movie cut transition"
            ),
            "motionPreset" to Schema.enumeration(
                values = listOf("none", "ken_burns_in", "ken_burns_out", "cinematic_pan", "pulse_beat", "shake_impact"),
                description = "Camera movement preset"
            ),
            "cinemaLetterbox" to Schema.boolean("Whether 2.39:1 black cinema bars fit this scene"),
            "titleText" to Schema.string("Short punchy movie/reel title hook (2-5 words)"),
            "directorNote" to Schema.string("2-sentence cinematic reasoning explaining the edit choices")
        )
    )

    private val captionsSchema = Schema.obj(
        properties = mapOf(
            "captions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string("Short catchy on-screen hook title (max 6 words)"),
                        "subtitle" to Schema.string("Tone/delivery tip"),
                        "animationStyle" to Schema.enumeration(
                            values = listOf("fade_in", "slide_up", "pop_in", "typewriter", "neon_pulse")
                        )
                    )
                ),
                description = "3 distinct animated overlay caption options"
            ),
            "hashtags" to Schema.array(
                items = Schema.string(),
                description = "5 relevant trending hashtags"
            )
        )
    )

    private fun directorConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = directorSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private fun captionsConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = captionsSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private fun textStreamConfig(level: ThinkingLevel) = generationConfig {
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryDirectorModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = directorConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackDirectorModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = directorConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val primaryCaptionsModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = captionsConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackCaptionsModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = captionsConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val primaryTextModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = textStreamConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackTextModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = textStreamConfig(ThinkingLevel.MINIMAL)
        )
    }

    fun reset() {
        _uiState.value = AiStudioUiState.Idle
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) {
                return false
            }
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) ||
                TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model transient failure; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    fun runAutoDirector(
        clipTitle: String,
        sourceUri: String?,
        isVideo: Boolean,
        atMs: Long,
        styleMood: String
    ) {
        scope.launch {
            _uiState.value = AiStudioUiState.Loading
            try {
                val frameBitmap = if (!sourceUri.isNullOrBlank()) {
                    extractCompressedFrame(sourceUri, isVideo, atMs)
                } else null

                val promptText = """
                    You are a professional Bollywood/Hollywood movie editor & colorist for HK Motion Studio.
                    Analyze the clip "$clipTitle" and desired creative mood: "$styleMood".
                    ${if (frameBitmap != null) "Inspect the attached video/photo frame carefully for lighting, skin tones, and framing." else "No visual frame was attached; design the plan from the mood description."}
                    Return a complete movie-grade editing plan including filterId, face retouch levels, background blur mode, opening transition, camera motion, 2.39:1 cinema bars, and a short punchy title hook.
                """.trimIndent()

                val jsonText = runWithFallback(primaryDirectorModel, fallbackDirectorModel) { model ->
                    val buffer = StringBuilder()
                    val input = content {
                        if (frameBitmap != null) image(frameBitmap)
                        text(promptText)
                    }
                    model.generateContentStream(input).collect { chunk ->
                        chunk.text?.let { buffer.append(it) }
                    }
                    buffer.toString()
                }

                if (jsonText.isBlank()) {
                    _uiState.value = AiStudioUiState.Error("Gemini returned an empty Auto-Director plan.")
                    return@launch
                }

                val obj = JSONObject(jsonText)
                val rawFilter = obj.optString("filterId", "royal_blue_gold")
                val safeFilter = if (rawFilter in availableFilterIds) rawFilter else "royal_blue_gold"
                val plan = AiDirectorPlan(
                    filterId = safeFilter,
                    faceSmooth = obj.optDouble("faceSmooth", 0.35).toFloat().coerceIn(0f, 1f),
                    faceBrighten = obj.optDouble("faceBrighten", 0.22).toFloat().coerceIn(0f, 1f),
                    blurMode = obj.optString("blurMode", "none"),
                    blurIntensity = obj.optDouble("blurIntensity", 0.0).toFloat().coerceIn(0f, 1f),
                    transitionIn = obj.optString("transitionIn", "fade_black"),
                    motionPreset = obj.optString("motionPreset", "ken_burns_in"),
                    cinemaLetterbox = obj.optBoolean("cinemaLetterbox", true),
                    titleText = obj.optString("titleText", "CINEMA CUT").take(36),
                    directorNote = obj.optString("directorNote", "")
                )
                _uiState.value = AiStudioUiState.DirectorReady(plan, analyzedFrame = frameBitmap != null)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI Auto-Director timed out", e)
                _uiState.value = AiStudioUiState.Error("AI Director timed out. Please check your connection and try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI Auto-Director failed", e)
                _uiState.value = AiStudioUiState.Error(e.localizedMessage ?: "AI Auto-Director failed.")
            }
        }
    }

    fun generateReelScript(topic: String, languageName: String) {
        scope.launch {
            _uiState.value = AiStudioUiState.Loading
            try {
                val prompt = """
                    Write a crisp 20-second viral movie/reel voiceover script in $languageName for: "$topic".
                    Format cleanly with:
                    Line 1: HOOK: <3 to 6 word punchy on-screen opening title>
                    Then short cinematic beat-by-beat lines [0-5s], [5-12s], [12-20s] with camera movement tips.
                """.trimIndent()

                val full = runWithFallback(primaryTextModel, fallbackTextModel) { model ->
                    val acc = StringBuilder()
                    model.generateContentStream(prompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            acc.append(delta)
                            _uiState.value = AiStudioUiState.StreamingText(acc.toString())
                        }
                    }
                    acc.toString()
                }
                if (full.isBlank()) {
                    _uiState.value = AiStudioUiState.Error("Model returned an empty script.")
                } else {
                    val hook = full.lineSequence()
                        .firstOrNull { it.contains("HOOK", ignoreCase = true) }
                        ?.substringAfter(":")
                        ?.trim()
                        ?.take(40)
                        ?.ifBlank { topic.take(28) }
                        ?: full.lineSequence().firstOrNull()?.trim()?.take(36).orEmpty()
                    _uiState.value = AiStudioUiState.ScriptReady(script = full, hookLine = hook)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI Script generation timed out", e)
                _uiState.value = AiStudioUiState.Error("AI Script generation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI Script generation failed", e)
                _uiState.value = AiStudioUiState.Error(e.localizedMessage ?: "AI Script generation failed.")
            }
        }
    }

    fun generateCaptionsAndTags(topic: String, languageName: String) {
        scope.launch {
            _uiState.value = AiStudioUiState.Loading
            try {
                val prompt = """
                    Generate 3 animated movie/reel text overlay titles and 5 hashtags in $languageName for topic: "$topic".
                    Keep each title punchy (2-6 words) so it looks cinematic over video.
                """.trimIndent()

                val jsonStr = runWithFallback(primaryCaptionsModel, fallbackCaptionsModel) { model ->
                    val buffer = StringBuilder()
                    model.generateContentStream(prompt).collect { chunk ->
                        chunk.text?.let { buffer.append(it) }
                    }
                    buffer.toString()
                }
                if (jsonStr.isBlank()) {
                    _uiState.value = AiStudioUiState.Error("Model returned empty captions JSON.")
                    return@launch
                }
                val obj = JSONObject(jsonStr)
                val arr = obj.getJSONArray("captions")
                val list = (0 until arr.length()).map { i ->
                    val item = arr.getJSONObject(i)
                    AiCaptionSuggestion(
                        title = item.optString("title", "CINEMA CUT"),
                        subtitle = item.optString("subtitle", ""),
                        animationStyle = item.optString("animationStyle", "pop_in")
                    )
                }
                val tagsArr = obj.optJSONArray("hashtags")
                val tags = if (tagsArr != null) {
                    (0 until tagsArr.length()).map { tagsArr.getString(it) }
                } else emptyList()

                _uiState.value = AiStudioUiState.CaptionsReady(captions = list, hashtags = tags)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI Captions timed out", e)
                _uiState.value = AiStudioUiState.Error("AI Captions timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI Captions failed", e)
                _uiState.value = AiStudioUiState.Error(e.localizedMessage ?: "AI Captions failed.")
            }
        }
    }

    private suspend fun extractCompressedFrame(
        uriString: String,
        isVideo: Boolean,
        atMs: Long
    ): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            val uri = Uri.parse(uriString)
            val raw: Bitmap? = if (isVideo) {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(context, uri)
                    retriever.getFrameAtTime(
                        (atMs.coerceAtLeast(0L)) * 1000L,
                        MediaMetadataRetriever.OPTION_CLOSEST_SYNC
                    ) ?: retriever.getFrameAtTime(0L)
                } finally {
                    runCatching { retriever.release() }
                }
            } else {
                val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, opts)
                }
                var sample = 1
                val longest = maxOf(opts.outWidth, opts.outHeight)
                while (longest / sample > 720) sample *= 2
                context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
                }
            }
            val bmp = raw ?: return@runCatching null
            val maxDim = 640
            if (bmp.width <= maxDim && bmp.height <= maxDim) return@runCatching bmp
            val ratio = maxDim.toFloat() / maxOf(bmp.width, bmp.height).toFloat()
            Bitmap.createScaledBitmap(
                bmp,
                (bmp.width * ratio).toInt().coerceAtLeast(64),
                (bmp.height * ratio).toInt().coerceAtLeast(64),
                true
            )
        }.getOrNull()
    }
}
