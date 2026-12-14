package com.example.ui.editor

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.FaceRetouchingNatural
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.example.R
import com.example.data.local.AspectRatioPreset
import com.example.data.local.ClipVisualEffects
import com.example.data.local.ExportQuality
import com.example.data.local.ExportResolution
import com.example.data.local.TextOverlayPayload
import com.example.data.local.TimelineClipSnapshot
import com.example.data.local.TrackType
import com.example.editor.engine.BuiltInAudioTrack
import com.example.editor.engine.ExportUiState
import com.example.editor.engine.FilterCategory
import com.example.editor.engine.StudioEffectsEngine
import com.example.editor.engine.StudioFilterCatalog
import com.example.editor.engine.StudioFilterPreset
import com.example.editor.engine.StudioMotionCatalog
import com.example.ui.home.formatMsShort
import com.example.ui.theme.ErrorRose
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
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.TrackAudioEmerald

@Composable
fun FiltersAndEffectsDialog(
    currentEffects: ClipVisualEffects,
    initialCategory: FilterCategory = FilterCategory.ALL,
    onSelectPreset: (StudioFilterPreset) -> Unit,
    onChangeIntensity: (Float) -> Unit,
    onResetAll: () -> Unit,
    onDismiss: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(initialCategory) }
    var intensity by remember(currentEffects.filterId, currentEffects.filterIntensity) {
        mutableFloatStateOf(currentEffects.filterIntensity)
    }

    val filteredPresets = remember(searchQuery, selectedCategory) {
        StudioFilterCatalog.search(searchQuery, selectedCategory)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianElevated,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.AutoFixHigh, contentDescription = null, tint = StudioGoldBright)
                Text(stringResource(R.string.editor_filters), color = PureWhite)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    singleLine = true,
                    placeholder = {
                        Text(
                            stringResource(R.string.search_filters_hint),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(Icons.Filled.Search, contentDescription = "Search", tint = StudioGoldBright)
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("filter_search_input")
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(FilterCategory.entries) { category ->
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = { selectedCategory = category },
                            label = { Text(category.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = StudioRoyalBlue,
                                selectedLabelColor = PureWhite,
                                containerColor = ObsidianSurface,
                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }

                if (currentEffects.filterId != "none") {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Effect Strength", style = MaterialTheme.typography.labelLarge, color = PureWhite)
                            Text("${(intensity * 100).toInt()}%", style = MaterialTheme.typography.labelLarge, color = StudioGoldBright)
                        }
                        Slider(
                            value = intensity,
                            onValueChange = { intensity = it },
                            onValueChangeFinished = { onChangeIntensity(intensity) },
                            valueRange = 0f..1f,
                            colors = SliderDefaults.colors(
                                thumbColor = StudioGoldBright,
                                activeTrackColor = StudioGold
                            )
                        )
                    }
                }

                if (filteredPresets.isEmpty()) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = ObsidianSurface,
                        border = BorderStroke(1.dp, ObsidianBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No matching filter or effect for \"$searchQuery\". Try \"face\", \"blur\", \"royal\", \"gold\", or \"glitch\".",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filteredPresets, key = { it.id }) { preset ->
                            val isSelected = currentEffects.filterId == preset.id
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = if (isSelected) StudioBlueContainer else ObsidianSurface,
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) StudioGold else ObsidianBorder
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.small)
                                    .clickable { onSelectPreset(preset) }
                                    .testTag("filter_preset_${preset.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    val previewFx = remember(preset.id) {
                                        StudioFilterCatalog.applyPresetToEffects(ClipVisualEffects(), preset)
                                    }
                                    val previewFilter = remember(preset.id) {
                                        ColorFilter.colorMatrix(StudioEffectsEngine.buildComposeColorMatrix(previewFx))
                                    }
                                    Image(
                                        painter = painterResource(id = R.drawable.founder_portrait_preview),
                                        contentDescription = "${preset.name} preview",
                                        contentScale = ContentScale.Crop,
                                        colorFilter = previewFilter,
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .border(1.dp, preset.badgeColor, RoundedCornerShape(8.dp))
                                            .then(
                                                if (previewFx.blurMode != "none" && previewFx.blurIntensity > 0.05f) {
                                                    Modifier.blur((previewFx.blurIntensity * 5f).dp)
                                                } else Modifier
                                            )
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = preset.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = PureWhite
                                        )
                                        Text(
                                            text = preset.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (isSelected) StudioGoldContainer else ObsidianElevated
                                    ) {
                                        Text(
                                            text = if (isSelected) "Active" else preset.category.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isSelected) StudioGoldBright else StudioBlueBright,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = StudioRoyalBlue)
            ) {
                Text(stringResource(R.string.close), color = PureWhite)
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    onResetAll()
                    onDismiss()
                }
            ) {
                Text(stringResource(R.string.reset), color = StudioGoldBright)
            }
        }
    )
}

