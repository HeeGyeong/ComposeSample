package com.example.composesample.presentation.example.component.architecture.development.tracing

// ==================== ⑦ 앱이 정한 구간의 시스템 트레이스 (#201) ====================

/** 실행 중 표시(ViewModel.running) — 화면이 버튼 문구를 바꿀 때 비교한다 */
const val INTERVAL_RUNNING_LABEL = "구간 트레이스"
const val HEAP_WATCH_RUNNING_LABEL = "힙 감시"

/** 구간 화면이 일정 간격으로 남기는 앱 트레이스 구간 — 이름 뒤 번호로 몇 번째 틱이 파일에 남았는지 센다 */
const val INTERVAL_TICK_PREFIX = "cs201_tick#"
const val INTERVAL_TICK_MS = 100L

/** 구간 화면이 열려 있는 시간 — 그 전에 '지금 닫기'로 떠날 수도 있다 */
const val INTERVAL_SCREEN_MS = 6_000L

/** '떠날 때 취소' 모드의 setDurationMs — 취소를 놓쳐도 여기서 끝나는 상한 */
const val INTERVAL_CAP_DURATION_MS = 60_000

/** '취소 없이' 모드의 setDurationMs — 화면이 열려 있는 시간보다 짧아 시스템이 먼저 멈춘다 */
const val INTERVAL_SHORT_DURATION_MS = 3_000

/** 앱 프로세스의 프레임 구간(View 카테고리) — 앱이 쓰지 않아도 시스템 설정의 atrace 카테고리로 들어온다 */
const val FRAME_SLICE_PREFIX = "Choreographer#doFrame"

/**
 * 구간이 끝나는 방식. 시스템 설정(AOSP Profiling Configs)은 길이를 1초~10분(기본 5분)으로 잘라 맞춘다.
 */
enum class IntervalStop(val label: String, val durationMs: Int, val cancelOnLeave: Boolean) {
    CANCEL_ON_LEAVE("떠날 때 취소 (상한 ${INTERVAL_CAP_DURATION_MS / 1000}초)", INTERVAL_CAP_DURATION_MS, true),
    DURATION_ONLY("취소 없이 setDurationMs(${INTERVAL_SHORT_DURATION_MS / 1000}초)", INTERVAL_SHORT_DURATION_MS, false),
}

/**
 * ftrace 가 쓰는 버퍼(두 번째 버퍼)의 크기 · 채움 정책. 첫 버퍼(4MB · DISCARD)는 프로세스 목록 등 시작할 때 한 번 쓰는 것이라 고정이다.
 * 크기는 64KB~32MB(기본 32MB)로 잘라 맞추고 4의 배수로 올린다. [sizeKb] · [discard] 가 null 이면 빌더에 넣지 않는다(시스템 기본값).
 */
enum class IntervalBuffer(val label: String, val sizeKb: Int?, val discard: Boolean?) {
    DEFAULT("기본값", null, null),
    SMALL_RING("${SMALL_BUFFER_KB}KB · RING_BUFFER", SMALL_BUFFER_KB, false),
    SMALL_DISCARD("${SMALL_BUFFER_KB}KB · DISCARD", SMALL_BUFFER_KB, true),
}

private const val SMALL_BUFFER_KB = 256

data class IntervalTraceSummary(
    val scan: TraceScan,
    /** 파일에 남은 틱 번호 — 작은 순, 같은 번호는 한 번 */
    val ticks: List<Int>,
    /** 파일의 첫 · 마지막 틱 시각(BOOTTIME ns) — 틱이 없으면 0 */
    val firstTickNs: Long,
    val lastTickNs: Long,
    /** 앱 프로세스의 Choreographer#doFrame 구간 수 */
    val frames: Int,
    /** 이 앱 구간 이름 상위 — 숫자는 N 으로 묶는다(틱 번호 · vsync id · tid) */
    val topSlices: List<Pair<String, Int>>,
)

