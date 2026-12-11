package com.example.composesample.valueclasslab

import kotlin.math.sqrt

/**
 * full value class — 주 생성자의 val 프로퍼티가 여러 개인 value class(Kotlin 2.5.0 실험, `-Xfull-value-classes` — 이 모듈에만 켬).
 * 컴파일러는 equals · hashCode · toString 만 만든다. copy · componentN 은 없다.
 * 2.5.0 의 JVM 표현은 생성자 · 게터 · 세 함수를 가진 평범한 final 클래스다 — @JvmInline 처럼 펼쳐지지 않는다(ValueClassCalls.shapeOf 로 확인).
 */
value class Point(val x: Double, val y: Double) {
    // 불변식은 생성할 때 한 번 — 자바에서 new Point(…) 로 만들어도 돈다
    init {
        require(x.isFinite() && y.isFinite()) { "유한한 값만: ($x, $y)" }
    }

    // 계산 프로퍼티는 된다 — 본문에 값을 저장하는 프로퍼티(backing field)는 컴파일 오류
    val length: Double get() = sqrt(x * x + y * y)

    operator fun plus(other: Point): Point = Point(x + other.x, y + other.y)

    // copy 가 없으니 바꾼 값을 직접 만든다(what's new 2.5.0: 이후 릴리스의 'copy vars' — KT-44653)
    fun withX(newX: Double): Point = Point(newX, y)
}

/** 대조군 — 같은 모양의 data class. 같은 컴파일 단위라 이 클래스도 pre-release 로 표시된다 */
data class PointData(val x: Double, val y: Double)

/** 대조군 — 프로퍼티 하나인 기존 inline value class */
@JvmInline
value class Meters(val value: Double)

/** @JvmInline 없는 한 프로퍼티 value class — 플래그 아래에서는 full value class 로 컴파일된다(펼쳐지지 않음). 플래그가 없으면 컴파일 오류 */
value class Celsius(val value: Double)

/** abstract(sealed) value class — 부모의 init 이 모든 하위 값의 생성에서 돈다(what's new 2.5.0 의 예시 모양). 부모 주 생성자에는 val 을 못 둔다 */
sealed value class OrderedInterval<T : Comparable<T>> protected constructor(start: T, end: T) {
    init {
        require(start <= end) { "start <= end 이어야: $start > $end" }
    }
}

value class IntInterval(val start: Int, val end: Int) : OrderedInterval<Int>(start, end)

/** 프로퍼티 없는 value object — 상태 · 토큰처럼 값이 하나뿐이고 정체성이 필요 없는 타입 */
sealed interface LookupResult

value class Found(val name: String) : LookupResult

value object NotFound : LookupResult
