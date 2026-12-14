package com.example.ui.editor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MovieFilter
import androidx.compose.material.icons.filled.PictureInPicture
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ai.AiDirectorPlan
import com.example.ai.AiStudioUiState
import com.example.data.local.ClipVisualEffects
import com.example.data.local.OverlayLayerPayload
import com.example.data.local.TimelineClipSnapshot
import com.example.editor.engine.CategoryStudioBlueprint
import com.example.editor.engine.StudioCategoryCatalog
import com.example.editor.engine.StudioMotionCatalog
import com.example.editor.engine.StudioStickerPreset
import com.example.editor.engine.VideoEditCategory
import com.example.ui.theme.ErrorRose
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.PureWhite
import com.example.ui.theme.StudioBlueBright
import com.example.ui.theme.StudioBlueContainer
import com.example.ui.theme.StudioGold
import com.example.ui.theme.StudioGoldBright
import com.example.ui.theme.StudioGoldContainer
import com.example.ui.theme.StudioRoyalBlue
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.TrackAudioEmerald
import com.example.ui.theme.TrackImageCyan

@Composable
fun OverlayHubDialog(
    activeOverlayCount: Int,
    onAddPhotoOverlay: () -> Unit,
    onAddPipVideo: () -> Unit,
    onAddSticker: (StudioStickerPreset) -> Unit,
    onDismiss: () -> Unit
) {
    var stickerSearch by remember { mutableStateOf("") }
    val filteredStickers = remember(stickerSearch) {
        val q = stickerSearch.trim().lowercase()
        if (q.isBlank()) StudioMotionCatalog.stickers
        else StudioMotionCatalog.stickers.filter {
            it.title.lowercase().contains(q) || it.subtitle.lowercase().contains(q) || it.id.lowercase().contains(q)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianElevated,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Layers, contentDescription = null, tint = TrackImageCyan)
                Column {
                    Text(stringResource(R.string.overlay_hub_title), color = PureWhite)
                    Text(
                        "$activeOverlayCount active overlay layers on timeline",
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioGoldBright
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            onDismiss()
                            onAddPhotoOverlay()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = StudioRoyalBlue),
                        modifier = Modifier.weight(1f).testTag("add_photo_overlay_button")
                    ) {
                        Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.add_photo_overlay), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onAddPipVideo()
                        },
                        border = BorderStroke(1.dp, StudioGold),
                        modifier = Modifier.weight(1f).testTag("add_pip_video_button")
                    ) {
                        Icon(Icons.Filled.PictureInPicture, contentDescription = null, tint = StudioGoldBright, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.add_pip_video), color = StudioGoldBright, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                Text(
                    stringResource(R.string.pro_stickers_title),
                    style = MaterialTheme.typography.labelLarge,
                    color = StudioGoldBright
                )
                OutlinedTextField(
                    value = stickerSearch,
                    onValueChange = { stickerSearch = it },
                    singleLine = true,
                    placeholder = { Text("Search islamic, news, tech, comic, movie…", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = StudioGoldBright) },
                    trailingIcon = {
                        if (stickerSearch.isNotEmpty()) {
                            IconButton(onClick = { stickerSearch = "" }) {
                                Icon(Icons.Filled.Clear, contentDescription = "Clear")
                            }
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = StudioGold,
                        unfocusedBorderColor = ObsidianBorder,
                        focusedContainerColor = ObsidianSurface,
                        unfocusedContainerColor = ObsidianSurface,
                        focusedTextColor = PureWhite,
                        unfocusedTextColor = PureWhite
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 240.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filteredStickers, key = { it.id }) { sticker ->
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = ObsidianSurface,
                            border = BorderStroke(1.dp, ObsidianBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.small)
                                .clickable {
                                    onAddSticker(sticker)
                                    onDismiss()
                                }
                                .testTag("sticker_preset_${sticker.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(Color(sticker.accentHex))
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(sticker.title, style = MaterialTheme.typography.titleSmall, color = PureWhite, fontWeight = FontWeight.SemiBold)
                                    Text(sticker.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text("+ Add", style = MaterialTheme.typography.labelMedium, color = StudioGoldBright)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.close), color = StudioGoldBright) }
        }
    )
}

