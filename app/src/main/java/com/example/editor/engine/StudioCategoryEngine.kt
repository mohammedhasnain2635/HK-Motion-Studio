package com.example.editor.engine

import androidx.compose.ui.graphics.Color
import com.example.data.local.AspectRatioPreset
import com.example.data.local.ClipVisualEffects
import com.example.data.local.OverlayLayerPayload
import com.example.data.local.TextOverlayPayload
import com.example.data.local.TimelineClipSnapshot
import com.example.data.local.TrackType

enum class VideoEditCategory(
    val id: String,
    val title: String,
    val hindiLabel: String,
    val tagline: String,
    val accentColor: Color,
    val secondaryColor: Color,
    val defaultAspectRatio: AspectRatioPreset,
    val defaultFilterId: String,
    val defaultTransitionIn: String,
    val defaultMotionPreset: String,
    val cinemaLetterbox: Boolean,
    val defaultFaceSmooth: Float,
    val defaultFaceBrighten: Float,
    val defaultBlurMode: String,
    val defaultBlurIntensity: Float,
    val defaultFontKey: String,
    val defaultTitleText: String,
    val defaultTitleColorArgb: Long,
    val defaultTitleAnimation: String,
    val defaultStickerId: String,
    val defaultAudioId: String,
    val aiMoodHint: String
) {
    ISLAMIC(
        id = "islamic",
        title = "Islamic",
        hindiLabel = "इस्लामिक / اردو",
        tagline = "Naat, Bayan, Quran Reels & Calligraphy",
        accentColor = Color(0xFF10B981),
        secondaryColor = Color(0xFFD4AF37),
        defaultAspectRatio = AspectRatioPreset.PORTRAIT_9_16,
        defaultFilterId = "islamic_emerald_gold",
        defaultTransitionIn = "fade_black",
        defaultMotionPreset = "ken_burns_in",
        cinemaLetterbox = false,
        defaultFaceSmooth = 0.28f,
        defaultFaceBrighten = 0.18f,
        defaultBlurMode = "portrait_bokeh",
        defaultBlurIntensity = 0.42f,
        defaultFontKey = "urdu_nastaliq",
        defaultTitleText = "بِسْمِ اللّٰهِ الرَّحْمٰنِ الرَّحِيم",
        defaultTitleColorArgb = 0xFFFDE68A,
        defaultTitleAnimation = "fade_in",
        defaultStickerId = "islamic_crescent",
        defaultAudioId = "sfx_islamic_oud_drone",
        aiMoodHint = "Peaceful Islamic Bayan / Naat with emerald gold glow and Urdu calligraphy"
    ),
    MOVIE(
        id = "movie",
        title = "Movie",
        hindiLabel = "मूवी / Cinema",
        tagline = "2.39:1 Film Trailers, LUTs & Drama",
        accentColor = Color(0xFFD4AF37),
        secondaryColor = Color(0xFF1D4ED8),
        defaultAspectRatio = AspectRatioPreset.LANDSCAPE_16_9,
        defaultFilterId = "teal_orange",
        defaultTransitionIn = "fade_black",
        defaultMotionPreset = "ken_burns_in",
        cinemaLetterbox = true,
        defaultFaceSmooth = 0.25f,
        defaultFaceBrighten = 0.15f,
        defaultBlurMode = "none",
        defaultBlurIntensity = 0f,
        defaultFontKey = "montserrat",
        defaultTitleText = "A CINEMA PRODUCTION",
        defaultTitleColorArgb = 0xFFFFFFFF,
        defaultTitleAnimation = "zoom_cinema",
        defaultStickerId = "movie_director_slate",
        defaultAudioId = "sfx_movie_epic_boom",
        aiMoodHint = "Blockbuster dramatic movie trailer with 2.39:1 bars and teal-orange LUT"
    ),
    VLOG(
        id = "vlog",
        title = "Vlog",
        hindiLabel = "व्लॉग / Lifestyle",
        tagline = "Daily Travel, Lifestyle & Face Beauty",
        accentColor = Color(0xFFF59E0B),
        secondaryColor = Color(0xFF38BDF8),
        defaultAspectRatio = AspectRatioPreset.PORTRAIT_9_16,
        defaultFilterId = "golden_hour",
        defaultTransitionIn = "zoom_in",
        defaultMotionPreset = "cinematic_pan",
        cinemaLetterbox = false,
        defaultFaceSmooth = 0.48f,
        defaultFaceBrighten = 0.28f,
        defaultBlurMode = "portrait_bokeh",
        defaultBlurIntensity = 0.35f,
        defaultFontKey = "en_pacifico",
        defaultTitleText = "Daily Vlog • India",
        defaultTitleColorArgb = 0xFFFDE68A,
        defaultTitleAnimation = "pop_in",
        defaultStickerId = "vlog_pin_tag",
        defaultAudioId = "hk_delhi_lofi",
        aiMoodHint = "Warm sunlit daily travel vlog with smooth skin glow and snappy pan"
    ),
    TECHNICAL(
        id = "technical",
        title = "Technical",
        hindiLabel = "टेक्निकल / Tech",
        tagline = "Gadget Reviews, Coding & HUD Specs",
        accentColor = Color(0xFF38BDF8),
        secondaryColor = Color(0xFF2563EB),
        defaultAspectRatio = AspectRatioPreset.LANDSCAPE_16_9,
        defaultFilterId = "tech_cyber_grid",
        defaultTransitionIn = "glitch_cut",
        defaultMotionPreset = "none",
        cinemaLetterbox = false,
        defaultFaceSmooth = 0.20f,
        defaultFaceBrighten = 0.14f,
        defaultBlurMode = "none",
        defaultBlurIntensity = 0f,
        defaultFontKey = "jetbrains_mono",
        defaultTitleText = "TECH SPEC // PRO REVIEW",
        defaultTitleColorArgb = 0xFF38BDF8,
        defaultTitleAnimation = "typewriter",
        defaultStickerId = "tech_circuit_hud",
        defaultAudioId = "sfx_tech_cyber_click",
        aiMoodHint = "Sharp futuristic gadget review with cyber glitch transitions and monospace HUD"
    ),
    EDUCATION(
        id = "education",
        title = "Education",
        hindiLabel = "एजुकेशन / Study",
        tagline = "Courses, Coaching & Smart Lessons",
        accentColor = Color(0xFF60A5FA),
        secondaryColor = Color(0xFF10B981),
        defaultAspectRatio = AspectRatioPreset.LANDSCAPE_16_9,
        defaultFilterId = "edu_clean_desk",
        defaultTransitionIn = "slide_left",
        defaultMotionPreset = "none",
        cinemaLetterbox = false,
        defaultFaceSmooth = 0.32f,
        defaultFaceBrighten = 0.22f,
        defaultBlurMode = "none",
        defaultBlurIntensity = 0f,
        defaultFontKey = "hindi_teko",
        defaultTitleText = "Chapter 01 • Key Concept",
        defaultTitleColorArgb = 0xFFFFFFFF,
        defaultTitleAnimation = "slide_up",
        defaultStickerId = "edu_formula_board",
        defaultAudioId = "sfx_edu_study_acoustic",
        aiMoodHint = "Clean high-clarity educational class explainer with structured chapter titles"
    ),
    FILM_ANIMATION(
        id = "film_animation",
        title = "Film & Animation",
        hindiLabel = "फ़िल्म & एनीमेशन",
        tagline = "Cartoon Skits, FX Bursts & Motion",
        accentColor = Color(0xFFF97316),
        secondaryColor = Color(0xFFA855F7),
        defaultAspectRatio = AspectRatioPreset.LANDSCAPE_16_9,
        defaultFilterId = "toon_vibrant_pop",
        defaultTransitionIn = "flash_white",
        defaultMotionPreset = "pulse_beat",
        cinemaLetterbox = false,
        defaultFaceSmooth = 0.15f,
        defaultFaceBrighten = 0.20f,
        defaultBlurMode = "none",
        defaultBlurIntensity = 0f,
        defaultFontKey = "hindi_yatra",
        defaultTitleText = "ANIMATED ACTION!",
        defaultTitleColorArgb = 0xFFFACC15,
        defaultTitleAnimation = "bounce_loop",
        defaultStickerId = "comic_pow_burst",
        defaultAudioId = "sfx_toon_magic",
        aiMoodHint = "Vibrant cartoon & animation showcase with energetic bounce titles and sparkle FX"
    ),
    ENTERTAINMENT(
        id = "entertainment",
        title = "Entertainment",
        hindiLabel = "एंटरटेनमेंट / Comedy",
        tagline = "Comedy, Memes, Dance & Viral Reels",
        accentColor = Color(0xFFEC4899),
        secondaryColor = Color(0xFFFBBF24),
        defaultAspectRatio = AspectRatioPreset.PORTRAIT_9_16,
        defaultFilterId = "vivid_pop",
        defaultTransitionIn = "zoom_in",
        defaultMotionPreset = "pulse_beat",
        cinemaLetterbox = false,
        defaultFaceSmooth = 0.42f,
        defaultFaceBrighten = 0.26f,
        defaultBlurMode = "reels_backdrop",
        defaultBlurIntensity = 0.50f,
        defaultFontKey = "hindi_rozha",
        defaultTitleText = "VIRAL SHOWTIME ★",
        defaultTitleColorArgb = 0xFFFDE68A,
        defaultTitleAnimation = "pop_in",
        defaultStickerId = "entertainment_marquee",
        defaultAudioId = "hk_desi_dhol",
        aiMoodHint = "High-energy comedy & entertainment reel with beat pulse and viral gold titles"
    ),
    NEWS(
        id = "news",
        title = "News",
        hindiLabel = "न्यूज़ / Breaking",
        tagline = "Breaking Alerts, Tickers & Live Desk",
        accentColor = Color(0xFFEF4444),
        secondaryColor = Color(0xFFFDE68A),
        defaultAspectRatio = AspectRatioPreset.LANDSCAPE_16_9,
        defaultFilterId = "news_broadcast_crisp",
        defaultTransitionIn = "flash_white",
        defaultMotionPreset = "none",
        cinemaLetterbox = false,
        defaultFaceSmooth = 0.22f,
        defaultFaceBrighten = 0.20f,
        defaultBlurMode = "none",
        defaultBlurIntensity = 0f,
        defaultFontKey = "montserrat",
        defaultTitleText = "BREAKING NEWS • LIVE REPORT",
        defaultTitleColorArgb = 0xFFFFFFFF,
        defaultTitleAnimation = "slide_left",
        defaultStickerId = "news_breaking_live",
        defaultAudioId = "sfx_news_breaking_alert",
        aiMoodHint = "Authoritative live news studio bulletin with broadcast sharpness and lower-third ticker"
    );

    fun buildVisualEffects(): ClipVisualEffects = ClipVisualEffects(
        filterId = defaultFilterId,
        filterIntensity = 1.0f,
        faceSmooth = defaultFaceSmooth,
        faceBrighten = defaultFaceBrighten,
        blurMode = defaultBlurMode,
        blurIntensity = defaultBlurIntensity,
        transitionIn = defaultTransitionIn,
        transitionDurationMs = 600L,
        motionPreset = defaultMotionPreset,
        cinemaLetterbox = cinemaLetterbox
    )

    companion object {
        fun findById(id: String): VideoEditCategory =
            entries.firstOrNull { it.id == id } ?: MOVIE
    }
}

