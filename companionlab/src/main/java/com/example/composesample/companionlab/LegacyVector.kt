package com.example.composesample.companionlab

/** 문자열을 받아 값을 만드는 공통 계약 — companion **object** 는 이것을 구현해 값으로 넘길 수 있다. */
interface VectorParser<T> {
    fun parse(text: String): T
}

/**
 * 비교 대상 — 기존 companion **object**. `LegacyVector$Companion` 클래스와 `Companion` static 필드가 생기고,
 * 자바에서는 `LegacyVector.Companion.of(…)` 로 부른다(@JvmStatic 을 단 멤버만 `LegacyVector.ofStatic(…)`).
 */
class LegacyVector(val x: Int, val y: Int) {

    companion object : VectorParser<LegacyVector> {
        val ZERO: LegacyVector = LegacyVector(0, 0)

        fun of(x: Int, y: Int): LegacyVector = LegacyVector(x, y)

        @JvmStatic
        fun ofStatic(x: Int, y: Int): LegacyVector = LegacyVector(x, y)

        /** "1,2" → LegacyVector(1, 2) */
        override fun parse(text: String): LegacyVector {
            val (a, b) = text.split(",").map { it.trim().toInt() }
            return LegacyVector(a, b)
        }
    }

    override fun toString(): String = "LegacyVector($x, $y)"
}

/**
 * companion object 는 **값**이라 인터페이스 자리에 그대로 넘어간다: `parseAll(LegacyVector, …)`.
 * companion 블록은 값이 아니라 `parseAll(Vector, …)` 는 "classifier 'class Vector : Any' does not have a companion object,
 * so it cannot be used as an expression" 컴파일 오류(2.4.21 실측) — 이것이 companion object 를 남겨야 하는 경우다.
 */
fun <T> parseAll(parser: VectorParser<T>, inputs: List<String>): List<T> = inputs.map(parser::parse)