@Composable
fun OverlayKeyframeInspectorDialog(
    clip: TimelineClipSnapshot,
    onUpdatePayload: (OverlayLayerPayload) -> Unit,
    onMoveZOrder: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val init = clip.overlayPayload ?: OverlayLayerPayload()
    var posX by remember(clip.id) { mutableFloatStateOf(init.posX) }
    var posY by remember(clip.id) { mutableFloatStateOf(init.posY) }
    var scale by remember(clip.id) { mutableFloatStateOf(init.scale) }
    var rotation by remember(clip.id) { mutableFloatStateOf(init.rotationDeg) }
    var opacity by remember(clip.id) { mutableFloatStateOf(init.opacity) }
    var animStyle by remember(clip.id) { mutableStateOf(init.animationStyle) }
    var chromaColor by remember(clip.id) { mutableStateOf(init.chromaKeyColor) }
    var chromaSim by remember(clip.id) { mutableFloatStateOf(init.chromaSimilarity) }
    var kfEnabled by remember(clip.id) { mutableStateOf(init.keyframesEnabled) }
    var endPosX by remember(clip.id) { mutableFloatStateOf(init.endPosX) }
    var endPosY by remember(clip.id) { mutableFloatStateOf(init.endPosY) }
    var endScale by remember(clip.id) { mutableFloatStateOf(init.endScale) }
    var endRotation by remember(clip.id) { mutableFloatStateOf(init.endRotationDeg) }
    var endOpacity by remember(clip.id) { mutableFloatStateOf(init.endOpacity) }

    val supportsChroma = init.kind == "photo" || init.kind == "pip_video"

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianElevated,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Animation, contentDescription = null, tint = StudioGoldBright)
                Text(stringResource(R.string.overlay_inspector_title), color = PureWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = { onMoveZOrder(-1) }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.ArrowDownward, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Send Back")
                    }
                    OutlinedButton(onClick = { onMoveZOrder(1) }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.ArrowUpward, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Bring Front")
                    }
                }

                Text("Loop / Entrance Animation", style = MaterialTheme.typography.labelLarge, color = StudioGoldBright)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(StudioMotionCatalog.overlayAnimations, key = { it.id }) { opt ->
                        FilterChip(
                            selected = animStyle == opt.id,
                            onClick = { animStyle = opt.id },
                            label = { Text(opt.label) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = StudioRoyalBlue, selectedLabelColor = PureWhite)
                        )
                    }
                }

                InspectorSlider("Size / Scale", scale, 0.12f..1.5f, StudioGoldBright) { scale = it }
                InspectorSlider("Rotation (°)", rotation, -180f..180f, StudioBlueBright) { rotation = it }
                InspectorSlider("Opacity", opacity, 0.05f..1f, StudioGoldBright) { opacity = it }

                // Keyframe Start -> End Motion Path
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = ObsidianSurface,
                    border = BorderStroke(1.dp, if (kfEnabled) StudioGold else ObsidianBorder)
                ) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Keyframe Motion (Start → End)", style = MaterialTheme.typography.titleSmall, color = PureWhite)
                                Text("Smoothly animates position, scale, spin & fade", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(checked = kfEnabled, onCheckedChange = { kfEnabled = it })
                        }
                        if (kfEnabled) {
                            OutlinedButton(
                                onClick = {
                                    endPosX = (posX + 0.18f).coerceAtMost(0.88f)
                                    endPosY = (posY - 0.14f).coerceAtLeast(0.14f)
                                    endScale = (scale * 1.25f).coerceAtMost(1.45f)
                                    endRotation = rotation + 15f
                                    endOpacity = opacity
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Preset Dynamic Drift End Keyframe", color = StudioGoldBright)
                            }
                            InspectorSlider("End X", endPosX, 0.10f..0.90f, StudioGoldBright) { endPosX = it }
                            InspectorSlider("End Y", endPosY, 0.10f..0.90f, StudioGoldBright) { endPosY = it }
                            InspectorSlider("End Scale", endScale, 0.12f..1.5f, StudioBlueBright) { endScale = it }
                            InspectorSlider("End Rotation (°)", endRotation, -180f..180f, StudioGoldBright) { endRotation = it }
                        }
                    }
                }

                // Chroma Key Green / Blue Screen Removal
                if (supportsChroma) {
                    Text("Chroma Key (Remove Green / Blue Screen)", style = MaterialTheme.typography.labelLarge, color = TrackAudioEmerald)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("none" to "Off", "green" to "Green Key", "blue" to "Blue Key").forEach { (key, label) ->
                            FilterChip(
                                selected = chromaColor == key,
                                onClick = { chromaColor = key },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = TrackAudioEmerald, selectedLabelColor = PureWhite)
                            )
                        }
                    }
                    if (chromaColor != "none") {
                        InspectorSlider("Key Tolerance", chromaSim, 0.15f..0.72f, TrackAudioEmerald) { chromaSim = it }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onUpdatePayload(
                        init.copy(
                            posX = posX,
                            posY = posY,
                            scale = scale,
                            rotationDeg = rotation,
                            opacity = opacity,
                            animationStyle = animStyle,
                            chromaKeyColor = chromaColor,
                            chromaSimilarity = chromaSim,
                            keyframesEnabled = kfEnabled,
                            endPosX = endPosX,
                            endPosY = endPosY,
                            endScale = endScale,
                            endRotationDeg = endRotation,
                            endOpacity = endOpacity
                        )
                    )
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = StudioRoyalBlue),
                modifier = Modifier.testTag("apply_overlay_inspector_button")
            ) {
                Text(stringResource(R.string.apply), color = PureWhite)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}

