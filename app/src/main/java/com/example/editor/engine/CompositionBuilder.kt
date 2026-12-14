package com.example.editor.engine

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.OverlaySettings
import androidx.media3.common.VideoCompositorSettings
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.ChannelMixingAudioProcessor
import androidx.media3.common.audio.ChannelMixingMatrix
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BitmapOverlay
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.Presentation
import androidx.media3.effect.ScaleAndRotateTransformation
import androidx.media3.effect.SpeedChangeEffect
import androidx.media3.effect.StaticOverlaySettings
import androidx.media3.effect.TextureOverlay
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import com.example.data.local.AspectRatioPreset
import com.example.data.local.ExportResolution
import com.example.data.local.OverlayLayerPayload
import com.example.data.local.TextOverlayPayload
import com.example.data.local.TimelineClipSnapshot
import com.example.data.local.TrackType
import kotlin.math.roundToInt

@OptIn(UnstableApi::class)
object CompositionBuilder {

    fun computeOutputDimensions(
        aspectRatio: AspectRatioPreset,
        resolution: ExportResolution
    ): Pair<Int, Int> {
        val shortSide = resolution.shortSide
        val (w, h) = when (aspectRatio) {
            AspectRatioPreset.PORTRAIT_9_16 -> shortSide to ((shortSide * 16f / 9f).roundToInt())
            AspectRatioPreset.LANDSCAPE_16_9 -> ((shortSide * 16f / 9f).roundToInt()) to shortSide
            AspectRatioPreset.SQUARE_1_1 -> shortSide to shortSide
            AspectRatioPreset.SOCIAL_4_5 -> shortSide to ((shortSide * 5f / 4f).roundToInt())
        }
        val evenW = (w / 2) * 2
        val evenH = (h / 2) * 2
        return evenW.coerceAtLeast(360) to evenH.coerceAtLeast(360)
    }

