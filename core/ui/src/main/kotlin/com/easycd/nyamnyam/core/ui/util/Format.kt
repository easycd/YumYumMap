package com.easycd.nyamnyam.core.ui.util

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** 평균 별점을 소수 첫째 자리까지. 매긴 별점이 없으면 –. */
fun formatAverage(average: Double?): String = average?.let { String.format(Locale.ROOT, "%.1f", it) } ?: "–"

private val dateFormat = DateTimeFormatter.ofPattern("yyyy.MM.dd", Locale.KOREA)

/** 2026.12.01 */
fun formatDate(instant: Instant): String = dateFormat.format(instant.atZone(ZoneId.systemDefault()))
