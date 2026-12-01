// 테스트에서 함께 쓰는 가짜 구현(Fake)과 예시 데이터. 순수 Kotlin이라 어느 모듈의 테스트에서도 쓴다.
plugins {
    alias(libs.plugins.nyamnyam.jvm.library)
}

dependencies {
    api(project(":core:domain"))
    api(libs.kotlinx.coroutines.core)
    api(libs.kotlinx.coroutines.test)
    api(platform(libs.junit.bom))
    api(libs.junit.jupiter)
}
