package com.example.composesample.example

import com.example.composesample.presentation.example.component.ui.button.ButtonGroupLab
import com.example.composesample.presentation.example.component.ui.button.ButtonGroupLab.IndicatorRule.V1_5_0
import com.example.composesample.presentation.example.component.ui.button.ButtonGroupLab.IndicatorRule.V1_6_0
import com.example.composesample.presentation.example.component.ui.button.ButtonGroupLab.Overflow
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * ButtonGroup(material3 1.5.0 ~ 1.6.0-alpha03) 측정 규칙 거울 검증 — 넘침 칸 수 · 표시기 제약(버전별) · 누름 확장.
 * given : 칸 폭(px) · 간격 12 · 표시기 48 / 80dp(=210px, 밀도 2.625) 세 칸 · 이웃 한계 24dp(=63px)
 * when : 넘침을 계산하거나 한 칸을 누른다
 * then : 앞에서부터 들어가는 데까지만 보이고, 고정 폭 그룹은 1.5.0 에서만 표시기 제약이 뒤집히며, 확장은 이웃 한계에서 멈춘다
 */
class ButtonGroupLabTest {

    private val three = intArrayOf(210, 210, 210)
    private fun limits(px: Float) = FloatArray(3) { px }

    @Test
    fun `칸 폭 합과 간격이 최대 폭 안이면 넘침 없음, 1px 모자라면 표시기 폭을 먼저 빼고 들어가는 데까지`() {
        val widths = intArrayOf(100, 100, 100)
        assertEquals(Overflow(3, null), ButtonGroupLab.overflow(widths, 12, 324, 48))
        // 323 - 48 = 275 → 100 → 163 → 100 → 51 → 100 은 안 들어감 → 2칸, 표시기 최대 폭 51 + 48
        assertEquals(Overflow(2, 99), ButtonGroupLab.overflow(widths, 12, 323, 48))
    }

    @Test
    fun `들어가지 않는 칸을 만나면 멈춘다 — 뒤의 작은 칸도 메뉴로`() {
        // 252 → 100 → 140 → 200 은 안 들어감 → 멈춤(뒤의 50 은 140 안에 들어가도 메뉴로)
        assertEquals(Overflow(1, 188), ButtonGroupLab.overflow(intArrayOf(100, 200, 50), 12, 300, 48))
        // 첫 칸부터 안 들어가면 0칸 — 표시기는 그룹 폭 전체
        assertEquals(Overflow(0, 300), ButtonGroupLab.overflow(intArrayOf(400), 12, 300, 48))
    }

    @Test
    fun `1점5점0 표시기 제약 — 고정 폭 그룹이 넘치면 max 가 min 보다 작아진다`() {
        val max = ButtonGroupLab.overflow(intArrayOf(100, 100, 100), 12, 323, 48).indicatorMaxWidth
        assertEquals(99, max)
        assertTrue(ButtonGroupLab.indicatorThrows(groupMinWidth = 323, indicatorMaxWidth = max, rule = V1_5_0)) // fillMaxWidth
        assertFalse(ButtonGroupLab.indicatorThrows(groupMinWidth = 0, indicatorMaxWidth = max, rule = V1_5_0)) // 바깥 Box 가 최대 폭만
        assertFalse(ButtonGroupLab.indicatorThrows(323, null, V1_5_0)) // 넘침 없음
        assertFalse(ButtonGroupLab.indicatorThrows(300, 300, V1_5_0)) // 보이는 칸 0 이면 표시기 = 그룹 폭
    }

    @Test
    fun `1점6점0 표시기 제약 — minWidth 0 이라 같은 고정 폭 그룹도 던지지 않는다`() {
        val max = ButtonGroupLab.overflow(intArrayOf(100, 100, 100), 12, 323, 48).indicatorMaxWidth
        assertFalse(ButtonGroupLab.indicatorThrows(groupMinWidth = 323, indicatorMaxWidth = max, rule = V1_6_0))
        // 카드 1 C 그룹 실측 모양(200dp = 525px 그룹 · 표시기 최대 299px) — 1.5.0 은 던지고 1.6.0 은 아니다
        assertTrue(ButtonGroupLab.indicatorThrows(525, 299, V1_5_0))
        assertFalse(ButtonGroupLab.indicatorThrows(525, 299, V1_6_0))
    }

    @Test
    fun `가운데 칸 — 양쪽에서 각각 min(비율 × 폭 나누기 2, 이웃 한계)`() {
        // 0.15 × 210 / 2 = 15.75 → 16
        assertArrayEquals(intArrayOf(194, 242, 194), ButtonGroupLab.pressedWidths(three, 3, 1, 1f, 0.15f, limits(63f)))
        // 0.5 → 52.5 → 53(반올림 올림)
        assertArrayEquals(intArrayOf(157, 316, 157), ButtonGroupLab.pressedWidths(three, 3, 1, 1f, 0.5f, limits(63f)))
        // 1 → 105 지만 한계 63 → 336(160%) — 문서의 200% 가 아님
        assertArrayEquals(intArrayOf(147, 336, 147), ButtonGroupLab.pressedWidths(three, 3, 1, 1f, 1f, limits(63f)))
        // 한계 200dp(525px) 면 105 → 420(200%)
        assertArrayEquals(intArrayOf(105, 420, 105), ButtonGroupLab.pressedWidths(three, 3, 1, 1f, 1f, limits(525f)))
        // 비율 0 · 누름 0 은 그대로
        assertArrayEquals(three, ButtonGroupLab.pressedWidths(three, 3, 1, 1f, 0f, limits(63f)))
        assertArrayEquals(three, ButtonGroupLab.pressedWidths(three, 3, 1, 0f, 1f, limits(63f)))
        // 누름 진행 0.5 → 31.5 → 32
        assertArrayEquals(intArrayOf(178, 274, 178), ButtonGroupLab.pressedWidths(three, 3, 1, 0.5f, 1f, limits(63f)))
    }

    @Test
    fun `첫 칸 · 마지막 칸은 한쪽 이웃에서 min(비율 × 폭, 이웃 한계), 이웃 폭을 넘지 않는다`() {
        // 0.15 × 210 = 31.5 → 32
        assertArrayEquals(intArrayOf(242, 178, 210), ButtonGroupLab.pressedWidths(three, 3, 0, 1f, 0.15f, limits(63f)))
        assertArrayEquals(intArrayOf(210, 178, 242), ButtonGroupLab.pressedWidths(three, 3, 2, 1f, 0.15f, limits(63f)))
        // 왼쪽 이웃이 20 이면 20 만 가져온다
        assertArrayEquals(
            intArrayOf(0, 293, 147),
            ButtonGroupLab.pressedWidths(intArrayOf(20, 210, 210), 3, 1, 1f, 1f, limits(63f))
        )
    }
}
