package com.easycd.nyamnyam.core.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

/**
 * 앱의 DB. 구조를 바꾸면 version을 올리고 마이그레이션을 반드시 더한다.
 * 스키마 파일은 core/data/schemas 에 저장되어 저장소에 함께 올라간다.
 */
@Database(
    entities = [PlaceEntity::class, PhotoEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class NyamDatabase : RoomDatabase() {
    abstract fun placeDao(): PlaceDao

    companion object {
        const val NAME = "nyamnyam.db"
    }
}
