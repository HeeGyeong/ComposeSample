package com.example.composesample.presentation.example.component.system.ai.appfunctions

import android.app.Application
import android.os.Build
import android.os.SystemClock
import android.os.UserManager
import androidx.annotation.RequiresApi
import androidx.appfunctions.AppFunctionData
import androidx.appfunctions.AppFunctionManager
import androidx.appfunctions.AppFunctionSearchSpec
import androidx.appfunctions.ExecuteAppFunctionRequest
import androidx.appfunctions.ExecuteAppFunctionResponse
import androidx.appfunctions.metadata.AppFunctionMetadata
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** 검색으로 찾은 함수 한 줄 — 화면에 그대로 */
data class FunctionRow(
    val id: String,
    val description: String,
    val parameters: String,
    /** getAppFunctionStates 의 isEnabled — 못 읽으면 null */
    val enabledNow: Boolean?,
)

/** 실행 한 번의 결과 — [path] 는 "SDK"(Jetpack AppFunctionManager) 또는 "플랫폼"(android.app.appfunctions) */
data class ExecutionLog(val path: String, val call: String, val outcome: String, val elapsedMs: Long, val success: Boolean)

/**
 * AppFunctions 예제(#169) — 같은 앱이 자기 함수를 검색 · 실행한다(자기 패키지는 권한 없이).
 * - SDK 경로: Jetpack 1.0.0 AppFunctionManager — AppSearch 의 v2 메타데이터가 있어야 검색 · 실행된다.
 * - 플랫폼 경로: android.app.appfunctions(API 36) — 함수 ID 만으로 실행. v2 색인이 없는 기기에서도 생성 서비스가 돈다.
 * 매니저는 API 36(또는 34·35 + 확장 라이브러리)에서만 있다 — 그 밖에는 null 이고 화면은 조건만 보인다.
 */
class AppFunctionsViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application
    private val packageName: String = application.packageName
    private val manager: AppFunctionManager? = AppFunctionManager.getInstance(application)

    val supportPath: String = AppFunctionsLab.supportPath(
        sdkInt = Build.VERSION.SDK_INT,
        // isProfile 은 공개 API 로 API 33+ — 그 아래는 getInstance 가 어차피 null(API 34 미만)이라 false 로 둔다
        isProfile = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            application.getSystemService(UserManager::class.java)?.isProfile == true,
        // 확장 라이브러리 유무는 리플렉션(PrivateApi) 대신 결과로 — API 34·35 에서 인스턴스가 나왔으면 확장 경로다
        hasExtension = manager != null,
    )
    val supported: Boolean = manager != null
    val platformAvailable: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA

    private val _functions = MutableStateFlow<List<FunctionRow>>(emptyList())
    val functions: StateFlow<List<FunctionRow>> = _functions.asStateFlow()

    private val _searchInfo = MutableStateFlow<String?>(null)
    val searchInfo: StateFlow<String?> = _searchInfo.asStateFlow()

    private val _logs = MutableStateFlow<List<ExecutionLog>>(emptyList())
    val logs: StateFlow<List<ExecutionLog>> = _logs.asStateFlow()

    private val _deleteState = MutableStateFlow<String?>(null)
    val deleteState: StateFlow<String?> = _deleteState.asStateFlow()

    /** 마지막 검색 결과 — SDK 경로 실행 때 매개변수 메타데이터로 AppFunctionData 를 만든다 */
    private var metadata: Map<String, AppFunctionMetadata> = emptyMap()

    val notes = NoteStore.notes
    val calls = NoteStore.calls

    // ==================== SDK(Jetpack) 경로 ====================

    fun search() {
        val manager = manager ?: return
        viewModelScope.launch {
            val started = SystemClock.elapsedRealtime()
            runCatching {
                val found = manager.searchAppFunctions(AppFunctionSearchSpec(packageNames = setOf(packageName)))
                val states = manager.getAppFunctionStates(found.map { it.name })
                    .associateBy { it.functionName.functionIdentifier }
                metadata = found.associateBy { AppFunctionsLab.shortName(it.id) }
                found.sortedBy { it.id }.map { meta ->
                    FunctionRow(
                        id = meta.id,
                        description = meta.description,
                        parameters = meta.parameters.joinToString(", ") { p ->
                            p.name + if (p.isRequired) "" else "?(생략 가능)"
                        }.ifEmpty { "없음" },
                        enabledNow = states[meta.id]?.isEnabled,
                    )
                }
            }.onSuccess { rows ->
                _functions.value = rows
                _searchInfo.value = "${rows.size}개 · ${SystemClock.elapsedRealtime() - started}ms"
            }.onFailure { e ->
                _functions.value = emptyList()
                _searchInfo.value = "검색 실패 — ${e.javaClass.simpleName}: ${e.message}"
            }
        }
    }

    /** SDK 경로 createNote — 검색으로 받은 매개변수 메타데이터가 있어야 AppFunctionData 를 만든다 */
    fun sdkCreateNote(title: String, content: String?) {
        if (manager == null) return
        val meta = metadata["createNote"]
        if (meta == null) {
            appendLog(ExecutionLog(SDK, "createNote(\"$title\")", "검색 결과에 createNote 가 없어 매개변수를 만들 수 없다", 0, false))
            return
        }
        // manager 가 있으면 API 34+ 지만 lint 는 그 관계를 모른다 — AppFunctionData(API 33+)는 직접 비교 안에서
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            sdkExecute("createNote(\"$title\")", meta.id, SdkData.createNoteParameters(meta, title, content), returnsNote = true)
        }
    }

    /** SDK 경로로 매개변수 없는 함수를 ID 로 바로 — 메타데이터 조회가 실패하면 '함수 없음'이 돌아온다 */
    fun sdkExecuteNoArgs(functionName: String) {
        // 함수 ID 상수가 API 36 으로 표시돼 있다(생성 서비스) — 이 경로를 보이는 것도 API 36 기기다
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
            sdkExecute("$functionName()", PlatformAppFunctionsApi36.functionId(functionName), AppFunctionData.EMPTY, returnsNote = false)
        }
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun sdkExecute(label: String, functionId: String, parameters: AppFunctionData, returnsNote: Boolean) {
        val manager = manager ?: return
        viewModelScope.launch {
            val started = SystemClock.elapsedRealtime()
            val response = manager.executeAppFunction(
                ExecuteAppFunctionRequest(targetPackageName = packageName, functionIdentifier = functionId, functionParameters = parameters)
            )
            val elapsed = SystemClock.elapsedRealtime() - started
            appendLog(
                when (response) {
                    is ExecuteAppFunctionResponse.Success -> ExecutionLog(SDK, label, SdkData.describe(response.returnValue, returnsNote), elapsed, true)
                    is ExecuteAppFunctionResponse.Error ->
                        ExecutionLog(SDK, label, "${response.error.javaClass.simpleName}: ${response.error.errorMessage}", elapsed, false)
                }
            )
        }
    }

    // ==================== 플랫폼(API 36) 경로 ====================

    fun platformCreateNote(title: String, content: String?) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
            val parameters = buildMap<String, Any> {
                put("title", title)
                if (content != null) put("content", content)
            }
            platform("createNote(\"$title\")") {
                PlatformAppFunctionsApi36.execute(app, PlatformAppFunctionsApi36.functionId("createNote"), parameters)
            }
        }
    }

    /** limit 을 넣지 않고 부른다 — 함수 쪽에는 Kotlin 기본값 3 이 아니라 0 이 도착하는지 */
    fun platformListOmittingLimit() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
            platform("listNotes() — limit 생략") {
                PlatformAppFunctionsApi36.execute(app, PlatformAppFunctionsApi36.functionId("listNotes"), emptyMap(), returnsList = true)
            }
        }
    }

    fun platformListWithLimit(limit: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
            platform("listNotes(limit = $limit)") {
                PlatformAppFunctionsApi36.execute(
                    app, PlatformAppFunctionsApi36.functionId("listNotes"), mapOf("limit" to limit), returnsList = true
                )
            }
        }
    }

    fun platformNoArgs(functionName: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
            platform("$functionName()") {
                PlatformAppFunctionsApi36.execute(app, PlatformAppFunctionsApi36.functionId(functionName), emptyMap())
            }
        }
    }

    fun platformSetDeleteEnabled(state: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
            viewModelScope.launch {
                val result = PlatformAppFunctionsApi36.setEnabled(app, PlatformAppFunctionsApi36.functionId("deleteAllNotes"), state)
                appendLog(ExecutionLog(PLATFORM, "setAppFunctionEnabled(deleteAllNotes, ${stateName(state)})", result, 0, result == "완료"))
                refreshDeleteState()
            }
        }
    }

    fun refreshDeleteState() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
            viewModelScope.launch {
                _deleteState.value = PlatformAppFunctionsApi36.isEnabled(app, PlatformAppFunctionsApi36.functionId("deleteAllNotes"))
            }
        }
    }

    private fun platform(label: String, block: suspend () -> PlatformOutcome) {
        viewModelScope.launch {
            val started = SystemClock.elapsedRealtime()
            val outcome = block()
            appendLog(ExecutionLog(PLATFORM, label, outcome.text, SystemClock.elapsedRealtime() - started, outcome.success))
        }
    }

    fun resetNotes() {
        NoteStore.reset()
        _logs.value = emptyList()
    }

    private fun appendLog(log: ExecutionLog) {
        _logs.update { (it + log).takeLast(MAX_LOGS) }
    }

    private fun stateName(state: Int) = when (state) {
        AppFunctionManager.APP_FUNCTION_STATE_ENABLED -> "ENABLED"
        AppFunctionManager.APP_FUNCTION_STATE_DISABLED -> "DISABLED"
        else -> "DEFAULT"
    }

    private companion object {
        const val SDK = "SDK"
        const val PLATFORM = "플랫폼"
        const val MAX_LOGS = 14
    }
}

/** SDK 경로의 AppFunctionData(API 33+) 다루기 — 매니저가 있는 기기(API 34+)에서만 불린다 */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private object SdkData {
    fun createNoteParameters(meta: AppFunctionMetadata, title: String, content: String?): AppFunctionData =
        AppFunctionData.Builder(meta.parameters, meta.components)
            .setString("title", title)
            .apply { if (content != null) setString("content", content) }
            .build()

    /** 돌아온 AppFunctionData 를 반환 타입대로 풀어 한 줄로(getIntOrNull 은 라이브러리 전용이라 getInt(기본값)) */
    fun describe(data: AppFunctionData, returnsNote: Boolean): String {
        val key = ExecuteAppFunctionResponse.Success.PROPERTY_RETURN_VALUE
        return runCatching {
            if (returnsNote) {
                data.getAppFunctionData(key)?.deserialize(Note::class.java)?.let(AppFunctionsLab::noteLine) ?: "null"
            } else {
                data.getString(key) ?: data.getInt(key, Int.MIN_VALUE).takeIf { it != Int.MIN_VALUE }?.toString() ?: "반환값 없음"
            }
        }.getOrElse { e -> "결과 해석 실패 — ${e.javaClass.simpleName}: ${e.message}" }
    }
}
