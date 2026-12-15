package com.example.composesample.presentation.example.component.architecture.development.tracing

import android.os.Process
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.composesample.presentation.MainHeader
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

private val ProfilerBlue = Color(0xFF1565C0)
private val LegacyOrange = Color(0xFFE65100)
private val TriggerPurple = Color(0xFF6A1B9A)
private val AnrRed = Color(0xFFC62828)

@Composable
fun ProfilingManagerExampleUI(onBackEvent: () -> Unit) {
    val viewModel: ProfilingManagerViewModel = koinViewModel()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        MainHeader(
            title = "ProfilingManager 프로파일링",
            onBackIconClicked = onBackEvent
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item { ConceptCard(viewModel.apiLevel) }
            item { LegacyTraceCard(viewModel) }
            item { StackSamplingCard(viewModel) }
            item { BurstCard(viewModel) }
            item { GlobalResultsCard(viewModel) }
            item { HeapDumpCard(viewModel) }
            item { TriggerCard(viewModel) }
            item { IntervalTraceCard(viewModel) }
            item { HeapWatchCard(viewModel) }
            item { SummaryCard() }
        }
    }
}

@Composable
private fun ConceptCard(apiLevel: Int) {
    SectionCard(title = "프로세스 안에서 기록 vs 밖에서 기록", color = ProfilerBlue) {
        Note(
            "레거시 Debug.startMethodTracing* 은 앱 프로세스 안의 ART 추적기가 스택을 모아 앱이 파일을 쓴다. " +
                "Android 15(API 35)의 ProfilingManager 는 요청만 앱이 하고, 기록은 시스템의 Perfetto(traced_perf)가 한다. " +
                "끝나면 앱 몫으로 걸러진(redacted) 파일을 files/profiling 에 넣고 콜백으로 경로를 준다."
        )
        Code(
            "// androidx.core 1.15+ 빌더 (이 앱은 core 1.19.1 — 새 의존성 없음)\n" +
                "val request = StackSamplingRequestBuilder()\n" +
                "    .setDurationMs(4000)          // 끝나는 시점(취소 신호를 안 줘도 멈춘다)\n" +
                "    .setSamplingFrequencyHz(100)\n" +
                "    .setTag(\"cs172\")\n" +
                "    .build()\n" +
                "requestProfiling(context, request, executor) { result ->\n" +
                "    result.errorCode        // 0 이면 성공, 아니면 거절 이유\n" +
                "    result.resultFilePath   // files/profiling/profile_cs172_<시각>.perfetto-stack-sample\n" +
                "}\n" +
                "// 그 밖의 빌더: JavaHeapDumpRequestBuilder(⑤ ⑧) · SystemTraceRequestBuilder(⑦) · HeapProfileRequestBuilder"
        )
        Note("이 기기 API $apiLevel — " + if (apiLevel >= 35) "두 방식 모두 실행할 수 있다." else "ProfilingManager 는 API 35 부터라 레거시 카드만 실행된다.")
    }
}

@Composable
private fun LegacyTraceCard(viewModel: ProfilingManagerViewModel) {
    val runs by viewModel.legacy.collectAsStateWithLifecycle()
    val running by viewModel.running.collectAsStateWithLifecycle()

    SectionCard(title = "① 레거시 — 앱 프로세스 안의 추적기", color = LegacyOrange) {
        Note(
            "같은 부하(사용자 ${LEGACY_USERS}명 JSON 을 Gson 으로 $LEGACY_PARSE_ROUNDS 번)를 세 방식으로 돌린다. 추적을 켜는 순간 이 프로세스에 " +
                "생기는 스레드와, 앱이 직접 쓰는 파일 크기를 본다. 추적은 프로세스 전체에 걸려 부하는 백그라운드 스레드에서 돌린다 — " +
                "전수 추적은 기기에 따라 수십 배 느려진다(API 30 에뮬 debug 에서 ② 의 부하 — 20,000명 × 8번 — 가 2.2초 → 143초, 64MB 버퍼가 가득 참)."
        )
        LegacyTraceMode.entries.forEach { mode ->
            Button(
                onClick = { viewModel.runLegacy(mode) },
                enabled = running == null,
                colors = ButtonDefaults.buttonColors(containerColor = LegacyOrange)
            ) {
                Text(text = if (running == mode.label) "실행 중..." else mode.label, color = Color.White, fontSize = 12.sp)
            }
        }
        if (runs.isNotEmpty()) {
            val base = runs.firstOrNull { it.mode == LegacyTraceMode.NONE }?.workloadMs
            Mono(
                runs.joinToString("\n\n") { r ->
                    val ratio = if (base != null && base > 0 && r.mode != LegacyTraceMode.NONE) " (추적 없이의 ${ratioText(r.workloadMs, base)}배)" else ""
                    "${r.mode.label}\n" +
                        "  부하 ${r.workloadMs}ms$ratio\n" +
                        "  늘어난 스레드 ${if (r.addedThreads.isEmpty()) "없음" else r.addedThreads.joinToString()}\n" +
                        (r.fileName?.let { "  파일 files/legacy_traces/$it · ${r.fileBytes}바이트" + if (r.bufferFull) " — 버퍼 가득(뒤 호출은 기록 안 됨)" else "" } ?: "  파일 없음")
                }
            )
        }
        Note(
            "부하 시간은 기기 · 빌드마다 크게 흔들려 참고만 한다 — 전수 추적은 API 35 에뮬 release(AOT)에서 12~18배, " +
                "API 30 에뮬은 debug 에서도 11~50배 느려졌고 API 35 debug 에서는 차이가 거의 없었다. " +
                "스레드 이름은 커널이 15자에서 자른 값(/proc/self/task/<tid>/comm)이다."
        )
    }
}

