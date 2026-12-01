package com.easycd.nyamnyam.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.easycd.nyamnyam.domain.usecase.MarkOnboardingDone
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface PermissionGuideEvent {
    /** 세 권한 창에 모두 답했다. 허용했는지와 상관없이 목록으로 간다. */
    data object AllAnswered : PermissionGuideEvent
}

/** S10 권한 안내. 다 답하면 다시 나오지 않도록 기록하고 목록으로 보낸다. */
@HiltViewModel
class PermissionGuideViewModel
    @Inject
    constructor(
        private val markOnboardingDone: MarkOnboardingDone,
    ) : ViewModel() {
        private val done = MutableStateFlow(false)
        val finished: StateFlow<Boolean> = done.asStateFlow()

        fun onEvent(event: PermissionGuideEvent) {
            when (event) {
                PermissionGuideEvent.AllAnswered ->
                    viewModelScope.launch {
                        markOnboardingDone()
                        done.value = true
                    }
            }
        }
    }
