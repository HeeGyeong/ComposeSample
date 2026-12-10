package com.example.composesample.companionlab

/**
 * companion **블록** — 블록 안 멤버는 Vector 클래스 자체의 static 멤버로 컴파일된다.
 * `Vector$Companion` 클래스도, `Companion` 인스턴스 필드도 없다(JvmShape 로 런타임에 확인).
 *
 * Kotlin 2.5.0(만들 때는 2.4.21) + `-Xcompanion-blocks-and-extensions`(이 모듈에만 켬 — build.gradle 참고).
 */
class Vector(val x: Int, val y: Int) {

    companion {
        /** const 는 그대로 `public static final int` 필드 */
        const val MAX_COMPONENT = 100

        /** 일반 val 은 private static 필드 + static 게터 `getZERO()` */
        val ZERO: Vector = Vector(0, 0)

        /** 블록 안 private 상태도 클래스의 private static 필드다 */
        private var created = 0

        /** 팩토리 — Kotlin 은 `Vector.of(…)`, 자바도 `Vector.of(…)` */
        fun of(x: Int, y: Int): Vector {
            require(x in -MAX_COMPONENT..MAX_COMPONENT && y in -MAX_COMPONENT..MAX_COMPONENT) { "범위 밖: ($x, $y)" }
            created++
            return Vector(x, y)
        }

        fun createdCount(): Int = created

        // 블록 안 init { } 은 "illegal initializer inside companion block" 컴파일 오류(2.4.21 실측) — 초기화는 프로퍼티 초기식으로만
    }

    /** 인스턴스 멤버에서 블록 멤버를 한정 없이 부른다 */
    fun scaled(k: Int): Vector = of(x * k, y * k)

    override fun toString(): String = "Vector($x, $y)"
}