@Composable
private fun StackSamplingCard(viewModel: ProfilingManagerViewModel) {
    val run by viewModel.sampling.collectAsStateWithLifecycle()
    val running by viewModel.running.collectAsStateWithLifecycle()

    SectionCard(title = "② ProfilingManager — 시스템이 기록하는 스택 샘플링", color = ProfilerBlue) {
        Note(
            "${STACK_SAMPLING_DURATION_MS}ms · ${STACK_SAMPLING_FREQUENCY_HZ}Hz 로 요청하고, 0.3초 뒤 같은 부하를 메인 스레드에서 돌린다. " +
                "기록이 시작됐다는 신호는 API 에 없어 공식 가이드처럼 잠깐 기다린다. 결과 파일을 앱 안에서 다시 읽어 메인 스레드 샘플에 Gson 이 얼마나 찍혔는지 센다."
        )
        Button(
            onClick = { viewModel.requestStackSampling() },
            enabled = viewModel.supported && running == null,
            colors = ButtonDefaults.buttonColors(containerColor = ProfilerBlue)
        ) {
            Text(
                text = when {
                    !viewModel.supported -> "API 35 이상에서만 (이 기기 ${viewModel.apiLevel})"
                    running == "스택 샘플링" -> "기록 중 · 결과 기다리는 중..."
                    else -> "스택 샘플링 요청 + 메인 스레드 Gson 파싱"
                },
                color = Color.White,
                fontSize = 12.sp
            )
        }
        run?.let { r -> Mono(stackSamplingText(r)) }
        Note(
            "꺼내 보기(debug 빌드): adb exec-out run-as com.example.composesample cat files/profiling/<파일> > s.perfetto-trace → ui.perfetto.dev. " +
                "release 처럼 run-as 가 안 되는 빌드는 앱이 직접 읽거나 업로드한다(이 화면처럼)."
        )
    }
}

private fun stackSamplingText(r: StackSamplingRun): String = buildString {
    val o = r.outcome
    appendLine("결과 ${o.errorCode} ${profilingErrorLabel(o.errorCode)}")
    o.errorMessage?.let { appendLine("메시지 $it") }
    appendLine("요청 → 콜백 ${o.elapsedMs}ms · 부하 ${r.workloadMs}ms")
    appendLine("기록 중 늘어난 앱 스레드 ${if (r.addedThreads.isEmpty()) "없음" else r.addedThreads.joinToString()}")
    o.filePath?.let { appendLine("파일 ${it.substringAfterLast('/')} · ${o.fileBytes}바이트") }
    val s = r.summary ?: return@buildString
    appendLine()
    appendLine("패킷 ${s.packets} · 이 프로세스 샘플 ${s.samples}")
    s.samplesByTid.take(4).forEach { (tid, n) ->
        val label = if (tid == android.os.Process.myPid()) "메인" else (r.threadNames[tid] ?: "끝난 스레드")
        appendLine("  tid $tid ($label) $n")
    }
    appendLine("메인 스레드 ${s.mainThreadSamples} 중 Gson 프레임 포함 ${s.mainWithMarker}")
    if (s.mainWithoutJava > 0) appendLine("  Java 프레임 이름 없는 샘플 ${s.mainWithoutJava}")
    appendLine("메인 스레드 맨 안쪽 Java 프레임")
    s.topLeafFrames.forEach { (name, n) -> appendLine("  $n  ${name.shortFrame()}") }
}.trimEnd()

/** 소수 첫째 자리까지 — String.format 의 기본 로캘을 피한다 */
private fun ratioText(value: Long, base: Long): String {
    val tenths = (value * 10 + base / 2) / base
    return "${tenths / 10}.${tenths % 10}"
}

