package com.example.composesample.valueclasslab

import java.lang.reflect.Method
import java.lang.reflect.Modifier

/** 2. 같음 — data class 와 같은 규칙. 정체성(===)은 Kotlin 에서 컴파일 오류라 여기서는 쓰지 못한다 */
fun equalityRows(): List<String> {
    val a = Point(1.0, 2.0)
    val b = Point(1.0, 2.0)
    val zero = 0.0
    val negativeZero = -0.0
    return listOf(
        "a == b → ${a == b}",
        "a.hashCode() == b.hashCode() → ${a.hashCode() == b.hashCode()}",
        "a.hashCode() == PointData(1.0, 2.0).hashCode() → ${a.hashCode() == PointData(1.0, 2.0).hashCode()}",
        "a.toString() → $a",
        "setOf(a, b, Point(2.0, 1.0)).size → ${setOf(a, b, Point(2.0, 1.0)).size}",
        "Point(0.0, 0.0) == Point(-0.0, 0.0) → ${Point(zero, zero) == Point(negativeZero, zero)}" +
            "   // data class 도 ${PointData(zero, zero) == PointData(negativeZero, zero)} · Double 0.0 == -0.0 은 ${zero == negativeZero}",
    )
}

/** 3. 생성 검사 · copy 대신 */
fun constructionRows(): List<String> {
    val p = Point(3.0, 4.0)
    val rejected = runCatching { Point(Double.NaN, 0.0) }.exceptionOrNull()
    return listOf(
        "Point(3.0, 4.0).length → ${p.length}   // 계산 프로퍼티",
        "p.withX(10.0) → ${p.withX(10.0)}   // copy 가 없어 손으로",
        "p + Point(1.0, 1.0) → ${p + Point(1.0, 1.0)}",
        "Point(NaN, 0.0) → ${rejected?.javaClass?.simpleName}: ${rejected?.message}",
    )
}

/** 4. 구조 분해 — 같은 `val (y, x)` 가 data class 는 위치로, full value class 는 이름으로 풀린다 */
fun destructuringRows(): List<String> {
    val p = Point(3.0, 1.0)
    (val px = x, val py = y) = p
    return listOf(
        "(val px = x, val py = y) = Point(3.0, 1.0) → px=$px, py=$py   // 이름을 적는 형태",
        "val (y, x) = Point(3.0, 1.0) → ${swappedValue(p)}   // componentN 이 없다 → 이름으로",
        "val (y, x) = PointData(3.0, 1.0) → ${swappedData(PointData(3.0, 1.0))}   // component1 · component2 → 위치로",
    )
}

private fun swappedValue(p: Point): String {
    val (y, x) = p
    return "y=$y, x=$x"
}

private fun swappedData(d: PointData): String {
    val (y, x) = d
    return "y=$y, x=$x"
}

/** 5. sealed value class · value object */
fun hierarchyRows(): List<String> {
    val rejected = runCatching { IntInterval(3, 1) }.exceptionOrNull()
    return listOf(
        "IntInterval(1, 3) → ${IntInterval(1, 3)}",
        "IntInterval(3, 1) → ${rejected?.javaClass?.simpleName}: ${rejected?.message}   // 부모 OrderedInterval 의 init",
        "describe(Found(\"kim\")) → ${describe(Found("kim"))}",
        "describe(NotFound) → ${describe(NotFound)}",
        "NotFound.toString() → $NotFound · hashCode() → ${NotFound.hashCode()}",
    )
}

private fun describe(result: LookupResult): String = when (result) {
    is Found -> "찾음: ${result.name}"
    NotFound -> "없음"
}

// 7. 매개변수 — 같은 모양의 함수 셋이 JVM 에서 어떤 이름 · 매개변수 타입이 되는지(parameterShapes 가 리플렉션으로 읽는다)
fun takePoint(p: Point): Double = p.x
fun takeMeters(m: Meters): Double = m.value
fun takeCelsius(c: Celsius): Double = c.value

/**
 * 클래스의 JVM 모양 — 생성자(가시성 · 매개변수, 합성은 *)와 선언된 메서드(합성은 따로).
 * 순서는 JVM 과 ART 가 다르므로(getDeclared* 순서는 명세에 없다) 이름으로 정렬한다.
 */
fun shapeOf(cls: Class<*>): List<String> {
    val constructors = cls.declaredConstructors
        .map { "${visibility(it.modifiers)}(${it.parameterTypes.joinToString(", ") { p -> p.simpleName }})" + if (it.isSynthetic) "*" else "" }
        .sorted()
    val (synthetic, plain) = cls.declaredMethods.partition { it.isSynthetic }
    return listOf(
        "${cls.simpleName} — 생성자: " + constructors.ifEmptyDash(),
        "  메서드: " + methodNames(plain).ifEmptyDash(),
        "  합성 메서드: " + methodNames(synthetic).ifEmptyDash(),
    )
}

private fun methodNames(methods: List<Method>): List<String> =
    methods.map { it.name + if (Modifier.isStatic(it.modifiers)) "(static)" else "" }.distinct().sorted()

/** 파일 파사드에서 이름이 prefix 로 시작하는 static 메서드의 JVM 이름과 매개변수 타입 */
fun signaturesOf(facade: Class<*>, prefix: String): List<String> =
    facade.declaredMethods
        .filter { Modifier.isStatic(it.modifiers) && it.name.startsWith(prefix) }
        .map { it.name + it.parameterTypes.joinToString(", ", "(", ")") { p -> p.simpleName } }
        .sorted()

/** Kotlin 메타데이터의 extraInt(xi). 2 비트가 pre-release 표시 — 이 모듈 클래스는 켜져 있고 app 클래스는 꺼져 있다 */
fun metadataExtraInt(cls: Class<*>): Int = cls.getAnnotation(Metadata::class.java)?.extraInt ?: -1

private fun visibility(modifiers: Int): String = when {
    Modifier.isPublic(modifiers) -> "public"
    Modifier.isPrivate(modifiers) -> "private"
    Modifier.isProtected(modifiers) -> "protected"
    else -> "package"
}

private fun List<String>.ifEmptyDash(): String = if (isEmpty()) "없음" else joinToString(" · ")
