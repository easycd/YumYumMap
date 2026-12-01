package com.easycd.nyamnyam.feature.edit

import com.easycd.nyamnyam.domain.model.Photo
import com.easycd.nyamnyam.domain.model.Rating

/** 별점 하나만 바꾼 새 별점. */
internal fun Rating.with(
    kind: RatingKind,
    value: Int,
): Rating {
    val v = value.coerceIn(0, Rating.MAX)
    return when (kind) {
        RatingKind.TASTE -> copy(taste = v)
        RatingKind.CLEAN -> copy(clean = v)
        RatingKind.MOOD -> copy(mood = v)
    }
}

internal fun Rating.of(kind: RatingKind): Int =
    when (kind) {
        RatingKind.TASTE -> taste
        RatingKind.CLEAN -> clean
        RatingKind.MOOD -> mood
    }

/** 사진 하나를 다른 자리로 옮긴다. 맨 앞이 대표 사진. */
internal fun List<Photo>.moved(
    from: Int,
    to: Int,
): List<Photo> {
    if (from !in indices) return this
    val target = to.coerceIn(0, lastIndex)
    if (from == target) return this
    return toMutableList().apply { add(target, removeAt(from)) }
}
