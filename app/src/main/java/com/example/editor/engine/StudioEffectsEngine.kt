package com.example.editor.engine

import android.content.Context
import android.opengl.GLES20
import androidx.annotation.OptIn
import androidx.compose.ui.graphics.ColorMatrix
import androidx.media3.common.Effect
import androidx.media3.common.VideoFrameProcessingException
import androidx.media3.common.util.GlProgram
import androidx.media3.common.util.GlUtil
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BaseGlShaderProgram
import androidx.media3.effect.Brightness
import androidx.media3.effect.Contrast
import androidx.media3.effect.GaussianBlur
import androidx.media3.effect.GaussianBlurWithFrameOverlaid
import androidx.media3.effect.GlEffect
import androidx.media3.effect.GlShaderProgram
import androidx.media3.effect.HslAdjustment
import androidx.media3.effect.RgbAdjustment
import androidx.media3.effect.RgbFilter
import com.example.data.local.ClipVisualEffects
import kotlin.math.abs

/**
 * Builds real Media3 GPU video Effect chains applied consistently in both:
 * 1) ExoPlayer live playback preview (`exoPlayer.setVideoEffects(...)`)
 * 2) Media3 Transformer MP4 export (`EditedMediaItem.setEffects(...)`)
 */
@OptIn(UnstableApi::class)
object StudioEffectsEngine {

    fun buildEffectsForVisualEffects(fx: ClipVisualEffects): List<Effect> {
        if (!fx.hasAnyEffect) return emptyList()
        val list = mutableListOf<Effect>()
        val preset = StudioFilterCatalog.findById(fx.filterId)
        val fScale = fx.filterIntensity.coerceIn(0f, 1f)

        // 1. Grayscale preset (if selected)
        if (preset.isGrayscale && fScale > 0.1f) {
            list.add(RgbFilter.createGrayscaleFilter())
        }

        // 2. Color grade: RGB warmth/tint + Brightness + Contrast + HSL saturation
        val redScale = lerp(1f, preset.redScale, fScale) + (fx.warmth * 0.28f)
        val greenScale = lerp(1f, preset.greenScale, fScale)
        val blueScale = lerp(1f, preset.blueScale, fScale) - (fx.warmth * 0.28f)
        if (abs(redScale - 1f) > 0.01f || abs(greenScale - 1f) > 0.01f || abs(blueScale - 1f) > 0.01f) {
            list.add(
                RgbAdjustment.Builder()
                    .setRedScale(redScale.coerceIn(0.4f, 1.8f))
                    .setGreenScale(greenScale.coerceIn(0.4f, 1.8f))
                    .setBlueScale(blueScale.coerceIn(0.4f, 1.8f))
                    .build()
            )
        }

        val brightnessTotal = ((preset.brightnessDelta * fScale) + fx.brightness).coerceIn(-0.6f, 0.6f)
        if (abs(brightnessTotal) > 0.015f) {
            list.add(Brightness(brightnessTotal))
        }

        val contrastTotal = ((preset.contrastDelta * fScale) + fx.contrast).coerceIn(-0.6f, 0.6f)
        if (abs(contrastTotal) > 0.015f) {
            list.add(Contrast(contrastTotal))
        }

        val hueDeg = preset.hueDeg * fScale
        val satAdj = ((preset.saturationAdjust * fScale) + (fx.saturation * 100f)).coerceIn(-99f, 99f)
        val lightAdj = (preset.lightnessAdjust * fScale).coerceIn(-99f, 99f)
        if (abs(hueDeg) > 1f || abs(satAdj) > 1.5f || abs(lightAdj) > 1.5f) {
            list.add(
                HslAdjustment.Builder()
                    .adjustHue(hueDeg)
                    .adjustSaturation(satAdj)
                    .adjustLightness(lightAdj)
                    .build()
            )
        }

        // 3. Custom OpenGL ES 2.0 Shader for Face Retouch (skin smooth, brighten, rosy glow, eye clarity),
        //    Portrait Bokeh Background Blur, Vignette & RGB Glitch FX
        val usePortraitBokeh = fx.blurMode == "portrait_bokeh" && fx.blurIntensity > 0.02f
        val portraitBlurAmt = if (usePortraitBokeh) fx.blurIntensity.coerceIn(0f, 1f) else 0f
        val vignetteAmt = maxOf(fx.vignette, preset.vignette * fScale).coerceIn(0f, 1f)
        val glitchAmt = (preset.glitchStrength * fScale).coerceIn(0f, 1f)

        val needsCustomGlShader =
            fx.faceSmooth > 0.01f ||
                fx.faceBrighten > 0.01f ||
                fx.faceRosy > 0.01f ||
                fx.faceClarity > 0.01f ||
                portraitBlurAmt > 0.01f ||
                vignetteAmt > 0.01f ||
                glitchAmt > 0.01f

        if (needsCustomGlShader) {
            list.add(
                StudioBeautyBokehGlEffect(
                    faceSmooth = fx.faceSmooth.coerceIn(0f, 1f),
                    faceBrighten = fx.faceBrighten.coerceIn(0f, 1f),
                    faceRosy = fx.faceRosy.coerceIn(0f, 1f),
                    faceClarity = fx.faceClarity.coerceIn(0f, 1f),
                    portraitBlur = portraitBlurAmt,
                    blurFocusRadius = fx.blurFocusRadius.coerceIn(0.18f, 0.78f),
                    vignette = vignetteAmt,
                    glitchStrength = glitchAmt
                )
            )
        }

        // 4. Media3 Separable Gaussian Background Blur modes (Reels Canvas Backdrop or Soft Gaussian)
        if (fx.blurIntensity > 0.02f) {
            val sigma = (fx.blurIntensity.coerceIn(0f, 1f) * 18f).coerceIn(1f, 18f)
            when (fx.blurMode) {
                "reels_backdrop" -> list.add(GaussianBlurWithFrameOverlaid(sigma, 2.0f, 0.84f, 0.84f))
                "gaussian_soft" -> list.add(GaussianBlur(sigma))
            }
        }

        // 5. Movie Transitions, Ken Burns / Dolly Motion, and 2.39:1 Cinema Letterbox
        if (fx.transitionIn != "none" || fx.motionPreset != "none" || fx.cinemaLetterbox) {
            list.add(
                CinemaMotionTransitionGlEffect(
                    transitionIn = fx.transitionIn,
                    transitionDurationMs = fx.transitionDurationMs.coerceIn(250L, 2000L),
                    motionPreset = fx.motionPreset,
                    cinemaLetterbox = fx.cinemaLetterbox
                )
            )
        }

        return list
    }

