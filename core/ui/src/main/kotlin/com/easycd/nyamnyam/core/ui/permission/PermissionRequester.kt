package com.easycd.nyamnyam.core.ui.permission

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.easycd.nyamnyam.domain.model.AppPermission

/** 앱 권한 하나가 안드로이드에서 어떤 권한 이름들인지. 이 중 하나라도 허용되면 쓸 수 있다고 본다. */
fun AppPermission.manifestNames(): List<String> =
    when (this) {
        AppPermission.LOCATION ->
            listOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION,
            )
        AppPermission.CAMERA -> listOf(Manifest.permission.CAMERA)
        AppPermission.PHOTOS ->
            when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE ->
                    listOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> listOf(Manifest.permission.READ_MEDIA_IMAGES)
                else -> listOf(Manifest.permission.READ_EXTERNAL_STORAGE)
            }
    }

/** 안드로이드 권한 창에 띄울 이름들. 사진은 Android 14부터 '일부만 허용'이 있어 둘을 함께 묻는다. */
private fun AppPermission.requestNames(): Array<String> = manifestNames().toTypedArray()

fun Context.isGranted(permission: AppPermission): Boolean =
    permission.manifestNames().any { ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED }

/**
 * 권한을 쓰는 모든 곳이 이것 하나를 쓴다(기술서 7장 '권한').
 * 허용되어 있으면 바로 [request]의 결과가 true로 오고, 아니면 안드로이드 권한 창을 띄운 뒤 결과를 준다.
 * 다시 거절했을 때 '쓸 수 없어요' 창을 띄우는 일은 화면이 결과를 받아서 한다.
 */
@Stable
class PermissionRequester internal constructor(
    private val context: Context,
    private val launch: (AppPermission, (Boolean) -> Unit) -> Unit,
) {
    fun isGranted(permission: AppPermission): Boolean = context.isGranted(permission)

    fun request(
        permission: AppPermission,
        onResult: (granted: Boolean) -> Unit,
    ) {
        if (isGranted(permission)) onResult(true) else launch(permission, onResult)
    }
}

@Composable
fun rememberPermissionRequester(): PermissionRequester {
    val context = LocalContext.current
    val pending = remember { PendingRequest() }
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { results ->
            val callback = pending.callback
            pending.callback = null
            callback?.invoke(results.values.any { it })
        }
    val currentLauncher by rememberUpdatedState(launcher)
    return remember(context) {
        PermissionRequester(context) { permission, onResult ->
            pending.callback = onResult
            currentLauncher.launch(permission.requestNames())
        }
    }
}

private class PendingRequest {
    var callback: ((Boolean) -> Unit)? = null
}
