package com.easycd.nyamnyam.navigation

import android.content.Intent
import kotlinx.serialization.Serializable

/** 화면 경로. 화면 번호는 화면설계서와 같다. 인자 이름은 각 화면의 ViewModel이 SavedStateHandle에서 읽는 이름과 같다. */
object Route {
    /** S00 */
    @Serializable
    data object Splash

    /** S10 */
    @Serializable
    data object PermissionGuide

    /** S01 목록, S04 지도. 하단 탭 두 개와 추가 버튼, 보내기 시트, 찾기를 한 화면에 둔다. */
    @Serializable
    data object Home

    /** S02. placeId가 0이면 새로 추가 */
    @Serializable
    data class Edit(
        val placeId: Long = 0,
    )

    /** S09. category는 핀 모양, at은 처음 자리("위도,경도", 모르면 빈 글자) */
    @Serializable
    data class PickLocation(
        val category: String,
        val at: String = "",
    )

    /** 폴드를 펼쳤을 때 오른쪽 칸의 처음 화면(지도). */
    @Serializable
    data object PaneMap

    /** S03 */
    @Serializable
    data class Detail(
        val placeId: Long,
    )

    /** S06 */
    @Serializable
    data object Settings

    /** S11 */
    @Serializable
    data object Privacy
}

/** 앱을 어떻게 열었는지. 위젯의 nyamnyam://add 는 추가 화면을 바로 연다. */
enum class AppLaunch {
    Normal,
    AddPlace,
    ;

    companion object {
        const val ADD_URI = "nyamnyam://add"

        fun from(intent: Intent?): AppLaunch = if (intent?.data?.toString() == ADD_URI) AddPlace else Normal
    }
}
