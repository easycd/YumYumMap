// 도메인 계층: 순수 Kotlin. Android, Room, Compose에 의존하지 않는다.
plugins {
    alias(libs.plugins.nyamnyam.jvm.library)
}

dependencies {
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.javax.inject)

    testImplementation(project(":core:testing"))
    testImplementation(libs.konsist)
}
