package com.example.composesample.presentation.example.component.architecture.development.tracing

import android.app.Application
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.compose.runtime.mutableIntStateOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.startup.AppInitializer
import androidx.startup.Initializer
import androidx.tracing.AbstractTraceDriver
import androidx.tracing.Tracer
import com.example.composesample.presentation.example.component.architecture.development.tracing.RecompositionTracingNames as Names
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** 카드 맨 위에 보이는 현재 상태 — 매번 PackageManager · Tracer.global 을 다시 읽는다 */
data class RecompositionTracingStatus(
    val hasLibrary: Boolean,
    val prepared: Boolean,
    val recomposeState: Int?,
    val profilerState: Int?,
    val globalIsStub: Boolean,
    val categoryOn: Boolean,
    val traceFiles: Int,
    val traceBytes: Long,
)

/**
 * 리컴포지션 원인 트레이싱(runtime-tracing 1.13, #190).
 * - runtime-tracing 은 debugImplementation 이라 클래스를 이름으로만 다룬다(release 에선 없음 → 카드가 안내만 한다).
 * - 이 앱은 debug 매니페스트에서 ComposeTracingInitializer 를 App Startup 목록에서 뺐다. 넣어 두면 그 초기화기가 dependencies() 로
 *   ConnectedProfilerTracingInitializer 를 불러, #124 에서 뺀 '시작마다 빈 트레이스 파일' 이 되살아난다(실측 3회 → 3개).
 *   그래서 카드의 '준비' 가 같은 초기화를 그때 한 번 돌린다(이미 켜 둔 상태면 카드를 열 때).
 */
class RecompositionTracingViewModel(application: Application) : AndroidViewModel(application) {

    private companion object {
        /** 앱 안에서 통째로 읽는 한도 — 범주를 켜 둔 채 카드를 1분쯤 쓰면 19MB 였다(Pixel 8 API 36 에뮬 debug) */
        const val MAX_READ_BYTES = 64L * 1024 * 1024
    }

    /** 데모 상태 — A 는 HotSwan 이 해석하는 함수가, B 는 제외한 함수가 쓴다 */
    val stateA = mutableIntStateOf(0)
    val stateB = mutableIntStateOf(0)

    private var prepared = false

    private val _status = MutableStateFlow(readStatus())
    val status: StateFlow<RecompositionTracingStatus> = _status.asStateFlow()

    private val _log = MutableStateFlow<List<String>>(emptyList())
    val log: StateFlow<List<String>> = _log.asStateFlow()

    private val _result = MutableStateFlow<List<String>>(emptyList())
    val result: StateFlow<List<String>> = _result.asStateFlow()

    private val _costs = MutableStateFlow<List<String>>(emptyList())
    val costs: StateFlow<List<String>> = _costs.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    init {
        // 전에 켜 둔 상태(리시버 활성 = 저장됨)면 공식 시작 초기화가 하던 일을 지금 한다
        if (_status.value.hasLibrary && _status.value.recomposeState == 1) prepare(auto = true)
    }

    fun refresh() {
        _status.value = readStatus()
    }

    /** ComposeTracingInitializer 를 한 번 돌린다 — Composer.setTracer + 전역 Tracer(in-process 드라이버) + 켜 둔 상태면 추적 시작 */
    fun prepare(auto: Boolean = false) {
        if (!_status.value.hasLibrary) return
        val stubBefore = Tracer.global === Tracer.getStubTracer()
        val outcome = runCatching { initialize(Names.COMPOSE_TRACING_INITIALIZER) }
        prepared = outcome.isSuccess
        val stubAfter = Tracer.global === Tracer.getStubTracer()
        addLog(
            (if (auto) "카드를 열며 준비(켜 둔 상태)" else "준비") +
                outcome.fold(
                    onSuccess = { " — 전역 Tracer ${if (stubBefore) "스텁" else "설정됨"} → ${if (stubAfter) "스텁" else "설정됨"}" },
                    onFailure = { " 실패 — ${it.javaClass.simpleName}: ${it.message}" },
                )
        )
        refresh()
    }

    /** 앱이 자기 리시버에 보낸다(exported · 권한 없음 — 그래서 debug 에만). 결과 코드는 순서 방송의 마지막 결과로 받는다 */
    fun setRecompositionTracing(on: Boolean) {
        if (on && !prepared) prepare()
        val app = getApplication<Application>()
        val intent = Intent(if (on) Names.ACTION_START_RECOMPOSE else Names.ACTION_STOP_RECOMPOSE)
            .setClassName(app.packageName, Names.RECOMPOSE_RECEIVER)
        app.sendOrderedBroadcast(intent, null, ResultCollector { code ->
            addLog("${if (on) "START" else "STOP"}_RECOMPOSE_TRACING → 결과 ${Names.resultLabel(code)}")
            refresh()
        }, null, 0, null, null)
    }

