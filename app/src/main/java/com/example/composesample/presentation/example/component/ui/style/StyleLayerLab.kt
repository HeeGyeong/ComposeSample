package com.example.composesample.presentation.example.component.ui.style

/**
 * Foundation Style API 속성 우선순위 거울 — 같은 속성을 여러 곳에서 넣었을 때 무엇이 최종값인가(3번 카드 · StyleLayerLabTest).
 *
 * - [Rule.DECLARATION_ORDER]: 1.12 ~ 1.14.0-alpha02 의 `Modifier.styleable` 경로(ResolvedStyle). 상태 블록은 조건이 맞으면
 *   그 자리에서 실행될 뿐이라(`if (active) block()`) 마지막에 선언한 쓰기가 이긴다.
 * - [Rule.LAYER_THEN_ORDER]: 1.14.0-alpha03 에 남은 유일한 경로(StyleResolver → StylePropertyCollector). 상태 블록은 레이어를
 *   하나 올리고(`styleLayer`), 쓰기는 그 속성에 지금까지 기록된 가장 높은 레이어 이상일 때만 반영된다
 *   (`if (layer >= effectiveLayer)`) → 가장 높은 레이어 안에서 마지막 쓰기가 이긴다.
 *
 * 두 규칙 모두 foundation 소스(1.14.0-alpha02 ResolvedStyle.kt · 1.14.0-alpha03 StylePropertyCollector.kt)를 그대로 옮겼다.
 */
object StyleLayerLab {

    enum class Rule { DECLARATION_ORDER, LAYER_THEN_ORDER }

    /** 3번 카드 배경색 후보. 화면 색은 UI 파일이 붙인다. */
    enum class Fill(val label: String) { GRAY("회색"), ORANGE("주황"), BLUE("파랑") }

    /** 속성 쓰기 하나 — 몇 번째 레이어에서 무슨 값을 넣었는가. 목록은 선언(실행) 순서다. */
    data class Write(val layer: Int, val value: Fill)

    fun winner(writes: List<Write>, rule: Rule): Fill? = when (rule) {
        Rule.DECLARATION_ORDER -> writes.lastOrNull()?.value
        Rule.LAYER_THEN_ORDER -> {
            var best: Write? = null
            for (write in writes) {
                if (best == null || write.layer >= best.layer) best = write
            }
            best?.value
        }
    }

    /**
     * 3번 카드 스타일이 background 에 쓰는 순서. 켜진 상태 블록만 쓰기가 생기고(레이어 1), 기본 배경은 레이어 0 이다.
     * [checkedDeclaredLast] 는 selected → checked 순서, [baseDeclaredLast] 는 기본 배경을 상태 블록 뒤에 둔 경우다.
     */
    fun priorityCardWrites(
        isChecked: Boolean,
        isSelected: Boolean,
        checkedDeclaredLast: Boolean,
        baseDeclaredLast: Boolean
    ): List<Write> = buildList {
        if (!baseDeclaredLast) add(Write(0, Fill.GRAY))
        val stateOrder = if (checkedDeclaredLast) {
            listOf(isSelected to Fill.ORANGE, isChecked to Fill.BLUE)
        } else {
            listOf(isChecked to Fill.BLUE, isSelected to Fill.ORANGE)
        }
        for ((active, fill) in stateOrder) {
            if (active) add(Write(1, fill))
        }
        if (baseDeclaredLast) add(Write(0, Fill.GRAY))
    }
}