/** 패키지를 줄여 한 줄에 들어가게 — com.google.gson.stream.JsonReader.nextQuotedValue → gson…JsonReader.nextQuotedValue */
private fun String.shortFrame(): String {
    val parts = split('.')
    if (parts.size <= 3) return this
    val prefix = if (startsWith(GSON_FRAME_PREFIX)) "gson…" else parts.first() + "…"
    return prefix + parts.takeLast(2).joinToString(".")
}

@Composable
private fun BurstCard(viewModel: ProfilingManagerViewModel) {
    val burst by viewModel.burst.collectAsStateWithLifecycle()
    val running by viewModel.running.collectAsStateWithLifecycle()

    SectionCard(title = "③ 시스템이 거절하는 경우", color = ProfilerBlue) {
        Note(
            "프로파일 여부는 시스템이 정한다. 앱 한도 · 기기 전체 한도(시간 창마다 비용으로 셈)를 넘거나 이미 기록 중이면 파일 없이 오류 코드만 온다. " +
                "같은 요청을 연달아 두 번 보내 두 결과를 나란히 본다."
        )
        OutlinedButton(onClick = { viewModel.requestTwice() }, enabled = viewModel.supported && running == null) {
            Text(text = if (running == "연달아 두 번") "결과 기다리는 중..." else "2초짜리 요청을 연달아 두 번", fontSize = 12.sp)
        }
        if (burst.isNotEmpty()) {
            Mono(burst.joinToString("\n") { o ->
                "${o.tag}: ${o.errorCode} ${profilingErrorLabel(o.errorCode)} · ${o.elapsedMs}ms" +
                    (o.filePath?.let { " · ${o.fileBytes}바이트" } ?: " · 파일 없음")
            })
        }
        Code(
            "# 로컬 테스트 때만 한도를 끈다 (기기 설정)\n" +
                "adb shell device_config put profiling_testing rate_limiter.disabled true\n" +
                "# 끝나면 원래대로 — API 35 에뮬에선 delete 만으론 한도가 다시 켜지지 않았다(실측)\n" +
                "adb shell device_config put profiling_testing rate_limiter.disabled false\n" +
                "adb shell device_config delete profiling_testing rate_limiter.disabled"
        )
        Note("운영에서는 한도를 예측하지 말고, 의미 있는 순간에 요청하고 거절은 코드로 남긴다(공식 가이드). 사용자 표본 · 원격 설정으로 요청량을 조절한다.")
    }
}

@Composable
private fun GlobalResultsCard(viewModel: ProfilingManagerViewModel) {
    val history by viewModel.history.collectAsStateWithLifecycle()
    val files by viewModel.resultFiles.collectAsStateWithLifecycle()

    SectionCard(title = "④ 전역 수신기 registerForAllProfilingResults", color = ProfilerBlue) {
        Note(
            "요청마다 주는 콜백과 별개로, 이 프로세스로 오는 결과를 모두 받는 Flow. 기록 도중 앱이 죽으면 시스템이 결과를 보관했다가 " +
                "다음 실행에서 이 수신기를 등록할 때 넘겨준다(최대 7일). 받은 파일은 앱이 지우지 않으면 시스템이 5일 뒤 정리한다(최근 Profiling 모듈 기준)."
        )
        Mono(
            if (!viewModel.supported) "API 35 미만 — 수신기를 등록하지 않음"
            else if (history.isEmpty()) "아직 받은 결과 없음"
            else history.take(8).joinToString("\n") { o ->
                "${o.tag.ifEmpty { "(태그 없음)" }}: ${o.errorCode}" +
                    (if (o.triggerType != 0) " · 트리거 ${triggerTypeLabel(o.triggerType)}" else "") +
                    (o.filePath?.let { " · ${it.substringAfterLast('/')}" } ?: "")
            }
        )
        Note("files/profiling 에 남은 결과 ${files.first}개 · ${files.second}바이트")
        OutlinedButton(onClick = { viewModel.deleteResultFiles() }, enabled = files.first > 0) {
            Text(text = "결과 파일 지우기", fontSize = 12.sp)
        }
    }
}

private const val LEAK_SCREEN_CYCLES = 5