    fun buildChromaKeyEffect(chromaColor: String, similarity: Float): Effect? {
        if (chromaColor != "green" && chromaColor != "blue") return null
        return ChromaKeyGlEffect(chromaColor = chromaColor, similarity = similarity.coerceIn(0.1f, 0.75f))
    }

    /**
     * Compose ColorMatrix approximation for live Photo/Image clip preview in the canvas
     * (Media3 Transformer applies the full GPU shader pipeline during MP4 export).
     */
    fun buildComposeColorMatrix(fx: ClipVisualEffects): ColorMatrix {
        val preset = StudioFilterCatalog.findById(fx.filterId)
        val fScale = fx.filterIntensity.coerceIn(0f, 1f)
        val matrix = ColorMatrix()

        if (preset.isGrayscale && fScale > 0.1f) {
            val sat = (1f - fScale).coerceIn(0f, 1f)
            matrix.setToSaturation(sat)
        } else {
            val satFactor = (1f + (preset.saturationAdjust * fScale / 100f) + fx.saturation).coerceIn(0f, 2.2f)
            if (abs(satFactor - 1f) > 0.01f) {
                matrix.setToSaturation(satFactor)
            }
        }

        val r = (lerp(1f, preset.redScale, fScale) + fx.warmth * 0.25f + fx.faceRosy * 0.08f).coerceIn(0.4f, 1.8f)
        val g = lerp(1f, preset.greenScale, fScale).coerceIn(0.4f, 1.8f)
        val b = (lerp(1f, preset.blueScale, fScale) - fx.warmth * 0.25f).coerceIn(0.4f, 1.8f)
        val contrast = (1f + preset.contrastDelta * fScale + fx.contrast + fx.faceClarity * 0.12f).coerceIn(0.4f, 1.8f)
        val brightnessOffset = ((preset.brightnessDelta * fScale + fx.brightness + fx.faceBrighten * 0.24f) * 255f)
            .coerceIn(-120f, 120f)
        val shift = (1f - contrast) * 127.5f + brightnessOffset

        val scaleAndBias = ColorMatrix(
            floatArrayOf(
                r * contrast, 0f, 0f, 0f, shift,
                0f, g * contrast, 0f, 0f, shift,
                0f, 0f, b * contrast, 0f, shift,
                0f, 0f, 0f, 1f, 0f
            )
        )
        matrix.timesAssign(scaleAndBias)
        return matrix
    }

