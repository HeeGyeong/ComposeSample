package com.example.composesample.presentation.example.component.architecture.development.tracing

import java.io.IOException
import android.util.Log
import android.annotation.SuppressLint
import android.app.ActivityManager
import android.app.Application
import android.app.ApplicationStartInfo
import android.content.Context
import android.os.Build
import android.os.CancellationSignal
import android.os.Debug
import android.os.Handler
import android.os.Looper
import android.os.ProfilingManager
import android.os.ProfilingResult
import android.os.ProfilingTrigger
import android.os.Process
import android.os.SystemClock
import android.os.Trace
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import androidx.core.os.BufferFillPolicy
import androidx.core.os.JavaHeapDumpRequestBuilder
import androidx.core.os.StackSamplingRequestBuilder
import androidx.core.os.SystemTraceRequestBuilder
import androidx.core.os.registerForAllProfilingResults
import androidx.core.os.requestProfiling
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.tracing.trace
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.resume

enum class LegacyTraceMode(val label: String) {
    NONE("추적 없이"),
    SAMPLING("startMethodTracingSampling (1ms 샘플링)"),
    INSTRUMENT("startMethodTracing (모든 호출 기록)"),
}

/** 레거시(앱 프로세스 안) 추적 한 번 — 같은 부하를 메인 스레드에서 돌린 시간 · 추적하는 동안 늘어난 스레드 · 파일 */
data class LegacyTraceRun(
    val mode: LegacyTraceMode,
    val workloadMs: Long,
    val addedThreads: List<String>,
    val fileName: String?,
    val fileBytes: Long,
) {
    /** 버퍼가 가득 차면 그 뒤 호출은 기록되지 않는다(파일 크기가 버퍼 크기에 닿음) */
    val bufferFull: Boolean get() = fileBytes >= LEGACY_BUFFER_BYTES
}

/** ProfilingResult 를 화면용 값으로 옮긴 것 — API 35 타입을 버전 분기 밖으로 내보내지 않는다 */
data class ProfilingOutcome(
    val tag: String,
    val errorCode: Int,
    val errorMessage: String?,
    val filePath: String?,
    val fileBytes: Long,
    /** 요청부터 콜백까지(전역 수신기로 받은 것은 -1) */
    val elapsedMs: Long,
    /** 시스템 트리거로 생긴 결과면 그 종류(API 36 getTriggerType), 요청 결과 · API 35 는 0 */
    val triggerType: Int = 0,
    /** 시스템이 결과를 넘긴 때(elapsedRealtime) — 메인 스레드가 막혀 있어도 그 순간을 남기려고 수신 스레드에서 찍는다 */
    val receivedAtMs: Long = 0,
    /** ProfilingResult.getResultFilePath 그대로 — 실패 결과에도 null 이 아니라 '<filesDir>null' 이 온다(⑧ 실측). [filePath] 는 성공일 때만 */
    val rawFilePath: String? = null,
)

/** ⑥ 카드 — 이 화면이 한 일. 시각은 elapsedRealtime */
data class TriggerLogLine(val atMs: Long, val text: String)

/** ⑥ 카드 — 전역 수신기로 받은 트리거 결과 한 건 */
data class TriggerResultRun(
    val outcome: ProfilingOutcome,
    val receivedAtMs: Long,
    /** 이 결과를 부른 사건(콜드 스타트 보고 · 메인 스레드 막기 시작)의 시각과 그때 pid — 기록이 없으면 null */
    val eventAtMs: Long?,
    val eventPid: Int,
    val summary: TriggerTraceSummary?,
    val parseMs: Long,
    val parseError: String?,
    /** 파일을 읽는 중 — 받은 즉시 한 줄을 먼저 보이고 다 읽으면 바꾼다 */
    val parsing: Boolean = false,
)

/** ProfilingManager Java 힙 덤프 한 번 */
data class HeapDumpRun(
    val outcome: ProfilingOutcome,
    val gcFirst: Boolean,
    /** 덤프를 요청한 순간 레지스트리에 있던 리스너 수 — 앱이 아는 값 */
    val registryCount: Int,
    /** 요청 직전 0.3초 동안 메인 스레드의 가장 긴 간격(평소 값) */
    val idleStallMs: Long,
    /** 요청부터 결과까지 메인 스레드의 가장 긴 간격 */
    val dumpStallMs: Long,
    val summary: HeapDumpSummary?,
    val parseMs: Long,
)

/** 앱 안 Debug.dumpHprofData 한 번 — 파일은 크기만 재고 바로 지운다 */
data class HprofRun(
    val registryCount: Int,
    val durationMs: Long,
    val idleStallMs: Long,
    val dumpStallMs: Long,
    val fileBytes: Long,
    val error: String?,
)

data class StackSamplingRun(
    val outcome: ProfilingOutcome,
    val workloadMs: Long,
    val addedThreads: List<String>,
    val summary: StackSampleSummary?,
    val threadNames: Map<Int, String?>,
)

/** ⑦ 구간 화면이 열려 있는 동안 — 지금까지 남긴 틱 수 · 마지막 틱 때 앱 트레이스가 켜져 있었는지 */
data class IntervalLive(val ticks: Int, val traceEnabled: Boolean)

/**
 * ⑦ 구간 시스템 트레이스 한 번. ns 값은 elapsedRealtimeNanos — 결과 파일의 ftrace 시각과 같은 BOOTTIME 축이라 바로 뺄 수 있다.
 * 앱 트레이스가 한 번도 켜지지 않았거나 꺼지는 것을 보지 못했으면 0.
 */
