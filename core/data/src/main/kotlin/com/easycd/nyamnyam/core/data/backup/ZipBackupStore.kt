package com.easycd.nyamnyam.core.data.backup

import android.content.Context
import android.provider.OpenableColumns
import androidx.core.net.toUri
import com.easycd.nyamnyam.core.data.photo.PhotoFiles
import com.easycd.nyamnyam.domain.common.AppError
import com.easycd.nyamnyam.domain.common.Outcome
import com.easycd.nyamnyam.domain.model.BackupInfo
import com.easycd.nyamnyam.domain.model.BackupLocation
import com.easycd.nyamnyam.domain.model.Place
import com.easycd.nyamnyam.domain.port.BackupStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException
import java.time.Instant
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipException
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.inject.Inject

/**
 * 백업 파일 쓰기와 읽기. 사용자가 시스템 파일 선택 화면에서 고른 곳에 쓰므로 저장 권한이 필요 없다.
 * 불러오기는 임시 폴더에 먼저 풀어 전부 확인한 다음에만 사진을 옮기고 맛집 목록을 돌려준다.
 */
class ZipBackupStore
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val photos: PhotoFiles,
    ) : BackupStore {
        // 기본값도 모두 적는다. 나중에 기본값이 바뀌어도 옛 백업 파일이 같은 뜻으로 읽힌다.
        private val json =
            Json {
                ignoreUnknownKeys = true
                encodeDefaults = true
            }

        override suspend fun write(
            target: BackupLocation,
            places: List<Place>,
        ): Outcome<Unit> =
            io(otherIoError = { AppError.Unknown(it) }) {
                val out =
                    context.contentResolver.openOutputStream(target.uri.toUri(), "wt")
                        ?: throw IOException("열 수 없는 위치")
                ZipOutputStream(out.buffered()).use { zip ->
                    zip.text(BackupFormat.MANIFEST, json.encodeToString(Manifest.serializer(), manifest(places.size)))
                    zip.text(BackupFormat.PLACES, json.encodeToString(placesSerializer, places.map(PlaceRecord::of)))
                    places.flatMap { it.photos }.distinct().forEach { photo ->
                        val file = photos.fileOf(photo.fileName)
                        if (file.exists()) {
                            zip.putNextEntry(ZipEntry(BackupFormat.PHOTO_DIR + photo.fileName))
                            file.inputStream().use { it.copyTo(zip) }
                            zip.closeEntry()
                        }
                    }
                }
                Outcome.Ok(Unit)
            }

        override suspend fun displayName(location: BackupLocation): String? =
            withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver
                        .query(location.uri.toUri(), arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                        ?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
                }.getOrNull()
            }

        override suspend fun inspect(source: BackupLocation): Outcome<BackupInfo> =
            io {
                when (val unpacked = unpack(source)) {
                    is Outcome.Fail -> unpacked
                    is Outcome.Ok ->
                        unpacked.value.use { u ->
                            // 합칠지 바꿀지 묻기 전에, 사진을 옮길 자리가 있는지 먼저 본다.
                            ensureRoomForPhotos(u)
                            Outcome.Ok(
                                BackupInfo(u.records.size, Instant.parse(u.manifest.createdAt), u.manifest.appVersion),
                            )
                        }
                }
            }

        override suspend fun read(source: BackupLocation): Outcome<List<Place>> =
            io {
                when (val unpacked = unpack(source)) {
                    is Outcome.Fail -> unpacked
                    is Outcome.Ok -> unpacked.value.use { u -> Outcome.Ok(movePhotos(u)) }
                }
            }

        /** 사진은 새 이름으로 옮긴다. 지금 있는 사진과 이름이 겹치지 않게 한다. */
        private fun ensureRoomForPhotos(u: Unpacked) {
            val needed =
                u.dir
                    .walkTopDown()
                    .filter { it.isFile }
                    .sumOf { it.length() }
            if (photos.ensureDirectory().usableSpace < needed + RESERVE_BYTES) throw NoSpace()
        }

        private fun movePhotos(u: Unpacked): List<Place> {
            ensureRoomForPhotos(u)
            val renamed = HashMap<String, String>()
            u.records.flatMap { it.photos }.distinct().forEach { old ->
                val src = File(u.dir, BackupFormat.PHOTO_DIR + old)
                val name = "${UUID.randomUUID()}.jpg"
                src.copyTo(photos.fileOf(name))
                renamed[old] = name
            }
            return u.records.map { r -> r.toPlace(r.photos.mapNotNull(renamed::get)) }
        }

        /** 임시 폴더에 풀고 기술서 5장의 확인을 한다: 우리 파일인가, 읽히는가, 버전이 맞는가, 사진 수가 맞는가. */
        private fun unpack(source: BackupLocation): Outcome<Unpacked> {
            val dir = File(context.cacheDir, "restore").apply { deleteRecursively() }.apply { mkdirs() }
            val input =
                context.contentResolver.openInputStream(source.uri.toUri())
                    ?: return fail(dir, AppError.Backup.NotOurs)
            input.use { stream -> extract(ZipInputStream(stream.buffered()), dir) }
            val manifestFile = File(dir, BackupFormat.MANIFEST)
            if (!manifestFile.exists()) return fail(dir, AppError.Backup.NotOurs)
            val manifest =
                runCatching { json.decodeFromString(Manifest.serializer(), manifestFile.readText()) }.getOrNull()
                    ?: return fail(dir, AppError.Backup.NotOurs)
            if (manifest.app != BackupFormat.APP_ID) return fail(dir, AppError.Backup.NotOurs)
            if (manifest.formatVersion > BackupFormat.CURRENT_VERSION) return fail(dir, AppError.Backup.NewerVersion)
            val records =
                runCatching {
                    json.decodeFromString(
                        placesSerializer,
                        File(dir, BackupFormat.PLACES).readText(),
                    )
                }.getOrNull()
                    ?: return fail(dir, AppError.Backup.Corrupted)
            val photoCount = File(dir, BackupFormat.PHOTO_DIR).listFiles()?.size ?: 0
            val expected = records.flatMap { it.photos }.distinct().size
            if (records.size != manifest.placeCount ||
                photoCount != expected
            ) {
                return fail(dir, AppError.Backup.Corrupted)
            }
            return Outcome.Ok(Unpacked(dir, manifest, records))
        }

        /** ZIP을 푼다. 폴더 밖으로 나가는 이름(../)은 받지 않는다. */
        private fun extract(
            zip: ZipInputStream,
            dir: File,
        ) {
            val root = dir.canonicalPath + File.separator
            generateSequence { zip.nextEntry }.forEach { entry ->
                val target = File(dir, entry.name)
                if (!target.canonicalPath.startsWith(root)) throw ZipException("잘못된 이름")
                if (entry.isDirectory) {
                    target.mkdirs()
                } else {
                    target.parentFile?.mkdirs()
                    target.outputStream().use { zip.copyTo(it) }
                }
            }
        }

        private fun manifest(count: Int) =
            Manifest(BackupFormat.APP_ID, BackupFormat.CURRENT_VERSION, appVersion(), Instant.now().toString(), count)

        private fun appVersion(): String =
            runCatching {
                context.packageManager
                    .getPackageInfo(
                        context.packageName,
                        0,
                    ).versionName
            }.getOrNull().orEmpty()

        private fun ZipOutputStream.text(
            name: String,
            content: String,
        ) {
            putNextEntry(ZipEntry(name))
            write(content.toByteArray(Charsets.UTF_8))
            closeEntry()
        }

        private fun <T> fail(
            dir: File,
            error: AppError,
        ): Outcome<T> {
            dir.deleteRecursively()
            return Outcome.Fail(error)
        }

        /**
         * 파일 일은 IO 스레드에서. 깨진 ZIP은 손상, 공간 부족은 저장 공간 오류로 바꾼다.
         * 그 밖의 입출력 오류는 읽을 때는 손상으로, 쓸 때는 [otherIoError]로 알린다(쓰다 실패한 걸 '손상'이라 하면 틀린 안내다).
         */
        private suspend fun <T> io(
            otherIoError: (IOException) -> AppError = { AppError.Backup.Corrupted },
            block: () -> Outcome<T>,
        ): Outcome<T> =
            withContext(Dispatchers.IO) {
                try {
                    block()
                } catch (_: NoSpace) {
                    Outcome.Fail(AppError.StorageFull)
                } catch (_: ZipException) {
                    Outcome.Fail(AppError.Backup.Corrupted)
                } catch (_: SerializationException) {
                    Outcome.Fail(AppError.Backup.Corrupted)
                } catch (e: IOException) {
                    Outcome.Fail(if (isNoSpace(e)) AppError.StorageFull else otherIoError(e))
                } catch (e: SecurityException) {
                    Outcome.Fail(AppError.Unknown(e))
                }
            }

        private fun isNoSpace(e: IOException): Boolean {
            val message = e.message.orEmpty()
            return "ENOSPC" in message || "No space" in message
        }

        private class NoSpace : IOException()

        private class Unpacked(
            val dir: File,
            val manifest: Manifest,
            val records: List<PlaceRecord>,
        ) : AutoCloseable {
            override fun close() {
                dir.deleteRecursively()
            }
        }

        private companion object {
            val placesSerializer = kotlinx.serialization.builtins.ListSerializer(PlaceRecord.serializer())
            const val RESERVE_BYTES = 5L * 1024 * 1024
        }
    }