@Composable
private fun HeapDumpCard(viewModel: ProfilingManagerViewModel) {
    val run by viewModel.heapDump.collectAsStateWithLifecycle()
    val hprof by viewModel.hprof.collectAsStateWithLifecycle()
    val registry by viewModel.registryCount.collectAsStateWithLifecycle()
    val running by viewModel.running.collectAsStateWithLifecycle()
    var release by remember { mutableStateOf(false) }
    var gcFirst by remember { mutableStateOf(true) }
    var openScreen by remember { mutableStateOf<Int?>(null) }
    var cycling by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    SectionCard(title = "⑤ Java 힙 덤프 — 떠난 화면이 남긴 객체 세기", color = ProfilerBlue) {
        Note(
            "작은 화면이 들어올 때 앱 전체 레지스트리(정적 목록)에 리스너를 등록한다. 떠날 때 해제하지 않으면 리스너가 그대로 남는다 " +
                "— 공식 OOM 사례(StatsReporter.registerListener)와 같은 모양. 화면을 ${LEAK_SCREEN_CYCLES}번 열고 닫은 뒤 힙 덤프를 받아, " +
                "덤프 안의 ${LeakedScreenListener::class.java.simpleName} 인스턴스 수를 레지스트리 수와 나란히 본다."
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(selected = !release, onClick = { release = false }, enabled = !cycling, label = { Text("떠날 때 해제 안 함(누수)", fontSize = 11.sp) })
            FilterChip(selected = release, onClick = { release = true }, enabled = !cycling, label = { Text("onDispose 에서 해제", fontSize = 11.sp) })
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    scope.launch {
                        cycling = true
                        try {
                            repeat(LEAK_SCREEN_CYCLES) { index ->
                                openScreen = index + 1
                                withFrameNanos { }
                                withFrameNanos { }
                                openScreen = null
                                withFrameNanos { }
                                withFrameNanos { }
                            }
                        } finally {
                            openScreen = null
                            cycling = false
                            viewModel.refreshRegistry()
                        }
                    }
                },
                enabled = !cycling && running == null
            ) { Text("작은 화면 ${LEAK_SCREEN_CYCLES}번 열고 닫기", fontSize = 12.sp) }
            OutlinedButton(onClick = { viewModel.clearRegistry() }, enabled = !cycling && running == null) {
                Text("레지스트리 비우기", fontSize = 12.sp)
            }
        }
        openScreen?.let { LeakyScreen(index = it, release = release) }
        Note("레지스트리에 남은 리스너 ${registry}개(앱이 아는 값 · 앱 프로세스가 살아 있는 동안 화면을 나가도 남는다)")

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(selected = gcFirst, onClick = { gcFirst = true }, enabled = running == null, label = { Text("덤프 전 GC 요청", fontSize = 11.sp) })
            FilterChip(selected = !gcFirst, onClick = { gcFirst = false }, enabled = running == null, label = { Text("GC 없이", fontSize = 11.sp) })
        }
        Button(
            onClick = { viewModel.requestHeapDump(gcFirst) },
            enabled = viewModel.supported && running == null && !cycling,
            colors = ButtonDefaults.buttonColors(containerColor = ProfilerBlue)
        ) {
            Text(
                text = when {
                    !viewModel.supported -> "API 35 이상에서만 (이 기기 ${viewModel.apiLevel})"
                    running == "힙 덤프" -> "덤프 · 결과 기다리는 중..."
                    else -> "ProfilingManager 힙 덤프 요청"
                },
                color = Color.White,
                fontSize = 12.sp
            )
        }
        run?.let { r -> Mono(heapDumpText(r)) }

        Button(
            onClick = { viewModel.dumpHprofInApp() },
            enabled = running == null && !cycling,
            colors = ButtonDefaults.buttonColors(containerColor = LegacyOrange)
        ) {
            Text(
                text = if (running == "hprof") "앱 안에서 덤프하는 중..." else "대조: 앱 안 Debug.dumpHprofData",
                color = Color.White,
                fontSize = 12.sp
            )
        }
        hprof?.let { h -> Mono(hprofText(h)) }
        Note(
            "앱 안 hprof 는 수백 MB 를 잠깐 쓰고 크기만 잰 뒤 바로 지운다(남은 공간 2GB 미만이면 실행하지 않음). " +
                "ProfilingManager 결과는 ④ 의 files/profiling 에 남는다."
        )
        Note(
            "실측(API 35 에뮬 debug · release 같음): 누수 5 → 덤프 5 · 해제 0 → 0 · 해제했어도 GC 없이 찍으면 5(아직 수거 안 된 객체). " +
                "logcat 에 perfetto_hprof 'forking for <앱 pid>' 뒤 다른 pid 가 덤프했고, 그동안 메인 스레드의 가장 긴 멈춤(29~48ms)은 " +
                "요청 전 평소 값(16~60ms)과 구분되지 않았다. 파일은 release 20~27MB · debug 105~117MB(debug 힙의 대부분이 HotSwan 의 ASM 객체). " +
                "앱 안 hprof 는 백그라운드 스레드에서 불러도 덤프 내내 메인 스레드가 멈췄다 — API 30 에뮬 release 650ms · 50MB, debug 1.8초 · 305~330MB."
        )
        Note(
            "덤프 한 번 뒤 10분쯤 지난 요청이 3ms 만에 2(앱 한도)로 거절됐다 — 연달아 재려면 ③ 의 명령으로 로컬에서만 한도를 끈다. " +
                "같은 이름의 클래스가 타입 id 둘로 나오기도 해서 개수는 이름으로 모아 센다. 앱 클래스의 정적 필드가 붙잡은 객체는 덤프의 루트에서 " +
                "참조만 따라가면 닿지 않는 것으로 나와(앱 Class 객체가 루트가 아니다), 이 카드는 도달성 대신 GC 뒤 개수로 센다."
        )
    }
}