data class IntervalTraceRun(
    val stop: IntervalStop,
    val buffer: IntervalBuffer,
    val outcome: ProfilingOutcome,
    val requestNs: Long,
    /** 구간 화면을 떠난 때 — '취소 없이' 모드는 결과가 먼저 오고 그 뒤에 떠난다 */
    val leaveNs: Long,
    val emitted: Int,
    /** 앱 트레이스(Trace.isEnabled)가 켜져 있던 첫 · 마지막 틱 시각, 켜진 뒤 처음 꺼져 있던 틱 시각 */
    val firstOnNs: Long,
    val lastOnNs: Long,
    val offNs: Long,
    val summary: IntervalTraceSummary?,
    val account: TickAccount?,
    val parseMs: Long,
)

/** ⑧ 지금 읽은 Java 힙 — 사용률 · 사용 MB · 최대 MB · 붙잡은 표식 수 */
data class HeapReading(val percent: Int, val usedMb: Long, val maxMb: Long, val ballast: Int)

/** ⑧ 감시 기록 한 줄. 시각은 elapsedRealtime */
data class HeapWatchLine(val atMs: Long, val text: String)

/**
 * ⑧ 감시가 요청한 덤프 한 번 — 요청한 순간의 사용률 · 붙잡은 표식 수와 덤프 안의 표식 수.
 * 결과 파일을 앱 안에서 통째로 읽으면 그 배열이 쓰레기로 남아 다음 읽기의 사용률이 뛴다 — 읽은 직후와 GC 요청 뒤를 함께 남긴다(파일이 없으면 null).
 */
data class HeapWatchDump(
    val percent: Int,
    val ballastHeld: Int,
    val outcome: ProfilingOutcome,
    val ballastInDump: Int?,
    val parseMs: Long,
    val percentAfterRead: Int?,
    val percentAfterGc: Int?,
)

/**
 * 같은 부하(큰 JSON 을 Gson 으로 메인 스레드에서 파싱)를 두 방식으로 기록한다.
 * - 레거시: Debug.startMethodTracing* — 앱 프로세스 안의 ART 추적기가 기록하고 앱이 파일을 쓴다
 * - ProfilingManager(API 35+): 시스템의 Perfetto(traced_perf)가 기록하고, 끝나면 앱 files/profiling 에 결과를 넘겨준다
 * Application 컨텍스트는 filesDir 와 ProfilingManager 시스템 서비스 조회에 쓴다.
 */
class ProfilingManagerViewModel(application: Application) : AndroidViewModel(application) {

    val apiLevel: Int = Build.VERSION.SDK_INT
    val supported: Boolean = apiLevel >= Build.VERSION_CODES.VANILLA_ICE_CREAM

    private val _running = MutableStateFlow<String?>(null)
    val running: StateFlow<String?> = _running.asStateFlow()
    private val _legacy = MutableStateFlow<List<LegacyTraceRun>>(emptyList())
    val legacy: StateFlow<List<LegacyTraceRun>> = _legacy.asStateFlow()
    private val _sampling = MutableStateFlow<StackSamplingRun?>(null)
    val sampling: StateFlow<StackSamplingRun?> = _sampling.asStateFlow()
    private val _burst = MutableStateFlow<List<ProfilingOutcome>>(emptyList())
    val burst: StateFlow<List<ProfilingOutcome>> = _burst.asStateFlow()
    private val _history = MutableStateFlow<List<ProfilingOutcome>>(emptyList())
    val history: StateFlow<List<ProfilingOutcome>> = _history.asStateFlow()
    private val _heapDump = MutableStateFlow<HeapDumpRun?>(null)
    val heapDump: StateFlow<HeapDumpRun?> = _heapDump.asStateFlow()
    private val _hprof = MutableStateFlow<HprofRun?>(null)
    val hprof: StateFlow<HprofRun?> = _hprof.asStateFlow()
    private val _registryCount = MutableStateFlow(ScreenListenerRegistry.size)
    val registryCount: StateFlow<Int> = _registryCount.asStateFlow()
    private val _resultFiles = MutableStateFlow(countResultFiles())
    val resultFiles: StateFlow<Pair<Int, Long>> = _resultFiles.asStateFlow()

    // ---- ⑥ API 36 트리거 ----
    val triggersSupported: Boolean = apiLevel >= Build.VERSION_CODES.BAKLAVA
    private val openedAtMs = SystemClock.elapsedRealtime()
    private val _triggerLog = MutableStateFlow<List<TriggerLogLine>>(emptyList())
    val triggerLog: StateFlow<List<TriggerLogLine>> = _triggerLog.asStateFlow()
    private val _triggerResults = MutableStateFlow<List<TriggerResultRun>>(emptyList())
    val triggerResults: StateFlow<List<TriggerResultRun>> = _triggerResults.asStateFlow()
    private val _startInfos = MutableStateFlow<List<StartInfoRow>>(emptyList())
    val startInfos: StateFlow<List<StartInfoRow>> = _startInfos.asStateFlow()
    private val _coldArmed = MutableStateFlow(ProfilingTriggerProbe.isArmed(application))
    val coldArmed: StateFlow<Boolean> = _coldArmed.asStateFlow()

    // ---- ⑦ 구간 시스템 트레이스 ----
    private val _intervalLive = MutableStateFlow<IntervalLive?>(null)
    val intervalLive: StateFlow<IntervalLive?> = _intervalLive.asStateFlow()
    private val _interval = MutableStateFlow<IntervalTraceRun?>(null)
    val interval: StateFlow<IntervalTraceRun?> = _interval.asStateFlow()
    private var intervalSignal: CancellationSignal? = null
    private var intervalTicker: Job? = null
    private var intervalCancelOnLeave = false
    private var intervalLeaveNs = 0L

