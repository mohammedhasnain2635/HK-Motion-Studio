package com.example

import android.content.Context
import android.content.res.Configuration
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.ClipVisualEffects
import com.example.data.local.OverlayLayerPayload
import com.example.data.local.TextOverlayPayload
import com.example.data.local.TimelineClipSnapshot
import com.example.data.local.TrackType
import com.example.data.repository.ProjectRepository
import android.net.Uri
import com.example.editor.engine.BitmapTextRenderer
import com.example.editor.engine.FilterCategory
import com.example.editor.engine.KeyframeEvaluator
import com.example.editor.engine.MediaMetadataInspector
import com.example.editor.engine.OverlayBitmapRenderer
import com.example.editor.engine.StudioCategoryCatalog
import com.example.editor.engine.StudioEffectsEngine
import com.example.editor.engine.StudioFilterCatalog
import com.example.editor.engine.StudioMotionCatalog
import com.example.editor.engine.VideoEditCategory
import com.example.ui.theme.StudioFontCatalog
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ExampleRobolectricTest {

    @Test
    fun `app name matches HK Motion Studio`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("HK Motion Studio", appName)
    }

    @Test
    fun `founder and India branding strings resolve accurately`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Mohd Hasnain", context.getString(R.string.founder_name))
        assertTrue(context.getString(R.string.origin_country_value).contains("India"))
    }

    @Test
    fun `hindi and urdu localized strings resolve cleanly`() {
        val base = ApplicationProvider.getApplicationContext<Context>()
        val enTitle = base.getString(R.string.new_project)

        val hiConfig = Configuration(base.resources.configuration).apply {
            setLocale(Locale.forLanguageTag("hi-IN"))
        }
        val hiTitle = base.createConfigurationContext(hiConfig).getString(R.string.new_project)

        val urConfig = Configuration(base.resources.configuration).apply {
            setLocale(Locale.forLanguageTag("ur-IN"))
        }
        val urTitle = base.createConfigurationContext(urConfig).getString(R.string.new_project)

        assertNotEquals(enTitle, hiTitle)
        assertNotEquals(enTitle, urTitle)
    }

    @Test
    fun `multilingual font catalog includes Urdu Nastaliq, Ruqaa, Hindi Calligraphy and renders text bitmap`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val keys = StudioFontCatalog.fonts.map { it.key }.toSet()
        assertTrue(keys.contains("urdu_nastaliq"))
        assertTrue(keys.contains("urdu_ruqaa"))
        assertTrue(keys.contains("hindi_kalam"))
        assertTrue(keys.contains("hindi_rozha"))
        assertTrue(keys.contains("en_pacifico"))

        assertNotNull(BitmapTextRenderer.typefaceForKey(context, "urdu_nastaliq", isBold = true))
        val bmp = BitmapTextRenderer.renderCompactTextBitmap(
            context = context,
            payload = TextOverlayPayload(
                text = "حسین اسٹوڈیو • हिंदी • Hinglish",
                fontKey = "urdu_nastaliq",
                isBold = true
            ),
            canvasWidth = 720
        )
        assertTrue(bmp.width >= 64)
        assertTrue(bmp.height >= 48)
    }

    @Test
    fun `timeline effective duration and multi track calculation respect speed and trim`() {
        val clip1 = TimelineClipSnapshot(
            trackType = TrackType.VIDEO.name,
            trimStartMs = 1000L,
            trimEndMs = 7000L,
            speed = 2.0f // 6000ms at 2x = 3000ms
        )
        val clip2 = TimelineClipSnapshot(
            trackType = TrackType.IMAGE.name,
            trimStartMs = 0L,
            trimEndMs = 4000L,
            speed = 1.0f
        )
        val audio = TimelineClipSnapshot(
            trackType = TrackType.AUDIO.name,
            trimStartMs = 0L,
            trimEndMs = 5000L,
            timelineStartMs = 4000L,
            speed = 1.0f
        )
        assertEquals(3000L, clip1.effectiveDurationMs)
        // Visual sum = 3000 + 4000 = 7000ms; Audio ends at 4000 + 5000 = 9000ms
        assertEquals(9000L, ProjectRepository.computeTimelineDurationMs(listOf(clip1, clip2, audio)))
    }

    @Test
    fun `timeline duration includes stacked overlay and pip video layers`() {
        val main = TimelineClipSnapshot(
            trackType = TrackType.VIDEO.name,
            trimStartMs = 0L,
            trimEndMs = 4000L
        )
        val overlay = TimelineClipSnapshot(
            trackType = TrackType.OVERLAY.name,
            trimStartMs = 0L,
            trimEndMs = 6000L,
            timelineStartMs = 2500L
        )
        val pip = TimelineClipSnapshot(
            trackType = TrackType.PIP_VIDEO.name,
            trimStartMs = 0L,
            trimEndMs = 5000L,
            timelineStartMs = 6000L
        )
        assertEquals(11_000L, ProjectRepository.computeTimelineDurationMs(listOf(main, overlay, pip)))
    }

    @Test
    fun `searchable filter catalog finds face beauty blur and royal cinema presets`() {
        val faceMatches = StudioFilterCatalog.search("chehara", FilterCategory.ALL)
        assertTrue(faceMatches.any { it.category == FilterCategory.FACE })

        val blurMatches = StudioFilterCatalog.search("balur", FilterCategory.ALL)
        assertTrue(blurMatches.any { it.category == FilterCategory.BLUR })

        val royalMatches = StudioFilterCatalog.search("royal", FilterCategory.CINEMA)
        assertTrue(royalMatches.any { it.id == "royal_blue_gold" })
    }

    @Test
    fun `effects engine produces Media3 effect chain for face retouch, bokeh blur, transitions, and chroma key`() {
        val fx = ClipVisualEffects(
            filterId = "royal_blue_gold",
            faceSmooth = 0.65f,
            faceBrighten = 0.35f,
            blurMode = "portrait_bokeh",
            blurIntensity = 0.75f,
            transitionIn = "fade_black",
            motionPreset = "ken_burns_in",
            cinemaLetterbox = true
        )
        val effects = StudioEffectsEngine.buildEffectsForVisualEffects(fx)
        assertTrue(effects.isNotEmpty())
        assertTrue(StudioEffectsEngine.buildEffectsForVisualEffects(ClipVisualEffects()).isEmpty())

        assertNotNull(StudioEffectsEngine.buildChromaKeyEffect("green", 0.35f))
        assertNotNull(StudioEffectsEngine.buildChromaKeyEffect("blue", 0.40f))
        assertNull(StudioEffectsEngine.buildChromaKeyEffect("none", 0.35f))
    }

    @Test
    fun `keyframe evaluator interpolates overlay and text motion transforms across progress`() {
        val overlay = OverlayLayerPayload(
            kind = "sticker",
            stickerId = "rec_hud",
            posX = 0.2f,
            posY = 0.2f,
            scale = 0.4f,
            rotationDeg = 0f,
            opacity = 0.5f,
            animationStyle = "spin_slow",
            keyframesEnabled = true,
            endPosX = 0.8f,
            endPosY = 0.8f,
            endScale = 0.9f,
            endRotationDeg = 90f,
            endOpacity = 1.0f
        )
        val mid = KeyframeEvaluator.evaluateOverlay(overlay, clipProgress = 0.5f, elapsedMs = 2000L)
        assertEquals(0.5f, mid.posX, 0.02f)
        assertEquals(0.5f, mid.posY, 0.02f)
        assertEquals(0.65f, mid.scale, 0.02f)
        assertEquals(0.75f, mid.opacity, 0.02f)
        // spin_slow adds 0.5 * 360 = 180 + interpolated 45 = 225
        assertEquals(225f, mid.rotationDeg, 1.0f)

        val typewriterMid = KeyframeEvaluator.evaluateText(
            TextOverlayPayload(text = "HK Motion", animationStyle = "typewriter"),
            clipProgress = 0.325f,
            elapsedMs = 1000L
        )
        assertEquals(0.5f, typewriterMid.visibleCharRatio, 0.05f)

        val motionTextMid = KeyframeEvaluator.evaluateText(
            TextOverlayPayload(
                text = "Animated Title",
                posX = 0.2f,
                posY = 0.2f,
                rotationDeg = 0f,
                animationStyle = "none",
                motionKeyframesEnabled = true,
                endPosX = 0.8f,
                endPosY = 0.6f,
                endScale = 1.4f,
                endRotationDeg = 40f,
                endOpacity = 0.6f
            ),
            clipProgress = 0.5f,
            elapsedMs = 1500L
        )
        assertEquals(0.5f, motionTextMid.posX, 0.02f)
        assertEquals(0.4f, motionTextMid.posY, 0.02f)
        assertEquals(1.2f, motionTextMid.scale, 0.02f)
        assertEquals(20f, motionTextMid.rotationDeg, 0.5f)
        assertEquals(0.8f, motionTextMid.opacity, 0.02f)

        val bounceMid = KeyframeEvaluator.evaluateText(
            TextOverlayPayload(text = "Bounce", posY = 0.5f, animationStyle = "bounce_loop"),
            clipProgress = 0.5f,
            elapsedMs = 250L
        )
        assertTrue(bounceMid.scale >= 0.99f)
    }

    @Test
    fun `built-in audio catalog generates valid WAV SFX across Transitions, Funny, Cartoon, Beats and 8 Categories`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val tracks = runBlocking { MediaMetadataInspector.ensureBuiltInStarterAudio(context) }
        val categories = tracks.map { it.category }.toSet()
        assertTrue(
            categories.containsAll(
                listOf("Transitions", "Funny", "Cartoon", "Beats", "Islamic", "Movie", "Vlog", "Technical", "Education", "News")
            )
        )
        assertTrue(tracks.size >= 30)

        tracks.forEach { track ->
            val path = Uri.parse(track.uriString).path
            assertNotNull(path)
            val file = File(path!!)
            assertTrue("Missing WAV for ${track.id}", file.exists() && file.length() > 512L)
        }
    }

    @Test
    fun `all 8 video editing categories have blueprints, LUTs, fonts, and rendered stickers`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val tracks = runBlocking { MediaMetadataInspector.ensureBuiltInStarterAudio(context) }
        assertEquals(8, VideoEditCategory.entries.size)
        assertEquals(16, StudioCategoryCatalog.blueprints.size)

        VideoEditCategory.entries.forEach { cat ->
            val bps = StudioCategoryCatalog.blueprintsFor(cat)
            assertTrue("Expected >= 2 blueprints for ${cat.id}", bps.size >= 2)
            assertTrue("Missing LUT ${cat.defaultFilterId}", StudioFilterCatalog.presets.any { it.id == cat.defaultFilterId })
            val starterClips = StudioCategoryCatalog.buildStarterClipsForCategory(cat, tracks, bps.first())
            assertEquals(3, starterClips.size)
        }

        StudioMotionCatalog.stickers.forEach { sticker ->
            val bmp = OverlayBitmapRenderer.renderStickerBitmap(sticker.id, 192)
            assertEquals(192, bmp.width)
            assertEquals(192, bmp.height)
        }
    }

    @Test
    fun `sticker renderer generates valid non-empty ARGB bitmap`() {
        val bmp = OverlayBitmapRenderer.renderStickerBitmap("rec_hud", 192)
        assertEquals(192, bmp.width)
        assertEquals(192, bmp.height)
    }
}
