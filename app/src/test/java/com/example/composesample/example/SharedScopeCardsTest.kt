package com.example.composesample.example

import com.example.composesample.presentation.example.component.ui.layout.animation.FlightLog
import com.example.composesample.presentation.example.component.ui.layout.animation.feedKey
import com.example.composesample.presentation.example.component.ui.layout.animation.isClipped
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 공유 전환 보강 카드(#194)의 판정 함수 검증 — 화면이 쓰는 함수를 그대로 부른다.
 * given : 목록 이름 · 요소 종류 · 글 id / 글자 측정 결과(줄 수 · 넘침) / 한 동작의 기록
 * when : key 를 짓고, 잘림을 판정하고, 기록을 모은다
 * then : 글 id 만 쓰면 두 목록의 같은 글이 같은 key(짝이 지어짐), 목록 이름을 넣으면 달라짐 ·
 *        한 줄이고 넘치지 않을 때만 잘리지 않음 · 같은 key 는 한 번만, 새 동작은 기록을 비움
 */
class SharedScopeCardsTest {

    @Test
    fun `글 id 만 쓰면 두 목록의 같은 글이 같은 key 가 된다`() {
        assertEquals(feedKey(false, "인기", "thumb", 12), feedKey(false, "최신", "thumb", 12))
        assertEquals("thumb12", feedKey(false, "인기", "thumb", 12))
    }

    @Test
    fun `목록 이름을 넣으면 두 목록의 같은 글이 다른 key 가 되고 같은 목록 안에서는 그대로다`() {
        assertNotEquals(feedKey(true, "인기", "thumb", 12), feedKey(true, "최신", "thumb", 12))
        assertEquals(feedKey(true, "인기", "title", 12), feedKey(true, "인기", "title", 12))
        assertEquals("인기/title12", feedKey(true, "인기", "title", 12))
    }

    @Test
    fun `한 줄이고 넘치지 않을 때만 잘리지 않은 것으로 본다`() {
        assertFalse(isClipped(lineCount = 1, hasVisualOverflow = false))
        assertTrue(isClipped(lineCount = 2, hasVisualOverflow = false))
        assertTrue(isClipped(lineCount = 1, hasVisualOverflow = true))
    }

    @Test
    fun `같은 key 는 한 번만 모으고 잘린 측정은 횟수를 모두 센다`() {
        val log = FlightLog()
        log.start("목록 → 상세")
        log.mark("thumb1")
        log.mark("thumb1")
        log.mark("title1")
        log.markClipped("kotlin")
        log.markClipped("kotlin")
        log.markClipped("jvm")
        assertEquals(listOf("thumb1", "title1"), log.flown.toList())
        assertEquals(listOf("kotlin", "jvm"), log.clipped.toList())
        assertEquals(3, log.clippedLayouts)
    }

    @Test
    fun `새 동작을 시작하면 이전 기록을 비운다`() {
        val log = FlightLog()
        log.start("인기 → 최신")
        log.mark("thumb12")
        log.markClipped("valhalla")
        log.start("최신 → 인기")
        assertEquals("최신 → 인기", log.action)
        assertTrue(log.flown.isEmpty())
        assertTrue(log.clipped.isEmpty())
        assertEquals(0, log.clippedLayouts)
    }
}
