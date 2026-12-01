package com.easycd.nyamnyam.testing

import com.easycd.nyamnyam.domain.common.AppError
import com.easycd.nyamnyam.domain.common.Outcome
import com.easycd.nyamnyam.domain.model.AppPermission
import com.easycd.nyamnyam.domain.model.AppSettings
import com.easycd.nyamnyam.domain.model.BackupInfo
import com.easycd.nyamnyam.domain.model.BackupLocation
import com.easycd.nyamnyam.domain.model.Category
import com.easycd.nyamnyam.domain.model.GeoPoint
import com.easycd.nyamnyam.domain.model.Parking
import com.easycd.nyamnyam.domain.model.PermissionState
import com.easycd.nyamnyam.domain.model.Photo
import com.easycd.nyamnyam.domain.model.Place
import com.easycd.nyamnyam.domain.model.PlaceId
import com.easycd.nyamnyam.domain.model.Rating
import com.easycd.nyamnyam.domain.model.Region
import com.easycd.nyamnyam.domain.model.ResolvedAddress
import com.easycd.nyamnyam.domain.model.ShareContent
import com.easycd.nyamnyam.domain.model.ThemeMode
import com.easycd.nyamnyam.domain.port.AddressResolver
import com.easycd.nyamnyam.domain.port.BackupStore
import com.easycd.nyamnyam.domain.port.Connectivity
import com.easycd.nyamnyam.domain.port.ExternalLinks
import com.easycd.nyamnyam.domain.port.LocationProvider
import com.easycd.nyamnyam.domain.port.PermissionGate
import com.easycd.nyamnyam.domain.port.PhotoStore
import com.easycd.nyamnyam.domain.port.PlaceRepository
import com.easycd.nyamnyam.domain.port.SettingsStore
import com.easycd.nyamnyam.domain.port.ShareChannel
import com.easycd.nyamnyam.domain.port.ShareFormatter
import com.easycd.nyamnyam.domain.port.TimeProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.time.Instant

val MAPO_YEONNAM = Region("서울", "마포구", "연남동")
val MAPO_SEOGYO = Region("서울", "마포구", "서교동")
val SEONGDONG = Region("서울", "성동구", "성수동")
val BUSAN = Region("부산", "수영구", "광안동")
val T0: Instant = Instant.parse("2026-12-01T00:00:00Z")

fun place(
    id: Long = 0,
    name: String = "골목 손칼국수",
    category: Category = Category.KOREAN,
    region: Region = MAPO_YEONNAM,
    location: GeoPoint? = GeoPoint(37.56, 126.92),
    rating: Rating = Rating(5, 4, 4),
    photos: List<Photo> = emptyList(),
    createdAt: Instant = T0,
) = Place(
    id = PlaceId(id),
    name = name,
    category = category,
    address = "${region.fullLabel} 1",
    region = region,
    location = location,
    rating = rating,
    parking = Parking.UNKNOWN,
    memo = "",
    photos = photos,
    createdAt = createdAt,
)

class FakePlaceRepository(
    initial: List<Place> = emptyList(),
) : PlaceRepository {
    private val state = MutableStateFlow(initial)
    private var nextId = (initial.maxOfOrNull { it.id.value } ?: 0) + 1

    val current: List<Place> get() = state.value

    override fun observeAll(): Flow<List<Place>> = state

    override fun observe(id: PlaceId): Flow<Place?> = state.map { all -> all.firstOrNull { it.id == id } }

    override suspend fun get(id: PlaceId): Place? = state.value.firstOrNull { it.id == id }

    override suspend fun getAll(): List<Place> = state.value

    override suspend fun save(place: Place): PlaceId {
        val saved = if (place.id.isNew) place.copy(id = PlaceId(nextId++)) else place
        state.update { all -> all.filterNot { it.id == saved.id } + saved }
        return saved.id
    }

    override suspend fun delete(id: PlaceId) = state.update { all -> all.filterNot { it.id == id } }

    override suspend fun addAll(places: List<Place>) = places.forEach { save(it) }

    override suspend fun replaceAll(places: List<Place>) {
        state.value = emptyList()
        addAll(places)
    }
}

