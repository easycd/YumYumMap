package com.easycd.nyamnyam.core.data

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.easycd.nyamnyam.core.data.backup.ZipBackupStore
import com.easycd.nyamnyam.core.data.photo.PhotoFiles
import com.easycd.nyamnyam.domain.common.AppError
import com.easycd.nyamnyam.domain.common.Outcome
import com.easycd.nyamnyam.domain.model.BackupLocation
import com.easycd.nyamnyam.domain.model.OpeningHours
import com.easycd.nyamnyam.domain.model.Photo
import com.easycd.nyamnyam.testing.place
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** 기기 테스트: 백업 파일을 만들고 다시 읽기, 옛 형식 읽기, 그리고 깨진 파일 3종. */
@RunWith(AndroidJUnit4::class)
class ZipBackupStoreTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val files = PhotoFiles(context)
    private val store = ZipBackupStore(context, files)
    private lateinit var dir: File

    @Before
    fun setUp() {
        dir = File(context.cacheDir, "backup-test").apply { deleteRecursively() }.apply { mkdirs() }
        files.ensureDirectory()
        files.fileOf("a.jpg").writeBytes(byteArrayOf(1, 2, 3))
    }

    private fun location(name: String) = BackupLocation(Uri.fromFile(File(dir, name)).toString())

    @Test
    fun roundTripKeepsPlacesAndPhotos() =
        runTest {
            val target = location("ok.nyam")
            val places = listOf(place(id = 1, photos = listOf(Photo("a.jpg"))), place(id = 2, name = "둘째"))

            assertTrue(store.write(target, places) is Outcome.Ok)
            val info = (store.inspect(target) as Outcome.Ok).value
            val read = (store.read(target) as Outcome.Ok).value

            assertEquals(2, info.placeCount)
            assertEquals(listOf("골목 손칼국수", "둘째"), read.map { it.name })
            val copied =
                files.fileOf(
                    read
                        .first()
                        .photos
                        .single()
                        .fileName,
                )
            assertTrue(copied.exists())
            assertTrue(copied.name != "a.jpg")
        }

    @Test
    fun roundTripKeepsHours() =
        runTest {
            val target = location("hours.nyam")
            val hours = OpeningHours("매일 11:00~21:00, 월 휴무")

            assertTrue(store.write(target, listOf(place(id = 1).copy(hours = hours))) is Outcome.Ok)
            assertTrue(store.inspect(target) is Outcome.Ok)

            assertEquals(hours, (store.read(target) as Outcome.Ok).value.single().hours)
        }

    /** 운영시간이 생기기 전(형식 1)에 만든 백업도 그대로 읽히고, 운영시간은 빈 값이다. */
    @Test
    fun readsVersionOneWithoutHours() =
        runTest {
            val file = File(dir, "v1.nyam")
            ZipOutputStream(file.outputStream()).use { zip ->
                zip.putNextEntry(ZipEntry("manifest.json"))
                zip.write(
                    """{"app":"nyamnyam","formatVersion":1,"appVersion":"1","createdAt":"2026-12-01T00:00:00Z","placeCount":1}"""
                        .toByteArray(),
                )
                zip.closeEntry()
                zip.putNextEntry(ZipEntry("places.json"))
                zip.write(
                    """[{"name":"옛 가게","category":"korean","address":"서울 마포구 동교로 1","sido":"서울","sigungu":"마포구","dong":"연남동","memo":"메모","createdAt":1764547200000}]"""
                        .toByteArray(),
                )
                zip.closeEntry()
            }
            val target = location("v1.nyam")

            assertEquals(1, (store.inspect(target) as Outcome.Ok).value.placeCount)
            val read = (store.read(target) as Outcome.Ok).value.single()
            assertEquals("옛 가게", read.name)
            assertEquals("메모", read.memo)
            assertEquals(OpeningHours.EMPTY, read.hours)
        }

    @Test
    fun notOursWhenNoManifest() =
        runTest {
            val file = File(dir, "other.zip")
            ZipOutputStream(file.outputStream()).use { it.putNextEntry(ZipEntry("hello.txt")) }
            assertEquals(Outcome.Fail(AppError.Backup.NotOurs), store.inspect(location("other.zip")))
        }

    @Test
    fun newerVersionIsRefused() =
        runTest {
            val file = File(dir, "newer.nyam")
            ZipOutputStream(file.outputStream()).use { zip ->
                zip.putNextEntry(ZipEntry("manifest.json"))
                zip.write(
                    """{"app":"nyamnyam","formatVersion":99,"appVersion":"9","createdAt":"2026-12-01T00:00:00Z","placeCount":0}"""
                        .toByteArray(),
                )
                zip.closeEntry()
            }
            assertEquals(Outcome.Fail(AppError.Backup.NewerVersion), store.inspect(location("newer.nyam")))
        }

    @Test
    fun corruptedWhenPlacesMissing() =
        runTest {
            val file = File(dir, "broken.nyam")
            ZipOutputStream(file.outputStream()).use { zip ->
                zip.putNextEntry(ZipEntry("manifest.json"))
                zip.write(
                    """{"app":"nyamnyam","formatVersion":1,"appVersion":"1","createdAt":"2026-12-01T00:00:00Z","placeCount":3}"""
                        .toByteArray(),
                )
                zip.closeEntry()
            }
            assertEquals(Outcome.Fail(AppError.Backup.Corrupted), store.inspect(location("broken.nyam")))
        }
}
