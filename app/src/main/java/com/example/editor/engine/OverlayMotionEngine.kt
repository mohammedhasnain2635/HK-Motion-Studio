package com.example.editor.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import com.example.data.local.OverlayLayerPayload
import com.example.data.local.TextOverlayPayload
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

data class StudioStickerPreset(
    val id: String,
    val title: String,
    val subtitle: String,
    val accentHex: Long
)

data class MotionOptionPreset(
    val id: String,
    val label: String,
    val description: String
)

data class EvaluatedOverlayTransform(
    val posX: Float,
    val posY: Float,
    val scale: Float,
    val rotationDeg: Float,
    val opacity: Float
)

data class EvaluatedTextTransform(
    val posX: Float,
    val posY: Float,
    val scale: Float,
    val rotationDeg: Float,
    val opacity: Float,
    val visibleCharRatio: Float
)

object StudioMotionCatalog {

    val stickers: List<StudioStickerPreset> = listOf(
        StudioStickerPreset("rec_hud", "4K REC HUD", "Cinema viewfinder corner badge", 0xFFEF4444),
        StudioStickerPreset("gold_subscribe", "SUBSCRIBE ★", "Luxury Gold & Royal Blue CTA", 0xFFD4AF37),
        StudioStickerPreset("fire_burst", "VIRAL FIRE", "Neon hype creator badge", 0xFFF97316),
        StudioStickerPreset("heart_pop", "HEART ♥", "Social double-tap love burst", 0xFFF43F5E),
        StudioStickerPreset("star_sparkle", "PRO GOLD ★", "Diamond gold star crest", 0xFFFDE68A),
        StudioStickerPreset("flash_flare", "GOLD FLARE", "Anamorphic warm lens flare", 0xFFFBBF24),
        StudioStickerPreset("cinema_bars", "CINEMA FRAME", "2.39:1 film border & corners", 0xFF3B82F6),
        StudioStickerPreset("neon_frame", "NEON BORDER", "Glowing royal blue/gold edge", 0xFF60A5FA),
        StudioStickerPreset("islamic_crescent", "ISLAMIC CRESCENT", "Emerald & gold Hilal badge", 0xFF10B981),
        StudioStickerPreset("islamic_verse_frame", "AYAT / NAAT FRAME", "Ornate gold geometric border", 0xFFD4AF37),
        StudioStickerPreset("movie_director_slate", "MOVIE SLATE 24FPS", "Cinema clapperboard badge", 0xFFD4AF37),
        StudioStickerPreset("vlog_pin_tag", "VLOG • INDIA", "Travel location & time stamp", 0xFFF59E0B),
        StudioStickerPreset("tech_circuit_hud", "TECH SPEC HUD", "Cyber circuit & FPS telemetry", 0xFF38BDF8),
        StudioStickerPreset("edu_formula_board", "STUDY KEY POINT", "Classroom chalk highlight pill", 0xFF60A5FA),
        StudioStickerPreset("comic_pow_burst", "TOON BOOM! ★", "Cartoon action starburst badge", 0xFFF97316),
        StudioStickerPreset("entertainment_marquee", "SHOWTIME ★ VIP", "Comedy & viral stage marquee", 0xFFEC4899),
        StudioStickerPreset("news_breaking_live", "BREAKING NEWS • LIVE", "Red broadcast anchor bug", 0xFFEF4444),
        StudioStickerPreset("news_ticker_bar", "HEADLINE TICKER", "24x7 news lower-third bar", 0xFFDC2626)
    )

    val overlayAnimations: List<MotionOptionPreset> = listOf(
        MotionOptionPreset("none", "Static", "No automatic loop motion"),
        MotionOptionPreset("pop_in", "Pop Spring", "Elastic bounce entrance"),
        MotionOptionPreset("slide_up", "Slide Up", "Smooth upward cinema reveal"),
        MotionOptionPreset("slide_left", "Slide In", "Fast horizontal swipe entry"),
        MotionOptionPreset("zoom_pulse", "Beat Pulse", "Rhythmic breathing zoom"),
        MotionOptionPreset("float_bob", "Float Hover", "Gentle levitation drift"),
        MotionOptionPreset("spin_slow", "Orbit Spin", "Smooth 360° turntable spin"),
        MotionOptionPreset("ken_burns", "Ken Burns", "Slow documentary push-in")
    )

