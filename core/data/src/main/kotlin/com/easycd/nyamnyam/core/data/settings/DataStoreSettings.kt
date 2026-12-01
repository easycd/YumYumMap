package com.easycd.nyamnyam.core.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.easycd.nyamnyam.domain.model.AppSettings
import com.easycd.nyamnyam.domain.model.ThemeMode
import com.easycd.nyamnyam.domain.port.SettingsStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.time.Instant
import javax.inject.Inject

/** 화면 모드, 마지막 백업 날짜, 권한 안내를 마쳤는지를 DataStore에 둔다. */
class DataStoreSettings
    @Inject
    constructor(
        private val store: DataStore<Preferences>,
    ) : SettingsStore {
        override val settings: Flow<AppSettings> =
            store.data
                .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
                .map { prefs ->
                    AppSettings(
                        themeMode = themeOf(prefs[THEME]),
                        lastBackupAt = prefs[LAST_BACKUP]?.let(Instant::ofEpochMilli),
                        onboardingDone = prefs[ONBOARDING_DONE] ?: false,
                        lastShareFormat = prefs[SHARE_FORMAT] ?: AppSettings().lastShareFormat,
                    )
                }.distinctUntilChanged()

        override suspend fun setThemeMode(mode: ThemeMode) {
            store.edit { it[THEME] = keyOf(mode) }
        }

        override suspend fun setLastBackupAt(time: Instant) {
            store.edit { it[LAST_BACKUP] = time.toEpochMilli() }
        }

        override suspend fun setOnboardingDone() {
            store.edit { it[ONBOARDING_DONE] = true }
        }

        override suspend fun setShareFormat(formatId: String) {
            store.edit { it[SHARE_FORMAT] = formatId }
        }

        private fun keyOf(mode: ThemeMode) =
            when (mode) {
                ThemeMode.SYSTEM -> "system"
                ThemeMode.LIGHT -> "light"
                ThemeMode.DARK -> "dark"
            }

        private fun themeOf(key: String?) =
            when (key) {
                "light" -> ThemeMode.LIGHT
                "dark" -> ThemeMode.DARK
                else -> ThemeMode.SYSTEM
            }

        companion object {
            const val FILE_NAME = "settings"
            private val THEME = stringPreferencesKey("theme_mode")
            private val LAST_BACKUP = longPreferencesKey("last_backup_at")
            private val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
            private val SHARE_FORMAT = stringPreferencesKey("share_format")
        }
    }
