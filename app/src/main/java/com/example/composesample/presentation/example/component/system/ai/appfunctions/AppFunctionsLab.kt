package com.example.composesample.presentation.example.component.system.ai.appfunctions

import androidx.appfunctions.AppFunctionSerializable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * AppFunctions 예제(#169)의 데이터와 순수 계산 — 서비스(에이전트 · 자기 호출)와 화면이 같은 프로세스에서 이 저장소를 같이 본다.
 * 기기 없이 단위 테스트한다(AppFunctionsLabTest).
 */

/**
 * 메모 한 건.
 *
 * @property id 메모 번호(1 부터).
 * @property title 메모 제목.
 * @property content 메모 본문. 없으면 null.
 */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class Note(
    val id: Int,
    val title: String,
    val content: String?,
)

/** 함수가 불린 모습 — 어느 스레드에서, 매개변수가 어떤 값으로 도착했는지 */
data class CallTrace(val function: String, val arguments: String, val thread: String)

/** 프로세스 안 메모 저장소(예제용 — 앱을 끄면 사라진다) */
object NoteStore {
    private val _notes = MutableStateFlow<List<Note>>(emptyList())
    val notes: StateFlow<List<Note>> = _notes.asStateFlow()

    private val _calls = MutableStateFlow<List<CallTrace>>(emptyList())
    val calls: StateFlow<List<CallTrace>> = _calls.asStateFlow()

    fun add(title: String, content: String?): Note {
        var created: Note? = null
        _notes.update { current ->
            val note = Note(id = (current.maxOfOrNull { it.id } ?: 0) + 1, title = title, content = content)
            created = note
            current + note
        }
        return checkNotNull(created)
    }

    /** 최근 것부터 [limit] 개 */
    fun recent(limit: Int): List<Note> = _notes.value.sortedByDescending { it.id }.take(limit)

    fun clear(): Int {
        var removed = 0
        _notes.update { current -> removed = current.size; emptyList() }
        return removed
    }

    fun recordCall(function: String, arguments: String, thread: String = Thread.currentThread().name) {
        _calls.update { (it + CallTrace(function, arguments, thread)).takeLast(MAX_CALLS) }
    }

    /** 테스트 · 화면의 '처음으로' 용 */
    fun reset() {
        _notes.value = emptyList()
        _calls.value = emptyList()
    }

    private const val MAX_CALLS = 20
}

internal object AppFunctionsLab {
    /** 생략한 매개변수는 Kotlin 기본값이 아니라 0 · null · false 로 도착한다 — 함수 본문에서 기본값을 다시 정한다 */
    const val DEFAULT_LIST_LIMIT = 3

    fun effectiveLimit(arrived: Int): Int = if (arrived <= 0) DEFAULT_LIST_LIMIT else arrived

    /** 함수 식별자 "패키지.클래스#메서드" 에서 메서드 이름만 */
    fun shortName(functionId: String): String = functionId.substringAfterLast('#')

    /** getInstance 가 어느 경로로 갔는지(라이브러리 AppFunctionManager.getInstance 와 같은 분기) */
    fun supportPath(sdkInt: Int, isProfile: Boolean, hasExtension: Boolean): String = when {
        sdkInt < 34 -> "null — API 34 미만(AppSearch 없음)"
        isProfile -> "null — 프로필 사용자"
        sdkInt >= 37 -> "플랫폼(API 37+) 경로"
        sdkInt >= 36 -> "플랫폼(API 36) 경로 — AppSearch 로 읽기"
        hasExtension -> "확장 라이브러리 경로(API 34·35)"
        else -> "null — API 34·35 인데 확장 라이브러리 없음"
    }

    fun noteLine(note: Note): String = "#${note.id} ${note.title}" + (note.content?.let { " — $it" } ?: "")

    /**
     * 플랫폼 AppFunctionException 오류 코드 → 상수 이름(android-16.0.0_r1 AppFunctionException). 라이브러리의 fromPlatformClass 는
     * 라이브러리 그룹 전용(RestrictedApi)이라 앱이 같은 표를 직접 든다.
     */
    fun errorName(code: Int): String = when (code) {
        1000 -> "ERROR_DENIED"
        1001 -> "ERROR_INVALID_ARGUMENT"
        1002 -> "ERROR_DISABLED"
        1003 -> "ERROR_FUNCTION_NOT_FOUND"
        2000 -> "ERROR_SYSTEM_ERROR"
        2001 -> "ERROR_CANCELLED"
        2002 -> "ERROR_ENTERPRISE_POLICY_DISALLOWED"
        3000 -> "ERROR_APP_UNKNOWN_ERROR"
        else -> "ERROR_$code"
    }
}

/** 플랫폼 경로 실행 결과 — 성공이면 반환값 한 줄, 실패면 오류 이름 · 코드 · 메시지 */
data class PlatformOutcome(val success: Boolean, val text: String)
