package com.easycd.nyamnyam.buildlogic

import com.android.build.api.dsl.CommonExtension
import org.gradle.api.Project

/** 앱과 라이브러리 모듈이 함께 쓰는 Android 설정. */
internal fun Project.configureAndroid(android: CommonExtension) {
    android.apply {
        compileSdk {
            version = release(libs.int("compileSdk")) { minorApiLevel = libs.int("compileSdkMinor") }
        }
        defaultConfig.minSdk = libs.int("minSdk")
        compileOptions.sourceCompatibility = JAVA_VERSION
        compileOptions.targetCompatibility = JAVA_VERSION
        testOptions.unitTests.isReturnDefaultValues = true
        // JUnit 5 묶음이 같은 이름의 안내 파일을 여러 개 가지고 있어 기기 테스트 묶을 때 겹친다.
        packaging.resources.excludes += setOf("META-INF/LICENSE*.md", "META-INF/AL2.0", "META-INF/LGPL2.1")
    }
    configureKotlin()
    configureUnitTests()
}
