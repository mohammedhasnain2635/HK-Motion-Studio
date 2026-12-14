package com.example.ui.editor

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.PictureInPicture
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.TimelineClipSnapshot
import com.example.data.local.TrackType
import com.example.ui.home.formatMsShort
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.PureWhite
import com.example.ui.theme.StudioBlueBright
import com.example.ui.theme.StudioGold
import com.example.ui.theme.StudioGoldBright
import com.example.ui.theme.StudioRoyalBlue
import com.example.ui.theme.TrackAudioEmerald
import com.example.ui.theme.TrackImageCyan
import com.example.ui.theme.TrackTextGold
import com.example.ui.theme.TrackVideoBlue
import kotlin.math.roundToInt

@Composable
fun TimelineTracksView(
    clips: List<TimelineClipSnapshot>,
    selectedClipId: String?,
    playheadMs: Long,
    totalDurationMs: Long,
    zoomScale: Float,
    markersMs: List<Long>,
    isPlaying: Boolean,
    onSeekMs: (Long) -> Unit,
    onSelectClip: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val pxPerSecDp = (52f * zoomScale).dp
    val density = LocalDensity.current
    val pxPerMs = with(density) { (pxPerSecDp / 1000f).toPx() }
    val scrollState = rememberScrollState()

    val visualClips = clips.filter { it.trackType == TrackType.VIDEO.name || it.trackType == TrackType.IMAGE.name }
        .sortedBy { it.orderIndex }
    val overlayClips = clips.filter { it.trackType == TrackType.OVERLAY.name || it.trackType == TrackType.PIP_VIDEO.name }
        .sortedBy { it.orderIndex }
    val textClips = clips.filter { it.trackType == TrackType.TEXT.name }
    val audioClips = clips.filter { it.trackType == TrackType.AUDIO.name }

    val timelineSeconds = ((totalDurationMs.coerceAtLeast(10_000L) + 4000L) / 1000L).toInt()
    val trackContentWidth = (pxPerSecDp * timelineSeconds)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .background(ObsidianBlack)
    ) {
        val halfViewport = maxWidth / 2
        val halfViewportPx = with(density) { halfViewport.toPx() }

        // Keep fixed center playhead synced while playing
        LaunchedEffect(playheadMs, isPlaying) {
            if (isPlaying) {
                val targetScroll = (playheadMs * pxPerMs).roundToInt().coerceAtLeast(0)
                scrollState.scrollTo(targetScroll)
            }
        }

        // Convert manual timeline scroll into playhead scrubbing when paused
        LaunchedEffect(scrollState.value, isPlaying) {
            if (!isPlaying && scrollState.isScrollInProgress) {
                val scrubbedMs = (scrollState.value / pxPerMs).toLong().coerceIn(0L, totalDurationMs)
                onSeekMs(scrubbedMs)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(totalDurationMs, pxPerMs) {
                    detectHorizontalDragGestures { _, _ -> }
                }
        ) {
            // Scrollable Tracks + Ruler centered around the crimson playhead
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .horizontalScroll(scrollState)
            ) {
                Column(
                    modifier = Modifier
                        .padding(horizontal = halfViewport)
                        .width(trackContentWidth)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Timecode Ruler & Markers
                    TimeRulerRow(
                        totalSeconds = timelineSeconds,
                        pxPerSecDp = pxPerSecDp,
                        markersMs = markersMs,
                        onJumpToMs = { ms -> onSeekMs(ms) }
                    )

                    // Track 1: Video / Image
                    TrackLabelRow(
                        label = stringResource(R.string.track_video),
                        accent = TrackVideoBlue
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                            .clip(MaterialTheme.shapes.small)
                            .background(ObsidianElevated.copy(alpha = 0.65f))
                            .clickable { onSelectClip(null) }
                    ) {
                        Row(modifier = Modifier.fillMaxHeight()) {
                            visualClips.forEach { clip ->
                                val w = (pxPerSecDp * (clip.effectiveDurationMs / 1000f)).coerceAtLeast(36.dp)
                                val selected = clip.id == selectedClipId
                                VisualClipBlock(
                                    clip = clip,
                                    width = w,
                                    isSelected = selected,
                                    onClick = { onSelectClip(clip.id) }
                                )
                            }
                        }
                    }

                    // Track 2: Multi-Layer Overlays & PIP Videos (supports unlimited stacked layers)
                    if (overlayClips.isNotEmpty()) {
                        TrackLabelRow(
                            label = stringResource(R.string.track_overlay, overlayClips.size),
                            accent = TrackImageCyan
                        )
                        overlayClips.forEachIndexed { layerIdx, clip ->
                            val startOffset = pxPerSecDp * (clip.timelineStartMs / 1000f)
                            val w = (pxPerSecDp * (clip.effectiveDurationMs / 1000f)).coerceAtLeast(52.dp)
                            val selected = clip.id == selectedClipId
                            val isPip = clip.trackType == TrackType.PIP_VIDEO.name
                            val accent = if (isPip) StudioBlueBright else TrackImageCyan
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(34.dp)
                                    .clip(MaterialTheme.shapes.small)
                                    .background(ObsidianElevated.copy(alpha = 0.50f))
                                    .clickable { onSelectClip(null) }
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = accent.copy(alpha = if (selected) 0.36f else 0.22f),
                                    border = BorderStroke(
                                        if (selected) 2.dp else 1.dp,
                                        if (selected) StudioGoldBright else accent
                                    ),
                                    modifier = Modifier
                                        .offset(x = startOffset)
                                        .width(w)
                                        .fillMaxHeight()
                                        .padding(vertical = 2.dp)
                                        .clickable { onSelectClip(clip.id) }
                                        .testTag("overlay_clip_${clip.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isPip) Icons.Filled.PictureInPicture else Icons.Filled.Layers,
                                            contentDescription = null,
                                            tint = accent,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = "L${layerIdx + 1}: ${clip.title}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = PureWhite,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Track 2: Text Overlays
                    TrackLabelRow(
                        label = stringResource(R.string.track_text),
                        accent = TrackTextGold
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(38.dp)
                            .clip(MaterialTheme.shapes.small)
                            .background(ObsidianElevated.copy(alpha = 0.55f))
                            .clickable { onSelectClip(null) }
                    ) {
                        textClips.forEach { clip ->
                            val startOffset = pxPerSecDp * (clip.timelineStartMs / 1000f)
                            val w = (pxPerSecDp * (clip.effectiveDurationMs / 1000f)).coerceAtLeast(48.dp)
                            val selected = clip.id == selectedClipId
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = TrackTextGold.copy(alpha = if (selected) 0.35f else 0.22f),
                                border = BorderStroke(
                                    if (selected) 2.dp else 1.dp,
                                    if (selected) PureWhite else TrackTextGold
                                ),
                                modifier = Modifier
                                    .offset(x = startOffset)
                                    .width(w)
                                    .fillMaxHeight()
                                    .padding(vertical = 2.dp)
                                    .clickable { onSelectClip(clip.id) }
                                    .testTag("text_clip_${clip.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Filled.TextFields, contentDescription = null, tint = TrackTextGold, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = clip.textPayload?.text ?: clip.title,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = PureWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // Track 3: Audio & Waveforms
                    TrackLabelRow(
                        label = stringResource(R.string.track_audio),
                        accent = TrackAudioEmerald
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .clip(MaterialTheme.shapes.small)
                            .background(ObsidianElevated.copy(alpha = 0.55f))
                            .clickable { onSelectClip(null) }
                    ) {
                        audioClips.forEach { clip ->
                            val startOffset = pxPerSecDp * (clip.timelineStartMs / 1000f)
                            val w = (pxPerSecDp * (clip.effectiveDurationMs / 1000f)).coerceAtLeast(48.dp)
                            val selected = clip.id == selectedClipId
                            AudioClipBlock(
                                clip = clip,
                                startOffset = startOffset,
                                width = w,
                                isSelected = selected,
                                onClick = { onSelectClip(clip.id) }
                            )
                        }
                    }
                }
            }
        }

        // Fixed Gold Center Playhead Needle (CapCut style)
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxHeight()
                .width(16.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(StudioGold)
            )
            Box(
                modifier = Modifier
                    .padding(top = 10.dp)
                    .width(2.5.dp)
                    .fillMaxHeight()
                    .background(StudioGoldBright)
            )
        }
    }
}

@Composable
private fun TimeRulerRow(
    totalSeconds: Int,
    pxPerSecDp: Dp,
    markersMs: List<Long>,
    onJumpToMs: (Long) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(26.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val secPx = pxPerSecDp.toPx()
            for (s in 0..totalSeconds) {
                val x = s * secPx
                drawLine(
                    color = Color(0xFF475569),
                    start = Offset(x, size.height - 10f),
                    end = Offset(x, size.height),
                    strokeWidth = 2f
                )
                val halfX = x + secPx / 2f
                if (halfX < size.width) {
                    drawLine(
                        color = Color(0xFF334155),
                        start = Offset(halfX, size.height - 5f),
                        end = Offset(halfX, size.height),
                        strokeWidth = 1.5f
                    )
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            for (s in 0 until totalSeconds step 2) {
                Text(
                    text = formatMsShort(s * 1000L),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(pxPerSecDp * 2)
                )
            }
        }
        markersMs.forEach { marker ->
            val offsetDp = pxPerSecDp * (marker / 1000f)
            Icon(
                imageVector = Icons.Filled.Bookmark,
                contentDescription = "Marker",
                tint = StudioGoldBright,
                modifier = Modifier
                    .offset(x = offsetDp - 8.dp, y = 4.dp)
                    .size(16.dp)
                    .clickable { onJumpToMs(marker) }
            )
        }
    }
}

@Composable
private fun TrackLabelRow(label: String, accent: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(accent)
        )
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun VisualClipBlock(
    clip: TimelineClipSnapshot,
    width: Dp,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val isImage = clip.trackType == TrackType.IMAGE.name
    val borderColor = if (isSelected) StudioGoldBright else if (isImage) TrackImageCyan else StudioRoyalBlue
    Box(
        modifier = Modifier
            .width(width)
            .fillMaxHeight()
            .padding(horizontal = 1.5.dp, vertical = 2.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(ObsidianSurfaceHigh)
            .border(if (isSelected) 2.dp else 1.dp, borderColor, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .testTag("visual_clip_${clip.id}")
    ) {
        if (clip.sourceUri.isNotBlank()) {
            AsyncImage(
                model = Uri.parse(clip.sourceUri),
                contentDescription = clip.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.38f))
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = if (isImage) Icons.Filled.Image else Icons.Filled.Videocam,
                    contentDescription = null,
                    tint = PureWhite,
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = clip.title,
                    style = MaterialTheme.typography.labelMedium,
                    color = PureWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (clip.isMuted) {
                    Icon(Icons.Filled.VolumeOff, contentDescription = "Muted", tint = StudioGoldBright, modifier = Modifier.size(12.dp))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = formatMsShort(clip.effectiveDurationMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = PureWhite
                )
                if (kotlin.math.abs(clip.speed - 1.0f) > 0.05f) {
                    Text(
                        text = "${"%.1f".format(clip.speed)}x",
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioGoldBright
                    )
                }
                if (clip.visualEffects.hasAnyEffect) {
                    Text(
                        text = "FX",
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioGoldBright,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(StudioBlueBright.copy(alpha = 0.65f))
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AudioClipBlock(
    clip: TimelineClipSnapshot,
    startOffset: Dp,
    width: Dp,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = TrackAudioEmerald.copy(alpha = if (isSelected) 0.30f else 0.18f),
        border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) Color.White else TrackAudioEmerald),
        modifier = Modifier
            .offset(x = startOffset)
            .width(width)
            .fillMaxHeight()
            .padding(vertical = 2.dp)
            .clickable(onClick = onClick)
            .testTag("audio_clip_${clip.id}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Real Waveform Peaks Canvas
            val peaks = clip.waveformPeaks.ifEmpty { List(24) { 0.4f } }
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 4.dp, vertical = 6.dp)
            ) {
                val barW = (size.width / peaks.size.coerceAtLeast(1)).coerceAtLeast(2f)
                val centerY = size.height / 2f
                peaks.forEachIndexed { idx, amp ->
                    val x = idx * barW + barW / 2f
                    val halfH = (amp.coerceIn(0.08f, 1f) * size.height * 0.45f)
                    drawLine(
                        color = TrackAudioEmerald.copy(alpha = if (clip.isMuted) 0.25f else 0.85f),
                        start = Offset(x, centerY - halfH),
                        end = Offset(x, centerY + halfH),
                        strokeWidth = (barW * 0.6f).coerceIn(1.5f, 5f)
                    )
                }
            }
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(Icons.Filled.Audiotrack, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                Text(
                    text = clip.title,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
