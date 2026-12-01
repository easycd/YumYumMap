package com.easycd.nyamnyam.domain

import app.cash.turbine.test
import com.easycd.nyamnyam.domain.common.AppError
import com.easycd.nyamnyam.domain.common.Outcome
import com.easycd.nyamnyam.domain.model.AppPermission
import com.easycd.nyamnyam.domain.model.BackupLocation
import com.easycd.nyamnyam.domain.model.Category
import com.easycd.nyamnyam.domain.model.DraftError
import com.easycd.nyamnyam.domain.model.GeoPoint
import com.easycd.nyamnyam.domain.model.Photo
import com.easycd.nyamnyam.domain.model.PlaceDraft
import com.easycd.nyamnyam.domain.model.PlaceFilter
import com.easycd.nyamnyam.domain.model.PlaceId
import com.easycd.nyamnyam.domain.model.PlaceSort
import com.easycd.nyamnyam.domain.model.Rating
import com.easycd.nyamnyam.domain.model.RegionFilter
import com.easycd.nyamnyam.domain.model.ResolvedAddress
import com.easycd.nyamnyam.domain.model.RestoreMode
import com.easycd.nyamnyam.domain.model.RestoreResult
import com.easycd.nyamnyam.domain.model.ShareContent
import com.easycd.nyamnyam.domain.model.ShareList
import com.easycd.nyamnyam.domain.state.PlaceFilterHolder
import com.easycd.nyamnyam.domain.usecase.BuildShareList
import com.easycd.nyamnyam.domain.usecase.CreateBackup
import com.easycd.nyamnyam.domain.usecase.DeletePlace
import com.easycd.nyamnyam.domain.usecase.FindDuplicate
import com.easycd.nyamnyam.domain.usecase.FormatShare
import com.easycd.nyamnyam.domain.usecase.LocateMissingPlaces
import com.easycd.nyamnyam.domain.usecase.ObserveCategoryCounts
import com.easycd.nyamnyam.domain.usecase.ObserveMapPins
import com.easycd.nyamnyam.domain.usecase.ObservePlaces
import com.easycd.nyamnyam.domain.usecase.ObserveRegionChips
import com.easycd.nyamnyam.domain.usecase.ObserveRegionTree
import com.easycd.nyamnyam.domain.usecase.ResolveCurrentAddress
import com.easycd.nyamnyam.domain.usecase.RestoreBackup
import com.easycd.nyamnyam.domain.usecase.SavePlace
import com.easycd.nyamnyam.domain.usecase.SaveResult
import com.easycd.nyamnyam.domain.usecase.SearchPlacesByName
import com.easycd.nyamnyam.domain.usecase.SendShare
import com.easycd.nyamnyam.testing.BUSAN
import com.easycd.nyamnyam.testing.FakeAddressResolver
import com.easycd.nyamnyam.testing.FakeBackupStore
import com.easycd.nyamnyam.testing.FakeChannel
import com.easycd.nyamnyam.testing.FakeConnectivity
import com.easycd.nyamnyam.testing.FakeLocationProvider
import com.easycd.nyamnyam.testing.FakePermissionGate
import com.easycd.nyamnyam.testing.FakePhotoStore
import com.easycd.nyamnyam.testing.FakePlaceRepository
import com.easycd.nyamnyam.testing.FakeSettingsStore
import com.easycd.nyamnyam.testing.FakeTextFormatter
import com.easycd.nyamnyam.testing.FixedTime
import com.easycd.nyamnyam.testing.MAPO_SEOGYO
import com.easycd.nyamnyam.testing.MAPO_YEONNAM
import com.easycd.nyamnyam.testing.SEONGDONG
import com.easycd.nyamnyam.testing.T0
import com.easycd.nyamnyam.testing.place
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class UseCaseTest {
    private val sample =
        listOf(
            place(1, "골목 손칼국수", Category.KOREAN, MAPO_YEONNAM, createdAt = T0.plusSeconds(60)),
            place(2, "화덕피자 온도", Category.WESTERN, MAPO_SEOGYO, GeoPoint(37.55, 126.91), Rating(4, 5, 5)),
            place(3, "성수 양꼬치", Category.CHINESE, SEONGDONG, GeoPoint(37.54, 127.05), Rating(5, 3, 4)),
            place(4, "광안 바다횟집", Category.ETC, BUSAN, location = null, rating = Rating.NONE),
        )

    private fun saver(
        repo: FakePlaceRepository,
        resolver: FakeAddressResolver = FakeAddressResolver(),
        photos: FakePhotoStore = FakePhotoStore(),
    ) = SavePlace(repo, FindDuplicate(repo), resolver, photos, FixedTime())

    // 목록

    @Test
    @DisplayName("목록은 조건으로 거르고 최신순으로 정렬한다")
    fun case01() =
        runTest {
            val result = ObservePlaces(FakePlaceRepository(sample))(PlaceFilter(RegionFilter.Sido("서울"))).first()
            assertEquals(listOf(1L, 3L, 2L), result.map { it.id.value })
        }

    @Test
    @DisplayName("저장하면 목록이 저절로 갱신된다")
    fun case02() =
        runTest {
            val repo = FakePlaceRepository(sample)
            ObservePlaces(repo)(PlaceFilter(category = Category.KOREAN)).test {
                assertEquals(1, awaitItem().size)
                repo.save(place(name = "새 국밥집", createdAt = T0.plusSeconds(120)))
                assertEquals(listOf("새 국밥집", "골목 손칼국수"), awaitItem().map { it.name })
            }
        }

    @Test
    @DisplayName("조건 보관함은 지역과 종류만 지우고 정렬은 남긴다")
    fun case03() {
        val holder = PlaceFilterHolder()
        holder.setRegion(RegionFilter.Sido("서울"))
        holder.setCategory(Category.CHINESE)
        holder.toggleSort()
        holder.clear()
        assertEquals(PlaceFilter(sort = PlaceSort.TOP_RATED), holder.flow.value)
    }

    // 저장

    @Test
    @DisplayName("필수 항목이 빠지면 저장하지 않는다")
    fun case04() =
        runTest {
            val repo = FakePlaceRepository()
            val result = saver(repo)(PlaceDraft(name = "가게"))
            assertEquals(SaveResult.Invalid(setOf(DraftError.ADDRESS_REQUIRED)), result)
            assertTrue(repo.current.isEmpty())
        }

    @Test
    @DisplayName("이름 시 동 종류가 모두 같으면 같은 가게라고 알린다")
    fun case05() =
        runTest {
            val repo = FakePlaceRepository(sample)
            val draft = PlaceDraft(name = " 골목 손칼국수 ", category = Category.KOREAN, address = "x", region = MAPO_YEONNAM)
            val result = saver(repo)(draft)
            assertIs<SaveResult.Duplicate>(result)
            assertEquals(PlaceId(1), result.existing.id)
            assertEquals(4, repo.current.size)
        }

    @Test
    @DisplayName("종류가 다르면 같은 가게가 아니다")
    fun case06() =
        runTest {
            val repo = FakePlaceRepository(sample)
            val draft = PlaceDraft(name = "골목 손칼국수", category = Category.ETC, address = "x", region = MAPO_YEONNAM)
            assertIs<SaveResult.Saved>(saver(repo)(draft))
        }

    @Test
    @DisplayName("같은 가게를 그래도 저장하면 먼저 있던 곳과 같은 자리에 꽂힌다")
    fun case07() =
        runTest {
            val repo = FakePlaceRepository(sample)
            val draft =
                PlaceDraft(
                    name = "골목 손칼국수",
                    category = Category.KOREAN,
                    address = "x",
                    region = MAPO_YEONNAM,
                    location = GeoPoint(1.0, 2.0),
                )
            val saved = saver(repo)(draft, allowDuplicate = true)
            assertIs<SaveResult.Saved>(saved)
            assertEquals(sample[0].location, repo.get(saved.id)?.location)
        }

    @Test
    @DisplayName("수정할 때는 자기 자신을 중복으로 보지 않는다")
    fun case08() =
        runTest {
            val repo = FakePlaceRepository(sample)
            val draft = PlaceDraft.from(sample[0]).copy(memo = "면이 쫄깃해요")
            assertEquals(SaveResult.Saved(PlaceId(1)), saver(repo)(draft))
            assertEquals("면이 쫄깃해요", repo.get(PlaceId(1))?.memo)
            assertEquals(sample[0].createdAt, repo.get(PlaceId(1))?.createdAt)
        }

    @Test
    @DisplayName("직접 적은 주소는 좌표와 지역을 찾아서 저장한다")
    fun case09() =
        runTest {
            val repo = FakePlaceRepository()
            val resolved = ResolvedAddress("서울 마포구 동교로38길 12", MAPO_YEONNAM, GeoPoint(37.56, 126.92))
            val result =
                saver(
                    repo,
                    FakeAddressResolver(Outcome.Ok(resolved)),
                )(PlaceDraft(name = "가게", address = "서울 마포구 동교로38길 12"))
            val saved = repo.get((result as SaveResult.Saved).id)!!
            assertEquals(MAPO_YEONNAM, saved.region)
            assertEquals(resolved.location, saved.location)
            assertEquals(T0, saved.createdAt)
        }

    @Test
    @DisplayName("좌표를 못 찾아도 저장되고 지역은 주소 글자에서 따낸다")
    fun case10() =
        runTest {
            val repo = FakePlaceRepository()
            val result = saver(repo)(PlaceDraft(name = "가게", address = "서울 마포구 연남동 1"))
            val saved = repo.get((result as SaveResult.Saved).id)!!
            assertNull(saved.location)
            assertEquals(MAPO_YEONNAM, saved.region)
        }

    @Test
    @DisplayName("수정하면서 뺀 사진은 파일도 지운다")
    fun case11() =
        runTest {
            val a = Photo("a.jpg")
            val b = Photo("b.jpg")
            val repo = FakePlaceRepository(listOf(place(1, photos = listOf(a, b))))
            val photos = FakePhotoStore()
            saver(repo, photos = photos)(PlaceDraft.from(repo.current[0]).copy(photos = listOf(b)))
            assertEquals(listOf(a), photos.deleted)
        }

    @Test
    @DisplayName("맛집을 지우면 사진 파일도 지운다")
    fun case12() =
        runTest {
            val repo = FakePlaceRepository(listOf(place(1, photos = listOf(Photo("a.jpg")))))
            val photos = FakePhotoStore()
            DeletePlace(repo, photos)(PlaceId(1))
            assertTrue(repo.current.isEmpty())
            assertEquals(listOf(Photo("a.jpg")), photos.deleted)
        }

    // 주소

    @Test
    @DisplayName("위치 권한이 없으면 현재 주소를 찾지 않는다")
    fun case13() =
        runTest {
            val result =
                ResolveCurrentAddress(FakePermissionGate(emptySet()), FakeLocationProvider(), FakeAddressResolver())()
            assertEquals(Outcome.Fail(AppError.PermissionDenied(AppPermission.LOCATION)), result)
        }

    @Test
    @DisplayName("GPS가 꺼져 있으면 그 오류를 그대로 알린다")
    fun case14() =
        runTest {
            val location = FakeLocationProvider(Outcome.Fail(AppError.LocationOff))
            assertEquals(
                Outcome.Fail(AppError.LocationOff),
                ResolveCurrentAddress(FakePermissionGate(), location, FakeAddressResolver())(),
            )
        }

    // 찾기

    @Test
    @DisplayName("지역 목록은 맛집이 있는 지역만 맛집 많은 순으로 나온다")
    fun case15() =
        runTest {
            val tree = ObserveRegionTree(FakePlaceRepository(sample))().first()
            assertEquals(listOf("서울" to 3, "부산" to 1), tree.map { it.name to it.count })
            assertEquals(listOf("마포구" to 2, "성동구" to 1), tree[0].children.map { it.name to it.count })
            assertEquals(listOf("서교동", "연남동"), tree[0].children[0].children.map { it.name })
        }

    @Test
    @DisplayName("지역 칩은 시군구 단위로 5개까지")
    fun case16() =
        runTest {
            val many =
                (1..7).map { place(it.toLong(), region = MAPO_YEONNAM.copy(sigungu = "구$it")) } +
                    place(8, region = MAPO_YEONNAM.copy(sigungu = "구7"))
            val chips = ObserveRegionChips(FakePlaceRepository(many))().first()
            assertEquals(5, chips.size)
            assertEquals("서울 구7", chips.first().filter.label)
        }

    @Test
    @DisplayName("가게 이름 일부로 찾고 가나다순으로 보여 준다")
    fun case17() =
        runTest {
            val search = SearchPlacesByName(FakePlaceRepository(sample))
            assertEquals(listOf("골목 손칼국수"), search("칼국수").first().map { it.name })
            assertEquals(listOf("골목 손칼국수", "광안 바다횟집", "성수 양꼬치", "화덕피자 온도"), search("").first().map { it.name })
        }

    @Test
    @DisplayName("음식 종류는 맛집이 있는 것만 나온다")
    fun case18() =
        runTest {
            val counts = ObserveCategoryCounts(FakePlaceRepository(sample.take(2)))().first()
            assertEquals(listOf(Category.KOREAN, Category.WESTERN), counts.map { it.category })
        }

    // 지도

    @Test
    @DisplayName("같은 자리의 맛집은 한 핀으로 묶고 좌표 없는 곳은 뺀다")
    fun case19() =
        runTest {
            val twin = place(5, "골목 손칼국수", createdAt = T0.plusSeconds(600))
            val pins = ObserveMapPins(FakePlaceRepository(sample + twin))(PlaceFilter()).first()
            assertEquals(3, pins.size)
            val stacked = pins.single { it.isStacked }
            assertEquals(listOf(5L, 1L), stacked.places.map { it.id.value })
            assertTrue(pins.none { pin -> pin.places.any { it.id.value == 4L } })
        }

    // 보내기

    @Test
    @DisplayName("보낼 지역에 맛집이 50곳을 넘으면 최신순 50곳만 담는다")
    fun case20() =
        runTest {
            val many = (1..63L).map { place(it, name = "가게$it", createdAt = T0.plusSeconds(it)) }
            val result = BuildShareList(FakePlaceRepository(many))(RegionFilter.Sigungu("서울", "마포구"))
            assertIs<ShareList.OverLimit>(result)
            assertEquals(63, result.total)
            assertEquals(50, result.firstBatch.size)
            assertEquals("가게63", result.firstBatch.first().name)
        }

    @Test
    @DisplayName("보낼 지역에 맛집이 없으면 빈 결과")
    fun case21() =
        runTest {
            assertEquals(ShareList.Empty, BuildShareList(FakePlaceRepository(sample))(RegionFilter.Sido("제주")))
        }

    @Test
    @DisplayName("카카오톡이 없으면 보내지 않고 알린다")
    fun case22() =
        runTest {
            val kakao = FakeChannel("kakaotalk", available = false)
            val send = SendShare(setOf(kakao), FormatShare(setOf(FakeTextFormatter())))
            assertEquals(Outcome.Fail(AppError.KakaoTalkMissing), send("kakaotalk", "text", sample))
            assertTrue(kakao.sent.isEmpty())
        }

    @Test
    @DisplayName("고른 채널과 모양으로 보낸다")
    fun case23() =
        runTest {
            val clipboard = FakeChannel("clipboard")
            val send = SendShare(setOf(FakeChannel("kakaotalk"), clipboard), FormatShare(setOf(FakeTextFormatter())))
            assertEquals(Outcome.Ok(Unit), send("clipboard", "text", sample.take(2)))
            assertEquals(listOf<ShareContent>(ShareContent.Text("골목 손칼국수\n화덕피자 온도")), clipboard.sent)
        }

    // 백업

    @Test
    @DisplayName("백업을 만들면 마지막 백업 날짜를 기록한다")
    fun case24() =
        runTest {
            val store = FakeBackupStore()
            val settings = FakeSettingsStore()
            CreateBackup(FakePlaceRepository(sample), store, settings, FixedTime())(BackupLocation("file"))
            assertEquals(sample, store.written)
            assertEquals(T0, settings.current.lastBackupAt)
        }

    @Test
    @DisplayName("백업 만들기에 실패하면 날짜를 기록하지 않는다")
    fun case25() =
        runTest {
            val settings = FakeSettingsStore()
            val store = FakeBackupStore(writeResult = Outcome.Fail(AppError.StorageFull))
            val result = CreateBackup(FakePlaceRepository(sample), store, settings, FixedTime())(BackupLocation("file"))
            assertEquals(Outcome.Fail(AppError.StorageFull), result)
            assertNull(settings.current.lastBackupAt)
        }

    @Test
    @DisplayName("합치기는 같은 가게를 건너뛰고 나머지만 더한다")
    fun case26() =
        runTest {
            val repo = FakePlaceRepository(sample)
            val incoming = listOf(place(9, "골목 손칼국수", photos = listOf(Photo("dup.jpg"))), place(10, "새 가게"))
            val photos = FakePhotoStore()
            val result =
                RestoreBackup(
                    repo,
                    FakeBackupStore(readResult = Outcome.Ok(incoming)),
                    photos,
                )(BackupLocation("f"), RestoreMode.MERGE)
            assertEquals(Outcome.Ok(RestoreResult(added = 1, skipped = 1)), result)
            assertEquals(5, repo.current.size)
            assertEquals(listOf(Photo("dup.jpg")), photos.deleted)
        }

    @Test
    @DisplayName("바꾸기는 지금 목록을 지우고 백업 내용만 남긴다")
    fun case27() =
        runTest {
            val repo = FakePlaceRepository(sample)
            val result =
                RestoreBackup(
                    repo,
                    FakeBackupStore(readResult = Outcome.Ok(listOf(place(9, "새 가게")))),
                    FakePhotoStore(),
                )(BackupLocation("f"), RestoreMode.REPLACE)
            assertEquals(Outcome.Ok(RestoreResult(added = 1, skipped = 0)), result)
            assertEquals(listOf("새 가게"), repo.current.map { it.name })
        }

    @Test
    @DisplayName("읽을 수 없는 백업이면 지금 목록은 그대로다")
    fun case28() =
        runTest {
            val repo = FakePlaceRepository(sample)
            val store = FakeBackupStore(readResult = Outcome.Fail(AppError.Backup.Corrupted))
            val result = RestoreBackup(repo, store, FakePhotoStore())(BackupLocation("f"), RestoreMode.REPLACE)
            assertEquals(Outcome.Fail(AppError.Backup.Corrupted), result)
            assertEquals(sample, repo.current)
        }

    @Test
    @DisplayName("좌표 없이 저장된 곳은 인터넷이 될 때 주소로 좌표를 채운다. 지역은 그대로 둔다")
    fun locateMissing() =
        runTest {
            val repo = FakePlaceRepository(listOf(place(id = 1, location = null), place(id = 2, name = "있는 곳")))
            val point = GeoPoint(37.1, 127.1)
            val resolver = FakeAddressResolver(Outcome.Ok(ResolvedAddress("다른 주소", BUSAN, point)))

            assertEquals(0, LocateMissingPlaces(repo, resolver, FakeConnectivity(online = false))())
            assertNull(repo.get(PlaceId(1))!!.location)

            assertEquals(1, LocateMissingPlaces(repo, resolver, FakeConnectivity())())
            val filled = repo.get(PlaceId(1))!!
            assertEquals(point, filled.location)
            assertEquals(MAPO_YEONNAM, filled.region)
        }
}
