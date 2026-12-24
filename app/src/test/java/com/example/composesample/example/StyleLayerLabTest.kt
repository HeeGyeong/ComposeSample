package com.example.composesample.example

import com.example.composesample.presentation.example.component.ui.style.StyleLayerLab
import com.example.composesample.presentation.example.component.ui.style.StyleLayerLab.Fill.BLUE
import com.example.composesample.presentation.example.component.ui.style.StyleLayerLab.Fill.GRAY
import com.example.composesample.presentation.example.component.ui.style.StyleLayerLab.Fill.ORANGE
import com.example.composesample.presentation.example.component.ui.style.StyleLayerLab.Rule.DECLARATION_ORDER
import com.example.composesample.presentation.example.component.ui.style.StyleLayerLab.Rule.LAYER_THEN_ORDER
import com.example.composesample.presentation.example.component.ui.style.StyleLayerLab.Write
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Foundation Style API 우선순위 거울 검증 — styleable 시절(선언 순서) vs 1.14.0-alpha03 StyleResolver(레이어 → 선언 순서).
 * given : 3번 카드의 background 쓰기 순서(기본 배경 레이어 0, 켜진 상태 블록 레이어 1)
 * when : 상태 · 선언 순서를 바꿔 최종값을 구한다
 * then : 상태 블록끼리는 두 규칙 모두 마지막 선언이 이기고, 기본 배경을 뒤에 두면 레이어 규칙에서만 상태 값이 살아남는다
 */
class StyleLayerLabTest {

    private fun both(writes: List<Write>) =
        StyleLayerLab.winner(writes, DECLARATION_ORDER) to StyleLayerLab.winner(writes, LAYER_THEN_ORDER)

    @Test
    fun `두 상태가 모두 켜지면 같은 레이어끼리라 두 규칙 모두 나중에 선언한 쪽이 이긴다`() {
        val checkedLast = StyleLayerLab.priorityCardWrites(
            isChecked = true, isSelected = true, checkedDeclaredLast = true, baseDeclaredLast = false
        )
        assertEquals(BLUE to BLUE, both(checkedLast))
        val selectedLast = StyleLayerLab.priorityCardWrites(
            isChecked = true, isSelected = true, checkedDeclaredLast = false, baseDeclaredLast = false
        )
        assertEquals(ORANGE to ORANGE, both(selectedLast))
    }

    @Test
    fun `기본 배경을 상태 블록 뒤에 두면 선언 순서 규칙은 회색, 레이어 규칙은 상태 색`() {
        val writes = StyleLayerLab.priorityCardWrites(
            isChecked = true, isSelected = false, checkedDeclaredLast = true, baseDeclaredLast = true
        )
        assertEquals(listOf(Write(1, BLUE), Write(0, GRAY)), writes)
        assertEquals(GRAY to BLUE, both(writes))
    }

    @Test
    fun `켜진 상태가 없으면 어느 위치에 선언하든 기본 배경`() {
        for (baseLast in listOf(false, true)) {
            val writes = StyleLayerLab.priorityCardWrites(
                isChecked = false, isSelected = false, checkedDeclaredLast = true, baseDeclaredLast = baseLast
            )
            assertEquals(GRAY to GRAY, both(writes))
        }
    }

    @Test
    fun `중첩 상태 블록(레이어 2)은 뒤에 선언한 레이어 1 을 이긴다, 쓰기가 없으면 null`() {
        val nested = listOf(Write(0, GRAY), Write(2, ORANGE), Write(1, BLUE))
        assertEquals(BLUE to ORANGE, both(nested))
        assertNull(StyleLayerLab.winner(emptyList(), LAYER_THEN_ORDER))
        assertNull(StyleLayerLab.winner(emptyList(), DECLARATION_ORDER))
    }
}
