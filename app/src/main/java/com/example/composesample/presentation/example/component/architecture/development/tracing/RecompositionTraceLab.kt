package com.example.composesample.presentation.example.component.architecture.development.tracing

// ============================================================================
// 리컴포지션 원인 트레이싱(#190) — runtime-tracing 이 in-process Perfetto 파일에 남긴 것을 앱 안에서 읽는다.
// 이 파일은 Android 의존이 없어 JVM 단위 테스트로 돈다. 몇 MB 파일을 읽으므로 HotSwan 에서 제외한다(app/build.gradle).
// ============================================================================

/** runtime-tracing · tracing-wire 의 컴포넌트 이름 — debug 에만 들어 있어 클래스 참조 대신 이름으로 다룬다(release 컴파일 유지). */
object RecompositionTracingNames {
    const val COMPOSE_CATEGORY = "androidx.compose"
    const val COMPOSE_TRACING_INITIALIZER = "androidx.compose.runtime.tracing.ComposeTracingInitializer"
    const val CONNECTED_PROFILER_INITIALIZER = "androidx.tracing.profiler.ConnectedProfilerTracingInitializer"
    const val RECOMPOSE_RECEIVER = "androidx.compose.runtime.tracing.RecompositionTracingReceiver"
    const val RECOMPOSE_ENABLED_RECEIVER = "androidx.compose.runtime.tracing.internal.RecompositionTracingEnabledReceiver"
    const val PROFILER_RECEIVER = "androidx.tracing.profiler.ConnectedProfilerTracingReceiver"
    const val PROFILER_ENABLED_RECEIVER = "androidx.tracing.profiler.ConnectedProfilerTracingEnabledReceiver"
    const val ACTION_START_RECOMPOSE = "androidx.compose.tracing.action.START_RECOMPOSE_TRACING"
    const val ACTION_STOP_RECOMPOSE = "androidx.compose.tracing.action.STOP_RECOMPOSE_TRACING"
    const val ACTION_PROFILER_START = "androidx.tracing.profiler.action.START"
    const val ACTION_PROFILER_FLUSH = "androidx.tracing.profiler.action.FLUSH_TRACES_GET_PATH"
    const val ACTION_PROFILER_STOP = "androidx.tracing.profiler.action.STOP"
    const val TRACES_DIR = "perfetto_traces"

    /** RecompositionTracingReceiver 의 결과 코드(공개 상수와 같은 값) */
    fun resultLabel(code: Int): String = when (code) {
        1 -> "1 성공"
        2 -> "2 이미 켜져 있음"
        3 -> "3 실패"
        else -> "$code(받는 리시버 없음 — 이 빌드에 runtime-tracing 이 없다)"
    }

    /** PackageManager.getComponentEnabledSetting 값 — 리시버 활성 상태가 '켜 둔 상태' 를 저장한다 */
    fun componentStateLabel(state: Int?): String = when (state) {
        null -> "없음(이 빌드에 없는 컴포넌트)"
        0 -> "기본값(매니페스트 enabled=false — 꺼짐)"
        1 -> "켜짐(저장됨 — 앱을 지우기 전까지 유지)"
        2 -> "꺼짐(저장됨)"
        else -> "알 수 없음($state)"
    }
}

/** 콜스택 한 프레임 — tracing-wire 가 TrackEvent.callstack(55) 에 함수 · 파일 · 줄로 쓴다 */
data class TraceStackFrame(val function: String, val file: String?, val line: Int?) {
    val isHotSwanInterpreter: Boolean get() = function.startsWith("com.skydoves.compose.hotswan.")
    override fun toString(): String = "${function.substringAfterLast('.', function)}(${file ?: "?"}:${line ?: "?"})"
}

data class RecompositionTraceEvent(
    val type: Int,
    val trackUuid: Long,
    val name: String?,
    val flowIds: List<Long>,
    val stack: List<TraceStackFrame>,
    val timestamp: Long,
)

data class RecompositionTrace(val packets: Int, val events: List<RecompositionTraceEvent>)

/** 상태 쓰기 하나와 그 쓰기가 연 리컴포지션 그룹들 — flow id 로 잇는다 */
data class RecompositionCause(
    val state: String,
    val site: TraceStackFrame?,
    val interpreterFrames: Int,
    val stackDepth: Int,
    val groups: List<String>,
)

data class RecompositionTraceSummary(
    val reads: Int,
    val writes: Int,
    val groups: Int,
    val directInvalidations: Int,
    val functionSections: Int,
    val medianReadStack: Int,
)

