package com.example.ui.editor

import android.graphics.Bitmap
import android.net.Uri
import android.view.SurfaceView
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FaceRetouchingNatural
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MovieFilter
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.OverlayLayerPayload
import com.example.data.local.TrackType
import com.example.editor.engine.FilterCategory
import com.example.editor.engine.KeyframeEvaluator
import com.example.editor.engine.OverlayBitmapRenderer
import com.example.editor.engine.PreviewEngineMode
import com.example.editor.engine.StudioEffectsEngine
import com.example.ui.home.formatMsShort
import com.example.ui.theme.ErrorRose
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.PureWhite
import com.example.ui.theme.StudioBlueBright
import com.example.ui.theme.StudioBlueContainer
import com.example.ui.theme.StudioFontCatalog
import com.example.ui.theme.StudioGold
import com.example.ui.theme.StudioGoldBright
import com.example.ui.theme.StudioGoldContainer
import com.example.ui.theme.StudioRoyalBlue
import com.example.ui.theme.TrackAudioEmerald
import com.example.ui.theme.TrackImageCyan
import com.example.ui.theme.TrackTextGold
import kotlin.math.roundToInt

@Composable
fun TimelineEditorScreen(
    editorViewModel: EditorViewModel,
    onNavigateBack: () -> Unit
) {
    val state by editorViewModel.uiState.collectAsStateWithLifecycle()
    val exportState by editorViewModel.exportState.collectAsStateWithLifecycle()
    val aiState by editorViewModel.aiState.collectAsStateWithLifecycle()

    var showRenameDialog by remember { mutableStateOf(false) }
    var showTrimDialog by remember { mutableStateOf(false) }
    var showSpeedVolumeDialog by remember { mutableStateOf(false) }
    var showAudioDialog by remember { mutableStateOf(false) }
    var showTextDialog by remember { mutableStateOf(false) }
    var editingTextClipId by remember { mutableStateOf<String?>(null) }
    var showAspectDialog by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var showFiltersDialog by remember { mutableStateOf(false) }
    var initialFilterCategory by remember { mutableStateOf(FilterCategory.ALL) }
    var showFaceBeautyDialog by remember { mutableStateOf(false) }
    var showBgBlurDialog by remember { mutableStateOf(false) }
    var showAdjustDialog by remember { mutableStateOf(false) }
    var showOverlayHubDialog by remember { mutableStateOf(false) }
    var showOverlayInspectorDialog by remember { mutableStateOf(false) }
    var showMotionDialog by remember { mutableStateOf(false) }
    var showAiStudioDialog by remember { mutableStateOf(false) }
    var showCategoryDialog by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(state.statusMessage) {
        state.statusMessage?.let {
            snackbarHostState.showSnackbar(it)
            editorViewModel.clearStatusMessage()
        }
    }

    BackHandler {
        editorViewModel.pausePlayback()
        onNavigateBack()
    }

    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 8)
    ) { uris ->
        if (uris.isNotEmpty()) editorViewModel.addMediaUris(uris)
    }

    val overlayPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { editorViewModel.addPhotoOverlay(it) }
    }

    val pipVideoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { editorViewModel.addPipVideoOverlay(it) }
    }

    val audioFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { editorViewModel.addAudioFromUri(it) }
    }

    Scaffold(
        containerColor = ObsidianBlack,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets.statusBars
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // 1. Top Studio Header (Back, Title, Preview Engine Pill, Export)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ObsidianElevated)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(
                        onClick = {
                            editorViewModel.pausePlayback()
                            onNavigateBack()
                        },
                        modifier = Modifier.testTag("editor_back_button")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                            tint = PureWhite
                        )
                    }
                    Text(
                        text = state.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = PureWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .clickable { showRenameDialog = true }
                            .padding(horizontal = 4.dp)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = ObsidianSurface,
                        border = BorderStroke(1.dp, ObsidianBorder),
                        modifier = Modifier.clickable { editorViewModel.togglePreviewEngineMode() }
                    ) {
                        Text(
                            text = if (state.previewMode == PreviewEngineMode.COMPOSITION_EXPERIMENTAL) "EXP" else "EXO",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (state.previewMode == PreviewEngineMode.COMPOSITION_EXPERIMENTAL) StudioGoldBright else TrackAudioEmerald,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }

                    Button(
                        onClick = { showExportDialog = true },
                        enabled = state.clips.any { it.trackType == TrackType.VIDEO.name || it.trackType == TrackType.IMAGE.name },
                        colors = ButtonDefaults.buttonColors(containerColor = StudioRoyalBlue),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier.height(38.dp).testTag("editor_export_button")
                    ) {
                        Icon(Icons.Filled.FileUpload, contentDescription = null, tint = PureWhite, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.editor_export), style = MaterialTheme.typography.labelLarge, color = PureWhite)
                    }
                }
            }

            // 2. Interactive Multi-Layer Canvas (Video + PIP Video + Unlimited Overlays + Cinema Bars + Animated Text)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.42f)
                    .background(Color.Black)
                    .padding(10.dp),
                contentAlignment = Alignment.Center
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxHeight()
                        .aspectRatio(state.aspectRatio.ratio, matchHeightConstraintsFirst = true)
                        .clip(RoundedCornerShape(8.dp))
                        .background(ObsidianElevated)
                ) {
                    val density = LocalDensity.current
                    val canvasWidthPx = with(density) { maxWidth.toPx().coerceAtLeast(100f) }
                    val canvasHeightPx = with(density) { maxHeight.toPx().coerceAtLeast(100f) }

                    AndroidView(
                        factory = { ctx ->
                            SurfaceView(ctx).also { sv ->
                                editorViewModel.attachSurface(sv)
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )

                    if (state.activeImageUri != null) {
                        val fx = state.activeVisualEffects
                        val colorFilter = remember(fx) {
                            ColorFilter.colorMatrix(StudioEffectsEngine.buildComposeColorMatrix(fx))
                        }
                        val elapsedInClip = (state.playheadMs - state.activeClipStartMs).coerceAtLeast(0L)
                        val clipProg = (elapsedInClip.toFloat() / state.activeClipDurationMs.coerceAtLeast(250L)).coerceIn(0f, 1f)
                        val motionScale = when (fx.motionPreset) {
                            "ken_burns_in" -> 1f + clipProg * 0.22f
                            "ken_burns_out" -> 1.22f - clipProg * 0.22f
                            "pulse_beat" -> 1.04f + 0.04f * kotlin.math.abs(kotlin.math.sin((elapsedInClip / 1000f) * 4.2f))
                            else -> 1f
                        }
                        val transAlpha = if (fx.transitionIn == "fade_black") {
                            (elapsedInClip.toFloat() / fx.transitionDurationMs.coerceAtLeast(250L)).coerceIn(0f, 1f)
                        } else 1f
                        val blurDp = if (fx.blurMode == "gaussian_soft" && fx.blurIntensity > 0.02f) {
                            (fx.blurIntensity * 14f).dp
                        } else {
                            0.dp
                        }
                        if (fx.blurMode == "reels_backdrop" && fx.blurIntensity > 0.02f) {
                            AsyncImage(
                                model = Uri.parse(state.activeImageUri),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                colorFilter = colorFilter,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .rotate(state.activeImageRotation.toFloat())
                                    .blur((fx.blurIntensity * 16f).dp)
                            )
                            AsyncImage(
                                model = Uri.parse(state.activeImageUri),
                                contentDescription = "Preview Frame",
                                contentScale = ContentScale.Fit,
                                colorFilter = colorFilter,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        scaleX = 0.84f * motionScale
                                        scaleY = 0.84f * motionScale
                                        alpha = transAlpha
                                    }
                                    .rotate(state.activeImageRotation.toFloat())
                            )
                        } else {
                            AsyncImage(
                                model = Uri.parse(state.activeImageUri),
                                contentDescription = "Preview Frame",
                                contentScale = ContentScale.Fit,
                                colorFilter = colorFilter,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        scaleX = motionScale
                                        scaleY = motionScale
                                        alpha = transAlpha
                                    }
                                    .rotate(state.activeImageRotation.toFloat())
                                    .then(if (blurDp > 0.dp) Modifier.blur(blurDp) else Modifier)
                            )
                        }
                    }

                    // Active PIP Video Layer Preview (drag-to-move + animated keyframes)
                    val activePipClip = state.activePipClipId?.let { id ->
                        state.clips.firstOrNull { it.id == id }
                    }
                    if (activePipClip != null) {
                        val payload = activePipClip.overlayPayload ?: OverlayLayerPayload(kind = "pip_video")
                        val elapsed = (state.playheadMs - activePipClip.timelineStartMs).coerceAtLeast(0L)
                        val progress = (elapsed.toFloat() / activePipClip.effectiveDurationMs.coerceAtLeast(250L)).coerceIn(0f, 1f)
                        val eval = KeyframeEvaluator.evaluateOverlay(payload, progress, elapsed)
                        val pipW = (canvasWidthPx * eval.scale).coerceIn(72f, canvasWidthPx * 0.92f)
                        val pipH = (pipW / state.aspectRatio.ratio).coerceIn(72f, canvasHeightPx * 0.85f)
                        val isSel = state.selectedClipId == activePipClip.id

                        Box(
                            modifier = Modifier
                                .offset {
                                    IntOffset(
                                        (eval.posX * canvasWidthPx - pipW / 2f).roundToInt(),
                                        (eval.posY * canvasHeightPx - pipH / 2f).roundToInt()
                                    )
                                }
                                .size(with(density) { pipW.toDp() }, with(density) { pipH.toDp() })
                                .graphicsLayer {
                                    rotationZ = eval.rotationDeg
                                    alpha = eval.opacity
                                }
                                .clip(RoundedCornerShape(8.dp))
                                .border(if (isSel) 2.dp else 1.dp, if (isSel) StudioGoldBright else StudioBlueBright, RoundedCornerShape(8.dp))
                                .pointerInput(activePipClip.id) {
                                    detectDragGestures(
                                        onDragEnd = {
                                            state.clips.firstOrNull { it.id == activePipClip.id }?.overlayPayload?.let { latest ->
                                                editorViewModel.updateOverlayPayload(activePipClip.id, latest, persistUndo = true)
                                            }
                                        }
                                    ) { change, dragAmount ->
                                        change.consume()
                                        val latest = state.clips.firstOrNull { it.id == activePipClip.id }?.overlayPayload ?: payload
                                        val nx = (latest.posX + dragAmount.x / canvasWidthPx).coerceIn(0.08f, 0.92f)
                                        val ny = (latest.posY + dragAmount.y / canvasHeightPx).coerceIn(0.08f, 0.92f)
                                        editorViewModel.updateOverlayPayload(
                                            activePipClip.id,
                                            latest.copy(posX = nx, posY = ny),
                                            persistUndo = false
                                        )
                                    }
                                }
                                .clickable {
                                    editorViewModel.selectClip(activePipClip.id)
                                    showOverlayInspectorDialog = true
                                }
                        ) {
                            AndroidView(
                                factory = { ctx ->
                                    SurfaceView(ctx).also { sv ->
                                        sv.setZOrderMediaOverlay(true)
                                        editorViewModel.attachPipSurface(sv)
                                    }
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    // Unlimited Stacked Photo / Sticker / Cinema HUD Overlay Layers
                    val activeOverlays = state.clips.filter {
                        it.trackType == TrackType.OVERLAY.name &&
                            state.playheadMs in it.timelineStartMs..(it.timelineStartMs + it.effectiveDurationMs)
                    }.sortedBy { it.orderIndex }

                    activeOverlays.forEach { layer ->
                        val payload = layer.overlayPayload ?: OverlayLayerPayload()
                        val elapsed = (state.playheadMs - layer.timelineStartMs).coerceAtLeast(0L)
                        val progress = (elapsed.toFloat() / layer.effectiveDurationMs.coerceAtLeast(250L)).coerceIn(0f, 1f)
                        val eval = KeyframeEvaluator.evaluateOverlay(payload, progress, elapsed)
                        val boxSizePx = (minOf(canvasWidthPx, canvasHeightPx) * eval.scale).coerceIn(48f, minOf(canvasWidthPx, canvasHeightPx) * 0.95f)
                        val isSel = state.selectedClipId == layer.id

                        Box(
                            modifier = Modifier
                                .offset {
                                    IntOffset(
                                        (eval.posX * canvasWidthPx - boxSizePx / 2f).roundToInt(),
                                        (eval.posY * canvasHeightPx - boxSizePx / 2f).roundToInt()
                                    )
                                }
                                .size(with(density) { boxSizePx.toDp() })
                                .graphicsLayer {
                                    rotationZ = eval.rotationDeg
                                    alpha = eval.opacity
                                }
                                .then(
                                    if (isSel) Modifier.border(1.5.dp, StudioGoldBright, RoundedCornerShape(6.dp))
                                    else Modifier
                                )
                                .pointerInput(layer.id) {
                                    detectDragGestures(
                                        onDragEnd = {
                                            state.clips.firstOrNull { it.id == layer.id }?.overlayPayload?.let { latest ->
                                                editorViewModel.updateOverlayPayload(layer.id, latest, persistUndo = true)
                                            }
                                        }
                                    ) { change, dragAmount ->
                                        change.consume()
                                        val latest = state.clips.firstOrNull { it.id == layer.id }?.overlayPayload ?: payload
                                        val nx = (latest.posX + dragAmount.x / canvasWidthPx).coerceIn(0.08f, 0.92f)
                                        val ny = (latest.posY + dragAmount.y / canvasHeightPx).coerceIn(0.08f, 0.92f)
                                        editorViewModel.updateOverlayPayload(
                                            layer.id,
                                            latest.copy(posX = nx, posY = ny),
                                            persistUndo = false
                                        )
                                    }
                                }
                                .clickable {
                                    editorViewModel.selectClip(layer.id)
                                    showOverlayInspectorDialog = true
                                }
                                .testTag("canvas_overlay_${layer.id}")
                        ) {
                            if (payload.kind == "photo" && layer.sourceUri.isNotBlank()) {
                                AsyncImage(
                                    model = Uri.parse(layer.sourceUri),
                                    contentDescription = layer.title,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(6.dp))
                                )
                            } else {
                                val bmp: Bitmap = remember(payload.stickerId) {
                                    OverlayBitmapRenderer.renderStickerBitmap(payload.stickerId, sizePx = 320)
                                }
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = layer.title,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }

                    // 2.39:1 Cinema Letterbox preview overlay (for images / immediate preview feedback)
                    if (state.activeVisualEffects.cinemaLetterbox && state.activeImageUri != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(0.115f)
                                .align(Alignment.TopCenter)
                                .background(Color.Black)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(0.115f)
                                .align(Alignment.BottomCenter)
                                .background(Color.Black)
                        )
                    }

                    if (state.activeVisualEffects.hasAnyEffect) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = StudioGoldContainer.copy(alpha = 0.88f),
                            border = BorderStroke(1.dp, StudioGold),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(8.dp)
                                .clickable {
                                    initialFilterCategory = FilterCategory.ALL
                                    showFiltersDialog = true
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Filled.AutoFixHigh, contentDescription = null, tint = StudioGoldBright, modifier = Modifier.size(12.dp))
                                Text(
                                    text = buildString {
                                        if (state.activeVisualEffects.filterId != "none") append("FX")
                                        if (state.activeVisualEffects.faceSmooth > 0.01f || state.activeVisualEffects.faceBrighten > 0.01f) {
                                            if (isNotEmpty()) append(" • ")
                                            append("Retouch")
                                        }
                                        if (state.activeVisualEffects.blurMode != "none" && state.activeVisualEffects.blurIntensity > 0.01f) {
                                            if (isNotEmpty()) append(" • ")
                                            append("Blur")
                                        }
                                        if (state.activeVisualEffects.transitionIn != "none" || state.activeVisualEffects.motionPreset != "none" || state.activeVisualEffects.cinemaLetterbox) {
                                            if (isNotEmpty()) append(" • ")
                                            append("Cinema")
                                        }
                                        if (isEmpty()) append("Adjusted")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StudioGoldBright
                                )
                            }
                        }
                    }

                    // Live Animated Text Overlays synced to playheadMs (supports Hindi/Urdu/English/Hinglish fonts + drag + keyframes)
                    val activeTexts = state.clips.filter {
                        it.trackType == TrackType.TEXT.name &&
                            state.playheadMs in it.timelineStartMs..(it.timelineStartMs + it.effectiveDurationMs)
                    }
                    activeTexts.forEach { textClip ->
                        val payload = textClip.textPayload ?: return@forEach
                        val elapsed = (state.playheadMs - textClip.timelineStartMs).coerceAtLeast(0L)
                        val progress = (elapsed.toFloat() / textClip.effectiveDurationMs.coerceAtLeast(250L)).coerceIn(0f, 1f)
                        val evalText = KeyframeEvaluator.evaluateText(payload, progress, elapsed)
                        val renderedText = if (evalText.visibleCharRatio < 0.99f) {
                            val count = (payload.text.length * evalText.visibleCharRatio).roundToInt().coerceIn(1, payload.text.length)
                            payload.text.take(count)
                        } else payload.text

                        val ff = remember(payload.fontKey) { StudioFontCatalog.findByKey(payload.fontKey).fontFamily }
                        val isSel = state.selectedClipId == textClip.id
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (payload.hasBackground) Color(payload.bgColorArgb) else Color.Transparent,
                                border = if (isSel) BorderStroke(1.5.dp, StudioGoldBright) else null,
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .offset {
                                        val centerXPx = evalText.posX * (canvasWidthPx - 16f)
                                        val centerYPx = evalText.posY * (canvasHeightPx - 16f)
                                        IntOffset(
                                            (centerXPx - canvasWidthPx * 0.36f).roundToInt(),
                                            (centerYPx - 36f).roundToInt()
                                        )
                                    }
                                    .width(with(density) { (canvasWidthPx * 0.72f).toDp() })
                                    .graphicsLayer {
                                        scaleX = evalText.scale
                                        scaleY = evalText.scale
                                        rotationZ = evalText.rotationDeg
                                        alpha = evalText.opacity
                                    }
                                    .pointerInput(textClip.id) {
                                        detectDragGestures(
                                            onDragEnd = {
                                                state.clips.firstOrNull { it.id == textClip.id }?.textPayload?.let { latest ->
                                                    editorViewModel.updateTextPayload(textClip.id, latest, persistUndo = true)
                                                }
                                            }
                                        ) { change, dragAmount ->
                                            change.consume()
                                            val latest = state.clips.firstOrNull { it.id == textClip.id }?.textPayload ?: payload
                                            val nx = (latest.posX + dragAmount.x / canvasWidthPx).coerceIn(0.12f, 0.88f)
                                            val ny = (latest.posY + dragAmount.y / canvasHeightPx).coerceIn(0.10f, 0.90f)
                                            editorViewModel.updateTextPayload(
                                                textClip.id,
                                                latest.copy(posX = nx, posY = ny),
                                                persistUndo = false
                                            )
                                        }
                                    }
                                    .clickable {
                                        editorViewModel.selectClip(textClip.id)
                                        editingTextClipId = textClip.id
                                        showTextDialog = true
                                    }
                            ) {
                                Text(
                                    text = renderedText,
                                    fontFamily = ff,
                                    fontSize = (payload.fontSizeSp * 0.65f).sp,
                                    fontWeight = if (payload.isBold) FontWeight.Bold else FontWeight.Normal,
                                    color = Color(payload.textColorArgb),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    if (state.clips.none { it.trackType == TrackType.VIDEO.name || it.trackType == TrackType.IMAGE.name }) {
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Tap + Media below to add clips", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    if (state.isBusy) {
                        CircularProgressIndicator(
                            color = StudioGoldBright,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                }
            }

            // 3. Transport Bar (Timecode, Play/Pause, Undo/Redo, Zoom, Marker)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ObsidianElevated)
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${formatMsShort(state.playheadMs)} / ${formatMsShort(state.totalDurationMs)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = PureWhite
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = editorViewModel::undo, enabled = state.canUndo, modifier = Modifier.testTag("undo_button")) {
                        Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = stringResource(R.string.editor_undo), tint = PureWhite)
                    }
                    Surface(
                        shape = CircleShape,
                        color = StudioRoyalBlue,
                        border = BorderStroke(1.dp, StudioGold.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable(onClick = editorViewModel::togglePlayPause)
                            .testTag("play_pause_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = stringResource(if (state.isPlaying) R.string.editor_pause else R.string.editor_play),
                                tint = PureWhite
                            )
                        }
                    }
                    IconButton(onClick = editorViewModel::redo, enabled = state.canRedo, modifier = Modifier.testTag("redo_button")) {
                        Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = stringResource(R.string.editor_redo), tint = PureWhite)
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = editorViewModel::toggleMarkerAtPlayhead) {
                        Icon(Icons.Filled.BookmarkAdd, contentDescription = "Marker", tint = TrackTextGold, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { editorViewModel.setZoom(state.zoomScale - 0.25f) }) {
                        Icon(Icons.Filled.ZoomOut, contentDescription = "Zoom Out", tint = PureWhite, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { editorViewModel.setZoom(state.zoomScale + 0.25f) }) {
                        Icon(Icons.Filled.ZoomIn, contentDescription = "Zoom In", tint = PureWhite, modifier = Modifier.size(18.dp))
                    }
                }
            }

            // 4. Multi-Track Zoomable Timeline
            TimelineTracksView(
                clips = state.clips,
                selectedClipId = state.selectedClipId,
                playheadMs = state.playheadMs,
                totalDurationMs = state.totalDurationMs,
                zoomScale = state.zoomScale,
                markersMs = state.markersMs,
                isPlaying = state.isPlaying,
                onSeekMs = editorViewModel::seekTo,
                onSelectClip = editorViewModel::selectClip,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.42f)
            )

            // 5. CapCut-Style Contextual Thumb Toolbar
            val selected = state.selectedClip
            val tools = if (selected == null) {
                listOf(
                    EditorToolItem(stringResource(R.string.editor_add_media), Icons.Filled.AddPhotoAlternate, StudioBlueBright, "editor_tool_media") {
                        mediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                    },
                    EditorToolItem(stringResource(R.string.editor_category_pack), Icons.Filled.Style, StudioGoldBright, "editor_tool_categories") {
                        showCategoryDialog = true
                    },
                    EditorToolItem(stringResource(R.string.editor_overlay), Icons.Filled.Layers, TrackImageCyan, "editor_tool_overlay") {
                        showOverlayHubDialog = true
                    },
                    EditorToolItem(stringResource(R.string.editor_motion), Icons.Filled.MovieFilter, StudioGoldBright, "editor_tool_motion") {
                        showMotionDialog = true
                    },
                    EditorToolItem(stringResource(R.string.editor_ai_studio), Icons.Filled.AutoAwesome, StudioGoldBright, "editor_tool_ai") {
                        showAiStudioDialog = true
                    },
                    EditorToolItem(stringResource(R.string.editor_filters), Icons.Filled.AutoFixHigh, StudioGoldBright, "editor_tool_filters") {
                        initialFilterCategory = FilterCategory.ALL
                        showFiltersDialog = true
                    },
                    EditorToolItem(stringResource(R.string.editor_face_beauty), Icons.Filled.FaceRetouchingNatural, StudioGold, "editor_tool_retouch") {
                        showFaceBeautyDialog = true
                    },
                    EditorToolItem(stringResource(R.string.editor_bg_blur), Icons.Filled.BlurOn, StudioBlueBright, "editor_tool_blur") {
                        showBgBlurDialog = true
                    },
                    EditorToolItem(stringResource(R.string.editor_adjust), Icons.Filled.Brightness6, PureWhite, "editor_tool_adjust") {
                        showAdjustDialog = true
                    },
                    EditorToolItem(stringResource(R.string.editor_add_audio), Icons.Filled.AudioFile, TrackAudioEmerald, "editor_tool_audio") {
                        showAudioDialog = true
                    },
                    EditorToolItem(stringResource(R.string.editor_add_text), Icons.Filled.TextFields, TrackTextGold, "editor_tool_text") {
                        editingTextClipId = null
                        showTextDialog = true
                    },
                    EditorToolItem(stringResource(R.string.editor_aspect), Icons.Filled.AspectRatio, PureWhite, "editor_tool_canvas") {
                        showAspectDialog = true
                    },
                    EditorToolItem(stringResource(R.string.editor_split), Icons.Filled.ContentCut, MaterialTheme.colorScheme.onSurfaceVariant, "editor_tool_split") {
                        editorViewModel.splitAtPlayhead()
                    }
                )
            } else if (selected.trackType == TrackType.OVERLAY.name || selected.trackType == TrackType.PIP_VIDEO.name) {
                buildList {
                    add(EditorToolItem(stringResource(R.string.editor_keyframes), Icons.Filled.Animation, StudioGoldBright, "editor_tool_keyframes") {
                        showOverlayInspectorDialog = true
                    })
                    add(EditorToolItem(stringResource(R.string.editor_overlay), Icons.Filled.Layers, TrackImageCyan, "editor_tool_overlay_more") {
                        showOverlayHubDialog = true
                    })
                    add(EditorToolItem(stringResource(R.string.editor_trim), Icons.Filled.Tune, PureWhite, "editor_tool_trim") {
                        showTrimDialog = true
                    })
                    if (selected.trackType == TrackType.PIP_VIDEO.name) {
                        add(
                            EditorToolItem(
                                label = stringResource(if (selected.isMuted) R.string.editor_unmute else R.string.editor_mute),
                                icon = if (selected.isMuted) Icons.Filled.VolumeOff else Icons.Filled.VolumeUp,
                                tint = if (selected.isMuted) StudioGoldBright else PureWhite,
                                tag = "editor_tool_mute"
                            ) { editorViewModel.toggleMuteSelected() }
                        )
                    }
                    add(EditorToolItem(stringResource(R.string.editor_duplicate), Icons.Filled.ContentCopy, PureWhite, "editor_tool_duplicate") {
                        editorViewModel.duplicateSelectedClip()
                    })
                    add(EditorToolItem(stringResource(R.string.editor_delete), Icons.Filled.Delete, ErrorRose, "editor_tool_delete") {
                        editorViewModel.deleteSelectedClip()
                    })
                }
            } else {
                buildList {
                    add(EditorToolItem(stringResource(R.string.editor_split), Icons.Filled.ContentCut, StudioGoldBright, "editor_tool_split") {
                        editorViewModel.splitAtPlayhead()
                    })
                    add(EditorToolItem(stringResource(R.string.editor_trim), Icons.Filled.Tune, PureWhite, "editor_tool_trim") {
                        showTrimDialog = true
                    })
                    if (selected.trackType == TrackType.VIDEO.name || selected.trackType == TrackType.IMAGE.name) {
                        add(EditorToolItem(stringResource(R.string.editor_category_pack), Icons.Filled.Style, StudioGoldBright, "editor_tool_categories") {
                            showCategoryDialog = true
                        })
                        add(EditorToolItem(stringResource(R.string.editor_overlay), Icons.Filled.Layers, TrackImageCyan, "editor_tool_overlay") {
                            showOverlayHubDialog = true
                        })
                        add(EditorToolItem(stringResource(R.string.editor_motion), Icons.Filled.MovieFilter, StudioGoldBright, "editor_tool_motion") {
                            showMotionDialog = true
                        })
                        add(EditorToolItem(stringResource(R.string.editor_ai_studio), Icons.Filled.AutoAwesome, StudioGoldBright, "editor_tool_ai") {
                            showAiStudioDialog = true
                        })
                        add(EditorToolItem(stringResource(R.string.editor_filters), Icons.Filled.AutoFixHigh, StudioGoldBright, "editor_tool_filters") {
                            initialFilterCategory = FilterCategory.ALL
                            showFiltersDialog = true
                        })
                        add(EditorToolItem(stringResource(R.string.editor_face_beauty), Icons.Filled.FaceRetouchingNatural, StudioGold, "editor_tool_retouch") {
                            showFaceBeautyDialog = true
                        })
                        add(EditorToolItem(stringResource(R.string.editor_bg_blur), Icons.Filled.BlurOn, StudioBlueBright, "editor_tool_blur") {
                            showBgBlurDialog = true
                        })
                        add(EditorToolItem(stringResource(R.string.editor_adjust), Icons.Filled.Brightness6, PureWhite, "editor_tool_adjust") {
                            showAdjustDialog = true
                        })
                    }
                    if (selected.trackType == TrackType.TEXT.name) {
                        add(EditorToolItem(stringResource(R.string.edit_profile), Icons.Filled.Edit, TrackTextGold, "editor_tool_edit_text") {
                            editingTextClipId = selected.id
                            showTextDialog = true
                        })
                    } else {
                        add(EditorToolItem("${stringResource(R.string.editor_speed)} / Vol", Icons.Filled.Speed, PureWhite, "editor_tool_speed") {
                            showSpeedVolumeDialog = true
                        })
                    }
                    if (selected.trackType == TrackType.VIDEO.name) {
                        add(EditorToolItem(stringResource(R.string.editor_extract_audio), Icons.Filled.GraphicEq, TrackAudioEmerald, "editor_tool_extract_audio") {
                            editorViewModel.extractAudioFromSelectedClip()
                        })
                    }
                    if (selected.trackType != TrackType.IMAGE.name && selected.trackType != TrackType.TEXT.name) {
                        add(
                            EditorToolItem(
                                label = stringResource(if (selected.isMuted) R.string.editor_unmute else R.string.editor_mute),
                                icon = if (selected.isMuted) Icons.Filled.VolumeOff else Icons.Filled.VolumeUp,
                                tint = if (selected.isMuted) StudioGoldBright else PureWhite,
                                tag = "editor_tool_mute"
                            ) { editorViewModel.toggleMuteSelected() }
                        )
                    }
                    if (selected.trackType == TrackType.VIDEO.name || selected.trackType == TrackType.IMAGE.name) {
                        add(EditorToolItem(stringResource(R.string.editor_rotate), Icons.Filled.RotateRight, PureWhite, "editor_tool_rotate") {
                            editorViewModel.rotateSelected90()
                        })
                        add(EditorToolItem("Move ◀", Icons.AutoMirrored.Filled.KeyboardArrowLeft, PureWhite, "editor_tool_move_left") {
                            editorViewModel.moveSelectedVisualClip(-1)
                        })
                        add(EditorToolItem("Move ▶", Icons.AutoMirrored.Filled.KeyboardArrowRight, PureWhite, "editor_tool_move_right") {
                            editorViewModel.moveSelectedVisualClip(1)
                        })
                    }
                    add(EditorToolItem(stringResource(R.string.editor_duplicate), Icons.Filled.ContentCopy, PureWhite, "editor_tool_duplicate") {
                        editorViewModel.duplicateSelectedClip()
                    })
                    add(EditorToolItem(stringResource(R.string.editor_delete), Icons.Filled.Delete, ErrorRose, "editor_tool_delete") {
                        editorViewModel.deleteSelectedClip()
                    })
                }
            }

            Surface(
                color = ObsidianElevated,
                border = BorderStroke(1.dp, ObsidianBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
            ) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(tools) { tool ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .clip(MaterialTheme.shapes.small)
                                .clickable(onClick = tool.onClick)
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag(tool.tag)
                        ) {
                            Icon(tool.icon, contentDescription = tool.label, tint = tool.tint, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.height(3.dp))
                            Text(tool.label, style = MaterialTheme.typography.labelMedium, color = PureWhite)
                        }
                    }
                }
            }
        }
    }

    if (showRenameDialog) {
        var newName by remember { mutableStateOf(state.title) }
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            containerColor = ObsidianElevated,
            title = { Text("Rename Project", color = PureWhite) },
            text = {
                OutlinedTextField(value = newName, onValueChange = { newName = it }, singleLine = true)
            },
            confirmButton = {
                Button(
                    onClick = {
                        editorViewModel.renameProject(newName)
                        showRenameDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StudioRoyalBlue)
                ) { Text(stringResource(R.string.save_changes), color = PureWhite) }
            },
            dismissButton = { TextButton(onClick = { showRenameDialog = false }) { Text(stringResource(R.string.cancel)) } }
        )
    }

    if (showTrimDialog && state.selectedClip != null) {
        TrimClipDialog(
            clip = state.selectedClip!!,
            onDismiss = { showTrimDialog = false },
            onApply = { start, end ->
                editorViewModel.trimSelectedClip(start, end)
                showTrimDialog = false
            }
        )
    }

    if (showSpeedVolumeDialog && state.selectedClip != null) {
        SpeedAndVolumeDialog(
            clip = state.selectedClip!!,
            onDismiss = { showSpeedVolumeDialog = false },
            onApplySpeed = editorViewModel::setSelectedSpeed,
            onApplyVolume = editorViewModel::setSelectedVolume
        )
    }

    if (showAudioDialog) {
        AudioLibraryPickerDialog(
            starterTracks = state.starterAudio,
            onPickDeviceAudio = { audioFilePicker.launch(arrayOf("audio/*")) },
            onSelectStarter = editorViewModel::addStarterAudioTrack,
            onDismiss = { showAudioDialog = false }
        )
    }

    if (showTextDialog) {
        val existingPayload = editingTextClipId?.let { id ->
            state.clips.firstOrNull { it.id == id }?.textPayload
        }
        TextOverlayEditorDialog(
            initialPayload = existingPayload,
            onDismiss = { showTextDialog = false },
            onApply = { payload ->
                editorViewModel.upsertTextOverlay(editingTextClipId, payload)
                showTextDialog = false
            }
        )
    }

    if (showAspectDialog) {
        AspectRatioDialog(
            current = state.aspectRatio,
            onSelect = editorViewModel::setAspectRatio,
            onDismiss = { showAspectDialog = false }
        )
    }

    val targetEffects = editorViewModel.resolveTargetVisualClip()?.visualEffects ?: state.activeVisualEffects

    if (showFiltersDialog) {
        FiltersAndEffectsDialog(
            currentEffects = targetEffects,
            initialCategory = initialFilterCategory,
            onSelectPreset = editorViewModel::applyFilterPreset,
            onChangeIntensity = editorViewModel::setFilterIntensity,
            onResetAll = editorViewModel::resetVisualEffects,
            onDismiss = { showFiltersDialog = false }
        )
    }

    if (showFaceBeautyDialog) {
        FaceBeautyDialog(
            currentEffects = targetEffects,
            onApply = editorViewModel::updateFaceBeauty,
            onDismiss = { showFaceBeautyDialog = false }
        )
    }

    if (showBgBlurDialog) {
        BackgroundBlurDialog(
            currentEffects = targetEffects,
            onApply = editorViewModel::updateBackgroundBlur,
            onDismiss = { showBgBlurDialog = false }
        )
    }

    if (showAdjustDialog) {
        AdjustColorDialog(
            currentEffects = targetEffects,
            onApply = editorViewModel::updateColorAdjustments,
            onDismiss = { showAdjustDialog = false }
        )
    }

    if (showOverlayHubDialog) {
        val overlayCount = state.clips.count { it.trackType == TrackType.OVERLAY.name || it.trackType == TrackType.PIP_VIDEO.name }
        OverlayHubDialog(
            activeOverlayCount = overlayCount,
            onAddPhotoOverlay = {
                overlayPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            onAddPipVideo = {
                pipVideoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
            },
            onAddSticker = editorViewModel::addStickerOverlay,
            onDismiss = { showOverlayHubDialog = false }
        )
    }

    if (showOverlayInspectorDialog && state.selectedClip != null &&
        (state.selectedClip!!.trackType == TrackType.OVERLAY.name || state.selectedClip!!.trackType == TrackType.PIP_VIDEO.name)
    ) {
        val targetOverlay = state.selectedClip!!
        OverlayKeyframeInspectorDialog(
            clip = targetOverlay,
            onUpdatePayload = { updated ->
                editorViewModel.updateOverlayPayload(targetOverlay.id, updated, persistUndo = true)
            },
            onMoveZOrder = { delta ->
                editorViewModel.moveOverlayZOrder(targetOverlay.id, delta)
            },
            onDismiss = { showOverlayInspectorDialog = false }
        )
    }

    if (showMotionDialog) {
        MovieMotionTransitionDialog(
            currentEffects = targetEffects,
            onApply = editorViewModel::updateClipTransitionAndMotion,
            onDismiss = { showMotionDialog = false }
        )
    }

    if (showAiStudioDialog) {
        AiDirectorStudioDialog(
            aiState = aiState,
            onRunAutoDirector = editorViewModel::runAiAutoDirector,
            onGenerateScript = editorViewModel::generateAiReelScript,
            onGenerateCaptions = editorViewModel::generateAiCaptions,
            onApplyDirectorPlan = editorViewModel::applyAiDirectorPlan,
            onAddTextOverlay = editorViewModel::addAiTextOverlay,
            onResetAi = editorViewModel::resetAiState,
            onDismiss = { showAiStudioDialog = false }
        )
    }

    if (showCategoryDialog) {
        CategoryPackPickerDialog(
            onApplyCategory = editorViewModel::applyCategoryPack,
            onDismiss = { showCategoryDialog = false }
        )
    }

    if (showExportDialog) {
        ExportMp4Dialog(
            defaultResolution = state.defaultResolution,
            defaultFps = state.defaultFps,
            exportState = exportState,
            onStartExport = editorViewModel::startExport,
            onCancelExport = editorViewModel::cancelExport,
            onResetAndClose = {
                editorViewModel.resetExportState()
                showExportDialog = false
            }
        )
    }
}

private data class EditorToolItem(
    val label: String,
    val icon: ImageVector,
    val tint: Color,
    val tag: String,
    val onClick: () -> Unit
)
