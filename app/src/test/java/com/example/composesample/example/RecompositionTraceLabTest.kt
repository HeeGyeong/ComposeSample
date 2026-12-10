package com.example.composesample.example

import com.example.composesample.presentation.example.component.architecture.development.tracing.RECOMPOSE_GROUP
import com.example.composesample.presentation.example.component.architecture.development.tracing.RecompositionTracingNames
import com.example.composesample.presentation.example.component.architecture.development.tracing.TraceStackFrame
import com.example.composesample.presentation.example.component.architecture.development.tracing.causeLines
import com.example.composesample.presentation.example.component.architecture.development.tracing.costLine
import com.example.composesample.presentation.example.component.architecture.development.tracing.firstAppFrame
import com.example.composesample.presentation.example.component.architecture.development.tracing.ms
import com.example.composesample.presentation.example.component.architecture.development.tracing.parseRecompositionTrace
import com.example.composesample.presentation.example.component.architecture.development.tracing.recompositionCauses
import com.example.composesample.presentation.example.component.architecture.development.tracing.shortSectionName
import com.example.composesample.presentation.example.component.architecture.development.tracing.shortStateName
import com.example.composesample.presentation.example.component.architecture.development.tracing.summarize
import org.junit.Test
import java.io.ByteArrayOutputStream
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * 리컴포지션 원인 트레이싱(#190) — runtime-tracing 이 남긴 TrackEvent(콜스택 · flow id) 파서와 쓰기 → 그룹 연결.
 *
 * 모양은 기기 파일에서 독립 파이썬 파서로 읽은 것과 같게 손으로 만든다: TrackEvent.type=9 / track_uuid=11 / name=23 /
 * flow_ids=47(fixed64, 비-packed 와 packed 둘 다) / callstack=55{frames=1{function_name=1, source_file=2, line_number=3}}.
 */
class RecompositionTraceLabTest {

    private val app = "com.example.composesample"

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
    private fun ByteArrayOutputStream.text(field: Int, s: String) = bytes(field, s.encodeToByteArray())
    private fun ByteArrayOutputStream.fixed64(field: Int, v: Long) {
        tag(field, 1)
        for (i in 0 until 8) write(((v ushr (8 * i)) and 0xFF).toInt())
    }

    private fun msg(block: ByteArrayOutputStream.() -> Unit): ByteArray = ByteArrayOutputStream().apply(block).toByteArray()

    private data class Frame(val function: String, val file: String, val line: Int)

    private fun event(
        type: Int,
        track: Long = 7,
        name: String? = null,
        flows: List<Long> = emptyList(),
        packed: Boolean = false,
        stack: List<Frame> = emptyList(),
    ) = msg {
        bytes(1, msg {
            uint(8, 100)
            bytes(11, msg {
                uint(9, type.toLong())
                uint(11, track)
                name?.let { text(23, it) }
                if (packed && flows.isNotEmpty()) {
                    bytes(47, msg { flows.forEach { f -> for (i in 0 until 8) write(((f ushr (8 * i)) and 0xFF).toInt()) } })
                } else {
                    flows.forEach { fixed64(47, it) }
                }
                if (stack.isNotEmpty()) bytes(55, msg {
                    stack.forEach { f -> bytes(1, msg { text(1, f.function); text(2, f.file); uint(3, f.line.toLong()) }) }
                })
            })
        })
    }

    private val notifyWrite = Frame("androidx.compose.runtime.snapshots.SnapshotKt.notifyWrite", "Snapshot.kt", 2562)
    private val hotSwan = Frame("com.skydoves.compose.hotswan.interpreter.runtime.StackInterpreter.step", "StackInterpreter.kt", 1323)
    private val excludedSite = Frame("$app.presentation.example.component.architecture.development.tracing.ExcludedCauseWriter.bump", "RecompositionCauseWriters.kt", 20)

    private fun trace(vararg parts: ByteArray): ByteArray = parts.fold(ByteArray(0)) { acc, b -> acc + b }

    @Test
    fun `콜스택 프레임과 비-packed flow id 를 읽는다`() {
        val parsed = parseRecompositionTrace(
            event(3, name = "State write of MutableIntState(value=1)@42", flows = listOf(116, 117), stack = listOf(notifyWrite, excludedSite))
        )
        assertEquals(1, parsed.packets)
        val e = parsed.events.single()
        assertEquals(listOf(116L, 117L), e.flowIds)
        assertEquals(2, e.stack.size)
        assertEquals("RecompositionCauseWriters.kt", e.stack[1].file)
        assertEquals(20, e.stack[1].line)
    }

    @Test
    fun `packed flow id 도 같은 값으로 읽는다`() {
        val parsed = parseRecompositionTrace(event(1, name = RECOMPOSE_GROUP, flows = listOf(1L shl 40, 5), packed = true))
        assertEquals(listOf(1L shl 40, 5L), parsed.events.single().flowIds)
    }

    @Test
    fun `쓰기의 flow id 가 든 그룹을 그 쓰기의 결과로 잇고 그룹 이름은 바로 안의 함수 구간`() {
        val bytes = trace(
            event(3, name = "State write of MutableIntState(value=1)@42", flows = listOf(116), stack = listOf(notifyWrite, excludedSite)),
            event(1, name = RECOMPOSE_GROUP, flows = listOf(116, 68)),
            event(1, name = "$app.presentation.example.component.architecture.development.tracing.CauseReaderB (RecompositionTracingCard.kt:142)"),
            event(2),
            event(2),
            // 다른 쓰기의 그룹 — 연결되면 안 된다
            event(1, name = RECOMPOSE_GROUP, flows = listOf(200)),
            event(1, name = "androidx.compose.material3.Text (Text.kt:122)"),
            event(2),
            event(2),
        )
        val cause = recompositionCauses(parseRecompositionTrace(bytes), app).single()
        assertEquals("MutableIntState(value=1)", cause.state)
        assertEquals(listOf("CauseReaderB (RecompositionTracingCard.kt:142)"), cause.groups)
        assertEquals("bump(RecompositionCauseWriters.kt:20)", cause.site.toString())
        assertEquals(0, cause.interpreterFrames)
    }

    @Test
    fun `다른 트랙의 구간은 그룹 이름으로 쓰지 않는다`() {
        val bytes = trace(
            event(3, name = "State write of X@1", flows = listOf(9)),
            event(1, track = 7, name = RECOMPOSE_GROUP, flows = listOf(9)),
            event(1, track = 8, name = "$app.Other (A.kt:1)"),
            event(1, track = 7, name = "$app.Mine (B.kt:2)"),
        )
        assertEquals(listOf("Mine (B.kt:2)"), recompositionCauses(parseRecompositionTrace(bytes), app).single().groups)
    }

    @Test
    fun `HotSwan 이 해석한 쓰기는 앱 줄이 없고 인터프리터 프레임만 센다`() {
        val bytes = event(3, name = "State write of MutableIntState(value=3)@7", flows = listOf(1), stack = listOf(notifyWrite, hotSwan, hotSwan))
        val cause = recompositionCauses(parseRecompositionTrace(bytes), app).single()
        assertNull(cause.site)
        assertEquals(2, cause.interpreterFrames)
        assertEquals(3, cause.stackDepth)
        assertTrue(causeLines(listOf(cause)).single().contains("HotSwan 인터프리터 프레임 2개"))
    }

    @Test
    fun `상태 필터로 데모 상태의 쓰기만 고른다`() {
        val bytes = trace(
            event(3, name = "State write of MutableIntState(value=1)@42", flows = listOf(1)),
            event(3, name = "State write of SnapshotStateList(value=[])@99", flows = listOf(2)),
        )
        val causes = recompositionCauses(parseRecompositionTrace(bytes), app) { it.endsWith("@42") }
        assertEquals(listOf("MutableIntState(value=1)"), causes.map { it.state })
    }

    @Test
    fun `요약은 읽기 · 쓰기 · 그룹 · 직접 무효화 · 함수 구간 · 읽기 스택 중앙값`() {
        val bytes = trace(
            event(3, name = "State read of A@1", stack = listOf(notifyWrite)),
            event(3, name = "State read of B@2", stack = listOf(notifyWrite, hotSwan, hotSwan)),
            event(3, name = "State read of C@3", stack = listOf(notifyWrite, hotSwan)),
            event(3, name = "State write of A@1"),
            event(3, name = "Direct invalidation"),
            event(1, name = RECOMPOSE_GROUP),
            event(1, name = "$app.X (X.kt:1)"),
            event(2),
            event(2),
        )
        val s = summarize(parseRecompositionTrace(bytes))
        assertEquals(3, s.reads)
        assertEquals(1, s.writes)
        assertEquals(1, s.groups)
        assertEquals(1, s.directInvalidations)
        assertEquals(1, s.functionSections)
        assertEquals(2, s.medianReadStack)
    }

    @Test
    fun `이름 줄이기`() {
        assertEquals("MutableIntState(value=1)", shortStateName("State write of MutableIntState(value=1)@241840520"))
        assertEquals(
            "CounterTrackCard.<anonymous> (PerfettoTracingExampleUI.kt:420)",
            shortSectionName("$app.presentation.example.component.architecture.development.tracing.CounterTrackCard.<anonymous> (PerfettoTracingExampleUI.kt:420)")
        )
        assertEquals("<get-currentCompositeKeyHash>", shortSectionName("androidx.compose.runtime.<get-currentCompositeKeyHash>"))
        val frames = listOf(notifyWrite, hotSwan, excludedSite).map { TraceStackFrame(it.function, it.file, it.line) }
        assertEquals(excludedSite.function, firstAppFrame(frames, app)?.function)
        assertNull(firstAppFrame(frames.take(2), app))
    }

    @Test
    fun `비용 줄과 ms 표기는 로캘과 무관`() {
        assertEquals("0.00", ms(4_999))
        assertEquals("0.01", ms(5_000))
        assertEquals("1.25", ms(1_249_999))
        assertEquals("12.00", ms(11_999_999))
        assertEquals("꺼짐: 중앙값 0.02ms · 최대 0.50ms (3프레임)", costLine("꺼짐", listOf(500_000, 10_000, 20_000)))
        assertEquals("x: 표본 없음", costLine("x", emptyList()))
    }

    @Test
    fun `결과 코드와 컴포넌트 상태 문구`() {
        assertEquals("1 성공", RecompositionTracingNames.resultLabel(1))
        assertTrue(RecompositionTracingNames.resultLabel(0).contains("받는 리시버 없음"))
        assertTrue(RecompositionTracingNames.componentStateLabel(null).startsWith("없음"))
        assertTrue(RecompositionTracingNames.componentStateLabel(1).startsWith("켜짐"))
    }

    @Test
    fun `빈 연결이면 안내 한 줄`() {
        assertTrue(causeLines(emptyList()).single().contains("adb START"))
    }
}