/** 최소 protobuf 읽기 — 패킷 수천 개 · 수 MB 를 돈다(HotSwan 제외 대상) */
class RecompositionTraceReader(private val buf: ByteArray, private var pos: Int = 0, private val end: Int = buf.size) {
    var number = 0; private set
    var wireType = 0; private set
    var value = 0L; private set
    var start = 0; private set
    var length = 0; private set

    fun hasMore(): Boolean = pos < end

    fun next() {
        val key = varint()
        number = (key ushr 3).toInt()
        wireType = (key and 7).toInt()
        when (wireType) {
            0 -> value = varint()
            1 -> { value = fixed(8); }
            5 -> { value = fixed(4); }
            2 -> {
                length = varint().toInt()
                start = pos
                pos += length
            }
            else -> throw IllegalArgumentException("지원하지 않는 wire type $wireType (위치 $pos)")
        }
    }

    fun child(): RecompositionTraceReader = RecompositionTraceReader(buf, start, start + length)

    fun string(): String = String(buf, start, length, Charsets.UTF_8)

    /** packed fixed64(flow_ids) */
    fun packedFixed64(): List<Long> {
        val out = ArrayList<Long>(length / 8)
        var i = start
        while (i + 8 <= start + length) {
            var v = 0L
            for (k in 0 until 8) v = v or ((buf[i + k].toLong() and 0xFF) shl (8 * k))
            out += v
            i += 8
        }
        return out
    }

    private fun varint(): Long {
        var result = 0L
        var shift = 0
        while (true) {
            val b = buf[pos++].toInt() and 0xFF
            result = result or ((b and 0x7F).toLong() shl shift)
            if (b < 0x80) return result
            shift += 7
        }
    }

    private fun fixed(bytes: Int): Long {
        var v = 0L
        for (k in 0 until bytes) v = v or ((buf[pos + k].toLong() and 0xFF) shl (8 * k))
        pos += bytes
        return v
    }
}

/** Trace { repeated TracePacket packet = 1 } 에서 TrackEvent(11) 만 읽는다 — 이름(23) · 종류(9) · 트랙(11) · flow(47) · 콜스택(55) */
fun parseRecompositionTrace(bytes: ByteArray): RecompositionTrace {
    val events = ArrayList<RecompositionTraceEvent>()
    var packets = 0
    val top = RecompositionTraceReader(bytes)
    while (top.hasMore()) {
        top.next()
        if (top.number != 1 || top.wireType != 2) continue
        packets++
        val packet = top.child()
        var timestamp = 0L
        var event: RecompositionTraceReader? = null
        while (packet.hasMore()) {
            packet.next()
            when {
                packet.number == 8 && packet.wireType == 0 -> timestamp = packet.value
                packet.number == 11 && packet.wireType == 2 -> event = packet.child()
            }
        }
        if (event != null) events += readEvent(event, timestamp)
    }
    return RecompositionTrace(packets, events)
}

private fun readEvent(r: RecompositionTraceReader, timestamp: Long): RecompositionTraceEvent {
    var type = 0
    var track = 0L
    var name: String? = null
    val flows = ArrayList<Long>()
    val stack = ArrayList<TraceStackFrame>()
    while (r.hasMore()) {
        r.next()
        when (r.number) {
            9 -> type = r.value.toInt()
            11 -> track = r.value
            23 -> if (r.wireType == 2) name = r.string()
            47 -> if (r.wireType == 2) flows += r.packedFixed64() else flows += r.value
            55 -> if (r.wireType == 2) {
                val cs = r.child()
                while (cs.hasMore()) {
                    cs.next()
                    if (cs.number == 1 && cs.wireType == 2) stack += readFrame(cs.child())
                }
            }
        }
    }
    return RecompositionTraceEvent(type, track, name, flows, stack, timestamp)
}

private fun readFrame(r: RecompositionTraceReader): TraceStackFrame {
    var function = ""
    var file: String? = null
    var line: Int? = null
    while (r.hasMore()) {
        r.next()
        when (r.number) {
            1 -> function = r.string()
            2 -> file = r.string()
            3 -> line = r.value.toInt()
        }
    }
    return TraceStackFrame(function, file, line)
}

const val RECOMPOSE_GROUP = "Recompose group"
private const val TYPE_BEGIN = 1
private const val TYPE_INSTANT = 3

/** 앱 코드 프레임 — 런타임 · HotSwan · 리플렉션 프레임을 건너뛴 첫 프레임 */
fun firstAppFrame(stack: List<TraceStackFrame>, appPackage: String): TraceStackFrame? =
    stack.firstOrNull { it.function.startsWith(appPackage) }

/** 'State write of MutableIntState(value=1)@241840520' → 'MutableIntState(value=1)' */
fun shortStateName(eventName: String): String =
    eventName.substringAfter(" of ", eventName).substringBeforeLast('@').take(60)

