package com.example.composesample.example

import android.app.ApplicationStartInfo
import android.os.ProfilingTrigger
import com.example.composesample.presentation.example.component.architecture.development.tracing.ANR_BLOCK_MS
import com.example.composesample.presentation.example.component.architecture.development.tracing.INPUT_DISPATCH_TIMEOUT_MS
import com.example.composesample.presentation.example.component.architecture.development.tracing.MAIN_BLOCK_SECTION
import com.example.composesample.presentation.example.component.architecture.development.tracing.START_TYPE_COLD_VALUE
import com.example.composesample.presentation.example.component.architecture.development.tracing.TRIGGER_ANR
import com.example.composesample.presentation.example.component.architecture.development.tracing.TRIGGER_APP_FULLY_DRAWN
import com.example.composesample.presentation.example.component.architecture.development.tracing.parseTriggerTrace
import com.example.composesample.presentation.example.component.architecture.development.tracing.startReasonLabel
import com.example.composesample.presentation.example.component.architecture.development.tracing.startTypeLabel
import com.example.composesample.presentation.example.component.architecture.development.tracing.triggerTypeLabel
import org.junit.Test
import java.io.ByteArrayOutputStream
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * ProfilingManager 예제 ⑥(#193) — 트리거 결과(시스템 트레이스 스냅숏) 파서와 상수
 *
 * 결과 파일은 시스템이 기기에서 만들어 JVM 에서 얻을 수 없으므로, 필드 번호(Trace.packet=1 · TracePacket.ftrace_events=1 ·
 * FtraceEventBundle.event=2 · FtraceEvent.timestamp=1 / pid=2 / print=3 · PrintFtraceEvent.buf=2)대로 손으로 만들어 넣는다.
 * 실제 파일과의 대조는 기기에서 꺼낸 파일을 독립 파이썬 파서로 읽어 같은 수가 나오는지로 했다.
 */
class ProfilingTriggerLabTest {

    // ---- 아주 작은 protobuf 인코더 ----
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

    private fun printEvent(ts: Long, pid: Int, buf: String) = msg {
        uint(1, ts)
        uint(2, pid.toLong())
        bytes(3, msg { uint(1, 0xABCDL); bytes(2, buf.toByteArray()) })
    }

    /** print 가 아닌 ftrace 사건(예: sched_switch=4) — 시각만 구간에 들어간다 */
    private fun otherEvent(ts: Long, pid: Int) = msg {
        uint(1, ts)
        uint(2, pid.toLong())
        bytes(4, msg { uint(1, 1) })
    }

    private fun packet(vararg events: ByteArray) = msg {
        bytes(1, msg { uint(1, 0); events.forEach { bytes(2, it) } })
    }

    private fun trace(vararg packets: ByteArray) = msg { packets.forEach { bytes(1, it) } }

    @Test
    fun 구간과_마커를_센다() {
        val s = 1_000_000_000L
        val bytes = trace(
            packet(
                otherEvent(10 * s, 1),
                printEvent(11 * s, 4242, "B|4242|bindApplication\n"),
                printEvent(12 * s, 4242, "E|4242\n"),
            ),
            // ftrace 가 아닌 패킷(예: 프로세스 트리=2) — 셈에서 빠진다
            msg { uint(8, 5 * s); bytes(2, msg { uint(1, 1) }) },
            packet(
                printEvent(20 * s, 4242, "B|4242|$MAIN_BLOCK_SECTION\n"),
                printEvent(25 * s, 999, "B|999|Choreographer#doFrame 123\n"),
                printEvent(26 * s, 4242, "B|4242|Choreographer#doFrame 124\n"),
                otherEvent(32 * s, 1),
            ),
        )
        val r = parseTriggerTrace(bytes, appPid = 4242)
        assertEquals(3, r.packets)
        assertEquals(10 * s, r.firstNs)
        assertEquals(32 * s, r.lastNs)
        assertEquals(22_000, r.spanMs)
        assertEquals(7, r.ftraceEvents)
        assertEquals(5, r.printEvents)
        // 구간 시작 4개 중 4242 의 것 3 · 다른 프로세스(999) 1 — 끝("E|")은 세지 않는다
        assertEquals(3, r.appSlices)
        assertEquals(1, r.otherSlices)
        assertEquals(1, r.otherProcesses)
        assertEquals(1, r.markers[MAIN_BLOCK_SECTION]?.count)
        assertEquals(12_000, r.markerToEndMs(MAIN_BLOCK_SECTION))
        // 마커는 대상 프로세스의 것만 — 999 의 프레임은 빠진다
        assertEquals(1, r.markers["Choreographer#doFrame"]?.count)
        assertEquals(1, r.markers["bindApplication"]?.count)
        assertNull(r.markers["reportFullyDrawn"])
        // 마커 순서는 찾는 목록 순서
        assertEquals(listOf(MAIN_BLOCK_SECTION, "bindApplication", "Choreographer#doFrame"), r.markers.keys.toList())
    }

    @Test
    fun 끝_구간은_마커로_세지_않는다() {
        val r = parseTriggerTrace(trace(packet(printEvent(5L, 1, "E|1|$MAIN_BLOCK_SECTION\n"))), appPid = 1)
        assertEquals(1, r.printEvents)
        assertTrue(r.markers.isEmpty())
    }

    @Test
    fun 잘린_파일은_IndexOutOfBounds() {
        val whole = trace(packet(printEvent(5L, 1, "B|1|$MAIN_BLOCK_SECTION\n")))
        val cut = whole.copyOf(whole.size - 3)
        kotlin.test.assertFailsWith<IndexOutOfBoundsException> { parseTriggerTrace(cut, appPid = 1) }
    }

    @Test
    fun 빈_파일() {
        val r = parseTriggerTrace(ByteArray(0), appPid = 1)
        assertEquals(0, r.packets)
        assertEquals(0, r.spanMs)
        assertNull(r.markerToEndMs(MAIN_BLOCK_SECTION))
    }

    @Test
    fun 상수는_플랫폼_값과_같다() {
        // android.jar 의 컴파일 타임 상수 — 화면은 API 36 미만에서도 표기하려고 값만 옮겨 쓴다
        assertEquals(ProfilingTrigger.TRIGGER_TYPE_APP_FULLY_DRAWN, TRIGGER_APP_FULLY_DRAWN)
        assertEquals(ProfilingTrigger.TRIGGER_TYPE_ANR, TRIGGER_ANR)
        assertEquals(ApplicationStartInfo.START_TYPE_COLD, START_TYPE_COLD_VALUE)
        assertEquals("ANR", triggerTypeLabel(TRIGGER_ANR))
        assertEquals("요청 결과", triggerTypeLabel(0))
        assertEquals("COLD", startTypeLabel(ApplicationStartInfo.START_TYPE_COLD))
        assertEquals("WARM", startTypeLabel(ApplicationStartInfo.START_TYPE_WARM))
        assertEquals("HOT", startTypeLabel(ApplicationStartInfo.START_TYPE_HOT))
        assertEquals("브로드캐스트", startReasonLabel(ApplicationStartInfo.START_REASON_BROADCAST))
        assertEquals("런처", startReasonLabel(ApplicationStartInfo.START_REASON_LAUNCHER))
        assertEquals("최근 앱", startReasonLabel(ApplicationStartInfo.START_REASON_LAUNCHER_RECENTS))
        assertEquals("액티비티 시작", startReasonLabel(ApplicationStartInfo.START_REASON_START_ACTIVITY))
    }

    @Test
    fun ANR_시간_여유() {
        // 누른 이벤트가 입력 한도(5초)를 넘긴 뒤에도 대화상자에서 고를 시간이 남아야 한다
        assertTrue(ANR_BLOCK_MS >= INPUT_DISPATCH_TIMEOUT_MS + 5_000L)
    }
}
