package com.example.composesample.presentation.example.component.architecture.development.tracing

// ==================== API 36 시스템 트리거 (#193) ====================

/** android.os.ProfilingTrigger 상수(android-36 javap) — API 36 미만 화면에서도 표기하려고 값만 옮긴다 */
const val TRIGGER_APP_FULLY_DRAWN = 1
const val TRIGGER_ANR = 2

/** android.app.ApplicationStartInfo.START_TYPE_* (API 35) */
const val START_TYPE_COLD_VALUE = 1

/** 메인 스레드를 막는 동안 남기는 앱 트레이스 구간 — 시스템 스냅숏 안에서 이 이름을 찾는다 */
const val MAIN_BLOCK_SECTION = "cs193_main_block"

/** 입력 이벤트를 이 시간 안에 처리하지 못하면 시스템이 ANR 을 선언한다(입력 디스패치 한도) */
const val INPUT_DISPATCH_TIMEOUT_MS = 5_000L

/**
 * ANR 만들기 — 버튼의 클릭은 그 터치 이벤트를 처리하는 도중에 불려, 메인 스레드를 막으면 그 이벤트 자체가 5초 한도를 넘긴다
 * (화면을 한 번 더 누를 필요가 없다 — 실측). 한도 뒤에도 몇 초 더 막아 ANR 대화상자에서 '앱 닫기'를 고를 시간을 둔다.
 */
const val ANR_BLOCK_MS = 15_000L

/** 스냅숏에서 찾는 앱 트레이스 구간 — 우리 막힘 · androidx 의 reportFullyDrawn · 콜드 스타트 · 프레임 */
val TRIGGER_TRACE_MARKERS = listOf(
    MAIN_BLOCK_SECTION,
    "reportFullyDrawn",
    "bindApplication",
    "Choreographer#doFrame",
)

fun triggerTypeLabel(type: Int): String = when (type) {
    0 -> "요청 결과"
    TRIGGER_APP_FULLY_DRAWN -> "APP_FULLY_DRAWN"
    TRIGGER_ANR -> "ANR"
    else -> "트리거 $type"
}

fun startTypeLabel(type: Int): String = when (type) {
    START_TYPE_COLD_VALUE -> "COLD"
    2 -> "WARM"
    3 -> "HOT"
    else -> "UNSET"
}

/** ApplicationStartInfo.START_REASON_*(API 35) 중 이 예제에서 보이는 것 */
fun startReasonLabel(reason: Int): String = when (reason) {
    3 -> "브로드캐스트"
    6 -> "런처"
    7 -> "최근 앱"
    11 -> "액티비티 시작"
    else -> "이유 $reason"
}

/** 프로세스 시작 기록 한 줄 — ApplicationStartInfo(API 35)를 화면용 값으로 옮긴 것 */
data class StartInfoRow(
    val pid: Int,
    val startType: Int,
    val reason: Int,
    val forceStopped: Boolean,
    /** 실행 요청(LAUNCH)부터 첫 프레임 · reportFullyDrawn 까지 — 기록에 없으면 null */
    val firstFrameMs: Long?,
    val fullyDrawnMs: Long?,
)

// ==================== 트리거 결과(시스템 트레이스 스냅숏) 분석 ====================

data class MarkerHit(val count: Int, val firstNs: Long)

data class TriggerTraceSummary(
    val packets: Int,
    /** ftrace 사건의 가장 이른 · 늦은 시각(BOOTTIME ns) — 스냅숏이 담은 구간 */
    val firstNs: Long,
    val lastNs: Long,
    val ftraceEvents: Int,
    /** ftrace print 사건(atrace 구간 시작 · 끝 · 카운터) 전체 */
    val printEvents: Int,
    /** 구간 시작("B|프로세스id|이름") 중 대상 앱 프로세스의 것 · 다른 프로세스의 것과 그 프로세스 수 */
    val appSlices: Int,
    val otherSlices: Int,
    val otherProcesses: Int,
    /** 대상 앱 프로세스의 구간 시작에서 찾은 마커 — [TRIGGER_TRACE_MARKERS] 순서 */
    val markers: Map<String, MarkerHit>,
) {
    val spanMs: Long get() = if (lastNs > firstNs) (lastNs - firstNs) / 1_000_000 else 0

    /** 마커가 처음 찍힌 때부터 스냅숏 끝까지 — 사건 뒤 얼마나 지나 복제했는지 */
    fun markerToEndMs(name: String): Long? = markers[name]?.let { (lastNs - it.firstNs) / 1_000_000 }
}

