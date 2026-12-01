package com.easycd.nyamnyam.domain.model

import java.time.Instant

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    /** 백업한 적이 없으면 null. */
    val lastBackupAt: Instant? = null,
    /** 처음 실행 때의 권한 안내를 마쳤는가. */
    val onboardingDone: Boolean = false,
    /** 보내기에서 지난번에 고른 모양. 다음에 열면 먼저 골라져 있다. */
    val lastShareFormat: String = "text",
)

enum class AppPermission { LOCATION, CAMERA, PHOTOS }

enum class PermissionState { GRANTED, DENIED }
