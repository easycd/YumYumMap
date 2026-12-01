package com.easycd.nyamnyam.feature.edit.component

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import com.easycd.nyamnyam.domain.model.Place
import java.io.File
import java.util.UUID

/** 앨범에서 고르기와 기본 카메라 앱으로 찍기. 권한 확인은 부르는 쪽이 먼저 한다. */
@Stable
class PhotoPickers internal constructor(
    val openAlbum: () -> Unit,
    val openCamera: () -> Unit,
)

/**
 * 고른 사진의 주소(content URI)를 [onPicked]로 넘긴다. 앨범은 남은 칸 수만큼만 고를 수 있다.
 * 찍은 사진은 앱 캐시의 camera 폴더에 잠깐 두었다가 사진 저장소가 복사해 간다.
 */
@Composable
fun rememberPhotoPickers(
    currentCount: Int,
    onPicked: (List<String>) -> Unit,
): PhotoPickers {
    val context = LocalContext.current
    val latestOnPicked by rememberUpdatedState(onPicked)
    val remaining = (Place.MAX_PHOTOS - currentCount).coerceAtLeast(1)
    val many =
        rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(Place.MAX_PHOTOS)) { uris ->
            if (uris.isNotEmpty()) latestOnPicked(uris.map(Uri::toString))
        }
    val one =
        rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) latestOnPicked(listOf(uri.toString()))
        }
    var pendingShot by rememberSaveable { mutableStateOf<String?>(null) }
    val camera =
        rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { taken ->
            val shot = pendingShot
            pendingShot = null
            if (taken && shot != null) latestOnPicked(listOf(shot))
        }
    val latestRemaining by rememberUpdatedState(remaining)
    return remember(context) {
        PhotoPickers(
            openAlbum = {
                val request = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                if (latestRemaining > 1) many.launch(request) else one.launch(request)
            },
            openCamera = {
                val uri = newShotUri(context)
                pendingShot = uri.toString()
                camera.launch(uri)
            },
        )
    }
}

private fun newShotUri(context: Context): Uri {
    val dir = File(context.cacheDir, "camera").apply { mkdirs() }
    val file = File(dir, "${UUID.randomUUID()}.jpg")
    return FileProvider.getUriForFile(context, context.packageName + ".files", file)
}
