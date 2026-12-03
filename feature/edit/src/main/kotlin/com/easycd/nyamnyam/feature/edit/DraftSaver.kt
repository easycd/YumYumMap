package com.easycd.nyamnyam.feature.edit

import androidx.lifecycle.SavedStateHandle
import com.easycd.nyamnyam.domain.model.Category
import com.easycd.nyamnyam.domain.model.GeoPoint
import com.easycd.nyamnyam.domain.model.OpeningHours
import com.easycd.nyamnyam.domain.model.Parking
import com.easycd.nyamnyam.domain.model.Photo
import com.easycd.nyamnyam.domain.model.PlaceDraft
import com.easycd.nyamnyam.domain.model.PlaceId
import com.easycd.nyamnyam.domain.model.Rating
import com.easycd.nyamnyam.domain.model.Region
import java.time.Instant

/**
 * 적던 내용을 화면 저장 상태에 넣어 둔다. 폴드를 접었다 펴거나 앱이 잠시 내려가도 이어서 적을 수 있다.
 * 저장 상태에는 단순한 값만 넣을 수 있어 칸마다 나눠 넣는다.
 */
internal object DraftSaver {
    private const val PREFIX = "draft."
    private const val SAVED = PREFIX + "saved"

    fun save(
        handle: SavedStateHandle,
        draft: PlaceDraft,
        imported: Set<String>,
    ) {
        handle[PREFIX + "id"] = draft.id.value
        handle[PREFIX + "name"] = draft.name
        handle[PREFIX + "category"] = draft.category.key
        handle[PREFIX + "address"] = draft.address
        handle[PREFIX + "region"] = arrayOf(draft.region.sido, draft.region.sigungu, draft.region.dong)
        handle[PREFIX + "location"] = draft.location?.let { doubleArrayOf(it.lat, it.lng) }
        handle[PREFIX + "rating"] = intArrayOf(draft.rating.taste, draft.rating.clean, draft.rating.mood)
        handle[PREFIX + "parking"] = draft.parking.name
        handle[PREFIX + "hours"] = draft.hours.text
        handle[PREFIX + "memo"] = draft.memo
        handle[PREFIX + "photos"] = ArrayList(draft.photos.map { it.fileName })
        handle[PREFIX + "createdAt"] = draft.createdAt?.toEpochMilli()
        handle[PREFIX + "imported"] = ArrayList(imported)
        handle[SAVED] = true
    }

    fun restore(handle: SavedStateHandle): Pair<PlaceDraft, Set<String>>? {
        if (handle.get<Boolean>(SAVED) != true) return null
        val region = handle.get<Array<String>>(PREFIX + "region")
        val location = handle.get<DoubleArray>(PREFIX + "location")
        val rating = handle.get<IntArray>(PREFIX + "rating") ?: intArrayOf(0, 0, 0)
        val draft =
            PlaceDraft(
                id = PlaceId(handle[PREFIX + "id"] ?: 0L),
                name = handle[PREFIX + "name"] ?: "",
                category = Category.fromKey(handle[PREFIX + "category"] ?: Category.DEFAULT.key),
                address = handle[PREFIX + "address"] ?: "",
                region =
                    if (region != null &&
                        region.size == 3
                    ) {
                        Region(region[0], region[1], region[2])
                    } else {
                        Region.UNKNOWN
                    },
                location = location?.takeIf { it.size == 2 }?.let { GeoPoint(it[0], it[1]) },
                rating = Rating(rating[0], rating[1], rating[2]),
                parking =
                    runCatching {
                        Parking.valueOf(
                            handle[PREFIX + "parking"] ?: "",
                        )
                    }.getOrDefault(Parking.UNKNOWN),
                hours = OpeningHours(handle[PREFIX + "hours"] ?: ""),
                memo = handle[PREFIX + "memo"] ?: "",
                photos = handle.get<ArrayList<String>>(PREFIX + "photos").orEmpty().map(::Photo),
                createdAt = handle.get<Long>(PREFIX + "createdAt")?.let(Instant::ofEpochMilli),
            )
        return draft to handle.get<ArrayList<String>>(PREFIX + "imported").orEmpty().toSet()
    }
}