/** 열려 있는 동안만 컴포지션에 있는 작은 화면 — 들어올 때 등록, [release] 면 떠날 때 해제 */
@Composable
private fun LeakyScreen(index: Int, release: Boolean) {
    DisposableEffect(index) {
        val listener = LeakedScreenListener(index)
        ScreenListenerRegistry.register(listener)
        onDispose {
            if (release) ScreenListenerRegistry.unregister(listener)
        }
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFFE3F2FD), RoundedCornerShape(6.dp))
            .padding(8.dp)
    ) {
        Text("작은 화면 #$index", fontSize = 11.sp, color = ProfilerBlue)
    }
}

private fun heapDumpText(r: HeapDumpRun): String = buildString {
    val o = r.outcome
    appendLine("결과 ${o.errorCode} ${profilingErrorLabel(o.errorCode)} · 요청 → 콜백 ${o.elapsedMs}ms")
    o.filePath?.let { appendLine("파일 ${it.substringAfterLast('/')} · ${mbText(o.fileBytes)}") }
    appendLine("메인 스레드 가장 긴 멈춤 ${r.dumpStallMs}ms (요청 전 ${r.idleStallMs}ms)")
    appendLine("덤프 전 GC ${if (r.gcFirst) "요청함" else "요청 안 함"} · 그때 레지스트리 ${r.registryCount}개")
    val s = r.summary ?: return@buildString
    appendLine()
    appendLine("패킷 ${s.packets} · 힙 그래프 ${s.heapGraphPackets} · 객체 ${s.objects} · 타입 ${s.types} · 루트 ${s.roots}")
    appendLine("파일 읽기 ${r.parseMs}ms")
    val found = s.instancesOf[LEAKED_LISTENER_CLASS] ?: 0
    val verdict = if (found == r.registryCount) "레지스트리와 같음" else "레지스트리 ${r.registryCount}개와 다름 — 아직 수거 안 된 객체가 섞였다"
    appendLine("${LeakedScreenListener::class.java.simpleName} ${found}개 — $verdict")
    appendLine("인스턴스 많은 클래스")
    s.topClasses.forEach { (name, n) -> appendLine("  $n  $name") }
}.trimEnd()

private fun hprofText(h: HprofRun): String = buildString {
    h.error?.let { return "실행 안 함 — $it" }
    appendLine("Debug.dumpHprofData (백그라운드 스레드에서 호출) ${h.durationMs}ms")
    appendLine("메인 스레드 가장 긴 멈춤 ${h.dumpStallMs}ms (호출 전 ${h.idleStallMs}ms)")
    appendLine("파일 ${mbText(h.fileBytes)} — 크기만 재고 지웠다 · 그때 레지스트리 ${h.registryCount}개")
}.trimEnd()

/** 소수 첫째 자리 MB — String.format 의 기본 로캘을 피한다 */
internal fun mbText(bytes: Long): String {
    val tenths = (bytes * 10 + 512 * 1024) / (1024 * 1024)
    return "${tenths / 10}.${tenths % 10}MB"
}

