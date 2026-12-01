plugins {
    `kotlin-dsl`
}

group = "com.easycd.nyamnyam.buildlogic"

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    compileOnly(libs.android.gradle.plugin)
    compileOnly(libs.kotlin.gradle.plugin)
    compileOnly(libs.compose.gradle.plugin)
    compileOnly(libs.ksp.gradle.plugin)
    compileOnly(libs.hilt.gradle.plugin)
    compileOnly(libs.ktlint.gradle.plugin)
}

gradlePlugin {
    plugins {
        register("androidApplication") {
            id = "nyamnyam.android.application"
            implementationClass = "com.easycd.nyamnyam.buildlogic.AndroidApplicationPlugin"
        }
        register("androidLibrary") {
            id = "nyamnyam.android.library"
            implementationClass = "com.easycd.nyamnyam.buildlogic.AndroidLibraryPlugin"
        }
        register("androidCompose") {
            id = "nyamnyam.android.compose"
            implementationClass = "com.easycd.nyamnyam.buildlogic.AndroidComposePlugin"
        }
        register("androidFeature") {
            id = "nyamnyam.android.feature"
            implementationClass = "com.easycd.nyamnyam.buildlogic.AndroidFeaturePlugin"
        }
        register("hilt") {
            id = "nyamnyam.hilt"
            implementationClass = "com.easycd.nyamnyam.buildlogic.HiltPlugin"
        }
        register("jvmLibrary") {
            id = "nyamnyam.jvm.library"
            implementationClass = "com.easycd.nyamnyam.buildlogic.JvmLibraryPlugin"
        }
    }
}
