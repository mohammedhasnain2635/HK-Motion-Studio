package com.example.editor.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.local.TextOverlayPayload
import com.example.ui.theme.StudioFontCatalog
import kotlin.math.roundToInt

/**
 * Renders multilingual text overlays (English, Hinglish, Hindi Devanagari, Urdu Nastaliq/Ruqaa/Naskh)
 * into crisp transparent Bitmaps using Android StaticLayout so Devanagari ligatures and Urdu
 * Nastaliq shaping render identically in Compose preview and Media3 BitmapOverlay MP4 export.
 */
object BitmapTextRenderer {

    fun typefaceForKey(context: Context, fontKey: String, isBold: Boolean = true): Typeface {
        val option = StudioFontCatalog.findByKey(fontKey)
        val base = runCatching { ResourcesCompat.getFont(context, option.resId) }.getOrNull()
            ?: Typeface.DEFAULT
        return if (isBold) Typeface.create(base, Typeface.BOLD) else Typeface.create(base, Typeface.NORMAL)
    }

    fun renderCompactTextBitmap(
        context: Context,
        payload: TextOverlayPayload,
        canvasWidth: Int
    ): Bitmap {
        val safeW = canvasWidth.coerceIn(360, 2160)
        val content = payload.text.trim().ifEmpty { "HK" }

        val scaleFactor = safeW / 360f
        val textSizePx = (payload.fontSizeSp * scaleFactor).coerceIn(20f, safeW * 0.16f)
        val typeface = typefaceForKey(context, payload.fontKey, payload.isBold)

        val fillPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = payload.textColorArgb.toInt()
            textSize = textSizePx
            this.typeface = typeface
            isFakeBoldText = payload.isBold
            setShadowLayer(6f * scaleFactor, 0f, 2f * scaleFactor, 0xAA000000.toInt())
        }

        val strokePaint = TextPaint(fillPaint).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3.5f * scaleFactor
            color = payload.strokeColorArgb.toInt()
            clearShadowLayer()
        }

        val maxTextWidth = (safeW * 0.86f).toInt().coerceAtLeast(120)
        val fillLayout = StaticLayout.Builder.obtain(content, 0, content.length, fillPaint, maxTextWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setIncludePad(true)
            .build()

        val strokeLayout = StaticLayout.Builder.obtain(content, 0, content.length, strokePaint, maxTextWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setIncludePad(true)
            .build()

        var maxLineWidth = 0f
        for (i in 0 until fillLayout.lineCount) {
            maxLineWidth = maxOf(maxLineWidth, fillLayout.getLineWidth(i))
        }
        val textBoxW = maxLineWidth.coerceAtLeast(48f)
        val textBoxH = fillLayout.height.toFloat().coerceAtLeast(36f)
        val padH = 18f * scaleFactor
        val padV = 10f * scaleFactor

        val bmpW = (textBoxW + padH * 2f).roundToInt().coerceIn(64, safeW)
        val bmpH = (textBoxH + padV * 2f).roundToInt().coerceIn(48, safeW)
        val bitmap = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        if (payload.hasBackground) {
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = payload.bgColorArgb.toInt()
                style = Paint.Style.FILL
            }
            val rect = RectF(0f, 0f, bmpW.toFloat(), bmpH.toFloat())
            canvas.drawRoundRect(rect, 12f * scaleFactor, 12f * scaleFactor, bgPaint)
        }

        canvas.save()
        canvas.translate((bmpW - maxTextWidth) / 2f, padV)
        strokeLayout.draw(canvas)
        fillLayout.draw(canvas)
        canvas.restore()

        return bitmap
    }

    fun renderTextBitmap(
        context: Context,
        payload: TextOverlayPayload,
        canvasWidth: Int,
        canvasHeight: Int
    ): Bitmap {
        val safeW = canvasWidth.coerceIn(360, 2160)
        val safeH = canvasHeight.coerceIn(360, 3840)
        val bitmap = Bitmap.createBitmap(safeW, safeH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val content = payload.text.trim()
        if (content.isEmpty()) return bitmap

        val scaleFactor = safeW / 360f
        val textSizePx = (payload.fontSizeSp * scaleFactor).coerceIn(20f, safeW * 0.16f)
        val typeface = typefaceForKey(context, payload.fontKey, payload.isBold)

        val fillPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = payload.textColorArgb.toInt()
            textSize = textSizePx
            this.typeface = typeface
            isFakeBoldText = payload.isBold
            setShadowLayer(6f * scaleFactor, 0f, 2f * scaleFactor, 0xAA000000.toInt())
        }

        val strokePaint = TextPaint(fillPaint).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3.5f * scaleFactor
            color = payload.strokeColorArgb.toInt()
            clearShadowLayer()
        }

        val maxTextWidth = (safeW * 0.84f).toInt().coerceAtLeast(100)
        val fillLayout = StaticLayout.Builder.obtain(content, 0, content.length, fillPaint, maxTextWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setIncludePad(false)
            .build()

        val strokeLayout = StaticLayout.Builder.obtain(content, 0, content.length, strokePaint, maxTextWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setIncludePad(false)
            .build()

        var maxLineWidth = 0f
        for (i in 0 until fillLayout.lineCount) {
            maxLineWidth = maxOf(maxLineWidth, fillLayout.getLineWidth(i))
        }
        val textBoxW = maxLineWidth.coerceAtLeast(40f)
        val textBoxH = fillLayout.height.toFloat().coerceAtLeast(30f)

        val centerX = safeW * payload.posX.coerceIn(0.15f, 0.85f)
        val centerY = safeH * payload.posY.coerceIn(0.10f, 0.90f)
        val padH = 14f * scaleFactor
        val padV = 8f * scaleFactor

        if (payload.hasBackground) {
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = payload.bgColorArgb.toInt()
                style = Paint.Style.FILL
            }
            val rect = RectF(
                centerX - textBoxW / 2f - padH,
                centerY - textBoxH / 2f - padV,
                centerX + textBoxW / 2f + padH,
                centerY + textBoxH / 2f + padV
            )
            canvas.drawRoundRect(rect, 10f * scaleFactor, 10f * scaleFactor, bgPaint)
        }

        canvas.save()
        canvas.translate(centerX - maxTextWidth / 2f, centerY - textBoxH / 2f)
        strokeLayout.draw(canvas)
        fillLayout.draw(canvas)
        canvas.restore()

        return bitmap
    }
}