@Composable
private fun TriggerCard(viewModel: ProfilingManagerViewModel) {
    val results by viewModel.triggerResults.collectAsStateWithLifecycle()
    val startInfos by viewModel.startInfos.collectAsStateWithLifecycle()
    val log by viewModel.triggerLog.collectAsStateWithLifecycle()
    val coldArmed by viewModel.coldArmed.collectAsStateWithLifecycle()
    val activity = LocalActivity.current as? ComponentActivity
    val supported = viewModel.triggersSupported
    var cooldownHours by remember { mutableIntStateOf(0) }

    SectionCard(title = "⑥ API 36 — 시스템이 알아서 기록하는 트리거", color = TriggerPurple) {
        Note(
            "앱이 관심 있는 사건을 등록해 두면, 시스템이 상시 돌리는 백그라운드 시스템 트레이스(링 버퍼)를 그 순간 복제해 앱 몫만 남겨 넘겨준다. " +
                "API 36 은 APP_FULLY_DRAWN · ANR 두 가지(android-37 SDK 에는 콜드 스타트 · OOM · 강제 종료 등이 더 있다). " +
                "결과는 요청 콜백이 없어 ④ 의 전역 수신기로만 온다."
        )
        Code(
            "ProfilingTrigger.Builder(ProfilingTrigger.TRIGGER_TYPE_ANR)\n" +
                "    .setRateLimitingPeriodHours(1)   // 트리거마다 쿨다운\n" +
                "    .build()\n" +
                "profilingManager.addProfilingTriggers(listOf(...))  // 앱을 다시 켜도 · 재부팅해도 남는다\n" +
                "profilingManager.removeProfilingTriggersByType(intArrayOf(...))\n" +
                "profilingManager.clearProfilingTriggers()"
        )
        Note(
            "백그라운드 트레이스가 돌고 있지 않으면 사건은 조용히 버려진다. 시스템은 트리거를 등록한 앱이 있을 때 18~30시간마다 " +
                "무작위로 30분짜리 트레이스를 돌린다(AOSP Profiling 모듈 기본값). 로컬에서 보려면 트리거를 등록한 뒤 아래 명령으로 시험 모드를 켠다 " +
                "— 하루짜리 트레이스가 바로 시작되고 시스템 한도를 건너뛴다(트리거 쿨다운은 그대로). " +
                "순서가 중요하다: 등록하기 전에 켜면 트레이스가 시작되지 않고, 그 뒤에 등록해도 시작되지 않는다(실측 — 껐다 다시 켜면 시작)."
        )
        Code(
            "adb shell device_config put profiling_testing \\\n" +
                "    system_triggered_profiling.testing_package_name com.example.composesample\n" +
                "# 끝나면\n" +
                "adb shell device_config delete profiling_testing \\\n" +
                "    system_triggered_profiling.testing_package_name"
        )

        Text("1. 등록", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TriggerPurple)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TRIGGER_COOLDOWN_CHOICES.forEach { hours ->
                FilterChip(
                    selected = cooldownHours == hours,
                    onClick = { cooldownHours = hours },
                    label = { Text("쿨다운 ${hours}시간", fontSize = 11.sp) }
                )
            }
        }
        Button(
            onClick = { viewModel.addTriggers(cooldownHours) },
            enabled = supported,
            colors = ButtonDefaults.buttonColors(containerColor = TriggerPurple)
        ) {
            Text(
                text = if (supported) "APP_FULLY_DRAWN · ANR 등록" else "API 36 이상에서만 (이 기기 ${viewModel.apiLevel})",
                color = Color.White,
                fontSize = 12.sp
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { viewModel.removeFullyDrawnTrigger() }, enabled = supported) {
                Text("APP_FULLY_DRAWN 만 제거", fontSize = 11.sp)
            }
            OutlinedButton(onClick = { viewModel.clearTriggers() }, enabled = supported) {
                Text("모두 제거", fontSize = 11.sp)
            }
        }

        Text("2. 사건 만들기", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TriggerPurple)
        OutlinedButton(
            onClick = {
                val first = activity?.fullyDrawnReporter?.isFullyDrawnReported == false
                activity?.reportFullyDrawn()
                viewModel.noteReportedHere(first)
            },
            enabled = supported && activity != null
        ) { Text("이 화면에서 reportFullyDrawn()", fontSize = 12.sp) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = coldArmed,
                onClick = { viewModel.armColdStart(!coldArmed) },
                enabled = supported,
                label = { Text("다음 콜드 스타트에서 보고", fontSize = 11.sp) }
            )
            OutlinedButton(
                onClick = {
                    // 콜드 스타트를 만들려면 프로세스가 없어야 한다 — 최근 앱에서 밀어도 프로세스는 캐시로 남을 수 있다
                    activity?.finishAffinity()
                    Process.killProcess(Process.myPid())
                },
                enabled = supported && activity != null
            ) { Text("앱 프로세스 끝내기", fontSize = 11.sp) }
        }
        Button(
            onClick = { viewModel.freezeMainThread() },
            enabled = supported,
            colors = ButtonDefaults.buttonColors(containerColor = AnrRed)
        ) {
            Text("ANR 만들기 — 메인 스레드 ${ANR_BLOCK_MS / 1000}초 멈춤", color = Color.White, fontSize = 12.sp)
        }
        Note(
            "클릭은 그 터치 이벤트를 처리하는 도중에 불려, 누른 이벤트 자체가 ${INPUT_DISPATCH_TIMEOUT_MS / 1000}초 안에 끝나지 않아 ANR 이 된다 " +
                "(화면을 더 누를 필요 없음 — 'Waited 5001ms for MotionEvent'). ANR 대화상자에서 '기다리기' 면 이 실행에서, '앱 닫기' 면 " +
                "다음 실행에서 이 화면을 열어 수신기를 등록할 때 결과가 온다. 콜드 스타트 보고는 예약 → 프로세스 끝내기 → 런처에서 다시 실행 → 이 화면 열기."
        )

        Text("3. 받은 트리거 결과", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TriggerPurple)
        Mono(
            if (!supported) "API 36 미만 — 트리거 없음"
            else if (results.isEmpty()) "아직 없음"
            else results.take(4).joinToString("\n\n") { triggerResultText(it) }
        )
        Text("4. 이 앱의 프로세스 시작 기록 (ApplicationStartInfo)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TriggerPurple)
        Mono(
            if (!supported) "API 36 미만"
            else if (startInfos.isEmpty()) "기록 없음"
            else startInfos.joinToString("\n") { startInfoText(it) }
        )
        OutlinedButton(onClick = { viewModel.refreshStartInfo() }, enabled = supported) {
            Text("시작 기록 다시 읽기", fontSize = 11.sp)
        }
        if (log.isNotEmpty()) {
            Mono(log.joinToString("\n") { "+${secondsText(viewModel.sinceOpenedMs(it.atMs))}초  ${it.text}" })
        }
        Note(
            "실측(Pixel 8 API 36 에뮬, Profiling 모듈 360527520, debug · release 같음): 시험 모드 없이는 등록해도 백그라운드 트레이스가 없어 ANR 결과 0. " +
                "시험 모드에서 ANR 은 막기 시작 8.6~17.3초 뒤 결과가 넘어왔다(ANR 선언 5초 + 처리 1~2.6초 + 복제 · 앱 몫 거르기). 읽기 0.3~1.4초. " +
                "파일은 앱 몫 17~20MB(복제 원본 34~37MB — 32MB 링 버퍼가 가득)이고 사건 전 83~197초를 담았다 — 시스템이 바쁠수록 짧다. " +
                "남은 앱 구간은 이 앱 것뿐(다른 앱 0)이고, 방금 끝낸 이 앱의 이전 프로세스 구간도 함께 남았다."
        )
        Note(
            "• 이 화면(WARM 실행)의 reportFullyDrawn — 시스템은 'Fully drawn … +4m3s' 를 기록하지만 결과는 없다. 두 번째 호출은 시스템에 가지 않는다.\n" +
                "• 콜드 스타트의 reportFullyDrawn — 0.4~1.0초 뒤 복제됐고, 그 프로세스에는 수신기가 없어 보관됐다가 이 화면을 열자 0.1초 만에 왔다.\n" +
                "• 쿨다운 1시간 — 두 번째 ANR 은 조용히 버려지고, 같은 트리거를 다시 등록하면 초기화된다.\n" +
                "• APP_FULLY_DRAWN 만 제거 — 콜드 스타트 보고에도 복제 없음, ANR 은 그대로 온다. 모두 제거하면 ANR 도 없음.\n" +
                "• 등록한 적 없는데 제거 — 앱은 아무 일 없고 시스템 서버 로그에만 NullPointerException(oneway 호출).\n" +
                "• ANR 뒤 앱이 죽어도 결과는 보관 → 다음 실행에서 이 화면을 열자 0.5초. 앱을 다시 설치해도 등록은 남았다."
        )
    }
}