@Composable
private fun InspectorSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    accent: Color,
    onChange: (Float) -> Unit
) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = PureWhite)
            Text("${"%.2f".format(value)}", style = MaterialTheme.typography.labelMedium, color = accent)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent)
        )
    }
}

@Composable
fun MovieMotionTransitionDialog(
    currentEffects: ClipVisualEffects,
    onApply: (transitionIn: String, durationMs: Long, motionPreset: String, cinemaLetterbox: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var transitionIn by remember(currentEffects) { mutableStateOf(currentEffects.transitionIn) }
    var durationMs by remember(currentEffects) { mutableLongStateOf(currentEffects.transitionDurationMs) }
    var motionPreset by remember(currentEffects) { mutableStateOf(currentEffects.motionPreset) }
    var letterbox by remember(currentEffects) { mutableStateOf(currentEffects.cinemaLetterbox) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianElevated,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.MovieFilter, contentDescription = null, tint = StudioGoldBright)
                Text(stringResource(R.string.motion_dialog_title), color = PureWhite)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Opening Scene Transition", style = MaterialTheme.typography.labelLarge, color = StudioGoldBright)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(StudioMotionCatalog.movieTransitions, key = { it.id }) { t ->
                        FilterChip(
                            selected = transitionIn == t.id,
                            onClick = { transitionIn = t.id },
                            label = { Text(t.label) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = StudioRoyalBlue, selectedLabelColor = PureWhite)
                        )
                    }
                }
                if (transitionIn != "none") {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Transition Speed", style = MaterialTheme.typography.labelMedium, color = PureWhite)
                        Text("${durationMs}ms", style = MaterialTheme.typography.labelMedium, color = StudioGoldBright)
                    }
                    Slider(
                        value = durationMs.toFloat(),
                        onValueChange = { durationMs = it.toLong() },
                        valueRange = 300f..1800f,
                        colors = SliderDefaults.colors(thumbColor = StudioGoldBright, activeTrackColor = StudioRoyalBlue)
                    )
                }

                Text("Camera Motion / Ken Burns", style = MaterialTheme.typography.labelLarge, color = StudioBlueBright)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(StudioMotionCatalog.clipMotions, key = { it.id }) { m ->
                        FilterChip(
                            selected = motionPreset == m.id,
                            onClick = { motionPreset = m.id },
                            label = { Text(m.label) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = StudioRoyalBlue, selectedLabelColor = PureWhite)
                        )
                    }
                }

                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = ObsidianSurface,
                    border = BorderStroke(1.dp, if (letterbox) StudioGold else ObsidianBorder)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("2.39:1 Anamorphic Cinema Bars", style = MaterialTheme.typography.titleSmall, color = PureWhite)
                            Text("Widescreen movie black bars baked into MP4", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = letterbox, onCheckedChange = { letterbox = it })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onApply(transitionIn, durationMs, motionPreset, letterbox)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = StudioRoyalBlue),
                modifier = Modifier.testTag("apply_motion_transition_button")
            ) {
                Text(stringResource(R.string.apply), color = PureWhite)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}

