package com.easycd.nyamnyam.feature.edit

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.easycd.nyamnyam.core.ui.notice.Notice
import com.easycd.nyamnyam.core.ui.notice.NoticeAction
import com.easycd.nyamnyam.domain.common.AppError
import com.easycd.nyamnyam.domain.common.Outcome
import com.easycd.nyamnyam.domain.model.AppPermission
import com.easycd.nyamnyam.domain.model.Category
import com.easycd.nyamnyam.domain.model.GeoPoint
import com.easycd.nyamnyam.domain.model.OpeningHours
import com.easycd.nyamnyam.domain.model.Photo
import com.easycd.nyamnyam.domain.model.PlaceId
import com.easycd.nyamnyam.domain.model.Region
import com.easycd.nyamnyam.domain.model.ResolvedAddress
import com.easycd.nyamnyam.domain.port.LocationProvider
import com.easycd.nyamnyam.domain.usecase.CheckOnline
import com.easycd.nyamnyam.domain.usecase.DiscardPhotos
import com.easycd.nyamnyam.domain.usecase.FindDuplicate
import com.easycd.nyamnyam.domain.usecase.GetPlace
import com.easycd.nyamnyam.domain.usecase.ImportPhoto
import com.easycd.nyamnyam.domain.usecase.LocateAddress
import com.easycd.nyamnyam.domain.usecase.OpenAppSettings
import com.easycd.nyamnyam.domain.usecase.ResolveCurrentAddress
import com.easycd.nyamnyam.domain.usecase.SavePlace
import com.easycd.nyamnyam.testing.FakeAddressResolver
import com.easycd.nyamnyam.testing.FakeConnectivity
import com.easycd.nyamnyam.testing.FakeExternalLinks
import com.easycd.nyamnyam.testing.FakeLocationProvider
import com.easycd.nyamnyam.testing.FakePermissionGate
import com.easycd.nyamnyam.testing.FakePhotoStore
import com.easycd.nyamnyam.testing.FakePlaceRepository
import com.easycd.nyamnyam.testing.FixedTime
import com.easycd.nyamnyam.testing.MAPO_SEOGYO
import com.easycd.nyamnyam.testing.MAPO_YEONNAM
import com.easycd.nyamnyam.testing.MainDispatcherExtension
import com.easycd.nyamnyam.testing.place
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class EditViewModelTest {
    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val here = ResolvedAddress("서울 마포구 연남동 239-10", MAPO_YEONNAM, GeoPoint(37.56, 126.92))
    private val repo = FakePlaceRepository()
    private val resolver = FakeAddressResolver(Outcome.Ok(here))
    private val gate = FakePermissionGate()
    private val photos = FakePhotoStore()
    private val links = FakeExternalLinks()
    private val connectivity = FakeConnectivity()

    private fun viewModel(
        handle: SavedStateHandle = SavedStateHandle(),
        location: LocationProvider = FakeLocationProvider(),
    ) = EditViewModel(
        savedState = handle,
        getPlace = GetPlace(repo),
        resolveCurrentAddress = ResolveCurrentAddress(gate, location, resolver),
        importPhoto = ImportPhoto(photos),
        discardPhotos = DiscardPhotos(photos),
        openAppSettings = OpenAppSettings(links),
        checkOnline = CheckOnline(connectivity),
        saver =
            EditSaver(
                LocateAddress(resolver),
                SavePlace(repo, FindDuplicate(repo), resolver, photos, FixedTime()),
            ),
    )

    @Test
    @DisplayName("새로 추가하면 위치 권한을 묻고, 허용하면 현재 위치 주소와 지역을 채운다")
    fun autoLocate() =
        runTest {
            val vm = viewModel()
            vm.effects.test { assertEquals(EditEffect.RequestLocationPermission, awaitItem()) }
            vm.onEvent(EditEvent.LocationPermissionResult(granted = true))
            val draft = vm.state.value.draft
            assertEquals(here.address, draft.address)
            assertEquals(MAPO_YEONNAM, draft.region)
            assertEquals(here.location, draft.location)
        }

    @Test
    @DisplayName("위치 권한을 다시 거절하면 '현재 위치를 쓸 수 없어요', 설정 열기를 누르면 앱 설정을 연다")
    fun locationDenied() =
        runTest {
            val vm = viewModel()
            vm.onEvent(EditEvent.LocationPermissionResult(granted = false))
            assertEquals(Notice.PermissionDenied(AppPermission.LOCATION), vm.state.value.notice)
            vm.onEvent(EditEvent.NoticeAnswered(NoticeAction.Confirm))
            assertEquals(1, links.settingsOpened)
            assertNull(vm.state.value.notice)
        }

    @Test
    @DisplayName("인터넷이나 GPS가 꺼져 있으면 '주소를 직접 적어 주세요'")
    fun noNetwork() =
        runTest {
            resolver.result = Outcome.Fail(AppError.NoNetwork)
            val vm = viewModel()
            vm.onEvent(EditEvent.LocationPermissionResult(granted = true))
            assertEquals(Notice.AddressManual, vm.state.value.notice)
            assertEquals("", vm.state.value.draft.address)
        }

    @Test
    @DisplayName("주소를 고치면 지역도 같이 바뀌고 좌표는 다시 찾는다")
    fun addressTyped() =
        runTest {
            val vm = viewModel()
            vm.onEvent(EditEvent.LocationPermissionResult(granted = true))
            vm.onEvent(EditEvent.AddressChanged("서울특별시 성동구 성수동1가 685"))
            val draft = vm.state.value.draft
            assertEquals(Region("서울", "성동구", "성수동1가"), draft.region)
            assertNull(draft.location)
        }

    @Test
    @DisplayName("이름과 주소를 비우고 저장하면 두 칸이 흔들리고 저장되지 않는다")
    fun missing() =
        runTest {
            val vm = viewModel()
            vm.onEvent(EditEvent.SaveClicked)
            val state = vm.state.value
            assertTrue(state.nameError && state.addressError)
            assertEquals(1, state.shake)
            assertTrue(repo.current.isEmpty())
        }

    @Test
    @DisplayName("저장하면 저장된 id를 알리고, 별점과 주차가 함께 저장된다")
    fun save() =
        runTest {
            val vm = viewModel()
            vm.effects.test {
                awaitItem()
                vm.onEvent(EditEvent.LocationPermissionResult(true))
                vm.onEvent(EditEvent.NameChanged("골목 손칼국수"))
                vm.onEvent(EditEvent.RatingChanged(RatingKind.TASTE, 5))
                vm.onEvent(EditEvent.SaveClicked)
                val saved = assertIs<EditEffect.Saved>(awaitItem())
                assertEquals(
                    5,
                    repo.current
                        .single { it.id == saved.id }
                        .rating.taste,
                )
            }
        }

    @Test
    @DisplayName("운영시간은 앞뒤 공백을 지워 저장되고, 접었다 펴도 적던 값이 남는다")
    fun hours() =
        runTest {
            val handle = SavedStateHandle()
            val vm = viewModel(handle)
            vm.onEvent(EditEvent.LocationPermissionResult(true))
            vm.onEvent(EditEvent.NameChanged("골목 손칼국수"))
            vm.onEvent(EditEvent.HoursChanged(" 매일 11:00~21:00, 월 휴무 "))

            assertEquals(
                OpeningHours(" 매일 11:00~21:00, 월 휴무 "),
                viewModel(handle)
                    .state.value.draft.hours,
            )
            vm.onEvent(EditEvent.SaveClicked)
            assertEquals(
                "매일 11:00~21:00, 월 휴무",
                repo.current
                    .single()
                    .hours.text,
            )
        }

    @Test
    @DisplayName("운영시간만 적고 닫아도 적던 내용이 있다고 묻는다")
    fun leaveWithHours() =
        runTest {
            val vm = viewModel()
            vm.onEvent(EditEvent.HoursChanged("매일"))
            vm.onEvent(EditEvent.CloseRequested)
            assertEquals(Notice.LeaveEditing, vm.state.value.notice)
        }

    @Test
    @DisplayName("같은 가게가 있으면 묻고, 그래도 저장하면 저장한다")
    fun duplicate() =
        runTest {
            repo.save(place(name = "골목 손칼국수", category = Category.ETC, region = MAPO_YEONNAM))
            val vm = viewModel()
            vm.onEvent(EditEvent.LocationPermissionResult(true))
            vm.onEvent(EditEvent.NameChanged("골목 손칼국수"))
            vm.onEvent(EditEvent.SaveClicked)
            assertIs<Notice.Duplicate>(vm.state.value.notice)
            vm.onEvent(EditEvent.NoticeAnswered(NoticeAction.Confirm))
            assertEquals(2, repo.current.size)
        }

    @Test
    @DisplayName("고친 주소를 지도에서 못 찾으면 묻고, 나중에를 누르면 좌표 없이 저장한다")
    fun notFound() =
        runTest {
            val vm = viewModel()
            resolver.result = Outcome.Fail(AppError.AddressNotFound)
            vm.onEvent(EditEvent.NameChanged("새 가게"))
            vm.onEvent(EditEvent.AddressChanged("서울 마포구 어딘가 1"))
            vm.onEvent(EditEvent.SaveClicked)
            assertEquals(Notice.LocationNotFound, vm.state.value.notice)
            vm.onEvent(EditEvent.NoticeAnswered(NoticeAction.Dismiss))
            assertNull(repo.current.single().location)
        }

    @Test
    @DisplayName("적던 내용을 두고 닫으면 묻고, 나가면 가져온 사진을 지운다")
    fun leave() =
        runTest {
            val vm = viewModel()
            vm.onEvent(EditEvent.PhotosPicked(listOf("content://1")))
            vm.onEvent(EditEvent.CloseRequested)
            assertEquals(Notice.LeaveEditing, vm.state.value.notice)
            vm.onEvent(EditEvent.NoticeAnswered(NoticeAction.Confirm))
            assertEquals(listOf(Photo("copy-of-content://1")), photos.deleted)
        }

    @Test
    @DisplayName("현재 위치 주소만 채워지고 아무것도 안 적었으면 묻지 않고 바로 닫는다")
    fun leaveAfterAutoFillOnly() =
        runTest {
            val vm = viewModel()
            vm.onEvent(EditEvent.LocationPermissionResult(granted = true))
            vm.effects.test {
                assertEquals(EditEffect.RequestLocationPermission, awaitItem())
                vm.onEvent(EditEvent.CloseRequested)
                assertEquals(EditEffect.Close, awaitItem())
            }
            assertEquals(null, vm.state.value.notice)
        }

    @Test
    @DisplayName("저장 공간이 모자라 사진을 못 가져오면 알리고, 사진 칸은 그대로다")
    fun photoStorageFull() =
        runTest {
            photos.importError = AppError.StorageFull
            val vm = viewModel()
            vm.onEvent(EditEvent.PhotosPicked(listOf("content://1")))
            assertEquals(Notice.StorageFull, vm.state.value.notice)
            assertEquals(emptyList(), vm.state.value.draft.photos)
        }

    @Test
    @DisplayName("사진은 5장까지, 끌어서 순서를 바꾸면 맨 앞이 대표가 된다")
    fun photos() =
        runTest {
            val vm = viewModel()
            vm.onEvent(EditEvent.PhotosPicked((1..7).map { "content://$it" }))
            assertEquals(5, vm.state.value.draft.photos.size)
            vm.onEvent(EditEvent.PhotoMoved(from = 2, to = 0))
            assertEquals(
                "copy-of-content://3",
                vm.state.value.draft.photos
                    .first()
                    .fileName,
            )
            vm.onEvent(EditEvent.PhotoRemoved(0))
            assertEquals(listOf(Photo("copy-of-content://3")), photos.deleted)
        }

    @Test
    @DisplayName("수정할 때는 내용이 채워진 채로 열리고 위치를 다시 묻지 않는다")
    fun editExisting() =
        runTest {
            val id = repo.save(place(name = "있던 가게"))
            val vm = viewModel(SavedStateHandle(mapOf(EditViewModel.PLACE_ID_KEY to id.value)))
            assertEquals("있던 가게", vm.state.value.draft.name)
            assertEquals(id, vm.state.value.draft.id)
            vm.onEvent(EditEvent.CloseRequested)
            assertNull(vm.state.value.notice)
            assertTrue(vm.state.value.draft.id != PlaceId.NEW)
        }

    @Test
    @DisplayName("인터넷이 없으면 위치 정하기를 열지 않고 '주소를 직접 적어 주세요'")
    fun pickOffline() =
        runTest {
            val vm = viewModel()
            connectivity.online = false
            vm.onEvent(EditEvent.PickOnMapRequested)
            assertEquals(Notice.AddressManual, vm.state.value.notice)
        }

    @Test
    @DisplayName("주소만 직접 적었으면 위치 정하기는 그 주소 자리에서 열린다")
    fun pickAtTypedAddress() =
        runTest {
            val vm = viewModel()
            vm.onEvent(EditEvent.AddressChanged("서울 마포구 연남동 239-10"))
            vm.effects.test {
                assertEquals(EditEffect.RequestLocationPermission, awaitItem())
                vm.onEvent(EditEvent.PickOnMapRequested)
                assertEquals(EditEffect.OpenPickLocation(Category.ETC, here.location), awaitItem())
            }
        }

    @Test
    @DisplayName("현재 위치를 찾는 중에 지도에서 자리를 정하면, 늦게 온 현재 위치가 덮어쓰지 않는다")
    fun pickedWinsOverSlowGps() =
        runTest {
            val gps = CompletableDeferred<Outcome<GeoPoint>>()
            val slow =
                object : LocationProvider {
                    override suspend fun current() = gps.await()
                }
            val handle = SavedStateHandle()
            val vm = viewModel(handle, slow)
            vm.onEvent(EditEvent.LocationPermissionResult(granted = true))
            val picked = ResolvedAddress("서울 마포구 양화로23길 10-5", MAPO_SEOGYO, GeoPoint(37.55, 126.92))
            vm.onEvent(EditEvent.LocationPicked(picked))
            gps.complete(Outcome.Ok(GeoPoint(37.56, 126.92)))
            advanceUntilIdle()
            assertEquals(picked.address, vm.state.value.draft.address)
            assertEquals(picked.location, vm.state.value.draft.location)
        }

    @Test
    @DisplayName("위치 정하기는 고른 종류와 지금 좌표로 열린다")
    fun pickOnline() =
        runTest {
            val vm = viewModel()
            vm.effects.test {
                awaitItem()
                vm.onEvent(EditEvent.LocationPermissionResult(true))
                vm.onEvent(EditEvent.CategoryPicked(Category.CHINESE))
                vm.onEvent(EditEvent.PickOnMapRequested)
                assertEquals(EditEffect.OpenPickLocation(Category.CHINESE, here.location), awaitItem())
            }
        }
}