/** ⑦ 결과 파일 — ⑥ 과 같은 시스템 트레이스 형식이라 [scanTraceSlices] 로 훑고, 앱 구간 이름에서 틱 번호 · 프레임을 센다 */
fun parseIntervalTrace(bytes: ByteArray, appPid: Int, prefix: String = INTERVAL_TICK_PREFIX): IntervalTraceSummary {
    val seen = java.util.TreeSet<Int>()
    var firstNs = Long.MAX_VALUE
    var lastNs = Long.MIN_VALUE
    var frames = 0
    val byName = HashMap<String, Int>()
    val scan = scanTraceSlices(bytes, appPid) { name, ts ->
        val key = sliceKey(name)
        byName[key] = (byName[key] ?: 0) + 1
        if (name.startsWith(FRAME_SLICE_PREFIX)) {
            frames++
            return@scanTraceSlices
        }
        if (!name.startsWith(prefix)) return@scanTraceSlices
        val n = name.substring(prefix.length).toIntOrNull() ?: return@scanTraceSlices
        seen += n
        if (ts < firstNs) firstNs = ts
        if (ts > lastNs) lastNs = ts
    }
    return IntervalTraceSummary(
        scan = scan,
        ticks = seen.toList(),
        firstTickNs = if (firstNs == Long.MAX_VALUE) 0 else firstNs,
        lastTickNs = if (lastNs == Long.MIN_VALUE) 0 else lastNs,
        frames = frames,
        topSlices = byName.entries.sortedByDescending { it.value }.take(TOP_SLICES).map { it.key to it.value },
    )
}

private const val TOP_SLICES = 5
private const val SLICE_KEY_MAX = 48
private val DIGITS = Regex("\\d+")

/** 구간 이름을 묶는 열쇠 — 숫자는 N, 너무 긴 이름은 자른다 */
fun sliceKey(name: String): String = name.replace(DIGITS, "N").take(SLICE_KEY_MAX)

/**
 * 틱 셈 — 앱이 남긴 틱(1..[emitted]) 가운데 앱 트레이스가 켜져 있어 실제로 쓴 틱([written])과 파일에 남은 틱([inFile])을 맞춰 본다.
 * - 꺼져 있던 틱: Trace.isEnabled() 가 false 라 아예 쓰지 않음(시작 전 · 끝난 뒤)
 * - 앞쪽 빠짐: 썼지만 파일의 첫 틱보다 앞 — 링 버퍼가 덮어씀
 * - 뒤쪽 빠짐: 썼지만 파일의 마지막 틱보다 뒤 — DISCARD 버퍼가 가득 차 버렸거나, 기록이 끝난 뒤 앱이 아직 켜져 있다고 본 틱
 * - 가운데 빠짐: 처음과 마지막 사이에서 빠짐
 * - 뜻밖: 꺼져 있다고 본 틱이 파일에 있음(isEnabled 확인과 쓰기 사이에 켜진 경우)
 */
data class TickAccount(
    val emitted: Int,
    val written: Int,
    val disabled: Int,
    val inFile: Int,
    val lostFront: Int,
    val lostBack: Int,
    val lostMiddle: Int,
    val unexpected: Int,
)

fun accountTicks(emitted: Int, written: Collection<Int>, inFile: Collection<Int>): TickAccount {
    val file = inFile.toHashSet()
    val wrote = written.toHashSet()
    val first = file.minOrNull()
    val last = file.maxOrNull()
    var front = 0
    var back = 0
    var middle = 0
    wrote.forEach { n ->
        if (n in file) return@forEach
        // 파일에 틱이 하나도 없으면 모두 앞쪽 빠짐으로 센다
        when {
            first == null || last == null || n < first -> front++
            n > last -> back++
            else -> middle++
        }
    }
    return TickAccount(
        emitted = emitted,
        written = wrote.size,
        disabled = emitted - wrote.size,
        inFile = file.size,
        lostFront = front,
        lostBack = back,
        lostMiddle = middle,
        unexpected = file.count { it !in wrote },
    )
}

// ==================== ⑧ 힙 임계값 감시로 요청하는 힙 덤프 (#201) ====================

/** 표식 하나가 붙잡는 크기 */
const val HEAP_BALLAST_BYTES = 1024 * 1024

/** '표식 더하기' 한 번에 붙잡는 표식 수(32MB) */
const val HEAP_BALLAST_STEP = 32

/** 감시 주기 · 연속 몇 번 넘어야 요청하는지 */
const val HEAP_POLL_MS = 1_000L
const val HEAP_CONSECUTIVE = 3