@Composable
fun AiDirectorStudioDialog(
    aiState: AiStudioUiState,
    onRunAutoDirector: (styleMood: String) -> Unit,
    onGenerateScript: (topic: String, languageName: String) -> Unit,
    onGenerateCaptions: (topic: String, languageName: String) -> Unit,
    onApplyDirectorPlan: (AiDirectorPlan) -> Unit,
    onAddTextOverlay: (text: String, animationStyle: String, fontKey: String) -> Unit,
    onResetAi: () -> Unit,
    onDismiss: () -> Unit
) {
    var selectedMode by remember { mutableIntStateOf(0) } // 0=Auto-Director, 1=Script, 2=Captions
    var promptInput by remember { mutableStateOf("Dramatic royal cinema vlog with crisp portrait") }
    var langChoice by remember { mutableStateOf("English") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianElevated,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = StudioGoldBright)
                Text(stringResource(R.string.ai_studio_title), color = PureWhite)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0 to "AI Director", 1 to "Script", 2 to "Captions").forEach { (idx, label) ->
                        FilterChip(
                            selected = selectedMode == idx,
                            onClick = {
                                selectedMode = idx
                                onResetAi()
                            },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = StudioRoyalBlue, selectedLabelColor = PureWhite)
                        )
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(VideoEditCategory.entries, key = { it.id }) { cat ->
                        FilterChip(
                            selected = promptInput == cat.aiMoodHint,
                            onClick = {
                                promptInput = cat.aiMoodHint
                                if (cat == VideoEditCategory.ISLAMIC) langChoice = "Urdu"
                            },
                            label = { Text(cat.title) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = cat.accentColor.copy(alpha = 0.25f),
                                selectedLabelColor = StudioGoldBright,
                                containerColor = ObsidianSurface
                            )
                        )
                    }
                }

                OutlinedTextField(
                    value = promptInput,
                    onValueChange = { promptInput = it },
                    label = {
                        Text(
                            when (selectedMode) {
                                0 -> "Scene Mood / Style"
                                1 -> "Video Topic / Concept"
                                else -> "Caption / Hook Topic"
                            }
                        )
                    },
                    maxLines = 2,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = StudioGold,
                        unfocusedBorderColor = ObsidianBorder,
                        focusedTextColor = PureWhite,
                        unfocusedTextColor = PureWhite
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("ai_prompt_input")
                )

                if (selectedMode != 0) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("English", "Hindi", "Urdu").forEach { lang ->
                            FilterChip(
                                selected = langChoice == lang,
                                onClick = { langChoice = lang },
                                label = { Text(lang) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = StudioGoldContainer, selectedLabelColor = StudioGoldBright)
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        val clean = promptInput.ifBlank { "Cinematic reel" }
                        when (selectedMode) {
                            0 -> onRunAutoDirector(clean)
                            1 -> onGenerateScript(clean, langChoice)
                            else -> onGenerateCaptions(clean, langChoice)
                        }
                    },
                    enabled = aiState !is AiStudioUiState.Loading,
                    colors = ButtonDefaults.buttonColors(containerColor = StudioRoyalBlue),
                    modifier = Modifier.fillMaxWidth().testTag("ai_generate_button")
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = when (selectedMode) {
                            0 -> "Analyze Frame & Direct Movie Edit"
                            1 -> "Generate Reel Hook & Script"
                            else -> "Generate Viral Titles & Hashtags"
                        },
                        color = PureWhite
                    )
                }

                when (aiState) {
                    AiStudioUiState.Idle -> {
                        Text(
                            "Powered by live Gemini AI. Analyzes your active video frame and applies color grade, face retouch, transitions, motion, and animated titles in one tap.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    AiStudioUiState.Loading -> {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(Modifier.size(22.dp), color = StudioGoldBright, strokeWidth = 2.dp)
                            Spacer(Modifier.width(10.dp))
                            Text("Thinking with Gemini AI…", color = StudioGoldBright)
                        }
                    }
                    is AiStudioUiState.StreamingText -> {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = ObsidianSurface,
                            border = BorderStroke(1.dp, StudioBlueBright)
                        ) {
                            Text(
                                text = aiState.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = PureWhite,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                    is AiStudioUiState.DirectorReady -> {
                        val plan = aiState.plan
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = StudioBlueContainer,
                            border = BorderStroke(1.dp, StudioGold)
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = if (aiState.analyzedFrame) "Frame Analyzed • AI Director Plan" else "Mood Plan Ready",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = StudioGoldBright
                                )
                                Text(plan.directorNote, style = MaterialTheme.typography.bodySmall, color = PureWhite)
                                Text(
                                    "Grade: ${plan.filterId} • Blur: ${plan.blurMode} • Cut: ${plan.transitionIn} • Motion: ${plan.motionPreset}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TrackImageCyan
                                )
                                Text("Title Hook: \"${plan.titleText}\"", style = MaterialTheme.typography.labelMedium, color = StudioGoldBright)
                                Button(
                                    onClick = {
                                        onApplyDirectorPlan(plan)
                                        onDismiss()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = TrackAudioEmerald),
                                    modifier = Modifier.fillMaxWidth().testTag("apply_ai_director_button")
                                ) {
                                    Text("Apply AI Director Cut to Timeline", color = PureWhite)
                                }
                            }
                        }
                    }
                    is AiStudioUiState.ScriptReady -> {
                        val fontKey = when (langChoice) {
                            "Hindi" -> "hindi_kalam"
                            "Urdu" -> "urdu_nastaliq"
                            else -> "montserrat"
                        }
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = ObsidianSurface,
                            border = BorderStroke(1.dp, StudioGold)
                        ) {
                            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(aiState.script, style = MaterialTheme.typography.bodySmall, color = PureWhite)
                                Button(
                                    onClick = {
                                        onAddTextOverlay(aiState.hookLine, "pop_in", fontKey)
                                        onDismiss()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = StudioRoyalBlue),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Add Hook \"${aiState.hookLine}\" to Text Track", color = PureWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                    is AiStudioUiState.CaptionsReady -> {
                        val fontKey = when (langChoice) {
                            "Hindi" -> "hindi_kalam"
                            "Urdu" -> "urdu_nastaliq"
                            else -> "montserrat"
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            aiState.captions.forEach { cap ->
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = ObsidianSurface,
                                    border = BorderStroke(1.dp, ObsidianBorder),
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        onAddTextOverlay(cap.title, cap.animationStyle, fontKey)
                                        onDismiss()
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(cap.title, style = MaterialTheme.typography.titleSmall, color = PureWhite)
                                            Text("${cap.animationStyle} • ${cap.subtitle}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Text("+ Timeline", style = MaterialTheme.typography.labelMedium, color = StudioGoldBright)
                                    }
                                }
                            }
                            if (aiState.hashtags.isNotEmpty()) {
                                Text(aiState.hashtags.joinToString(" "), style = MaterialTheme.typography.labelSmall, color = StudioBlueBright)
                            }
                        }
                    }
                    is AiStudioUiState.Error -> {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = ErrorRose.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, ErrorRose)
                        ) {
                            Text(
                                text = aiState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = ErrorRose,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.close), color = StudioGoldBright) }
        }
    )
}

