package com.easycd.nyamnyam.core.ui.map

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.core.content.ContextCompat
import androidx.core.graphics.createBitmap
import com.easycd.nyamnyam.core.ui.category.style
import com.easycd.nyamnyam.domain.model.Category

/**
 * 지도 회사의 마커는 그림(Bitmap)을 받으므로 음식 종류 핀을 그림으로 그린다. 지도 회사를 바꿔도 이 그림은 그대로 쓴다.
 * 겹친 핀은 오른쪽 위에 +2처럼 몇 곳인지 붙인다. 고른 핀은 1.3배로 그린다.
 */
object PinBitmaps {
    private const val PIN_W_DP = 32f
    private const val PIN_H_DP = 38f
    private const val BADGE_ROOM_DP = 14f
    private val cache = HashMap<String, Bitmap>()

    fun create(
        context: Context,
        category: Category,
        count: Int = 1,
        scale: Float = 1f,
    ): Bitmap {
        val key = "${category.key}:$count:$scale"
        return cache.getOrPut(key) { draw(context, category, count, scale) }
    }

    private fun draw(
        context: Context,
        category: Category,
        count: Int,
        scale: Float,
    ): Bitmap {
        val d = context.resources.displayMetrics.density * scale
        val room = if (count > 1) BADGE_ROOM_DP * d else 0f
        val pinW = PIN_W_DP * d
        val pinH = PIN_H_DP * d
        val bitmap = createBitmap((pinW + room).toInt(), (pinH + room / 2).toInt())
        val canvas = Canvas(bitmap)
        val drawable = requireNotNull(ContextCompat.getDrawable(context, category.style().pin))
        drawable.setBounds(0, (room / 2).toInt(), pinW.toInt(), (pinH + room / 2).toInt())
        drawable.draw(canvas)
        if (count > 1) drawBadge(canvas, "+$count", pinW - 6 * d, 0f, d)
        return bitmap
    }

    private fun drawBadge(
        canvas: Canvas,
        text: String,
        left: Float,
        top: Float,
        d: Float,
    ) {
        val textPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = BADGE_TEXT
                textSize = 10.5f * d
                typeface = Typeface.DEFAULT_BOLD
            }
        val width = textPaint.measureText(text) + 10 * d
        val rect = RectF(left, top, left + width.coerceAtLeast(22 * d), top + 18 * d)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = BADGE_FILL }
        val edge =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = BADGE_TEXT
                style = Paint.Style.STROKE
                strokeWidth = 1.5f * d
            }
        canvas.drawRoundRect(rect, 9 * d, 9 * d, fill)
        canvas.drawRoundRect(rect, 9 * d, 9 * d, edge)
        val baseline = rect.centerY() - (textPaint.descent() + textPaint.ascent()) / 2
        canvas.drawText(text, rect.centerX() - textPaint.measureText(text) / 2, baseline, textPaint)
    }

    /** 배지 색은 지도 위에서 늘 같은 진한 갈색과 흰색이다(화면설계서 '지도 핀'). */
    private const val BADGE_FILL = 0xFF2A1C12.toInt()
    private const val BADGE_TEXT = 0xFFFFFFFF.toInt()
}

/** 네이버 지도 키가 있는지. 없으면 지도 자리에 안내를 띄운다. app이 채운다. */
val LocalMapAvailable = staticCompositionLocalOf { false }