/**
 * 트리거 결과(.perfetto-trace — 시스템이 상시 돌던 백그라운드 트레이스를 복제해 앱 몫만 남긴 것)에서
 * 시간 범위와 앱 트레이스 구간만 읽는다. 순회는 [scanTraceSlices] — ⑦ 구간 트레이스(#201)도 같은 형식이라 함께 쓴다.
 */
fun parseTriggerTrace(bytes: ByteArray, appPid: Int, markers: List<String> = TRIGGER_TRACE_MARKERS): TriggerTraceSummary {
    val hits = HashMap<String, MarkerHit>()
    val scan = scanTraceSlices(bytes, appPid) { name, ts ->
        val marker = markers.firstOrNull { name.contains(it) } ?: return@scanTraceSlices
        val old = hits[marker]
        hits[marker] = if (old == null) MarkerHit(1, ts) else MarkerHit(old.count + 1, minOf(old.firstNs, ts))
    }
    val ordered = LinkedHashMap<String, MarkerHit>()
    markers.forEach { m -> hits[m]?.let { ordered[m] = it } }
    return TriggerTraceSummary(
        packets = scan.packets,
        firstNs = scan.firstNs,
        lastNs = scan.lastNs,
        ftraceEvents = scan.ftraceEvents,
        printEvents = scan.printEvents,
        appSlices = scan.appSlices,
        otherSlices = scan.otherSlices,
        otherProcesses = scan.otherProcesses,
        markers = ordered,
    )
}

/** 시스템 트레이스 파일을 한 번 훑은 결과 — 시간 범위 · 사건 수 · 프로세스별 구간 시작 수 */
data class TraceScan(
    val packets: Int,
    /** ftrace 사건의 가장 이른 · 늦은 시각(BOOTTIME ns = SystemClock.elapsedRealtimeNanos 와 같은 축) */
    val firstNs: Long,
    val lastNs: Long,
    val ftraceEvents: Int,
    val printEvents: Int,
    val appSlices: Int,
    val otherSlices: Int,
    val otherProcesses: Int,
)

/**
 * 시스템 트레이스(.perfetto-trace)를 한 번 훑는다. 대상 앱 프로세스의 구간 시작마다 [onAppSlice](이름, 시각)를 부른다.
 * Trace.packet=1 → TracePacket.ftrace_events=1 → FtraceEventBundle.event=2 →
 * FtraceEvent.timestamp=1 · pid=2 · print=3 → PrintFtraceEvent.buf=2 ("B|pid|이름" / "E|pid").
 * 앱의 Trace.beginSection 은 트레이스 설정의 atrace_apps 에 이 앱이 들어 있을 때 print 사건으로 남는다(AOSP Configs).
 * 파일이 18MB 안팎이라 필드마다 바이트를 복사하는 ProtoReader 대신 위치만 옮긴다(HeapDumpLab 의 DumpCursor 와 같은 방식).
 */
