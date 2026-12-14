package com.example.editor.engine

import android.content.Context
import android.net.Uri
import android.util.Log
import android.view.SurfaceView
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.transformer.CompositionPlayer
import com.example.data.local.AspectRatioPreset
import com.example.data.local.ClipVisualEffects
import com.example.data.local.ExportResolution
import com.example.data.local.TimelineClipSnapshot
import com.example.data.local.TrackType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class PreviewEngineMode {
    EXO_FALLBACK,
    COMPOSITION_EXPERIMENTAL
}

data class PreviewUiState(
    val isPlaying: Boolean = false,
    val playheadMs: Long = 0L,
    val totalDurationMs: Long = 0L,
    val activeMode: PreviewEngineMode = PreviewEngineMode.EXO_FALLBACK,
    val activeImageUri: String? = null,
    val activeImageRotation: Int = 0,
    val activeVisualEffects: ClipVisualEffects = ClipVisualEffects(),
    val activeClipStartMs: Long = 0L,
    val activeClipDurationMs: Long = 5000L,
    val activePipClipId: String? = null,
    val fallbackMessage: String? = null
)

/**
 * Isolates experimental Media3 CompositionPlayer behind a clean boundary and defaults to a
 * reliable ExoPlayer + synchronized PIP ExoPlayer + Audio ExoPlayer + Compose Overlay engine.
 */