    val textAnimations: List<MotionOptionPreset> = listOf(
        MotionOptionPreset("none", "Static", "Instant crisp title"),
        MotionOptionPreset("pop_in", "Pop Elastic", "Bouncy Reels scale entrance"),
        MotionOptionPreset("fade_in", "Fade In", "Smooth opacity entrance"),
        MotionOptionPreset("slide_up", "Cinema Rise", "Glides smoothly up into frame"),
        MotionOptionPreset("slide_left", "Swipe Glide", "Enters horizontally across frame"),
        MotionOptionPreset("typewriter", "Typewriter", "Letter-by-letter reveal"),
        MotionOptionPreset("neon_pulse", "Gold Pulse", "Subtle rhythmic beat pulse"),
        MotionOptionPreset("float_wave", "Float Wave", "Gentle levitating tilt & bob"),
        MotionOptionPreset("zoom_cinema", "Cinema Zoom", "Dramatic film title push-in"),
        MotionOptionPreset("bounce_loop", "Bounce Loop", "Playful comedy jump motion")
    )

    val movieTransitions: List<MotionOptionPreset> = listOf(
        MotionOptionPreset("none", "Hard Cut", "Clean instant frame cut"),
        MotionOptionPreset("fade_black", "Fade Through Black", "Classic cinema scene fade"),
        MotionOptionPreset("zoom_in", "Whip Zoom In", "Dynamic punch zoom cut"),
        MotionOptionPreset("slide_left", "Film Wipe", "Horizontal pan transition"),
        MotionOptionPreset("glitch_cut", "RGB Glitch Cut", "Cybernetic RGB split cut"),
        MotionOptionPreset("flash_white", "Cinema Flash", "Bright camera flash cut")
    )

    val clipMotions: List<MotionOptionPreset> = listOf(
        MotionOptionPreset("none", "Still", "No camera motion"),
        MotionOptionPreset("ken_burns_in", "Ken Burns In", "Slow dramatic zoom in"),
        MotionOptionPreset("ken_burns_out", "Ken Burns Out", "Wide cinematic pull back"),
        MotionOptionPreset("cinematic_pan", "Dolly Pan", "Smooth horizontal camera glide"),
        MotionOptionPreset("pulse_beat", "Music Pulse", "Rhythmic beat zoom accent"),
        MotionOptionPreset("shake_impact", "Action Shake", "Handheld thriller micro-shake")
    )

    fun findSticker(id: String): StudioStickerPreset =
        stickers.firstOrNull { it.id == id } ?: stickers.first()
}

object KeyframeEvaluator {

    private fun easeInOutCubic(t: Float): Float {
        val x = t.coerceIn(0f, 1f)
        return if (x < 0.5f) 4f * x * x * x else 1f - (-2f * x + 2f).pow(3) / 2f
    }

    private fun easeOutBack(t: Float): Float {
        val x = t.coerceIn(0f, 1f)
        val c1 = 1.70158f
        val c3 = c1 + 1f
        return 1f + c3 * (x - 1f).pow(3) + c1 * (x - 1f).pow(2)
    }

    fun evaluateOverlay(
        payload: OverlayLayerPayload,
        clipProgress: Float,
        elapsedMs: Long
    ): EvaluatedOverlayTransform {
        val p = clipProgress.coerceIn(0f, 1f)
        val eased = easeInOutCubic(p)

        var x = if (payload.keyframesEnabled) lerp(payload.posX, payload.endPosX, eased) else payload.posX
        var y = if (payload.keyframesEnabled) lerp(payload.posY, payload.endPosY, eased) else payload.posY
        var s = if (payload.keyframesEnabled) lerp(payload.scale, payload.endScale, eased) else payload.scale
        var rot = if (payload.keyframesEnabled) lerp(payload.rotationDeg, payload.endRotationDeg, eased) else payload.rotationDeg
        var alpha = if (payload.keyframesEnabled) lerp(payload.opacity, payload.endOpacity, eased) else payload.opacity

        val sec = elapsedMs / 1000f
        when (payload.animationStyle) {
            "pop_in" -> {
                val enter = (p / 0.22f).coerceIn(0f, 1f)
                s *= easeOutBack(enter).coerceIn(0.15f, 1.25f)
                alpha *= (p / 0.10f).coerceIn(0f, 1f)
            }
            "slide_up" -> {
                val enter = easeInOutCubic((p / 0.28f).coerceIn(0f, 1f))
                y += (1f - enter) * 0.20f
                alpha *= enter
            }
            "slide_left" -> {
                val enter = easeInOutCubic((p / 0.28f).coerceIn(0f, 1f))
                x += (1f - enter) * 0.28f
                alpha *= enter
            }
            "zoom_pulse" -> {
                s *= 1f + 0.09f * sin(sec * 2f * PI.toFloat() * 1.4f)
            }
            "float_bob" -> {
                y += 0.025f * sin(sec * 2.4f)
                rot += 2.5f * cos(sec * 1.8f)
            }
            "spin_slow" -> {
                rot += p * 360f
            }
            "ken_burns" -> {
                s *= lerp(1.0f, 1.22f, eased)
            }
        }

        return EvaluatedOverlayTransform(
            posX = x.coerceIn(0.05f, 0.95f),
            posY = y.coerceIn(0.05f, 0.95f),
            scale = s.coerceIn(0.08f, 2.0f),
            rotationDeg = rot,
            opacity = alpha.coerceIn(0f, 1f)
        )
    }