class FakePhotoStore : PhotoStore {
    val deleted = mutableListOf<Photo>()

    /** 넣으면 사진 가져오기가 이 오류로 실패한다. 예: 저장 공간 부족 */
    var importError: AppError? = null

    override suspend fun import(sourceUri: String): Outcome<Photo> =
        importError?.let { Outcome.Fail(it) } ?: Outcome.Ok(Photo("copy-of-$sourceUri"))

    override suspend fun delete(photos: List<Photo>) {
        deleted += photos
    }
}

class FakeAddressResolver(
    var result: Outcome<ResolvedAddress> = Outcome.Fail(AppError.AddressNotFound),
) : AddressResolver {
    override suspend fun fromLocation(point: GeoPoint) = result

    override suspend fun fromAddress(address: String) = result
}

class FakeLocationProvider(
    var result: Outcome<GeoPoint> = Outcome.Ok(GeoPoint(37.5, 127.0)),
) : LocationProvider {
    override suspend fun current() = result
}

class FakePermissionGate(
    var granted: Set<AppPermission> = AppPermission.entries.toSet(),
) : PermissionGate {
    override fun state(permission: AppPermission) =
        if (permission in granted) PermissionState.GRANTED else PermissionState.DENIED
}

class FixedTime(
    var now: Instant = T0,
) : TimeProvider {
    override fun now() = now
}

class FakeSettingsStore : SettingsStore {
    private val state = MutableStateFlow(AppSettings())
    override val settings: Flow<AppSettings> = state

    val current get() = state.value

    override suspend fun setThemeMode(mode: ThemeMode) = state.update { it.copy(themeMode = mode) }

    override suspend fun setLastBackupAt(time: Instant) = state.update { it.copy(lastBackupAt = time) }

    override suspend fun setOnboardingDone() = state.update { it.copy(onboardingDone = true) }

    override suspend fun setShareFormat(formatId: String) = state.update { it.copy(lastShareFormat = formatId) }
}

class FakeBackupStore(
    var written: List<Place>? = null,
    var readResult: Outcome<List<Place>> = Outcome.Ok(emptyList()),
    var writeResult: Outcome<Unit> = Outcome.Ok(Unit),
) : BackupStore {
    override suspend fun write(
        target: BackupLocation,
        places: List<Place>,
    ): Outcome<Unit> = writeResult.also { if (it is Outcome.Ok) written = places }

    /** 저장 창에서 사용자가 정한 이름 */
    var savedName: String? = null

    override suspend fun displayName(location: BackupLocation) = savedName

    override suspend fun inspect(source: BackupLocation): Outcome<BackupInfo> =
        when (val r = readResult) {
            is Outcome.Ok -> Outcome.Ok(BackupInfo(r.value.size, T0, "1.0.0.0"))
            is Outcome.Fail -> r
        }

    override suspend fun read(source: BackupLocation) = readResult
}

class FakeChannel(
    override val id: String,
    private val available: Boolean = true,
) : ShareChannel {
    val sent = mutableListOf<ShareContent>()
    override val unavailableError = AppError.KakaoTalkMissing

    override fun isAvailable() = available

    override suspend fun send(content: ShareContent): Outcome<Unit> {
        sent += content
        return Outcome.Ok(Unit)
    }
}

class FakeTextFormatter(
    override val id: String = "text",
) : ShareFormatter {
    override suspend fun format(places: List<Place>) =
        Outcome.Ok(ShareContent.Text(places.joinToString("\n") { it.name }))
}

class FakeExternalLinks : ExternalLinks {
    val searched = mutableListOf<Place>()
    var settingsOpened = 0

    override fun openNaverSearch(place: Place) {
        searched += place
    }

    override fun openAppSettings() {
        settingsOpened++
    }

    var storeOpened = 0

    override fun openStorePage() {
        storeOpened++
    }
}

class FakeConnectivity(
    var online: Boolean = true,
) : Connectivity {
    override fun isOnline() = online
}
