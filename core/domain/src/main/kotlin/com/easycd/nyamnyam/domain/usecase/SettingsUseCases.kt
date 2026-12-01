package com.easycd.nyamnyam.domain.usecase

import com.easycd.nyamnyam.domain.model.AppPermission
import com.easycd.nyamnyam.domain.model.AppSettings
import com.easycd.nyamnyam.domain.model.PermissionState
import com.easycd.nyamnyam.domain.model.ThemeMode
import com.easycd.nyamnyam.domain.port.PermissionGate
import com.easycd.nyamnyam.domain.port.SettingsStore
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObserveSettings
    @Inject
    constructor(
        private val settings: SettingsStore,
    ) {
        operator fun invoke(): Flow<AppSettings> = settings.settings
    }

class SetThemeMode
    @Inject
    constructor(
        private val settings: SettingsStore,
    ) {
        suspend operator fun invoke(mode: ThemeMode) = settings.setThemeMode(mode)
    }

/** 처음 실행 때의 권한 안내를 마쳤다고 기록한다. */
class MarkOnboardingDone
    @Inject
    constructor(
        private val settings: SettingsStore,
    ) {
        suspend operator fun invoke() = settings.setOnboardingDone()
    }

class CheckPermission
    @Inject
    constructor(
        private val permissions: PermissionGate,
    ) {
        operator fun invoke(permission: AppPermission): PermissionState = permissions.state(permission)
    }