    fun evaluateText(
        payload: TextOverlayPayload,
        clipProgress: Float,
        elapsedMs: Long
    ): EvaluatedTextTransform {
        val p = clipProgress.coerceIn(0f, 1f)
        val eased = easeInOutCubic(p)
        val sec = elapsedMs / 1000f

        var x = if (payload.motionKeyframesEnabled) lerp(payload.posX, payload.endPosX, eased) else payload.posX
        var y = if (payload.motionKeyframesEnabled) lerp(payload.posY, payload.endPosY, eased) else payload.posY
        var s = if (payload.motionKeyframesEnabled) lerp(1.0f, payload.endScale, eased) else 1.0f
        var rot = if (payload.motionKeyframesEnabled) lerp(payload.rotationDeg, payload.endRotationDeg, eased) else payload.rotationDeg
        var alpha = if (payload.motionKeyframesEnabled) lerp(1.0f, payload.endOpacity, eased) else 1.0f
        var chars = 1f

        when (payload.animationStyle) {
            "fade_in" -> {
                alpha *= (p / 0.28f).coerceIn(0f, 1f)
            }
            "slide_up" -> {
                val enter = easeInOutCubic((p / 0.30f).coerceIn(0f, 1f))
                y += (1f - enter) * 0.12f
                alpha *= enter
            }
            "slide_left" -> {
                val enter = easeInOutCubic((p / 0.30f).coerceIn(0f, 1f))
                x -= (1f - enter) * 0.32f
                alpha *= enter
            }
            "pop_in" -> {
                val enter = (p / 0.22f).coerceIn(0f, 1f)
                s *= easeOutBack(enter).coerceIn(0.2f, 1.18f)
                alpha *= (p / 0.1f).coerceIn(0f, 1f)
            }
            "typewriter" -> {
                chars = (p / 0.65f).coerceIn(0.08f, 1f)
            }
            "neon_pulse" -> {
                s *= 1f + 0.07f * sin(sec * 6.0f)
                alpha *= 0.85f + 0.15f * sin(sec * 6.0f)
            }
            "float_wave" -> {
                y += 0.025f * sin(sec * 2.6f)
                rot += 2.2f * cos(sec * 2.0f)
            }
            "zoom_cinema" -> {
                s *= lerp(0.88f, 1.18f, eased)
                alpha *= (p / 0.15f).coerceIn(0f, 1f)
            }
            "bounce_loop" -> {
                y -= abs(sin(sec * 5.2f)) * 0.04f
            }
        }

        return EvaluatedTextTransform(
            posX = x.coerceIn(0.08f, 0.92f),
            posY = y.coerceIn(0.08f, 0.92f),
            scale = s.coerceIn(0.2f, 2.2f),
            rotationDeg = rot,
            opacity = alpha.coerceIn(0f, 1f),
            visibleCharRatio = chars
        )
    }

    private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t
}

object OverlayBitmapRenderer {