    // ---- ⑧ 힙 임계값 감시 ----
    private val _heap = MutableStateFlow(readHeap())
    val heap: StateFlow<HeapReading> = _heap.asStateFlow()
    private val _heapWatchLog = MutableStateFlow<List<HeapWatchLine>>(emptyList())
    val heapWatchLog: StateFlow<List<HeapWatchLine>> = _heapWatchLog.asStateFlow()
    private val _heapWatchDumps = MutableStateFlow<List<HeapWatchDump>>(emptyList())
    val heapWatchDumps: StateFlow<List<HeapWatchDump>> = _heapWatchDumps.asStateFlow()
    private var heapWatchJob: Job? = null
    /** 마지막 요청 시각은 감시를 멈췄다 다시 켜도 남긴다 — 켤 때마다 지우면 쿨다운이 없는 것과 같다. 운영에서는 프로세스가 바뀌어도 남게 저장한다 */
    private var heapWatchLastRequestAtMs: Long? = null

    private val json: String by lazy { buildUsersJson(PROFILE_USERS) }
    private val legacyJson: String by lazy { buildUsersJson(LEGACY_USERS) }
    private val tickJson: String by lazy { buildUsersJson(INTERVAL_TICK_USERS) }

    init {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            // 전역 수신기 — 이 앱 프로세스로 오는 결과를 모두 받는다(요청한 것 · 트리거 · 앱이 죽어 못 받았던 것)
            viewModelScope.launch {
                ProfilingApi35.allResults(application).collect { outcome ->
                    _history.value = listOf(outcome) + _history.value
                    _resultFiles.value = countResultFiles()
                    if (outcome.triggerType != 0) onTriggerResult(outcome)
                }
            }
        }
        refreshStartInfo()
    }

    override fun onCleared() {
        // ⑧ 표식은 정적 참조라 예제를 닫아도 남는다 — 수백 MB 를 붙잡은 채 다른 예제로 가지 않게 비운다
        HeapBallastHolder.clear()
    }

    // ==================== ⑦ 앱이 정한 구간의 시스템 트레이스 ====================

    /** 구간 화면이 들어올 때 — 시스템 트레이스를 요청하고, 화면의 일(틱)을 앱 트레이스 구간으로 남기기 시작한다 */
    fun enterInterval(stop: IntervalStop, buffer: IntervalBuffer) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return
        val signal = CancellationSignal()
        intervalSignal = signal
        intervalCancelOnLeave = stop.cancelOnLeave
        intervalLeaveNs = 0L
        launchExclusive(INTERVAL_RUNNING_LABEL) { intervalTrace(stop, buffer, signal) }
    }

    /** 구간 화면을 떠날 때 — 틱을 멈추고, '떠날 때 취소' 면 CancellationSignal 로 기록을 멈춘다 */
    fun leaveInterval() {
        intervalLeaveNs = SystemClock.elapsedRealtimeNanos()
        intervalTicker?.cancel()
        if (intervalCancelOnLeave) intervalSignal?.cancel()
    }

    @RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
    private suspend fun intervalTrace(stop: IntervalStop, buffer: IntervalBuffer, signal: CancellationSignal) = coroutineScope {
        val app = getApplication<Application>()
        val work = tickJson
        val ticks = IntervalTicks()
        _intervalLive.value = IntervalLive(0, androidx.tracing.Trace.isEnabled())
        val requestNs = SystemClock.elapsedRealtimeNanos()
        // 화면의 일은 메인 스레드 밖에서 — 작은 JSON 파싱 한 번을 틱 번호가 붙은 구간으로 남긴다.
        // trace({ 이름 }) 는 앱 트레이스가 꺼져 있으면 이름도 만들지 않고 구간도 쓰지 않는다 — 그래서 틱마다 켜짐 여부를 함께 적는다
        val ticker = launch(Dispatchers.Default) {
            var n = 0
            while (isActive) {
                n++
                val at = SystemClock.elapsedRealtimeNanos()
                val on = androidx.tracing.Trace.isEnabled()
                trace({ "$INTERVAL_TICK_PREFIX$n" }) { parseUsersWithGson(work) }
                ticks.record(n, on, at)
                _intervalLive.value = IntervalLive(n, on)
                delay(INTERVAL_TICK_MS)
            }
        }
        intervalTicker = ticker
        val outcome = ProfilingApi35.requestSystemTrace(app, "cs201", stop.durationMs, buffer, signal)
        // '취소 없이' 모드는 화면을 떠나기 전에 결과가 온다 — 떠날 때(틱이 멈출 때)까지 기다려 뒤쪽 틱까지 센다
        ticker.join()
        val start = SystemClock.uptimeMillis()
        val summary = outcome.filePath?.let { path ->
            withContext(Dispatchers.Default) {
                readResultOrNull("구간 트레이스") { parseIntervalTrace(File(path).readBytes(), Process.myPid()) }
            }
        }
        _interval.value = IntervalTraceRun(
            stop = stop,
            buffer = buffer,
            outcome = outcome,
            requestNs = requestNs,
            leaveNs = intervalLeaveNs,
            emitted = ticks.emitted,
            firstOnNs = ticks.firstOnNs,
            lastOnNs = ticks.lastOnNs,
            offNs = ticks.offNs,
            summary = summary,
            account = summary?.let { accountTicks(ticks.emitted, ticks.on, it.ticks) },
            parseMs = SystemClock.uptimeMillis() - start,
        )
        _resultFiles.value = countResultFiles()
    }

    // ==================== ⑧ 힙 임계값 감시 ====================

    /** 표식 32MB 더하기 — 메인 스레드에서 32MB 를 0 으로 채우지 않게 백그라운드에서 */
    fun addBallast() {
        viewModelScope.launch(Dispatchers.Default) {
            HeapBallastHolder.add(HEAP_BALLAST_STEP)
            _heap.value = readHeap()
        }
    }

    fun clearBallast() {
        HeapBallastHolder.clear()
        _heap.value = readHeap()
    }

    fun refreshHeap() {
        _heap.value = readHeap()
    }

    fun startHeapWatch(thresholdPercent: Int, cooldownMs: Long) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return
        val policy = HeapWatchPolicy(thresholdPercent, HEAP_CONSECUTIVE, cooldownMs)
        // 감시는 메인 스레드 밖에서 — 메인에서 주기적으로 깨는 일은 HotSwan debug 에서 ANR 로 번진 선례가 있다
        heapWatchJob = launchExclusive(HEAP_WATCH_RUNNING_LABEL) { withContext(Dispatchers.Default) { heapWatch(policy) } }
    }

    fun stopHeapWatch() {
        heapWatchJob?.cancel()
    }

    @RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
    private suspend fun heapWatch(policy: HeapWatchPolicy) {
        val app = getApplication<Application>()
        var state = HeapWatchState(lastRequestAtMs = heapWatchLastRequestAtMs)
        var previous: HeapWatchAction? = null
        _heapWatchLog.value = emptyList()
        watchLog("감시 시작 — ${policy.thresholdPercent}% 이상 ${policy.consecutive}번 연속이면 요청 · 앱 쿨다운 ${durationText(policy.cooldownMs)}")
        try {
            while (true) {
                val reading = readHeap()
                _heap.value = reading
                val step = decideHeapWatch(policy, state, reading.percent, SystemClock.elapsedRealtime())
                state = step.state
                heapWatchLastRequestAtMs = state.lastRequestAtMs
                when (val action = step.action) {
                    HeapWatchAction.Below ->
                        if (previous != null && previous != HeapWatchAction.Below) watchLog("${reading.percent}% — 임계값 아래, 연속 0")
                    is HeapWatchAction.Rising -> watchLog("${reading.percent}% — 연속 ${action.streak}/${policy.consecutive}")
                    is HeapWatchAction.CoolingDown ->
                        if (previous !is HeapWatchAction.CoolingDown) {
                            watchLog("${reading.percent}% — 연속 ${policy.consecutive}번이지만 앱 쿨다운 ${durationText(action.remainingMs)} 남음 → 요청 안 함")
                        }
                    HeapWatchAction.Request -> {
                        watchLog("${reading.percent}% — 연속 ${policy.consecutive}번 → 힙 덤프 요청")
                        watchDump(app, reading)
                    }
                }
                previous = step.action
                delay(HEAP_POLL_MS)
            }
        } finally {
            watchLog("감시 멈춤")
        }
    }

    @RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
    private suspend fun watchDump(app: Application, reading: HeapReading) {
        val outcome = ProfilingApi35.requestJavaHeapDump(app, "cs201heap")
        val start = SystemClock.uptimeMillis()
        val summary = outcome.filePath?.let { path ->
            readResultOrNull("힙 감시 덤프") { parseJavaHeapDump(File(path).readBytes(), setOf(HEAP_BALLAST_CLASS)) }
        }
        val parseMs = SystemClock.uptimeMillis() - start
        // 읽은 배열(debug 덤프 100MB 남짓)은 이제 쓰레기다 — GC 전에는 감시가 그 쓰레기를 '넘은 값'으로 센다(실측 50% → 77%)
        val afterRead = summary?.let { readHeap().percent }
        val afterGc = summary?.let {
            Runtime.getRuntime().gc()
            readHeap().percent
        }
        val dump = HeapWatchDump(
            percent = reading.percent,
            ballastHeld = reading.ballast,
            outcome = outcome,
            ballastInDump = summary?.instancesOf?.get(HEAP_BALLAST_CLASS),
            parseMs = parseMs,
            percentAfterRead = afterRead,
            percentAfterGc = afterGc,
        )
        watchLog(
            "결과 ${outcome.errorCode} · ${outcome.elapsedMs}ms" +
                (dump.ballastInDump?.let { " · 덤프 안 표식 ${it}개(붙잡은 ${dump.ballastHeld}개)" } ?: " · 파일 없음") +
                (if (afterRead != null && afterGc != null) " · 읽은 직후 $afterRead% → GC 뒤 $afterGc%" else "")
        )
        _heapWatchDumps.value = (listOf(dump) + _heapWatchDumps.value).take(HEAP_WATCH_DUMPS)
        _resultFiles.value = countResultFiles()
    }

    private fun watchLog(text: String) {
        _heapWatchLog.value = (_heapWatchLog.value + HeapWatchLine(SystemClock.elapsedRealtime(), text)).takeLast(HEAP_WATCH_LOG_LINES)
    }

    private fun readHeap(): HeapReading {
        val rt = Runtime.getRuntime()
        val total = rt.totalMemory()
        val free = rt.freeMemory()
        val max = rt.maxMemory()
        return HeapReading(heapUsedPercent(total, free, max), (total - free) / MB, max / MB, HeapBallastHolder.size)
    }

    // ==================== ⑥ API 36 트리거 ====================

    fun addTriggers(cooldownHours: Int) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.BAKLAVA) return
        ProfilingApi36.addTriggers(getApplication(), cooldownHours)
        log("addProfilingTriggers — APP_FULLY_DRAWN · ANR, 쿨다운 ${cooldownHours}시간")
    }

    fun removeFullyDrawnTrigger() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.BAKLAVA) return
        ProfilingApi36.removeTrigger(getApplication(), TRIGGER_APP_FULLY_DRAWN)
        log("removeProfilingTriggersByType(APP_FULLY_DRAWN)")
    }

    fun clearTriggers() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.BAKLAVA) return
        ProfilingApi36.clearTriggers(getApplication())
        log("clearProfilingTriggers")
    }

    /** 화면이 액티비티의 reportFullyDrawn 을 부른 뒤 — [firstReport] 는 그 액티비티가 아직 보고하지 않았던 경우 */
    fun noteReportedHere(firstReport: Boolean) {
        log(
            if (firstReport) "이 화면에서 reportFullyDrawn — 이 액티비티의 첫 보고"
            else "reportFullyDrawn 다시 — 이 액티비티는 이미 보고해 시스템에 보내지 않는다"
        )
        viewModelScope.launch {
            // 시스템이 보고를 시작 기록에 붙이는 데 잠깐 걸린다
            delay(START_INFO_SETTLE_MS)
            refreshStartInfo()
        }
    }

    fun armColdStart(armed: Boolean) {
        ProfilingTriggerProbe.arm(getApplication(), armed)
        _coldArmed.value = armed
        log(if (armed) "다음 콜드 스타트에서 reportFullyDrawn 예약" else "콜드 스타트 예약 취소")
    }

    /**
     * ANR 만들기 — 버튼 클릭(메인 스레드)에서 불러 [ANR_BLOCK_MS] 동안 막는다. 그 클릭의 터치 이벤트가 5초 안에 처리되지 않아
     * 시스템이 ANR 을 선언한다. 막는 구간은 Trace 구간으로 남겨 시스템 스냅숏에 담겼는지 본다.
     */
    fun freezeMainThread() {
        val at = SystemClock.elapsedRealtime()
        ProfilingTriggerProbe.recordBlock(getApplication(), at)
        log("메인 스레드 ${ANR_BLOCK_MS / 1000}초 멈춤 시작")
        Trace.beginSection(MAIN_BLOCK_SECTION)
        try {
            Thread.sleep(ANR_BLOCK_MS)
        } finally {
            Trace.endSection()
        }
        log("멈춤 끝")
    }

    fun refreshStartInfo() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.BAKLAVA) return
        _startInfos.value = ProfilingApi36.startInfos(getApplication(), START_INFO_ROWS)
    }

    private fun onTriggerResult(outcome: ProfilingOutcome) {
        val app = getApplication<Application>()
        val receivedAt = outcome.receivedAtMs
        val event = when (outcome.triggerType) {
            TRIGGER_ANR -> ProfilingTriggerProbe.lastBlock(app)
            TRIGGER_APP_FULLY_DRAWN -> ProfilingTriggerProbe.lastColdReport(app)
            else -> null
        }
        log("결과 도착 — 트리거 ${triggerTypeLabel(outcome.triggerType)} · 오류 코드 ${outcome.errorCode}")
        val received = TriggerResultRun(
            outcome = outcome,
            receivedAtMs = receivedAt,
            eventAtMs = event?.first,
            eventPid = event?.second ?: 0,
            summary = null,
            parseMs = 0,
            parseError = null,
            parsing = outcome.filePath != null,
        )
        _triggerResults.value = listOf(received) + _triggerResults.value
        refreshStartInfo()
        val path = outcome.filePath ?: return
        viewModelScope.launch {
            val start = SystemClock.uptimeMillis()
            var summary: TriggerTraceSummary? = null
            var error: String? = null
            try {
                // 사건을 만든 프로세스(다음 실행에서 받았다면 이전 pid)의 구간만 센다
                val appPid = received.eventPid.takeIf { it > 0 } ?: Process.myPid()
                summary = withContext(Dispatchers.Default) { parseTriggerTrace(File(path).readBytes(), appPid) }
            } catch (e: java.io.IOException) {
                error = e.toString()
            } catch (e: IllegalStateException) {
                error = e.toString() // 모르는 wire type
            } catch (e: IndexOutOfBoundsException) {
                error = e.toString() // 잘린 파일
            }
            val done = received.copy(summary = summary, parseMs = SystemClock.uptimeMillis() - start, parseError = error, parsing = false)
            _triggerResults.value = _triggerResults.value.map { if (it === received) done else it }
        }
    }

    private fun log(text: String) {
        _triggerLog.value = (_triggerLog.value + TriggerLogLine(SystemClock.elapsedRealtime(), text)).takeLast(TRIGGER_LOG_LINES)
    }

    /** 이 화면을 연 때부터 — 로그 표기용 */
    fun sinceOpenedMs(atMs: Long): Long = atMs - openedAtMs

    fun runLegacy(mode: LegacyTraceMode) = launchExclusive(mode.label) {
        val app = getApplication<Application>()
        val dir = File(app.filesDir, LEGACY_DIR).apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val file = File(dir, "legacy_${mode.name.lowercase()}.trace")
        val text = legacyJson
        withContext(Dispatchers.Default) { parseUsersWithGson(text) }
        val before = currentThreadNames()
        when (mode) {
            LegacyTraceMode.NONE -> Unit
            LegacyTraceMode.SAMPLING -> Debug.startMethodTracingSampling(file.absolutePath, LEGACY_BUFFER_BYTES, 1_000)
            LegacyTraceMode.INSTRUMENT -> Debug.startMethodTracing(file.absolutePath, LEGACY_BUFFER_BYTES)
        }
        // 추적 스레드는 만들어진 뒤에 이름이 붙는다 — 바로 읽으면 프로세스 이름(e.composesample)으로 보였다(API 30 에뮬)
        delay(THREAD_NAME_SETTLE_MS)
        val during = currentThreadNames()
        val ms = try {
            backgroundWorkload(text)
        } finally {
            if (mode != LegacyTraceMode.NONE) Debug.stopMethodTracing()
        }
        val run = LegacyTraceRun(
            mode = mode,
            workloadMs = ms,
            addedThreads = addedThreads(before, during),
            fileName = if (mode == LegacyTraceMode.NONE) null else file.name,
            fileBytes = if (mode == LegacyTraceMode.NONE) 0 else file.length(),
        )
        _legacy.value = _legacy.value.filter { it.mode != mode } + run
    }

    fun requestStackSampling() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return
        launchExclusive("스택 샘플링") { stackSampling() }
    }

    /**
     * 결과 파일을 읽지 못하면(잘린 파일 · 모르는 형식) 요약 없이 null — ⑥ 카드와 같은 예외만 받는다.
     * 받지 않으면 viewModelScope 의 미처리 예외로 앱이 죽는다.
     */
    private inline fun <T> readResultOrNull(what: String, block: () -> T): T? = try {
        block()
    } catch (e: IOException) {
        Log.w("ProfilingManager", "$what 결과 파일을 읽지 못함", e); null
    } catch (e: IllegalStateException) {
        Log.w("ProfilingManager", "$what 결과 파일을 읽지 못함", e); null
    } catch (e: IndexOutOfBoundsException) {
        Log.w("ProfilingManager", "$what 결과 파일을 읽지 못함", e); null
    }

    @RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
    private suspend fun stackSampling() = coroutineScope {
        val app = getApplication<Application>()
        val warm = json
        withContext(Dispatchers.Main) { parseUsersWithGson(warm) }
        val before = currentThreadNames()
        val pending = async { ProfilingApi35.requestStackSampling(app, "cs172") }
        // 기록이 시작됐다는 신호는 없다 — 공식 가이드처럼 잠깐 기다린 뒤 부하를 올린다
        delay(START_PADDING_MS)
        val during = currentThreadNames()
        val ms = mainThreadWorkload()
        val outcome = pending.await()
        val summary = outcome.filePath?.let { path ->
            withContext(Dispatchers.Default) {
                readResultOrNull("스택 샘플") { parseStackSampleFile(File(path).readBytes(), Process.myPid()) }
            }
        }
        val names = summary?.samplesByTid?.associate { (tid, _) -> tid to threadNameOf(tid) } ?: emptyMap()
        _sampling.value = StackSamplingRun(outcome, ms, addedThreads(before, during), summary, names)
        _resultFiles.value = countResultFiles()
    }

    /** 곧바로 두 번 요청 — 두 번째가 어떤 오류 코드로 거절되는지 */
    fun requestTwice() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return
        launchExclusive("연달아 두 번") { burst() }
    }

    @RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
    private suspend fun burst() = coroutineScope {
        val app = getApplication<Application>()
        val first = async { ProfilingApi35.requestStackSampling(app, "burst1", durationMs = 2_000) }
        val second = async { ProfilingApi35.requestStackSampling(app, "burst2", durationMs = 2_000) }
        _burst.value = listOf(first.await(), second.await())
        _resultFiles.value = countResultFiles()
    }

    /** 레지스트리는 앱 전체 객체라 화면이 바뀌어도 남는다 — 화면이 열고 닫은 뒤 다시 읽는다 */
    fun refreshRegistry() {
        _registryCount.value = ScreenListenerRegistry.size
    }

    fun clearRegistry() {
        ScreenListenerRegistry.clear()
        refreshRegistry()
    }

    fun requestHeapDump(gcFirst: Boolean) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return
        launchExclusive("힙 덤프") { heapDump(gcFirst) }
    }

    @RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
    private suspend fun heapDump(gcFirst: Boolean) {
        val app = getApplication<Application>()
        // 덤프에는 아직 수거되지 않은 객체도 들어간다 — 버린 리스너를 세지 않으려면 먼저 GC 를 요청한다(보장은 아니다)
        if (gcFirst) withContext(Dispatchers.Default) { Runtime.getRuntime().gc() }
        val registry = ScreenListenerRegistry.size
        val meter = MainThreadStallMeter()
        meter.start()
        delay(STALL_IDLE_WINDOW_MS)
        val idle = meter.restart()
        val outcome = try {
            ProfilingApi35.requestJavaHeapDump(app, "cs174")
        } finally {
            meter.stop()
        }
        val start = SystemClock.uptimeMillis()
        val summary = outcome.filePath?.let { path ->
            withContext(Dispatchers.Default) {
                readResultOrNull("힙 덤프") { parseJavaHeapDump(File(path).readBytes(), setOf(LEAKED_LISTENER_CLASS)) }
            }
        }
        _heapDump.value = HeapDumpRun(
            outcome = outcome,
            gcFirst = gcFirst,
            registryCount = registry,
            idleStallMs = idle,
            dumpStallMs = meter.maxGapMs,
            summary = summary,
            parseMs = SystemClock.uptimeMillis() - start,
        )
        _resultFiles.value = countResultFiles()
    }

    /** 앱 안 hprof — 백그라운드 스레드에서 불러도 덤프하는 동안 앱의 모든 스레드가 멈춘다 */
    fun dumpHprofInApp() = launchExclusive("hprof") {
        val app = getApplication<Application>()
        val file = File(app.cacheDir, HPROF_FILE)
        val registry = ScreenListenerRegistry.size
        // 수백 MB 를 쓴다 — 남은 공간이 모자라면 시도하지 않는다. 다른 앱의 지울 수 있는 캐시까지 여유로 세는 getAllocatableBytes 는
        // 쓰지 않는다(측정 중 공간이 차자 installd 가 다른 앱 캐시를 비웠다) — 실제로 비어 있는 공간만 본다
        @SuppressLint("UsableSpace")
        val free = app.cacheDir.usableSpace
        if (free < HPROF_MIN_FREE_BYTES) {
            _hprof.value = HprofRun(registry, 0, 0, 0, 0, "남은 공간 ${free / MB}MB — ${HPROF_MIN_FREE_BYTES / MB}MB 이상일 때만 실행")
            return@launchExclusive
        }
        val meter = MainThreadStallMeter()
        meter.start()
        delay(STALL_IDLE_WINDOW_MS)
        val idle = meter.restart()
        var error: String? = null
        var duration = 0L
        try {
            duration = withContext(Dispatchers.IO) {
                val t0 = SystemClock.uptimeMillis()
                Debug.dumpHprofData(file.absolutePath)
                SystemClock.uptimeMillis() - t0
            }
            // 덤프가 끝난 뒤 밀려 있던 메인 스레드 일이 처리될 시간을 둔다
            delay(STALL_SETTLE_MS)
        } catch (e: java.io.IOException) {
            error = e.toString()
        } finally {
            meter.stop()
        }
        val bytes = file.length()
        file.delete()
        _hprof.value = HprofRun(registry, duration, idle, meter.maxGapMs, bytes, error)
    }

    fun deleteResultFiles() {
        File(getApplication<Application>().filesDir, PROFILING_DIR).listFiles()?.forEach { it.delete() }
        _resultFiles.value = countResultFiles()
    }

    /** 한 번에 하나만 — 이미 무언가 실행 중이면 null(⑧ 감시는 돌려받은 Job 으로 멈춘다) */
    private fun launchExclusive(label: String, block: suspend () -> Unit): Job? {
        if (_running.value != null) return null
        _running.value = label
        return viewModelScope.launch {
            try {
                block()
            } finally {
                _running.value = null
            }
        }
    }

    /** 레거시 카드 부하 — 추적은 프로세스 전체에 걸리므로 어느 스레드에서 돌려도 되고, 화면이 멈추지 않게 백그라운드에서 */
    private suspend fun backgroundWorkload(text: String): Long = withContext(Dispatchers.Default) {
        val start = System.nanoTime()
        repeat(LEGACY_PARSE_ROUNDS) { parseUsersWithGson(text) }
        (System.nanoTime() - start) / 1_000_000
    }

    /** 원문 사례 그대로 — withContext(Dispatchers.IO) 없이 메인 스레드에서 파싱한다(그동안 화면이 멈춘다) */
    private suspend fun mainThreadWorkload(): Long {
        val text = json
        return withContext(Dispatchers.Main) {
            val start = System.nanoTime()
            repeat(PROFILE_PARSE_ROUNDS) { parseUsersWithGson(text) }
            (System.nanoTime() - start) / 1_000_000
        }
    }

    private fun countResultFiles(): Pair<Int, Long> {
        val files = File(getApplication<Application>().filesDir, PROFILING_DIR).listFiles() ?: emptyArray()
        return files.size to files.sumOf { it.length() }
    }

    private companion object {
        const val LEGACY_DIR = "legacy_traces"
        /** ProfilingManager 가 결과를 넘겨주는 앱 디렉터리(files/profiling) */
        const val PROFILING_DIR = "profiling"
        const val START_PADDING_MS = 300L
        const val STALL_IDLE_WINDOW_MS = 300L
        const val STALL_SETTLE_MS = 100L
        const val HPROF_FILE = "cs174.hprof"
        const val MB = 1024L * 1024
        /** 기기 · 빌드에 따라 hprof 가 350~560MB 였다(API 35 에뮬 debug) */
        const val HPROF_MIN_FREE_BYTES = 2_048L * MB
        const val THREAD_NAME_SETTLE_MS = 100L
        const val START_INFO_SETTLE_MS = 500L
        const val START_INFO_ROWS = 4
        const val TRIGGER_LOG_LINES = 12
        /** 틱 한 번의 일 — 사용자 200명 JSON 파싱(구간이 너무 짧아 보이지 않는 것을 막는 정도) */
        const val INTERVAL_TICK_USERS = 200
        const val HEAP_WATCH_DUMPS = 3
        const val HEAP_WATCH_LOG_LINES = 14
    }
}