private val TRIGGER_COOLDOWN_CHOICES = listOf(0, 1)

private fun triggerResultText(r: TriggerResultRun): String = buildString {
    val o = r.outcome
    appendLine("${triggerTypeLabel(o.triggerType)} · 오류 코드 ${o.errorCode} ${profilingErrorLabel(o.errorCode)}")
    o.errorMessage?.let { appendLine("메시지 $it") }
    if (o.tag.isNotEmpty()) appendLine("태그 ${o.tag}")
    o.filePath?.let { appendLine("파일 ${it.substringAfterLast('/')} · ${mbText(o.fileBytes)}") }
    r.eventAtMs?.let { at ->
        val pidNote = if (r.eventPid == Process.myPid()) "이 프로세스" else "이전 프로세스 pid ${r.eventPid}"
        appendLine("사건 → 시스템이 넘김 ${secondsText(r.receivedAtMs - at)}초 ($pidNote)")
    }
    if (r.parsing) appendLine("파일 읽는 중...")
    r.parseError?.let { appendLine("파일 읽기 실패 $it") }
    val s = r.summary ?: return@buildString
    appendLine("패킷 ${s.packets} · ftrace 사건 ${s.ftraceEvents} · 담긴 구간 ${secondsText(s.spanMs)}초 · 읽기 ${r.parseMs}ms")
    appendLine("앱 트레이스 print ${s.printEvents} · 구간 시작 — 이 앱 ${s.appSlices} · 다른 프로세스 ${s.otherProcesses}개 ${s.otherSlices}")
    TRIGGER_TRACE_MARKERS.forEach { m ->
        val hit = s.markers[m]
        appendLine(
            "  $m " + if (hit == null) "없음" else "${hit.count}회 · 처음 찍힌 뒤 스냅숏 끝까지 ${secondsText(s.markerToEndMs(m) ?: 0)}초"
        )
    }
}.trimEnd()