    fun loadPhotoOverlayBitmap(
        context: Context,
        uriString: String,
        maxSize: Int = 720,
        chromaKeyColor: String = "none",
        chromaSimilarity: Float = 0.34f
    ): Bitmap? {
        if (uriString.isBlank()) return null
        return runCatching {
            val uri = Uri.parse(uriString)
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, boundsOpts)
            }
            var sample = 1
            val longest = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
            while (longest / sample > maxSize) sample *= 2

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inMutable = true
            }
            val decoded = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return null

            if (chromaKeyColor == "none") return decoded
            applyBitmapChromaKey(decoded, chromaKeyColor, chromaSimilarity)
        }.getOrNull()
    }

    private fun applyBitmapChromaKey(src: Bitmap, keyColor: String, similarity: Float): Bitmap {
        val w = src.width
        val h = src.height
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)
        val thresh = (similarity.coerceIn(0.1f, 0.75f) * 255f)
        val targetR = 0
        val targetG = if (keyColor == "green") 235 else 40
        val targetB = if (keyColor == "blue") 235 else 40

        for (i in pixels.indices) {
            val c = pixels[i]
            val r = (c shr 16) and 0xFF
            val g = (c shr 8) and 0xFF
            val b = c and 0xFF
            val dr = (r - targetR).toFloat()
            val dg = (g - targetG).toFloat()
            val db = (b - targetB).toFloat()
            val dist = sqrt(dr * dr + dg * dg + db * db)
            val dominant = if (keyColor == "green") g > r + 24 && g > b + 24 else b > r + 24 && b > g + 24
            if (dominant && dist < thresh * 1.4f) {
                val alphaFactor = ((dist - thresh * 0.55f) / (thresh * 0.85f)).coerceIn(0f, 1f)
                val newA = (alphaFactor * ((c ushr 24) and 0xFF)).toInt()
                pixels[i] = (newA shl 24) or (r shl 16) or (g shl 8) or b
            }
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(pixels, 0, w, 0, 0, w, h)
        return out
    }

    fun renderStickerBitmap(stickerId: String, sizePx: Int = 512): Bitmap {
        val s = sizePx.coerceIn(192, 1024)
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val f = s.toFloat()

        when (stickerId) {
            "rec_hud" -> {
                val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(175, 11, 17, 32) }
                val rect = RectF(f * 0.08f, f * 0.30f, f * 0.92f, f * 0.70f)
                canvas.drawRoundRect(rect, f * 0.06f, f * 0.06f, bg)
                val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = f * 0.015f
                    color = Color.rgb(212, 175, 55)
                }
                canvas.drawRoundRect(rect, f * 0.06f, f * 0.06f, border)
                val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(239, 68, 68) }
                canvas.drawCircle(f * 0.22f, f * 0.50f, f * 0.055f, dot)
                val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = f * 0.13f
                    typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                }
                canvas.drawText("REC 4K", f * 0.32f, f * 0.545f, txt)
            }

            "gold_subscribe" -> {
                val grad = LinearGradient(
                    0f, f * 0.32f, f, f * 0.68f,
                    intArrayOf(Color.rgb(29, 78, 216), Color.rgb(30, 58, 138)),
                    null, Shader.TileMode.CLAMP
                )
                val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = grad }
                val rect = RectF(f * 0.06f, f * 0.33f, f * 0.94f, f * 0.67f)
                canvas.drawRoundRect(rect, f * 0.16f, f * 0.16f, bg)
                val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = f * 0.018f
                    color = Color.rgb(253, 230, 138)
                }
                canvas.drawRoundRect(rect, f * 0.16f, f * 0.16f, stroke)
                val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(253, 230, 138)
                    textSize = f * 0.125f
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                canvas.drawText("★ SUBSCRIBE", f * 0.5f, f * 0.545f, txt)
            }

            "fire_burst" -> {
                val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        f * 0.5f, f * 0.5f, f * 0.45f,
                        intArrayOf(Color.argb(230, 249, 115, 22), Color.argb(0, 249, 115, 22)),
                        null, Shader.TileMode.CLAMP
                    )
                }
                canvas.drawCircle(f * 0.5f, f * 0.5f, f * 0.45f, glow)
                val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(17, 26, 48) }
                val rect = RectF(f * 0.10f, f * 0.34f, f * 0.90f, f * 0.66f)
                canvas.drawRoundRect(rect, f * 0.12f, f * 0.12f, bg)
                val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = f * 0.018f
                    color = Color.rgb(245, 158, 11)
                }
                canvas.drawRoundRect(rect, f * 0.12f, f * 0.12f, border)
                val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = f * 0.135f
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                canvas.drawText("🔥 TRENDING", f * 0.5f, f * 0.545f, txt)
            }

            "heart_pop" -> {
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        f * 0.2f, f * 0.2f, f * 0.8f, f * 0.85f,
                        Color.rgb(244, 63, 94), Color.rgb(212, 175, 55),
                        Shader.TileMode.CLAMP
                    )
                }
                val path = Path().apply {
                    moveTo(f * 0.5f, f * 0.82f)
                    cubicTo(f * 0.12f, f * 0.58f, f * 0.10f, f * 0.24f, f * 0.32f, f * 0.22f)
                    cubicTo(f * 0.44f, f * 0.21f, f * 0.50f, f * 0.34f, f * 0.50f, f * 0.34f)
                    cubicTo(f * 0.50f, f * 0.34f, f * 0.56f, f * 0.21f, f * 0.68f, f * 0.22f)
                    cubicTo(f * 0.90f, f * 0.24f, f * 0.88f, f * 0.58f, f * 0.50f, f * 0.82f)
                    close()
                }
                canvas.drawPath(path, p)
            }

            "star_sparkle" -> {
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        0f, 0f, f, f,
                        Color.rgb(253, 230, 138), Color.rgb(212, 175, 55),
                        Shader.TileMode.CLAMP
                    )
                }
                val path = Path()
                val cx = f * 0.5f
                val cy = f * 0.5f
                val outer = f * 0.40f
                val inner = f * 0.17f
                for (i in 0 until 10) {
                    val r = if (i % 2 == 0) outer else inner
                    val a = (-90.0 + i * 36.0) * PI / 180.0
                    val px = cx + (r * cos(a)).toFloat()
                    val py = cy + (r * sin(a)).toFloat()
                    if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                path.close()
                canvas.drawPath(path, p)
            }

            "flash_flare" -> {
                val flare = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        f * 0.5f, f * 0.5f, f * 0.46f,
                        intArrayOf(
                            Color.argb(245, 255, 255, 255),
                            Color.argb(180, 253, 230, 138),
                            Color.argb(95, 59, 130, 246),
                            Color.argb(0, 0, 0, 0)
                        ),
                        floatArrayOf(0f, 0.22f, 0.58f, 1f),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawCircle(f * 0.5f, f * 0.5f, f * 0.46f, flare)
                val streak = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(165, 255, 255, 255)
                    strokeWidth = f * 0.028f
                    strokeCap = Paint.Cap.ROUND
                }
                canvas.drawLine(f * 0.05f, f * 0.5f, f * 0.95f, f * 0.5f, streak)
            }

            "cinema_bars" -> {
                val corner = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(212, 175, 55)
                    style = Paint.Style.STROKE
                    strokeWidth = f * 0.032f
                    strokeCap = Paint.Cap.SQUARE
                }
                val m = f * 0.08f
                val len = f * 0.20f
                // Top-left, Top-right, Bottom-left, Bottom-right cinema viewfinder brackets
                canvas.drawLine(m, m, m + len, m, corner)
                canvas.drawLine(m, m, m, m + len, corner)
                canvas.drawLine(f - m, m, f - m - len, m, corner)
                canvas.drawLine(f - m, m, f - m, m + len, corner)
                canvas.drawLine(m, f - m, m + len, f - m, corner)
                canvas.drawLine(m, f - m, m, f - m - len, corner)
                canvas.drawLine(f - m, f - m, f - m - len, f - m, corner)
                canvas.drawLine(f - m, f - m, f - m, f - m - len, corner)

                val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(220, 248, 250, 252)
                    textSize = f * 0.075f
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                }
                canvas.drawText("24FPS • ANAMORPHIC", f * 0.5f, f * 0.87f, txt)
            }

            "islamic_crescent" -> {
                val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        f * 0.5f, f * 0.5f, f * 0.44f,
                        intArrayOf(Color.argb(145, 16, 185, 129), Color.argb(0, 16, 185, 129)),
                        null, Shader.TileMode.CLAMP
                    )
                }
                canvas.drawCircle(f * 0.5f, f * 0.5f, f * 0.44f, glow)
                val goldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(0f, 0f, f, f, Color.rgb(253, 230, 138), Color.rgb(212, 175, 55), Shader.TileMode.CLAMP)
                }
                val outerCircle = Path().apply { addCircle(f * 0.48f, f * 0.50f, f * 0.32f, Path.Direction.CW) }
                val innerCut = Path().apply { addCircle(f * 0.58f, f * 0.46f, f * 0.27f, Path.Direction.CW) }
                outerCircle.op(innerCut, Path.Op.DIFFERENCE)
                canvas.drawPath(outerCircle, goldPaint)
                // 5-point star beside crescent
                val star = Path()
                val sx = f * 0.69f
                val sy = f * 0.36f
                for (i in 0 until 10) {
                    val r = if (i % 2 == 0) f * 0.085f else f * 0.036f
                    val a = (-90.0 + i * 36.0) * PI / 180.0
                    val px = sx + (r * cos(a)).toFloat()
                    val py = sy + (r * sin(a)).toFloat()
                    if (i == 0) star.moveTo(px, py) else star.lineTo(px, py)
                }
                star.close()
                canvas.drawPath(star, goldPaint)
            }

            "islamic_verse_frame" -> {
                val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(165, 6, 78, 59) }
                val rect = RectF(f * 0.06f, f * 0.24f, f * 0.94f, f * 0.76f)
                canvas.drawRoundRect(rect, f * 0.06f, f * 0.06f, bg)
                val goldStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = f * 0.022f
                    color = Color.rgb(253, 230, 138)
                }
                canvas.drawRoundRect(rect, f * 0.06f, f * 0.06f, goldStroke)
                val inner = RectF(f * 0.10f, f * 0.28f, f * 0.90f, f * 0.72f)
                goldStroke.strokeWidth = f * 0.008f
                canvas.drawRoundRect(inner, f * 0.04f, f * 0.04f, goldStroke)
                val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(253, 230, 138)
                    textSize = f * 0.11f
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
                }
                canvas.drawText("✦ سبحان الله ✦", f * 0.5f, f * 0.54f, txt)
            }

            "movie_director_slate" -> {
                val card = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(215, 11, 17, 32) }
                val rect = RectF(f * 0.08f, f * 0.20f, f * 0.92f, f * 0.80f)
                canvas.drawRoundRect(rect, f * 0.05f, f * 0.05f, card)
                val stripe = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(212, 175, 55) }
                canvas.drawRect(f * 0.08f, f * 0.20f, f * 0.92f, f * 0.33f, stripe)
                val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = f * 0.016f
                    color = Color.rgb(253, 230, 138)
                }
                canvas.drawRoundRect(rect, f * 0.05f, f * 0.05f, border)
                val hdr = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.BLACK
                    textSize = f * 0.085f
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                }
                canvas.drawText("SCENE 01 // TAKE 1", f * 0.5f, f * 0.295f, hdr)
                val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = f * 0.11f
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                canvas.drawText("HK CINEMA", f * 0.5f, f * 0.58f, txt)
            }

            "vlog_pin_tag" -> {
                val pill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(0f, 0f, f, 0f, Color.rgb(17, 26, 48), Color.rgb(30, 58, 138), Shader.TileMode.CLAMP)
                }
                val rect = RectF(f * 0.06f, f * 0.33f, f * 0.94f, f * 0.67f)
                canvas.drawRoundRect(rect, f * 0.17f, f * 0.17f, pill)
                val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = f * 0.018f
                    color = Color.rgb(245, 158, 11)
                }
                canvas.drawRoundRect(rect, f * 0.17f, f * 0.17f, stroke)
                val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = f * 0.115f
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                canvas.drawText("📍 VLOG • INDIA", f * 0.5f, f * 0.545f, txt)
            }

            "tech_circuit_hud" -> {
                val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(190, 9, 20, 40) }
                val rect = RectF(f * 0.06f, f * 0.28f, f * 0.94f, f * 0.72f)
                canvas.drawRoundRect(rect, f * 0.05f, f * 0.05f, bg)
                val cyan = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = f * 0.02f
                    color = Color.rgb(56, 189, 248)
                }
                canvas.drawRoundRect(rect, f * 0.05f, f * 0.05f, cyan)
                val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(56, 189, 248)
                    textSize = f * 0.105f
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                }
                canvas.drawText("</> TECH PRO 60FPS", f * 0.5f, f * 0.535f, txt)
            }

            "edu_formula_board" -> {
                val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(220, 15, 45, 40) }
                val rect = RectF(f * 0.06f, f * 0.28f, f * 0.94f, f * 0.72f)
                canvas.drawRoundRect(rect, f * 0.07f, f * 0.07f, bg)
                val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = f * 0.022f
                    color = Color.rgb(16, 185, 129)
                }
                canvas.drawRoundRect(rect, f * 0.07f, f * 0.07f, border)
                val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = f * 0.115f
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                canvas.drawText("★ KEY NOTE", f * 0.5f, f * 0.545f, txt)
            }

            "comic_pow_burst" -> {
                val burst = Path()
                val cx = f * 0.5f
                val cy = f * 0.5f
                for (i in 0 until 24) {
                    val r = if (i % 2 == 0) f * 0.44f else f * 0.27f
                    val a = (i * 15.0) * PI / 180.0
                    val px = cx + (r * cos(a)).toFloat()
                    val py = cy + (r * sin(a)).toFloat()
                    if (i == 0) burst.moveTo(px, py) else burst.lineTo(px, py)
                }
                burst.close()
                val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(0f, 0f, f, f, Color.rgb(250, 204, 21), Color.rgb(249, 115, 22), Shader.TileMode.CLAMP)
                }
                canvas.drawPath(burst, fill)
                val outline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = f * 0.02f
                    color = Color.BLACK
                }
                canvas.drawPath(burst, outline)
                val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.BLACK
                    textSize = f * 0.16f
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD_ITALIC)
                }
                canvas.drawText("POW!", f * 0.5f, f * 0.56f, txt)
            }

            "entertainment_marquee" -> {
                val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(0f, 0f, f, 0f, Color.rgb(190, 24, 93), Color.rgb(29, 78, 216), Shader.TileMode.CLAMP)
                }
                val rect = RectF(f * 0.05f, f * 0.30f, f * 0.95f, f * 0.70f)
                canvas.drawRoundRect(rect, f * 0.14f, f * 0.14f, bg)
                val gold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = f * 0.022f
                    color = Color.rgb(253, 230, 138)
                }
                canvas.drawRoundRect(rect, f * 0.14f, f * 0.14f, gold)
                val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(253, 230, 138)
                    textSize = f * 0.12f
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                canvas.drawText("★ SHOWTIME ★", f * 0.5f, f * 0.545f, txt)
            }

            "news_breaking_live" -> {
                val red = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(220, 38, 38) }
                val rect = RectF(f * 0.04f, f * 0.31f, f * 0.96f, f * 0.69f)
                canvas.drawRoundRect(rect, f * 0.05f, f * 0.05f, red)
                val goldBar = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(250, 204, 21) }
                canvas.drawRect(f * 0.04f, f * 0.62f, f * 0.96f, f * 0.69f, goldBar)
                val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
                canvas.drawCircle(f * 0.13f, f * 0.47f, f * 0.036f, dot)
                val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = f * 0.112f
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                canvas.drawText("LIVE • BREAKING NEWS", f * 0.54f, f * 0.515f, txt)
            }

            "news_ticker_bar" -> {
                val navy = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(15, 23, 42) }
                val rect = RectF(f * 0.03f, f * 0.34f, f * 0.97f, f * 0.66f)
                canvas.drawRoundRect(rect, f * 0.04f, f * 0.04f, navy)
                val badge = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(220, 38, 38) }
                canvas.drawRoundRect(RectF(f * 0.03f, f * 0.34f, f * 0.34f, f * 0.66f), f * 0.04f, f * 0.04f, badge)
                val tag = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = f * 0.095f
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                canvas.drawText("UPDATE", f * 0.185f, f * 0.535f, tag)
                val headline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(253, 230, 138)
                    textSize = f * 0.09f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                canvas.drawText("INDIA HEADLINES • 24x7", f * 0.38f, f * 0.535f, headline)
            }

            else -> { // neon_frame
                val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = f * 0.035f
                    shader = LinearGradient(
                        0f, 0f, f, f,
                        Color.rgb(59, 130, 246), Color.rgb(212, 175, 55),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRoundRect(
                    RectF(f * 0.06f, f * 0.06f, f * 0.94f, f * 0.94f),
                    f * 0.08f, f * 0.08f, stroke
                )
            }
        }
        return bmp
    }
}
