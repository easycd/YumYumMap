package com.easycd.nyamnyam

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration
import com.lemonappdev.konsist.api.ext.list.withNameEndingWith
import com.lemonappdev.konsist.api.verify.assertFalse
import com.lemonappdev.konsist.api.verify.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import kotlin.test.assertTrue

/**
 * 기술서 11장 '구조 규칙 검사'를 프로젝트 전체에 건다. 어기면 빌드가 실패한다.
 * 도메인 안쪽 규칙은 core:domain 의 ArchitectureTest가 따로 지킨다.
 */
class ProjectArchitectureTest {
    private val production = Konsist.scopeFromProduction()
    private val features = production.files.filter { it.unixPath.contains("/feature/") && it.unixPath.endsWith(".kt") }
    private val screens =
        production.files.filter {
            (it.unixPath.contains("/feature/") || it.unixPath.contains("/core/ui/")) &&
                it.unixPath.endsWith(".kt")
        }

    @Test
    @DisplayName("검사할 파일을 실제로 찾는다(경로가 바뀌어 규칙이 빈 목록에 걸리는 일을 막는다)")
    fun scopesAreNotEmpty() {
        assertTrue(features.size >= 9, "feature 파일 수: ${features.size}")
        assertTrue(screens.size > features.size, "화면 파일 수: ${screens.size}")
    }

    @Test
    @DisplayName("feature는 core:data와 다른 feature를 import하지 않는다")
    fun featureBoundaries() {
        features.assertFalse { file ->
            val own = featureOf(file)
            file.imports.any { import ->
                val name = import.name
                name.startsWith("com.easycd.nyamnyam.core.data") ||
                    (
                        name.startsWith("com.easycd.nyamnyam.feature.") &&
                            !name.startsWith("com.easycd.nyamnyam.feature.$own")
                    )
            }
        }
    }

    @Test
    @DisplayName("core:ui는 core:data와 feature를 모른다")
    fun uiBoundaries() {
        production.files
            .filter { it.unixPath.contains("/core/ui/") }
            .assertFalse { file ->
                file.imports.any {
                    it.name.startsWith("com.easycd.nyamnyam.core.data") ||
                        it.name.startsWith("com.easycd.nyamnyam.feature")
                }
            }
    }

    @Test
    @DisplayName("ViewModel은 저장소나 포트를 직접 주입받지 않고 유스케이스만 받는다")
    fun viewModelsTakeUseCases() {
        production.classes().withNameEndingWith("ViewModel").assertTrue { vm ->
            vm.primaryConstructor
                ?.parameters
                .orEmpty()
                .none { param ->
                    val type = param.type.name
                    type.endsWith("Repository") || type.endsWith("Store") || type.endsWith("Dao") || type in ports
                }
        }
    }

    @Test
    @DisplayName("Composable 함수는 저장소나 유스케이스를 인자로 받지 않는다")
    fun composablesDoNotTakeLogic() {
        production.functions().filter { fn -> fn.annotations.any { it.name == "Composable" } }.assertFalse { fn ->
            fn.parameters.any { p ->
                val type = p.type.name
                type.endsWith("Repository") || type.endsWith("Dao") || useCaseNames.contains(type)
            }
        }
    }

    @Test
    @DisplayName("화면 코드에 한글 문장을 직접 쓰지 않는다(strings.xml에 둔다)")
    fun noKoreanLiteralsInScreens() {
        screens.assertFalse { file -> codeWithoutComments(file).contains(hangulLiteral) }
    }

    @Test
    @DisplayName("feature 화면 코드에 색 값을 직접 쓰지 않는다(core:ui 토큰만 쓴다)")
    fun noRawColorsInFeatures() {
        features.assertFalse { file -> codeWithoutComments(file).contains(rawColor) }
    }

    @Test
    @DisplayName("클래스는 300줄, 함수는 60줄을 넘지 않는다")
    fun sizeLimits() {
        production.classes().assertTrue { it.text.lines().size <= 300 }
        production.functions().assertTrue { it.text.lines().size <= 60 }
    }

    private fun featureOf(file: KoFileDeclaration): String =
        file.unixPath.substringAfter("/feature/").substringBefore("/")

    /** Windows에서도 같은 규칙이 걸리도록 경로 구분자를 /로 맞춘다. */
    private val KoFileDeclaration.unixPath: String get() = path.replace('\\', '/')

    private fun codeWithoutComments(file: KoFileDeclaration): String =
        file.text
            .replace(blockComment, "")
            .lines()
            .joinToString("\n") { it.substringBefore("//") }

    private companion object {
        val hangulLiteral = Regex("\"[^\"\\n]*[가-힣][^\"\\n]*\"")
        val rawColor = Regex("""Color\(0x[0-9A-Fa-f]{6,8}""")
        val blockComment = Regex("""/\*[\s\S]*?\*/""")
        val ports =
            setOf(
                "PlaceRepository",
                "PhotoStore",
                "LocationProvider",
                "AddressResolver",
                "ShareChannel",
                "ShareFormatter",
                "BackupStore",
                "SettingsStore",
                "PermissionGate",
                "ExternalLinks",
                "TimeProvider",
            )
        val useCaseNames: Set<String> by lazy {
            Konsist
                .scopeFromProduction(moduleName = "core/domain")
                .classes()
                .filter { it.packagee?.name?.endsWith(".usecase") == true }
                .map { it.name }
                .toSet()
        }
    }
}
