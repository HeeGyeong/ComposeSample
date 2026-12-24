package com.example.composesample.example

import com.example.composesample.presentation.example.component.ui.text.GlyphTurn
import com.example.composesample.presentation.example.component.ui.text.RebuildCase
import com.example.composesample.presentation.example.component.ui.text.RebuildCount
import com.example.composesample.presentation.example.component.ui.text.RelayoutProbe
import com.example.composesample.presentation.example.component.ui.text.TcyFit
import com.example.composesample.presentation.example.component.ui.text.TurnRun
import com.example.composesample.presentation.example.component.ui.text.VT_ORIENTATION_SAMPLE
import com.example.composesample.presentation.example.component.ui.text.VT_PARAGRAPH
import com.example.composesample.presentation.example.component.ui.text.WidthCase
import com.example.composesample.presentation.example.component.ui.text.columnHeightOf
import com.example.composesample.presentation.example.component.ui.text.columnsFromWidth
import com.example.composesample.presentation.example.component.ui.text.countTurnDiff
import com.example.composesample.presentation.example.component.ui.text.expectedRebuild
import com.example.composesample.presentation.example.component.ui.text.expectedWidthEm
import com.example.composesample.presentation.example.component.ui.text.pxMatches
import com.example.composesample.presentation.example.component.ui.text.splitTurnRuns
import com.example.composesample.presentation.example.component.ui.text.tcyFit
import com.example.composesample.presentation.example.component.ui.text.turnBelowQ
import com.example.composesample.presentation.example.component.ui.text.uprightHeightBelowBaklava
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** #204 세로 쓰기 — 라이브러리 1.0.0 규칙을 옮긴 순수 계산 */
class VerticalTextLabTest {

    /** 라틴 글자만 눕히는 가짜 판정 */
    private fun latinRotates(cp: Int): GlyphTurn = if (cp < 0x80) GlyphTurn.Rotate else GlyphTurn.Upright

    @Test
    fun `같은 방향 글자는 한 덩어리로 묶인다`() {
        val runs = splitTurnRuns("세로 Text 12?", ::latinRotates)
        assertEquals(
            listOf(TurnRun(0, 2, GlyphTurn.Upright), TurnRun(2, 11, GlyphTurn.Rotate)),
            runs
        )
    }

    @Test
    fun `서로게이트 쌍은 코드 포인트 하나로 판정한다`() {
        // U+1F600 은 UTF-16 두 칸 — 둘로 쪼개 판정하면 덩어리가 셋이 된다
        val text = "A\uD83D\uDE00B"
        val runs = splitTurnRuns(text) { cp -> if (cp == 0x1F600) GlyphTurn.Upright else GlyphTurn.Rotate }
        assertEquals(
            listOf(TurnRun(0, 1, GlyphTurn.Rotate), TurnRun(1, 3, GlyphTurn.Upright), TurnRun(3, 4, GlyphTurn.Rotate)),
            runs
        )
    }

    @Test
    fun `빈 글은 덩어리가 없다`() {
        assertTrue(splitTurnRuns("", ::latinRotates).isEmpty())
    }

    @Test
    fun `API 28 이하 블록 목록은 한글을 눕히고 한자 가나 CJK 기호는 세운다`() {
        assertEquals(GlyphTurn.Rotate, turnBelowQ('한'.code))
        assertEquals(GlyphTurn.Rotate, turnBelowQ('ㄱ'.code))
        assertEquals(GlyphTurn.Upright, turnBelowQ('漢'.code))
        assertEquals(GlyphTurn.Upright, turnBelowQ('あ'.code))
        assertEquals(GlyphTurn.Upright, turnBelowQ('ア'.code))
        assertEquals(GlyphTurn.Upright, turnBelowQ('、'.code))
        assertEquals(GlyphTurn.Upright, turnBelowQ('「'.code))
        assertEquals(GlyphTurn.Upright, turnBelowQ('？'.code))
        assertEquals(GlyphTurn.Rotate, turnBelowQ('A'.code))
        assertEquals(GlyphTurn.Rotate, turnBelowQ('1'.code))
    }

    @Test
    fun `판정이 갈리는 글자 수 — 문단의 한글 수와 같다`() {
        // 한글만 세우는 판정(API 29+ 의 한글 · 한자 · CJK 기호 처리를 흉내)과 블록 목록을 대조
        val unicodeLike: (Int) -> GlyphTurn = { cp ->
            if (Character.UnicodeScript.of(cp) == Character.UnicodeScript.HANGUL) GlyphTurn.Upright else turnBelowQ(cp)
        }
        val hangul = VT_PARAGRAPH.codePoints().filter { Character.UnicodeScript.of(it) == Character.UnicodeScript.HANGUL }.count().toInt()
        assertTrue(hangul > 0)
        assertEquals(hangul, countTurnDiff(VT_PARAGRAPH, unicodeLike, ::turnBelowQ))
        assertEquals(0, countTurnDiff(VT_PARAGRAPH, ::turnBelowQ, ::turnBelowQ))
    }

