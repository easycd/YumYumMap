package com.easycd.nyamnyam.domain.model

import java.time.Instant

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    /** 백업한 적이 없으면 null. */
    val lastBackupAt: Instant? = null,
    /** 처음 실행 때의 권한 안내를 마쳤는가. */
    val onboardingDone: Boolean = false,
)

enum class AppPermission { LOCATION, CAMERA, PHOTOS }

enum class PermissionState { GRANTED, DENIED }
