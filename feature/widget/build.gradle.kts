// S07 홈 화면 위젯. 누르면 nyamnyam://add 로 추가 화면을 바로 연다. 데이터는 읽지 않는다.
plugins {
    alias(libs.plugins.nyamnyam.android.feature)
}

dependencies {
    implementation(libs.androidx.glance.appwidget)
    implementation(libs.androidx.glance.material3)
}
