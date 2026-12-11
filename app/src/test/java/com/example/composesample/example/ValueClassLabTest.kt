package com.example.composesample.example

import com.example.composesample.valueclasslab.ValueClassLab
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Kotlin 2.5.0 full value class 예제(#195) — -Xfull-value-classes 로 컴파일된 :valueclasslab 모듈을 플래그 없는 app 쪽에서
 * 자바 진입점(ValueClassLab)으로만 불러 결과 · JVM 모양을 고정한다.
 * given : full value class Point · data class PointData · @JvmInline Meters · 한 프로퍼티 full value class Celsius · sealed value class · value object
 * when : Kotlin · 자바 호출, 리플렉션으로 JVM 모양 읽기, Kotlin 메타데이터 xi 읽기
 * then : equals · hashCode 는 data class 와 같고 copy · componentN 이 없으며, 괄호 구조 분해는 이름으로, 모듈 클래스만 pre-release 표시
 */
class ValueClassLabTest {

    @Test
    fun `같음은 data class 와 같은 규칙이다`() {
        val rows = ValueClassLab.equality()
        assertEquals("a == b → true", rows[0])
        assertEquals("a.hashCode() == PointData(1.0, 2.0).hashCode() → true", rows[2])
        assertEquals("a.toString() → Point(x=1.0, y=2.0)", rows[3])
        assertEquals("setOf(a, b, Point(2.0, 1.0)).size → 2", rows[4])
        assertTrue(rows[5], rows[5].startsWith("Point(0.0, 0.0) == Point(-0.0, 0.0) → false") && rows[5].contains("data class 도 false"))
    }

    @Test
    fun `init 검사는 Kotlin 과 자바 생성 모두에서 돈다`() {
        assertEquals("Point(NaN, 0.0) → IllegalArgumentException: 유한한 값만: (NaN, 0.0)", ValueClassLab.construction()[3])
        val java = ValueClassLab.javaCallSite()
        assertEquals("a.equals(b) → true", java[1])
        assertTrue(java[2], java[2].startsWith("a == b → false"))
        assertEquals("new Point(Double.NaN, 0.0) → IllegalArgumentException: 유한한 값만: (NaN, 0.0)", java[3])
    }

    @Test
    fun `같은 val (y, x) 가 value class 는 이름으로 data class 는 위치로 풀린다`() {
        val rows = ValueClassLab.destructuring()
        assertTrue(rows[0], rows[0].contains("px=3.0, py=1.0"))
        assertTrue(rows[1], rows[1].contains("y=1.0, x=3.0"))
        assertTrue(rows[2], rows[2].contains("y=3.0, x=1.0"))
    }

    @Test
    fun `sealed 부모의 init 이 돌고 value object 는 싱글턴 값이다`() {
        val rows = ValueClassLab.hierarchy()
        assertTrue(rows[1], rows[1].startsWith("IntInterval(3, 1) → IllegalArgumentException: start <= end 이어야: 3 > 1"))
        assertEquals("NotFound.toString() → NotFound · hashCode() → 0", rows[4])
        assertEquals("NotFound — 생성자: private()", rows[5])
    }

    @Test
    fun `full value class 는 copy 와 componentN 이 없는 일반 클래스다`() {
        val shapes = ValueClassLab.shapes()
        assertEquals("Point — 생성자: public(double, double)", shapes[0])
        assertTrue(shapes[1], !shapes[1].contains("copy") && !shapes[1].contains("component"))
        assertEquals("  합성 메서드: 없음", shapes[2])
        assertTrue(shapes[4], shapes[4].contains("copy") && shapes[4].contains("component1"))
        assertEquals("Meters — 생성자: private(double)*", shapes[6])
        assertTrue(shapes[8], shapes[8].contains("box-impl"))
        assertEquals("Celsius — 생성자: public(double)", shapes[9])
        assertEquals("  합성 메서드: 없음", shapes[11])
    }

    @Test
    fun `inline value class 만 매개변수가 펼쳐지고 이름이 바뀐다`() {
        val params = ValueClassLab.parameterShapes()
        assertTrue(params.toString(), params.contains("takePoint(Point)") && params.contains("takeCelsius(Celsius)"))
        assertTrue(params.toString(), params.any { it.startsWith("takeMeters-") && it.endsWith("(double)") })
    }

    @Test
    fun `모듈 클래스는 value class 를 안 쓴 것까지 pre-release 로 표시된다`() {
        val value = ValueClassLab.metadataExtraInt(ValueClassLab.valueClass())
        val data = ValueClassLab.metadataExtraInt(ValueClassLab.dataClass())
        val app = ValueClassLab.metadataExtraInt(ValueClassLabTest::class.java)
        assertTrue("Point xi=$value", value >= 0 && value and 2 != 0)
        assertTrue("PointData xi=$data", data >= 0 && data and 2 != 0)
        assertTrue("app xi=$app", app >= 0 && app and 2 == 0)
    }
}
