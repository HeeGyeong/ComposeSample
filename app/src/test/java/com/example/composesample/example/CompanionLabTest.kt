package com.example.composesample.example

import com.example.composesample.companionlab.CompanionLab
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Kotlin companion 블록 · 확장 예제(#126) — 실험 플래그로 컴파일된 :companionlab 모듈을 플래그 없는 app 쪽에서
 * 자바 진입점(CompanionLab)으로만 불러 결과 · JVM 모양을 고정한다.
 * given : -Xcompanion-blocks-and-extensions 로 컴파일된 Vector(companion 블록) · LegacyVector(companion object) · 파일의 companion 확장
 * when : Kotlin · 자바 호출, 리플렉션으로 JVM 모양 읽기, Kotlin 메타데이터 xi 읽기
 * then : 블록 멤버는 클래스 static(중첩 클래스 없음), 확장은 파일 파사드의 수신 없는 static, 모듈 클래스만 pre-release 표시
 */
class CompanionLabTest {

    @Test
    fun `블록 멤버는 Vector 의 static 이고 중첩 클래스가 없다`() {
        val shape = CompanionLab.blockShape()
        assertEquals("Vector — 중첩 클래스: 없음", shape[0])
        assertTrue(shape[1], shape[1].contains("MAX_COMPONENT(public)") && shape[1].contains("ZERO(private)") && shape[1].contains("created(private)"))
        assertTrue(shape[2], shape[2].contains("getZERO()") && shape[2].contains("of(int, int)") && shape[2].contains("createdCount()"))
    }

    @Test
    fun `companion object 는 Companion 클래스와 필드 · 합성 접근자를 만든다`() {
        val shape = CompanionLab.objectShape()
        assertEquals("LegacyVector — 중첩 클래스: Companion", shape[0])
        assertTrue(shape[1], shape[1].contains("Companion(public)"))
        assertTrue(shape[2], shape[2].contains("ofStatic(int, int)"))
        assertTrue(shape[3], shape[3].contains("access\$getZERO\$cp()"))
    }

    @Test
    fun `companion 확장은 파일 파사드의 static 이고 수신 매개변수가 없다`() {
        val shape = CompanionLab.extensionShape()
        assertTrue(shape[2], shape[2].contains("unitX()") && shape[2].contains("getUNIT_Y()") && shape[2].contains("ofLines(String[])"))
    }

    @Test
    fun `Kotlin 과 자바 호출이 같은 값을 낸다`() {
        val kotlin = CompanionLab.kotlinCallSite()
        val java = CompanionLab.javaCallSite()
        assertEquals("Vector.of(3, 4) → Vector(3, 4)", kotlin[0])
        assertEquals("Vector.of(3, 4) → Vector(3, 4)", java[0])
        assertEquals("Vector.getZERO() → Vector(0, 0)", java[1])
        assertEquals("CompanionExtensionsKt.unitX() → Vector(1, 0)", java[6])
        assertTrue(kotlin[7], kotlin[7].startsWith("StringBuilder.ofLines(\"a\", \"b\") → a⏎b"))
    }

    @Test
    fun `companion object 는 값으로 넘어간다`() {
        assertEquals(
            listOf("parseAll(LegacyVector, …) → LegacyVector(1, 2)", "parseAll(LegacyVector, …) → LegacyVector(3, 4)"),
            CompanionLab.valueUse()
        )
    }

    @Test
    fun `모듈 클래스만 pre-release 로 표시된다`() {
        val module = CompanionLab.metadataExtraInt(CompanionLab.blockClass())
        val app = CompanionLab.metadataExtraInt(CompanionLabTest::class.java)
        assertTrue("모듈 xi=$module", module >= 0 && module and 2 != 0)
        assertTrue("app xi=$app", app >= 0 && app and 2 == 0)
    }
}