@Composable
fun FaceBeautyDialog(
    currentEffects: ClipVisualEffects,
    onApply: (smooth: Float, brighten: Float, rosy: Float, clarity: Float) -> Unit,
    onDismiss: () -> Unit
) {
    var smooth by remember(currentEffects) { mutableFloatStateOf(currentEffects.faceSmooth) }
    var brighten by remember(currentEffects) { mutableFloatStateOf(currentEffects.faceBrighten) }
    var rosy by remember(currentEffects) { mutableFloatStateOf(currentEffects.faceRosy) }
    var clarity by remember(currentEffects) { mutableFloatStateOf(currentEffects.faceClarity) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianElevated,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.FaceRetouchingNatural, contentDescription = null, tint = StudioGoldBright)
                Text(stringResource(R.string.face_beauty_title), color = PureWhite)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val sampleFx = remember(smooth, brighten, rosy, clarity) {
                    ClipVisualEffects(faceSmooth = smooth, faceBrighten = brighten, faceRosy = rosy, faceClarity = clarity)
                }
                val sampleColorFilter = remember(sampleFx) {
                    ColorFilter.colorMatrix(StudioEffectsEngine.buildComposeColorMatrix(sampleFx))
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ObsidianSurface,
                    border = BorderStroke(1.dp, StudioGold.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.founder_portrait_preview),
                            contentDescription = "Face Retouch Demo",
                            contentScale = ContentScale.Crop,
                            colorFilter = sampleColorFilter,
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.dp, StudioGoldBright, RoundedCornerShape(8.dp))
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Live Face Filter Preview", style = MaterialTheme.typography.labelLarge, color = StudioGoldBright)
                            Text("Applies only filter/beauty parameters to your clip.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = smooth in 0.45f..0.60f && brighten in 0.25f..0.40f,
                        onClick = {
                            smooth = 0.52f
                            brighten = 0.32f
                            rosy = 0.24f
                            clarity = 0.28f
                        },
                        label = { Text("Natural") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = StudioRoyalBlue, selectedLabelColor = PureWhite)
                    )
                    FilterChip(
                        selected = smooth >= 0.72f,
                        onClick = {
                            smooth = 0.78f
                            brighten = 0.44f
                            rosy = 0.34f
                            clarity = 0.40f
                        },
                        label = { Text("Studio Glow") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = StudioRoyalBlue, selectedLabelColor = PureWhite)
                    )
                    FilterChip(
                        selected = smooth == 0f && brighten == 0f && rosy == 0f && clarity == 0f,
                        onClick = {
                            smooth = 0f
                            brighten = 0f
                            rosy = 0f
                            clarity = 0f
                        },
                        label = { Text(stringResource(R.string.reset)) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = StudioGoldContainer, selectedLabelColor = StudioGoldBright)
                    )
                }

                BeautySliderRow(stringResource(R.string.skin_smooth), smooth, StudioGoldBright, StudioGold) { smooth = it }
                BeautySliderRow(stringResource(R.string.face_brighten), brighten, StudioBlueBright, StudioRoyalBlue) { brighten = it }
                BeautySliderRow(stringResource(R.string.face_rosy), rosy, StudioGoldBright, StudioGold) { rosy = it }
                BeautySliderRow(stringResource(R.string.eye_clarity), clarity, StudioBlueBright, StudioRoyalBlue) { clarity = it }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onApply(smooth, brighten, rosy, clarity)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = StudioRoyalBlue),
                modifier = Modifier.testTag("apply_face_beauty_button")
            ) {
                Text(stringResource(R.string.apply), color = PureWhite)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel), color = PureWhite) }
        }
    )
}

@Composable
private fun BeautySliderRow(
    label: String,
    value: Float,
    thumbColor: Color,
    trackColor: Color,
    onChange: (Float) -> Unit
) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = PureWhite)
            Text("${(value * 100).toInt()}%", style = MaterialTheme.typography.labelLarge, color = thumbColor)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(thumbColor = thumbColor, activeTrackColor = trackColor)
        )
    }
}

