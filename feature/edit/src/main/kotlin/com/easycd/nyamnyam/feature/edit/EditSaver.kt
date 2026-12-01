package com.easycd.nyamnyam.feature.edit

import com.easycd.nyamnyam.core.ui.notice.Notice
import com.easycd.nyamnyam.domain.common.AppError
import com.easycd.nyamnyam.domain.common.Outcome
import com.easycd.nyamnyam.domain.model.DraftError
import com.easycd.nyamnyam.domain.model.GeoPoint
import com.easycd.nyamnyam.domain.model.PlaceDraft
import com.easycd.nyamnyam.domain.model.PlaceId
import com.easycd.nyamnyam.domain.model.Region
import com.easycd.nyamnyam.domain.usecase.LocateAddress
import com.easycd.nyamnyam.domain.usecase.SavePlace
import com.easycd.nyamnyam.domain.usecase.SaveResult
import javax.inject.Inject

/**
 * 저장 버튼을 눌렀을 때의 순서(기술서 7장 '맛집 등록' 아랫줄):
 * 필수 확인 → 직접 고친 주소의 좌표 찾기 → 중복 검사 → 저장.
 * 좌표를 못 찾으면 '위치를 찾지 못했어요'로 묻고, 인터넷이 없으면 좌표 없이 저장한다.
 */
class EditSaver
    @Inject
    constructor(
        private val locateAddress: LocateAddress,
        private val savePlace: SavePlace,
    ) {
        sealed interface Result {
            data class Saved(
                val id: PlaceId,
            ) : Result

            data class Missing(
                val name: Boolean,
                val address: Boolean,
            ) : Result

            /** 사용자에게 물어야 한다. [located]는 그 사이에 찾은 좌표를 담은 내용. */
            data class Ask(
                val notice: Notice,
                val located: PlaceDraft?,
            ) : Result
        }

        /** 적힌 주소의 좌표. 못 찾으면 null. 위치 정하기(S09)를 그 주소에서 열 때 쓴다. */
        suspend fun pointOf(address: String): GeoPoint? =
            if (address.isBlank()) null else (locateAddress(address) as? Outcome.Ok)?.value?.location

        suspend fun save(
            draft: PlaceDraft,
            allowDuplicate: Boolean,
            skipLocate: Boolean,
        ): Result {
            val errors = draft.validate()
            if (errors.isNotEmpty()) return missing(errors)
            var working = draft
            if (!skipLocate && draft.location == null) {
                when (val found = locateAddress(draft.address)) {
                    is Outcome.Ok ->
                        working =
                            draft.copy(
                                location = found.value.location,
                                region = betterRegion(draft.region, found.value.region),
                            )
                    is Outcome.Fail ->
                        if (found.error ==
                            AppError.AddressNotFound
                        ) {
                            return Result.Ask(Notice.LocationNotFound, null)
                        }
                }
            }
            return when (val saved = savePlace(working, allowDuplicate)) {
                is SaveResult.Saved -> Result.Saved(saved.id)
                is SaveResult.Invalid -> missing(saved.errors)
                is SaveResult.Duplicate -> {
                    val existing = saved.existing
                    val area =
                        listOf(
                            existing.region.sido,
                            existing.region.dong,
                        ).filter { it.isNotBlank() }.joinToString(" ")
                    Result.Ask(Notice.Duplicate(existing.name, area, existing.category), working)
                }
            }
        }

        private fun missing(errors: Set<DraftError>) =
            Result.Missing(name = DraftError.NAME_REQUIRED in errors, address = DraftError.ADDRESS_REQUIRED in errors)

        /** 주소 변환이 동까지 알려 주면 그쪽을 쓴다. */
        private fun betterRegion(
            typed: Region,
            found: Region,
        ): Region = if (found.dong.isNotBlank() || typed == Region.UNKNOWN) found else typed
    }