    fun buildComposition(
        context: Context,
        clips: List<TimelineClipSnapshot>,
        aspectRatio: AspectRatioPreset,
        resolution: ExportResolution,
        targetFps: Int
    ): Composition {
        val (outW, outH) = computeOutputDimensions(aspectRatio, resolution)
        val visualClips = clips
            .filter { it.trackType == TrackType.VIDEO.name || it.trackType == TrackType.IMAGE.name }
            .sortedBy { it.orderIndex }

        require(visualClips.isNotEmpty()) { "Add at least one video or image clip before exporting." }

        val editedVisualItems = visualClips.map { clip ->
            buildVisualEditedItem(clip, targetFps)
        }

        val visualSequence = EditedMediaItemSequence.Builder(editedVisualItems).build()
        val sequences = mutableListOf(visualSequence)

        // Secondary PIP Video overlay tracks (keep sequence indices 1..N before audio-only tracks)
        val pipClips = clips
            .filter { it.trackType == TrackType.PIP_VIDEO.name && it.sourceUri.isNotBlank() }
            .sortedBy { it.orderIndex }

        pipClips.forEach { pip ->
            val pipSeqBuilder = EditedMediaItemSequence.Builder(setOf(C.TRACK_TYPE_VIDEO))
            if (pip.timelineStartMs > 0L) {
                pipSeqBuilder.addGap(pip.timelineStartMs * 1000L)
            }
            pipSeqBuilder.addItem(buildPipVideoEditedItem(pip))
            sequences.add(pipSeqBuilder.build())
        }

        val audioClips = clips
            .filter { it.trackType == TrackType.AUDIO.name && !it.isMuted && it.volume > 0.01f }
            .sortedBy { it.timelineStartMs }

        if (audioClips.isNotEmpty()) {
            val editedAudioItems = audioClips.map { audio ->
                buildAudioEditedItem(audio)
            }
            sequences.add(EditedMediaItemSequence.Builder(editedAudioItems).build())
        }

        // Unlimited Bitmap Overlays (Photos, Pro Stickers, Cinema HUDs, Keyframes) + Multilingual Animated Text
        val textureOverlays = mutableListOf<TextureOverlay>()

        val overlayClips = clips
            .filter { it.trackType == TrackType.OVERLAY.name }
            .sortedBy { it.orderIndex }

        overlayClips.forEach { clip ->
            val payload = clip.overlayPayload ?: OverlayLayerPayload()
            val bmp = when (payload.kind) {
                "photo" -> OverlayBitmapRenderer.loadPhotoOverlayBitmap(
                    context = context,
                    uriString = clip.sourceUri,
                    maxSize = (maxOf(outW, outH) * 0.7f).toInt().coerceIn(360, 1080),
                    chromaKeyColor = payload.chromaKeyColor,
                    chromaSimilarity = payload.chromaSimilarity
                )
                else -> OverlayBitmapRenderer.renderStickerBitmap(payload.stickerId, sizePx = 512)
            }
            if (bmp != null) {
                val startUs = clip.timelineStartMs.coerceAtLeast(0L) * 1000L
                val endUs = (clip.timelineStartMs + clip.effectiveDurationMs).coerceAtLeast(clip.timelineStartMs + 250L) * 1000L
                textureOverlays.add(AnimatedLayerBitmapOverlay(bmp, startUs, endUs, payload))
            }
        }

        val textClips = clips
            .filter { it.trackType == TrackType.TEXT.name && it.textPayload?.text?.isNotBlank() == true }
            .sortedBy { it.orderIndex }

        textClips.forEach { clip ->
            val payload = clip.textPayload ?: return@forEach
            val bitmap = BitmapTextRenderer.renderCompactTextBitmap(context, payload, outW)
            val startUs = clip.timelineStartMs.coerceAtLeast(0L) * 1000L
            val endUs = (clip.timelineStartMs + clip.effectiveDurationMs).coerceAtLeast(clip.timelineStartMs + 250L) * 1000L
            textureOverlays.add(AnimatedTextBitmapOverlay(bitmap, startUs, endUs, payload))
        }

        val compositionVideoEffects = mutableListOf<Effect>(
            Presentation.createForWidthAndHeight(outW, outH, Presentation.LAYOUT_SCALE_TO_FIT)
        )
        if (textureOverlays.isNotEmpty()) {
            compositionVideoEffects.add(OverlayEffect(textureOverlays))
        }

        val compBuilder = Composition.Builder(sequences)
            .setEffects(Effects(emptyList(), compositionVideoEffects))

        if (pipClips.isNotEmpty()) {
            compBuilder.setVideoCompositorSettings(PipVideoCompositorSettings(outW, outH, pipClips))
        }

        return compBuilder.build()
    }

    private fun buildVisualEditedItem(clip: TimelineClipSnapshot, targetFps: Int): EditedMediaItem {
        val isImage = clip.trackType == TrackType.IMAGE.name
        val mediaItemBuilder = MediaItem.Builder().setUri(Uri.parse(clip.sourceUri))

        if (isImage) {
            mediaItemBuilder.setImageDurationMs(clip.effectiveDurationMs.coerceAtLeast(500L))
        } else {
            mediaItemBuilder.setClippingConfiguration(
                MediaItem.ClippingConfiguration.Builder()
                    .setStartPositionMs(clip.trimStartMs.coerceAtLeast(0L))
                    .setEndPositionMs(clip.trimEndMs.coerceAtLeast(clip.trimStartMs + 250L))
                    .build()
            )
        }

        val videoEffects = mutableListOf<Effect>()
        if (clip.rotationDegrees % 360 != 0) {
            videoEffects.add(
                ScaleAndRotateTransformation.Builder()
                    .setRotationDegrees((360 - (clip.rotationDegrees % 360)) % 360f)
                    .build()
            )
        }
        videoEffects.addAll(StudioEffectsEngine.buildEffectsForVisualEffects(clip.visualEffects))
        if (!isImage && kotlin.math.abs(clip.speed - 1.0f) > 0.02f) {
            videoEffects.add(SpeedChangeEffect(clip.speed.coerceIn(0.25f, 4.0f)))
        }

        val audioProcessors = mutableListOf<AudioProcessor>()
        if (!isImage && !clip.isMuted && kotlin.math.abs(clip.volume - 1.0f) > 0.02f) {
            audioProcessors.add(createGainProcessor(clip.volume))
        }

        val itemBuilder = EditedMediaItem.Builder(mediaItemBuilder.build())
            .setRemoveAudio(isImage || clip.isMuted || clip.volume <= 0.01f)
            .setEffects(Effects(audioProcessors, videoEffects))

        if (isImage) {
            itemBuilder.setFrameRate(targetFps.coerceIn(24, 60))
        }
        return itemBuilder.build()
    }