@Composable
fun BackgroundBlurDialog(
    currentEffects: ClipVisualEffects,
    onApply: (mode: String, intensity: Float, focusRadius: Float) -> Unit,
    onDismiss: () -> Unit
) {
    var mode by remember(currentEffects) { mutableStateOf(currentEffects.blurMode) }
    var intensity by remember(currentEffects) {
        mutableFloatStateOf(if (currentEffects.blurIntensity > 0.01f) currentEffects.blurIntensity else 0.68f)
    }
    var focusRadius by remember(currentEffects) { mutableFloatStateOf(currentEffects.blurFocusRadius) }

    val modes = listOf(
        Triple("none", "No Blur", "Original crisp full frame"),
        Triple("portrait_bokeh", "Portrait Bokeh", "Keeps center subject sharp, blurs background"),
        Triple("reels_backdrop", "Reels Canvas Blur", "Blurred full-frame backdrop behind clip"),
        Triple("gaussian_soft", "Soft Gaussian", "Smooth cinematic background blur")
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianElevated,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.BlurOn, contentDescription = null, tint = StudioBlueBright)
                Text(stringResource(R.string.bg_blur_title), color = PureWhite)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ObsidianSurface,
                    border = BorderStroke(1.dp, StudioBlueBright.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.dp, StudioBlueBright, RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.founder_portrait_preview),
                                contentDescription = "Background Blur Demo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .then(
                                        if (mode != "none" && intensity > 0.02f) Modifier.blur((intensity * 8f).dp)
                                        else Modifier
                                    )
                            )
                            if (mode == "portrait_bokeh" || mode == "reels_backdrop") {
                                Image(
                                    painter = painterResource(id = R.drawable.founder_portrait_preview),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(if (mode == "portrait_bokeh") 32.dp else 40.dp)
                                        .clip(CircleShape)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Live Bokeh & BG Blur Preview", style = MaterialTheme.typography.labelLarge, color = StudioBlueBright)
                            Text("Only blur effect applies to your video/photo.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                modes.forEach { (key, title, desc) ->
                    val selected = mode == key
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = if (selected) StudioBlueContainer else ObsidianSurface,
                        border = BorderStroke(1.dp, if (selected) StudioGold else ObsidianBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.small)
                            .clickable { mode = key }
                            .testTag("blur_mode_$key")
                    ) {
                        Column(Modifier.padding(10.dp)) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (selected) StudioGoldBright else PureWhite,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                if (mode != "none") {
                    BeautySliderRow(stringResource(R.string.blur_intensity), intensity, StudioBlueBright, StudioRoyalBlue) {
                        intensity = it
                    }
                }

                if (mode == "portrait_bokeh") {
                    Column {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(stringResource(R.string.focus_area), style = MaterialTheme.typography.labelLarge, color = PureWhite)
                            Text("${(focusRadius * 100).toInt()}%", style = MaterialTheme.typography.labelLarge, color = StudioGoldBright)
                        }
                        Slider(
                            value = focusRadius,
                            onValueChange = { focusRadius = it },
                            valueRange = 0.20f..0.75f,
                            colors = SliderDefaults.colors(thumbColor = StudioGoldBright, activeTrackColor = StudioGold)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onApply(mode, if (mode == "none") 0f else intensity, focusRadius)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = StudioRoyalBlue),
                modifier = Modifier.testTag("apply_bg_blur_button")
            ) {
                Text(stringResource(R.string.apply), color = PureWhite)
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    onApply("none", 0f, 0.44f)
                    onDismiss()
                }
            ) {
                Text(stringResource(R.string.reset), color = StudioGoldBright)
            }
        }
    )
}

