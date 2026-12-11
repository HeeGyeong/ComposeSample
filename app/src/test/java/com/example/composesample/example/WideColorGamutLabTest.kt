package com.example.composesample.example

import android.content.pm.ActivityInfo
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import com.example.composesample.presentation.example.component.ui.graphics.WideGamutLab
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 광색역 예제의 식 검증 — Compose ColorSpaces 변환(순수 Kotlin)으로 sRGB 밖 판정 · 잘림 흉내 · 원문 조건 · 정지점 · 띠 세기.
 * given : Display P3 끝 색(1, 0, 0) · sRGB 끝 색 · 원문 조건(window.isWideColorGamut)
 * when : sRGB 로 옮기거나(ExtendedSrgb 는 범위 밖 유지) 잘라서 되돌린다
 * then : P3 빨강은 sRGB 좌표 (1.09, −0.23, −0.15) 로 밖, 잘라 되돌리면 P3 (0.917, 0.200, 0.139) · 원문 조건은 기본 모드에서 false
 */
class WideColorGamutLabTest {

    private val p3Red = Color(1f, 0f, 0f, 1f, ColorSpaces.DisplayP3)
    private val p3Green = Color(0f, 1f, 0f, 1f, ColorSpaces.DisplayP3)

    @Test
    fun `P3 빨강 · 초록은 sRGB 밖, sRGB 끝 색은 안`() {
        assertArrayEquals(floatArrayOf(1.093f, -0.227f, -0.150f), WideGamutLab.srgbCoordinates(p3Red), 0.01f)
        assertTrue(WideGamutLab.isOutsideSrgb(p3Red))
        assertTrue(WideGamutLab.isOutsideSrgb(p3Green))
        assertFalse(WideGamutLab.isOutsideSrgb(Color(1f, 0f, 0f)))
        assertFalse(WideGamutLab.isOutsideSrgb(Color(0f, 1f, 0f).convert(ColorSpaces.DisplayP3)))
    }

    @Test
    fun `기본 모드 창 흉내 — sRGB 로 잘라 되돌리면 P3 빨강이 sRGB 빨강의 P3 좌표가 된다`() {
        val clipped = WideGamutLab.clipThroughSrgb(p3Red)
        assertEquals(ColorSpaces.DisplayP3, clipped.colorSpace)
        assertArrayEquals(floatArrayOf(0.917f, 0.200f, 0.139f), floatArrayOf(clipped.red, clipped.green, clipped.blue), 0.01f)
        // sRGB 안의 색은 잘라도 그대로(8비트 반올림만)
        val inside = Color(0.6f, 0.3f, 0.2f, 1f, ColorSpaces.DisplayP3)
        val back = WideGamutLab.clipThroughSrgb(inside)
        assertArrayEquals(floatArrayOf(0.6f, 0.3f, 0.2f), floatArrayOf(back.red, back.green, back.blue), 0.006f)
    }

    @Test
    fun `원문 조건은 기본 모드에서 false — 이미 광색역일 때만 true, 고친 조건은 화면만 본다`() {
        assertFalse(WideGamutLab.originalSnippetEnables(WideGamutLab.COLOR_MODE_DEFAULT, screenWide = true))
        assertTrue(WideGamutLab.originalSnippetEnables(WideGamutLab.COLOR_MODE_WIDE_COLOR_GAMUT, screenWide = true))
        assertFalse(WideGamutLab.originalSnippetEnables(WideGamutLab.COLOR_MODE_WIDE_COLOR_GAMUT, screenWide = false))
        assertTrue(WideGamutLab.fixedEnables(screenWide = true))
        assertFalse(WideGamutLab.fixedEnables(screenWide = false))
        assertEquals(WideGamutLab.COLOR_MODE_WIDE_COLOR_GAMUT, WideGamutLab.modeToRestore(WideGamutLab.COLOR_MODE_WIDE_COLOR_GAMUT))
        assertEquals("WIDE_COLOR_GAMUT", WideGamutLab.colorModeName(1))
        assertEquals("?(7)", WideGamutLab.colorModeName(7))
    }

    @Test
    fun `예제 상수는 ActivityInfo 의 colorMode 값과 같다(컴파일 상수라 JVM 에서도 읽힌다)`() {
        assertEquals(ActivityInfo.COLOR_MODE_DEFAULT, WideGamutLab.COLOR_MODE_DEFAULT)
        assertEquals(ActivityInfo.COLOR_MODE_WIDE_COLOR_GAMUT, WideGamutLab.COLOR_MODE_WIDE_COLOR_GAMUT)
        assertEquals(ActivityInfo.COLOR_MODE_HDR, WideGamutLab.COLOR_MODE_HDR)
    }

