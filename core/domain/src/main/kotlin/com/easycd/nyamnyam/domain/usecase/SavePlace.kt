package com.easycd.nyamnyam.domain.usecase

import com.easycd.nyamnyam.domain.model.DraftError
import com.easycd.nyamnyam.domain.model.Place
import com.easycd.nyamnyam.domain.model.PlaceDraft
import com.easycd.nyamnyam.domain.model.PlaceId
import com.easycd.nyamnyam.domain.model.Region
import com.easycd.nyamnyam.domain.model.RegionParser
import com.easycd.nyamnyam.domain.port.AddressResolver
import com.easycd.nyamnyam.domain.port.PhotoStore
import com.easycd.nyamnyam.domain.port.PlaceRepository
import com.easycd.nyamnyam.domain.port.TimeProvider
import javax.inject.Inject

sealed interface SaveResult {
    data class Saved(
        val id: PlaceId,
    ) : SaveResult

    /** 필수 항목이 빠짐. */
    data class Invalid(
        val errors: Set<DraftError>,
    ) : SaveResult

    /** 같은 가게가 이미 있음. 그래도 저장하려면 allowDuplicate로 다시 부른다. */
    data class Duplicate(
        val existing: Place,
    ) : SaveResult
}

/** 이름, 시, 동, 종류가 모두 같은 맛집을 찾는다. 수정 중인 자기 자신은 뺀다. */
class FindDuplicate
    @Inject
    constructor(
        private val places: PlaceRepository,
    ) {
        suspend operator fun invoke(draft: PlaceDraft): Place? =
            places.getAll().firstOrNull { it.id != draft.id && it.duplicateKey == draft.duplicateKey }
    }

/**
 * 저장 파이프라인: 필수 확인 → 중복 검사 → 좌표 찾기 → 저장.
 * 좌표를 찾지 못해도 저장은 된다. 그 맛집은 지도에 나오지 않는다.
 */
class SavePlace
    @Inject
    constructor(
        private val places: PlaceRepository,
        private val findDuplicate: FindDuplicate,
        private val addresses: AddressResolver,
        private val photos: PhotoStore,
        private val time: TimeProvider,
    ) {
        suspend operator fun invoke(
            draft: PlaceDraft,
            allowDuplicate: Boolean = false,
        ): SaveResult {
            val errors = draft.validate()
            if (errors.isNotEmpty()) return SaveResult.Invalid(errors)

            val located = locate(draft)
            if (!allowDuplicate && located.isNew) {
                findDuplicate(located)?.let { return SaveResult.Duplicate(it) }
            }

            val before = if (located.isNew) null else places.get(located.id)
            val place = located.toPlace(pinLocation(located, allowDuplicate), located.region, time.now())
            val id = places.save(place)
            before?.let { old -> photos.delete(old.photos - place.photos.toSet()) }
            return SaveResult.Saved(id)
        }

        /** 좌표나 지역을 아직 모르면 주소로 찾는다. 못 찾으면 주소 글자에서 지역만 따낸다. */
        private suspend fun locate(draft: PlaceDraft): PlaceDraft {
            if (draft.location != null && draft.region != Region.UNKNOWN) return draft
            val resolved = addresses.fromAddress(draft.address).getOrNull()
            return draft.copy(
                location = draft.location ?: resolved?.location,
                region =
                    draft.region.takeIf { it != Region.UNKNOWN }
                        ?: resolved?.region
                        ?: RegionParser.parse(draft.address),
            )
        }

        /** 같은 가게를 그래도 저장할 때는 먼저 있던 맛집과 같은 자리에 꽂아 한 핀으로 묶이게 한다. */
        private suspend fun pinLocation(
            draft: PlaceDraft,
            allowDuplicate: Boolean,
        ) = if (allowDuplicate && draft.isNew) {
            findDuplicate(draft)?.location ?: draft.location
        } else {
            draft.location
        }
    }