/** ⑦ 구간 화면이 남긴 틱 — 틱 코루틴(Default)에서만 쓰고, 그 코루틴이 끝난 뒤(join) 읽는다 */
private class IntervalTicks {
    var emitted = 0
        private set
    /** 앱 트레이스가 켜져 있던 틱 번호 */
    val on = ArrayList<Int>()
    var firstOnNs = 0L
        private set
    var lastOnNs = 0L
        private set
    var offNs = 0L
        private set

    fun record(n: Int, enabled: Boolean, atNs: Long) {
        emitted = n
        if (!enabled) {
            if (firstOnNs != 0L && offNs == 0L) offNs = atNs
            return
        }
        on += n
        if (firstOnNs == 0L) firstOnNs = atNs
        lastOnNs = atNs
    }
}

/** API 36 타입(ProfilingTrigger · ProfilingResult.getTriggerType · ApplicationStartInfo 조회)은 이 객체 안에서만 다룬다 */
@RequiresApi(Build.VERSION_CODES.BAKLAVA)
private object ProfilingApi36 {

    fun addTriggers(context: Context, cooldownHours: Int) {
        val triggers = listOf(ProfilingTrigger.TRIGGER_TYPE_APP_FULLY_DRAWN, ProfilingTrigger.TRIGGER_TYPE_ANR).map { type ->
            ProfilingTrigger.Builder(type).setRateLimitingPeriodHours(cooldownHours).build()
        }
        context.getSystemService(ProfilingManager::class.java)?.addProfilingTriggers(triggers)
    }

