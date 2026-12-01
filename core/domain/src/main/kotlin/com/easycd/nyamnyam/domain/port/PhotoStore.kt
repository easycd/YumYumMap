package com.easycd.nyamnyam.domain.port

import com.easycd.nyamnyam.domain.common.Outcome
import com.easycd.nyamnyam.domain.model.Photo

/** 사진 파일 보관. 고르거나 찍은 사진을 앱 전용 폴더로 복사해 둔다. */
interface PhotoStore {
    /** [sourceUri]의 사진을 줄여서 복사하고 저장된 사진을 돌려준다. */
    suspend fun import(sourceUri: String): Outcome<Photo>

    suspend fun delete(photos: List<Photo>)
}
