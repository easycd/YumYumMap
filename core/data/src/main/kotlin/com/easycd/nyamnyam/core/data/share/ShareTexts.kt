package com.easycd.nyamnyam.core.data.share

import android.content.Context
import com.easycd.nyamnyam.core.data.R
import com.easycd.nyamnyam.domain.model.Category
import com.easycd.nyamnyam.domain.model.Parking
import com.easycd.nyamnyam.domain.model.Place
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Locale
import javax.inject.Inject

/** 보내는 글에 들어가는 낱말. 텍스트 목록과 카드 이미지가 함께 쓴다. */
class ShareTexts
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) {
        fun header(count: Int): String = context.getString(R.string.share_header, count)

        fun title(
            index: Int,
            place: Place,
        ): String = context.getString(R.string.share_item_title, index, place.name, category(place.category))

        fun ratingLine(place: Place): String {
            val r = place.rating
            return context.getString(
                R.string.share_item_rating,
                score(r.taste),
                score(r.clean),
                score(r.mood),
                parking(place.parking),
            )
        }

        /** 운영시간을 적은 곳만 한 줄. 안 적었으면 null. */
        fun hoursLine(place: Place): String? =
            place.hours.takeUnless { it.isBlank }?.let { context.getString(R.string.share_item_hours, it.text) }

        fun average(place: Place): String =
            place.rating.average?.let { String.format(Locale.ROOT, "%.1f", it) } ?: none()

        fun category(category: Category): String =
            context.getString(
                when (category) {
                    Category.KOREAN -> R.string.share_cat_korean
                    Category.WESTERN -> R.string.share_cat_western
                    Category.CHINESE -> R.string.share_cat_chinese
                    Category.CAFE -> R.string.share_cat_cafe
                    Category.ATTRACTION -> R.string.share_cat_attraction
                    Category.ETC -> R.string.share_cat_etc
                },
            )

        private fun parking(parking: Parking): String =
            context.getString(
                when (parking) {
                    Parking.AVAILABLE -> R.string.share_parking_available
                    Parking.UNAVAILABLE -> R.string.share_parking_unavailable
                    Parking.UNKNOWN -> R.string.share_parking_unknown
                },
            )

        private fun score(value: Int) = if (value > 0) value.toString() else none()

        private fun none() = context.getString(R.string.share_none)
    }
