package com.example.composesample.example

import com.example.composesample.presentation.example.component.ui.graphics.BlurCornerRule
import com.example.composesample.presentation.example.component.ui.graphics.BlurRequest
import com.example.composesample.presentation.example.component.ui.graphics.OutlineKind
import com.example.composesample.presentation.example.component.ui.graphics.ReadoutText
import com.example.composesample.presentation.example.component.ui.graphics.ScrimChoice
import com.example.composesample.presentation.example.component.ui.graphics.StickyJudge
import com.example.composesample.presentation.example.component.ui.graphics.StickyVerdict
import com.example.composesample.presentation.example.component.ui.graphics.WindowReadout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 다이얼로그 배경 블러 예제의 1.13 카드(#189) — 창에서 되읽은 값을 판정하는 규칙을 JVM 에서 고정한다.
 * 규칙의 출처는 ui 1.13.0 AndroidDialog/AndroidPopup 소스와 android-16.0.0_r1 DecorView.updateBackgroundBlurCorners.
 */
class DialogBlurLabTest {

    @Test
    fun `블러 모서리는 둥근 사각형일 때만 그 반경이고 경로 · 빈 outline 은 0`() {
        assertEquals(63f, BlurCornerRule.blurCornerPx(OutlineKind.RoundRect, 63f), 0f)
        assertEquals(0f, BlurCornerRule.blurCornerPx(OutlineKind.RoundRect, 0f), 0f)
        assertEquals(0f, BlurCornerRule.blurCornerPx(OutlineKind.Path, 63f), 0f)
        assertEquals(0f, BlurCornerRule.blurCornerPx(OutlineKind.Empty, 63f), 0f)
        // Outline.setPath 는 반경을 정의되지 않음(음의 무한대)으로 둔다 — 둥근 사각형이라 해도 유한값만 쓴다
        assertEquals(0f, BlurCornerRule.blurCornerPx(OutlineKind.RoundRect, Float.NEGATIVE_INFINITY), 0f)
    }

    @Test
    fun `Compose 는 왼쪽 위 반경 하나를 넘기므로 모서리마다 다르면 블러와 어긋난다`() {
        val same = listOf(63f, 63f, 63f, 63f)
        val topLeftSquare = listOf(0f, 84f, 84f, 84f)
        assertEquals(63f, BlurCornerRule.composeRoundRectRadius(same), 0f)
        assertEquals(0f, BlurCornerRule.composeRoundRectRadius(topLeftSquare), 0f)
        assertTrue(BlurCornerRule.matches(same, BlurCornerRule.composeRoundRectRadius(same)))
        assertFalse(BlurCornerRule.matches(topLeftSquare, BlurCornerRule.composeRoundRectRadius(topLeftSquare)))
        assertFalse("경로 모양은 모서리 목록이 없다", BlurCornerRule.matches(emptyList(), 0f))
        assertTrue("1px 이내는 같은 것으로", BlurCornerRule.matches(listOf(63f, 63.5f, 62.4f, 63f), 63f))
    }

    @Test
    fun `Unspecified 나 0dp 뒤에 플래그가 남아 있으면 이전 값이 남은 것`() {
        assertEquals(StickyVerdict.AsRequested, StickyJudge.judge(BlurRequest.Value, 32, flagOn = true, radiusPx = 32))
        assertEquals(StickyVerdict.Other, StickyJudge.judge(BlurRequest.Value, 32, flagOn = true, radiusPx = 21))
        assertEquals(StickyVerdict.Off, StickyJudge.judge(BlurRequest.Zero, 32, flagOn = false, radiusPx = 32))
        assertEquals(StickyVerdict.Leftover, StickyJudge.judge(BlurRequest.Unspecified, 32, flagOn = true, radiusPx = 32))
        assertEquals(StickyVerdict.Off, StickyJudge.judge(BlurRequest.Unspecified, 32, flagOn = false, radiusPx = 32))
    }

    @Test
    fun `scrim 을 NaN 으로 되돌린 뒤 dim 이 마지막 준 값이면 남은 것`() {
        assertEquals(StickyVerdict.AsRequested, StickyJudge.judgeScrim(themeDefault = 0.6f, lastGiven = 0.3f, observed = 0.6f))
        assertEquals(StickyVerdict.Leftover, StickyJudge.judgeScrim(themeDefault = 0.6f, lastGiven = 0.3f, observed = 0.3f))
        assertEquals(StickyVerdict.Other, StickyJudge.judgeScrim(themeDefault = 0.6f, lastGiven = 0.3f, observed = 0f))
    }

    @Test
    fun `블러가 꺼지면 진한 scrim 을 고른다`() {
        assertEquals(0.1f, ScrimChoice.scrimFor(blurEnabled = true, withBlur = 0.1f, withoutBlur = 0.6f), 0f)
        assertEquals(0.6f, ScrimChoice.scrimFor(blurEnabled = false, withBlur = 0.1f, withoutBlur = 0.6f), 0f)
    }

    @Test
    fun `dp 를 px 로 — 420dpi(2_625) 에서 12dp 는 32px, 30dp 는 79px`() {
        assertEquals(32, ReadoutText.px(12f, 2.625f))
        assertEquals(79, ReadoutText.px(30f, 2.625f))
        assertEquals(63, ReadoutText.px(24f, 2.625f))
    }

    @Test
    fun `되읽은 값 문구`() {
        val r = WindowReadout(
            blurBehindPx = 32, blurFlag = true, dimFlag = true, dimAmount = 0.3f,
            windowWidth = 788, windowHeight = 1200, background = "색 #00000000",
            outlineKind = OutlineKind.Path, outlineRadius = 0f,
        )
        assertEquals("32 px · FLAG_BLUR_BEHIND 켜짐", ReadoutText.blurBehind(r))
        assertEquals("0.30 · FLAG_DIM_BEHIND 켜짐", ReadoutText.dim(r))
        assertEquals("경로 → 플랫폼은 0(직사각형)", ReadoutText.corner(r))
        assertEquals(0f, r.blurCornerPx, 0f)
        assertEquals("API 31 미만 · FLAG_BLUR_BEHIND 꺼짐", ReadoutText.blurBehind(r.copy(blurBehindPx = null, blurFlag = false)))
    }
}