    private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t
}

@UnstableApi
private class StudioBeautyBokehGlEffect(
    private val faceSmooth: Float,
    private val faceBrighten: Float,
    private val faceRosy: Float,
    private val faceClarity: Float,
    private val portraitBlur: Float,
    private val blurFocusRadius: Float,
    private val vignette: Float,
    private val glitchStrength: Float
) : GlEffect {

    override fun toGlShaderProgram(context: Context, useHdr: Boolean): GlShaderProgram {
        return StudioBeautyBokehShaderProgram(
            useHdr = useHdr,
            faceSmooth = faceSmooth,
            faceBrighten = faceBrighten,
            faceRosy = faceRosy,
            faceClarity = faceClarity,
            portraitBlur = portraitBlur,
            blurFocusRadius = blurFocusRadius,
            vignette = vignette,
            glitchStrength = glitchStrength
        )
    }

    override fun isNoOp(inputWidth: Int, inputHeight: Int): Boolean {
        return faceSmooth <= 0.01f &&
            faceBrighten <= 0.01f &&
            faceRosy <= 0.01f &&
            faceClarity <= 0.01f &&
            portraitBlur <= 0.01f &&
            vignette <= 0.01f &&
            glitchStrength <= 0.01f
    }
}

@UnstableApi
private class StudioBeautyBokehShaderProgram(
    useHdr: Boolean,
    private val faceSmooth: Float,
    private val faceBrighten: Float,
    private val faceRosy: Float,
    private val faceClarity: Float,
    private val portraitBlur: Float,
    private val blurFocusRadius: Float,
    private val vignette: Float,
    private val glitchStrength: Float
) : BaseGlShaderProgram(useHdr, /* texturePoolCapacity = */ 1) {

    private val glProgram: GlProgram
    private var texWidth: Int = 1080
    private var texHeight: Int = 1920

    init {
        try {
            glProgram = GlProgram(VERTEX_SHADER, FRAGMENT_SHADER).apply {
                setBufferAttribute(
                    "aFramePosition",
                    GlUtil.getNormalizedCoordinateBounds(),
                    GlUtil.HOMOGENEOUS_COORDINATE_VECTOR_SIZE
                )
            }
        } catch (e: Exception) {
            throw VideoFrameProcessingException(e)
        }
    }

    override fun configure(inputWidth: Int, inputHeight: Int): Size {
        texWidth = inputWidth.coerceAtLeast(1)
        texHeight = inputHeight.coerceAtLeast(1)
        return Size(texWidth, texHeight)
    }

    override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
        try {
            glProgram.use()
            glProgram.setSamplerTexIdUniform("uTexSampler", inputTexId, 0)
            glProgram.setFloatsUniform(
                "uTexelSize",
                floatArrayOf(1f / texWidth.toFloat(), 1f / texHeight.toFloat())
            )
            glProgram.setFloatUniform("uFaceSmooth", faceSmooth)
            glProgram.setFloatUniform("uFaceBrighten", faceBrighten)
            glProgram.setFloatUniform("uFaceRosy", faceRosy)
            glProgram.setFloatUniform("uFaceClarity", faceClarity)
            glProgram.setFloatUniform("uPortraitBlur", portraitBlur)
            glProgram.setFloatUniform("uFocusRadius", blurFocusRadius)
            glProgram.setFloatUniform("uVignette", vignette)
            glProgram.setFloatUniform("uGlitchStrength", glitchStrength)
            glProgram.setFloatUniform("uTimeSec", (presentationTimeUs % 60_000_000L) / 1_000_000f)
            glProgram.bindAttributesAndUniforms()
            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        } catch (e: Exception) {
            throw VideoFrameProcessingException(e, presentationTimeUs)
        }
    }

    override fun release() {
        super.release()
        try {
            glProgram.delete()
        } catch (e: Exception) {
            throw VideoFrameProcessingException(e)
        }
    }

    companion object {
        private const val VERTEX_SHADER = """
            attribute vec4 aFramePosition;
            varying vec2 vTexCoords;
            void main() {
                gl_Position = aFramePosition;
                vTexCoords = (aFramePosition.xy + 1.0) * 0.5;
            }
        """

        private const val FRAGMENT_SHADER = """
            precision mediump float;
            varying vec2 vTexCoords;
            uniform sampler2D uTexSampler;
            uniform vec2 uTexelSize;
            uniform float uFaceSmooth;
            uniform float uFaceBrighten;
            uniform float uFaceRosy;
            uniform float uFaceClarity;
            uniform float uPortraitBlur;
            uniform float uFocusRadius;
            uniform float uVignette;
            uniform float uGlitchStrength;
            uniform float uTimeSec;

            vec4 sampleClamped(vec2 uv) {
                return texture2D(uTexSampler, clamp(uv, vec2(0.001), vec2(0.999)));
            }

            void main() {
                vec2 uv = vTexCoords;
                vec4 center = sampleClamped(uv);
                vec3 color = center.rgb;

                // 1. Animated RGB Chromatic Glitch FX
                if (uGlitchStrength > 0.01) {
                    float wave = sin(uv.y * 42.0 + uTimeSec * 14.0);
                    float burst = step(0.45, abs(sin(uTimeSec * 5.0))) * 0.008 * uGlitchStrength;
                    float shift = (0.004 * wave * uGlitchStrength) + burst;
                    float rShift = sampleClamped(uv + vec2(shift, 0.0)).r;
                    float bShift = sampleClamped(uv - vec2(shift, 0.0)).b;
                    color = vec3(rShift, color.g, bShift);
                }

                // 2. Portrait Background Bokeh Blur (keeps center/upper-center subject sharp)
                if (uPortraitBlur > 0.01) {
                    vec2 focusCenter = vec2(0.5, 0.45);
                    vec2 delta = (uv - focusCenter) * vec2(1.0, 0.85);
                    float dist = length(delta);
                    float blurMask = smoothstep(uFocusRadius * 0.65, uFocusRadius + 0.28, dist);
                    float radiusPx = (2.5 + uPortraitBlur * 11.0) * blurMask;

                    if (radiusPx > 0.4) {
                        vec2 step1 = uTexelSize * radiusPx;
                        vec2 step2 = step1 * 1.85;
                        vec3 blurSum = color;
                        blurSum += sampleClamped(uv + vec2(step1.x, 0.0)).rgb;
                        blurSum += sampleClamped(uv - vec2(step1.x, 0.0)).rgb;
                        blurSum += sampleClamped(uv + vec2(0.0, step1.y)).rgb;
                        blurSum += sampleClamped(uv - vec2(0.0, step1.y)).rgb;
                        blurSum += sampleClamped(uv + vec2(step2.x, step2.y)).rgb;
                        blurSum += sampleClamped(uv + vec2(-step2.x, step2.y)).rgb;
                        blurSum += sampleClamped(uv + vec2(step2.x, -step2.y)).rgb;
                        blurSum += sampleClamped(uv + vec2(-step2.x, -step2.y)).rgb;
                        color = mix(color, blurSum / 9.0, clamp(blurMask * 0.96, 0.0, 1.0));
                    }
                }

                // 3. Face Retouch: Edge-Preserving Bilateral Skin Smooth
                if (uFaceSmooth > 0.01) {
                    vec2 sOff = uTexelSize * (1.8 + uFaceSmooth * 2.2);
                    vec3 n1 = sampleClamped(uv + vec2(sOff.x, sOff.y)).rgb;
                    vec3 n2 = sampleClamped(uv + vec2(-sOff.x, sOff.y)).rgb;
                    vec3 n3 = sampleClamped(uv + vec2(sOff.x, -sOff.y)).rgb;
                    vec3 n4 = sampleClamped(uv + vec2(-sOff.x, -sOff.y)).rgb;

                    float w1 = exp(-dot(n1 - color, n1 - color) * 28.0);
                    float w2 = exp(-dot(n2 - color, n2 - color) * 28.0);
                    float w3 = exp(-dot(n3 - color, n3 - color) * 28.0);
                    float w4 = exp(-dot(n4 - color, n4 - color) * 28.0);
                    float wSum = 1.0 + w1 + w2 + w3 + w4;
                    vec3 smoothed = (color + n1 * w1 + n2 * w2 + n3 * w3 + n4 * w4) / wSum;
                    color = mix(color, smoothed, uFaceSmooth * 0.85);
                }

                // 4. Face Clarity (High-pass crisp eyes/detail)
                if (uFaceClarity > 0.01) {
                    vec2 cOff = uTexelSize * 1.3;
                    vec3 avgN = (
                        sampleClamped(uv + vec2(cOff.x, 0.0)).rgb +
                        sampleClamped(uv - vec2(cOff.x, 0.0)).rgb +
                        sampleClamped(uv + vec2(0.0, cOff.y)).rgb +
                        sampleClamped(uv - vec2(0.0, cOff.y)).rgb
                    ) * 0.25;
                    vec3 highPass = color - avgN;
                    color = clamp(color + highPass * (uFaceClarity * 0.75), 0.0, 1.0);
                }

                // 5. Face Brighten & Warm Rosy Skin Glow
                if (uFaceBrighten > 0.01) {
                    float lift = uFaceBrighten * 0.22;
                    color = clamp(color + lift * (1.0 - color * 0.65), 0.0, 1.0);
                }
                if (uFaceRosy > 0.01) {
                    float skinMask = clamp((color.r - color.b) * 2.5 + 0.35, 0.2, 1.0);
                    vec3 rosyTint = vec3(color.r + uFaceRosy * 0.075, color.g + uFaceRosy * 0.015, color.b + uFaceRosy * 0.01);
                    color = clamp(mix(color, rosyTint, skinMask), 0.0, 1.0);
                }

                // 6. Cinematic Vignette
                if (uVignette > 0.01) {
                    float d = distance(uv, vec2(0.5, 0.5));
                    float vig = smoothstep(0.32, 0.82, d) * (uVignette * 0.68);
                    color *= clamp(1.0 - vig, 0.15, 1.0);
                }

                gl_FragColor = vec4(clamp(color, 0.0, 1.0), center.a);
            }
        """
    }
}