    /** 전역 드라이버를 비우고(flush) 가장 최근 파일을 읽어 쓰기 → 리컴포지션 그룹 연결을 만든다 */
    fun flushAndRead() {
        if (!prepared || _busy.value) return
        _busy.value = true
        viewModelScope.launch {
            try {
                val newest = withContext(Dispatchers.IO) { flushNewestFile() }
                val lines = when {
                    newest == null -> listOf("파일이 없다 — 준비 뒤 범주가 켜져 있어야 기록이 생긴다")
                    newest.length() > MAX_READ_BYTES -> listOf(
                        "가장 최근 파일 ${newest.name} 이 ${newest.length() / (1024 * 1024)}MB 라 앱 안에서 읽지 않는다(한도 ${MAX_READ_BYTES / (1024 * 1024)}MB) — " +
                            "adb 로 꺼내 ui.perfetto.dev 에서 열거나, in-process 추적을 STOP → START 해 새 파일로 시작"
                    )
                    else -> {
                        val bytes = withContext(Dispatchers.IO) { newest.readBytes() }
                        withContext(Dispatchers.Default) { analyze(newest, bytes) }
                    }
                }
                _result.value = lines
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _result.value = listOf("읽기 실패 — ${e.javaClass.simpleName}: ${e.message}")
            } finally {
                _busy.value = false
                refresh()
            }
        }
    }

    fun recordCost(label: String, samples: List<Long>) {
        _costs.update { (it + costLine(label, samples)).takeLast(6) }
    }

    fun costLabel(): String {
        val s = _status.value
        if (!s.hasLibrary) return "runtime-tracing 없음"
        return "리컴포지션 추적 " + (if (s.recomposeState == 1) "켬" else "끔") + " · 범주 " + (if (s.categoryOn) "켜짐" else "꺼짐")
    }

    /** 전역 드라이버(이미 만든 것 — AppInitializer 가 같은 인스턴스를 돌려준다)를 비우고 가장 최근 파일을 고른다 */
    private fun flushNewestFile(): File? {
        @Suppress("UNCHECKED_CAST")
        val driver = AppInitializer.getInstance(getApplication())
            .initializeComponent(appClass(Names.CONNECTED_PROFILER_INITIALIZER) as Class<out Initializer<AbstractTraceDriver>>)
        driver.flush()
        return traceDir().listFiles()?.filter { it.isFile }?.maxByOrNull { it.lastModified() }
    }

    private fun analyze(file: File, bytes: ByteArray): List<String> {
        val started = System.nanoTime()
        val trace = parseRecompositionTrace(bytes)
        val parseMs = ms(System.nanoTime() - started)
        val s = summarize(trace)
        val idA = "@${System.identityHashCode(stateA)}"
        val idB = "@${System.identityHashCode(stateB)}"
        val app = getApplication<Application>().packageName
        val causesA = recompositionCauses(trace, app) { it.endsWith(idA) }.map { it.copy(state = "A " + it.state) }
        val causesB = recompositionCauses(trace, app) { it.endsWith(idB) }.map { it.copy(state = "B " + it.state) }
        val perEvent = if (trace.events.isEmpty()) 0 else bytes.size / trace.events.size
        return listOf(
            "파일 ${file.name} · ${bytes.size}바이트 · 패킷 ${trace.packets} · 이벤트 ${trace.events.size}(평균 ${perEvent}바이트) · 앱 안 파싱 ${parseMs}ms",
            "읽기 ${s.reads} · 쓰기 ${s.writes} · 리컴포지션 그룹 ${s.groups} · 직접 무효화 ${s.directInvalidations} · 함수 구간 ${s.functionSections} · 읽기 스택 중앙값 ${s.medianReadStack}프레임",
        ) + causeLines(causesA.takeLast(2) + causesB.takeLast(2))
    }

    @Suppress("UNCHECKED_CAST")
    private fun initialize(name: String) {
        AppInitializer.getInstance(getApplication()).initializeComponent(appClass(name) as Class<out Initializer<Any>>)
    }

    private fun readStatus(): RecompositionTracingStatus {
        val app = getApplication<Application>()
        val files = traceDir().listFiles()?.filter { it.isFile }.orEmpty()
        return RecompositionTracingStatus(
            hasLibrary = runCatching { appClass(Names.COMPOSE_TRACING_INITIALIZER) }.isSuccess,
            prepared = prepared,
            recomposeState = componentState(app, Names.RECOMPOSE_ENABLED_RECEIVER),
            profilerState = componentState(app, Names.PROFILER_ENABLED_RECEIVER),
            globalIsStub = Tracer.global === Tracer.getStubTracer(),
            categoryOn = Tracer.global.isCategoryEnabled(Names.COMPOSE_CATEGORY),
            traceFiles = files.size,
            traceBytes = files.sumOf { it.length() },
        )
    }

    /**
     * 앱 클래스 로더로 찾는다. Class.forName(이름) 은 호출한 쪽의 로더를 쓰는데, debug(HotSwan 이 해석하는 함수)에서
     * 같은 이름이 상태 확인 줄에서는 찾아지고 준비 줄에서는 ClassNotFoundException 이었다(Pixel 8 API 36 에뮬). 로더를 정해 두면 둘 다 같다.
     */
    private fun appClass(name: String): Class<*> = getApplication<Application>().classLoader.loadClass(name)

    private fun traceDir(): File = File(getApplication<Application>().noBackupFilesDir, Names.TRACES_DIR)

    /** 이 빌드에 없는 컴포넌트면 PackageManager 가 IllegalArgumentException — 그때는 null */
    private fun componentState(context: Context, className: String): Int? = try {
        context.packageManager.getComponentEnabledSetting(ComponentName(context.packageName, className))
    } catch (e: IllegalArgumentException) {
        null
    }

    private fun addLog(line: String) {
        _log.update { (listOf(line) + it).take(8) }
    }

    /** 순서 방송의 마지막 수신자 — 이름 있는 클래스로(HotSwan 이 익명 클래스를 해석할 때의 함정을 피함) */
    private class ResultCollector(private val onResult: (Int) -> Unit) : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) = onResult(resultCode)
    }
}
