package com.easycd.nyamnyam.feature.map

import app.cash.turbine.test
import com.easycd.nyamnyam.core.ui.notice.Notice
import com.easycd.nyamnyam.core.ui.notice.NoticeAction
import com.easycd.nyamnyam.domain.model.AppPermission
import com.easycd.nyamnyam.domain.model.Category
import com.easycd.nyamnyam.domain.model.GeoPoint
import com.easycd.nyamnyam.domain.model.RegionFilter
import com.easycd.nyamnyam.domain.state.PlaceFilterHolder
import com.easycd.nyamnyam.domain.usecase.GetCurrentLocation
import com.easycd.nyamnyam.domain.usecase.LocateMissingPlaces
import com.easycd.nyamnyam.domain.usecase.ObserveMapPins
import com.easycd.nyamnyam.domain.usecase.ObserveRegionChips
import com.easycd.nyamnyam.domain.usecase.OpenAppSettings
import com.easycd.nyamnyam.domain.usecase.OpenNaverSearch
import com.easycd.nyamnyam.testing.BUSAN
import com.easycd.nyamnyam.testing.FakeAddressResolver
import com.easycd.nyamnyam.testing.FakeConnectivity
import com.easycd.nyamnyam.testing.FakeExternalLinks
import com.easycd.nyamnyam.testing.FakeLocationProvider
import com.easycd.nyamnyam.testing.FakePermissionGate
import com.easycd.nyamnyam.testing.FakePlaceRepository
import com.easycd.nyamnyam.testing.MAPO_YEONNAM
import com.easycd.nyamnyam.testing.MainDispatcherExtension
import com.easycd.nyamnyam.testing.place
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MapViewModelTest {
    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val spot = GeoPoint(37.56, 126.92)
    private val repo =
        FakePlaceRepository(
            listOf(
                place(1, "골목 손칼국수", Category.KOREAN, MAPO_YEONNAM, spot),
                place(2, "골목 손칼국수", Category.KOREAN, MAPO_YEONNAM, spot),
                place(3, "광안 바다횟집", Category.ETC, BUSAN, GeoPoint(35.15, 129.11)),
                place(4, "좌표 없음", Category.ETC, BUSAN, location = null),
            ),
        )
    private val gate = FakePermissionGate()
    private val links = FakeExternalLinks()
    private val filter = PlaceFilterHolder()

    private fun viewModel() =
        MapViewModel(
            ObserveMapPins(repo),
            ObserveRegionChips(repo),
            filter,
            GetCurrentLocation(gate, FakeLocationProvider(Ok(GeoPoint(37.5, 127.0)))),
            OpenNaverSearch(links),
            OpenAppSettings(links),
            LocateMissingPlaces(repo, FakeAddressResolver(), FakeConnectivity()),
        )

    @Test
    @DisplayName("같은 자리의 맛집은 핀 하나로 묶고, 좌표 없는 맛집은 지도에 없다")
    fun pins() =
        runTest {
            viewModel().state.test {
                val pins = expectMostRecentItem().pins
                assertEquals(2, pins.size)
                assertEquals(2, pins.single { it.location == spot }.places.size)
            }
        }

    @Test
    @DisplayName("핀을 누르면 말풍선, 지도 빈 곳을 누르면 닫힘. 지역을 바꾸면 닫힌다")
    fun select() =
        runTest {
            val vm = viewModel()
            vm.state.test {
                val pin = expectMostRecentItem().pins.first { it.location == spot }
                vm.onEvent(MapEvent.PinTapped(pin))
                assertTrue(expectMostRecentItem().selectedPin?.isStacked == true)
                vm.onEvent(MapEvent.MapTapped)
                assertNull(expectMostRecentItem().selectedPin)
                vm.onEvent(MapEvent.PinTapped(pin))
                vm.onEvent(MapEvent.RegionPicked(RegionFilter.Sido("부산")))
                val after = expectMostRecentItem()
                assertNull(after.selectedPin)
                assertEquals(1, after.pins.size)
            }
        }

    @Test
    @DisplayName("'한식만 보는 중'을 누르면 종류 조건이 풀린다")
    fun categoryCleared() =
        runTest {
            filter.setCategory(Category.KOREAN)
            val vm = viewModel()
            vm.onEvent(MapEvent.CategoryCleared)
            assertNull(filter.flow.value.category)
        }

    @Test
    @DisplayName("내 위치: 권한이 있으면 현재 위치로 옮기고, 다시 거절하면 '현재 위치를 쓸 수 없어요'")
    fun myLocation() =
        runTest {
            val vm = viewModel()
            vm.effects.test {
                vm.onEvent(MapEvent.MyLocationClicked)
                assertEquals(MapEffect.RequestLocationPermission, awaitItem())
                vm.onEvent(MapEvent.LocationPermissionResult(true))
                assertEquals(MapEffect.MoveTo(GeoPoint(37.5, 127.0)), awaitItem())
            }
            vm.state.test {
                vm.onEvent(MapEvent.LocationPermissionResult(false))
                assertEquals(Notice.PermissionDenied(AppPermission.LOCATION), expectMostRecentItem().notice)
                vm.onEvent(MapEvent.NoticeAnswered(NoticeAction.Confirm))
                assertEquals(1, links.settingsOpened)
                cancelAndIgnoreRemainingEvents()
            }
        }
}

private fun <T> Ok(value: T) =
    com.easycd.nyamnyam.domain.common.Outcome
        .Ok(value)
