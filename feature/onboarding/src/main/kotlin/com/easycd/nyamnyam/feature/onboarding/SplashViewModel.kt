package com.easycd.nyamnyam.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.easycd.nyamnyam.domain.model.PlaceFilter
import com.easycd.nyamnyam.domain.usecase.ObservePlaces
import com.easycd.nyamnyam.domain.usecase.ObserveSettings
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/** 시작 화면이 끝나고 갈 곳. */
enum class SplashNext { PermissionGuide, Home }

/**
 * S00 시작. 설정과 저장한 맛집을 다 읽으면 바로 넘어간다. 아이콘이 나타나는 짧은 움직임만 보여 주고 일부러 붙잡아 두지 않는다.
 */
@HiltViewModel
class SplashViewModel
    @Inject
    constructor(
        observeSettings: ObserveSettings,
        observePlaces: ObservePlaces,
    ) : ViewModel() {
        private val state = MutableStateFlow<SplashNext?>(null)
        val next: StateFlow<SplashNext?> = state.asStateFlow()

        init {
            viewModelScope.launch {
                val places = async { observePlaces(PlaceFilter()).first() }
                val settings = observeSettings().first()
                places.await()
                delay(MIN_SHOW_MS)
                state.value = if (settings.onboardingDone) SplashNext.Home else SplashNext.PermissionGuide
            }
        }

        companion object {
            /** 아이콘이 튕기며 나타나는 움직임을 볼 수 있는 만큼만. */
            const val MIN_SHOW_MS = 600L
        }
    }
