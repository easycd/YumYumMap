package com.easycd.nyamnyam.feature.detail

import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.easycd.nyamnyam.core.ui.notice.Notice
import com.easycd.nyamnyam.core.ui.notice.NoticeAction
import com.easycd.nyamnyam.domain.model.Place
import com.easycd.nyamnyam.domain.model.PlaceId
import com.easycd.nyamnyam.domain.usecase.DeletePlace
import com.easycd.nyamnyam.domain.usecase.ObservePlace
import com.easycd.nyamnyam.domain.usecase.OpenNaverSearch
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@Immutable
data class DetailUiState(
    val loading: Boolean = true,
    /** 지워졌거나 없는 맛집이면 null */
    val place: Place? = null,
    val notice: Notice? = null,
)

sealed interface DetailEvent {
    data object DeleteClicked : DetailEvent

    data object NaverSearchClicked : DetailEvent

    data class NoticeAnswered(
        val action: NoticeAction,
    ) : DetailEvent
}

sealed interface DetailEffect {
    data object Deleted : DetailEffect
}

/** S03 상세. 수정하고 돌아오면 바뀐 내용이 바로 보이도록 맛집을 구독한다. */
@HiltViewModel
class DetailViewModel
    @Inject
    constructor(
        savedState: SavedStateHandle,
        observePlace: ObservePlace,
        private val deletePlace: DeletePlace,
        private val openNaverSearch: OpenNaverSearch,
    ) : ViewModel() {
        private val id = PlaceId(savedState.get<Long>(PLACE_ID_KEY) ?: 0L)
        private val notice = MutableStateFlow<Notice?>(null)
        private var deleting = false

        val state: StateFlow<DetailUiState> =
            combine(
                observePlace(id),
                notice,
            ) { place, shown -> DetailUiState(loading = false, place = place, notice = shown) }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DetailUiState())

        private val effectChannel = Channel<DetailEffect>(Channel.BUFFERED)
        val effects: Flow<DetailEffect> = effectChannel.receiveAsFlow()

        fun onEvent(event: DetailEvent) {
            when (event) {
                DetailEvent.DeleteClicked -> notice.value = Notice.DeletePlace
                DetailEvent.NaverSearchClicked -> state.value.place?.let(openNaverSearch::invoke)
                is DetailEvent.NoticeAnswered -> answer(event.action)
            }
        }

        private fun answer(action: NoticeAction) {
            val shown = notice.value
            notice.value = null
            if (shown == Notice.DeletePlace && action == NoticeAction.Confirm && !deleting) {
                deleting = true
                viewModelScope.launch {
                    deletePlace(id)
                    effectChannel.send(DetailEffect.Deleted)
                }
            }
        }

        companion object {
            /** app의 경로 Route.Detail(placeId)와 같은 이름. */
            const val PLACE_ID_KEY = "placeId"
        }
    }
