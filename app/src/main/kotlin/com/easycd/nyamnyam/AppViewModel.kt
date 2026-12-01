package com.easycd.nyamnyam

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.easycd.nyamnyam.domain.model.ThemeMode
import com.easycd.nyamnyam.domain.usecase.LocateMissingPlaces
import com.easycd.nyamnyam.domain.usecase.ObserveSettings
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** 앱 전체에 걸친 상태. 설정의 화면 모드가 바뀌면 테마가 바로 바뀐다. */
@HiltViewModel
class AppViewModel
    @Inject
    constructor(
        observeSettings: ObserveSettings,
        locateMissingPlaces: LocateMissingPlaces,
    ) : ViewModel() {
        init {
            // 지난번에 인터넷 없이 저장한 곳이 있으면 앱을 열 때 좌표를 채운다.
            viewModelScope.launch { locateMissingPlaces() }
        }

        val themeMode: StateFlow<ThemeMode> =
            observeSettings()
                .map { it.themeMode }
                .stateIn(viewModelScope, SharingStarted.Eagerly, ThemeMode.SYSTEM)
    }
