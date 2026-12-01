package com.easycd.nyamnyam.core.data.device

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.easycd.nyamnyam.domain.model.AppPermission
import com.easycd.nyamnyam.domain.model.PermissionState
import com.easycd.nyamnyam.domain.port.PermissionGate
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** 권한 상태만 확인한다. 권한 창은 화면의 PermissionRequester가 띄운다. */
class AndroidPermissionGate
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) : PermissionGate {
        override fun state(permission: AppPermission): PermissionState {
            val granted =
                namesOf(permission).any {
                    ContextCompat.checkSelfPermission(context, it) ==
                        PackageManager.PERMISSION_GRANTED
                }
            return if (granted) PermissionState.GRANTED else PermissionState.DENIED
        }

        /** 이 중 하나라도 허용되면 쓸 수 있다고 본다. 사진은 Android 14의 '일부만 허용'도 허용으로 본다. */
        private fun namesOf(permission: AppPermission): List<String> =
            when (permission) {
                AppPermission.LOCATION ->
                    listOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION,
                    )
                AppPermission.CAMERA -> listOf(Manifest.permission.CAMERA)
                AppPermission.PHOTOS ->
                    when {
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE ->
                            listOf(
                                Manifest.permission.READ_MEDIA_IMAGES,
                                Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
                            )
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ->
                            listOf(
                                Manifest.permission.READ_MEDIA_IMAGES,
                            )
                        else -> listOf(Manifest.permission.READ_EXTERNAL_STORAGE)
                    }
            }
    }
