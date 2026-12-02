package com.example.composesample.companionlab

/*
 * companion **확장** — 소유하지 않은 타입(자바 클래스 포함)에 `Type.f()` 형태의 타입 수준 멤버를 붙인다.
 * JVM 에서는 수신 클래스가 아니라 이 파일의 파사드 `CompanionExtensionsKt` 의 static 이고, 수신 매개변수가 없다
 * (일반 확장 `fun Vector.f()` 는 수신이 첫 매개변수). 그래서 자바는 `CompanionExtensionsKt.unitX()` 로만 부른다.
 *
 * 같은 파일에 수신 타입만 다른 같은 이름 · 같은 매개변수 · 같은 반환의 companion 확장을 두면 JVM 시그니처가 겹쳐
 * "platform declaration clash" 컴파일 오류다(2.4.21 실측) — 일반 확장은 수신이 매개변수라 안 겹친다. @JvmName 이나 파일 분리로 푼다.
 */

/** Vector 의 companion 확장 함수 — Kotlin 은 `Vector.unitX()` */
companion fun Vector.unitX(): Vector = Vector(1, 0)

/** companion 확장 프로퍼티 — 백킹 필드가 없어 게터만(`getUNIT_Y()`) */
companion val Vector.UNIT_Y: Vector
    get() = Vector(0, 1)

/** 자바 클래스(StringBuilder)에도 붙는다 — Kotlin 은 `StringBuilder.ofLines("a", "b")` */
companion fun StringBuilder.ofLines(vararg lines: String): StringBuilder =
    StringBuilder().apply { lines.forEach { appendLine(it) } }
