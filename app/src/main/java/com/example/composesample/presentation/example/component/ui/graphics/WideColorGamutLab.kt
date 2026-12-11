package com.example.composesample.presentation.example.component.ui.graphics

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.colorspace.ColorSpace
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import java.util.Locale

/**
 * 광색역 예제(WideColorGamutExampleUI)의 식 — 플랫폼 없이 JVM 단위 테스트로 돈다.
 * Compose 의 ColorSpaces 변환은 순수 Kotlin 이다. sRGB 로 옮기면 0..1 로 잘리고 8비트로 맞춰지며(Color 생성자),
 * ExtendedSrgb 로 옮기면 범위 밖 값이 남는다 — 이 차이로 'sRGB 로 못 그리는 색' 을 가른다.
 */
internal object WideGamutLab {

    // ActivityInfo.COLOR_MODE_* 와 같은 값. 그 상수는 API 26 이라 여기서 직접 쓰면 release(minSdk 24) lint 가 InlinedApi 로 잡는다
    const val COLOR_MODE_DEFAULT = 0
    const val COLOR_MODE_WIDE_COLOR_GAMUT = 1
    const val COLOR_MODE_HDR = 2

    fun colorModeName(mode: Int): String = when (mode) {
        COLOR_MODE_DEFAULT -> "DEFAULT"
        COLOR_MODE_WIDE_COLOR_GAMUT -> "WIDE_COLOR_GAMUT"
        COLOR_MODE_HDR -> "HDR"
        else -> "?($mode)"
    }

    /**
     * 원문 스니펫의 조건 — `window.isWideColorGamut` 일 때만 켠다.
     * 플랫폼 구현(android-35 Window.java)은 `getColorMode() == COLOR_MODE_WIDE_COLOR_GAMUT && isScreenWideColorGamut()` 이라
     * 기본 모드 창에서는 항상 false → 이 조건으로는 켜지지 않는다.
     */
    fun originalSnippetEnables(currentMode: Int, screenWide: Boolean): Boolean =
        currentMode == COLOR_MODE_WIDE_COLOR_GAMUT && screenWide

    /** 고친 조건 — 화면(Configuration.isScreenWideColorGamut)이 광색역이면 켠다 */
    fun fixedEnables(screenWide: Boolean): Boolean = screenWide

    /** 나갈 때 되돌릴 값 — 원문은 DEFAULT 로 덮지만, 들어올 때 읽은 값으로 돌려야 매니페스트 · 다른 화면의 설정이 남는다 */
    fun modeToRestore(modeOnEnter: Int): Int = modeOnEnter

    /** sRGB 좌표(잘리지 않게 ExtendedSrgb 로) — 0..1 밖이면 sRGB 창에서는 그릴 수 없는 색 */
    fun srgbCoordinates(color: Color): FloatArray {
        val c = color.convert(ColorSpaces.ExtendedSrgb)
        return floatArrayOf(c.red, c.green, c.blue)
    }

    fun isOutsideSrgb(color: Color, tolerance: Float = 0.002f): Boolean =
        srgbCoordinates(color).any { it < -tolerance || it > 1f + tolerance }

    /** 기본 모드 창이 하는 일을 흉내 — sRGB 로 잘라(8비트) 넣은 뒤 원래 공간으로 다시 읽는다 */
    fun clipThroughSrgb(color: Color): Color = color.convert(ColorSpaces.Srgb).convert(color.colorSpace)

    /** 두 색의 성분별 최대 차 — 같은 공간에서 비교한다 */
    fun maxComponentGap(a: FloatArray, b: FloatArray): Float =
        a.indices.maxOf { kotlin.math.abs(a[it] - b[it]) }

    /** 한 Brush 의 색이 모두 같은 색 공간인가 — 플랫폼 LinearGradient(long[]) 는 아니면 IllegalArgumentException */
    fun sameColorSpace(colors: List<Color>): Boolean = colors.map { it.colorSpace }.distinct().size <= 1

    /** 섞인 색을 한 공간으로 모은다(넓은 공간으로 모으면 잘리지 않는다) */
    fun unify(colors: List<Color>, space: ColorSpace): List<Color> = colors.map { it.convert(space) }

    /** Compose lerp(Oklab 보간)로 미리 계산한 그라데이션 정지점 — 끝 색과 같은 공간으로 나온다 */
    fun oklabStops(start: Color, end: Color, count: Int): List<Color> {
        require(count >= 2) { "정지점은 두 개 이상" }
        return List(count) { lerp(start, end, it / (count - 1f)) }
    }