/** 'com.example….CauseDemo.ReaderA (RecompositionTracingCard.kt:120)' → 'ReaderA (RecompositionTracingCard.kt:120)' */
fun shortSectionName(name: String): String {
    val call = name.substringBefore(" (")
    val where = name.substringAfter(" (", "").let { if (it.isEmpty()) "" else " ($it" }
    val parts = call.split('.')
    val tail = parts.dropWhile { it.isNotEmpty() && it[0].isLowerCase() }.joinToString(".")
    return (tail.ifEmpty { parts.last() }) + where
}

/**
 * 쓰기 → 리컴포지션 그룹 연결. 쓰기 이벤트의 flow id 가 그룹 BEGIN 의 flow id 에 들어 있으면 그 쓰기가 그 그룹을 다시 그리게 한 것이다.
 * 그룹 이름은 같은 트랙에서 그룹 바로 안에 열린 첫 함수 구간(컴파일러가 넣은 'fq이름 (파일:줄)')으로 정한다.
 */
fun recompositionCauses(
    trace: RecompositionTrace,
    appPackage: String,
    stateFilter: (String) -> Boolean = { true },
): List<RecompositionCause> {
    val events = trace.events
    val groupsByFlow = HashMap<Long, MutableList<String>>()
    for ((i, e) in events.withIndex()) {
        if (e.type != TYPE_BEGIN || e.name != RECOMPOSE_GROUP) continue
        var inner: String? = null
        for (j in i + 1 until minOf(events.size, i + 8)) {
            val n = events[j]
            if (n.trackUuid == e.trackUuid && n.type == TYPE_BEGIN && n.name != null && n.name != RECOMPOSE_GROUP) {
                inner = n.name
                break
            }
        }
        val label = inner?.let(::shortSectionName) ?: "(함수 구간 없음)"
        for (f in e.flowIds) groupsByFlow.getOrPut(f) { mutableListOf() } += label
    }
    return events
        .filter { it.type == TYPE_INSTANT && it.name?.startsWith("State write of ") == true && stateFilter(it.name) }
        .map { w ->
            RecompositionCause(
                state = shortStateName(w.name!!),
                site = firstAppFrame(w.stack, appPackage),
                interpreterFrames = w.stack.count { it.isHotSwanInterpreter },
                stackDepth = w.stack.size,
                groups = w.flowIds.flatMap { groupsByFlow[it].orEmpty() }.distinct(),
            )
        }
}

fun summarize(trace: RecompositionTrace): RecompositionTraceSummary {
    val reads = trace.events.filter { it.type == TYPE_INSTANT && it.name?.startsWith("State read of ") == true }
    val depths = reads.map { it.stack.size }.sorted()
    return RecompositionTraceSummary(
        reads = reads.size,
        writes = trace.events.count { it.type == TYPE_INSTANT && it.name?.startsWith("State write of ") == true },
        groups = trace.events.count { it.type == TYPE_BEGIN && it.name == RECOMPOSE_GROUP },
        directInvalidations = trace.events.count { it.type == TYPE_INSTANT && it.name == "Direct invalidation" },
        functionSections = trace.events.count { it.type == TYPE_BEGIN && it.name != RECOMPOSE_GROUP },
        medianReadStack = if (depths.isEmpty()) 0 else depths[depths.size / 2],
    )
}

fun causeLines(causes: List<RecompositionCause>): List<String> =
    if (causes.isEmpty()) listOf("이 파일에 데모 상태의 쓰기가 없다 — 범주가 꺼져 있었거나(아래 adb START) 쓰기 전에 읽었다")
    else causes.map { c ->
        val site = c.site?.toString() ?: "앱 줄 없음(HotSwan 인터프리터 프레임 ${c.interpreterFrames}개 · 스택 ${c.stackDepth})"
        "쓰기 ${c.state} ← $site\n  → 다시 그린 그룹 ${c.groups.size}: " + c.groups.joinToString(" · ").ifEmpty { "없음" }
    }

/** 읽기 비용 표본(ns) 요약 — 중앙값 · 최댓값 */
fun costLine(label: String, samplesNs: List<Long>): String {
    if (samplesNs.isEmpty()) return "$label: 표본 없음"
    val sorted = samplesNs.sorted()
    val median = sorted[sorted.size / 2]
    return "$label: 중앙값 ${ms(median)}ms · 최대 ${ms(sorted.last())}ms (${sorted.size}프레임)"
}

/** ns → 소수 둘째 자리 ms 문자열(로캘 무관) */
fun ms(ns: Long): String {
    val hundredths = (ns + 5_000) / 10_000
    return "${hundredths / 100}.${(hundredths % 100).toString().padStart(2, '0')}"
}
