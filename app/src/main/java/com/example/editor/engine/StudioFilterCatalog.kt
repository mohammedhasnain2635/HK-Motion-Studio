package com.example.editor.engine

import androidx.compose.ui.graphics.Color
import com.example.data.local.ClipVisualEffects

enum class FilterCategory(val label: String) {
    ALL("All"),
    FACE("Face Beauty"),
    BLUR("BG Blur"),
    CINEMA("Cinema LUT"),
    RETRO("Retro & FX")
}

data class StudioFilterPreset(
    val id: String,
    val name: String,
    val subtitle: String,
    val category: FilterCategory,
    val badgeColor: Color,
    val keywords: List<String>,
    // Preset adjustment defaults when tapped
    val hueDeg: Float = 0f,
    val saturationAdjust: Float = 0f, // -100..100 for Media3 HslAdjustment
    val lightnessAdjust: Float = 0f,  // -100..100
    val redScale: Float = 1f,
    val greenScale: Float = 1f,
    val blueScale: Float = 1f,
    val contrastDelta: Float = 0f,    // -1..1
    val brightnessDelta: Float = 0f,  // -1..1
    val isGrayscale: Boolean = false,
    val vignette: Float = 0f,
    val glitchStrength: Float = 0f,
    val defaultFaceSmooth: Float = 0f,
    val defaultFaceBrighten: Float = 0f,
    val defaultFaceRosy: Float = 0f,
    val defaultFaceClarity: Float = 0f,
    val defaultBlurMode: String = "none",
    val defaultBlurIntensity: Float = 0f
)