@Composable
fun AdjustColorDialog(
    currentEffects: ClipVisualEffects,
    onApply: (brightness: Float, contrast: Float, saturation: Float, warmth: Float, vignette: Float) -> Unit,
    onDismiss: () -> Unit
) {
    var brightness by remember(currentEffects) { mutableFloatStateOf(currentEffects.brightness) }
    var contrast by remember(currentEffects) { mutableFloatStateOf(currentEffects.contrast) }
    var saturation by remember(currentEffects) { mutableFloatStateOf(currentEffects.saturation) }
    var warmth by remember(currentEffects) { mutableFloatStateOf(currentEffects.warmth) }
    var vignette by remember(currentEffects) { mutableFloatStateOf(currentEffects.vignette) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianElevated,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Tune, contentDescription = null, tint = StudioGoldBright)
                Text(stringResource(R.string.adjust_title), color = PureWhite)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AdjustSliderRow("Brightness", brightness, -0.5f..0.5f, StudioGoldBright, StudioGold) { brightness = it }
                AdjustSliderRow("Contrast", contrast, -0.5f..0.5f, StudioBlueBright, StudioRoyalBlue) { contrast = it }
                AdjustSliderRow("Saturation", saturation, -1.0f..1.0f, StudioGoldBright, StudioGold) { saturation = it }
                AdjustSliderRow("Warmth", warmth, -0.5f..0.5f, StudioGoldBright, StudioGold) { warmth = it }
                AdjustSliderRow("Vignette", vignette, 0f..1f, StudioBlueBright, StudioRoyalBlue) { vignette = it }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onApply(brightness, contrast, saturation, warmth, vignette)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = StudioRoyalBlue),
                modifier = Modifier.testTag("apply_adjust_button")
            ) {
                Text(stringResource(R.string.apply), color = PureWhite)
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    onApply(0f, 0f, 0f, 0f, 0f)
                    onDismiss()
                }
            ) {
                Text(stringResource(R.string.reset), color = StudioGoldBright)
            }
        }
    )
}

@Composable
private fun AdjustSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    thumbColor: Color,
    trackColor: Color,
    onChange: (Float) -> Unit
) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = PureWhite)
            Text("${(value * 100).toInt()}", style = MaterialTheme.typography.labelLarge, color = thumbColor)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = thumbColor, activeTrackColor = trackColor)
        )
    }
}

