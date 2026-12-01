package com.easycd.nyamnyam.feature.map

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.easycd.nyamnyam.core.ui.notice.Notice
import com.easycd.nyamnyam.core.ui.notice.NoticeAction
import com.easycd.nyamnyam.domain.common.AppError
import com.easycd.nyamnyam.domain.common.Outcome
import com.easycd.nyamnyam.domain.model.AppPermission
import com.easycd.nyamnyam.domain.model.GeoPoint
import com.easycd.nyamnyam.domain.model.MapPin
import com.easycd.nyamnyam.domain.model.Place
import com.easycd.nyamnyam.domain.model.PlaceFilter
import com.easycd.nyamnyam.domain.model.RegionChip
import com.easycd.nyamnyam.domain.model.RegionFilter
import com.easycd.nyamnyam.domain.state.PlaceFilterHolder
import com.easycd.nyamnyam.domain.usecase.GetCurrentLocation
import com.easycd.nyamnyam.domain.usecase.LocateMissingPlaces
import com.easycd.nyamnyam.domain.usecase.ObserveMapPins
import com.easycd.nyamnyam.domain.usecase.ObserveRegionChips
import com.easycd.nyamnyam.domain.usecase.OpenAppSettings
import com.easycd.nyamnyam.domain.usecase.OpenNaverSearch
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@Immutable
data class MapUiState(
    val loading: Boolean = true,
    val pins: List<MapPin> = emptyList(),
    val filter: PlaceFilter = PlaceFilter(),
    val regionChips: List<RegionFilter> = emptyList(),
    /** 고른 핀의 자리. 같은 자리의 맛집이 묶여 있으면 목록 말풍선을 띄운다. */
    val selected: GeoPoint? = null,
    val notice: Notice? = null,
    /** 내 위치. 위치 권한이 있을 때만 알고, 지도에 점으로 보여 준다. */
    val me: GeoPoint? = null,
) {
    val selectedPin: MapPin? get() = pins.firstOrNull { it.location == selected }
}

sealed interface MapEvent {
    data class PinTapped(
        val pin: MapPin,
    ) : MapEvent

    data object MapTapped : MapEvent

    data class RegionPicked(
        val region: RegionFilter,
    ) : MapEvent

    data object CategoryCleared : MapEvent

    data object MyLocationClicked : MapEvent

    data class LocationPermissionResult(
        val granted: Boolean,
    ) : MapEvent

    data class NaverSearchClicked(
        val place: Place,
    ) : MapEvent

    data class NoticeAnswered(
        val action: NoticeAction,
    ) : MapEvent
}

sealed interface MapEffect {
    data object RequestLocationPermission : MapEffect

    data class MoveTo(
        val point: GeoPoint,
    ) : MapEffect
}

/** S04 지도. 목록과 같은 지역·종류 조건을 쓴다. 같은 자리의 맛집은 핀 하나로 묶는다. */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class MapViewModel
    @Inject
    constructor(
        observeMapPins: ObserveMapPins,
        observeRegionChips: ObserveRegionChips,
        private val filter: PlaceFilterHolder,
        private val getCurrentLocation: GetCurrentLocation,
        private val openNaverSearch: OpenNaverSearch,
        private val openAppSettings: OpenAppSettings,
        private val locateMissingPlaces: LocateMissingPlaces,
    ) : ViewModel() {
        private val selected = MutableStateFlow<GeoPoint?>(null)
        private val notice = MutableStateFlow<Notice?>(null)
        private val me = MutableStateFlow<GeoPoint?>(null)
        private val pinsAndFilter = filter.flow.flatMapLatest { f -> observeMapPins(f).map { f to it } }

        val state: StateFlow<MapUiState> =
            combine(pinsAndFilter, observeRegionChips(), selected, notice, me) { (f, pins), chips, sel, shown, here ->
                MapUiState(
                    loading = false,
                    pins = pins,
                    filter = f,
                    regionChips = chipsWithSelection(chips, f.region),
                    selected = sel?.takeIf { point -> pins.any { it.location == point } },
                    notice = shown,
                    me = here,
                )
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MapUiState())

        private val effectChannel = Channel<MapEffect>(Channel.BUFFERED)
        val effects: Flow<MapEffect> = effectChannel.receiveAsFlow()

        init {
            // 권한을 이미 받았으면 내 위치 점을 바로 보여 준다. 권한이 없으면 묻지 않고 넘어간다(버튼을 누를 때 묻는다).
            viewModelScope.launch { (getCurrentLocation() as? Outcome.Ok)?.let { me.value = it.value } }
            // 좌표 없이 저장된 곳이 있으면 지금 좌표를 찾아 핀으로 보여 준다.
            viewModelScope.launch { locateMissingPlaces() }
        }

        fun onEvent(event: MapEvent) {
            when (event) {
                is MapEvent.PinTapped -> selected.value = event.pin.location
                MapEvent.MapTapped -> selected.value = null
                is MapEvent.RegionPicked -> pickRegion(event.region)
                MapEvent.CategoryCleared -> filter.setCategory(null)
                MapEvent.MyLocationClicked -> send(MapEffect.RequestLocationPermission)
                is MapEvent.LocationPermissionResult -> if (event.granted) moveToMe() else denied()
                is MapEvent.NaverSearchClicked -> openNaverSearch(event.place)
                is MapEvent.NoticeAnswered -> answer(event.action)
            }
        }

        private fun pickRegion(region: RegionFilter) {
            selected.value = null
            filter.setRegion(region)
        }

        private fun moveToMe() {
            viewModelScope.launch {
                when (val here = getCurrentLocation()) {
                    is Outcome.Ok -> {
                        me.value = here.value
                        effectChannel.send(MapEffect.MoveTo(here.value))
                    }
                    is Outcome.Fail -> if (here.error is AppError.PermissionDenied) denied()
                }
            }
        }

        private fun denied() {
            notice.value = Notice.PermissionDenied(AppPermission.LOCATION)
        }

        private fun answer(action: NoticeAction) {
            val shown = notice.value
            notice.value = null
            if (shown is Notice.PermissionDenied && action == NoticeAction.Confirm) openAppSettings()
        }

        private fun send(effect: MapEffect) {
            viewModelScope.launch { effectChannel.send(effect) }
        }

        private fun chipsWithSelection(
            chips: List<RegionChip>,
            region: RegionFilter,
        ): List<RegionFilter> {
            val top = chips.map { it.filter }
            return if (region == RegionFilter.All || region in top) top else listOf(region) + top
        }
    }
