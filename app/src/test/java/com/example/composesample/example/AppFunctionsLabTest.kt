package com.example.composesample.example

import com.example.composesample.presentation.example.component.system.ai.appfunctions.AppFunctionsLab
import com.example.composesample.presentation.example.component.system.ai.appfunctions.Note
import com.example.composesample.presentation.example.component.system.ai.appfunctions.NoteStore
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

/**
 * AppFunctions 예제(#169)의 저장소 · 판정 — 서비스와 화면이 같이 쓰는 순수 로직을 JVM 에서 고정한다.
 * given : 비운 NoteStore
 * when : 메모 추가 · 최근 목록 · 전부 지우기 · 호출 기록, getInstance 분기 문구
 * then : 번호는 1 부터 이어지고, 생략된 limit(0)은 기본값 3 으로, 호출 기록은 20개까지
 */
class AppFunctionsLabTest {

    @Before
    fun setUp() = NoteStore.reset()

    @Test
    fun `메모 번호는 1 부터 이어지고 최근 것부터 돌려준다`() {
        NoteStore.add("하나", null)
        NoteStore.add("둘", "본문")
        NoteStore.add("셋", null)
        assertEquals(listOf(3, 2), NoteStore.recent(2).map(Note::id))
        assertEquals(3, NoteStore.notes.value.size)
    }

    @Test
    fun `생략돼 0 으로 도착한 limit 은 기본값 3 으로 바꾼다`() {
        assertEquals(3, AppFunctionsLab.effectiveLimit(0))
        assertEquals(3, AppFunctionsLab.effectiveLimit(-1))
        assertEquals(5, AppFunctionsLab.effectiveLimit(5))
    }

    @Test
    fun `전부 지우면 지운 수를 돌려주고 번호는 다시 1 부터`() {
        NoteStore.add("하나", null)
        NoteStore.add("둘", null)
        assertEquals(2, NoteStore.clear())
        assertEquals(1, NoteStore.add("새로", null).id)
    }

    @Test
    fun `호출 기록은 최근 20개만 남는다`() {
        repeat(25) { NoteStore.recordCall("listNotes", "limit=$it", thread = "main") }
        val calls = NoteStore.calls.value
        assertEquals(20, calls.size)
        assertEquals("limit=5", calls.first().arguments)
    }

    @Test
    fun `getInstance 분기 문구 — 라이브러리 소스와 같은 순서`() {
        assertEquals("null — API 34 미만(AppSearch 없음)", AppFunctionsLab.supportPath(33, isProfile = false, hasExtension = true))
        assertEquals("null — 프로필 사용자", AppFunctionsLab.supportPath(36, isProfile = true, hasExtension = false))
        assertEquals("플랫폼(API 36) 경로 — AppSearch 로 읽기", AppFunctionsLab.supportPath(36, isProfile = false, hasExtension = false))
        assertEquals("확장 라이브러리 경로(API 34·35)", AppFunctionsLab.supportPath(35, isProfile = false, hasExtension = true))
        assertEquals("null — API 34·35 인데 확장 라이브러리 없음", AppFunctionsLab.supportPath(34, isProfile = false, hasExtension = false))
    }

    @Test
    fun `플랫폼 오류 코드는 android-16 AppFunctionException 상수 이름으로`() {
        assertEquals("ERROR_INVALID_ARGUMENT", AppFunctionsLab.errorName(1001))
        assertEquals("ERROR_DISABLED", AppFunctionsLab.errorName(1002))
        assertEquals("ERROR_FUNCTION_NOT_FOUND", AppFunctionsLab.errorName(1003))
        assertEquals("ERROR_APP_UNKNOWN_ERROR", AppFunctionsLab.errorName(3000))
        assertEquals("ERROR_4242", AppFunctionsLab.errorName(4242))
    }

    @Test
    fun `함수 식별자에서 메서드 이름과 메모 한 줄`() {
        assertEquals("createNote", AppFunctionsLab.shortName("com.example.Base#createNote"))
        assertEquals("#2 장보기 — 우유", AppFunctionsLab.noteLine(Note(2, "장보기", "우유")))
        assertEquals("#3 메모", AppFunctionsLab.noteLine(Note(3, "메모", null)))
    }
}
