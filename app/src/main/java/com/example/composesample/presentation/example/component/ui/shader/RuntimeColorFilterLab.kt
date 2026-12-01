package com.example.composesample.presentation.example.component.ui.shader

import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * RuntimeColorFilter 카드(#180)의 순수 계산 — 셰이더와 같은 식의 CPU 거울 · 픽셀 판정 · 시간 통계.
 * 기기 없이 단위 테스트(RuntimeColorFilterLabTest)로 고정하고, 카드는 기기에서 읽은 픽셀을 이 식의 기대값과 맞춰 본다.
 */
internal object ColorGradeMath {
    /** 원문 셰이더의 세 색 — 어두운 곳 · 중간 · 밝은 곳 */
    val Shadow = floatArrayOf(0.06f, 0.04f, 0.28f)
    val Mid = floatArrayOf(0.95f, 0.10f, 0.62f)
    val High = floatArrayOf(0.12f, 0.96f, 0.98f)

    fun luminance(r: Float, g: Float, b: Float): Float = 0.299f * r + 0.587f * g + 0.114f * b

    /** 밝기 → 등급 색(원문 식: 0.5 아래는 shadow → mid, 위는 mid → high) */
    fun graded(lum: Float): FloatArray =
        if (lum < 0.5f) mix(Shadow, Mid, lum * 2f) else mix(Mid, High, (lum - 0.5f) * 2f)

    /**
     * 셰이더 `main(half4 inColor)` 의 CPU 판. 입력 · 출력 모두 프리멀티플라이드 [r, g, b, a](0~1).
     * 밝기도 원문처럼 프리멀티플라이드 rgb 로 잰다(반투명 픽셀은 그만큼 어둡게 등급이 매겨진다).
     * [multiplyAlpha] = true 가 원문(graded × a), false 는 a 를 곱하지 않은 판 — 반투명 픽셀이 실제보다 밝게 나온다.
     */
    fun apply(inColor: FloatArray, intensity: Float, multiplyAlpha: Boolean = true): FloatArray {
        val a = inColor[3]
        val g = graded(luminance(inColor[0], inColor[1], inColor[2]))
        val target = if (multiplyAlpha) FloatArray(3) { g[it] * a } else g
        return floatArrayOf(
            lerp(inColor[0], target[0], intensity),
            lerp(inColor[1], target[1], intensity),
            lerp(inColor[2], target[2], intensity),
            a
        )
    }

    /** 불투명 8비트 색(0xAARRGGBB)에 셰이더를 건 결과 — 출력도 불투명 */
    fun applyToOpaque(argb: Int, intensity: Float): Int {
        val out = apply(
            floatArrayOf(channel(argb, 16) / 255f, channel(argb, 8) / 255f, channel(argb, 0) / 255f, 1f),
            intensity
        )
        return opaque(out[0], out[1], out[2])
    }

    /**
     * 반투명 색을 검은 바탕에 그렸을 때 화면에 남는 색. src-over 에서 검정(0) 위라 결과 rgb = 셰이더가 낸 프리멀티플라이드 rgb.
     * [straightArgb] 는 Compose Color 처럼 '곱하지 않은' 8비트 색이다(그리기 전에 Skia 가 a 를 곱한다).
     */
    fun onBlack(straightArgb: Int, intensity: Float, multiplyAlpha: Boolean): Int {
        val a = channel(straightArgb, 24) / 255f
        val premul = floatArrayOf(
            channel(straightArgb, 16) / 255f * a,
            channel(straightArgb, 8) / 255f * a,
            channel(straightArgb, 0) / 255f * a,
            a
        )
        val out = apply(premul, intensity, multiplyAlpha)
        return opaque(out[0], out[1], out[2])
    }

    private fun mix(x: FloatArray, y: FloatArray, t: Float) = FloatArray(3) { lerp(x[it], y[it], t) }
    private fun lerp(x: Float, y: Float, t: Float) = x + (y - x) * t
}

/** 8비트 색 비교 · 평균 · 표기 */
internal object PixelMath {
    fun opaqueHex(argb: Int): String = String.format(Locale.US, "#%06X", argb and 0xFFFFFF)

    fun rgbText(argb: Int): String = "(${channel(argb, 16)}, ${channel(argb, 8)}, ${channel(argb, 0)})"

    /** 세 채널 차이 중 가장 큰 값 */
    fun distance(a: Int, b: Int): Int = maxOf(
        abs(channel(a, 16) - channel(b, 16)),
        abs(channel(a, 8) - channel(b, 8)),
        abs(channel(a, 0) - channel(b, 0))
    )

    /** 읽은 사각형의 평균 색(불투명으로) */
    fun average(pixels: IntArray): Int {
        if (pixels.isEmpty()) return 0
        var r = 0L
        var g = 0L
        var b = 0L
        for (p in pixels) {
            r += channel(p, 16)
            g += channel(p, 8)
            b += channel(p, 0)
        }
        val n = pixels.size
        return opaque(r / n / 255f, g / n / 255f, b / n / 255f)
    }
}

/** 같은 필터 · 같은 Paint 에 값만 바꿔 다시 넣었을 때 화면 색이 어느 쪽인지 */
internal enum class RefreshVerdict(val label: String) {
    Updated("바뀜 ✅"),
    Stale("그대로 ❌(옛 값)"),
    Other("둘 다 아님 ⚠️")
}

internal object RefreshJudge {
    /** 기대하는 두 색(바꾸기 전 · 후) 중 가까운 쪽 — 둘 다에서 [tolerance] 넘게 멀면 Other */
    fun judge(observed: Int, before: Int, after: Int, tolerance: Int = 8): RefreshVerdict {
        val toAfter = PixelMath.distance(observed, after)
        val toBefore = PixelMath.distance(observed, before)
        return when {
            toAfter <= tolerance && toAfter <= toBefore -> RefreshVerdict.Updated
            toBefore <= tolerance -> RefreshVerdict.Stale
            else -> RefreshVerdict.Other
        }
    }

    /**
     * 화면 판정 — 값을 0 으로 둔 뒤 읽은 색 [at0] 과 1 로 바꾼 뒤 읽은 색 [at1].
     * 둘 다 기대값과 맞으면 Updated, 두 색이 같으면(처음 그린 값에 멈춤) Stale, 그 밖은 Other.
     * 멈춘 칸은 처음 그린 값을 들고 있어 [at0] 도 0 의 기대값과 다를 수 있다 — 그래서 '안 바뀜' 을 둘의 차이로 가른다.
     */
    fun judgePair(at0: Int, at1: Int, expected0: Int, expected1: Int, tolerance: Int = 8): RefreshVerdict = when {
        PixelMath.distance(at0, expected0) <= tolerance && PixelMath.distance(at1, expected1) <= tolerance -> RefreshVerdict.Updated
        PixelMath.distance(at0, at1) <= tolerance -> RefreshVerdict.Stale
        else -> RefreshVerdict.Other
    }
}

/** inColor 가 프리멀티플라이드인지 — 흰색(알파 a)을 'rgb 를 불투명으로 그대로' 셰이더에 넣고 읽은 빨강 값으로 가른다 */
internal object PremultipliedJudge {
    fun judge(alpha8: Int, observedRed: Int, tolerance: Int = 3): String = when {
        abs(observedRed - alpha8) <= tolerance -> "프리멀티플라이드(흰색 × a = $alpha8)"
        abs(observedRed - 255) <= tolerance -> "곱하지 않은 값(흰색 그대로 255)"
        else -> "어느 쪽도 아님"
    }
}

/** 시간 측정 통계(나노초) */
internal object TimingStats {
    fun median(values: LongArray): Long {
        if (values.isEmpty()) return 0
        val sorted = values.sortedArray()
        val mid = sorted.size / 2
        return if (sorted.size % 2 == 1) sorted[mid] else (sorted[mid - 1] + sorted[mid]) / 2
    }

    fun micros(nanos: Long): String = String.format(Locale.US, "%.1f µs", nanos / 1000.0)

    /** a 가 b 의 몇 배인지(b 가 0 이면 '—') */
    fun ratio(a: Long, b: Long): String = if (b <= 0) "—" else String.format(Locale.US, "%.0f배", a.toDouble() / b)
}

private fun channel(argb: Int, shift: Int): Int = (argb ushr shift) and 0xFF

private fun opaque(r: Float, g: Float, b: Float): Int {
    fun c(v: Float) = (v.coerceIn(0f, 1f) * 255f).roundToInt()
    return (0xFF shl 24) or (c(r) shl 16) or (c(g) shl 8) or c(b)
}
