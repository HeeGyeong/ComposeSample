package com.example.composesample.example

import com.example.composesample.presentation.example.component.architecture.development.tracing.HeapWatchAction
import com.example.composesample.presentation.example.component.architecture.development.tracing.HeapWatchPolicy
import com.example.composesample.presentation.example.component.architecture.development.tracing.HeapWatchState
import com.example.composesample.presentation.example.component.architecture.development.tracing.INTERVAL_TICK_PREFIX
import com.example.composesample.presentation.example.component.architecture.development.tracing.accountTicks
import com.example.composesample.presentation.example.component.architecture.development.tracing.decideHeapWatch
import com.example.composesample.presentation.example.component.architecture.development.tracing.durationText
import com.example.composesample.presentation.example.component.architecture.development.tracing.heapUsedPercent
import com.example.composesample.presentation.example.component.architecture.development.tracing.parseIntervalTrace
import com.example.composesample.presentation.example.component.architecture.development.tracing.sliceKey
import org.junit.Test
import java.io.ByteArrayOutputStream
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * ProfilingManager 예제 ⑦ ⑧(#201) — 힙 감시 판정(순수 함수) · 틱 셈 · 구간 트레이스 파서.
 * 구간 트레이스 파일은 ⑥ 과 같은 시스템 트레이스 형식이라 필드 번호대로 손으로 만들어 넣는다
 * (Trace.packet=1 · TracePacket.ftrace_events=1 · FtraceEventBundle.event=2 · FtraceEvent.timestamp=1 / pid=2 / print=3 · PrintFtraceEvent.buf=2).
 */
class ProfilingWatchLabTest {

    // ==================== ⑧ 힙 감시 판정 ====================

    private val policy = HeapWatchPolicy(thresholdPercent = 50, consecutive = 3, cooldownMs = 30_000)

    /** 사용률을 차례로 넣어 본 행동 목록과 마지막 상태 */
    private fun run(percents: List<Pair<Int, Long>>, start: HeapWatchState = HeapWatchState()): Pair<List<HeapWatchAction>, HeapWatchState> {
        var state = start
        val actions = percents.map { (p, now) ->
            val step = decideHeapWatch(policy, state, p, now)
            state = step.state
            step.action
        }
        return actions to state
    }

    @Test
    fun `임계값을 연속으로 넘어야 요청하고 한 번 튄 값은 거른다`() {
        val (actions, state) = run(listOf(60 to 0L, 40 to 1_000L, 60 to 2_000L, 61 to 3_000L, 62 to 4_000L))
        assertEquals(HeapWatchAction.Rising(1), actions[0])
        assertEquals(HeapWatchAction.Below, actions[1])
        assertEquals(HeapWatchAction.Rising(1), actions[2])
        assertEquals(HeapWatchAction.Rising(2), actions[3])
        assertEquals(HeapWatchAction.Request, actions[4])
        assertEquals(HeapWatchState(streak = 0, lastRequestAtMs = 4_000L), state)
    }

    @Test
    fun `요청 뒤에는 다시 연속 조건을 채우고 쿨다운 동안은 요청하지 않는다`() {
        val first = run(listOf(60 to 0L, 60 to 1_000L, 60 to 2_000L)).second
        val (actions, state) = run(listOf(60 to 3_000L, 60 to 4_000L, 60 to 5_000L, 60 to 6_000L), first)
        assertEquals(HeapWatchAction.Rising(1), actions[0])
        assertEquals(HeapWatchAction.Rising(2), actions[1])
        assertEquals(HeapWatchAction.CoolingDown(27_000L), actions[2])
        // 쿨다운 중에는 연속 횟수가 기준값에서 멈춘다 — 늘어나지 않는다
        assertEquals(HeapWatchAction.CoolingDown(26_000L), actions[3])
        assertEquals(3, state.streak)
        // 쿨다운이 끝난 다음 읽기에서 아직 넘어 있으면 바로 요청
        assertEquals(HeapWatchAction.Request, decideHeapWatch(policy, state, 60, 32_000L).action)
    }

    @Test
    fun `쿨다운이 끝나기 직전까지는 막고 끝나는 순간부터 요청한다`() {
        val state = HeapWatchState(streak = 2, lastRequestAtMs = 10_000L)
        assertEquals(HeapWatchAction.CoolingDown(1L), decideHeapWatch(policy, state, 50, 39_999L).action)
        assertEquals(HeapWatchAction.Request, decideHeapWatch(policy, state, 50, 40_000L).action)
    }

    @Test
    fun `감시를 다시 켜도 마지막 요청 시각을 넘겨받으면 쿨다운이 이어진다`() {
        val oneHour = policy.copy(cooldownMs = 3_600_000L)
        var state = HeapWatchState(lastRequestAtMs = 1_000_000L)
        var last: HeapWatchAction? = null
        listOf(1_100_000L, 1_101_000L, 1_102_000L).forEach { now ->
            val step = decideHeapWatch(oneHour, state, 57, now)
            state = step.state
            last = step.action
        }
        assertEquals(HeapWatchAction.CoolingDown(3_498_000L), last)
        assertEquals("59분", durationText(3_498_000L))
    }

    @Test
    fun `사용률은 total - free 를 max 로 나눈 정수 퍼센트`() {
        val mb = 1024L * 1024
        assertEquals(53, heapUsedPercent(total = 110 * mb, free = 7 * mb, max = 192 * mb))
        assertEquals(45, heapUsedPercent(total = 240 * mb, free = 6 * mb, max = 512 * mb))
        assertEquals(0, heapUsedPercent(total = 10, free = 20, max = 100))
        assertEquals(0, heapUsedPercent(total = 10, free = 0, max = 0))
    }

    @Test
    fun `시간 표기는 초 올림 · 분 올림 · 딱 떨어지는 시간`() {
        assertEquals("0초", durationText(0))
        assertEquals("25초", durationText(24_100))
        assertEquals("30초", durationText(30_000))
        assertEquals("1분", durationText(60_000))
        assertEquals("58분", durationText(3_420_500))
        assertEquals("1시간", durationText(3_600_000))
    }

    // ==================== ⑦ 틱 셈 ====================

    @Test
    fun `틱 셈 — 꺼져 있던 틱 · 링 버퍼가 덮은 앞쪽 · 끝난 뒤 쓴 뒤쪽을 가른다`() {
        val written = (5..59).toList()
        // 기본 버퍼 — 쓴 틱이 모두 남음
        accountTicks(59, written, written).let {
            assertEquals(listOf(55, 4, 55, 0, 0, 0, 0), listOf(it.written, it.disabled, it.inFile, it.lostFront, it.lostBack, it.lostMiddle, it.unexpected))
        }
        // 256KB 링 — 마지막 두 틱만 남음
        assertEquals(53, accountTicks(59, written, listOf(58, 59)).lostFront)
        // 취소 없이 3초 — 기록이 끝난 뒤에도 앱이 켜져 있다고 본 두 틱
        accountTicks(59, (5..32).toList(), (5..30).toList()).let {
            assertEquals(2, it.lostBack)
            assertEquals(31, it.disabled)
        }
        // 가운데 빠짐 · 꺼져 있다고 봤는데 파일에 있는 틱
        accountTicks(10, listOf(2, 3, 4, 5), listOf(1, 2, 4, 5)).let {
            assertEquals(1, it.lostMiddle)
            assertEquals(1, it.unexpected)
        }
        // 파일에 틱이 하나도 없으면 모두 앞쪽 빠짐
        assertEquals(4, accountTicks(4, listOf(1, 2, 3, 4), emptyList()).lostFront)
    }

    // ==================== ⑦ 구간 트레이스 파서 ====================

    private fun ByteArrayOutputStream.varint(v: Long) {
        var x = v
        while (true) {
            if (x and 0x7FL.inv() == 0L) { write(x.toInt()); return }
            write(((x and 0x7F) or 0x80).toInt())
            x = x ushr 7
        }
    }

    private fun ByteArrayOutputStream.tag(field: Int, wire: Int) = varint(((field shl 3) or wire).toLong())
    private fun ByteArrayOutputStream.uint(field: Int, v: Long) { tag(field, 0); varint(v) }
    private fun ByteArrayOutputStream.bytes(field: Int, b: ByteArray) { tag(field, 2); varint(b.size.toLong()); write(b) }
    private fun msg(block: ByteArrayOutputStream.() -> Unit): ByteArray = ByteArrayOutputStream().apply(block).toByteArray()

    private fun printEvent(ts: Long, tid: Int, buf: String) = msg {
        uint(1, ts)
        uint(2, tid.toLong())
        bytes(3, msg { uint(1, 0xABCDL); bytes(2, buf.toByteArray()) })
    }

    private fun packet(vararg events: ByteArray) = msg {
        bytes(1, msg { uint(1, 0); events.forEach { bytes(2, it) } })
    }

    private fun trace(vararg packets: ByteArray) = msg { packets.forEach { bytes(1, it) } }

    @Test
    fun `구간 트레이스에서 이 앱의 틱 번호 · 프레임 · 이름 상위를 센다`() {
        val app = 4242
        val bytes = trace(
            packet(
                printEvent(1_000, 4250, "B|$app|${INTERVAL_TICK_PREFIX}7\n"),
                printEvent(1_100, 4250, "E|$app\n"),
                printEvent(1_200, app, "B|$app|Choreographer#doFrame 123456\n"),
                printEvent(1_300, 4250, "B|$app|${INTERVAL_TICK_PREFIX}5\n"),
            ),
            packet(
                printEvent(2_000, 4250, "B|$app|${INTERVAL_TICK_PREFIX}6\n"),
                // 같은 번호가 두 번 — 한 번으로 센다
                printEvent(2_100, 4250, "B|$app|${INTERVAL_TICK_PREFIX}6\n"),
                // 다른 프로세스의 같은 이름 — 이 앱 틱이 아니다
                printEvent(2_200, 900, "B|900|${INTERVAL_TICK_PREFIX}99\n"),
                printEvent(2_300, app, "B|$app|Choreographer#doFrame 123457\n"),
            ),
        )
        val s = parseIntervalTrace(bytes, appPid = app)
        assertEquals(listOf(5, 6, 7), s.ticks)
        assertEquals(1_000L, s.firstTickNs)
        assertEquals(2_100L, s.lastTickNs)
        assertEquals(2, s.frames)
        assertEquals(6, s.scan.appSlices)
        assertEquals(1, s.scan.otherSlices)
        assertEquals(1, s.scan.otherProcesses)
        assertEquals(1_000L, s.scan.firstNs)
        assertEquals(2_300L, s.scan.lastNs)
        // 열쇠는 이름의 모든 숫자를 묶는다 — 접두의 201 도 N 이 된다
        assertEquals("csN_tick#N" to 4, s.topSlices.first())
        assertEquals("Choreographer#doFrame N" to 2, s.topSlices[1])
    }

    @Test
    fun `틱이 없는 파일 · 빈 파일`() {
        val s = parseIntervalTrace(trace(packet(printEvent(5, 1, "B|1|Choreographer#doFrame 1\n"))), appPid = 1)
        assertEquals(emptyList(), s.ticks)
        assertEquals(0L, s.firstTickNs)
        assertEquals(1, s.frames)
        val empty = parseIntervalTrace(ByteArray(0), appPid = 1)
        assertEquals(0, empty.scan.packets)
        assertNull(empty.topSlices.firstOrNull())
    }

    @Test
    fun `구간 이름 열쇠는 숫자를 N 으로 묶고 길면 자른다`() {
        assertEquals("Choreographer#doFrame N", sliceKey("Choreographer#doFrame 98765"))
        assertEquals("VRI[BlogExampleActivity]#N(BLAST Consumer)N: N", sliceKey("VRI[BlogExampleActivity]#2(BLAST Consumer)2: 17"))
        assertEquals(48, sliceKey("x".repeat(100)).length)
    }
}
