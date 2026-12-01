package com.easycd.nyamnyam

import android.app.Application
import com.easycd.nyamnyam.core.data.photo.PhotoJanitor
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class NyamApplication : Application() {
    @Inject
    lateinit var photoJanitor: PhotoJanitor

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        // 저장 도중 앱이 꺼져 남은 사진 파일을 정리한다.
        scope.launch { runCatching { photoJanitor.sweep() } }
    }
}
