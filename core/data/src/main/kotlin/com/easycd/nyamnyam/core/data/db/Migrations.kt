package com.easycd.nyamnyam.core.data.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** DB 버전 사이 옮기기. 앱을 업데이트해도 저장한 맛집이 그대로 남아야 한다. */
internal object Migrations {
    /** 1 → 2: 운영시간 칸을 더한다. 이미 있던 맛집은 빈 값. */
    val FROM_1_TO_2 =
        object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE place ADD COLUMN hours TEXT NOT NULL DEFAULT ''")
            }
        }

    val ALL: Array<Migration> = arrayOf(FROM_1_TO_2)
}
