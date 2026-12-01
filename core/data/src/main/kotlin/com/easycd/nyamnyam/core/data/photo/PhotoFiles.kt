package com.easycd.nyamnyam.core.data.photo

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/** 사진을 두는 앱 전용 폴더(files/photos). 다른 앱은 이 폴더를 볼 수 없다. */
@Singleton
class PhotoFiles
    @Inject
    constructor(
        @ApplicationContext context: Context,
    ) {
        val directory: File = File(context.filesDir, "photos")

        fun fileOf(fileName: String): File = File(directory, fileName)

        fun ensureDirectory(): File = directory.apply { mkdirs() }
    }
