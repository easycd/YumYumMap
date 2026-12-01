package com.easycd.nyamnyam.buildlogic

import com.android.build.api.dsl.ApplicationExtension
import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.plugins.JavaPluginExtension
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

/** app 모듈. */
class AndroidApplicationPlugin : Plugin<Project> {
    override fun apply(target: Project) =
        with(target) {
            pluginManager.apply(libs.pluginId("android-application"))
            extensions.configure<ApplicationExtension> {
                configureAndroid(this)
                defaultConfig.targetSdk = libs.int("targetSdk")
            }
        }
}

/** Android 라이브러리 모듈. 패키지 이름은 모듈 경로에서 만든다. 예: :core:data → com.easycd.nyamnyam.core.data */
class AndroidLibraryPlugin : Plugin<Project> {
    override fun apply(target: Project) =
        with(target) {
            pluginManager.apply(libs.pluginId("android-library"))
            extensions.configure<LibraryExtension> {
                configureAndroid(this)
                namespace = "com.easycd.nyamnyam" + path.replace(':', '.').replace('-', '_')
            }
        }
}

/** Compose를 쓰는 Android 모듈. */
class AndroidComposePlugin : Plugin<Project> {
    override fun apply(target: Project) =
        with(target) {
            pluginManager.apply(libs.pluginId("kotlin-compose"))
            extensions.findByType(ApplicationExtension::class.java)?.buildFeatures?.compose = true
            extensions.findByType(LibraryExtension::class.java)?.buildFeatures?.compose = true
            dependencies {
                val bom = platform(libs.lib("androidx-compose-bom"))
                add("implementation", bom)
                add("androidTestImplementation", bom)
                add("implementation", libs.lib("androidx-compose-ui"))
                add("implementation", libs.lib("androidx-compose-ui-graphics"))
                add("implementation", libs.lib("androidx-compose-foundation"))
                add("implementation", libs.lib("androidx-compose-animation"))
                add("implementation", libs.lib("androidx-compose-material3"))
                add("implementation", libs.lib("androidx-compose-ui-tooling-preview"))
                add("debugImplementation", libs.lib("androidx-compose-ui-tooling"))
            }
        }
}

/** Hilt 주입을 쓰는 Android 모듈. */
class HiltPlugin : Plugin<Project> {
    override fun apply(target: Project) =
        with(target) {
            pluginManager.apply(libs.pluginId("ksp"))
            pluginManager.apply(libs.pluginId("hilt"))
            dependencies {
                add("implementation", libs.lib("hilt-android"))
                add("ksp", libs.lib("hilt-compiler"))
            }
        }
}

/**
 * 화면 기능 모듈. 의존해도 되는 것은 core:domain과 core:ui 뿐이다(기술서 3장).
 * 다른 feature와 core:data는 여기서 연결하지 않으므로 import 자체가 되지 않는다.
 */
class AndroidFeaturePlugin : Plugin<Project> {
    override fun apply(target: Project) =
        with(target) {
            pluginManager.apply("nyamnyam.android.library")
            pluginManager.apply("nyamnyam.android.compose")
            pluginManager.apply("nyamnyam.hilt")
            dependencies {
                add("implementation", project(":core:domain"))
                add("implementation", project(":core:ui"))
                add("implementation", libs.lib("androidx-lifecycle-runtime-compose"))
                add("implementation", libs.lib("androidx-lifecycle-viewmodel-compose"))
                add("implementation", libs.lib("androidx-hilt-lifecycle-viewmodel-compose"))
                add("implementation", libs.lib("kotlinx-coroutines-android"))
                add("implementation", libs.lib("androidx-core-ktx"))
                add("implementation", libs.lib("androidx-activity-compose"))
                add("testImplementation", project(":core:testing"))
                // 화면 테스트: 상태만 넣어 그린 화면을 기기에서 눌러 본다.
                add("androidTestImplementation", project(":core:testing"))
                add("androidTestImplementation", libs.lib("androidx-compose-ui-test-junit4"))
                add("androidTestImplementation", libs.lib("androidx-test-junit"))
                add("androidTestImplementation", libs.lib("androidx-test-runner"))
                add("debugImplementation", libs.lib("androidx-compose-ui-test-manifest"))
            }
            extensions.configure(LibraryExtension::class.java) {
                defaultConfig.testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
            }
        }
}

/** Android를 모르는 순수 Kotlin 모듈(core:domain, core:testing). */
class JvmLibraryPlugin : Plugin<Project> {
    override fun apply(target: Project) =
        with(target) {
            pluginManager.apply(libs.pluginId("kotlin-jvm"))
            extensions.configure<JavaPluginExtension> {
                sourceCompatibility = JAVA_VERSION
                targetCompatibility = JAVA_VERSION
            }
            configureKotlin()
            configureUnitTests()
        }
}
