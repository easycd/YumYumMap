// 디자인 시스템: 유리 판, 버튼, 칩, 별점, 핀, 안내 창, 색, 글자, 움직임.
// 화면 모듈은 색 값이나 흐림 값을 직접 쓰지 않고 여기 있는 부품과 토큰만 쓴다.
plugins {
    alias(libs.plugins.nyamnyam.android.library)
    alias(libs.plugins.nyamnyam.android.compose)
}

dependencies {
    // 화면들이 도메인 모델(Category, Parking 등)을 그대로 넘겨받아 그린다.
    api(project(":core:domain"))

    api(libs.haze.blur)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.coil.compose)
}
