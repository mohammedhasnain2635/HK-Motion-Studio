package com.example.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.squareup.moshi.JsonClass
import java.util.UUID

enum class TrackType {
    VIDEO,
    IMAGE,
    AUDIO,
    TEXT,
    OVERLAY,
    PIP_VIDEO
}

enum class AspectRatioPreset(
    val label: String,
    val ratio: Float,
    val baseWidth: Int,
    val baseHeight: Int
) {
    PORTRAIT_9_16("9:16", 9f / 16f, 1080, 1920),
    LANDSCAPE_16_9("16:9", 16f / 9f, 1920, 1080),
    SQUARE_1_1("1:1", 1f, 1080, 1080),
    SOCIAL_4_5("4:5", 4f / 5f, 1080, 1350);

    companion object {
        fun fromLabel(label: String): AspectRatioPreset =
            entries.firstOrNull { it.label == label } ?: PORTRAIT_9_16
    }
}

enum class ExportResolution(val label: String, val shortSide: Int) {
    HD_720("720p", 720),
    FHD_1080("1080p", 1080),
    UHD_4K("4K", 2160);

    companion object {
        fun fromLabel(label: String): ExportResolution =
            entries.firstOrNull { it.label == label } ?: FHD_1080
    }
}

enum class ExportQuality(val label: String, val bitrateBps: Int) {
    STANDARD("Standard", 6_000_000),
    HIGH("High", 12_000_000),
    ULTRA("Ultra", 24_000_000)
}

@JsonClass(generateAdapter = true)
data class TextOverlayPayload(
    val text: String = "",
    val fontKey: String = "display", // display, sans, mono, hindi, hindi_kalam, hindi_rozha, hindi_teko, hindi_yatra, urdu, urdu_nastaliq, urdu_ruqaa, urdu_amiri, en_montserrat, en_pacifico
    val textColorArgb: Long = 0xFFF8FAFC,
    val bgColorArgb: Long = 0xAA09090C,
    val strokeColorArgb: Long = 0xFF000000,
    val fontSizeSp: Float = 28f,
    val posX: Float = 0.5f, // 0f..1f normalized start X
    val posY: Float = 0.78f, // 0f..1f normalized start Y
    val hasBackground: Boolean = true,
    val isBold: Boolean = true,
    val rotationDeg: Float = 0f,
    val animationStyle: String = "pop_in", // none, fade_in, slide_up, slide_left, pop_in, typewriter, neon_pulse, float_wave, zoom_cinema, bounce_loop
    val motionKeyframesEnabled: Boolean = false,
    val endPosX: Float = 0.5f,
    val endPosY: Float = 0.78f,
    val endScale: Float = 1.0f,
    val endRotationDeg: Float = 0f,
    val endOpacity: Float = 1.0f
)

@JsonClass(generateAdapter = true)
data class OverlayLayerPayload(
    val kind: String = "sticker", // photo, pip_video, sticker, cinema_badge
    val stickerId: String = "rec_hud",
    val posX: Float = 0.5f,          // 0f..1f start X
    val posY: Float = 0.5f,          // 0f..1f start Y
    val scale: Float = 0.42f,        // 0.1f..1.6f
    val rotationDeg: Float = 0f,     // -180..180
    val opacity: Float = 1.0f,       // 0f..1f
    val animationStyle: String = "pop_in", // none, pop_in, slide_up, slide_left, zoom_pulse, float_bob, spin_slow, ken_burns
    val chromaKeyColor: String = "none",   // none, green, blue
    val chromaSimilarity: Float = 0.34f,
    val keyframesEnabled: Boolean = false,
    val endPosX: Float = 0.5f,
    val endPosY: Float = 0.5f,
    val endScale: Float = 0.42f,
    val endRotationDeg: Float = 0f,
    val endOpacity: Float = 1.0f
)