@UnstableApi
private class CinemaMotionTransitionGlEffect(
    private val transitionIn: String,
    private val transitionDurationMs: Long,
    private val motionPreset: String,
    private val cinemaLetterbox: Boolean
) : GlEffect {

    override fun toGlShaderProgram(context: Context, useHdr: Boolean): GlShaderProgram {
        return CinemaMotionShaderProgram(
            useHdr = useHdr,
            transitionIn = transitionIn,
            transitionDurationMs = transitionDurationMs,
            motionPreset = motionPreset,
            cinemaLetterbox = cinemaLetterbox
        )
    }

    override fun isNoOp(inputWidth: Int, inputHeight: Int): Boolean {
        return transitionIn == "none" && motionPreset == "none" && !cinemaLetterbox
    }
}

@UnstableApi
private class CinemaMotionShaderProgram(
    useHdr: Boolean,
    transitionIn: String,
    private val transitionDurationMs: Long,
    motionPreset: String,
    private val cinemaLetterbox: Boolean
) : BaseGlShaderProgram(useHdr, 1) {

    private val glProgram: GlProgram
    private val transMode: Int = when (transitionIn) {
        "fade_black" -> 1
        "zoom_in" -> 2
        "slide_left" -> 3
        "glitch_cut" -> 4
        "flash_white" -> 5
        else -> 0
    }
    private val motionMode: Int = when (motionPreset) {
        "ken_burns_in" -> 1
        "ken_burns_out" -> 2
        "cinematic_pan" -> 3
        "pulse_beat" -> 4
        "shake_impact" -> 5
        else -> 0
    }
    private var firstPtsUs: Long = -1L

    init {
        try {
            glProgram = GlProgram(VERTEX_SHADER, FRAGMENT_SHADER).apply {
                setBufferAttribute(
                    "aFramePosition",
                    GlUtil.getNormalizedCoordinateBounds(),
                    GlUtil.HOMOGENEOUS_COORDINATE_VECTOR_SIZE
                )
            }
        } catch (e: Exception) {
            throw VideoFrameProcessingException(e)
        }
    }

    override fun configure(inputWidth: Int, inputHeight: Int): Size =
        Size(inputWidth.coerceAtLeast(1), inputHeight.coerceAtLeast(1))

    override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
        if (firstPtsUs < 0L) firstPtsUs = presentationTimeUs
        val elapsedMs = ((presentationTimeUs - firstPtsUs).coerceAtLeast(0L) / 1000L).toFloat()
        val transProg = (elapsedMs / transitionDurationMs.toFloat().coerceAtLeast(250f)).coerceIn(0f, 1f)
        val timeSec = elapsedMs / 1000f

        try {
            glProgram.use()
            glProgram.setSamplerTexIdUniform("uTexSampler", inputTexId, 0)
            glProgram.setFloatUniform("uTransMode", transMode.toFloat())
            glProgram.setFloatUniform("uTransProgress", transProg)
            glProgram.setFloatUniform("uMotionMode", motionMode.toFloat())
            glProgram.setFloatUniform("uTimeSec", timeSec)
            glProgram.setFloatUniform("uLetterbox", if (cinemaLetterbox) 1f else 0f)
            glProgram.bindAttributesAndUniforms()
            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        } catch (e: Exception) {
            throw VideoFrameProcessingException(e, presentationTimeUs)
        }
    }

    override fun release() {
        super.release()
        runCatching { glProgram.delete() }
    }

    companion object {
        private const val VERTEX_SHADER = """
            attribute vec4 aFramePosition;
            varying vec2 vTexCoords;
            void main() {
                gl_Position = aFramePosition;
                vTexCoords = (aFramePosition.xy + 1.0) * 0.5;
            }
        """

        private const val FRAGMENT_SHADER = """
            precision mediump float;
            varying vec2 vTexCoords;
            uniform sampler2D uTexSampler;
            uniform float uTransMode;
            uniform float uTransProgress;
            uniform float uMotionMode;
            uniform float uTimeSec;
            uniform float uLetterbox;

            vec4 sampleClamped(vec2 uv) {
                return texture2D(uTexSampler, clamp(uv, vec2(0.001), vec2(0.999)));
            }

            void main() {
                vec2 uv = vTexCoords;

                // 1. Camera Motion / Ken Burns
                float scale = 1.0;
                vec2 pan = vec2(0.0);
                if (uMotionMode > 0.5 && uMotionMode < 1.5) {
                    // ken_burns_in
                    scale = 1.0 + clamp(uTimeSec * 0.035, 0.0, 0.24);
                } else if (uMotionMode > 1.5 && uMotionMode < 2.5) {
                    // ken_burns_out
                    scale = 1.24 - clamp(uTimeSec * 0.035, 0.0, 0.24);
                } else if (uMotionMode > 2.5 && uMotionMode < 3.5) {
                    // cinematic_pan
                    scale = 1.12;
                    pan.x = (clamp(uTimeSec * 0.025, 0.0, 1.0) - 0.5) * 0.09;
                } else if (uMotionMode > 3.5 && uMotionMode < 4.5) {
                    // pulse_beat
                    scale = 1.04 + 0.045 * abs(sin(uTimeSec * 4.4));
                } else if (uMotionMode > 4.5) {
                    // shake_impact
                    scale = 1.06;
                    pan.x = sin(uTimeSec * 34.0) * 0.012;
                    pan.y = cos(uTimeSec * 29.0) * 0.010;
                }

                // 2. Movie Transition UV Transform
                float t = clamp(uTransProgress, 0.0, 1.0);
                float invT = 1.0 - t;
                if (uTransMode > 1.5 && uTransMode < 2.5) {
                    // zoom_in
                    scale *= (1.0 + invT * 0.55);
                } else if (uTransMode > 2.5 && uTransMode < 3.5) {
                    // slide_left
                    uv.x = fract(uv.x + invT * 0.85);
                }

                vec2 finalUv = ((uv - vec2(0.5)) / scale) + vec2(0.5) + pan;
                vec4 col = sampleClamped(finalUv);

                if (uTransMode > 0.5 && uTransMode < 1.5) {
                    // fade_black
                    col.rgb *= smoothstep(0.0, 1.0, t);
                } else if (uTransMode > 3.5 && uTransMode < 4.5 && t < 0.99) {
                    // glitch_cut
                    float split = 0.018 * invT;
                    col.r = sampleClamped(finalUv + vec2(split, 0.0)).r;
                    col.b = sampleClamped(finalUv - vec2(split, 0.0)).b;
                } else if (uTransMode > 4.5 && t < 0.99) {
                    // flash_white
                    col.rgb = mix(col.rgb, vec3(1.0), invT * 0.9);
                }

                // 3. 2.39:1 Anamorphic Cinema Letterbox Bars
                if (uLetterbox > 0.5) {
                    if (vTexCoords.y < 0.115 || vTexCoords.y > 0.885) {
                        col.rgb = vec3(0.0);
                    }
                }

                gl_FragColor = col;
            }
        """
    }
}