    /** 단순 sRGB(감마 값) 선형 보간 — 플랫폼 그라데이션이 sRGB 창에서 하는 섞기의 기준 */
    fun naiveSrgbMix(start: Color, end: Color, fraction: Float): Color {
        val s = start.convert(ColorSpaces.Srgb)
        val e = end.convert(ColorSpaces.Srgb)
        return Color(
            red = s.red + (e.red - s.red) * fraction,
            green = s.green + (e.green - s.green) * fraction,
            blue = s.blue + (e.blue - s.blue) * fraction,
            alpha = 1f
        )
    }

    /**
     * 두 끝 색을 [space] 로 옮겨 성분(감마 값)별로 섞은 색 — 창이 그 공간 버퍼일 때 그라데이션이 내는 가운데의 기준.
     * sRGB 창이면 sRGB, 광색역 모드 창이면 Display P3 에서 섞인다(4번 카드의 '섞는 공간은 그리는 곳' 을 창에서 확인).
     */
    fun naiveMixIn(start: Color, end: Color, fraction: Float, space: ColorSpace): Color {
        val s = start.convert(space)
        val e = end.convert(space)
        return Color(
            red = s.red + (e.red - s.red) * fraction,
            green = s.green + (e.green - s.green) * fraction,
            blue = s.blue + (e.blue - s.blue) * fraction,
            alpha = 1f,
            colorSpace = space
        )
    }

    /** P3 성분 배열 */
    fun p3Components(color: Color): FloatArray {
        val c = color.convert(ColorSpaces.DisplayP3)
        return floatArrayOf(c.red, c.green, c.blue)
    }

    /**
     * 창에서 읽은 그라데이션 가운데(P3 성분)가 'sRGB 에서 섞임' · 'P3 에서 섞임' 예상 중 어디에 가까운가.
     * 8비트 버퍼 · 변환 반올림을 넘는 차이([tolerance])면 어느 쪽도 아니라고 null.
     */
    fun mixSpaceOf(measuredP3: FloatArray, srgbMixP3: FloatArray, p3Mix: FloatArray, tolerance: Float = 0.02f): String? {
        val toSrgb = maxComponentGap(measuredP3, srgbMixP3)
        val toP3 = maxComponentGap(measuredP3, p3Mix)
        return when {
            toSrgb <= tolerance && toSrgb < toP3 -> "sRGB 에서 섞임"
            toP3 <= tolerance && toP3 < toSrgb -> "P3 에서 섞임"
            else -> null
        }
    }

    /** 상대 휘도(0 검정 ~ 1 흰색) — 가운데가 '탁한지' 를 숫자로 */
    fun relativeLuminance(color: Color): Float = color.luminance()

    /**
     * 한 줄 픽셀의 채널 값(그 비트맵 공간의 0..1 성분)에서 서로 다른 값 개수 — 적을수록 띠(banding)가 굵다.
     * 비트맵마다 저장 비트 수가 달라(565 의 빨강 5비트 · 8888 의 8비트 · F16 의 반정밀도) 정수 대신 성분으로 센다.
     */
    fun distinctLevels(values: FloatArray): Int = values.map { quantize(it) }.distinct().size

    /** 띠 하나의 평균 폭(px) — 같은 값이 이어진 구간 길이의 평균 */
    fun averageRun(values: FloatArray): Float {
        if (values.isEmpty()) return 0f
        var runs = 1
        for (i in 1 until values.size) {
            if (quantize(values[i]) != quantize(values[i - 1])) runs++
        }
        return values.size.toFloat() / runs
    }

    // 1/100000 단위로 맞춰 float 잡음(같은 저장값이 변환 중 아주 조금 다르게 읽히는 것)을 하나로 센다
    private fun quantize(v: Float): Int = kotlin.math.round(v * 100_000f).toInt()

    fun fmt(values: FloatArray, digits: Int = 3): String =
        values.joinToString(", ", "(", ")") { String.format(Locale.US, "%.${digits}f", it) }

    fun fmt(color: Color, digits: Int = 3): String =
        "${spaceLabel(color.colorSpace)}${fmt(floatArrayOf(color.red, color.green, color.blue), digits)}"

    fun spaceLabel(space: ColorSpace): String = when (space) {
        ColorSpaces.Srgb -> "sRGB"
        ColorSpaces.DisplayP3 -> "P3"
        ColorSpaces.ExtendedSrgb -> "extSRGB"
        ColorSpaces.LinearSrgb -> "linSRGB"
        ColorSpaces.LinearExtendedSrgb -> "linExtSRGB"
        ColorSpaces.Bt2020 -> "BT2020"
        ColorSpaces.Bt2020Hlg -> "BT2020-HLG"
        ColorSpaces.Oklab -> "Oklab"
        else -> space.name
    }
}