object StudioFilterCatalog {
    val presets: List<StudioFilterPreset> = listOf(
        StudioFilterPreset(
            id = "none",
            name = "Original",
            subtitle = "No color filter",
            category = FilterCategory.ALL,
            badgeColor = Color(0xFF64748B),
            keywords = listOf("none", "original", "reset", "normal", "clear")
        ),
        // Face Beauty / Retouch Presets ("Chehara Editing")
        StudioFilterPreset(
            id = "face_natural_glow",
            name = "Natural Face Glow",
            subtitle = "Soft skin smooth + clean brighten",
            category = FilterCategory.FACE,
            badgeColor = Color(0xFFFDE68A),
            keywords = listOf("face", "chehara", "beauty", "retouch", "smooth", "skin", "glow", "portrait", "fair"),
            defaultFaceSmooth = 0.52f,
            defaultFaceBrighten = 0.32f,
            defaultFaceRosy = 0.24f,
            defaultFaceClarity = 0.28f
        ),
        StudioFilterPreset(
            id = "face_porcelain",
            name = "Porcelain Beauty",
            subtitle = "High skin smooth + bright eyes",
            category = FilterCategory.FACE,
            badgeColor = Color(0xFFFBCFE8),
            keywords = listOf("face", "chehara", "porcelain", "beauty", "smooth", "soft", "makeup", "skin"),
            saturationAdjust = -6f,
            defaultFaceSmooth = 0.78f,
            defaultFaceBrighten = 0.45f,
            defaultFaceRosy = 0.34f,
            defaultFaceClarity = 0.38f
        ),
        StudioFilterPreset(
            id = "face_desi_gold",
            name = "Desi Golden Portrait",
            subtitle = "Warm skin radiance + crisp contrast",
            category = FilterCategory.FACE,
            badgeColor = Color(0xFFD4AF37),
            keywords = listOf("face", "chehara", "desi", "indian", "golden", "portrait", "wedding", "glow", "haldi"),
            redScale = 1.07f,
            blueScale = 0.94f,
            contrastDelta = 0.08f,
            defaultFaceSmooth = 0.46f,
            defaultFaceBrighten = 0.30f,
            defaultFaceRosy = 0.36f,
            defaultFaceClarity = 0.35f
        ),
        StudioFilterPreset(
            id = "face_studio_sharp",
            name = "Studio Crisp Face",
            subtitle = "Balanced retouch + sharp jawline/eyes",
            category = FilterCategory.FACE,
            badgeColor = Color(0xFF60A5FA),
            keywords = listOf("face", "chehara", "crisp", "sharp", "clarity", "studio", "selfie", "reel"),
            contrastDelta = 0.12f,
            defaultFaceSmooth = 0.40f,
            defaultFaceBrighten = 0.24f,
            defaultFaceRosy = 0.15f,
            defaultFaceClarity = 0.62f
        ),
        // Background Blur Presets
        StudioFilterPreset(
            id = "blur_dslr_bokeh",
            name = "DSLR Portrait Bokeh",
            subtitle = "Subject crisp + blurred background",
            category = FilterCategory.BLUR,
            badgeColor = Color(0xFF3B82F6),
            keywords = listOf("blur", "balur", "bokeh", "dslr", "portrait", "background", "bg", "focus", "depth"),
            defaultBlurMode = "portrait_bokeh",
            defaultBlurIntensity = 0.72f
        ),
        StudioFilterPreset(
            id = "blur_reels_backdrop",
            name = "Reels Canvas Blur",
            subtitle = "Blurred video backdrop behind frame",
            category = FilterCategory.BLUR,
            badgeColor = Color(0xFF2563EB),
            keywords = listOf("blur", "balur", "backdrop", "reels", "canvas", "background", "shorts", "capcut"),
            defaultBlurMode = "reels_backdrop",
            defaultBlurIntensity = 0.68f
        ),
        StudioFilterPreset(
            id = "blur_dream_soft",
            name = "Dreamy Soft Blur",
            subtitle = "Smooth full gaussian blur",
            category = FilterCategory.BLUR,
            badgeColor = Color(0xFF93C5FD),
            keywords = listOf("blur", "balur", "gaussian", "dream", "soft", "intro", "background"),
            defaultBlurMode = "gaussian_soft",
            defaultBlurIntensity = 0.58f
        ),
        // Cinema LUT Presets (Royal Blue, Gold, Black & Cinema)
        StudioFilterPreset(
            id = "royal_blue_gold",
            name = "HK Royal Blue & Gold",
            subtitle = "Signature sapphire shadows + warm gold",
            category = FilterCategory.CINEMA,
            badgeColor = Color(0xFFD4AF37),
            keywords = listOf("royal", "blue", "gold", "hk", "signature", "luxury", "cinema", "lut"),
            redScale = 1.08f,
            greenScale = 1.02f,
            blueScale = 1.12f,
            contrastDelta = 0.18f,
            saturationAdjust = 16f,
            vignette = 0.34f
        ),
        StudioFilterPreset(
            id = "sapphire_night",
            name = "Midnight Sapphire",
            subtitle = "Cool electric blue night cinema",
            category = FilterCategory.CINEMA,
            badgeColor = Color(0xFF1D4ED8),
            keywords = listOf("blue", "sapphire", "night", "cool", "dark", "moody", "cinema"),
            hueDeg = -10f,
            redScale = 0.88f,
            greenScale = 0.98f,
            blueScale = 1.18f,
            contrastDelta = 0.16f,
            vignette = 0.42f
        ),
        StudioFilterPreset(
            id = "teal_orange",
            name = "Teal & Orange Blockbuster",
            subtitle = "Hollywood crisp skin + teal shadows",
            category = FilterCategory.CINEMA,
            badgeColor = Color(0xFFF59E0B),
            keywords = listOf("teal", "orange", "cinema", "hollywood", "bollywood", "lut", "blockbuster"),
            redScale = 1.14f,
            greenScale = 1.0f,
            blueScale = 1.08f,
            contrastDelta = 0.22f,
            saturationAdjust = 20f,
            vignette = 0.28f
        ),
        StudioFilterPreset(
            id = "golden_hour",
            name = "Golden Hour Warmth",
            subtitle = "Sunlit amber glow & soft highlights",
            category = FilterCategory.CINEMA,
            badgeColor = Color(0xFFFBBF24),
            keywords = listOf("gold", "golden", "warm", "sunset", "sun", "amber", "vlog"),
            redScale = 1.16f,
            greenScale = 1.05f,
            blueScale = 0.84f,
            brightnessDelta = 0.06f,
            saturationAdjust = 18f
        ),
        StudioFilterPreset(
            id = "mumbai_noir",
            name = "Obsidian Noir B&W",
            subtitle = "High-contrast silver monochrome",
            category = FilterCategory.CINEMA,
            badgeColor = Color(0xFFE2E8F0),
            keywords = listOf("black", "white", "noir", "bw", "monochrome", "classic", "sad", "cinema"),
            isGrayscale = true,
            contrastDelta = 0.28f,
            vignette = 0.48f
        ),
        StudioFilterPreset(
            id = "vivid_pop",
            name = "Vivid Creator Pop",
            subtitle = "Punchy Reels colors & crisp light",
            category = FilterCategory.CINEMA,
            badgeColor = Color(0xFF38BDF8),
            keywords = listOf("vivid", "pop", "bright", "colorful", "reels", "shorts", "vibrant"),
            saturationAdjust = 34f,
            contrastDelta = 0.14f,
            brightnessDelta = 0.04f
        ),
        // Retro & FX Presets
        StudioFilterPreset(
            id = "glitch_rgb",
            name = "RGB Chromatic Glitch",
            subtitle = "Live animated RGB edge split FX",
            category = FilterCategory.RETRO,
            badgeColor = Color(0xFF818CF8),
            keywords = listOf("glitch", "rgb", "chromatic", "effect", "transition", "cyber", "fx", "tiktok", "reel"),
            contrastDelta = 0.16f,
            saturationAdjust = 22f,
            glitchStrength = 1.0f
        ),
        StudioFilterPreset(
            id = "vintage_film",
            name = "90s Vintage Film",
            subtitle = "Muted matte blacks + nostalgic grain tint",
            category = FilterCategory.RETRO,
            badgeColor = Color(0xFFD97706),
            keywords = listOf("vintage", "retro", "film", "90s", "old", "nostalgia", "matte", "warm"),
            redScale = 1.10f,
            greenScale = 1.02f,
            blueScale = 0.86f,
            saturationAdjust = -18f,
            contrastDelta = -0.06f,
            vignette = 0.36f
        ),
        StudioFilterPreset(
            id = "cyber_neon",
            name = "Cyber Electric Blue",
            subtitle = "High saturation neon club glow",
            category = FilterCategory.RETRO,
            badgeColor = Color(0xFF22D3EE),
            keywords = listOf("cyber", "neon", "blue", "purple", "music", "dance", "beat", "fx"),
            hueDeg = -18f,
            redScale = 0.92f,
            greenScale = 1.04f,
            blueScale = 1.24f,
            saturationAdjust = 38f,
            contrastDelta = 0.24f,
            vignette = 0.32f
        ),
        StudioFilterPreset(
            id = "crisp_fade",
            name = "Clean White Matte",
            subtitle = "Airy white aesthetic for vlogs",
            category = FilterCategory.RETRO,
            badgeColor = Color(0xFFF8FAFC),
            keywords = listOf("white", "matte", "clean", "aesthetic", "minimal", "vlog", "soft"),
            brightnessDelta = 0.09f,
            contrastDelta = -0.10f,
            saturationAdjust = -12f
        ),
        // Category-Curated Studio LUTs (Islamic, News, Tech, Education, Cartoon)
        StudioFilterPreset(
            id = "islamic_emerald_gold",
            name = "Madina Emerald & Gold",
            subtitle = "Serene emerald balance + warm gold light",
            category = FilterCategory.CINEMA,
            badgeColor = Color(0xFF10B981),
            keywords = listOf("islamic", "naat", "bayan", "ramadan", "jummah", "quran", "emerald", "gold", "urdu"),
            redScale = 1.05f,
            greenScale = 1.12f,
            blueScale = 0.94f,
            contrastDelta = 0.10f,
            brightnessDelta = 0.03f,
            saturationAdjust = 10f,
            vignette = 0.24f
        ),
        StudioFilterPreset(
            id = "news_broadcast_crisp",
            name = "News Studio Broadcast",
            subtitle = "High-clarity anchor white & sharp contrast",
            category = FilterCategory.CINEMA,
            badgeColor = Color(0xFFEF4444),
            keywords = listOf("news", "breaking", "live", "broadcast", "reporter", "anchor", "studio", "bulletin"),
            redScale = 1.03f,
            greenScale = 1.02f,
            blueScale = 1.04f,
            contrastDelta = 0.16f,
            brightnessDelta = 0.04f,
            saturationAdjust = 8f
        ),
        StudioFilterPreset(
            id = "tech_cyber_grid",
            name = "Tech Spec Electric",
            subtitle = "Crisp cool slate tones for gadgets & code",
            category = FilterCategory.RETRO,
            badgeColor = Color(0xFF38BDF8),
            keywords = listOf("tech", "technical", "gadget", "unboxing", "coding", "review", "cyber", "tutorial"),
            redScale = 0.94f,
            greenScale = 1.02f,
            blueScale = 1.16f,
            contrastDelta = 0.18f,
            saturationAdjust = 14f
        ),
        StudioFilterPreset(
            id = "edu_clean_desk",
            name = "Smart Class Clarity",
            subtitle = "Bright natural contrast for lectures",
            category = FilterCategory.CINEMA,
            badgeColor = Color(0xFF60A5FA),
            keywords = listOf("education", "study", "class", "coaching", "teacher", "lecture", "lesson", "clean"),
            redScale = 1.02f,
            greenScale = 1.03f,
            blueScale = 1.02f,
            brightnessDelta = 0.06f,
            contrastDelta = 0.10f,
            saturationAdjust = 4f
        ),
        StudioFilterPreset(
            id = "toon_vibrant_pop",
            name = "Animation & Toon Boost",
            subtitle = "Rich vibrant saturation for film & cartoons",
            category = FilterCategory.RETRO,
            badgeColor = Color(0xFFF97316),
            keywords = listOf("film", "animation", "cartoon", "anime", "comic", "entertainment", "vibrant", "color"),
            contrastDelta = 0.18f,
            saturationAdjust = 44f,
            brightnessDelta = 0.05f
        )
    )

