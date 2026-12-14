package com.example.ui.editor

import android.content.Context
import android.net.Uri
import android.view.SurfaceView
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiDirectorPlan
import com.example.ai.AiEditingAssistant
import com.example.ai.AiStudioUiState
import com.example.data.local.AspectRatioPreset
import com.example.data.local.ClipVisualEffects
import com.example.data.local.ExportQuality
import com.example.data.local.ExportResolution
import com.example.data.local.OverlayLayerPayload
import com.example.data.local.PreferencesRepository
import com.example.data.local.TextOverlayPayload
import com.example.data.local.TimelineClipSnapshot
import com.example.data.local.TimelineSnapshot
import com.example.data.local.TrackType
import com.example.data.repository.ProjectRepository
import com.example.editor.engine.BuiltInAudioTrack
import com.example.editor.engine.CategoryStudioBlueprint
import com.example.editor.engine.ExportUiState
import com.example.editor.engine.MediaMetadataInspector
import com.example.editor.engine.PreviewEngineMode
import com.example.editor.engine.StudioCategoryCatalog
import com.example.editor.engine.StudioFilterCatalog
import com.example.editor.engine.StudioFilterPreset
import com.example.editor.engine.StudioPreviewEngine
import com.example.editor.engine.StudioStickerPreset
import com.example.editor.engine.TransformerExporter
import com.example.editor.engine.VideoEditCategory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.abs

data class EditorUiState(
    val isLoading: Boolean = true,
    val projectId: String = "",
    val title: String = "HK Cut",
    val aspectRatio: AspectRatioPreset = AspectRatioPreset.PORTRAIT_9_16,
    val clips: List<TimelineClipSnapshot> = emptyList(),
    val selectedClipId: String? = null,
    val playheadMs: Long = 0L,
    val totalDurationMs: Long = 0L,
    val isPlaying: Boolean = false,
    val zoomScale: Float = 1.0f,
    val markersMs: List<Long> = emptyList(),
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val previewMode: PreviewEngineMode = PreviewEngineMode.EXO_FALLBACK,
    val useExperimentalComposition: Boolean = false,
    val activeImageUri: String? = null,
    val activeImageRotation: Int = 0,
    val activeVisualEffects: ClipVisualEffects = ClipVisualEffects(),
    val activeClipStartMs: Long = 0L,
    val activeClipDurationMs: Long = 5000L,
    val activePipClipId: String? = null,
    val defaultResolution: ExportResolution = ExportResolution.FHD_1080,
    val defaultFps: Int = 30,
    val snapToPlayhead: Boolean = true,
    val isBusy: Boolean = false,
    val statusMessage: String? = null,
    val starterAudio: List<BuiltInAudioTrack> = emptyList()
) {
    val selectedClip: TimelineClipSnapshot?
        get() = clips.firstOrNull { it.id == selectedClipId }
}