    private fun buildPipVideoEditedItem(clip: TimelineClipSnapshot): EditedMediaItem {
        val mediaItem = MediaItem.Builder()
            .setUri(Uri.parse(clip.sourceUri))
            .setClippingConfiguration(
                MediaItem.ClippingConfiguration.Builder()
                    .setStartPositionMs(clip.trimStartMs.coerceAtLeast(0L))
                    .setEndPositionMs(clip.trimEndMs.coerceAtLeast(clip.trimStartMs + 250L))
                    .build()
            )
            .build()

        val videoEffects = mutableListOf<Effect>()
        val payload = clip.overlayPayload ?: OverlayLayerPayload(kind = "pip_video")
        StudioEffectsEngine.buildChromaKeyEffect(payload.chromaKeyColor, payload.chromaSimilarity)?.let {
            videoEffects.add(it)
        }
        videoEffects.addAll(StudioEffectsEngine.buildEffectsForVisualEffects(clip.visualEffects))

        return EditedMediaItem.Builder(mediaItem)
            .setRemoveAudio(clip.isMuted || clip.volume <= 0.01f)
            .setEffects(Effects(emptyList(), videoEffects))
            .build()
    }

    private fun buildAudioEditedItem(clip: TimelineClipSnapshot): EditedMediaItem {
        val mediaItem = MediaItem.Builder()
            .setUri(Uri.parse(clip.sourceUri))
            .setClippingConfiguration(
                MediaItem.ClippingConfiguration.Builder()
                    .setStartPositionMs(clip.trimStartMs.coerceAtLeast(0L))
                    .setEndPositionMs(clip.trimEndMs.coerceAtLeast(clip.trimStartMs + 250L))
                    .build()
            )
            .build()

        val audioProcessors = mutableListOf<AudioProcessor>()
        if (kotlin.math.abs(clip.volume - 1.0f) > 0.02f) {
            audioProcessors.add(createGainProcessor(clip.volume))
        }

        return EditedMediaItem.Builder(mediaItem)
            .setRemoveVideo(true)
            .setEffects(Effects(audioProcessors, emptyList()))
            .build()
    }

    private fun createGainProcessor(volume: Float): ChannelMixingAudioProcessor {
        val gain = volume.coerceIn(0f, 2f)
        return ChannelMixingAudioProcessor().apply {
            putChannelMixingMatrix(
                ChannelMixingMatrix.createForConstantGain(1, 2).scaleBy(gain)
            )
            putChannelMixingMatrix(
                ChannelMixingMatrix.createForConstantGain(2, 2).scaleBy(gain)
            )
        }
    }