    fun removeTrigger(context: Context, type: Int) {
        context.getSystemService(ProfilingManager::class.java)?.removeProfilingTriggersByType(intArrayOf(type))
    }

    fun clearTriggers(context: Context) {
        context.getSystemService(ProfilingManager::class.java)?.clearProfilingTriggers()
    }

    fun triggerTypeOf(result: ProfilingResult): Int = result.triggerType

    /** 이 앱의 최근 프로세스 시작 기록 — 시스템이 APP_FULLY_DRAWN 트리거를 판단할 때 읽는 것과 같은 기록 */
    fun startInfos(context: Context, max: Int): List<StartInfoRow> =
        context.getSystemService(ActivityManager::class.java)
            ?.getHistoricalProcessStartReasons(max)
            ?.map { it.toRow() }
            .orEmpty()

    private fun ApplicationStartInfo.toRow(): StartInfoRow {
        val ts = startupTimestamps
        val launch = ts[ApplicationStartInfo.START_TIMESTAMP_LAUNCH]
        fun sinceLaunch(key: Int): Long? {
            val t = ts[key] ?: return null
            return if (launch == null) null else (t - launch) / 1_000_000
        }
        return StartInfoRow(
            pid = pid,
            startType = startType,
            reason = reason,
            forceStopped = wasForceStopped(),
            firstFrameMs = sinceLaunch(ApplicationStartInfo.START_TIMESTAMP_FIRST_FRAME),
            fullyDrawnMs = sinceLaunch(ApplicationStartInfo.START_TIMESTAMP_FULLY_DRAWN),
        )
    }
}

