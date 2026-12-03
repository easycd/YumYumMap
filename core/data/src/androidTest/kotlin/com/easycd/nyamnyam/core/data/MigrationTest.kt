package com.easycd.nyamnyam.core.data

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.easycd.nyamnyam.core.data.db.Migrations
import com.easycd.nyamnyam.core.data.db.NyamDatabase
import com.easycd.nyamnyam.core.data.repository.RoomPlaceRepository
import com.easycd.nyamnyam.domain.model.OpeningHours
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** 기기 테스트: 옛 DB(버전 1)에 저장한 맛집이 업데이트 뒤에도 그대로 남는다. */
@RunWith(AndroidJUnit4::class)
class MigrationTest {
    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), NyamDatabase::class.java)

    @Test
    fun versionOneKeepsPlacesWithEmptyHours() =
        runTest {
            helper.createDatabase(DB, 1).apply {
                execSQL(
                    "INSERT INTO place (id, name, category, address, sido, sigungu, dong, lat, lng, " +
                        "taste, clean, mood, parking, memo, created_at) VALUES (1, '골목 손칼국수', 'korean', " +
                        "'서울 마포구 동교로38길 12', '서울', '마포구', '연남동', 37.56, 126.92, 5, 4, 4, " +
                        "'unavailable', '면이 쫄깃해요', 1764547200000)",
                )
                execSQL("INSERT INTO photo (id, place_id, file_name, sort_order) VALUES (1, 1, 'a.jpg', 0)")
                close()
            }

            helper.runMigrationsAndValidate(DB, 2, true, *Migrations.ALL).close()

            val db =
                Room
                    .databaseBuilder(ApplicationProvider.getApplicationContext(), NyamDatabase::class.java, DB)
                    .addMigrations(*Migrations.ALL)
                    .build()
            val place = RoomPlaceRepository(db.placeDao()).observeAll().first().single()
            db.close()
            assertEquals("골목 손칼국수", place.name)
            assertEquals("면이 쫄깃해요", place.memo)
            assertEquals(5, place.rating.taste)
            assertEquals(listOf("a.jpg"), place.photos.map { it.fileName })
            assertEquals(OpeningHours.EMPTY, place.hours)
        }

    private companion object {
        const val DB = "migration-test.db"
    }
}
