package com.example.composesample.presentation.example.component.architecture.development.tracing

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay

// ProfilingManager 예제 ⑦ ⑧ 카드(#201) — 공통 UI(SectionCard · Note · Code · Mono)는 ProfilingManagerExampleUI.kt

private val IntervalTeal = Color(0xFF00695C)
private val HeapBrown = Color(0xFF6D4C41)

@Composable
internal fun IntervalTraceCard(viewModel: ProfilingManagerViewModel) {
    val run by viewModel.interval.collectAsStateWithLifecycle()
    val running by viewModel.running.collectAsStateWithLifecycle()
    var stop by remember { mutableStateOf(IntervalStop.CANCEL_ON_LEAVE) }
    var buffer by remember { mutableStateOf(IntervalBuffer.DEFAULT) }
    var open by remember { mutableStateOf(false) }
    val idle = viewModel.supported && running == null && !open

    SectionCard(title = "⑦ 앱이 정한 구간의 시스템 트레이스", color = IntervalTeal) {
        Note(
            "② 는 길이를 정해 두고 기록했다. 여기서는 앱이 구간을 정한다 — 작은 화면이 들어올 때 SystemTraceRequestBuilder 로 요청하고 " +
                "떠날 때 CancellationSignal 로 멈춘다. 시스템 트레이스는 기기 전체의 ftrace 를 기록한 뒤 이 앱 몫만 남겨 넘긴다. " +
                "시스템 설정이 이 앱을 atrace_apps 에 넣어 두어, 화면의 일을 감싼 androidx.tracing 구간이 결과에 함께 남는다."
        )
        Code(
            "val signal = CancellationSignal()\n" +
                "val request = SystemTraceRequestBuilder()\n" +
                "    .setDurationMs(60_000)   // 상한 — 시스템이 1초~10분으로 자른다(기본 5분)\n" +
                "    .setBufferSizeKb(256)    // 64KB~32MB 로 자른다(기본 32MB)\n" +
                "    .setBufferFillPolicy(BufferFillPolicy.RING_BUFFER)  // 기본값\n" +
                "    .setCancellationSignal(signal)\n" +
                "    .setTag(\"cs201\")\n" +
                "    .build()\n" +
                "requestProfiling(context, request, executor) { result -> … }\n" +
                "signal.cancel()             // 화면을 떠날 때\n\n" +
                "// 화면의 일 — 앱 트레이스가 꺼져 있으면 이름도 만들지 않는다\n" +
                "trace({ \"cs201_tick#\$n\" }) { … }   // androidx.tracing"
        )
        Text("끝내는 방식", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = IntervalTeal)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            IntervalStop.entries.forEach { s ->
                FilterChip(selected = stop == s, onClick = { stop = s }, enabled = idle, label = { Text(s.label, fontSize = 11.sp) })
            }
        }
        Text("ftrace 버퍼", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = IntervalTeal)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            IntervalBuffer.entries.forEach { b ->
                FilterChip(selected = buffer == b, onClick = { buffer = b }, enabled = idle, label = { Text(b.label, fontSize = 11.sp) })
            }
        }
        Button(
            onClick = { open = true },
            enabled = idle,
            colors = ButtonDefaults.buttonColors(containerColor = IntervalTeal)
        ) {
            Text(
                text = when {
                    !viewModel.supported -> "API 35 이상에서만 (이 기기 ${viewModel.apiLevel})"
                    open -> "구간 화면 열림 — 기록 중"
                    running == INTERVAL_RUNNING_LABEL -> "결과 기다리는 중..."
                    else -> "구간 화면 열기 (${INTERVAL_SCREEN_MS / 1000}초 뒤 스스로 닫힘)"
                },
                color = Color.White,
                fontSize = 12.sp
            )
        }
        if (open) IntervalScreen(viewModel, stop, buffer, onClose = { open = false })
        run?.let { Mono(intervalText(it)) }
        Note(
            "시각은 모두 elapsedRealtimeNanos 로 잰다 — 결과 파일의 ftrace 시각과 같은 BOOTTIME 축이라 '요청 뒤 파일의 첫 사건', " +
                "'떠난 뒤 파일의 마지막 사건'을 바로 비교한다. 틱은 ${INTERVAL_TICK_MS}ms 마다 하나, 그때 Trace.isEnabled() 를 함께 적어 " +
                "'앱이 쓰지 않은 틱'과 '썼지만 파일에 없는 틱'을 가른다. 화면을 돌리면(구성 변경) 구간 화면이 떠난 것으로 처리된다."
        )
        Note(
            "Pixel 8 API 36 에뮬 실측(debug · release 같은 모양): 취소하면 떠난 뒤 2.2~2.3초에 결과가 오고, 파일의 마지막 사건은 떠난 순간이다 " +
                "— 취소는 기록을 멈출 뿐 그때까지 쓴 것은 남긴다. 앱 트레이스는 요청 0.3~0.5초 뒤에 켜져 그 전 틱 3~4개는 앱이 아예 쓰지 않고, " +
                "켜진 직후의 틱 하나가 기록 시작 전이라 빠지기도 한다(5번 중 2번 앞쪽 1). " +
                "기본값 6초는 1.7~2.0MB · 다른 프로세스 구간 0. 256KB RING_BUFFER 는 마지막 0.3~0.4초(틱 2~3개)만 남는다. " +
                "256KB DISCARD 는 버퍼가 차면 결과 5(FAILED_POST_PROCESSING)로 파일이 없다 — 앱 몫만 남기는 후처리가 버퍼 통계의 " +
                "patch 실패를 보고 파일 전체를 거절한다. setDurationMs(3초)는 시스템이 3초에 멈추고 결과는 요청 7초 뒤에 온다 — " +
                "멈춘 뒤에도 0.2~0.3초는 Trace.isEnabled() 가 true 라 그 틱은 썼는데 빠진다(뒤쪽)."
        )
    }
}