/** API 35 타입(ProfilingResult · 요청 빌더)은 이 객체 안에서만 다룬다 */
@RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
private object ProfilingApi35 {

    suspend fun requestStackSampling(
        context: Context,
        tag: String,
        durationMs: Int = STACK_SAMPLING_DURATION_MS,
    ): ProfilingOutcome = suspendCancellableCoroutine { cont ->
        val signal = CancellationSignal()
        val request = StackSamplingRequestBuilder()
            .setDurationMs(durationMs)
            .setSamplingFrequencyHz(STACK_SAMPLING_FREQUENCY_HZ)
            .setTag(tag)
            .setCancellationSignal(signal)
            .build()
        val start = System.nanoTime()
        // 콜백 실행기로 새 스레드를 만들지 않는다 — 앱 프로세스 스레드 수 비교가 흐려진다
        requestProfiling(context, request, ContextCompat.getMainExecutor(context)) { result ->
            if (cont.isActive) cont.resume(result.toOutcome((System.nanoTime() - start) / 1_000_000))
        }
        cont.invokeOnCancellation { signal.cancel() }
    }

    suspend fun requestJavaHeapDump(context: Context, tag: String): ProfilingOutcome =
        suspendCancellableCoroutine { cont ->
            val signal = CancellationSignal()
            val request = JavaHeapDumpRequestBuilder()
                .setTag(tag)
                .setCancellationSignal(signal)
                .build()
            val start = System.nanoTime()
            requestProfiling(context, request, ContextCompat.getMainExecutor(context)) { result ->
                if (cont.isActive) cont.resume(result.toOutcome((System.nanoTime() - start) / 1_000_000))
            }
            cont.invokeOnCancellation { signal.cancel() }
        }

