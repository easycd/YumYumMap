pluginManagement {
    includeBuild("build-logic")
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        // 네이버 지도 SDK. 이 저장소에서는 네이버 지도 묶음만 받는다.
        maven("https://repository.map.naver.com/archive/maven") {
            content { includeGroup("com.naver.maps") }
        }
    }
}

rootProject.name = "nyamnyam"

// 계층과 기능을 모듈로 나눈다. 모듈 사이 의존 방향은 docs/ARCHITECTURE.md 참고.
include(":app")
include(":core:domain")
include(":core:data")
include(":core:ui")
include(":core:testing")
include(":feature:list")
include(":feature:edit")
include(":feature:detail")
include(":feature:map")
include(":feature:share")
include(":feature:settings")
include(":feature:search")
include(":feature:onboarding")
include(":feature:widget")