data class CategoryStudioBlueprint(
    val id: String,
    val category: VideoEditCategory,
    val title: String,
    val subtitle: String,
    val aspectRatio: AspectRatioPreset,
    val headlineText: String,
    val fontKey: String,
    val stickerId: String,
    val audioId: String
)

object StudioCategoryCatalog {

    val blueprints: List<CategoryStudioBlueprint> = listOf(
        // Islamic
        CategoryStudioBlueprint(
            id = "bp_islamic_naat",
            category = VideoEditCategory.ISLAMIC,
            title = "Urdu Naat & Salam",
            subtitle = "Jameel Nastaliq + Gold Crescent + Oud",
            aspectRatio = AspectRatioPreset.PORTRAIT_9_16,
            headlineText = "صَلَّی اللّٰہُ عَلَیْہِ وَسَلَّم",
            fontKey = "urdu_nastaliq",
            stickerId = "islamic_crescent",
            audioId = "sfx_islamic_oud_drone"
        ),
        CategoryStudioBlueprint(
            id = "bp_islamic_bayan",
            category = VideoEditCategory.ISLAMIC,
            title = "Jummah & Bayan Verse",
            subtitle = "Ruqaa Calligraphy + Portrait Bokeh + Daf",
            aspectRatio = AspectRatioPreset.PORTRAIT_9_16,
            headlineText = "جمعہ مبارک • یادِ الٰہی",
            fontKey = "urdu_ruqaa",
            stickerId = "islamic_verse_frame",
            audioId = "sfx_islamic_daf_rhythm"
        ),
        // Movie
        CategoryStudioBlueprint(
            id = "bp_movie_trailer",
            category = VideoEditCategory.MOVIE,
            title = "Blockbuster Trailer",
            subtitle = "2.39:1 Bars + Teal/Orange + Epic Sub",
            aspectRatio = AspectRatioPreset.LANDSCAPE_16_9,
            headlineText = "THIS WINTER • ONE HERO",
            fontKey = "montserrat",
            stickerId = "movie_director_slate",
            audioId = "sfx_movie_epic_boom"
        ),
        CategoryStudioBlueprint(
            id = "bp_movie_noir",
            category = VideoEditCategory.MOVIE,
            title = "Royal Cinema Title",
            subtitle = "Royal Blue & Gold LUT + Cinema Frame",
            aspectRatio = AspectRatioPreset.LANDSCAPE_16_9,
            headlineText = "DIRECTED BY MOHD HASNAIN",
            fontKey = "space_grotesk",
            stickerId = "cinema_bars",
            audioId = "hk_cinema_riser"
        ),
        // Vlog
        CategoryStudioBlueprint(
            id = "bp_vlog_travel",
            category = VideoEditCategory.VLOG,
            title = "Travel & India Vlog",
            subtitle = "Golden Hour + Location Pin + Lo-Fi",
            aspectRatio = AspectRatioPreset.PORTRAIT_9_16,
            headlineText = "Explore Incredible India",
            fontKey = "en_pacifico",
            stickerId = "vlog_pin_tag",
            audioId = "hk_delhi_lofi"
        ),
        CategoryStudioBlueprint(
            id = "bp_vlog_daily",
            category = VideoEditCategory.VLOG,
            title = "Daily Lifestyle Cut",
            subtitle = "Face Beauty Glow + Subscribe Pill",
            aspectRatio = AspectRatioPreset.LANDSCAPE_16_9,
            headlineText = "MY DAILY ROUTINE",
            fontKey = "plus_jakarta",
            stickerId = "gold_subscribe",
            audioId = "sfx_vlog_pop_whoosh"
        ),
        // Technical
        CategoryStudioBlueprint(
            id = "bp_tech_review",
            category = VideoEditCategory.TECHNICAL,
            title = "Tech Unboxing & Specs",
            subtitle = "Cyber HUD + Glitch Cut + Synth Click",
            aspectRatio = AspectRatioPreset.LANDSCAPE_16_9,
            headlineText = "PRO BENCHMARK TESTED",
            fontKey = "jetbrains_mono",
            stickerId = "tech_circuit_hud",
            audioId = "sfx_tech_cyber_click"
        ),
        CategoryStudioBlueprint(
            id = "bp_tech_tutorial",
            category = VideoEditCategory.TECHNICAL,
            title = "App & Coding Guide",
            subtitle = "Sharp Clarity + Typewriter HUD",
            aspectRatio = AspectRatioPreset.LANDSCAPE_16_9,
            headlineText = "STEP 01 // BUILD FAST",
            fontKey = "jetbrains_mono",
            stickerId = "rec_hud",
            audioId = "hk_obsidian_pulse"
        ),
        // Education
        CategoryStudioBlueprint(
            id = "bp_edu_class",
            category = VideoEditCategory.EDUCATION,
            title = "Smart Class Lesson",
            subtitle = "Hindi Teko + Formula Board + Acoustic",
            aspectRatio = AspectRatioPreset.LANDSCAPE_16_9,
            headlineText = "अध्याय 01 • मुख्य सूत्र",
            fontKey = "hindi_teko",
            stickerId = "edu_formula_board",
            audioId = "sfx_edu_study_acoustic"
        ),
        CategoryStudioBlueprint(
            id = "bp_edu_shorts",
            category = VideoEditCategory.EDUCATION,
            title = "60s Knowledge Short",
            subtitle = "Crisp Face + Kalam Note + Bell Ding",
            aspectRatio = AspectRatioPreset.PORTRAIT_9_16,
            headlineText = "क्या आप जानते हैं?",
            fontKey = "hindi_kalam",
            stickerId = "edu_formula_board",
            audioId = "sfx_funny_ding"
        ),
        // Film & Animation
        CategoryStudioBlueprint(
            id = "bp_anim_cartoon",
            category = VideoEditCategory.FILM_ANIMATION,
            title = "Cartoon Action Skit",
            subtitle = "Pow Burst + Yatra Title + Magic SFX",
            aspectRatio = AspectRatioPreset.LANDSCAPE_16_9,
            headlineText = "SUPER TOON EPISODE!",
            fontKey = "hindi_yatra",
            stickerId = "comic_pow_burst",
            audioId = "sfx_toon_magic"
        ),
        CategoryStudioBlueprint(
            id = "bp_anim_story",
            category = VideoEditCategory.FILM_ANIMATION,
            title = "Animated Story Reel",
            subtitle = "Vivid Boost + Star Sparkle + Zip SFX",
            aspectRatio = AspectRatioPreset.PORTRAIT_9_16,
            headlineText = "जादुई कहानी • Part 1",
            fontKey = "hindi_kalam",
            stickerId = "star_sparkle",
            audioId = "sfx_toon_zip"
        ),
        // Entertainment
        CategoryStudioBlueprint(
            id = "bp_ent_comedy",
            category = VideoEditCategory.ENTERTAINMENT,
            title = "Comedy Meme & Roast",
            subtitle = "Rozha Bold + Marquee + Comedy Boing",
            aspectRatio = AspectRatioPreset.PORTRAIT_9_16,
            headlineText = "कमेडी धमाका! 😂",
            fontKey = "hindi_rozha",
            stickerId = "entertainment_marquee",
            audioId = "sfx_funny_boing"
        ),
        CategoryStudioBlueprint(
            id = "bp_ent_showtime",
            category = VideoEditCategory.ENTERTAINMENT,
            title = "Desi Showtime Reel",
            subtitle = "Reels Backdrop + Fire Badge + Dhol",
            aspectRatio = AspectRatioPreset.PORTRAIT_9_16,
            headlineText = "TRENDING #1 INDIA",
            fontKey = "montserrat",
            stickerId = "fire_burst",
            audioId = "hk_desi_dhol"
        ),
        // News
        CategoryStudioBlueprint(
            id = "bp_news_breaking",
            category = VideoEditCategory.NEWS,
            title = "Breaking News Desk",
            subtitle = "LIVE Red Bug + Ticker + Bulletin Alert",
            aspectRatio = AspectRatioPreset.LANDSCAPE_16_9,
            headlineText = "BREAKING NEWS • बड़ी ख़बर",
            fontKey = "montserrat",
            stickerId = "news_breaking_live",
            audioId = "sfx_news_breaking_alert"
        ),
        CategoryStudioBlueprint(
            id = "bp_news_reporter",
            category = VideoEditCategory.NEWS,
            title = "Ground Report Ticker",
            subtitle = "News Ticker Bar + Urgent Studio Bed",
            aspectRatio = AspectRatioPreset.PORTRAIT_9_16,
            headlineText = "LIVE UPDATE: INDIA REPORT",
            fontKey = "hindi_teko",
            stickerId = "news_ticker_bar",
            audioId = "sfx_news_ticker_bed"
        )
    )