private fun startInfoText(s: StartInfoRow): String =
    "pid ${s.pid} ${startTypeLabel(s.startType)} · ${startReasonLabel(s.reason)}" +
        (if (s.forceStopped) " · 강제 중지 뒤" else "") +
        " · 첫 프레임 " + (s.firstFrameMs?.let { "${it}ms" } ?: "-") +
        " · FULLY_DRAWN " + (s.fullyDrawnMs?.let { "${it}ms" } ?: "-") +
        if (s.pid == Process.myPid()) "  ← 이 프로세스" else ""

/** 소수 첫째 자리 초 — String.format 의 기본 로캘을 피한다 */
internal fun secondsText(ms: Long): String {
    val tenths = (ms + 50) / 100
    return "${tenths / 10}.${tenths % 10}"
}

@Composable
private fun SummaryCard() {
    SectionCard(title = "정리", color = Color(0xFF2E7D32)) {
        Note(
            "• 레거시 추적은 앱 프로세스에 추적 스레드를 만들고 측정 대상과 같은 프로세스에서 돈다.\n" +
                "• ProfilingManager 는 기록을 시스템에 맡겨 앱 스레드가 늘지 않고, 결과는 앱 몫만 걸러 files/profiling 으로 온다.\n" +
                "• 요청은 거절될 수 있다 — 오류 코드(한도 · 이미 기록 중)를 그대로 기록하고 다시 시도는 시스템 판단에 맡긴다.\n" +
                "• 결과의 Java 프레임 이름으로 '메인 스레드에서 Gson 파싱' 같은 문제를 앱 밖 도구 없이 찾을 수 있다.\n" +
                "• 힙 덤프도 시스템이 앱을 fork 한 복제 프로세스에서 찍어 앱은 잠깐만 멈추고(앱 안 hprof 는 덤프 내내 멈춤), 결과는 값 없는 참조 그래프라 작다. " +
                "아직 수거 안 된 객체도 들어가니 개수를 셀 때는 GC 를 먼저 요청한다.\n" +
                "• API 36 트리거는 사건 순간 상시 돌던 시스템 트레이스를 복제한다 — 트레이스가 없을 때(평소 대부분)의 사건은 버려지고, " +
                "결과는 전역 수신기로만 온다(앱이 죽었으면 다음 등록 때). APP_FULLY_DRAWN 은 콜드 스타트의 보고만 센다.\n" +
                "• 시스템 트레이스는 CancellationSignal 로 앱이 정한 구간만 남길 수 있다 — 취소해도 그때까지 기록한 파일이 온다. " +
                "버퍼를 줄이려면 RING_BUFFER 로(DISCARD 는 차면 결과 파일이 없다).\n" +
                "• 임계값 감시는 연속 조건 · 앱 쿨다운을 순수 함수로 두고, 시스템 한도(앱마다 1시간에 한 번)보다 짧은 쿨다운은 시스템이 먼저 거절한다. " +
                "실패한 결과의 resultFilePath 는 null 이 아니라 '…/filesnull' 이니 오류 코드로 먼저 가른다.\n" +
                "• API 35 타입(ProfilingResult)은 버전 분기 안에서만 다루고, 화면 상태는 앱 데이터 클래스로 옮긴다."
        )
    }
}

// ============================================================================
// 공통 UI — ⑦ ⑧ 카드 파일(ProfilingWatchCards.kt)도 쓴다
// ============================================================================

@Composable
internal fun SectionCard(title: String, color: Color, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(text = title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = color)
            content()
        }
    }
}

@Composable
internal fun Note(text: String) {
    Text(text = text, fontSize = 11.sp, color = Color(0xFF616161), lineHeight = 16.sp)
}

@Composable
internal fun Code(text: String) {
    Text(
        text = text,
        fontSize = 10.sp,
        fontFamily = FontFamily.Monospace,
        color = Color(0xFF263238),
        lineHeight = 14.sp,
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFFF5F5F5), RoundedCornerShape(8.dp))
            .border(1.dp, ProfilerBlue.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
            .padding(10.dp)
    )
}

@Composable
internal fun Mono(text: String) {
    Text(
        text = text,
        fontSize = 10.sp,
        fontFamily = FontFamily.Monospace,
        color = Color(0xFFBBDEFB),
        lineHeight = 15.sp,
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF212121), RoundedCornerShape(8.dp))
            .padding(10.dp)
    )
}