    @Test
    fun `색 공간이 섞인 목록 판정과 넓은 공간으로 모으기`() {
        val mixed = listOf(Color.White, p3Red)
        assertFalse(WideGamutLab.sameColorSpace(mixed))
        val unified = WideGamutLab.unify(mixed, ColorSpaces.DisplayP3)
        assertTrue(WideGamutLab.sameColorSpace(unified))
        assertArrayEquals(floatArrayOf(1f, 1f, 1f), floatArrayOf(unified[0].red, unified[0].green, unified[0].blue), 0.002f)
        // 넓은 쪽으로 모으면 P3 색은 잘리지 않는다
        assertArrayEquals(floatArrayOf(1f, 0f, 0f), floatArrayOf(unified[1].red, unified[1].green, unified[1].blue), 0.002f)
    }

    @Test
    fun `Oklab 정지점 — 양 끝은 그대로, 가운데는 sRGB 값 반반보다 밝다`() {
        val red = Color(1f, 0f, 0f)
        val green = Color(0f, 1f, 0f)
        val stops = WideGamutLab.oklabStops(red, green, 9)
        assertEquals(9, stops.size)
        assertArrayEquals(floatArrayOf(1f, 0f, 0f), floatArrayOf(stops.first().red, stops.first().green, stops.first().blue), 0.005f)
        assertArrayEquals(floatArrayOf(0f, 1f, 0f), floatArrayOf(stops.last().red, stops.last().green, stops.last().blue), 0.005f)
        val naive = WideGamutLab.naiveSrgbMix(red, green, 0.5f)
        assertArrayEquals(floatArrayOf(0.5f, 0.5f, 0f), floatArrayOf(naive.red, naive.green, naive.blue), 0.005f)
        assertTrue(WideGamutLab.relativeLuminance(stops[4]) > WideGamutLab.relativeLuminance(naive) + 0.1f)
    }

    @Test
    fun `창 그라데이션 가운데 — sRGB 에서 섞은 것과 P3 에서 섞은 것은 P3 성분으로 크게 다르고, 판정은 가까운 쪽`() {
        val red = Color(1f, 0f, 0f)
        val green = Color(0f, 1f, 0f)
        val srgbMix = WideGamutLab.p3Components(WideGamutLab.naiveMixIn(red, green, 0.5f, ColorSpaces.Srgb))
        val p3Mix = WideGamutLab.p3Components(WideGamutLab.naiveMixIn(red, green, 0.5f, ColorSpaces.DisplayP3))
        // sRGB (0.5, 0.5, 0) 를 P3 로 옮긴 값 vs sRGB 끝 색의 P3 좌표 (0.917, 0.200, 0.139) · (0.458, 0.985, 0.298) 반반
        assertArrayEquals(floatArrayOf(0.5f, 0.5f, 0.148f), srgbMix, 0.01f)
        assertArrayEquals(floatArrayOf(0.688f, 0.593f, 0.218f), p3Mix, 0.01f)
        assertEquals("sRGB 에서 섞임", WideGamutLab.mixSpaceOf(floatArrayOf(0.502f, 0.498f, 0.15f), srgbMix, p3Mix))
        assertEquals("P3 에서 섞임", WideGamutLab.mixSpaceOf(floatArrayOf(0.69f, 0.59f, 0.22f), srgbMix, p3Mix))
        // 둘 다 멀면(선형 공간에서 섞인 것 등) 판정하지 않는다
        assertEquals(null, WideGamutLab.mixSpaceOf(floatArrayOf(0.74f, 0.74f, 0.2f), srgbMix, p3Mix))
    }

    @Test
    fun `띠 세기 — 서로 다른 값 개수와 같은 값이 이어진 평균 폭`() {
        val values = floatArrayOf(0f, 0f, 0.5f, 0.5f, 1f, 1f)
        assertEquals(3, WideGamutLab.distinctLevels(values))
        assertEquals(2f, WideGamutLab.averageRun(values), 0f)
        // float 잡음(1/100000 아래)은 같은 값으로 센다
        assertEquals(1, WideGamutLab.distinctLevels(floatArrayOf(0.25f, 0.250001f)))
        assertEquals(0f, WideGamutLab.averageRun(FloatArray(0)), 0f)
    }

    @Test
    fun `표기 — 공간 이름과 소수 세 자리(로캘 고정)`() {
        assertEquals("P3(1.000, 0.000, 0.000)", WideGamutLab.fmt(p3Red))
        assertEquals("sRGB(1.000, 1.000, 1.000)", WideGamutLab.fmt(Color.White))
        assertEquals("(0.50, -0.25)", WideGamutLab.fmt(floatArrayOf(0.5f, -0.25f), 2))
    }
}