    fun blueprintsFor(category: VideoEditCategory?): List<CategoryStudioBlueprint> =
        if (category == null) blueprints else blueprints.filter { it.category == category }

    fun buildStarterClipsForCategory(
        category: VideoEditCategory,
        starterAudio: List<BuiltInAudioTrack>,
        blueprint: CategoryStudioBlueprint? = null
    ): List<TimelineClipSnapshot> {
        val audioId = blueprint?.audioId ?: category.defaultAudioId
        val matchedTrack = starterAudio.firstOrNull { it.id == audioId }
            ?: starterAudio.firstOrNull()

        val titleText = blueprint?.headlineText ?: category.defaultTitleText
        val fontKey = blueprint?.fontKey ?: category.defaultFontKey
        val stickerId = blueprint?.stickerId ?: category.defaultStickerId
        val stickerPreset = StudioMotionCatalog.findSticker(stickerId)

        val clips = mutableListOf<TimelineClipSnapshot>()
        // 1. Category Title / Lower-Third Animated Text Overlay
        clips += TimelineClipSnapshot(
            trackType = TrackType.TEXT.name,
            orderIndex = 0,
            title = "${category.title}: ${titleText.take(18)}",
            trimStartMs = 0L,
            trimEndMs = 4500L,
            sourceDurationMs = 4500L,
            timelineStartMs = 0L,
            textPayload = TextOverlayPayload(
                text = titleText,
                fontKey = fontKey,
                isBold = true,
                fontSizeSp = if (category == VideoEditCategory.NEWS) 24f else 28f,
                textColorArgb = category.defaultTitleColorArgb,
                strokeColorArgb = 0xFF000000,
                bgColorArgb = if (category == VideoEditCategory.NEWS) 0xCC991B1B else 0x880B1120,
                hasBackground = category == VideoEditCategory.NEWS || category == VideoEditCategory.EDUCATION,
                posX = 0.5f,
                posY = if (category == VideoEditCategory.NEWS) 0.80f else 0.24f,
                animationStyle = category.defaultTitleAnimation
            )
        )
        // 2. Category HUD / Decorative Frame Sticker
        clips += TimelineClipSnapshot(
            trackType = TrackType.OVERLAY.name,
            orderIndex = 1,
            title = stickerPreset.title,
            trimStartMs = 0L,
            trimEndMs = 4500L,
            sourceDurationMs = 4500L,
            timelineStartMs = 0L,
            overlayPayload = OverlayLayerPayload(
                kind = "sticker",
                stickerId = stickerPreset.id,
                posX = if (category == VideoEditCategory.NEWS) 0.5f else 0.78f,
                posY = if (category == VideoEditCategory.NEWS) 0.14f else 0.18f,
                scale = if (category == VideoEditCategory.NEWS) 0.62f else 0.36f,
                opacity = 0.96f,
                animationStyle = if (category == VideoEditCategory.FILM_ANIMATION) "pop_in" else "float_bob"
            )
        )
        // 3. Matching Category Audio Track (playable WAV)
        if (matchedTrack != null) {
            val dur = matchedTrack.durationMs.coerceIn(1000L, 12_000L)
            clips += TimelineClipSnapshot(
                trackType = TrackType.AUDIO.name,
                orderIndex = 2,
                sourceUri = matchedTrack.uriString,
                title = matchedTrack.title,
                trimStartMs = 0L,
                trimEndMs = dur,
                sourceDurationMs = matchedTrack.durationMs,
                timelineStartMs = 0L,
                volume = 0.85f,
                waveformPeaks = matchedTrack.waveform
            )
        }
        return clips
    }
}