/** 열려 있는 동안만 컴포지션에 있는 구간 화면 — 들어올 때 기록 요청, 떠날 때(닫기 · 시간 끝 · 예제 나가기) 멈춤 */
@Composable
private fun IntervalScreen(viewModel: ProfilingManagerViewModel, stop: IntervalStop, buffer: IntervalBuffer, onClose: () -> Unit) {
    val live by viewModel.intervalLive.collectAsStateWithLifecycle()
    val close by rememberUpdatedState(onClose)
    DisposableEffect(Unit) {
        viewModel.enterInterval(stop, buffer)
        onDispose { viewModel.leaveInterval() }
    }
    LaunchedEffect(Unit) {
        delay(INTERVAL_SCREEN_MS)
        close()
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFFE0F2F1), RoundedCornerShape(6.dp))
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text("구간 화면 — 열려 있는 동안만 기록", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = IntervalTeal)
        Text(
            "틱 ${live?.ticks ?: 0} · 앱 트레이스 ${if (live?.traceEnabled == true) "켜짐" else "꺼짐"}",
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace,
            color = IntervalTeal
        )
        OutlinedButton(onClick = onClose) { Text("지금 닫기 (떠나기)", fontSize = 11.sp) }
    }
}

private fun intervalText(r: IntervalTraceRun): String = buildString {
    val o = r.outcome
    appendLine("결과 ${o.errorCode} ${profilingErrorLabel(o.errorCode)}")
    o.errorMessage?.let { appendLine("메시지 $it") }
    o.filePath?.let { appendLine("파일 ${it.substringAfterLast('/')} · ${mbText(o.fileBytes)}") }
    rawPathNote(o)?.let { appendLine(it) }
    appendLine("끝내기 ${r.stop.label} · 버퍼 ${r.buffer.label}")
    val callbackNs = o.receivedAtMs * 1_000_000
    if (r.leaveNs > 0) {
        appendLine("구간 화면 ${secondsText((r.leaveNs - r.requestNs) / 1_000_000)}초 · 결과 = ${relText(callbackNs - r.leaveNs, "떠난")}")
    }
    appendLine("요청 → 결과 ${secondsText(o.elapsedMs)}초")
    appendLine(
        "앱 트레이스 켜짐 " + (if (r.firstOnNs > 0) relText(r.firstOnNs - r.requestNs, "요청") else "한 번도 없음") +
            (if (r.offNs > 0) " · 꺼짐 확인 ${relText(r.offNs - r.requestNs, "요청")}" else "")
    )
    val s = r.summary ?: return@buildString
    val scan = s.scan
    appendLine()
    if (scan.firstNs > 0) {
        appendLine("파일 첫 사건 ${relText(scan.firstNs - r.requestNs, "요청")} · 마지막 사건 " + relText(scan.lastNs - r.leaveNs, "떠난"))
    }
    appendLine("담긴 구간 ${secondsText(scan.lastNs.minus(scan.firstNs).coerceAtLeast(0) / 1_000_000)}초 · 패킷 ${scan.packets} · ftrace 사건 ${scan.ftraceEvents} · print ${scan.printEvents}")
    appendLine("이 앱 구간 시작 ${scan.appSlices}(프레임 ${s.frames}) · 다른 프로세스 ${scan.otherProcesses}개 ${scan.otherSlices}")
    s.topSlices.forEach { (name, n) -> appendLine("  $n  $name") }
    val a = r.account ?: return@buildString
    appendLine("틱 ${a.emitted}개 — 앱 트레이스 켜짐 ${a.written} · 꺼짐 ${a.disabled}")
    appendLine("  파일 ${a.inFile}" + (if (s.ticks.isNotEmpty()) " (#${s.ticks.first()} ~ #${s.ticks.last()})" else ""))
    if (s.ticks.isNotEmpty() && r.leaveNs > 0) {
        appendLine("  파일의 첫 틱 ${relText(s.firstTickNs - r.requestNs, "요청")} · 마지막 틱 ${relText(s.lastTickNs - r.leaveNs, "떠난")}")
    }
    appendLine("  썼는데 빠짐 — 앞쪽 ${a.lostFront} · 뒤쪽 ${a.lostBack} · 가운데 ${a.lostMiddle}" + if (a.unexpected > 0) " · 꺼져 있다고 봤는데 있음 ${a.unexpected}" else "")
    append("파일 읽기 ${r.parseMs}ms")
}

