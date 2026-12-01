package com.easycd.nyamnyam.domain

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.ext.list.withNameEndingWith
import com.lemonappdev.konsist.api.verify.assertFalse
import com.lemonappdev.konsist.api.verify.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

/** 설계 원칙을 테스트로 지킨다. 어기면 빌드가 실패한다. */
class ArchitectureTest {
    private val production = Konsist.scopeFromProduction(moduleName = "core/domain")

    @Test
    @DisplayName("도메인은 Android와 데이터 라이브러리를 모른다")
    fun case01() {
        val forbidden = listOf("android.", "androidx.", "com.naver.", "com.kakao.", "dagger.", "kotlinx.serialization.")
        production.files.assertFalse { file ->
            file.imports.any { import -> forbidden.any { import.name.startsWith(it) } }
        }
    }

    @Test
    @DisplayName("유스케이스의 공개 함수는 invoke 하나다")
    fun case02() {
        production.files
            .filter { it.packagee?.name?.endsWith(".usecase") == true }
            .flatMap { it.classes() }
            .filterNot { it.hasSealedModifier || it.hasDataModifier }
            .assertTrue { useCase ->
                val public = useCase.functions().filter { it.hasPublicOrDefaultModifier }
                public.size == 1 && public.single().name == "invoke" && public.single().hasOperatorModifier
            }
    }

    @Test
    @DisplayName("포트는 전부 인터페이스다")
    fun case03() {
        production.files
            .filter { it.packagee?.name?.endsWith(".port") == true }
            .assertTrue { file -> file.classes().isEmpty() }
    }

    @Test
    @DisplayName("유스케이스는 저장소 구현이 아니라 포트만 주입받는다")
    fun case04() {
        production
            .classes()
            .filter { it.packagee?.name?.endsWith(".usecase") == true }
            .assertFalse { useCase ->
                useCase.primaryConstructor
                    ?.parameters
                    .orEmpty()
                    .any { it.type.name.endsWith("Impl") }
            }
    }

    @Test
    @DisplayName("인터페이스 이름에 Impl을 붙이지 않는다")
    fun case05() {
        production.interfaces().withNameEndingWith("Impl").assertTrue { false }
    }
}