@Composable
fun TrimClipDialog(
    clip: TimelineClipSnapshot,
    onDismiss: () -> Unit,
    onApply: (Long, Long) -> Unit
) {
    val maxMs = (if (clip.trackType == TrackType.IMAGE.name) 30_000L else clip.sourceDurationMs)
        .coerceAtLeast(1000L)
    var range by remember {
        mutableStateOf(
            clip.trimStartMs.toFloat().coerceIn(0f, maxMs.toFloat() - 300f)..
                clip.trimEndMs.toFloat().coerceIn(300f, maxMs.toFloat())
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianElevated,
        title = { Text("${stringResource(R.string.editor_trim)}: ${clip.title}", color = PureWhite) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${stringResource(R.string.trim_start_label)}: ${formatMsShort(range.start.toLong())}", style = MaterialTheme.typography.labelSmall)
                    Text("${stringResource(R.string.trim_end_label)}: ${formatMsShort(range.endInclusive.toLong())}", style = MaterialTheme.typography.labelSmall)
                }
                RangeSlider(
                    value = range,
                    onValueChange = { updated ->
                        if (updated.endInclusive - updated.start >= 300f) range = updated
                    },
                    valueRange = 0f..maxMs.toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = StudioGoldBright,
                        activeTrackColor = StudioRoyalBlue
                    )
                )
                Text(
                    "Clip Duration: ${formatMsShort((range.endInclusive - range.start).toLong())}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = StudioGoldBright
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onApply(range.start.toLong(), range.endInclusive.toLong()) },
                colors = ButtonDefaults.buttonColors(containerColor = StudioRoyalBlue)
            ) {
                Text(stringResource(R.string.apply), color = PureWhite)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}

@Composable
fun SpeedAndVolumeDialog(
    clip: TimelineClipSnapshot,
    onDismiss: () -> Unit,
    onApplySpeed: (Float) -> Unit,
    onApplyVolume: (Float) -> Unit
) {
    var speed by remember { mutableFloatStateOf(clip.speed) }
    var volume by remember { mutableFloatStateOf(if (clip.isMuted) 0f else clip.volume) }
    val supportsSpeed = clip.trackType == TrackType.VIDEO.name || clip.trackType == TrackType.IMAGE.name

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianElevated,
        title = { Text(clip.title, color = PureWhite) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (supportsSpeed) {
                    Text("${stringResource(R.string.editor_speed)}: ${"%.2f".format(speed)}x", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0.5f, 1.0f, 1.5f, 2.0f).forEach { preset ->
                            FilterChip(
                                selected = kotlin.math.abs(speed - preset) < 0.05f,
                                onClick = { speed = preset },
                                label = { Text("${preset}x") },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = StudioRoyalBlue, selectedLabelColor = PureWhite)
                            )
                        }
                    }
                    Slider(
                        value = speed,
                        onValueChange = { speed = it },
                        valueRange = 0.25f..4.0f,
                        colors = SliderDefaults.colors(thumbColor = StudioGoldBright, activeTrackColor = StudioRoyalBlue)
                    )
                }

                if (clip.trackType != TrackType.IMAGE.name && clip.trackType != TrackType.TEXT.name) {
                    Text("${stringResource(R.string.editor_volume)}: ${(volume * 100).toInt()}%", style = MaterialTheme.typography.titleMedium)
                    Slider(
                        value = volume,
                        onValueChange = { volume = it },
                        valueRange = 0f..1.5f,
                        colors = SliderDefaults.colors(thumbColor = TrackAudioEmerald, activeTrackColor = TrackAudioEmerald)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (supportsSpeed) onApplySpeed(speed)
                    if (clip.trackType != TrackType.IMAGE.name && clip.trackType != TrackType.TEXT.name) onApplyVolume(volume)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = StudioRoyalBlue)
            ) {
                Text(stringResource(R.string.apply), color = PureWhite)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}

@Composable
fun AudioLibraryPickerDialog(
    starterTracks: List<BuiltInAudioTrack>,
    onPickDeviceAudio: () -> Unit,
    onSelectStarter: (BuiltInAudioTrack) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var playingId by remember { mutableStateOf<String?>(null) }

    val previewPlayer = remember { ExoPlayer.Builder(context).build() }
    DisposableEffect(Unit) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) playingId = null
            }
        }
        previewPlayer.addListener(listener)
        onDispose {
            previewPlayer.removeListener(listener)
            previewPlayer.release()
        }
    }

    val categories = listOf(
        "All", "Islamic", "Movie", "Vlog", "Technical", "Education", "News",
        "Transitions", "Funny", "Cartoon", "Beats"
    )
    val filteredTracks = remember(starterTracks, searchQuery, selectedCategory) {
        val q = searchQuery.trim().lowercase()
        starterTracks.filter { track ->
            val catOk = selectedCategory == "All" || track.category == selectedCategory
            val qOk = q.isBlank() || track.title.lowercase().contains(q) || track.subtitle.lowercase().contains(q) || track.category.lowercase().contains(q)
            catOk && qOk
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianElevated,
        title = { Text(stringResource(R.string.sfx_library_title), color = PureWhite) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        onDismiss()
                        onPickDeviceAudio()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StudioRoyalBlue),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.AudioFile, contentDescription = null, tint = PureWhite)
                    Spacer(Modifier.width(8.dp))
                    Text("Import Audio / Song (MP3/WAV/M4A)", color = PureWhite)
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.search_sfx_hint), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = StudioGoldBright) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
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
                    modifier = Modifier.fillMaxWidth().testTag("sfx_search_input")
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(categories) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = StudioRoyalBlue,
                                selectedLabelColor = PureWhite,
                                containerColor = ObsidianSurface
                            )
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier.height(230.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filteredTracks, key = { it.id }) { track ->
                        val isPlaying = playingId == track.id
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = ObsidianSurface,
                            border = BorderStroke(1.dp, if (isPlaying) TrackAudioEmerald else ObsidianBorder),
                            modifier = Modifier.fillMaxWidth().testTag("sfx_item_${track.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                IconButton(
                                    onClick = {
                                        if (isPlaying) {
                                            previewPlayer.pause()
                                            playingId = null
                                        } else {
                                            previewPlayer.setMediaItem(MediaItem.fromUri(Uri.parse(track.uriString)))
                                            previewPlayer.prepare()
                                            previewPlayer.play()
                                            playingId = track.id
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                        contentDescription = "Preview ${track.title}",
                                        tint = TrackAudioEmerald
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(track.title, style = MaterialTheme.typography.titleSmall, color = PureWhite, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(track.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                TextButton(
                                    onClick = {
                                        previewPlayer.pause()
                                        onSelectStarter(track)
                                        onDismiss()
                                    }
                                ) {
                                    Text("+ Add", color = StudioGoldBright, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.close), color = StudioGoldBright) } }
    )
}

@Composable
fun TextOverlayEditorDialog(
    initialPayload: TextOverlayPayload?,
    onDismiss: () -> Unit,
    onApply: (TextOverlayPayload) -> Unit
) {
    var text by remember { mutableStateOf(initialPayload?.text ?: "") }
    var fontKey by remember { mutableStateOf(initialPayload?.fontKey ?: "display") }
    var fontLangFilter by remember { mutableStateOf("All") }
    var textColor by remember { mutableStateOf(initialPayload?.textColorArgb ?: 0xFFFFFFFF) }
    var hasBackground by remember { mutableStateOf(initialPayload?.hasBackground ?: true) }
    var isBold by remember { mutableStateOf(initialPayload?.isBold ?: true) }
    var fontSizeSp by remember { mutableFloatStateOf(initialPayload?.fontSizeSp ?: 28f) }
    var posX by remember { mutableFloatStateOf(initialPayload?.posX ?: 0.5f) }
    var posY by remember { mutableFloatStateOf(initialPayload?.posY ?: 0.78f) }
    var rotationDeg by remember { mutableFloatStateOf(initialPayload?.rotationDeg ?: 0f) }
    var animStyle by remember { mutableStateOf(initialPayload?.animationStyle ?: "pop_in") }
    var motionKfEnabled by remember { mutableStateOf(initialPayload?.motionKeyframesEnabled ?: false) }
    var endPosX by remember { mutableFloatStateOf(initialPayload?.endPosX ?: 0.5f) }
    var endPosY by remember { mutableFloatStateOf(initialPayload?.endPosY ?: 0.32f) }
    var endScale by remember { mutableFloatStateOf(initialPayload?.endScale ?: 1.15f) }
    var endRotationDeg by remember { mutableFloatStateOf(initialPayload?.endRotationDeg ?: 0f) }

    val palette = listOf(0xFFFFFFFF, 0xFFD4AF37, 0xFF3B82F6, 0xFF10B981, 0xFF38BDF8, 0xFFF43F5E)
    val fontFilters = listOf("All", "Urdu", "Hindi", "Hinglish", "Normal")
    val visibleFonts = remember(fontLangFilter) {
        if (fontLangFilter == "All") StudioFontCatalog.fonts
        else StudioFontCatalog.fonts.filter { it.category == fontLangFilter }
    }
    val selectedFontOpt = remember(fontKey) { StudioFontCatalog.findByKey(fontKey) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianElevated,
        title = { Text(stringResource(R.string.text_editor_title), color = PureWhite) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    placeholder = { Text(stringResource(R.string.text_content_hint)) },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("text_overlay_input")
                )

                // Live Preview Strip showing typed text in chosen Calligraphy / Nastaleeq / Bold font
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ObsidianSurface,
                    border = BorderStroke(1.dp, StudioGold.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = text.ifBlank { selectedFontOpt.sampleText },
                        fontFamily = selectedFontOpt.fontFamily,
                        fontWeight = if (isBold) FontWeight.Bold else FontWeight.Normal,
                        fontSize = 19.sp,
                        color = Color(textColor),
                        modifier = Modifier.padding(12.dp)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.font_style), style = MaterialTheme.typography.labelLarge, color = StudioGoldBright)
                    FilterChip(
                        selected = isBold,
                        onClick = { isBold = !isBold },
                        label = { Text(if (isBold) "Bold: ON" else "Normal", fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = StudioGoldContainer, selectedLabelColor = StudioGoldBright)
                    )
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(fontFilters) { cat ->
                        FilterChip(
                            selected = fontLangFilter == cat,
                            onClick = { fontLangFilter = cat },
                            label = { Text(cat) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = StudioRoyalBlue, selectedLabelColor = PureWhite)
                        )
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(visibleFonts, key = { it.key }) { opt ->
                        val isSel = fontKey == opt.key
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSel) StudioBlueContainer else ObsidianSurface,
                            border = BorderStroke(if (isSel) 1.5.dp else 1.dp, if (isSel) StudioGold else ObsidianBorder),
                            modifier = Modifier
                                .width(156.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { fontKey = opt.key }
                                .testTag("font_option_${opt.key}")
                        ) {
                            Column(Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = "${opt.category} • ${opt.styleTag}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StudioGoldBright,
                                    maxLines = 1
                                )
                                Text(
                                    text = opt.title,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PureWhite,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = opt.sampleText,
                                    fontFamily = opt.fontFamily,
                                    fontSize = 13.sp,
                                    color = PureWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Text("Text Motion Animation", style = MaterialTheme.typography.labelLarge, color = StudioGoldBright)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(StudioMotionCatalog.textAnimations, key = { it.id }) { opt ->
                        FilterChip(
                            selected = animStyle == opt.id,
                            onClick = { animStyle = opt.id },
                            label = { Text(opt.label) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = StudioRoyalBlue, selectedLabelColor = PureWhite)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Custom Path Motion (Keyframes)", style = MaterialTheme.typography.labelLarge, color = StudioGoldBright)
                        Text("Move & zoom text from Start → End", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = motionKfEnabled, onCheckedChange = { motionKfEnabled = it })
                }

                if (motionKfEnabled) {
                    Text("End X: ${(endPosX * 100).toInt()}% • End Y: ${(endPosY * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = StudioBlueBright)
                    Slider(value = endPosX, onValueChange = { endPosX = it }, valueRange = 0.12f..0.88f)
                    Slider(value = endPosY, onValueChange = { endPosY = it }, valueRange = 0.12f..0.88f)
                    Text("End Scale: ${"%.2f".format(endScale)}x • End Rotate: ${endRotationDeg.toInt()}°", style = MaterialTheme.typography.labelSmall, color = StudioGoldBright)
                    Slider(value = endScale, onValueChange = { endScale = it }, valueRange = 0.5f..1.8f)
                    Slider(value = endRotationDeg, onValueChange = { endRotationDeg = it }, valueRange = -45f..45f)
                }

                Text(stringResource(R.string.text_color), style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    palette.forEach { argb ->
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(argb))
                                .border(if (textColor == argb) 3.dp else 1.dp, PureWhite, CircleShape)
                                .clickable { textColor = argb }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.text_bg), style = MaterialTheme.typography.bodyLarge)
                    Switch(checked = hasBackground, onCheckedChange = { hasBackground = it })
                }

                Text("${stringResource(R.string.text_size)}: ${fontSizeSp.toInt()}sp • Tilt: ${rotationDeg.toInt()}°", style = MaterialTheme.typography.labelLarge)
                Slider(value = fontSizeSp, onValueChange = { fontSizeSp = it }, valueRange = 18f..48f)
                Slider(value = rotationDeg, onValueChange = { rotationDeg = it }, valueRange = -45f..45f)

                Text("Position X: ${(posX * 100).toInt()}% • Y: ${(posY * 100).toInt()}%", style = MaterialTheme.typography.labelLarge)
                Slider(value = posX, onValueChange = { posX = it }, valueRange = 0.12f..0.88f)
                Slider(value = posY, onValueChange = { posY = it }, valueRange = 0.12f..0.88f)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onApply(
                        TextOverlayPayload(
                            text = text,
                            fontKey = fontKey,
                            textColorArgb = textColor,
                            hasBackground = hasBackground,
                            isBold = isBold,
                            fontSizeSp = fontSizeSp,
                            posX = posX,
                            posY = posY,
                            rotationDeg = rotationDeg,
                            animationStyle = animStyle,
                            motionKeyframesEnabled = motionKfEnabled,
                            endPosX = endPosX,
                            endPosY = endPosY,
                            endScale = endScale,
                            endRotationDeg = endRotationDeg
                        )
                    )
                },
                enabled = text.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = StudioRoyalBlue),
                modifier = Modifier.testTag("apply_text_overlay_button")
            ) {
                Text(stringResource(R.string.apply), color = PureWhite)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}

@Composable
fun AspectRatioDialog(
    current: AspectRatioPreset,
    onSelect: (AspectRatioPreset) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianElevated,
        title = { Text(stringResource(R.string.editor_aspect), color = PureWhite) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AspectRatioPreset.entries.forEach { preset ->
                    val selected = preset == current
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = if (selected) StudioBlueContainer else ObsidianSurface,
                        border = BorderStroke(1.dp, if (selected) StudioGold else ObsidianBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSelect(preset)
                                onDismiss()
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(preset.label, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                            Text("${preset.baseWidth}×${preset.baseHeight}", style = MaterialTheme.typography.labelSmall, color = StudioGoldBright)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.close), color = StudioGoldBright) } }
    )
}

@Composable
fun ExportMp4Dialog(
    defaultResolution: ExportResolution,
    defaultFps: Int,
    exportState: ExportUiState,
    onStartExport: (ExportResolution, Int, String, ExportQuality) -> Unit,
    onCancelExport: () -> Unit,
    onResetAndClose: () -> Unit
) {
    val context = LocalContext.current
    var resolution by remember { mutableStateOf(defaultResolution) }
    var fps by remember { mutableIntStateOf(defaultFps) }
    var codec by remember { mutableStateOf("H.264") }
    var quality by remember { mutableStateOf(ExportQuality.HIGH) }

    AlertDialog(
        onDismissRequest = {
            if (exportState !is ExportUiState.Exporting) onResetAndClose()
        },
        containerColor = ObsidianElevated,
        title = { Text(stringResource(R.string.export_sheet_title), color = PureWhite) },
        text = {
            when (exportState) {
                is ExportUiState.Idle, is ExportUiState.Failed -> {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (exportState is ExportUiState.Failed) {
                            Text(exportState.message, color = ErrorRose, style = MaterialTheme.typography.bodyMedium)
                        }
                        Text(stringResource(R.string.export_resolution), style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ExportResolution.entries.forEach { res ->
                                FilterChip(
                                    selected = resolution == res,
                                    onClick = { resolution = res },
                                    label = { Text(res.label) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = StudioRoyalBlue, selectedLabelColor = PureWhite)
                                )
                            }
                        }

                        Text(stringResource(R.string.export_fps), style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(24, 30, 60).forEach { f ->
                                FilterChip(
                                    selected = fps == f,
                                    onClick = { fps = f },
                                    label = { Text("$f") },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = StudioRoyalBlue, selectedLabelColor = PureWhite)
                                )
                            }
                        }

                        Text(stringResource(R.string.export_codec), style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("H.264", "H.265").forEach { c ->
                                FilterChip(
                                    selected = codec == c,
                                    onClick = { codec = c },
                                    label = { Text(c) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = StudioRoyalBlue, selectedLabelColor = PureWhite)
                                )
                            }
                        }

                        Text(stringResource(R.string.export_quality), style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ExportQuality.entries.forEach { q ->
                                FilterChip(
                                    selected = quality == q,
                                    onClick = { quality = q },
                                    label = { Text(q.label) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = StudioRoyalBlue, selectedLabelColor = PureWhite)
                                )
                            }
                        }
                        Text(
                            "✓ ${stringResource(R.string.no_watermark_badge)} • Offline Media3 Hardware Export",
                            style = MaterialTheme.typography.labelMedium,
                            color = SuccessEmerald
                        )
                    }
                }
                is ExportUiState.Exporting -> {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "${exportState.progressPercent}%",
                            style = MaterialTheme.typography.displaySmall,
                            color = StudioGoldBright
                        )
                        LinearProgressIndicator(
                            progress = { exportState.progressPercent / 100f },
                            color = StudioGold,
                            trackColor = StudioBlueContainer,
                            modifier = Modifier.fillMaxWidth().height(8.dp)
                        )
                        Text("Rendering MP4 via Media3 Transformer…", style = MaterialTheme.typography.bodyMedium)
                    }
                }
                is ExportUiState.Completed -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = SuccessEmerald)
                            Text(stringResource(R.string.export_complete), style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            "Size: ${"%.2f".format(exportState.fileSizeBytes / (1024f * 1024f))} MB",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { openVideoUri(context, exportState.outputUri) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.open_video))
                            }
                            Button(
                                onClick = { shareVideoUri(context, exportState.outputUri) },
                                colors = ButtonDefaults.buttonColors(containerColor = StudioRoyalBlue),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Share, contentDescription = null, tint = PureWhite)
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.share_video), color = PureWhite)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            when (exportState) {
                is ExportUiState.Idle, is ExportUiState.Failed -> {
                    Button(
                        onClick = { onStartExport(resolution, fps, codec, quality) },
                        colors = ButtonDefaults.buttonColors(containerColor = StudioRoyalBlue),
                        modifier = Modifier.testTag("start_export_confirm_button")
                    ) {
                        Text(stringResource(R.string.start_export), color = PureWhite)
                    }
                }
                is ExportUiState.Exporting -> {
                    TextButton(onClick = onCancelExport) {
                        Text(stringResource(R.string.cancel_export), color = StudioGoldBright)
                    }
                }
                is ExportUiState.Completed -> {
                    TextButton(onClick = onResetAndClose) {
                        Text(stringResource(R.string.close), color = StudioGoldBright)
                    }
                }
            }
        },
        dismissButton = {
            if (exportState is ExportUiState.Idle || exportState is ExportUiState.Failed) {
                TextButton(onClick = onResetAndClose) { Text(stringResource(R.string.cancel)) }
            }
        }
    )
}

private fun shareVideoUri(context: android.content.Context, uri: Uri) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "video/mp4"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Share HK Motion Studio Video"))
}

private fun openVideoUri(context: android.content.Context, uri: Uri) {
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, "video/mp4")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    runCatching { context.startActivity(intent) }
}
