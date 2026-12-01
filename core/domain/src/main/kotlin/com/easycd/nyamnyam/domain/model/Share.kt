package com.easycd.nyamnyam.domain.model

/** 보낼 맛집을 고른 결과. */
sealed interface ShareList {
    data object Empty : ShareList

    data class Ready(
        val places: List<Place>,
    ) : ShareList

    /** 한도를 넘음. [firstBatch]는 최신순으로 앞의 [LIMIT]곳. */
    data class OverLimit(
        val total: Int,
        val firstBatch: List<Place>,
    ) : ShareList

    companion object {
        const val LIMIT = 50
    }
}

/** 보낼 내용. 포맷터가 만들고 채널이 보낸다. */
sealed interface ShareContent {
    data class Text(
        val text: String,
    ) : ShareContent

    /** [filePath]는 앱 캐시 폴더 안의 그림 파일. */
    data class Image(
        val filePath: String,
    ) : ShareContent
}
