package com.example.composesample.example

import com.example.composesample.presentation.example.component.architecture.development.language.platformtype.CaseGroup
import com.example.composesample.presentation.example.component.architecture.development.language.platformtype.PlatformCase
import com.example.composesample.presentation.example.component.architecture.development.language.platformtype.runCase
import com.example.composesample.presentation.example.component.architecture.development.language.platformtype.runGroup
import com.example.composesample.presentation.example.component.architecture.development.language.platformtype.withoutLabPackage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Java 플랫폼 타입 예제(#209) — 같은 null 을 받는 방법마다 Kotlin 2.5.0 이 넣은 검사가 어디서 · 어떤 메시지로 터지는지 고정한다.
 * given : 주석 없는 JavaProfileSource · androidx 주석을 단 AnnotatedProfileSource(거짓 @NonNull 포함), 미가입(null) / 가입 입력
 * when : 시나리오 9개 실행
 * then : Kotlin 검사 메시지는 기기(ART)와 같다. VM 이 던지는 ② 의 메시지만 JVM(helpful NPE)과 ART 가 달라 종류 · 위치만 본다
 */
class PlatformTypeLabTest {

    private fun run(case: PlatformCase) = runCase(case, registered = false)

    @Test
    fun `받는 곳에 String 을 적으면 그 줄에서 식 이름이 실린 NPE`() {
        val r = run(PlatformCase.DECLARED_TYPE)
        assertEquals("NullPointerException", r.exception)
        assertEquals("nickname(...) must not be null", r.message)
        assertEquals("ProfileRepository.declaredNickname", r.failedIn)
    }

    @Test
    fun `추론으로 받으면 Kotlin 검사 없이 쓰는 함수에서 VM 이 던진다`() {
        val r = run(PlatformCase.INFERRED_USE_LATER)
        assertEquals("NullPointerException", r.exception)
        assertFalse(r.message.orEmpty(), r.message.orEmpty().contains("must not be null"))
        assertEquals("ProfileRenderer.headerLength", r.failedIn)
    }

    @Test
    fun `String 느낌표 변수를 넘기면 부르는 쪽 checkNotNull — 메시지 없음`() {
        val r = run(PlatformCase.PASS_VARIABLE)
        assertEquals("NullPointerException", r.exception)
        assertNull(r.message)
        assertEquals("ProfileRenderer.badgeFromVariable", r.failedIn)
    }

    @Test
    fun `호출식을 바로 넘기면 인자 자리에서 식 이름이 실린 NPE`() {
        val r = run(PlatformCase.PASS_EXPRESSION)
        assertEquals("nickname(...) must not be null", r.message)
        assertEquals("ProfileRenderer.cardFromExpression", r.failedIn)
    }

    @Test
    fun `목록 원소의 null 은 람다 입구의 checkNotNullParameter 까지 간다`() {
        val r = run(PlatformCase.LIST_ELEMENT)
        assertEquals("Parameter specified as non-null is null: method ProfileRenderer.tagLine\$lambda\$0, parameter it", r.message?.withoutLabPackage())
        assertEquals("ProfileRenderer.tagLine\$lambda\$0", r.failedIn)
    }

    @Test
    fun `Java 가 Kotlin 메서드에 null 을 넘기면 그 메서드 입구에서`() {
        val r = run(PlatformCase.JAVA_CALLS_KOTLIN)
        assertEquals("Parameter specified as non-null is null: method KotlinNicknameListener.onNickname, parameter nickname", r.message?.withoutLabPackage())
        assertEquals("KotlinNicknameListener.onNickname", r.failedIn)
    }

    @Test
    fun `주석을 단 판 — Nullable 은 폴백, 거짓 NonNull 은 추론으로 받아도 받는 줄, 엘비스는 경고와 달리 폴백`() {
        val runs = runGroup(CaseGroup.ANNOTATED_JAVA, registered = false)
        assertEquals("손님", runs[0].value)
        assertEquals("displayName(...) must not be null", runs[1].message)
        assertEquals("ProfileRenderer.lyingDisplayNameLength", runs[1].failedIn)
        assertEquals("손님", runs[2].value)
    }

    @Test
    fun `가입 사용자면 아홉 시나리오 모두 값이 나온다 — 버그가 숨는 경로`() {
        val values = PlatformCase.entries.map { runCase(it, registered = true) }
        assertEquals(List(9) { null }, values.map { it.exception })
        assertEquals(
            listOf("kotlin", "11", "[kotlin]", "kotlin", "ANDROID · KOTLIN · COMPOSE", "6", "kotlin", "6", "kotlin"),
            values.map { it.value }
        )
    }

    @Test
    fun `들어온 함수와 터진 함수가 다른 것은 2 3 5 6 번`() {
        val mismatched = PlatformCase.entries.map(::run)
            .filter { it.exception != null && it.failedIn != it.case.enteredIn }
            .map { it.case }
        assertEquals(
            listOf(PlatformCase.INFERRED_USE_LATER, PlatformCase.PASS_VARIABLE, PlatformCase.LIST_ELEMENT, PlatformCase.JAVA_CALLS_KOTLIN),
            mismatched
        )
    }
}
