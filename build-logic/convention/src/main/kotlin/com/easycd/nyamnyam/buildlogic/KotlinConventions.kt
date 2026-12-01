package com.easycd.nyamnyam.buildlogic

import org.gradle.api.JavaVersion
import org.gradle.api.Project
import org.gradle.api.tasks.testing.Test
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinJvmCompilerOptions
import org.jetbrains.kotlin.gradle.tasks.KotlinCompilationTask

internal val JAVA_VERSION = JavaVersion.VERSION_17

/** 모든 Kotlin 모듈: JVM 17, ktlint. */
internal fun Project.configureKotlin() {
    pluginManager.apply(libs.pluginId("ktlint"))
    tasks.withType<KotlinCompilationTask<*>>().configureEach {
        val options = compilerOptions
        if (options is KotlinJvmCompilerOptions) options.jvmTarget.set(JvmTarget.JVM_17)
    }
}

/** 단위 테스트는 JUnit 5로 돈다. 이 설정이 없으면 테스트가 0개 돌고도 성공으로 끝난다. */
internal fun Project.configureUnitTests() {
    tasks.withType<Test>().configureEach { useJUnitPlatform() }
    dependencies {
        add("testImplementation", platform(libs.lib("junit-bom")))
        add("testImplementation", libs.lib("junit-jupiter"))
        add("testImplementation", libs.lib("kotlin-test"))
        add("testImplementation", libs.lib("kotlinx-coroutines-test"))
        add("testImplementation", libs.lib("turbine"))
        add("testRuntimeOnly", libs.lib("junit-launcher"))
    }
}