    fun findById(id: String): StudioFilterPreset =
        presets.firstOrNull { it.id == id } ?: presets.first()

    fun search(query: String, category: FilterCategory): List<StudioFilterPreset> {
        val clean = query.trim().lowercase()
        return presets.filter { preset ->
            val catMatch = category == FilterCategory.ALL || preset.category == category
            val queryMatch = clean.isBlank() ||
                preset.name.lowercase().contains(clean) ||
                preset.subtitle.lowercase().contains(clean) ||
                preset.keywords.any { it.contains(clean) }
            catMatch && queryMatch
        }
    }

    fun applyPresetToEffects(current: ClipVisualEffects, preset: StudioFilterPreset): ClipVisualEffects {
        if (preset.id == "none") {
            return current.copy(filterId = "none", filterIntensity = 1.0f, vignette = 0f)
        }
        return when (preset.category) {
            FilterCategory.FACE -> current.copy(
                filterId = preset.id,
                filterIntensity = 1.0f,
                faceSmooth = preset.defaultFaceSmooth,
                faceBrighten = preset.defaultFaceBrighten,
                faceRosy = preset.defaultFaceRosy,
                faceClarity = preset.defaultFaceClarity
            )
            FilterCategory.BLUR -> current.copy(
                filterId = preset.id,
                filterIntensity = 1.0f,
                blurMode = preset.defaultBlurMode,
                blurIntensity = preset.defaultBlurIntensity
            )
            else -> current.copy(
                filterId = preset.id,
                filterIntensity = 1.0f,
                vignette = preset.vignette
            )
        }
    }
}