/** 일부러 붙잡아 사용률을 올리는 표식 — 힙 덤프에서 이 클래스 이름으로 센다 */
class HeapBallast(val index: Int) {
    val payload = ByteArray(HEAP_BALLAST_BYTES)
}

val HEAP_BALLAST_CLASS: String = HeapBallast::class.java.name

/** 표식을 붙잡는 곳(정적 참조) — 예제를 닫을 때(ViewModel.onCleared) 비운다 */
object HeapBallastHolder {
    private val items = ArrayList<HeapBallast>()

    val size: Int get() = synchronized(items) { items.size }

    fun add(count: Int) {
        synchronized(items) { repeat(count) { items += HeapBallast(items.size) } }
    }

    fun clear() {
        synchronized(items) { items.clear() }
    }
}

/** Runtime 값으로 본 Java 힙 사용률(%) — (total − free) / max. 아직 수거 안 된 객체도 들어간다. max 는 largeHeap 이면 dalvik.vm.heapsize */
fun heapUsedPercent(total: Long, free: Long, max: Long): Int =
    if (max <= 0) 0 else ((total - free).coerceAtLeast(0) * 100 / max).toInt()

/** 쿨다운 · 남은 시간 표기 — 초는 올림, 60초 이상은 분(올림), 딱 떨어지는 시간은 시간 */
fun durationText(ms: Long): String {
    val seconds = (ms.coerceAtLeast(0) + 999) / 1000
    return when {
        seconds >= 3600 && seconds % 3600 == 0L -> "${seconds / 3600}시간"
        seconds >= 60 -> "${(seconds + 59) / 60}분"
        else -> "${seconds}초"
    }
}

/** 감시 정책 — [consecutive] 번 연속으로 [thresholdPercent] 이상이면 요청하고, 요청 뒤 [cooldownMs] 동안은 다시 요청하지 않는다 */
data class HeapWatchPolicy(val thresholdPercent: Int, val consecutive: Int, val cooldownMs: Long)

/** [lastRequestAtMs] 는 마지막으로 요청한 시각(elapsedRealtime) — 시스템이 거절했어도 요청한 것으로 센다 */
data class HeapWatchState(val streak: Int = 0, val lastRequestAtMs: Long? = null)

sealed interface HeapWatchAction {
    /** 임계값 아래 — 연속 횟수를 0 으로 */
    data object Below : HeapWatchAction

    /** 넘었지만 아직 연속 횟수가 모자람 */
    data class Rising(val streak: Int) : HeapWatchAction

    /** 연속으로 넘었지만 앱 쿨다운이 남음 */
    data class CoolingDown(val remainingMs: Long) : HeapWatchAction

    /** 덤프를 요청한다 */
    data object Request : HeapWatchAction
}

data class HeapWatchStep(val state: HeapWatchState, val action: HeapWatchAction)

/**
 * 한 번 읽은 사용률로 다음 상태와 할 일을 정한다(순수 함수).
 * 요청 뒤에는 연속 횟수를 0 으로 되돌려, 다시 [HeapWatchPolicy.consecutive] 번 연속으로 넘어야 다음 요청 후보가 된다.
 * 쿨다운 중에는 연속 횟수를 기준값에서 멈춰 두어, 쿨다운이 끝난 다음 읽기에서 아직 넘어 있으면 바로 요청한다.
 */
fun decideHeapWatch(policy: HeapWatchPolicy, state: HeapWatchState, usedPercent: Int, nowMs: Long): HeapWatchStep {
    if (usedPercent < policy.thresholdPercent) return HeapWatchStep(state.copy(streak = 0), HeapWatchAction.Below)
    val streak = minOf(state.streak + 1, policy.consecutive)
    if (streak < policy.consecutive) return HeapWatchStep(state.copy(streak = streak), HeapWatchAction.Rising(streak))
    val last = state.lastRequestAtMs
    if (last != null) {
        val remaining = policy.cooldownMs - (nowMs - last)
        if (remaining > 0) return HeapWatchStep(state.copy(streak = streak), HeapWatchAction.CoolingDown(remaining))
    }
    return HeapWatchStep(HeapWatchState(streak = 0, lastRequestAtMs = nowMs), HeapWatchAction.Request)
}
