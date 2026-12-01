package com.easycd.nyamnyam.feature.edit

import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.easycd.nyamnyam.domain.common.Outcome
import com.easycd.nyamnyam.domain.model.Category
import com.easycd.nyamnyam.domain.model.GeoPoint
import com.easycd.nyamnyam.domain.model.ResolvedAddress
import com.easycd.nyamnyam.domain.usecase.GetCurrentLocation
import com.easycd.nyamnyam.domain.usecase.ResolveAddressAt
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@Immutable
data class PickLocationUiState(
    val category: Category = Category.DEFAULT,
    /** 지도를 처음 놓을 자리. 적혀 있던 주소의 좌표, 없으면 현재 위치. 모르면 null */
    val start: GeoPoint? = null,
    val ready: Boolean = false,
    /** 지도를 끄는 중이거나 주소를 찾는 중 */
    val busy: Boolean = false,
    val resolved: ResolvedAddress? = null,
)

sealed interface PickLocationEvent {
    data object MapMoving : PickLocationEvent

    data class MapStopped(
        val center: GeoPoint,
    ) : PickLocationEvent
}

/**
 * S09 위치 정하기. 핀은 화면 가운데에 두고 지도를 움직이면, 멈췄을 때 핀 자리의 주소를 찾는다.
 */
@HiltViewModel
class PickLocationViewModel
    @Inject
    constructor(
        savedState: SavedStateHandle,
        private val resolveAddressAt: ResolveAddressAt,
        private val getCurrentLocation: GetCurrentLocation,
    ) : ViewModel() {
        private val mutable =
            MutableStateFlow(
                PickLocationUiState(
                    category = Category.fromKey(savedState.get<String>(CATEGORY_KEY) ?: Category.DEFAULT.key),
                    start = parsePoint(savedState.get<String>(AT_KEY)),
                ),
            )
        val state: StateFlow<PickLocationUiState> = mutable.asStateFlow()
        private var job: Job? = null

        init {
            if (mutable.value.start == null) {
                viewModelScope.launch {
                    val here = (getCurrentLocation() as? Outcome.Ok)?.value
                    mutable.update { it.copy(start = here, ready = true) }
                }
            } else {
                mutable.update { it.copy(ready = true) }
            }
        }

        fun onEvent(event: PickLocationEvent) {
            when (event) {
                PickLocationEvent.MapMoving -> {
                    job?.cancel()
                    mutable.update { it.copy(busy = true) }
                }
                is PickLocationEvent.MapStopped -> resolve(event.center)
            }
        }

        private fun resolve(center: GeoPoint) {
            job?.cancel()
            mutable.update { it.copy(busy = true) }
            job =
                viewModelScope.launch {
                    delay(SETTLE_MS)
                    val found = (resolveAddressAt(center) as? Outcome.Ok)?.value
                    mutable.update { it.copy(busy = false, resolved = found) }
                }
        }

        companion object {
            /** app의 경로 Route.PickLocation(category, at)과 같은 이름. */
            const val CATEGORY_KEY = "category"
            const val AT_KEY = "at"

            /** 지도가 완전히 멈춘 뒤 주소를 찾는다. 손을 떼자마자 여러 번 찾지 않게 한다. */
            private const val SETTLE_MS = 250L

            fun encodePoint(point: GeoPoint?): String = point?.let { "${it.lat},${it.lng}" }.orEmpty()

            fun parsePoint(text: String?): GeoPoint? {
                val parts = text?.split(",")?.mapNotNull { it.toDoubleOrNull() } ?: return null
                return if (parts.size == 2) GeoPoint(parts[0], parts[1]) else null
            }
        }
    }
