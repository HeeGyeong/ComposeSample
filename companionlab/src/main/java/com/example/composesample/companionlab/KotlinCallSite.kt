package com.example.composesample.companionlab

import java.lang.reflect.Modifier

/** Kotlin 쪽 호출 모양 — 블록 멤버 · companion 확장 · companion object 를 모두 `Type.member` 로 부른다. */
fun kotlinCallSite(): List<String> {
    val v = Vector.of(3, 4)
    return listOf(
        "Vector.of(3, 4) → $v",
        "Vector.ZERO → ${Vector.ZERO}",
        "Vector.MAX_COMPONENT → ${Vector.MAX_COMPONENT}",
        "v.scaled(2) → ${v.scaled(2)}   // 인스턴스 멤버가 of() 를 한정 없이 부름",
        "Vector.createdCount() → ${Vector.createdCount()}   // 프로세스 전체 static — 화면을 다시 열면 늘어난다",
        "Vector.unitX() → ${Vector.unitX()}   // companion 확장 함수",
        "Vector.UNIT_Y → ${Vector.UNIT_Y}   // companion 확장 프로퍼티",
        "StringBuilder.ofLines(\"a\", \"b\") → ${oneLine(StringBuilder.ofLines("a", "b"))}   // 자바 클래스에 붙인 확장",
        "LegacyVector.of(1, 2) → ${LegacyVector.of(1, 2)}   // companion object",
    )
}

/** companion object 는 값이라 인터페이스 자리에 넘어간다 */
fun valueUse(): List<String> =
    parseAll(LegacyVector, listOf("1,2", "3, 4")).map { "parseAll(LegacyVector, …) → $it" }

/**
 * 클래스의 JVM 모양을 리플렉션으로 읽는다 — 중첩 클래스 · static 필드 · static 메서드(합성 포함).
 * 순서는 JVM 과 ART 가 다르므로(getDeclared* 순서는 명세에 없다) 이름으로 정렬한다.
 */
fun shapeOf(cls: Class<*>): List<String> {
    val nested = cls.declaredClasses.map { it.simpleName }.sorted()
    val fields = cls.declaredFields
        .filter { Modifier.isStatic(it.modifiers) && !it.isSynthetic }
        .map { "${it.name}(${visibility(it.modifiers)})" }
        .sorted()
    val methods = cls.declaredMethods.filter { Modifier.isStatic(it.modifiers) }
    val plain = methods.filter { !it.isSynthetic }.map { signature(it.name, it.parameterTypes) }.sorted()
    val synthetic = methods.filter { it.isSynthetic }.map { signature(it.name, it.parameterTypes) }.sorted()
    return listOf(
        "${cls.simpleName} — 중첩 클래스: " + nested.ifEmptyDash(),
        "  static 필드: " + fields.ifEmptyDash(),
        "  static 메서드: " + plain.ifEmptyDash(),
        "  합성 static 메서드: " + synthetic.ifEmptyDash(),
    )
}

/** Kotlin 메타데이터의 extraInt(xi). 2 비트가 pre-release 표시 — 이 모듈 클래스는 켜져 있고 app 클래스는 꺼져 있다. */
fun metadataExtraInt(cls: Class<*>): Int = cls.getAnnotation(Metadata::class.java)?.extraInt ?: -1

private fun visibility(modifiers: Int): String = when {
    Modifier.isPublic(modifiers) -> "public"
    Modifier.isPrivate(modifiers) -> "private"
    Modifier.isProtected(modifiers) -> "protected"
    else -> "package"
}

private fun signature(name: String, params: Array<Class<*>>): String =
    name + params.joinToString(", ", "(", ")") { it.simpleName }

private fun List<String>.ifEmptyDash(): String = if (isEmpty()) "없음" else joinToString(" · ")

private fun oneLine(sb: StringBuilder): String = sb.toString().trimEnd().replace("\n", "⏎")
