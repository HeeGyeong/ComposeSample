package com.example.composesample.example

import com.example.composesample.presentation.example.component.ui.shader.ColorGradeMath
import com.example.composesample.presentation.example.component.ui.shader.PixelMath
import com.example.composesample.presentation.example.component.ui.shader.PremultipliedJudge
import com.example.composesample.presentation.example.component.ui.shader.RefreshJudge
import com.example.composesample.presentation.example.component.ui.shader.RefreshVerdict
import com.example.composesample.presentation.example.component.ui.shader.TimingStats
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * AGSL 예제의 RuntimeColorFilter 카드(#180) — 셰이더와 같은 식의 CPU 거울과 판정을 JVM 에서 고정한다.
 * 기대 색은 Pixel 8 API 36 에뮬레이터에서 셰이더가 실제로 낸 색(소프트웨어 Canvas · PixelCopy 가 같은 값)이다.
 */
class RuntimeColorFilterLabTest {

    @Test
    fun `밝기 0 · 0_5 · 1 은 원문의 세 색이고 0_25 는 shadow 와 mid 의 가운데`() {
        assertArrayEquals(ColorGradeMath.Shadow, ColorGradeMath.graded(0f), 1e-6f)
        assertArrayEquals(ColorGradeMath.Mid, ColorGradeMath.graded(0.5f), 1e-6f)
        assertArrayEquals(ColorGradeMath.High, ColorGradeMath.graded(1f), 1e-6f)
        val quarter = ColorGradeMath.graded(0.25f)
        for (i in 0..2) assertEquals((ColorGradeMath.Shadow[i] + ColorGradeMath.Mid[i]) / 2f, quarter[i], 1e-6f)
    }

    @Test
    fun `회색 80 은 세기 0 이면 그대로, 1 이면 기기에서 본 F11A9E`() {
        val gray = 0xFF808080.toInt()
        assertEquals(gray, ColorGradeMath.applyToOpaque(gray, 0f))
        assertEquals(0xFFF11A9E.toInt(), ColorGradeMath.applyToOpaque(gray, 1f))
    }

    @Test
    fun `반투명 D0D0D0 을 검은 바탕에 — a 를 곱한 판과 안 곱한 판이 기기 화면과 같은 값`() {
        // 알파 255 · 128 · 64 (Compose Color 의 1 · 0.5 · 0.25 를 8비트로)
        fun rgb(argb: Int) = PixelMath.rgbText(argb)
        assertEquals("(109, 164, 216)", rgb(ColorGradeMath.onBlack(0xFFD0D0D0.toInt(), 1f, multiplyAlpha = true)))
        assertEquals("(101, 11, 71)", rgb(ColorGradeMath.onBlack(0x80D0D0D0.toInt(), 1f, multiplyAlpha = true)))
        assertEquals("(27, 4, 27)", rgb(ColorGradeMath.onBlack(0x40D0D0D0, 1f, multiplyAlpha = true)))
        assertEquals("(109, 164, 216)", rgb(ColorGradeMath.onBlack(0xFFD0D0D0.toInt(), 1f, multiplyAlpha = false)))
        assertEquals("(201, 23, 142)", rgb(ColorGradeMath.onBlack(0x80D0D0D0.toInt(), 1f, multiplyAlpha = false)))
        assertEquals("(108, 16, 107)", rgb(ColorGradeMath.onBlack(0x40D0D0D0, 1f, multiplyAlpha = false)))
    }

    @Test
    fun `a 를 곱하지 않으면 출력 rgb 가 a 를 넘는다 — 틀린 프리멀티플라이드`() {
        val half = floatArrayOf(0.4f, 0.4f, 0.4f, 0.5f) // 흰색 80% 를 a 0.5 로 곱한 입력
        val right = ColorGradeMath.apply(half, 1f, multiplyAlpha = true)
        val wrong = ColorGradeMath.apply(half, 1f, multiplyAlpha = false)
        assertTrue(right.take(3).all { it <= right[3] + 1e-6f })
        assertTrue(wrong.take(3).any { it > wrong[3] })
    }

    @Test
    fun `같은 Paint 판정 — 기대 색 쪽이면 바뀜, 옛 색 쪽이면 그대로`() {
        val gray = 0xFF808080.toInt()
        val pink = 0xFFF11A9E.toInt()
        assertEquals(RefreshVerdict.Updated, RefreshJudge.judge(0xFFF21B9D.toInt(), before = gray, after = pink))
        assertEquals(RefreshVerdict.Stale, RefreshJudge.judge(gray, before = gray, after = pink))
        // 소프트웨어 ⑥ 단계: 값을 0 으로 되돌렸는데 분홍 그대로 → 기대(회색) 가 아니라 옛 값
        assertEquals(RefreshVerdict.Stale, RefreshJudge.judge(pink, before = pink, after = gray))
        assertEquals(RefreshVerdict.Other, RefreshJudge.judge(0xFF00FF00.toInt(), before = gray, after = pink))
    }

    @Test
    fun `화면 판정 — 처음 그린 0_5 에 멈춘 칸은 0 과 1 에서 같은 색이라 그대로`() {
        val gray = 0xFF808080.toInt()
        val pink = 0xFFF11A9E.toInt()
        val stuckAtHalf = 0xFFB94D8F.toInt()
        assertEquals(RefreshVerdict.Updated, RefreshJudge.judgePair(gray, pink, gray, pink))
        assertEquals(RefreshVerdict.Stale, RefreshJudge.judgePair(stuckAtHalf, stuckAtHalf, gray, pink))
        assertEquals(RefreshVerdict.Stale, RefreshJudge.judgePair(gray, gray, gray, pink))
        assertEquals(RefreshVerdict.Other, RefreshJudge.judgePair(gray, stuckAtHalf, gray, pink))
    }

    @Test
    fun `프리멀티플라이드 판정 — 흰색 a 128 을 읽어 128 이면 곱한 값, 255 면 곱하지 않은 값`() {
        assertTrue(PremultipliedJudge.judge(128, 128).startsWith("프리멀티플라이드"))
        assertTrue(PremultipliedJudge.judge(128, 255).startsWith("곱하지 않은"))
        assertEquals("어느 쪽도 아님", PremultipliedJudge.judge(128, 200))
    }

    @Test
    fun `픽셀 도우미 — 거리 · 평균 · 표기`() {
        assertEquals(3, PixelMath.distance(0xFF102030.toInt(), 0xFF112233.toInt()))
        assertEquals(0xFF141414.toInt(), PixelMath.average(intArrayOf(0xFF0A0A0A.toInt(), 0xFF1E1E1E.toInt())))
        assertEquals(0, PixelMath.average(IntArray(0)))
        assertEquals("#F11A9E", PixelMath.opaqueHex(0xFFF11A9E.toInt()))
    }

    @Test
    fun `시간 통계 — 중앙값 · 배수 · 표기`() {
        assertEquals(3L, TimingStats.median(longArrayOf(5, 1, 3)))
        assertEquals(2L, TimingStats.median(longArrayOf(1, 3, 2, 2)))
        assertEquals(0L, TimingStats.median(LongArray(0)))
        assertEquals("36배", TimingStats.ratio(16_625, 458))
        assertEquals("—", TimingStats.ratio(1, 0))
        assertEquals("16.6 µs", TimingStats.micros(16_625))
    }
}
