package com.easycd.nyamnyam.domain.port

import com.easycd.nyamnyam.domain.model.AppSettings
import com.easycd.nyamnyam.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import java.time.Instant

interface SettingsStore {
    val settings: Flow<AppSettings>

    suspend fun setThemeMode(mode: ThemeMode)

    suspend fun setLastBackupAt(time: Instant)

    suspend fun setOnboardingDone()

    suspend fun setShareFormat(formatId: String)
}