/** [deltaNs] 를 '기준 뒤 n초' / '기준 n초 전' 으로 — [base] 는 '요청' · '떠난' 같은 말 */
private fun relText(deltaNs: Long, base: String): String {
    val ms = deltaNs / 1_000_000
    return if (ms >= 0) "$base 뒤 ${secondsText(ms)}초" else "$base ${secondsText(-ms)}초 전"
}

private val HEAP_THRESHOLD_CHOICES = listOf(30, 50, 70)
private val HEAP_COOLDOWN_CHOICES = listOf(30_000L, 3_600_000L)

@Composable
internal fun HeapWatchCard(viewModel: ProfilingManagerViewModel) {
    val heap by viewModel.heap.collectAsStateWithLifecycle()
    val log by viewModel.heapWatchLog.collectAsStateWithLifecycle()
    val dumps by viewModel.heapWatchDumps.collectAsStateWithLifecycle()
    val running by viewModel.running.collectAsStateWithLifecycle()
    var threshold by remember { mutableIntStateOf(HEAP_THRESHOLD_CHOICES[1]) }
    var cooldown by remember { mutableLongStateOf(HEAP_COOLDOWN_CHOICES[0]) }
    val watching = running == HEAP_WATCH_RUNNING_LABEL

    SectionCard(title = "⑧ 힙 임계값 감시로 요청하는 힙 덤프", color = HeapBrown) {
        Note(
            "Java 힙 사용률을 ${HEAP_POLL_MS / 1000}초마다 읽어(메인 스레드 밖) 임계값을 ${HEAP_CONSECUTIVE}번 연속으로 넘으면 " +
                "JavaHeapDumpRequestBuilder 로 덤프를 요청한다. 한 번 튄 값(아직 수거 안 된 객체)은 연속 조건으로 거르고, 요청한 뒤에는 " +
                "앱 쿨다운 동안 다시 요청하지 않는다. 표식(1MB × ${HEAP_BALLAST_STEP})을 붙잡아 사용률을 올리고, 결과 덤프 안의 표식 수를 센다."
        )
        Code(
            "val rt = Runtime.getRuntime()\n" +
                "val percent = (rt.totalMemory() - rt.freeMemory()) * 100 / rt.maxMemory()\n" +
                "val step = decideHeapWatch(policy, state, percent, now)   // 순수 함수 · 단위 테스트\n" +
                "if (step.action == HeapWatchAction.Request)\n" +
                "    requestProfiling(context, JavaHeapDumpRequestBuilder().build(), executor) { … }"
        )
        Mono(
            "지금 ${heap.percent}% (${heap.usedMb} / ${heap.maxMb}MB — maxMemory 는 largeHeap 이면 dalvik.vm.heapsize)\n" +
                "붙잡은 표식 ${heap.ballast}개 (${heap.ballast}MB)"
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { viewModel.addBallast() }) { Text("표식 +${HEAP_BALLAST_STEP}MB", fontSize = 11.sp) }
            OutlinedButton(onClick = { viewModel.clearBallast() }) { Text("표식 비우기", fontSize = 11.sp) }
            OutlinedButton(onClick = { viewModel.refreshHeap() }) { Text("다시 읽기", fontSize = 11.sp) }
        }
        Text("임계값 · 앱 쿨다운", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = HeapBrown)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            HEAP_THRESHOLD_CHOICES.forEach { t ->
                FilterChip(selected = threshold == t, onClick = { threshold = t }, enabled = !watching, label = { Text("${t}% 이상", fontSize = 11.sp) })
            }
            HEAP_COOLDOWN_CHOICES.forEach { c ->
                FilterChip(selected = cooldown == c, onClick = { cooldown = c }, enabled = !watching, label = { Text("쿨다운 ${durationText(c)}", fontSize = 11.sp) })
            }
        }
        Button(
            onClick = { if (watching) viewModel.stopHeapWatch() else viewModel.startHeapWatch(threshold, cooldown) },
            enabled = viewModel.supported && (watching || running == null),
            colors = ButtonDefaults.buttonColors(containerColor = HeapBrown)
        ) {
            Text(
                text = when {
                    !viewModel.supported -> "API 35 이상에서만 (이 기기 ${viewModel.apiLevel})"
                    watching -> "감시 멈추기"
                    else -> "감시 시작"
                },
                color = Color.White,
                fontSize = 12.sp
            )
        }
        if (log.isNotEmpty()) Mono(log.joinToString("\n") { "+${secondsText(viewModel.sinceOpenedMs(it.atMs))}초  ${it.text}" })
        if (dumps.isNotEmpty()) Mono(dumps.joinToString("\n\n") { heapWatchDumpText(it) })
        Note(
            "시스템 한도(AOSP RateLimiter 기본값)는 앱마다 1시간 비용 10 · 하루 20 · 일주일 30이고 요청 한 번이 비용 10이다 " +
                "— 종류(② ⑤ ⑦ ⑧)를 가리지 않고 1시간에 한 번 · 하루 두 번 · 일주일 세 번. 앱 쿨다운을 이 창보다 짧게 잡으면 " +
                "앱은 요청하고 시스템이 2(RATE_LIMIT_PROCESS)로 거절한다. 연달아 재려면 ③ 의 명령으로 로컬에서만 한도를 끈다. " +
                "표식은 예제를 닫으면(ViewModel.onCleared) 비운다."
        )
        Note(
            "에뮬 실측: 한도를 켠 채로 50% · 쿨다운 30초면 첫 덤프는 성공, 30초 뒤 두 번째 요청은 32ms 만에 2 로 거절된다 — " +
                "연속으로 넘을 때 먼저 막는 쪽은 시스템 한도다. 쿨다운 1시간이면 앱이 먼저 막는다(감시를 다시 켜도 마지막 요청 시각을 이어받는다). " +
                "release(maxMemory 192MB)에서 표식 96MB 로 53% → 요청 3.0초 만에 덤프 21MB · 표식 96개 그대로. 덤프를 읽는 동안 사용률이 " +
                "72% 로 튀어(debug 는 120MB 덤프라 50% → 77%) 감시가 자기 쓰레기에 다시 반응하지 않게 읽은 뒤 GC 를 요청한다 — GC 뒤 53%."
        )
    }
}

