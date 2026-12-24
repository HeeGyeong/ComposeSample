package com.example.composesample.presentation.example.component.ui.button

import kotlin.math.min
import kotlin.math.roundToInt

/**
 * material3 `ButtonGroup` 측정 규칙(ButtonGroupMeasurePolicy)의 거울 — 순수 Kotlin.
 * 화면의 '예측' 줄과 단위 테스트가 같이 쓴다. 폭은 모두 px. 넘침 · 누름 확장은 1.5.0 ~ 1.6.0-alpha03 소스가 같다.
 *
 * - 넘침: 칸 폭 합 + 간격이 그룹 최대 폭 안이면 전부 보이고, 아니면 넘침 표시기 폭을 먼저 빼고
 *   **앞에서부터 들어가는 데까지** 놓는다. 들어가지 않는 칸을 만나면 멈추므로 뒤의 작은 칸도 메뉴로 간다.
 * - 표시기 제약만 버전마다 다르다([IndicatorRule]). 1.5.0 은 표시기를 `constraints.copy(maxWidth = 남은 폭 + 표시기 폭)` 으로
 *   재며 minWidth 를 그대로 두므로, 그룹 폭이 고정(fillMaxWidth · width)이면 max < min 이 되어 `Constraints.copy` 의
 *   requirePrecondition 이 IllegalArgumentException 을 던진다. 1.6.0-alpha01 부터는 `minWidth = 0` ·
 *   `maxWidth = (남은 폭 + 표시기 폭).coerceAtLeast(0)` 이라 던지지 않는다(이 앱은 1.6.0-alpha03 — 카드 1 의 C 그룹, #200 · DEP-CURRENCY-61).
 * - 누름 확장: 가운데 칸은 양쪽 이웃에서 각각 min(비율 × 폭 / 2, 왼쪽 이웃 한계, 오른쪽 이웃 한계)만큼,
 *   첫 칸 · 마지막 보이는 칸은 한쪽 이웃에서 min(비율 × 폭, 이웃 한계)만큼 가져온다(이웃 폭을 넘지 않게).
 *   한계 = 이웃 칸의 compressionLimit — clickableItem · toggleableItem 은 버튼 끝 여백(ContentPadding 24dp).
 *   그래서 문서의 '1f 면 200%' 는 이웃 한계가 넉넉할 때만 맞다.
 */
internal object ButtonGroupLab {

    /** 넘침 계산 결과 — visible: 보이는 칸 수 · indicatorMaxWidth: 넘침 표시기에 주는 최대 폭(넘침 없으면 null) */
    data class Overflow(val visible: Int, val indicatorMaxWidth: Int?)

    fun overflow(widths: IntArray, spacing: Int, maxWidth: Int, indicatorWidth: Int): Overflow {
        val desired = widths.sum() + spacing * (widths.size - 1)
        if (desired <= maxWidth) return Overflow(widths.size, null)
        var remaining = maxWidth - indicatorWidth
        var last = 0
        while (last < widths.size && widths[last] <= remaining) {
            remaining -= widths[last++] + spacing
        }
        return Overflow(last, remaining + indicatorWidth)
    }

    /** 넘침 표시기 제약 규칙 — V1_5_0: minWidth 를 그대로 둠 · V1_6_0: minWidth 0(1.6.0-alpha01 에서 고침) */
    enum class IndicatorRule { V1_5_0, V1_6_0 }

    /**
     * 넘침 표시기 측정이 예외를 던지는가. indicatorMaxWidth = 표시기에 주는 최대 폭(넘침 없으면 null).
     * 1.5.0 은 그룹 최소 폭(고정 폭이면 = 그룹 폭)이 그보다 크면 던지고, 1.6.0 은 minWidth 를 0 으로 바꿔 던지지 않는다.
     */
    fun indicatorThrows(groupMinWidth: Int, indicatorMaxWidth: Int?, rule: IndicatorRule): Boolean {
        val indicatorMax = indicatorMaxWidth ?: return false
        return when (rule) {
            IndicatorRule.V1_5_0 -> indicatorMax < groupMinWidth
            IndicatorRule.V1_6_0 -> false
        }
    }

    /**
     * 한 칸(pressed)을 progress(0~1)만큼 눌렀을 때의 칸 폭. limits[i] = i 번째 칸의 compressionLimit(px).
     * 소스와 같은 분기 — 1 until visible - 1 은 가운데, 0 은 첫 칸, 나머지는 마지막 보이는 칸.
     */
    fun pressedWidths(
        widths: IntArray,
        visible: Int,
        pressed: Int,
        progress: Float,
        ratio: Float,
        limits: FloatArray
    ): IntArray {
        val out = widths.copyOf()
        if (widths.size <= 1 || pressed !in 0 until visible || progress == 0f) return out
        val growth: Int
        if (pressed in 1 until visible - 1) {
            val target = (progress * minOf(ratio * out[pressed] / 2f, limits[pressed - 1], limits[pressed + 1])).roundToInt()
            val left = min(target, out[pressed - 1])
            val right = min(target, out[pressed + 1])
            out[pressed - 1] -= left
            out[pressed + 1] -= right
            growth = left + right
        } else if (pressed == 0) {
            val target = (progress * min(ratio * out[0], limits[1])).roundToInt()
            val right = min(target, out[1])
            out[1] -= right
            growth = right
        } else {
            val target = (progress * min(ratio * out[pressed], limits[pressed - 1])).roundToInt()
            val left = min(target, out[pressed - 1])
            out[pressed - 1] -= left
            growth = left
        }
        out[pressed] += growth
        return out
    }
}
