// edit 화면 모듈. core:domain과 core:ui만 안다.
plugins {
    alias(libs.plugins.nyamnyam.android.feature)
}

dependencies {
    implementation(libs.naver.map.sdk)
    implementation(libs.naver.map.compose)
}
