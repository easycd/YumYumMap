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
    }
    configureKotlin()
    configureUnitTests()
}
