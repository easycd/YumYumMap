package com.easycd.nyamnyam.domain.usecase

import com.easycd.nyamnyam.domain.common.Outcome
import com.easycd.nyamnyam.domain.model.Photo
import com.easycd.nyamnyam.domain.port.PhotoStore
import javax.inject.Inject

/** 고르거나 찍은 사진을 앱 전용 폴더로 가져온다. */
class ImportPhoto
    @Inject
    constructor(
        private val photos: PhotoStore,
    ) {
        suspend operator fun invoke(sourceUri: String): Outcome<Photo> = photos.import(sourceUri)
    }

/** 추가 화면을 저장하지 않고 닫을 때, 가져와 둔 사진 파일을 지운다. */
class DiscardPhotos
    @Inject
    constructor(
        private val photos: PhotoStore,
    ) {
        suspend operator fun invoke(unsaved: List<Photo>) = photos.delete(unsaved)
    }
