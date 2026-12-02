package com.example.composesample.presentation.example.component.system.ai.appfunctions

import android.app.appfunctions.AppFunctionException as PlatformAppFunctionException
import android.app.appfunctions.ExecuteAppFunctionRequest as PlatformExecuteAppFunctionRequest
import android.app.appfunctions.ExecuteAppFunctionResponse as PlatformExecuteAppFunctionResponse
import android.app.appsearch.GenericDocument
import android.content.Context
import android.os.Build
import android.os.CancellationSignal
import android.os.OutcomeReceiver
import androidx.annotation.RequiresApi
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * AppFunctions 예제(#169)의 플랫폼(android.app.appfunctions, API 36) 직접 경로.
 *
 * Jetpack 1.0.0 의 AppFunctionManager 는 검색 · 실행 전에 AppSearch 에서 **v2 형식** 메타데이터 문서를 읽는다. 그 문서는 새 AppSearch
 * 모듈이 v2 XML 로 색인할 때만 생긴다 — Pixel 8 API 36 에뮬(AppSearch 360527520)은 v2 를 색인하지 않고 v1 XML 만 옛 형식으로 색인해,
 * 라이브러리 검색은 0개 · 실행은 '함수 없음'이 된다(실측). 플랫폼 API 는 함수 ID 만으로 실행하고, 플랫폼은 "앱은 자기 함수를 권한 없이
 * 실행할 수 있다"(CallerValidatorImpl — 같은 패키지 허용). 실행을 받는 생성 서비스는 메타데이터를 앱 안 inventory 에서 읽으므로
 * 이 경로로는 이 에뮬에서도 실제 함수가 돈다.
 */
@RequiresApi(Build.VERSION_CODES.BAKLAVA)
internal object PlatformAppFunctionsApi36 {

    /**
     * KSP 가 생성 서비스의 companion 에 만든 함수 ID 상수(문서 예시의 `…Ids` 클래스가 아니라 서비스 companion — 1.0.0 실측).
     * 생성 서비스가 API 36 기반 클래스를 상속해 이 상수도 API 36 으로 표시된다 — 그래서 이 객체 안에서만 읽는다.
     */
    fun functionId(name: String): String = when (name) {
        "createNote" -> SampleNoteAppFunctionService.FUNCTION_ID_CREATE_NOTE
        "listNotes" -> SampleNoteAppFunctionService.FUNCTION_ID_LIST_NOTES
        "deleteAllNotes" -> SampleNoteAppFunctionService.FUNCTION_ID_DELETE_ALL_NOTES
        else -> SampleNoteAppFunctionService.FUNCTION_ID_FAIL_UNEXPECTEDLY
    }

    /** [returnsList] — 반환이 목록인 함수(listNotes). 결과 문서만으로는 한 개짜리 목록과 객체 하나를 못 가른다 */
    suspend fun execute(context: Context, functionId: String, parameters: Map<String, Any>, returnsList: Boolean = false): PlatformOutcome {
        val manager = context.getSystemService(android.app.appfunctions.AppFunctionManager::class.java)
            ?: return PlatformOutcome(false, "플랫폼 AppFunctionManager 없음")
        // 매개변수 문서 — 속성 이름이 함수 매개변수 이름이다(생성 서비스가 이름으로 꺼낸다). 생략한 키는 아예 넣지 않는다
        val document = GenericDocument.Builder<GenericDocument.Builder<*>>("", "", "").apply {
            parameters.forEach { (key, value) ->
                when (value) {
                    is String -> setPropertyString(key, value)
                    is Long -> setPropertyLong(key, value)
                    is Int -> setPropertyLong(key, value.toLong())
                    is Boolean -> setPropertyBoolean(key, value)
                }
            }
        }.build()
        val request = PlatformExecuteAppFunctionRequest.Builder(context.packageName, functionId)
            .setParameters(document)
            .build()
        return suspendCancellableCoroutine { continuation ->
            val signal = CancellationSignal()
            continuation.invokeOnCancellation { signal.cancel() }
            manager.executeAppFunction(
                request,
                context.mainExecutor,
                signal,
                object : OutcomeReceiver<PlatformExecuteAppFunctionResponse, PlatformAppFunctionException> {
                    override fun onResult(result: PlatformExecuteAppFunctionResponse) {
                        continuation.resume(PlatformOutcome(true, describeReturnValue(result.resultDocument, returnsList)))
                    }

                    override fun onError(error: PlatformAppFunctionException) {
                        continuation.resume(
                            PlatformOutcome(false, "${AppFunctionsLab.errorName(error.errorCode)}(${error.errorCode}): ${error.errorMessage}")
                        )
                    }
                },
            )
        }
    }

    suspend fun isEnabled(context: Context, functionId: String): String {
        val manager = context.getSystemService(android.app.appfunctions.AppFunctionManager::class.java) ?: return "-"
        return suspendCancellableCoroutine { continuation ->
            manager.isAppFunctionEnabled(
                functionId,
                context.mainExecutor,
                object : OutcomeReceiver<Boolean, Exception> {
                    override fun onResult(result: Boolean) = continuation.resume(if (result) "켜짐" else "꺼짐")
                    override fun onError(error: Exception) = continuation.resume("${error.javaClass.simpleName}: ${error.message}")
                },
            )
        }
    }

    suspend fun setEnabled(context: Context, functionId: String, state: Int): String {
        val manager = context.getSystemService(android.app.appfunctions.AppFunctionManager::class.java) ?: return "-"
        return suspendCancellableCoroutine { continuation ->
            manager.setAppFunctionEnabled(
                functionId,
                state,
                context.mainExecutor,
                object : OutcomeReceiver<Void, Exception> {
                    override fun onResult(result: Void?) = continuation.resume("완료")
                    override fun onError(error: Exception) = continuation.resume("${error.javaClass.simpleName}: ${error.message}")
                },
            )
        }
    }

    /** 결과 문서의 반환값 속성(androidAppfunctionsReturnValue)을 한 줄로 — 문서 · 문서 배열 · 숫자 · 문자열 */
    private fun describeReturnValue(result: GenericDocument, returnsList: Boolean): String {
        val key = PlatformExecuteAppFunctionResponse.PROPERTY_RETURN_VALUE
        result.getPropertyDocumentArray(key)?.let { docs ->
            return if (returnsList) "${docs.size}개: " + docs.joinToString(" · ") { noteText(it) } else noteText(docs[0])
        }
        if (returnsList) return "0개"
        result.getPropertyLongArray(key)?.let { return "값 ${it.joinToString()}" }
        result.getPropertyStringArray(key)?.let { return it.joinToString() }
        return "반환값 없음"
    }

    private fun noteText(doc: GenericDocument): String {
        val id = doc.getPropertyLong("id")
        val title = doc.getPropertyString("title")
        val content = doc.getPropertyString("content")
        return AppFunctionsLab.noteLine(Note(id.toInt(), title ?: "?", content))
    }
}
