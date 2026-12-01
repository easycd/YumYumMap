package com.easycd.nyamnyam

import androidx.lifecycle.ViewModel
import com.easycd.nyamnyam.core.data.photo.PhotoFiles
import com.easycd.nyamnyam.core.ui.component.PhotoResolver
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

/** 사진 파일 이름을 실제 파일로 바꾸는 방법을 화면 쪽에 넘겨준다. 사진이 어디 있는지는 데이터 계층만 안다. */
@HiltViewModel
class PhotoViewModel
    @Inject
    constructor(
        files: PhotoFiles,
    ) : ViewModel() {
        val resolver = PhotoResolver { photo -> files.fileOf(photo.fileName) }
    }