@UnstableApi
private class ChromaKeyGlEffect(
    private val chromaColor: String,
    private val similarity: Float
) : GlEffect {

    override fun toGlShaderProgram(context: Context, useHdr: Boolean): GlShaderProgram {
        return ChromaKeyShaderProgram(
            useHdr = useHdr,
            isGreen = chromaColor == "green",
            similarity = similarity
        )
    }

    override fun isNoOp(inputWidth: Int, inputHeight: Int): Boolean = false
}

@UnstableApi
private class ChromaKeyShaderProgram(
    useHdr: Boolean,
    private val isGreen: Boolean,
    private val similarity: Float
) : BaseGlShaderProgram(useHdr, 1) {

    private val glProgram: GlProgram

    init {
        try {
            glProgram = GlProgram(VERTEX_SHADER, FRAGMENT_SHADER).apply {
                setBufferAttribute(
                    "aFramePosition",
                    GlUtil.getNormalizedCoordinateBounds(),
                    GlUtil.HOMOGENEOUS_COORDINATE_VECTOR_SIZE
                )
            }
        } catch (e: Exception) {
            throw VideoFrameProcessingException(e)
        }
    }

    override fun configure(inputWidth: Int, inputHeight: Int): Size =
        Size(inputWidth.coerceAtLeast(1), inputHeight.coerceAtLeast(1))

    override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
        try {
            glProgram.use()
            glProgram.setSamplerTexIdUniform("uTexSampler", inputTexId, 0)
            glProgram.setFloatUniform("uIsGreen", if (isGreen) 1f else 0f)
            glProgram.setFloatUniform("uThreshold", similarity.coerceIn(0.1f, 0.75f))
            glProgram.bindAttributesAndUniforms()
            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        } catch (e: Exception) {
            throw VideoFrameProcessingException(e, presentationTimeUs)
        }
    }

    override fun release() {
        super.release()
        runCatching { glProgram.delete() }
    }

    companion object {
        private const val VERTEX_SHADER = """
            attribute vec4 aFramePosition;
            varying vec2 vTexCoords;
            void main() {
                gl_Position = aFramePosition;
                vTexCoords = (aFramePosition.xy + 1.0) * 0.5;
            }
        """

        private const val FRAGMENT_SHADER = """
            precision mediump float;
            varying vec2 vTexCoords;
            uniform sampler2D uTexSampler;
            uniform float uIsGreen;
            uniform float uThreshold;

            void main() {
                vec4 col = texture2D(uTexSampler, clamp(vTexCoords, vec2(0.001), vec2(0.999)));
                float dom = uIsGreen > 0.5 ? (col.g - max(col.r, col.b)) : (col.b - max(col.r, col.g));
                float alpha = 1.0 - smoothstep(uThreshold * 0.25, uThreshold * 0.85, dom);
                gl_FragColor = vec4(col.rgb * alpha, col.a * alpha);
            }
        """
    }
}