@JsonClass(generateAdapter = true)
data class ClipVisualEffects(
    val filterId: String = "none",
    val filterIntensity: Float = 1.0f,
    val faceSmooth: Float = 0f,
    val faceBrighten: Float = 0f,
    val faceRosy: Float = 0f,
    val faceClarity: Float = 0f,
    val blurMode: String = "none", // none, portrait_bokeh, reels_backdrop, gaussian_soft
    val blurIntensity: Float = 0f,
    val blurFocusRadius: Float = 0.44f,
    val brightness: Float = 0f, // -0.5f..0.5f
    val contrast: Float = 0f,   // -0.5f..0.5f
    val saturation: Float = 0f, // -1.0f..1.0f
    val warmth: Float = 0f,     // -0.5f..0.5f
    val vignette: Float = 0f,   // 0f..1.0f
    val transitionIn: String = "none", // none, fade_black, zoom_in, slide_left, glitch_cut, flash_white
    val transitionDurationMs: Long = 600L,
    val motionPreset: String = "none", // none, ken_burns_in, ken_burns_out, cinematic_pan, pulse_beat, shake_impact
    val cinemaLetterbox: Boolean = false
) {
    val hasAnyEffect: Boolean
        get() = filterId != "none" ||
            faceSmooth > 0.01f || faceBrighten > 0.01f || faceRosy > 0.01f || faceClarity > 0.01f ||
            (blurMode != "none" && blurIntensity > 0.01f) ||
            kotlin.math.abs(brightness) > 0.01f || kotlin.math.abs(contrast) > 0.01f ||
            kotlin.math.abs(saturation) > 0.01f || kotlin.math.abs(warmth) > 0.01f || vignette > 0.01f ||
            transitionIn != "none" || motionPreset != "none" || cinemaLetterbox
}

@JsonClass(generateAdapter = true)
data class TimelineClipSnapshot(
    val id: String = UUID.randomUUID().toString(),
    val trackType: String = TrackType.VIDEO.name,
    val orderIndex: Int = 0,
    val sourceUri: String = "",
    val title: String = "Clip",
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = 5000L,
    val sourceDurationMs: Long = 5000L,
    val timelineStartMs: Long = 0L,
    val speed: Float = 1.0f,
    val volume: Float = 1.0f,
    val isMuted: Boolean = false,
    val rotationDegrees: Int = 0,
    val textPayload: TextOverlayPayload? = null,
    val overlayPayload: OverlayLayerPayload? = null,
    val waveformPeaks: List<Float> = emptyList(),
    val visualEffects: ClipVisualEffects = ClipVisualEffects()
) {
    val effectiveDurationMs: Long
        get() = ((trimEndMs - trimStartMs).coerceAtLeast(250L) / speed.coerceIn(0.25f, 4.0f)).toLong()
}

@JsonClass(generateAdapter = true)
data class TimelineSnapshot(
    val aspectRatio: String = AspectRatioPreset.PORTRAIT_9_16.label,
    val clips: List<TimelineClipSnapshot> = emptyList()
)

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val ownerUid: String? = null,
    val title: String,
    val aspectRatio: String = AspectRatioPreset.PORTRAIT_9_16.label,
    val targetResolution: String = ExportResolution.FHD_1080.label,
    val targetFps: Int = 30,
    val exportCodec: String = "H.264",
    val durationMs: Long = 0L,
    val thumbnailUri: String? = null,
    val lastModifiedMs: Long = System.currentTimeMillis(),
    val isBackedUp: Boolean = false
)

@Entity(
    tableName = "track_clips",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("projectId")]
)
data class TrackClipEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val projectId: String,
    val trackType: String,
    val orderIndex: Int,
    val sourceUri: String,
    val title: String,
    val trimStartMs: Long,
    val trimEndMs: Long,
    val sourceDurationMs: Long,
    val timelineStartMs: Long,
    val speed: Float = 1.0f,
    val volume: Float = 1.0f,
    val isMuted: Boolean = false,
    val rotationDegrees: Int = 0,
    val textPayloadJson: String? = null,
    val overlayJson: String? = null,
    val waveformJson: String? = null,
    val effectsJson: String? = null
)

data class ProjectWithClips(
    @Embedded val project: ProjectEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "projectId"
    )
    val clips: List<TrackClipEntity>
)