fun scanTraceSlices(bytes: ByteArray, appPid: Int, onAppSlice: (name: String, ts: Long) -> Unit): TraceScan {
    val c = TraceCursor(bytes)
    var packets = 0
    var first = Long.MAX_VALUE
    var last = Long.MIN_VALUE
    var ftraceEvents = 0
    var printEvents = 0
    var appSlices = 0
    var otherSlices = 0
    val others = HashSet<Int>()
    while (c.pos < bytes.size) {
        val key = c.varint()
        if (key != PACKET_KEY) { c.skip((key and 7).toInt()); continue }
        val packetEnd = c.lengthEnd()
        packets++
        while (c.pos < packetEnd) {
            val pk = c.varint()
            if (pk != FTRACE_EVENTS_KEY) { c.skip((pk and 7).toInt()); continue }
            val bundleEnd = c.lengthEnd()
            while (c.pos < bundleEnd) {
                val bk = c.varint()
                if (bk != EVENT_KEY) { c.skip((bk and 7).toInt()); continue }
                val eventEnd = c.lengthEnd()
                ftraceEvents++
                var ts = 0L
                var bufStart = -1
                var bufEnd = -1
                while (c.pos < eventEnd) {
                    val ek = c.varint()
                    when (ek) {
                        TIMESTAMP_KEY -> ts = c.varint()
                        PRINT_KEY -> {
                            val printEnd = c.lengthEnd()
                            while (c.pos < printEnd) {
                                val k = c.varint()
                                if (k == BUF_KEY) {
                                    val end = c.lengthEnd()
                                    bufStart = c.pos
                                    bufEnd = end
                                    c.pos = end
                                } else {
                                    c.skip((k and 7).toInt())
                                }
                            }
                        }
                        else -> c.skip((ek and 7).toInt())
                    }
                }
                if (ts > 0) {
                    if (ts < first) first = ts
                    if (ts > last) last = ts
                }
                if (bufStart < 0) continue
                printEvents++
                // 구간 시작("B|")만 문자열로 바꾼다. FtraceEvent.pid 는 스레드 id 라, 프로세스는 문자열 안의 id 로 가른다
                if (bufEnd - bufStart < 2 || bytes[bufStart] != 'B'.code.toByte() || bytes[bufStart + 1] != '|'.code.toByte()) continue
                val text = String(bytes, bufStart, bufEnd - bufStart, Charsets.UTF_8)
                val process = text.substringAfter('|').substringBefore('|').toIntOrNull() ?: continue
                if (process != appPid) {
                    otherSlices++
                    others += process
                    continue
                }
                appSlices++
                onAppSlice(text.substringAfter('|').substringAfter('|').trimEnd('\n'), ts)
            }
            c.pos = bundleEnd
        }
        c.pos = packetEnd
    }
    return TraceScan(
        packets = packets,
        firstNs = if (first == Long.MAX_VALUE) 0 else first,
        lastNs = if (last == Long.MIN_VALUE) 0 else last,
        ftraceEvents = ftraceEvents,
        printEvents = printEvents,
        appSlices = appSlices,
        otherSlices = otherSlices,
        otherProcesses = others.size,
    )
}

// 필드 키 = (번호 shl 3) or wire type — 길이 있는 필드는 wire 2, 정수는 0
private const val PACKET_KEY = (1L shl 3) or 2L
private const val FTRACE_EVENTS_KEY = (1L shl 3) or 2L
private const val EVENT_KEY = (2L shl 3) or 2L
private const val TIMESTAMP_KEY = 1L shl 3
private const val PRINT_KEY = (3L shl 3) or 2L
private const val BUF_KEY = (2L shl 3) or 2L

/** 바이트를 복사하지 않고 위치만 옮기는 protobuf 커서 */
private class TraceCursor(private val buf: ByteArray) {
    var pos = 0

    fun varint(): Long {
        var result = 0L
        var shift = 0
        while (true) {
            val b = buf[pos++].toInt() and 0xFF
            result = result or ((b and 0x7F).toLong() shl shift)
            if (b and 0x80 == 0) return result
            shift += 7
        }
    }

    /** 길이(varint)를 읽고 그 길이가 끝나는 위치를 돌려준다 — 파일 끝을 넘으면 잘린 파일 */
    fun lengthEnd(): Int {
        val len = varint().toInt() // 먼저 읽어야 한다 — pos + varint() 는 읽기 전 위치에 더한다
        val end = pos + len
        if (len < 0 || end > buf.size) throw IndexOutOfBoundsException("길이 필드가 파일 끝을 넘음: $end > ${buf.size}")
        return end
    }

    fun skip(wire: Int) {
        when (wire) {
            0 -> varint()
            1 -> pos += 8
            2 -> pos = lengthEnd()
            5 -> pos += 4
            else -> error("지원하지 않는 wire type $wire")
        }
    }
}