@Composable
fun CategoryPackPickerDialog(
    onApplyCategory: (VideoEditCategory, CategoryStudioBlueprint?) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedCat by remember { mutableStateOf(VideoEditCategory.ISLAMIC) }
    val blueprints = remember(selectedCat) { StudioCategoryCatalog.blueprintsFor(selectedCat) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianElevated,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Style, contentDescription = null, tint = StudioGoldBright)
                Text(stringResource(R.string.category_picker_title), color = PureWhite)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(VideoEditCategory.entries, key = { it.id }) { cat ->
                        FilterChip(
                            selected = selectedCat == cat,
                            onClick = { selectedCat = cat },
                            label = { Text(cat.title) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = StudioRoyalBlue,
                                selectedLabelColor = PureWhite,
                                containerColor = ObsidianSurface
                            ),
                            modifier = Modifier.testTag("editor_cat_chip_${cat.id}")
                        )
                    }
                }

                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = ObsidianSurface,
                    border = BorderStroke(1.dp, selectedCat.accentColor.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("${selectedCat.title} (${selectedCat.hindiLabel})", style = MaterialTheme.typography.titleMedium, color = PureWhite, fontWeight = FontWeight.Bold)
                        Text(selectedCat.tagline, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Button(
                            onClick = {
                                onApplyCategory(selectedCat, null)
                                onDismiss()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = StudioRoyalBlue),
                            modifier = Modifier.fillMaxWidth().testTag("apply_category_pack_button")
                        ) {
                            Text("Apply ${selectedCat.title} LUT + HUD + Audio", color = PureWhite)
                        }
                    }
                }

                Text("Or pick a ${selectedCat.title} Blueprint:", style = MaterialTheme.typography.labelLarge, color = StudioGoldBright)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    blueprints.forEach { bp ->
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = ObsidianSurface,
                            border = BorderStroke(1.dp, ObsidianBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.small)
                                .clickable {
                                    onApplyCategory(selectedCat, bp)
                                    onDismiss()
                                }
                                .testTag("apply_blueprint_${bp.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(bp.title, style = MaterialTheme.typography.titleSmall, color = PureWhite, fontWeight = FontWeight.SemiBold)
                                    Text(bp.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text("+ Apply", style = MaterialTheme.typography.labelMedium, color = StudioGoldBright)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.close), color = StudioGoldBright) }
        }
    )
}
