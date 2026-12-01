package com.easycd.nyamnyam.core.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.easycd.nyamnyam.core.data.db.NyamDatabase
import com.easycd.nyamnyam.core.data.repository.RoomPlaceRepository
import com.easycd.nyamnyam.domain.model.Photo
import com.easycd.nyamnyam.testing.BUSAN
import com.easycd.nyamnyam.testing.SEONGDONG
import com.easycd.nyamnyam.testing.T0
import com.easycd.nyamnyam.testing.place
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** 기기 테스트: 저장, 수정, 삭제, 합치기·바꾸기를 진짜 Room DB(메모리)로 확인한다. */
@RunWith(AndroidJUnit4::class)
class RoomPlaceRepositoryTest {
    private lateinit var db: NyamDatabase
    private lateinit var repo: RoomPlaceRepository

    @Before
    fun open() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), NyamDatabase::class.java).build()
        repo = RoomPlaceRepository(db.placeDao())
    }

    @After
    fun close() = db.close()

    @Test
    fun saveNewPlaceKeepsPhotoOrder() =
        runTest {
            val id = repo.save(place(photos = listOf(Photo("1.jpg"), Photo("2.jpg"), Photo("3.jpg"))))

            val saved = repo.get(id)!!

            assertEquals(listOf("1.jpg", "2.jpg", "3.jpg"), saved.photos.map { it.fileName })
            assertEquals("골목 손칼국수", saved.name)
        }

    @Test
    fun updateReplacesPhotosAndFields() =
        runTest {
            val id = repo.save(place(photos = listOf(Photo("1.jpg"), Photo("2.jpg"))))
            val before = repo.get(id)!!

            repo.save(before.copy(name = "바뀐 이름", photos = listOf(Photo("2.jpg"), Photo("9.jpg"))))

            val after = repo.get(id)!!
            assertEquals("바뀐 이름", after.name)
            assertEquals(listOf("2.jpg", "9.jpg"), after.photos.map { it.fileName })
            assertEquals(1, repo.getAll().size)
        }

    @Test
    fun deleteRemovesPlaceAndItsPhotoRows() =
        runTest {
            val id = repo.save(place(photos = listOf(Photo("1.jpg"))))

            repo.delete(id)

            assertNull(repo.get(id))
            assertTrue(db.placeDao().allPhotoFileNames().isEmpty())
        }

    @Test
    fun observeAllIsNewestFirst() =
        runTest {
            repo.save(place(name = "먼저", createdAt = T0))
            repo.save(place(name = "나중", region = SEONGDONG, createdAt = T0.plusSeconds(60)))

            assertEquals(listOf("나중", "먼저"), repo.observeAll().first().map { it.name })
        }

    @Test
    fun addAllAndReplaceAllIgnoreIncomingIds() =
        runTest {
            repo.save(place(name = "원래"))

            repo.addAll(listOf(place(id = 99, name = "더함", region = BUSAN)))
            assertEquals(2, repo.getAll().size)

            repo.replaceAll(listOf(place(id = 5, name = "새것 하나")))
            val all = repo.getAll()
            assertEquals(listOf("새것 하나"), all.map { it.name })
        }
}
