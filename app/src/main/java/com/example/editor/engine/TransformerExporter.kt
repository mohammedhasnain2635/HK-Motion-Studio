package com.example.editor.engine

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import androidx.annotation.OptIn
import androidx.core.content.FileProvider
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import com.example.data.local.AspectRatioPreset
import com.example.data.local.ExportQuality
import com.example.data.local.ExportResolution
import com.example.data.local.TimelineClipSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.coroutines.resume

sealed interface ExportUiState {
    data object Idle : ExportUiState
    data class Exporting(val progressPercent: Int) : ExportUiState
    data class Completed(val outputUri: Uri, val fileSizeBytes: Long) : ExportUiState
    data class Failed(val message: String) : ExportUiState
}

@OptIn(UnstableApi::class)
class TransformerExporter(private val context: Context) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var activeTransformer: Transformer? = null
    private var progressRunnable: Runnable? = null

    private val _exportState = MutableStateFlow<ExportUiState>(ExportUiState.Idle)
    val exportState: StateFlow<ExportUiState> = _exportState.asStateFlow()

    fun resetState() {
        _exportState.value = ExportUiState.Idle
    }

    fun startExport(
        projectTitle: String,
        clips: List<TimelineClipSnapshot>,
        aspectRatio: AspectRatioPreset,
        resolution: ExportResolution,
        fps: Int,
        codec: String,
        quality: ExportQuality
    ) {
        cancelExport()
        _exportState.value = ExportUiState.Exporting(0)

        val tempDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val tempOut = File(tempDir, "hk_export_${System.currentTimeMillis()}.mp4")
        if (tempOut.exists()) tempOut.delete()

        val composition: Composition = try {
            CompositionBuilder.buildComposition(
                context = context,
                clips = clips,
                aspectRatio = aspectRatio,
                resolution = resolution,
                targetFps = fps
            )
        } catch (e: Exception) {
            _exportState.value = ExportUiState.Failed(e.localizedMessage ?: "Failed to prepare composition")
            return
        }

        val mimeType = if (codec.equals("H.265", ignoreCase = true)) {
            MimeTypes.VIDEO_H265
        } else {
            MimeTypes.VIDEO_H264
        }

        val encoderFactory = DefaultEncoderFactory.Builder(context)
            .setRequestedVideoEncoderSettings(
                VideoEncoderSettings.Builder()
                    .setBitrate(quality.bitrateBps)
                    .build()
            )
            .build()

        val transformer = Transformer.Builder(context)
            .setVideoMimeType(mimeType)
            .setEncoderFactory(encoderFactory)
            .addListener(object : Transformer.Listener {
                override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                    stopProgressPolling()
                    activeTransformer = null
                    val savedUri = publishMp4ToMovies(projectTitle, tempOut)
                    if (savedUri != null) {
                        _exportState.value = ExportUiState.Completed(
                            outputUri = savedUri,
                            fileSizeBytes = exportResult.fileSizeBytes.takeIf { it > 0 } ?: tempOut.length()
                        )
                    } else {
                        _exportState.value = ExportUiState.Failed("Exported file could not be saved to Movies.")
                    }
                }

                override fun onError(
                    composition: Composition,
                    exportResult: ExportResult,
                    exportException: ExportException
                ) {
                    stopProgressPolling()
                    activeTransformer = null
                    tempOut.delete()
                    _exportState.value = ExportUiState.Failed(
                        exportException.localizedMessage ?: "Media3 export failed (${exportException.errorCodeName})"
                    )
                }
            })
            .build()

        activeTransformer = transformer
        mainHandler.post {
            try {
                transformer.start(composition, tempOut.absolutePath)
                startProgressPolling(transformer)
            } catch (e: Exception) {
                activeTransformer = null
                _exportState.value = ExportUiState.Failed(e.localizedMessage ?: "Unable to start Media3 Transformer")
            }
        }
    }

    fun cancelExport() {
        stopProgressPolling()
        mainHandler.post {
            runCatching { activeTransformer?.cancel() }
            activeTransformer = null
        }
        if (_exportState.value is ExportUiState.Exporting) {
            _exportState.value = ExportUiState.Idle
        }
    }

    private fun startProgressPolling(transformer: Transformer) {
        val holder = ProgressHolder()
        val runnable = object : Runnable {
            override fun run() {
                val state = runCatching { transformer.getProgress(holder) }
                    .getOrDefault(Transformer.PROGRESS_STATE_NOT_STARTED)
                if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                    _exportState.value = ExportUiState.Exporting(holder.progress.coerceIn(0, 99))
                }
                if (state != Transformer.PROGRESS_STATE_NOT_STARTED && activeTransformer === transformer) {
                    mainHandler.postDelayed(this, 250L)
                }
            }
        }
        progressRunnable = runnable
        mainHandler.postDelayed(runnable, 200L)
    }

    private fun stopProgressPolling() {
        progressRunnable?.let { mainHandler.removeCallbacks(it) }
        progressRunnable = null
    }

    private fun publishMp4ToMovies(projectTitle: String, tempFile: File): Uri? {
        if (!tempFile.exists() || tempFile.length() == 0L) return null
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val safeTitle = projectTitle.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(32).ifBlank { "HK_Cut" }
        val fileName = "${safeTitle}_$timestamp.mp4"

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/HK Motion Studio")
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val itemUri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: return null
            try {
                resolver.openOutputStream(itemUri)?.use { out ->
                    FileInputStream(tempFile).use { input -> input.copyTo(out) }
                }
                values.clear()
                values.put(MediaStore.Video.Media.IS_PENDING, 0)
                resolver.update(itemUri, values, null, null)
                tempFile.delete()
                itemUri
            } catch (_: Exception) {
                runCatching { resolver.delete(itemUri, null, null) }
                null
            }
        } else {
            val moviesDir = File(context.getExternalFilesDir(Environment.DIRECTORY_MOVIES), "HK Motion Studio")
                .apply { mkdirs() }
            val dest = File(moviesDir, fileName)
            tempFile.copyTo(dest, overwrite = true)
            tempFile.delete()
            MediaScannerConnection.scanFile(context, arrayOf(dest.absolutePath), arrayOf("video/mp4"), null)
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", dest)
        }
    }

    /**
     * Real audio extraction from a video clip using Media3 Transformer (setRemoveVideo(true)).
     */
    suspend fun extractAudioFromVideo(
        sourceUri: String,
        trimStartMs: Long,
        trimEndMs: Long
    ): Result<String> = withContext(Dispatchers.Main) {
        val outDir = File(context.filesDir, "extracted_audio").apply { mkdirs() }
        val outFile = File(outDir, "extracted_${System.currentTimeMillis()}.mp4")
        if (outFile.exists()) outFile.delete()

        suspendCancellableCoroutine { cont ->
            val mediaItem = MediaItem.Builder()
                .setUri(Uri.parse(sourceUri))
                .setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(trimStartMs.coerceAtLeast(0L))
                        .setEndPositionMs(trimEndMs.coerceAtLeast(trimStartMs + 250L))
                        .build()
                )
                .build()
            val edited = EditedMediaItem.Builder(mediaItem)
                .setRemoveVideo(true)
                .build()

            val transformer = Transformer.Builder(context)
                .addListener(object : Transformer.Listener {
                    override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                        if (cont.isActive) cont.resume(Result.success(Uri.fromFile(outFile).toString()))
                    }

                    override fun onError(
                        composition: Composition,
                        exportResult: ExportResult,
                        exportException: ExportException
                    ) {
                        outFile.delete()
                        if (cont.isActive) cont.resume(Result.failure(exportException))
                    }
                })
                .build()

            cont.invokeOnCancellation { runCatching { transformer.cancel() } }
            runCatching { transformer.start(edited, outFile.absolutePath) }
                .onFailure { err ->
                    outFile.delete()
                    if (cont.isActive) cont.resume(Result.failure(err))
                }
        }
    }
}