@OptIn(UnstableApi::class)
class StudioPreviewEngine(
    private val context: Context,
    private val scope: CoroutineScope
) {
    private val _state = MutableStateFlow(PreviewUiState())
    val state: StateFlow<PreviewUiState> = _state.asStateFlow()

    private var videoPlayer: ExoPlayer? = null
    private var pipPlayer: ExoPlayer? = null
    private var audioPlayer: ExoPlayer? = null
    private var experimentalCompositionPlayer: CompositionPlayer? = null
    private var attachedSurfaceView: SurfaceView? = null
    private var attachedPipSurfaceView: SurfaceView? = null

    private var visualSegments: List<VisualSegment> = emptyList()
    private var audioClips: List<TimelineClipSnapshot> = emptyList()
    private var pipClips: List<TimelineClipSnapshot> = emptyList()
    private var currentActiveAudioId: String? = null
    private var currentActivePipId: String? = null
    private var lastAppliedVideoEffects: ClipVisualEffects? = null
    private var playTickerJob: Job? = null

    private data class VisualSegment(
        val clip: TimelineClipSnapshot,
        val startMs: Long,
        val endMs: Long
    )

    fun attachSurface(surfaceView: SurfaceView) {
        attachedSurfaceView = surfaceView
        videoPlayer?.setVideoSurfaceView(surfaceView)
        experimentalCompositionPlayer?.setVideoSurfaceView(surfaceView)
    }

    fun attachPipSurface(surfaceView: SurfaceView?) {
        attachedPipSurfaceView = surfaceView
        pipPlayer?.setVideoSurfaceView(surfaceView)
    }

    fun loadTimeline(
        clips: List<TimelineClipSnapshot>,
        aspectRatio: AspectRatioPreset,
        useExperimentalComposition: Boolean = false
    ) {
        val visuals = clips
            .filter { it.trackType == TrackType.VIDEO.name || it.trackType == TrackType.IMAGE.name }
            .sortedBy { it.orderIndex }

        var cursor = 0L
        visualSegments = visuals.map { clip ->
            val start = cursor
            val end = cursor + clip.effectiveDurationMs
            cursor = end
            VisualSegment(clip, start, end)
        }

        audioClips = clips
            .filter { it.trackType == TrackType.AUDIO.name }
            .sortedBy { it.timelineStartMs }

        pipClips = clips
            .filter { it.trackType == TrackType.PIP_VIDEO.name }
            .sortedBy { it.orderIndex }

        val totalMs = maxOf(
            cursor,
            audioClips.maxOfOrNull { it.timelineStartMs + it.effectiveDurationMs } ?: 0L,
            clips.filter {
                it.trackType == TrackType.TEXT.name ||
                    it.trackType == TrackType.OVERLAY.name ||
                    it.trackType == TrackType.PIP_VIDEO.name
            }.maxOfOrNull { it.timelineStartMs + it.effectiveDurationMs } ?: 0L
        )

        if (visuals.isEmpty()) {
            pause()
            releasePlayers()
            _state.value = PreviewUiState(totalDurationMs = totalMs)
            return
        }

        if (useExperimentalComposition &&
            clips.none { it.trackType == TrackType.TEXT.name || it.trackType == TrackType.OVERLAY.name }
        ) {
            val loadedExp = tryLoadExperimentalComposition(clips, aspectRatio, totalMs)
            if (loadedExp) return
        }

        loadReliableExoFallback(visuals, totalMs)
    }

    private fun tryLoadExperimentalComposition(
        clips: List<TimelineClipSnapshot>,
        aspectRatio: AspectRatioPreset,
        totalMs: Long
    ): Boolean {
        return try {
            releasePlayers()
            val comp = CompositionBuilder.buildComposition(
                context = context,
                clips = clips,
                aspectRatio = aspectRatio,
                resolution = ExportResolution.HD_720,
                targetFps = 30
            )
            val player = CompositionPlayer.Builder(context).build().apply {
                attachedSurfaceView?.let { setVideoSurfaceView(it) }
                addListener(object : Player.Listener {
                    override fun onPlayerError(error: PlaybackException) {
                        Log.w("StudioPreview", "Experimental CompositionPlayer failed; falling back to ExoPlayer", error)
                        val visuals = visualSegments.map { it.clip }
                        loadReliableExoFallback(visuals, totalMs, "Switched to reliable ExoPlayer fallback")
                    }
                })
                setComposition(comp)
                prepare()
            }
            experimentalCompositionPlayer = player
            _state.value = _state.value.copy(
                activeMode = PreviewEngineMode.COMPOSITION_EXPERIMENTAL,
                totalDurationMs = totalMs,
                activeImageUri = null,
                fallbackMessage = null
            )
            true
        } catch (t: Throwable) {
            Log.w("StudioPreview", "CompositionPlayer unavailable; using ExoPlayer fallback", t)
            false
        }
    }

    private fun loadReliableExoFallback(
        visuals: List<TimelineClipSnapshot>,
        totalMs: Long,
        fallbackNote: String? = null
    ) {
        experimentalCompositionPlayer?.release()
        experimentalCompositionPlayer = null

        val exo = videoPlayer ?: ExoPlayer.Builder(context).build().also { player ->
            videoPlayer = player
            attachedSurfaceView?.let { player.setVideoSurfaceView(it) }
            player.addListener(object : Player.Listener {
                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_ENDED && _state.value.isPlaying) {
                        pause()
                        seekTo(0L)
                    }
                }
            })
        }

        val videoItems = visuals.filter { it.trackType == TrackType.VIDEO.name }.map { clip ->
            MediaItem.Builder()
                .setMediaId(clip.id)
                .setUri(Uri.parse(clip.sourceUri))
                .setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(clip.trimStartMs.coerceAtLeast(0L))
                        .setEndPositionMs(clip.trimEndMs.coerceAtLeast(clip.trimStartMs + 250L))
                        .build()
                )
                .build()
        }

        if (videoItems.isNotEmpty()) {
            lastAppliedVideoEffects = null
            val initialFx = visuals.firstOrNull { it.trackType == TrackType.VIDEO.name }?.visualEffects ?: ClipVisualEffects()
            runCatching {
                exo.setVideoEffects(StudioEffectsEngine.buildEffectsForVisualEffects(initialFx))
                lastAppliedVideoEffects = initialFx
            }.onFailure { err ->
                Log.w("StudioPreview", "ExoPlayer video effects fallback without GPU chain: ${err.message}")
            }
            exo.setMediaItems(videoItems, false)
            exo.prepare()
        } else {
            exo.clearMediaItems()
        }

        if (audioPlayer == null) {
            audioPlayer = ExoPlayer.Builder(context).build()
        }
        if (pipClips.isNotEmpty() && pipPlayer == null) {
            pipPlayer = ExoPlayer.Builder(context).build().also { pp ->
                attachedPipSurfaceView?.let { pp.setVideoSurfaceView(it) }
            }
        }

        val clampedPlayhead = _state.value.playheadMs.coerceIn(0L, totalMs)
        _state.value = _state.value.copy(
            activeMode = PreviewEngineMode.EXO_FALLBACK,
            totalDurationMs = totalMs,
            playheadMs = clampedPlayhead,
            fallbackMessage = fallbackNote
        )
        syncFallbackToPlayhead(clampedPlayhead, shouldPlay = _state.value.isPlaying)
    }

    fun togglePlayPause() {
        if (_state.value.isPlaying) pause() else play()
    }

    fun play() {
        val total = _state.value.totalDurationMs
        if (total <= 0L) return
        if (_state.value.playheadMs >= total - 50L) {
            seekTo(0L)
        }
        _state.value = _state.value.copy(isPlaying = true)
        if (_state.value.activeMode == PreviewEngineMode.COMPOSITION_EXPERIMENTAL) {
            experimentalCompositionPlayer?.play()
        } else {
            syncFallbackToPlayhead(_state.value.playheadMs, shouldPlay = true)
        }
        startTicker()
    }

    fun pause() {
        _state.value = _state.value.copy(isPlaying = false)
        playTickerJob?.cancel()
        playTickerJob = null
        experimentalCompositionPlayer?.pause()
        videoPlayer?.pause()
        pipPlayer?.pause()
        audioPlayer?.pause()
    }

    fun seekTo(targetMs: Long) {
        val total = _state.value.totalDurationMs
        val clamped = targetMs.coerceIn(0L, total.coerceAtLeast(0L))
        _state.value = _state.value.copy(playheadMs = clamped)

        if (_state.value.activeMode == PreviewEngineMode.COMPOSITION_EXPERIMENTAL) {
            experimentalCompositionPlayer?.seekTo(clamped)
        } else {
            syncFallbackToPlayhead(clamped, shouldPlay = _state.value.isPlaying)
        }
    }

    private fun startTicker() {
        playTickerJob?.cancel()
        playTickerJob = scope.launch(Dispatchers.Main) {
            var lastTick = System.currentTimeMillis()
            while (isActive && _state.value.isPlaying) {
                delay(33L) // ~30Hz timeline & overlay sync
                val now = System.currentTimeMillis()
                val delta = (now - lastTick).coerceIn(1L, 120L)
                lastTick = now

                val nextMs = if (_state.value.activeMode == PreviewEngineMode.COMPOSITION_EXPERIMENTAL) {
                    experimentalCompositionPlayer?.currentPosition ?: (_state.value.playheadMs + delta)
                } else {
                    val seg = visualSegments.firstOrNull { _state.value.playheadMs in it.startMs..it.endMs }
                    if (seg != null && seg.clip.trackType == TrackType.VIDEO.name && videoPlayer?.isPlaying == true) {
                        val exo = videoPlayer
                        val idx = visualSegments.filter { it.clip.trackType == TrackType.VIDEO.name }
                            .indexOfFirst { it.clip.id == seg.clip.id }
                        if (exo != null && idx >= 0 && exo.currentMediaItemIndex == idx) {
                            val localPos = (exo.currentPosition / seg.clip.speed.coerceIn(0.25f, 4f)).toLong()
                            (seg.startMs + localPos).coerceAtMost(seg.endMs)
                        } else {
                            _state.value.playheadMs + delta
                        }
                    } else {
                        _state.value.playheadMs + delta
                    }
                }

                val total = _state.value.totalDurationMs
                if (nextMs >= total && total > 0L) {
                    pause()
                    seekTo(0L)
                    break
                } else {
                    _state.value = _state.value.copy(playheadMs = nextMs)
                    if (_state.value.activeMode == PreviewEngineMode.EXO_FALLBACK) {
                        updateActiveVisualAndAudio(nextMs, shouldPlay = true)
                    }
                }
            }
        }
    }

    private fun syncFallbackToPlayhead(playheadMs: Long, shouldPlay: Boolean) {
        updateActiveVisualAndAudio(playheadMs, shouldPlay, forceSeek = true)
    }

    private fun updateActiveVisualAndAudio(playheadMs: Long, shouldPlay: Boolean, forceSeek: Boolean = false) {
        val seg = visualSegments.firstOrNull { playheadMs in it.startMs..it.endMs } ?: visualSegments.lastOrNull()
        val exo = videoPlayer

        if (seg != null) {
            if (seg.clip.trackType == TrackType.IMAGE.name) {
                exo?.pause()
                _state.value = _state.value.copy(
                    activeImageUri = seg.clip.sourceUri,
                    activeImageRotation = seg.clip.rotationDegrees,
                    activeVisualEffects = seg.clip.visualEffects,
                    activeClipStartMs = seg.startMs,
                    activeClipDurationMs = (seg.endMs - seg.startMs).coerceAtLeast(250L)
                )
            } else {
                _state.value = _state.value.copy(
                    activeImageUri = null,
                    activeImageRotation = seg.clip.rotationDegrees,
                    activeVisualEffects = seg.clip.visualEffects,
                    activeClipStartMs = seg.startMs,
                    activeClipDurationMs = (seg.endMs - seg.startMs).coerceAtLeast(250L)
                )
                val videoOnlyList = visualSegments.filter { it.clip.trackType == TrackType.VIDEO.name }
                val mediaIndex = videoOnlyList.indexOfFirst { it.clip.id == seg.clip.id }
                if (exo != null && mediaIndex >= 0) {
                    if (lastAppliedVideoEffects != seg.clip.visualEffects) {
                        val wasPlaying = exo.isPlaying
                        runCatching {
                            exo.setVideoEffects(StudioEffectsEngine.buildEffectsForVisualEffects(seg.clip.visualEffects))
                            exo.prepare()
                            lastAppliedVideoEffects = seg.clip.visualEffects
                        }.onFailure { err ->
                            Log.w("StudioPreview", "Failed updating live video effects: ${err.message}")
                        }
                        if (wasPlaying || shouldPlay) exo.play()
                    }
                    val offsetInClipMs = ((playheadMs - seg.startMs).coerceAtLeast(0L) * seg.clip.speed).toLong()
                    if (forceSeek || exo.currentMediaItemIndex != mediaIndex) {
                        exo.seekTo(mediaIndex, offsetInClipMs)
                    }
                    exo.playbackParameters = PlaybackParameters(seg.clip.speed.coerceIn(0.25f, 4.0f))
                    exo.volume = if (seg.clip.isMuted) 0f else seg.clip.volume.coerceIn(0f, 1f)
                    if (shouldPlay && !exo.isPlaying) exo.play() else if (!shouldPlay && exo.isPlaying) exo.pause()
                }
            }
        }

        // Synchronize PIP Video Track player
        val activePip = pipClips.lastOrNull {
            playheadMs in it.timelineStartMs..(it.timelineStartMs + it.effectiveDurationMs)
        }
        _state.value = _state.value.copy(activePipClipId = activePip?.id)
        val pPlayer = pipPlayer
        if (pPlayer != null) {
            if (activePip == null) {
                if (pPlayer.isPlaying) pPlayer.pause()
                currentActivePipId = null
            } else {
                attachedPipSurfaceView?.let { pPlayer.setVideoSurfaceView(it) }
                if (currentActivePipId != activePip.id) {
                    currentActivePipId = activePip.id
                    val item = MediaItem.Builder()
                        .setUri(Uri.parse(activePip.sourceUri))
                        .setClippingConfiguration(
                            MediaItem.ClippingConfiguration.Builder()
                                .setStartPositionMs(activePip.trimStartMs.coerceAtLeast(0L))
                                .setEndPositionMs(activePip.trimEndMs.coerceAtLeast(activePip.trimStartMs + 250L))
                                .build()
                        )
                        .build()
                    val pipFx = activePip.overlayPayload?.let {
                        StudioEffectsEngine.buildChromaKeyEffect(it.chromaKeyColor, it.chromaSimilarity)
                    }
                    runCatching {
                        pPlayer.setVideoEffects(if (pipFx != null) listOf(pipFx) else emptyList())
                    }
                    pPlayer.setMediaItem(item)
                    pPlayer.prepare()
                    val offset = (playheadMs - activePip.timelineStartMs).coerceAtLeast(0L)
                    pPlayer.seekTo(offset)
                } else if (forceSeek) {
                    val offset = (playheadMs - activePip.timelineStartMs).coerceAtLeast(0L)
                    pPlayer.seekTo(offset)
                }
                pPlayer.volume = if (activePip.isMuted) 0f else activePip.volume.coerceIn(0f, 1f)
                if (shouldPlay && !pPlayer.isPlaying) pPlayer.play() else if (!shouldPlay && pPlayer.isPlaying) pPlayer.pause()
            }
        }

        // Synchronize secondary Audio Track player
        val activeAudio = audioClips.firstOrNull {
            playheadMs in it.timelineStartMs..(it.timelineStartMs + it.effectiveDurationMs)
        }
        val aPlayer = audioPlayer ?: return
        if (activeAudio == null) {
            if (aPlayer.isPlaying) aPlayer.pause()
            currentActiveAudioId = null
        } else {
            if (currentActiveAudioId != activeAudio.id) {
                currentActiveAudioId = activeAudio.id
                val item = MediaItem.Builder()
                    .setUri(Uri.parse(activeAudio.sourceUri))
                    .setClippingConfiguration(
                        MediaItem.ClippingConfiguration.Builder()
                            .setStartPositionMs(activeAudio.trimStartMs.coerceAtLeast(0L))
                            .setEndPositionMs(activeAudio.trimEndMs.coerceAtLeast(activeAudio.trimStartMs + 250L))
                            .build()
                    )
                    .build()
                aPlayer.setMediaItem(item)
                aPlayer.prepare()
                val offset = (playheadMs - activeAudio.timelineStartMs).coerceAtLeast(0L)
                aPlayer.seekTo(offset)
            } else if (forceSeek) {
                val offset = (playheadMs - activeAudio.timelineStartMs).coerceAtLeast(0L)
                aPlayer.seekTo(offset)
            }
            aPlayer.volume = if (activeAudio.isMuted) 0f else activeAudio.volume.coerceIn(0f, 1f)
            if (shouldPlay && !aPlayer.isPlaying) aPlayer.play() else if (!shouldPlay && aPlayer.isPlaying) aPlayer.pause()
        }
    }

    fun release() {
        pause()
        releasePlayers()
    }

    private fun releasePlayers() {
        experimentalCompositionPlayer?.release()
        experimentalCompositionPlayer = null
        videoPlayer?.release()
        videoPlayer = null
        pipPlayer?.release()
        pipPlayer = null
        audioPlayer?.release()
        audioPlayer = null
        currentActiveAudioId = null
        currentActivePipId = null
    }
}
