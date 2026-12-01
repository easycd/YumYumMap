package com.easycd.nyamnyam.core.data.device

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.net.toUri
import com.easycd.nyamnyam.domain.model.Place
import com.easycd.nyamnyam.domain.port.ExternalLinks
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/**
 * 앱 밖으로 나가는 이동. 네이버 검색은 앱 안에서 결과를 보여 주지 않고 네이버 앱 또는 웹으로 연다(기획서 2장).
 */
class IntentExternalLinks
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) : ExternalLinks {
        override fun openNaverSearch(place: Place) {
            val query = searchQuery(place)
            val encoded = Uri.encode(query)
            val app =
                Intent(
                    Intent.ACTION_VIEW,
                    "naversearchapp://search?qmenu=searchresult&version=1&query=$encoded".toUri(),
                )
            val web = Intent(Intent.ACTION_VIEW, "https://m.search.naver.com/search.naver?query=$encoded".toUri())
            if (!start(app)) start(web)
        }

        override fun openAppSettings() {
            start(
                Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", context.packageName, null),
                ),
            )
        }

        override fun openStorePage() {
            val id = context.packageName
            if (!start(Intent(Intent.ACTION_VIEW, "market://details?id=$id".toUri()))) {
                start(Intent(Intent.ACTION_VIEW, "https://play.google.com/store/apps/details?id=$id".toUri()))
            }
        }

        private fun start(intent: Intent): Boolean =
            try {
                context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                true
            } catch (_: ActivityNotFoundException) {
                false
            }

        companion object {
            /** '가게 이름 + 구 이름'. 예: 골목 손칼국수 마포구 */
            fun searchQuery(place: Place): String =
                listOf(
                    place.name,
                    place.region.sigungu
                        .split(" ")
                        .lastOrNull()
                        .orEmpty(),
                ).filter { it.isNotBlank() }
                    .joinToString(" ")
        }
    }