class EditorViewModel(
    private val appContext: Context,
    private val projectId: String,
    private val projectRepository: ProjectRepository,
    private val prefsRepository: PreferencesRepository
) : ViewModel() {

    private val previewEngine = StudioPreviewEngine(appContext, viewModelScope)
    private val exporter = TransformerExporter(appContext)
    private val aiAssistant = AiEditingAssistant(appContext, viewModelScope)

    val exportState: StateFlow<ExportUiState> = exporter.exportState
    val aiState: StateFlow<AiStudioUiState> = aiAssistant.uiState

    private val undoStack = ArrayDeque<TimelineSnapshot>()
    private val redoStack = ArrayDeque<TimelineSnapshot>()

    private val _editorData = MutableStateFlow(EditorUiState(projectId = projectId))

    val uiState: StateFlow<EditorUiState> = combine(
        _editorData,
        previewEngine.state
    ) { editor, preview ->
        editor.copy(
            playheadMs = preview.playheadMs,
            totalDurationMs = maxOf(editor.totalDurationMs, preview.totalDurationMs),
            isPlaying = preview.isPlaying,
            previewMode = preview.activeMode,
            activeImageUri = preview.activeImageUri,
            activeImageRotation = preview.activeImageRotation,
            activeVisualEffects = preview.activeVisualEffects,
            activeClipStartMs = preview.activeClipStartMs,
            activeClipDurationMs = preview.activeClipDurationMs,
            activePipClipId = preview.activePipClipId
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), EditorUiState(projectId = projectId))

    init {
        viewModelScope.launch {
            val prefs = prefsRepository.preferencesFlow.first()
            val starters = MediaMetadataInspector.ensureBuiltInStarterAudio(appContext)
            val data = projectRepository.getProjectWithClips(projectId)
            if (data != null) {
                val clips = normalizeVisualStarts(projectRepository.toSnapshots(data.clips))
                val ratio = AspectRatioPreset.fromLabel(data.project.aspectRatio)
                val duration = ProjectRepository.computeTimelineDurationMs(clips)
                _editorData.value = _editorData.value.copy(
                    isLoading = false,
                    title = data.project.title,
                    aspectRatio = ratio,
                    clips = clips,
                    totalDurationMs = duration,
                    defaultResolution = ExportResolution.fromLabel(prefs.defaultResolution),
                    defaultFps = prefs.defaultFps,
                    snapToPlayhead = prefs.snapToPlayhead,
                    starterAudio = starters
                )
                previewEngine.loadTimeline(clips, ratio, _editorData.value.useExperimentalComposition)
            } else {
                _editorData.value = _editorData.value.copy(isLoading = false, starterAudio = starters)
            }
        }
    }

    fun attachSurface(surfaceView: SurfaceView) {
        previewEngine.attachSurface(surfaceView)
    }

    fun attachPipSurface(surfaceView: SurfaceView?) {
        previewEngine.attachPipSurface(surfaceView)
    }

    fun togglePlayPause() {
        previewEngine.togglePlayPause()
    }

    fun pausePlayback() {
        previewEngine.pause()
    }

    fun seekTo(targetMs: Long) {
        val current = _editorData.value
        val snapped = if (current.snapToPlayhead) snapMsToEdges(targetMs, current.clips) else targetMs
        previewEngine.seekTo(snapped)
    }

    fun stepPlayhead(deltaMs: Long) {
        val next = (_editorData.value.let { previewEngine.state.value.playheadMs } + deltaMs)
            .coerceIn(0L, uiState.value.totalDurationMs)
        previewEngine.seekTo(next)
    }

    fun setZoom(scale: Float) {
        _editorData.value = _editorData.value.copy(zoomScale = scale.coerceIn(0.5f, 3.0f))
    }

    fun selectClip(clipId: String?) {
        _editorData.value = _editorData.value.copy(selectedClipId = clipId)
    }

    fun togglePreviewEngineMode() {
        val nextExp = !_editorData.value.useExperimentalComposition
        _editorData.value = _editorData.value.copy(
            useExperimentalComposition = nextExp,
            statusMessage = if (nextExp) {
                "Experimental CompositionPlayer requested (falls back automatically if unsupported)"
            } else {
                "Switched to reliable ExoPlayer preview engine"
            }
        )
        previewEngine.loadTimeline(_editorData.value.clips, _editorData.value.aspectRatio, nextExp)
    }

    fun clearStatusMessage() {
        _editorData.value = _editorData.value.copy(statusMessage = null)
    }

    fun renameProject(newTitle: String) {
        val clean = newTitle.trim().ifBlank { return }
        _editorData.value = _editorData.value.copy(title = clean)
        viewModelScope.launch {
            projectRepository.saveProjectTimeline(
                projectId = projectId,
                title = clean,
                aspectRatio = _editorData.value.aspectRatio.label,
                clips = _editorData.value.clips
            )
        }
    }

    fun setAspectRatio(preset: AspectRatioPreset) {
        commitTimelineMutation(newAspectRatio = preset) { it }
    }

    fun toggleMarkerAtPlayhead() {
        val pos = previewEngine.state.value.playheadMs
        val current = _editorData.value.markersMs
        val existing = current.firstOrNull { abs(it - pos) < 350L }
        val updated = if (existing != null) current - existing else (current + pos).sorted()
        _editorData.value = _editorData.value.copy(markersMs = updated)
    }

    fun addMediaUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _editorData.value = _editorData.value.copy(isBusy = true)
            try {
                val added = uris.map { uri ->
                    val inspected = MediaMetadataInspector.inspectAndPersistUri(appContext, uri)
                    TimelineClipSnapshot(
                        trackType = if (inspected.isVideo) TrackType.VIDEO.name else TrackType.IMAGE.name,
                        orderIndex = 0,
                        sourceUri = inspected.accessibleUri,
                        title = inspected.title,
                        trimStartMs = 0L,
                        trimEndMs = inspected.durationMs,
                        sourceDurationMs = inspected.durationMs,
                        timelineStartMs = 0L,
                        waveformPeaks = inspected.waveformPeaks
                    )
                }
                commitTimelineMutation { current ->
                    val maxOrder = current.filter {
                        it.trackType == TrackType.VIDEO.name || it.trackType == TrackType.IMAGE.name
                    }.maxOfOrNull { it.orderIndex } ?: -1
                    val appended = added.mapIndexed { idx, c -> c.copy(orderIndex = maxOrder + 1 + idx) }
                    current + appended
                }
            } catch (e: Exception) {
                _editorData.value = _editorData.value.copy(statusMessage = e.localizedMessage ?: "Import failed")
            } finally {
                _editorData.value = _editorData.value.copy(isBusy = false)
            }
        }
    }

    fun addAudioFromUri(uri: Uri) {
        viewModelScope.launch {
            _editorData.value = _editorData.value.copy(isBusy = true)
            try {
                val inspected = MediaMetadataInspector.inspectAndPersistUri(appContext, uri)
                val startAt = previewEngine.state.value.playheadMs
                val audioClip = TimelineClipSnapshot(
                    trackType = TrackType.AUDIO.name,
                    orderIndex = 0,
                    sourceUri = inspected.accessibleUri,
                    title = inspected.title,
                    trimStartMs = 0L,
                    trimEndMs = inspected.durationMs,
                    sourceDurationMs = inspected.durationMs,
                    timelineStartMs = startAt,
                    waveformPeaks = inspected.waveformPeaks
                )
                commitTimelineMutation(selectId = audioClip.id) { it + audioClip }
            } catch (e: Exception) {
                _editorData.value = _editorData.value.copy(statusMessage = e.localizedMessage ?: "Audio import failed")
            } finally {
                _editorData.value = _editorData.value.copy(isBusy = false)
            }
        }
    }

    fun addStarterAudioTrack(track: BuiltInAudioTrack) {
        val startAt = previewEngine.state.value.playheadMs
        val clip = TimelineClipSnapshot(
            trackType = TrackType.AUDIO.name,
            orderIndex = 0,
            sourceUri = track.uriString,
            title = track.title,
            trimStartMs = 0L,
            trimEndMs = track.durationMs,
            sourceDurationMs = track.durationMs,
            timelineStartMs = startAt,
            waveformPeaks = track.waveform
        )
        commitTimelineMutation(selectId = clip.id) { it + clip }
    }

    fun extractAudioFromSelectedClip() {
        val target = uiState.value.selectedClip ?: return
        if (target.trackType != TrackType.VIDEO.name) {
            _editorData.value = _editorData.value.copy(statusMessage = "Select a video clip to extract audio.")
            return
        }
        viewModelScope.launch {
            _editorData.value = _editorData.value.copy(isBusy = true)
            val result = exporter.extractAudioFromVideo(
                sourceUri = target.sourceUri,
                trimStartMs = target.trimStartMs,
                trimEndMs = target.trimEndMs
            )
            result.onSuccess { extractedUri ->
                val peaks = MediaMetadataInspector.extractWaveformPeaks(appContext, Uri.parse(extractedUri), 64)
                val extractedDuration = (target.trimEndMs - target.trimStartMs).coerceAtLeast(500L)
                val audioClip = TimelineClipSnapshot(
                    trackType = TrackType.AUDIO.name,
                    orderIndex = 0,
                    sourceUri = extractedUri,
                    title = "${target.title} Audio",
                    trimStartMs = 0L,
                    trimEndMs = extractedDuration,
                    sourceDurationMs = extractedDuration,
                    timelineStartMs = target.timelineStartMs,
                    waveformPeaks = peaks
                )
                commitTimelineMutation(selectId = audioClip.id) { list ->
                    list.map {
                        if (it.id == target.id) it.copy(isMuted = true) else it
                    } + audioClip
                }
                _editorData.value = _editorData.value.copy(statusMessage = "Audio extracted to Audio Track")
            }.onFailure { err ->
                _editorData.value = _editorData.value.copy(
                    statusMessage = err.localizedMessage ?: "No audio track found in selected video"
                )
            }
            _editorData.value = _editorData.value.copy(isBusy = false)
        }
    }

    fun splitAtPlayhead() {
        val playhead = previewEngine.state.value.playheadMs
        val currentClips = _editorData.value.clips
        val target = _editorData.value.selectedClip
            ?: currentClips.firstOrNull {
                (it.trackType == TrackType.VIDEO.name || it.trackType == TrackType.IMAGE.name) &&
                    playhead > it.timelineStartMs + 250L &&
                    playhead < it.timelineStartMs + it.effectiveDurationMs - 250L
            }

        if (target == null) {
            _editorData.value = _editorData.value.copy(statusMessage = "Move playhead inside a clip (away from edges) to split.")
            return
        }

        val clipEnd = target.timelineStartMs + target.effectiveDurationMs
        if (playhead <= target.timelineStartMs + 250L || playhead >= clipEnd - 250L) {
            _editorData.value = _editorData.value.copy(statusMessage = "Playhead is too close to the clip edge to split.")
            return
        }

        val offsetInTimeline = playhead - target.timelineStartMs
        val splitSourceMs = if (target.trackType == TrackType.IMAGE.name) {
            target.trimStartMs + offsetInTimeline
        } else {
            target.trimStartMs + (offsetInTimeline * target.speed).toLong()
        }.coerceIn(target.trimStartMs + 250L, target.trimEndMs - 250L)

        val leftPart = target.copy(trimEndMs = splitSourceMs)
        val rightPart = target.copy(
            id = UUID.randomUUID().toString(),
            trimStartMs = splitSourceMs,
            timelineStartMs = playhead,
            orderIndex = target.orderIndex + 1
        )

        commitTimelineMutation(selectId = rightPart.id) { list ->
            val out = mutableListOf<TimelineClipSnapshot>()
            for (c in list) {
                if (c.id == target.id) {
                    out.add(leftPart)
                    out.add(rightPart)
                } else {
                    out.add(c)
                }
            }
            out
        }
    }

    fun trimSelectedClip(newTrimStartMs: Long, newTrimEndMs: Long) {
        val target = _editorData.value.selectedClip ?: return
        val maxDur = if (target.trackType == TrackType.IMAGE.name) 30_000L else target.sourceDurationMs
        val safeStart = newTrimStartMs.coerceIn(0L, (maxDur - 300L).coerceAtLeast(0L))
        val safeEnd = newTrimEndMs.coerceIn(safeStart + 300L, maxDur.coerceAtLeast(safeStart + 300L))
        commitTimelineMutation { list ->
            list.map { if (it.id == target.id) it.copy(trimStartMs = safeStart, trimEndMs = safeEnd) else it }
        }
    }

    fun setSelectedSpeed(speed: Float) {
        val target = _editorData.value.selectedClip ?: return
        if (target.trackType == TrackType.AUDIO.name || target.trackType == TrackType.TEXT.name) return
        val clamped = speed.coerceIn(0.25f, 4.0f)
        commitTimelineMutation { list ->
            list.map { if (it.id == target.id) it.copy(speed = clamped) else it }
        }
    }

    fun setSelectedVolume(volume: Float) {
        val target = _editorData.value.selectedClip ?: return
        val clamped = volume.coerceIn(0f, 1.5f)
        commitTimelineMutation { list ->
            list.map { if (it.id == target.id) it.copy(volume = clamped, isMuted = clamped <= 0.01f) else it }
        }
    }

    fun toggleMuteSelected() {
        val target = _editorData.value.selectedClip ?: return
        commitTimelineMutation { list ->
            list.map { if (it.id == target.id) it.copy(isMuted = !it.isMuted) else it }
        }
    }

    fun rotateSelected90() {
        val target = _editorData.value.selectedClip ?: return
        if (target.trackType != TrackType.VIDEO.name && target.trackType != TrackType.IMAGE.name) return
        commitTimelineMutation { list ->
            list.map { if (it.id == target.id) it.copy(rotationDegrees = (it.rotationDegrees + 90) % 360) else it }
        }
    }

    fun moveSelectedVisualClip(delta: Int) {
        val target = _editorData.value.selectedClip ?: return
        if (target.trackType != TrackType.VIDEO.name && target.trackType != TrackType.IMAGE.name) return
        commitTimelineMutation { list ->
            val visuals = list.filter { it.trackType == TrackType.VIDEO.name || it.trackType == TrackType.IMAGE.name }
                .sortedBy { it.orderIndex }
                .toMutableList()
            val others = list.filter { it.trackType != TrackType.VIDEO.name && it.trackType != TrackType.IMAGE.name }
            val idx = visuals.indexOfFirst { it.id == target.id }
            val newIdx = (idx + delta).coerceIn(0, visuals.lastIndex)
            if (idx >= 0 && idx != newIdx) {
                val moved = visuals.removeAt(idx)
                visuals.add(newIdx, moved)
            }
            visuals.mapIndexed { i, c -> c.copy(orderIndex = i) } + others
        }
    }

    fun duplicateSelectedClip() {
        val target = _editorData.value.selectedClip ?: return
        val copy = target.copy(
            id = UUID.randomUUID().toString(),
            timelineStartMs = target.timelineStartMs + target.effectiveDurationMs
        )
        commitTimelineMutation(selectId = copy.id) { list ->
            val out = mutableListOf<TimelineClipSnapshot>()
            for (c in list) {
                out.add(c)
                if (c.id == target.id) out.add(copy)
            }
            out
        }
    }

    fun deleteSelectedClip() {
        val targetId = _editorData.value.selectedClipId ?: return
        commitTimelineMutation(selectId = null) { list ->
            list.filterNot { it.id == targetId }
        }
    }

    fun upsertTextOverlay(existingClipId: String?, payload: TextOverlayPayload, durationMs: Long = 3500L) {
        if (payload.text.isBlank()) return
        val playhead = previewEngine.state.value.playheadMs
        if (existingClipId != null) {
            commitTimelineMutation(selectId = existingClipId) { list ->
                list.map {
                    if (it.id == existingClipId) {
                        it.copy(title = payload.text.take(20), textPayload = payload)
                    } else it
                }
            }
        } else {
            val newClip = TimelineClipSnapshot(
                trackType = TrackType.TEXT.name,
                orderIndex = 0,
                sourceUri = "",
                title = payload.text.take(20),
                trimStartMs = 0L,
                trimEndMs = durationMs.coerceAtLeast(1000L),
                sourceDurationMs = 15_000L,
                timelineStartMs = playhead,
                textPayload = payload
            )
            commitTimelineMutation(selectId = newClip.id) { it + newClip }
        }
    }

    fun resolveTargetVisualClip(): TimelineClipSnapshot? {
        val selected = _editorData.value.selectedClip
        if (selected != null && (selected.trackType == TrackType.VIDEO.name || selected.trackType == TrackType.IMAGE.name)) {
            return selected
        }
        val playhead = previewEngine.state.value.playheadMs
        val visuals = _editorData.value.clips
            .filter { it.trackType == TrackType.VIDEO.name || it.trackType == TrackType.IMAGE.name }
            .sortedBy { it.orderIndex }
        return visuals.firstOrNull {
            playhead in it.timelineStartMs..(it.timelineStartMs + it.effectiveDurationMs)
        } ?: visuals.firstOrNull()
    }

    fun applyFilterPreset(preset: StudioFilterPreset) {
        val target = resolveTargetVisualClip() ?: run {
            _editorData.value = _editorData.value.copy(statusMessage = "Add a video or photo clip first.")
            return
        }
        commitTimelineMutation(selectId = target.id) { list ->
            list.map {
                if (it.id == target.id) {
                    it.copy(visualEffects = StudioFilterCatalog.applyPresetToEffects(it.visualEffects, preset))
                } else it
            }
        }
    }

    fun setFilterIntensity(intensity: Float) {
        val target = resolveTargetVisualClip() ?: return
        val clamped = intensity.coerceIn(0f, 1f)
        commitTimelineMutation(selectId = target.id) { list ->
            list.map {
                if (it.id == target.id) {
                    it.copy(visualEffects = it.visualEffects.copy(filterIntensity = clamped))
                } else it
            }
        }
    }

    fun updateFaceBeauty(smooth: Float, brighten: Float, rosy: Float, clarity: Float) {
        val target = resolveTargetVisualClip() ?: run {
            _editorData.value = _editorData.value.copy(statusMessage = "Add a video or photo clip first.")
            return
        }
        commitTimelineMutation(selectId = target.id) { list ->
            list.map {
                if (it.id == target.id) {
                    it.copy(
                        visualEffects = it.visualEffects.copy(
                            faceSmooth = smooth.coerceIn(0f, 1f),
                            faceBrighten = brighten.coerceIn(0f, 1f),
                            faceRosy = rosy.coerceIn(0f, 1f),
                            faceClarity = clarity.coerceIn(0f, 1f)
                        )
                    )
                } else it
            }
        }
    }

    fun updateBackgroundBlur(mode: String, intensity: Float, focusRadius: Float) {
        val target = resolveTargetVisualClip() ?: run {
            _editorData.value = _editorData.value.copy(statusMessage = "Add a video or photo clip first.")
            return
        }
        commitTimelineMutation(selectId = target.id) { list ->
            list.map {
                if (it.id == target.id) {
                    it.copy(
                        visualEffects = it.visualEffects.copy(
                            blurMode = mode,
                            blurIntensity = if (mode == "none") 0f else intensity.coerceIn(0f, 1f),
                            blurFocusRadius = focusRadius.coerceIn(0.18f, 0.78f)
                        )
                    )
                } else it
            }
        }
    }

    fun updateColorAdjustments(
        brightness: Float,
        contrast: Float,
        saturation: Float,
        warmth: Float,
        vignette: Float
    ) {
        val target = resolveTargetVisualClip() ?: run {
            _editorData.value = _editorData.value.copy(statusMessage = "Add a video or photo clip first.")
            return
        }
        commitTimelineMutation(selectId = target.id) { list ->
            list.map {
                if (it.id == target.id) {
                    it.copy(
                        visualEffects = it.visualEffects.copy(
                            brightness = brightness.coerceIn(-0.5f, 0.5f),
                            contrast = contrast.coerceIn(-0.5f, 0.5f),
                            saturation = saturation.coerceIn(-1f, 1f),
                            warmth = warmth.coerceIn(-0.5f, 0.5f),
                            vignette = vignette.coerceIn(0f, 1f)
                        )
                    )
                } else it
            }
        }
    }

    fun resetVisualEffects() {
        val target = resolveTargetVisualClip() ?: return
        commitTimelineMutation(selectId = target.id) { list ->
            list.map {
                if (it.id == target.id) it.copy(visualEffects = ClipVisualEffects()) else it
            }
        }
    }

    fun applyCategoryPack(category: VideoEditCategory, blueprint: CategoryStudioBlueprint? = null) {
        val starters = _editorData.value.starterAudio
        val fx = category.buildVisualEffects()
        val playhead = previewEngine.state.value.playheadMs
        val addedLayers = StudioCategoryCatalog.buildStarterClipsForCategory(
            category = category,
            starterAudio = starters,
            blueprint = blueprint
        ).mapIndexed { idx, clip ->
            clip.copy(
                timelineStartMs = playhead,
                orderIndex = idx
            )
        }
        val targetRatio = blueprint?.aspectRatio ?: category.defaultAspectRatio
        val hasVisuals = _editorData.value.clips.any {
            it.trackType == TrackType.VIDEO.name || it.trackType == TrackType.IMAGE.name
        }
        if (!hasVisuals) {
            _editorData.value = _editorData.value.copy(aspectRatio = targetRatio)
        }
        commitTimelineMutation { list ->
            val graded = list.map { clip ->
                if (clip.trackType == TrackType.VIDEO.name || clip.trackType == TrackType.IMAGE.name) {
                    clip.copy(visualEffects = fx)
                } else {
                    clip
                }
            }
            graded + addedLayers
        }
        _editorData.value = _editorData.value.copy(
            statusMessage = "Applied ${blueprint?.title ?: category.title} Studio Pack"
        )
    }

    fun updateClipTransitionAndMotion(
        transitionIn: String,
        transitionDurationMs: Long,
        motionPreset: String,
        cinemaLetterbox: Boolean
    ) {
        val target = resolveTargetVisualClip() ?: run {
            _editorData.value = _editorData.value.copy(statusMessage = "Add a video or photo clip first.")
            return
        }
        commitTimelineMutation(selectId = target.id) { list ->
            list.map {
                if (it.id == target.id) {
                    it.copy(
                        visualEffects = it.visualEffects.copy(
                            transitionIn = transitionIn,
                            transitionDurationMs = transitionDurationMs.coerceIn(250L, 2000L),
                            motionPreset = motionPreset,
                            cinemaLetterbox = cinemaLetterbox
                        )
                    )
                } else it
            }
        }
    }

    fun addPhotoOverlay(uri: Uri) {
        viewModelScope.launch {
            _editorData.value = _editorData.value.copy(isBusy = true)
            try {
                val inspected = MediaMetadataInspector.inspectAndPersistUri(appContext, uri, forceImage = true)
                val playhead = previewEngine.state.value.playheadMs
                val nextOrder = (_editorData.value.clips
                    .filter { it.trackType == TrackType.OVERLAY.name || it.trackType == TrackType.PIP_VIDEO.name }
                    .maxOfOrNull { it.orderIndex } ?: -1) + 1
                val offsetStep = (nextOrder % 4) * 0.06f
                val overlayClip = TimelineClipSnapshot(
                    trackType = TrackType.OVERLAY.name,
                    orderIndex = nextOrder,
                    sourceUri = inspected.accessibleUri,
                    title = inspected.title.ifBlank { "Overlay Layer" },
                    trimStartMs = 0L,
                    trimEndMs = 4500L,
                    sourceDurationMs = 30_000L,
                    timelineStartMs = playhead,
                    overlayPayload = OverlayLayerPayload(
                        kind = "photo",
                        posX = (0.38f + offsetStep).coerceAtMost(0.8f),
                        posY = (0.36f + offsetStep).coerceAtMost(0.75f),
                        scale = 0.42f,
                        animationStyle = "pop_in"
                    )
                )
                commitTimelineMutation(selectId = overlayClip.id) { it + overlayClip }
            } catch (e: Exception) {
                _editorData.value = _editorData.value.copy(statusMessage = e.localizedMessage ?: "Overlay import failed")
            } finally {
                _editorData.value = _editorData.value.copy(isBusy = false)
            }
        }
    }

    fun addPipVideoOverlay(uri: Uri) {
        viewModelScope.launch {
            _editorData.value = _editorData.value.copy(isBusy = true)
            try {
                val inspected = MediaMetadataInspector.inspectAndPersistUri(appContext, uri, forceImage = false)
                val playhead = previewEngine.state.value.playheadMs
                val nextOrder = (_editorData.value.clips
                    .filter { it.trackType == TrackType.OVERLAY.name || it.trackType == TrackType.PIP_VIDEO.name }
                    .maxOfOrNull { it.orderIndex } ?: -1) + 1
                val pipClip = TimelineClipSnapshot(
                    trackType = TrackType.PIP_VIDEO.name,
                    orderIndex = nextOrder,
                    sourceUri = inspected.accessibleUri,
                    title = "PIP: ${inspected.title}",
                    trimStartMs = 0L,
                    trimEndMs = inspected.durationMs,
                    sourceDurationMs = inspected.durationMs,
                    timelineStartMs = playhead,
                    waveformPeaks = inspected.waveformPeaks,
                    overlayPayload = OverlayLayerPayload(
                        kind = "pip_video",
                        posX = 0.72f,
                        posY = 0.28f,
                        scale = 0.36f,
                        animationStyle = "pop_in"
                    )
                )
                commitTimelineMutation(selectId = pipClip.id) { it + pipClip }
            } catch (e: Exception) {
                _editorData.value = _editorData.value.copy(statusMessage = e.localizedMessage ?: "PIP import failed")
            } finally {
                _editorData.value = _editorData.value.copy(isBusy = false)
            }
        }
    }

    fun addStickerOverlay(sticker: StudioStickerPreset) {
        val playhead = previewEngine.state.value.playheadMs
        val nextOrder = (_editorData.value.clips
            .filter { it.trackType == TrackType.OVERLAY.name || it.trackType == TrackType.PIP_VIDEO.name }
            .maxOfOrNull { it.orderIndex } ?: -1) + 1
        val stagger = (nextOrder % 4) * 0.05f
        val clip = TimelineClipSnapshot(
            trackType = TrackType.OVERLAY.name,
            orderIndex = nextOrder,
            sourceUri = "",
            title = sticker.title,
            trimStartMs = 0L,
            trimEndMs = 4000L,
            sourceDurationMs = 20_000L,
            timelineStartMs = playhead,
            overlayPayload = OverlayLayerPayload(
                kind = if (sticker.id == "cinema_bars") "cinema_badge" else "sticker",
                stickerId = sticker.id,
                posX = if (sticker.id == "rec_hud") 0.28f else (0.50f + stagger).coerceAtMost(0.82f),
                posY = if (sticker.id == "rec_hud") 0.16f else (0.34f + stagger).coerceAtMost(0.75f),
                scale = if (sticker.id == "cinema_bars" || sticker.id == "neon_frame") 0.88f else 0.42f,
                animationStyle = if (sticker.id == "flash_flare") "zoom_pulse" else "pop_in"
            )
        )
        commitTimelineMutation(selectId = clip.id) { it + clip }
    }

    fun updateOverlayPayload(clipId: String, payload: OverlayLayerPayload, persistUndo: Boolean = true) {
        if (persistUndo) {
            commitTimelineMutation(selectId = clipId) { list ->
                list.map { if (it.id == clipId) it.copy(overlayPayload = payload) else it }
            }
        } else {
            val updated = _editorData.value.clips.map {
                if (it.id == clipId) it.copy(overlayPayload = payload) else it
            }
            _editorData.value = _editorData.value.copy(clips = updated)
        }
    }

    fun updateTextPayload(clipId: String, payload: TextOverlayPayload, persistUndo: Boolean = true) {
        if (persistUndo) {
            commitTimelineMutation(selectId = clipId) { list ->
                list.map { if (it.id == clipId) it.copy(title = payload.text.take(20), textPayload = payload) else it }
            }
        } else {
            val updated = _editorData.value.clips.map {
                if (it.id == clipId) it.copy(title = payload.text.take(20), textPayload = payload) else it
            }
            _editorData.value = _editorData.value.copy(clips = updated)
        }
    }

    fun moveOverlayZOrder(clipId: String, delta: Int) {
        commitTimelineMutation(selectId = clipId) { list ->
            val layers = list.filter { it.trackType == TrackType.OVERLAY.name || it.trackType == TrackType.PIP_VIDEO.name }
                .sortedBy { it.orderIndex }
                .toMutableList()
            val others = list.filter { it.trackType != TrackType.OVERLAY.name && it.trackType != TrackType.PIP_VIDEO.name }
            val idx = layers.indexOfFirst { it.id == clipId }
            val newIdx = (idx + delta).coerceIn(0, layers.lastIndex)
            if (idx >= 0 && idx != newIdx) {
                val item = layers.removeAt(idx)
                layers.add(newIdx, item)
            }
            others + layers.mapIndexed { i, c -> c.copy(orderIndex = i) }
        }
    }

    fun runAiAutoDirector(styleMood: String) {
        val target = resolveTargetVisualClip()
        aiAssistant.runAutoDirector(
            clipTitle = target?.title ?: _editorData.value.title,
            sourceUri = target?.sourceUri,
            isVideo = target?.trackType == TrackType.VIDEO.name,
            atMs = previewEngine.state.value.playheadMs,
            styleMood = styleMood
        )
    }

    fun generateAiReelScript(topic: String, languageName: String) {
        aiAssistant.generateReelScript(topic, languageName)
    }

    fun generateAiCaptions(topic: String, languageName: String) {
        aiAssistant.generateCaptionsAndTags(topic, languageName)
    }

    fun resetAiState() {
        aiAssistant.reset()
    }

    fun applyAiDirectorPlan(plan: AiDirectorPlan) {
        val target = resolveTargetVisualClip()
        val preset = StudioFilterCatalog.findById(plan.filterId)
        val playhead = previewEngine.state.value.playheadMs
        commitTimelineMutation(selectId = target?.id) { list ->
            val updatedVisuals = if (target == null) list else {
                list.map { clip ->
                    if (clip.id == target.id) {
                        val base = StudioFilterCatalog.applyPresetToEffects(clip.visualEffects, preset)
                        clip.copy(
                            visualEffects = base.copy(
                                faceSmooth = plan.faceSmooth,
                                faceBrighten = plan.faceBrighten,
                                blurMode = plan.blurMode,
                                blurIntensity = if (plan.blurMode == "none") 0f else plan.blurIntensity,
                                transitionIn = plan.transitionIn,
                                motionPreset = plan.motionPreset,
                                cinemaLetterbox = plan.cinemaLetterbox
                            )
                        )
                    } else clip
                }
            }
            if (plan.titleText.isNotBlank()) {
                val aiTextClip = TimelineClipSnapshot(
                    trackType = TrackType.TEXT.name,
                    orderIndex = 0,
                    sourceUri = "",
                    title = plan.titleText.take(20),
                    trimStartMs = 0L,
                    trimEndMs = 3500L,
                    sourceDurationMs = 15_000L,
                    timelineStartMs = playhead,
                    textPayload = TextOverlayPayload(
                        text = plan.titleText,
                        fontKey = "display",
                        textColorArgb = 0xFFFDE68A,
                        bgColorArgb = 0xBB0B1120,
                        fontSizeSp = 28f,
                        posY = 0.78f,
                        hasBackground = true,
                        animationStyle = "pop_in"
                    )
                )
                updatedVisuals + aiTextClip
            } else {
                updatedVisuals
            }
        }
        _editorData.value = _editorData.value.copy(statusMessage = "AI Director Cut applied to timeline")
    }

    fun addAiTextOverlay(text: String, animationStyle: String, fontKey: String = "display") {
        upsertTextOverlay(
            existingClipId = null,
            payload = TextOverlayPayload(
                text = text.trim(),
                fontKey = fontKey,
                textColorArgb = 0xFFFDE68A,
                bgColorArgb = 0xBB0B1120,
                fontSizeSp = 28f,
                posY = 0.76f,
                hasBackground = true,
                animationStyle = animationStyle
            )
        )
        _editorData.value = _editorData.value.copy(statusMessage = "Added animated text overlay")
    }

    fun undo() {
        val prev = undoStack.removeLastOrNull() ?: return
        redoStack.addLast(TimelineSnapshot(_editorData.value.aspectRatio.label, _editorData.value.clips))
        applySnapshot(prev)
    }

    fun redo() {
        val next = redoStack.removeLastOrNull() ?: return
        undoStack.addLast(TimelineSnapshot(_editorData.value.aspectRatio.label, _editorData.value.clips))
        applySnapshot(next)
    }

    fun startExport(
        resolution: ExportResolution,
        fps: Int,
        codec: String,
        quality: ExportQuality
    ) {
        previewEngine.pause()
        val state = _editorData.value
        exporter.startExport(
            projectTitle = state.title,
            clips = state.clips,
            aspectRatio = state.aspectRatio,
            resolution = resolution,
            fps = fps,
            codec = codec,
            quality = quality
        )
    }

    fun cancelExport() = exporter.cancelExport()
    fun resetExportState() = exporter.resetState()

    private fun commitTimelineMutation(
        newAspectRatio: AspectRatioPreset = _editorData.value.aspectRatio,
        selectId: String? = _editorData.value.selectedClipId,
        transform: (List<TimelineClipSnapshot>) -> List<TimelineClipSnapshot>
    ) {
        val before = TimelineSnapshot(_editorData.value.aspectRatio.label, _editorData.value.clips)
        undoStack.addLast(before)
        if (undoStack.size > 40) undoStack.removeFirst()
        redoStack.clear()

        val updatedClips = normalizeVisualStarts(transform(_editorData.value.clips))
        applySnapshot(TimelineSnapshot(newAspectRatio.label, updatedClips), selectId)
    }

    private fun applySnapshot(
        snapshot: TimelineSnapshot,
        selectId: String? = _editorData.value.selectedClipId
    ) {
        val ratio = AspectRatioPreset.fromLabel(snapshot.aspectRatio)
        val normalized = normalizeVisualStarts(snapshot.clips)
        val duration = ProjectRepository.computeTimelineDurationMs(normalized)
        val validSelection = if (normalized.any { it.id == selectId }) selectId else null

        _editorData.value = _editorData.value.copy(
            aspectRatio = ratio,
            clips = normalized,
            selectedClipId = validSelection,
            totalDurationMs = duration,
            canUndo = undoStack.isNotEmpty(),
            canRedo = redoStack.isNotEmpty()
        )
        previewEngine.loadTimeline(normalized, ratio, _editorData.value.useExperimentalComposition)

        viewModelScope.launch {
            projectRepository.saveProjectTimeline(
                projectId = projectId,
                aspectRatio = ratio.label,
                clips = normalized
            )
        }
    }

    private fun normalizeVisualStarts(clips: List<TimelineClipSnapshot>): List<TimelineClipSnapshot> {
        val visuals = clips.filter { it.trackType == TrackType.VIDEO.name || it.trackType == TrackType.IMAGE.name }
            .sortedBy { it.orderIndex }
        val others = clips.filter { it.trackType != TrackType.VIDEO.name && it.trackType != TrackType.IMAGE.name }

        var cursor = 0L
        val normalizedVisuals = visuals.mapIndexed { idx, clip ->
            val updated = clip.copy(orderIndex = idx, timelineStartMs = cursor)
            cursor += updated.effectiveDurationMs
            updated
        }
        return normalizedVisuals + others
    }

    private fun snapMsToEdges(targetMs: Long, clips: List<TimelineClipSnapshot>): Long {
        val edges = buildList {
            add(0L)
            clips.forEach {
                add(it.timelineStartMs)
                add(it.timelineStartMs + it.effectiveDurationMs)
            }
        }
        val nearest = edges.minByOrNull { abs(it - targetMs) } ?: return targetMs
        return if (abs(nearest - targetMs) <= 220L) nearest else targetMs
    }

    override fun onCleared() {
        super.onCleared()
        previewEngine.release()
        exporter.cancelExport()
    }
}
