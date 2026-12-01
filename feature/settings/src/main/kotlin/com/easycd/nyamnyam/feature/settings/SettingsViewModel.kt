package com.easycd.nyamnyam.feature.settings

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.easycd.nyamnyam.core.ui.notice.Notice
import com.easycd.nyamnyam.core.ui.notice.NoticeAction
import com.easycd.nyamnyam.core.ui.notice.toNotice
import com.easycd.nyamnyam.domain.common.Outcome
import com.easycd.nyamnyam.domain.model.BackupLocation
import com.easycd.nyamnyam.domain.model.PlaceFilter
import com.easycd.nyamnyam.domain.model.RestoreMode
import com.easycd.nyamnyam.domain.model.RestoreResult
import com.easycd.nyamnyam.domain.model.ThemeMode
import com.easycd.nyamnyam.domain.usecase.CreateBackup
import com.easycd.nyamnyam.domain.usecase.InspectBackup
import com.easycd.nyamnyam.domain.usecase.ObservePlaces
import com.easycd.nyamnyam.domain.usecase.ObserveSettings
import com.easycd.nyamnyam.domain.usecase.OpenStorePage
import com.easycd.nyamnyam.domain.usecase.RestoreBackup
import com.easycd.nyamnyam.domain.usecase.SetThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import javax.inject.Inject

/** 백업 줄의 상태. 만드는 동안 줄 아래로 진행 막대가 차오르고, 끝나면 체크가 된다. */
enum class BackupPhase { Idle, Working, Done }

@Immutable
data class SettingsUiState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val placeCount: Int = 0,
    val lastBackupAt: Instant? = null,
    val creating: BackupPhase = BackupPhase.Idle,
    /** 방금 만든 백업 파일 이름(확장자 빼고). 저장 창에서 이름을 바꿨으면 바꾼 이름이다. */
    val savedName: String? = null,
    val restoring: Boolean = false,
    val notice: Notice? = null,
)

sealed interface SettingsEvent {
    data class ThemePicked(
        val mode: ThemeMode,
    ) : SettingsEvent

    /** 시스템 파일 선택 화면에서 저장할 곳을 골랐다. */
    data class BackupTargetPicked(
        val uri: String,
    ) : SettingsEvent

    /** 불러올 백업 파일을 골랐다. */
    data class RestoreSourcePicked(
        val uri: String,
    ) : SettingsEvent

    data class NoticeAnswered(
        val action: NoticeAction,
    ) : SettingsEvent
}

sealed interface SettingsEffect {
    data object BackupCreated : SettingsEffect

    data class Restored(
        val mode: RestoreMode,
        val result: RestoreResult,
    ) : SettingsEffect
}

/** S06 설정. 화면 모드를 바꾸고, 백업 파일을 만들거나 불러온다. */
@HiltViewModel
class SettingsViewModel
    @Inject
    constructor(
        observeSettings: ObserveSettings,
        observePlaces: ObservePlaces,
        private val setThemeMode: SetThemeMode,
        private val createBackup: CreateBackup,
        private val inspectBackup: InspectBackup,
        private val restoreBackup: RestoreBackup,
        private val openStorePage: OpenStorePage,
    ) : ViewModel() {
        private val local = MutableStateFlow(SettingsUiState())
        private var pendingSource: BackupLocation? = null

        val state: StateFlow<SettingsUiState> =
            combine(local, observeSettings(), observePlaces(PlaceFilter())) { l, settings, places ->
                l.copy(themeMode = settings.themeMode, lastBackupAt = settings.lastBackupAt, placeCount = places.size)
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), local.value)

        private val effectChannel = Channel<SettingsEffect>(Channel.BUFFERED)
        val effects: Flow<SettingsEffect> = effectChannel.receiveAsFlow()

        fun onEvent(event: SettingsEvent) {
            when (event) {
                is SettingsEvent.ThemePicked -> viewModelScope.launch { setThemeMode(event.mode) }
                is SettingsEvent.BackupTargetPicked -> create(BackupLocation(event.uri))
                is SettingsEvent.RestoreSourcePicked -> inspect(BackupLocation(event.uri))
                is SettingsEvent.NoticeAnswered -> answer(event.action)
            }
        }

        private fun create(target: BackupLocation) {
            if (local.value.creating == BackupPhase.Working) return
            local.update { it.copy(creating = BackupPhase.Working) }
            viewModelScope.launch {
                when (val result = createBackup(target)) {
                    is Outcome.Ok -> {
                        val name = result.value?.substringBeforeLast('.')
                        local.update { it.copy(creating = BackupPhase.Done, savedName = name) }
                        effectChannel.send(SettingsEffect.BackupCreated)
                    }
                    is Outcome.Fail ->
                        local.update {
                            it.copy(
                                creating = BackupPhase.Idle,
                                notice = result.error.toNotice(),
                            )
                        }
                }
            }
        }

        /** 파일을 먼저 확인하고, 읽을 수 있으면 합치기와 바꾸기 중에 고르게 한다. */
        private fun inspect(source: BackupLocation) {
            local.update { it.copy(restoring = true) }
            viewModelScope.launch {
                val info = inspectBackup(source)
                local.update { it.copy(restoring = false) }
                when (info) {
                    is Outcome.Ok -> {
                        pendingSource = source
                        local.update { it.copy(notice = Notice.RestoreChoice) }
                    }
                    is Outcome.Fail -> local.update { it.copy(notice = info.error.toNotice()) }
                }
            }
        }

        private fun restore(mode: RestoreMode) {
            val source = pendingSource ?: return
            pendingSource = null
            local.update { it.copy(restoring = true) }
            viewModelScope.launch {
                val result = restoreBackup(source, mode)
                local.update { it.copy(restoring = false) }
                when (result) {
                    is Outcome.Ok -> effectChannel.send(SettingsEffect.Restored(mode, result.value))
                    is Outcome.Fail -> local.update { it.copy(notice = result.error.toNotice()) }
                }
            }
        }

        private fun answer(action: NoticeAction) {
            val shown = local.value.notice
            local.update { it.copy(notice = null) }
            when (shown) {
                Notice.RestoreChoice ->
                    when (action) {
                        NoticeAction.Confirm -> restore(RestoreMode.MERGE)
                        NoticeAction.Alternate -> restore(RestoreMode.REPLACE)
                        NoticeAction.Dismiss -> pendingSource = null
                    }
                Notice.BackupNewer -> if (action == NoticeAction.Confirm) openStorePage()
                else -> Unit
            }
        }
    }