    /**
     * ⑦ 시스템 트레이스 — [signal] 은 호출한 쪽이 쥔다(화면을 떠날 때 취소). 코루틴이 취소되면(예제를 닫으면) 여기서도 취소한다.
     * [buffer] 의 크기 · 정책이 null 이면 빌더에 넣지 않아 시스템 기본값(32MB · RING_BUFFER)을 쓴다.
     */
    suspend fun requestSystemTrace(
        context: Context,
        tag: String,
        durationMs: Int,
        buffer: IntervalBuffer,
        signal: CancellationSignal,
    ): ProfilingOutcome = suspendCancellableCoroutine { cont ->
        val builder = SystemTraceRequestBuilder()
            .setDurationMs(durationMs)
            .setTag(tag)
            .setCancellationSignal(signal)
        buffer.sizeKb?.let { builder.setBufferSizeKb(it) }
        buffer.discard?.let { builder.setBufferFillPolicy(if (it) BufferFillPolicy.DISCARD else BufferFillPolicy.RING_BUFFER) }
        val start = System.nanoTime()
        requestProfiling(context, builder.build(), ContextCompat.getMainExecutor(context)) { result ->
            if (cont.isActive) cont.resume(result.toOutcome((System.nanoTime() - start) / 1_000_000))
        }
        cont.invokeOnCancellation { signal.cancel() }
    }