    @Test
    fun `API 36 미만 세운 높이는 폭이 0 이 아닌 글자 수 곱하기 1em`() {
        assertEquals(3 * 40f, uprightHeightBelowBaklava(floatArrayOf(10f, 0f, 25f, 40f), 40f), 0f)
        assertEquals(0f, uprightHeightBelowBaklava(floatArrayOf(0f, 0f), 40f), 0f)
    }

    @Test
    fun `열 높이는 방향마다 다른 잣대로 잰 덩어리의 합`() {
        val runs = listOf(TurnRun(0, 2, GlyphTurn.Upright), TurnRun(2, 5, GlyphTurn.Rotate), TurnRun(5, 6, GlyphTurn.Upright))
        val height = columnHeightOf(runs, upright = { s, e -> (e - s) * 10f }, rotated = { s, e -> (e - s) * 3f })
        assertEquals(2 * 10f + 3 * 3f + 1 * 10f, height, 0f)
    }

    @Test
    fun `가로짜기 — 1em 이하 그대로 · 1점1em 까지 열만 넓힘 · 그 위는 눌러 담음`() {
        assertEquals(TcyFit(1f, 1f, 1f), tcyFit(40f, 40f))
        assertEquals(TcyFit(1.1f, 1f, 1.1f), tcyFit(44f, 40f))
        val squeezed = tcyFit(88f, 40f)
        assertEquals(1.1f, squeezed.widthEm, 0f)
        assertEquals(0.5f, squeezed.scaleX, 1e-6f)
        assertEquals(2.2f, squeezed.textEm, 1e-6f)
    }

    @Test
    fun `장식별 기대 폭 — 루비 권점은 반 em 더하고 눕힌 라틴 권점은 그대로`() {
        assertEquals(1f, expectedWidthEm(WidthCase.Plain, null), 0f)
        assertEquals(1.5f, expectedWidthEm(WidthCase.Ruby, null), 0f)
        assertEquals(1.5f, expectedWidthEm(WidthCase.EmphasisHangul, null), 0f)
        assertEquals(1.5f, expectedWidthEm(WidthCase.EmphasisUpright, null), 0f)
        assertEquals(1f, expectedWidthEm(WidthCase.EmphasisLatin, null), 0f)
        assertEquals(1.1f, expectedWidthEm(WidthCase.Tcy2, TcyFit(1.1f, 0.9f, 1.22f)), 0f)
        assertEquals(1f, expectedWidthEm(WidthCase.Tcy4, TcyFit(1f, 1f, 0.9f)), 0f)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `가로짜기 기대 폭은 맞춤 값 없이 계산하지 않는다`() {
        expectedWidthEm(WidthCase.Tcy2, null)
    }

    @Test
    fun `다시 배치 기대표`() {
        assertEquals(RebuildCount(0, 0), expectedRebuild(RebuildCase.Remembered, 30))
        assertEquals(RebuildCount(30, 30), expectedRebuild(RebuildCase.Rebuilt, 30))
        // 새 문자열이어도 span 객체가 같으면 equals 로 같아 호출째 건너뛴다
        assertEquals(RebuildCount(0, 0), expectedRebuild(RebuildCase.CopiedSpans, 30))
        assertEquals(RebuildCount(60, 60), expectedRebuild(RebuildCase.IntrinsicQuery, 30))
    }

    @Test
    fun `모든 경우에 기대값이 있다`() {
        RebuildCase.entries.forEach { case ->
            val count = expectedRebuild(case, 7)
            assertTrue(count.builds <= count.measures)
        }
    }

    @Test
    fun `탐침은 창 안에서 span 이 불린 창만 새 배치로 센다`() {
        val probe = RelayoutProbe()
        probe.onSpanTouched() // 창 밖(그리기) — 버린다
        probe.window { }
        probe.window { probe.onSpanTouched(); probe.onSpanTouched() }
        probe.window { }
        assertEquals(RebuildCount(3, 1), probe.snapshot())
        probe.reset()
        assertEquals(RebuildCount(0, 0), probe.snapshot())
    }

    @Test
    fun `탐침 창은 예외가 나도 닫힌다`() {
        val probe = RelayoutProbe()
        val failed = runCatching { probe.window { probe.onSpanTouched(); error("측정 실패") } }
        assertTrue(failed.isFailure)
        probe.onSpanTouched() // 창이 닫혔으면 무시된다
        probe.window { }
        assertEquals(RebuildCount(2, 1), probe.snapshot())
    }

    @Test
    fun `px 대조는 올림한 기대값과 1px 안`() {
        assertTrue(pxMatches(237, 236.25f))
        assertTrue(pxMatches(236, 236.25f))
        assertFalse(pxMatches(239, 236.25f))
        assertEquals(5, columnsFromWidth(237, 47.25f))
        assertEquals(0, columnsFromWidth(100, 0f))
    }

    @Test
    fun `비교 문장은 한글 라틴 숫자 물음표를 모두 담는다`() {
        assertTrue(VT_ORIENTATION_SAMPLE.any { Character.UnicodeScript.of(it.code) == Character.UnicodeScript.HANGUL })
        assertTrue(VT_ORIENTATION_SAMPLE.any { it in 'A'..'z' })
        assertTrue(VT_ORIENTATION_SAMPLE.any { it.isDigit() })
        assertTrue('?' in VT_ORIENTATION_SAMPLE)
    }
}