private fun heapWatchDumpText(d: HeapWatchDump): String = buildString {
    val o = d.outcome
    appendLine("요청 때 ${d.percent}% · 붙잡은 표식 ${d.ballastHeld}개")
    appendLine("결과 ${o.errorCode} ${profilingErrorLabel(o.errorCode)} · 요청 → 콜백 ${o.elapsedMs}ms")
    o.filePath?.let { appendLine("파일 ${it.substringAfterLast('/')} · ${mbText(o.fileBytes)}") }
    rawPathNote(o)?.let { appendLine(it) }
    d.ballastInDump?.let { appendLine("덤프 안 ${HeapBallast::class.java.simpleName} ${it}개 · 파일 읽기 ${d.parseMs}ms") }
    if (d.percentAfterRead != null && d.percentAfterGc != null) {
        appendLine("사용률 — 파일을 읽은 직후 ${d.percentAfterRead}% → GC 요청 뒤 ${d.percentAfterGc}%")
    }
}.trimEnd()

/** 실패 결과에도 resultFilePath 가 온다 — 그 값을 그대로 보인다 */
private fun rawPathNote(o: ProfilingOutcome): String? =
    o.rawFilePath?.takeIf { o.errorCode != 0 }?.let { "resultFilePath '…/${it.substringAfterLast('/')}' — 실패인데 null 이 아님" }
