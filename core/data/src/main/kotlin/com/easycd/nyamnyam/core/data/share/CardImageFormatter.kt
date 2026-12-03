package com.easycd.nyamnyam.core.data.share

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.text.TextUtils
import androidx.core.graphics.createBitmap
import com.easycd.nyamnyam.core.data.photo.PhotoFiles
import com.easycd.nyamnyam.domain.common.AppError
import com.easycd.nyamnyam.domain.common.Outcome
import com.easycd.nyamnyam.domain.model.Place
import com.easycd.nyamnyam.domain.model.ShareContent
import com.easycd.nyamnyam.domain.port.ShareFormatter
import com.easycd.nyamnyam.domain.port.ShareIds
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import javax.inject.Inject

/**
 * 카드 이미지: 사진, 이름, 평균, 주소, 운영시간(적은 곳만)을 담은 그림. 여러 곳이어도 세로로 긴 한 장으로 그린다(기술서 12장).
 * 50곳일 때도 너무 커지지 않도록 너비 1080px로 그리고 JPEG로 저장한다.
 */
class CardImageFormatter
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val texts: ShareTexts,
        private val photos: PhotoFiles,
    ) : ShareFormatter {
        override val id: String = ShareIds.FORMAT_CARD_IMAGE

        override suspend fun format(places: List<Place>): Outcome<ShareContent> =
            withContext(Dispatchers.IO) {
                try {
                    val bitmap = draw(places)
                    val dir = File(context.cacheDir, "share").apply { mkdirs() }
                    // 미리보기 그림이 예전 것으로 남지 않게 만들 때마다 새 이름을 쓰고 지난 그림은 지운다.
                    dir.listFiles().orEmpty().forEach { it.delete() }
                    val file = File(dir, "nyamnyam_card_${System.currentTimeMillis()}.jpg")
                    file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 88, it) }
                    bitmap.recycle()
                    Outcome.Ok(ShareContent.Image(file.absolutePath))
                } catch (e: IOException) {
                    Outcome.Fail(
                        AppError.StorageFull.takeIf { e.message?.contains("ENOSPC") == true } ?: AppError.Unknown(e),
                    )
                } catch (e: OutOfMemoryError) {
                    Outcome.Fail(AppError.Unknown(e))
                }
            }

        private fun draw(places: List<Place>): Bitmap {
            val height = PAD * 2 + HEADER + places.sumOf(::rowHeight)
            val bitmap = createBitmap(WIDTH, height)
            val canvas = Canvas(bitmap)
            canvas.drawColor(BG)
            canvas.drawText(
                texts.header(places.size),
                PAD.toFloat(),
                (PAD + 70).toFloat(),
                paint(56f, INK, bold = true),
            )
            var top = PAD + HEADER
            places.forEach { place ->
                drawRow(canvas, place, top)
                top += rowHeight(place)
            }
            return bitmap
        }

        /** 운영시간을 적은 곳은 카드가 한 줄만큼 길다. */
        private fun rowHeight(place: Place): Int = if (place.hours.isBlank) ROW else ROW + HOURS_LINE

        private fun drawRow(
            canvas: Canvas,
            place: Place,
            top: Int,
        ) {
            val card =
                RectF(PAD.toFloat(), top.toFloat(), (WIDTH - PAD).toFloat(), (top + rowHeight(place) - GAP).toFloat())
            canvas.drawRoundRect(card, 36f, 36f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = CARD })
            val photo = RectF(card.left + 24, card.top + 24, card.left + 24 + THUMB, card.top + 24 + THUMB)
            drawPhoto(canvas, place, photo)
            val x = photo.right + 32
            val width = card.right - 32 - x
            canvas.drawText(
                ellipsize(place.name, 46f, width, bold = true),
                x,
                card.top + 82,
                paint(46f, INK, bold = true),
            )
            canvas.drawText("★ ${texts.average(place)}", x, card.top + 146, paint(40f, STAR, bold = true))
            canvas.drawText(ellipsize(place.address, 34f, width), x, card.top + 204, paint(34f, INK2))
            texts.hoursLine(place)?.let {
                canvas.drawText(ellipsize(it, 34f, width), x, card.top + 204 + HOURS_LINE, paint(34f, INK2))
            }
        }

        private fun drawPhoto(
            canvas: Canvas,
            place: Place,
            target: RectF,
        ) {
            val clip = Path().apply { addRoundRect(target, 28f, 28f, Path.Direction.CW) }
            canvas.save()
            canvas.clipPath(clip)
            canvas.drawColor(PHOTO_EMPTY)
            val thumb = place.photos.firstOrNull()?.let { decodeThumb(photos.fileOf(it.fileName)) }
            if (thumb == null) drawPlate(canvas, target)
            thumb?.let { thumb ->
                val side = minOf(thumb.width, thumb.height)
                val src =
                    Rect(
                        (thumb.width - side) / 2,
                        (thumb.height - side) / 2,
                        (thumb.width + side) / 2,
                        (thumb.height + side) / 2,
                    )
                canvas.drawBitmap(thumb, src, target, Paint(Paint.FILTER_BITMAP_FLAG))
                thumb.recycle()
            }
            canvas.restore()
        }

        /** 사진이 없을 때: 앱 목록과 같은 빈 접시 그림. */
        private fun drawPlate(
            canvas: Canvas,
            target: RectF,
        ) {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            val r = target.width() / 2
            paint.color = PLATE
            canvas.drawCircle(target.centerX(), target.centerY(), r * .62f, paint)
            paint.color = PLATE_FOOD
            canvas.drawCircle(target.centerX(), target.centerY(), r * .38f, paint)
        }

        private fun decodeThumb(file: File): Bitmap? {
            if (!file.exists()) return null
            val options = BitmapFactory.Options().apply { inSampleSize = 4 }
            return BitmapFactory.decodeFile(file.absolutePath, options)
        }

        private fun ellipsize(
            text: String,
            size: Float,
            width: Float,
            bold: Boolean = false,
        ): String =
            TextUtils
                .ellipsize(text, android.text.TextPaint(paint(size, INK, bold)), width, TextUtils.TruncateAt.END)
                .toString()

        private fun paint(
            size: Float,
            color: Int,
            bold: Boolean = false,
        ) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            this.color = color
            typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        }

        private companion object {
            const val WIDTH = 1080
            const val PAD = 48
            const val HEADER = 120
            const val ROW = 280
            const val GAP = 24
            const val HOURS_LINE = 52
            const val THUMB = 208f

            // 화면설계서 화이트 모드 색. 받는 사람의 화면 모드와 상관없이 같은 그림이 간다.
            const val BG = 0xFFF8F2E9.toInt()
            const val CARD = 0xFFFFFFFF.toInt()
            const val INK = 0xFF2A1C12.toInt()
            const val INK2 = 0xFF4D3F35.toInt()
            const val STAR = 0xFFD08700.toInt()
            const val PHOTO_EMPTY = 0xFFF1DEC8.toInt()
            const val PLATE = 0xFFFCF8F2.toInt()
            const val PLATE_FOOD = 0xFFC9A98A.toInt()
        }
    }