    private class PipVideoCompositorSettings(
        private val outW: Int,
        private val outH: Int,
        private val pipClips: List<TimelineClipSnapshot>
    ) : VideoCompositorSettings {
        private val baseSettings = StaticOverlaySettings.Builder().setAlphaScale(1f).build()
        private val hiddenSettings = StaticOverlaySettings.Builder().setAlphaScale(0f).build()

        override fun getOutputSize(inputSizes: List<Size>): Size = Size(outW, outH)

        override fun getOverlaySettings(inputId: Int, presentationTimeUs: Long): OverlaySettings {
            if (inputId <= 0) return baseSettings
            val pip = pipClips.getOrNull(inputId - 1) ?: return hiddenSettings
            val startUs = pip.timelineStartMs.coerceAtLeast(0L) * 1000L
            val endUs = (pip.timelineStartMs + pip.effectiveDurationMs).coerceAtLeast(pip.timelineStartMs + 250L) * 1000L
            if (presentationTimeUs !in startUs..endUs) return hiddenSettings

            val payload = pip.overlayPayload ?: OverlayLayerPayload(kind = "pip_video")
            val durationUs = (endUs - startUs).coerceAtLeast(1L)
            val elapsedUs = (presentationTimeUs - startUs).coerceAtLeast(0L)
            val progress = (elapsedUs.toFloat() / durationUs.toFloat()).coerceIn(0f, 1f)
            val eval = KeyframeEvaluator.evaluateOverlay(payload, progress, elapsedUs / 1000L)

            val anchorX = (eval.posX * 2f - 1f).coerceIn(-0.98f, 0.98f)
            val anchorY = (1f - eval.posY * 2f).coerceIn(-0.98f, 0.98f)
            return StaticOverlaySettings.Builder()
                .setBackgroundFrameAnchor(anchorX, anchorY)
                .setOverlayFrameAnchor(0f, 0f)
                .setScale(eval.scale, eval.scale)
                .setRotationDegrees(-eval.rotationDeg)
                .setAlphaScale(eval.opacity)
                .build()
        }
    }

    private class AnimatedLayerBitmapOverlay(
        private val bitmap: Bitmap,
        private val startUs: Long,
        private val endUs: Long,
        private val payload: OverlayLayerPayload
    ) : BitmapOverlay() {
        private val hiddenSettings = StaticOverlaySettings.Builder().setAlphaScale(0f).build()

        override fun getBitmap(presentationTimeUs: Long): Bitmap = bitmap

        override fun getOverlaySettings(presentationTimeUs: Long): StaticOverlaySettings {
            if (presentationTimeUs !in startUs..endUs) return hiddenSettings
            val durationUs = (endUs - startUs).coerceAtLeast(1L)
            val elapsedUs = (presentationTimeUs - startUs).coerceAtLeast(0L)
            val progress = (elapsedUs.toFloat() / durationUs.toFloat()).coerceIn(0f, 1f)
            val eval = KeyframeEvaluator.evaluateOverlay(payload, progress, elapsedUs / 1000L)

            val anchorX = (eval.posX * 2f - 1f).coerceIn(-0.98f, 0.98f)
            val anchorY = (1f - eval.posY * 2f).coerceIn(-0.98f, 0.98f)
            return StaticOverlaySettings.Builder()
                .setBackgroundFrameAnchor(anchorX, anchorY)
                .setOverlayFrameAnchor(0f, 0f)
                .setScale(eval.scale, eval.scale)
                .setRotationDegrees(-eval.rotationDeg)
                .setAlphaScale(eval.opacity)
                .build()
        }
    }

    private class AnimatedTextBitmapOverlay(
        private val bitmap: Bitmap,
        private val startUs: Long,
        private val endUs: Long,
        private val payload: TextOverlayPayload
    ) : BitmapOverlay() {
        private val hiddenSettings = StaticOverlaySettings.Builder().setAlphaScale(0f).build()

        override fun getBitmap(presentationTimeUs: Long): Bitmap = bitmap

        override fun getOverlaySettings(presentationTimeUs: Long): StaticOverlaySettings {
            if (presentationTimeUs !in startUs..endUs) return hiddenSettings
            val durationUs = (endUs - startUs).coerceAtLeast(1L)
            val elapsedUs = (presentationTimeUs - startUs).coerceAtLeast(0L)
            val progress = (elapsedUs.toFloat() / durationUs.toFloat()).coerceIn(0f, 1f)
            val eval = KeyframeEvaluator.evaluateText(payload, progress, elapsedUs / 1000L)

            val anchorX = (eval.posX * 2f - 1f).coerceIn(-0.96f, 0.96f)
            val anchorY = (1f - eval.posY * 2f).coerceIn(-0.96f, 0.96f)
            return StaticOverlaySettings.Builder()
                .setBackgroundFrameAnchor(anchorX, anchorY)
                .setOverlayFrameAnchor(0f, 0f)
                .setScale(eval.scale, eval.scale)
                .setRotationDegrees(-eval.rotationDeg)
                .setAlphaScale(eval.opacity)
                .build()
        }
    }
}
