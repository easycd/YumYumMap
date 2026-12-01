package com.easycd.nyamnyam.core.data.photo

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.core.net.toUri
import androidx.exifinterface.media.ExifInterface
import com.easycd.nyamnyam.domain.common.AppError
import com.easycd.nyamnyam.domain.common.Outcome
import com.easycd.nyamnyam.domain.model.Photo
import com.easycd.nyamnyam.domain.port.PhotoStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.UUID
import javax.inject.Inject
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * 고르거나 찍은 사진을 앱 전용 폴더로 복사해 둔다(기술서 5장). 원본을 앨범에서 지워도 기록이 남는다.
 * 복사할 때 긴 변 1600px, JPEG 품질 85로 줄이고, 사진의 회전 정보대로 바로 세운다.
 */
class FilePhotoStore
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val files: PhotoFiles,
    ) : PhotoStore {
        override suspend fun import(sourceUri: String): Outcome<Photo> =
            withContext(Dispatchers.IO) {
                try {
                    val dir = files.ensureDirectory()
                    if (dir.usableSpace < MIN_FREE_BYTES) return@withContext Outcome.Fail(AppError.StorageFull)
                    val uri = sourceUri.toUri()
                    val bitmap = decodeScaled(uri) ?: return@withContext Outcome.Fail(AppError.Unknown())
                    val upright = rotateUpright(bitmap, orientationOf(uri))
                    val name = "${UUID.randomUUID()}.jpg"
                    writeJpeg(upright, files.fileOf(name))
                    Outcome.Ok(Photo(name))
                } catch (e: IOException) {
                    Outcome.Fail(if (isNoSpace(e)) AppError.StorageFull else AppError.Unknown(e))
                } catch (e: SecurityException) {
                    Outcome.Fail(AppError.Unknown(e))
                } catch (e: OutOfMemoryError) {
                    Outcome.Fail(AppError.Unknown(e))
                }
            }

        override suspend fun delete(photos: List<Photo>) {
            withContext(Dispatchers.IO) { photos.forEach { files.fileOf(it.fileName).delete() } }
        }

        private fun decodeScaled(uri: Uri): Bitmap? {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            val longSide = max(bounds.outWidth, bounds.outHeight)
            if (longSide <= 0) return null
            var sample = 1
            while (longSide / (sample * 2) >= MAX_LONG_SIDE) sample *= 2
            val options = BitmapFactory.Options().apply { inSampleSize = sample }
            val decoded =
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
                    ?: return null
            val decodedLong = max(decoded.width, decoded.height)
            if (decodedLong <= MAX_LONG_SIDE) return decoded
            val ratio = MAX_LONG_SIDE.toFloat() / decodedLong
            val scaled =
                Bitmap.createScaledBitmap(
                    decoded,
                    (decoded.width * ratio).roundToInt(),
                    (decoded.height * ratio).roundToInt(),
                    true,
                )
            if (scaled != decoded) decoded.recycle()
            return scaled
        }

        private fun orientationOf(uri: Uri): Int =
            try {
                context.contentResolver.openInputStream(uri)?.use {
                    ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
                } ?: ExifInterface.ORIENTATION_NORMAL
            } catch (_: IOException) {
                ExifInterface.ORIENTATION_NORMAL
            }

        private fun rotateUpright(
            bitmap: Bitmap,
            orientation: Int,
        ): Bitmap {
            val matrix = Matrix()
            when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
                ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
                ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
                else -> return bitmap
            }
            val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            if (rotated != bitmap) bitmap.recycle()
            return rotated
        }

        private fun writeJpeg(
            bitmap: Bitmap,
            target: File,
        ) {
            val temp = File(target.parentFile, target.name + ".part")
            temp.outputStream().use { out ->
                if (!bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)) throw IOException("JPEG로 저장하지 못했다")
            }
            bitmap.recycle()
            if (!temp.renameTo(target)) throw IOException("사진 파일 이름을 바꾸지 못했다")
        }

        private fun isNoSpace(e: IOException): Boolean =
            e.message?.contains("ENOSPC") == true || e.message?.contains("No space") == true

        companion object {
            const val MAX_LONG_SIDE = 1600
            const val JPEG_QUALITY = 85
            private const val MIN_FREE_BYTES = 5L * 1024 * 1024
        }
    }
