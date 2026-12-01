// 조립 모듈: 의존성 연결(Hilt), 화면 이동(내비게이션), 테마.
import java.util.Properties

plugins {
    alias(libs.plugins.nyamnyam.android.application)
    alias(libs.plugins.nyamnyam.android.compose)
    alias(libs.plugins.nyamnyam.hilt)
    alias(libs.plugins.kotlin.serialization)
}

// 네이버 지도 키는 저장소에 올리지 않는다. 내 컴퓨터는 local.properties, CI는 환경 변수에서 읽는다.
val localProperties =
    Properties().apply {
        val file = rootProject.file("local.properties")
        if (file.exists()) file.inputStream().use { load(it) }
    }
val naverMapClientId: String =
    localProperties.getProperty("NAVER_MAP_CLIENT_ID") ?: System.getenv("NAVER_MAP_CLIENT_ID") ?: ""

android {
    namespace = "com.easycd.nyamnyam"

    defaultConfig {
        applicationId = "com.easycd.nyamnyam"
        versionCode = 1
        versionName = "1.0.0.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        manifestPlaceholders["naverMapClientId"] = naverMapClientId
        buildConfigField("boolean", "HAS_MAP_KEY", naverMapClientId.isNotBlank().toString())
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    buildFeatures {
        buildConfig = true
    }

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

dependencies {
    implementation(project(":core:domain"))
    implementation(project(":core:data"))
    implementation(project(":core:ui"))
    implementation(project(":feature:list"))
    implementation(project(":feature:edit"))
    implementation(project(":feature:detail"))
    implementation(project(":feature:map"))
    implementation(project(":feature:share"))
    implementation(project(":feature:settings"))
    implementation(project(":feature:search"))
    implementation(project(":feature:onboarding"))
    implementation(project(":feature:widget"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.adaptive)
    implementation(libs.androidx.window)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.coil.compose)

    testImplementation(project(":core:testing"))
    testImplementation(libs.konsist)
}
