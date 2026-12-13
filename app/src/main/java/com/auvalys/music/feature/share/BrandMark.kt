package com.auvalys.music.feature.share

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.auvalys.music.feature.poster.WatermarkStyle
import com.auvalys.music.ui.components.drawAuvalysTile

/** Brand & configurable platform watermarks for posters and share pictures. */
object BrandMark {
    /** The app tile (dark squircle with a light rim, the white mark), [size] px. */
    fun tile(c: Canvas, left: Float, top: Float, size: Float) {
        c.save()
        c.translate(left, top)
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, androidx.compose.ui.graphics.Canvas(c), Size(size, size)) { drawAuvalysTile() }
        c.restore()
    }

    /** Draws the optional poster watermark at bottom centre (off by default in PosterDoc). */
    fun posterMark(
        c: Canvas,
        posterW: Int,
        posterH: Int,
        extraBold: Typeface,
        enabled: Boolean = false,
        style: WatermarkStyle = WatermarkStyle.SPOTIFY,
        customText: String = "",
    ) {
        if (!enabled) return
        val word = when (style) {
            WatermarkStyle.AUVALYS -> "Auvalys"
            WatermarkStyle.SPOTIFY -> "Spotify"
            WatermarkStyle.APPLE_MUSIC -> "Apple Music"
            WatermarkStyle.SOUNDCLOUD -> "SoundCloud"
            WatermarkStyle.CUSTOM -> customText.trim().ifBlank { "Studios" }
        }
        val iconSize = if (style == WatermarkStyle.SOUNDCLOUD) 70f else 54f
        val gap = 16f
        val text = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            typeface = extraBold
            textSize = 44f
            color = Gfx.withAlpha(0xFFF2F4F7.toInt(), 0.97f)
            setShadowLayer(10f, 0f, 3f, Gfx.withAlpha(Color.BLACK, 0.55f))
        }
        val tw = text.measureText(word)
        val total = iconSize + gap + tw
        val left = (posterW - total) / 2f
        val bottom = posterH - 92f
        val top = bottom - 56f

        when (style) {
            WatermarkStyle.AUVALYS -> {
                c.drawRoundRect(
                    RectF(left, top + 3f, left + iconSize, top + iconSize + 3f), 15f, 15f,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Gfx.withAlpha(Color.BLACK, 0.35f)
                        maskFilter = android.graphics.BlurMaskFilter(8f, android.graphics.BlurMaskFilter.Blur.NORMAL)
                    },
                )
                tile(c, left, top, iconSize)
            }
            WatermarkStyle.SPOTIFY -> drawSpotifyWhiteLogo(c, left, top, iconSize)
            WatermarkStyle.APPLE_MUSIC -> drawAppleMusicWhiteLogo(c, left, top, iconSize)
            WatermarkStyle.SOUNDCLOUD -> drawSoundCloudWhiteLogo(c, left, top + 4f, iconSize, 48f)
            WatermarkStyle.CUSTOM -> drawCustomNoteLogo(c, left, top, iconSize)
        }

        val fm = text.fontMetrics
        val baseline = top + 28f - (fm.ascent + fm.descent) / 2f
        c.drawText(word, left + iconSize + gap, baseline, text)
    }

    private fun drawSpotifyWhiteLogo(c: Canvas, left: Float, top: Float, size: Float) {
        val cx = left + size / 2f
        val cy = top + size / 2f
        val r = size / 2f
        val shadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Gfx.withAlpha(0xFFF2F4F7.toInt(), 0.98f)
            style = Paint.Style.FILL
            setShadowLayer(10f, 0f, 3f, Gfx.withAlpha(Color.BLACK, 0.55f))
        }
        // White circular ring + 3 crisp Spotify arcs
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Gfx.withAlpha(0xFFF2F4F7.toInt(), 0.98f)
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            setShadowLayer(8f, 0f, 2f, Gfx.withAlpha(Color.BLACK, 0.50f))
        }
        // Subtle dark fill inside white ring for contrast on any photo
        c.drawCircle(cx, cy, r * 0.94f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Gfx.withAlpha(Color.BLACK, 0.28f)
        })
        stroke.strokeWidth = size * 0.085f
        c.drawCircle(cx, cy, r * 0.92f, stroke)

        // Top arc
        stroke.strokeWidth = size * 0.105f
        val p1 = Path().apply {
            moveTo(left + size * 0.23f, top + size * 0.37f)
            quadTo(cx, top + size * 0.27f, left + size * 0.78f, top + size * 0.40f)
        }
        c.drawPath(p1, stroke)

        // Middle arc
        stroke.strokeWidth = size * 0.09f
        val p2 = Path().apply {
            moveTo(left + size * 0.27f, top + size * 0.53f)
            quadTo(cx, top + size * 0.45f, left + size * 0.74f, top + size * 0.56f)
        }
        c.drawPath(p2, stroke)

        // Bottom arc
        stroke.strokeWidth = size * 0.075f
        val p3 = Path().apply {
            moveTo(left + size * 0.31f, top + size * 0.68f)
            quadTo(cx, top + size * 0.62f, left + size * 0.69f, top + size * 0.71f)
        }
        c.drawPath(p3, stroke)
        // suppress unused
        shadow.alpha = 255
    }

    private fun drawAppleMusicWhiteLogo(c: Canvas, left: Float, top: Float, size: Float) {
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Gfx.withAlpha(0xFFF2F4F7.toInt(), 0.98f)
            style = Paint.Style.FILL
            setShadowLayer(10f, 0f, 3f, Gfx.withAlpha(Color.BLACK, 0.55f))
        }
        // Beamed eighth notes (Apple Music glyph)
        val beam = Path().apply {
            moveTo(left + size * 0.34f, top + size * 0.20f)
            lineTo(left + size * 0.84f, top + size * 0.11f)
            lineTo(left + size * 0.84f, top + size * 0.25f)
            lineTo(left + size * 0.34f, top + size * 0.34f)
            close()
        }
        c.drawPath(beam, fill)
        // Left stem & notehead
        c.drawRect(left + size * 0.34f, top + size * 0.20f, left + size * 0.43f, top + size * 0.76f, fill)
        c.drawOval(RectF(left + size * 0.16f, top + size * 0.66f, left + size * 0.43f, top + size * 0.88f), fill)
        // Right stem & notehead
        c.drawRect(left + size * 0.75f, top + size * 0.12f, left + size * 0.84f, top + size * 0.68f, fill)
        c.drawOval(RectF(left + size * 0.57f, top + size * 0.58f, left + size * 0.84f, top + size * 0.80f), fill)
    }

    private fun drawSoundCloudWhiteLogo(c: Canvas, left: Float, top: Float, width: Float, height: Float) {
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Gfx.withAlpha(0xFFF2F4F7.toInt(), 0.98f)
            style = Paint.Style.FILL
            setShadowLayer(10f, 0f, 3f, Gfx.withAlpha(Color.BLACK, 0.55f))
        }
        // Left 4 equalizer bars
        val barW = width * 0.055f
        val bars = listOf(
            0.04f to 0.35f,
            0.13f to 0.58f,
            0.22f to 0.48f,
            0.31f to 0.74f,
        )
        val bottomY = top + height * 0.90f
        for ((rx, rh) in bars) {
            val x = left + width * rx
            val h = height * rh
            c.drawRoundRect(RectF(x, bottomY - h, x + barW, bottomY), barW / 2f, barW / 2f, fill)
        }
        // Right cloud silhouette
        val cloudLeft = left + width * 0.42f
        val cloudRight = left + width * 0.96f
        c.drawRoundRect(RectF(cloudLeft, top + height * 0.44f, cloudRight, bottomY), height * 0.23f, height * 0.23f, fill)
        c.drawCircle(left + width * 0.60f, top + height * 0.44f, height * 0.32f, fill)
        c.drawCircle(left + width * 0.82f, top + height * 0.56f, height * 0.22f, fill)
    }

    private fun drawCustomNoteLogo(c: Canvas, left: Float, top: Float, size: Float) {
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Gfx.withAlpha(0xFFF2F4F7.toInt(), 0.98f)
            style = Paint.Style.FILL
            setShadowLayer(10f, 0f, 3f, Gfx.withAlpha(Color.BLACK, 0.55f))
        }
        // Single bold music note
        c.drawRect(left + size * 0.52f, top + size * 0.14f, left + size * 0.62f, top + size * 0.72f, fill)
        val flag = Path().apply {
            moveTo(left + size * 0.52f, top + size * 0.14f)
            quadTo(left + size * 0.86f, top + size * 0.22f, left + size * 0.78f, top + size * 0.44f)
            quadTo(left + size * 0.72f, top + size * 0.31f, left + size * 0.62f, top + size * 0.28f)
            close()
        }
        c.drawPath(flag, fill)
        c.drawOval(RectF(left + size * 0.26f, top + size * 0.62f, left + size * 0.62f, top + size * 0.86f), fill)
    }

    /** A footer for share pictures: the logo tile and the name, centred on [cx] with its middle at [cy]. */
    fun footer(c: Canvas, cx: Float, cy: Float, tileSize: Float, textSize: Float, bold: Typeface, color: Int = 0xFFF2F4F7.toInt()) {
        val text = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply { typeface = bold; this.textSize = textSize; this.color = color }
        val gap = tileSize * 0.28f
        val tw = text.measureText("Studios")
        val left = cx - (tileSize + gap + tw) / 2f
        tile(c, left, cy - tileSize / 2f, tileSize)
        val fm = text.fontMetrics
        c.drawText("Studios", left + tileSize + gap, cy - (fm.ascent + fm.descent) / 2f, text)
    }
}
