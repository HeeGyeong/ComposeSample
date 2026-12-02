package com.example.composesample.presentation.example.component.system.ai.appfunctions

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.appfunctions.AppFunctionDeclaration
import androidx.appfunctions.AppFunctionInvalidArgumentException
import androidx.appfunctions.AppFunctionService
import androidx.appfunctions.AppFunctionServiceEntryPoint

/**
 * AppFunctions 예제(#169)의 진입점 — KSP(appfunctions-compiler)가 이 추상 클래스를 보고
 * 구체 서비스 [serviceName] 과 스키마 XML(assets/[appFunctionXmlFileName].xml), 함수 ID 상수 클래스(`…Ids`)를 만든다.
 * 매니페스트에는 생성된 SampleNoteAppFunctionService 를 BIND_APP_FUNCTION_SERVICE 권한으로 등록했다.
 *
 * isDescribedByKDoc = true 라 아래 KDoc 이 그대로 에이전트가 읽는 함수 설명이 된다(화면의 검색 결과에 보인다).
 * 플랫폼 호출은 기본으로 메인 스레드에서 시작한다 — 막히는 일은 suspend + 다른 디스패처로.
 */
@RequiresApi(Build.VERSION_CODES.BAKLAVA)
@AppFunctionServiceEntryPoint(
    serviceName = "SampleNoteAppFunctionService",
    appFunctionXmlFileName = "sample_note_app_functions",
)
abstract class BaseSampleNoteAppFunctionService : AppFunctionService() {

    /**
     * ComposeSample 예제 메모장에 메모를 하나 만든다.
     *
     * @param title 메모 제목. 비어 있으면 안 된다.
     * @param content 메모 본문. 없어도 된다.
     * @return 번호가 붙은 새 메모.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun createNote(title: String, content: String?): Note {
        NoteStore.recordCall("createNote", "title=\"$title\", content=${content?.let { "\"$it\"" }}")
        if (title.isBlank()) {
            // 에이전트가 이유를 알 수 있게 정해진 예외로 — 그 밖의 예외는 AppFunctionAppUnknownException 으로 바뀐다
            throw AppFunctionInvalidArgumentException("title 이 비어 있다")
        }
        return NoteStore.add(title.trim(), content)
    }

    /**
     * 최근 메모를 새것부터 돌려준다.
     *
     * @param limit 돌려줄 최대 개수. 생략하면 3.
     * @return 최근 메모 목록.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    fun listNotes(limit: Int = AppFunctionsLab.DEFAULT_LIST_LIMIT): List<Note> {
        // 에이전트가 limit 을 생략하면 Kotlin 기본값(3)이 아니라 0 이 도착한다 — 그래서 본문에서 다시 정한다
        NoteStore.recordCall("listNotes", "limit=$limit")
        return NoteStore.recent(AppFunctionsLab.effectiveLimit(limit))
    }

    /**
     * 메모를 모두 지운다. 기본으로 꺼져 있고, 앱이 실행 중에 켠다.
     *
     * @return 지운 메모 수.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true, isEnabled = false)
    fun deleteAllNotes(): Int {
        NoteStore.recordCall("deleteAllNotes", "")
        return NoteStore.clear()
    }

    /**
     * 진단용 — 늘 예상하지 못한 오류로 실패한다. 정해진 AppFunctionException 이 아닌 예외가 호출자에게 어떻게 가는지 보인다.
     *
     * @return 돌아오지 않는다.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    fun failUnexpectedly(): String {
        NoteStore.recordCall("failUnexpectedly", "")
        throw IllegalStateException("저장 공간이 가득 찼다(시연용 가짜 오류)")
    }
}