    // map 은 flowOn 위쪽이라 Default 에서 돈다 — 화면(메인)이 막혀 있어도 받은 시각이 그때 찍힌다
    fun allResults(context: Context): Flow<ProfilingOutcome> =
        registerForAllProfilingResults(context).map { it.toOutcome(-1) }.flowOn(Dispatchers.Default)

    // 실패 결과의 경로는 쓰지 않는다 — Profiling 모듈의 ProfilingManager.sendResult 가 getFilesDir().getPath() + resultFile 로
    // 조립해, 파일이 없는 결과(거절 · 후처리 실패)도 '/data/user/0/<패키지>/filesnull' 을 준다(TODO b/337017299, API 36 에뮬 실측)
    private fun ProfilingResult.toOutcome(elapsedMs: Long) = ProfilingOutcome(
        tag = tag.orEmpty(),
        errorCode = errorCode,
        errorMessage = errorMessage,
        filePath = resultFilePath.takeIf { errorCode == ProfilingResult.ERROR_NONE },
        fileBytes = resultFilePath?.takeIf { errorCode == ProfilingResult.ERROR_NONE }?.let { File(it).length() } ?: 0,
        rawFilePath = resultFilePath,
        elapsedMs = elapsedMs,
        // getTriggerType 은 API 36 — API 35 에서 부르면 NoSuchMethodError(#172 실측)
        triggerType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) ProfilingApi36.triggerTypeOf(this) else 0,
        receivedAtMs = SystemClock.elapsedRealtime(),
    )
}

/**
 * 메인 스레드가 얼마나 멈췄는지 — 5ms 마다 깨어나는 심장 박동의 가장 긴 간격.
 * 메인 스레드에서만 쓰고 읽는다(뷰모델 코루틴은 Dispatchers.Main).
 */
private class MainThreadStallMeter {
    private val handler = Handler(Looper.getMainLooper())
    private var last = 0L
    private var running = false
    var maxGapMs = 0L
        private set

    private val tick = object : Runnable {
        override fun run() {
            val now = SystemClock.uptimeMillis()
            if (last != 0L) maxGapMs = maxOf(maxGapMs, now - last)
            last = now
            if (running) handler.postDelayed(this, TICK_MS)
        }
    }

    fun start() {
        running = true
        last = 0L
        maxGapMs = 0L
        handler.post(tick)
    }

    /** 지금까지의 가장 긴 간격을 돌려주고 새로 잰다 */
    fun restart(): Long {
        val gap = maxGapMs
        maxGapMs = 0L
        return gap
    }

    fun stop() {
        running = false
        handler.removeCallbacks(tick)
    }

    private companion object {
        const val TICK_MS = 5L
    }
}
