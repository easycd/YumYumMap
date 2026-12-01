package com.easycd.nyamnyam.core.data.photo

import com.easycd.nyamnyam.core.data.db.PlaceDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * 저장 도중 앱이 꺼져 남은 사진 파일을 앱을 켤 때 DB와 비교해 정리한다(기술서 5장).
 * 지금 적고 있는 추가 화면의 사진을 지우지 않도록 하루가 지난 파일만 지운다.
 */
class PhotoJanitor
    @Inject
    constructor(
        private val dao: PlaceDao,
        private val files: PhotoFiles,
    ) {
        suspend fun sweep(nowMillis: Long = System.currentTimeMillis()): Int =
            withContext(Dispatchers.IO) {
                val known = dao.allPhotoFileNames().toSet()
                val stale =
                    files.directory
                        .listFiles()
                        .orEmpty()
                        .filter { it.isFile && it.name !in known && nowMillis - it.lastModified() > KEEP_MILLIS }
                stale.count { it.delete() }
            }

        companion object {
            private const val KEEP_MILLIS = 24L * 60 * 60 * 1000
        }
    }
