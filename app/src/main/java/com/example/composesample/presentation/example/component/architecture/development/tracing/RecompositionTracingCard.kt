package com.example.composesample.presentation.example.component.architecture.development.tracing

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.IntState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.composesample.presentation.example.component.architecture.development.tracing.RecompositionTracingNames as Names
import org.koin.compose.viewmodel.koinViewModel

private val CauseIndigo = Color(0xFF3949AB)

/** 리컴포지션 원인 트레이싱(runtime-tracing 1.13, #190) — 어느 줄의 쓰기가 어느 리컴포지션을 불렀는지 Perfetto 파일에서 읽는다 */
@Composable
internal fun RecompositionTracingCard() {
    val viewModel: RecompositionTracingViewModel = koinViewModel()
    val status by viewModel.status.collectAsStateWithLifecycle()
    val log by viewModel.log.collectAsStateWithLifecycle()
    val result by viewModel.result.collectAsStateWithLifecycle()
    val costs by viewModel.costs.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val packageName = LocalContext.current.packageName

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "실동작 — 리컴포지션 원인 트레이싱(runtime-tracing 1.13)",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = CauseIndigo
            )
            CauseNote(
                "Compose 1.13 의 RecompositionTracer 는 컴포지션에 닿는 상태 읽기 · 쓰기마다 상태 문자열과 스택을 남기고, " +
                    "쓰기와 그 쓰기가 연 리컴포지션 그룹을 flow id 로 잇는다. 기록처는 in-process Perfetto 파일(tracing-wire 의 전역 Tracer) — " +
                    "리컴포지션 추적을 켜도 그 파일의 범주 androidx.compose 가 켜져 있어야 실제로 남는다."
            )

            CauseMono(
                "이 빌드: " + (if (status.hasLibrary) "runtime-tracing 있음(debug)" else "runtime-tracing 없음 — debugImplementation 이라 release 엔 없다") +
                    "\n준비: " + (if (status.prepared) "됨" else "안 됨") +
                    " · 전역 Tracer " + (if (status.globalIsStub) "스텁" else "설정됨") +
                    " · 범주 ${Names.COMPOSE_CATEGORY} " + (if (status.categoryOn) "켜짐" else "꺼짐") +
                    "\n리컴포지션 추적(저장): " + Names.componentStateLabel(status.recomposeState) +
                    "\nin-process 추적(저장): " + Names.componentStateLabel(status.profilerState) +
                    "\nno_backup/${Names.TRACES_DIR}: 파일 ${status.traceFiles}개 · ${status.traceBytes}바이트"
            )

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CauseButton("① 준비", enabled = status.hasLibrary && !status.prepared) { viewModel.prepare() }
                CauseButton("② 리컴포지션 추적 켜기", enabled = status.hasLibrary) { viewModel.setRecompositionTracing(true) }
                CauseButton("끄기", enabled = status.hasLibrary) { viewModel.setRecompositionTracing(false) }
                CauseButton("상태 새로고침") { viewModel.refresh() }
            }
            CauseNote("③ in-process 추적 켜기 · 끄기는 android.permission.DUMP 가 걸린 리시버라 앱이 보낼 수 없다 — 셸(adb)에서:")
            CauseCode(
                "adb shell am broadcast -a ${Names.ACTION_PROFILER_START} \\\n" +
                    "  $packageName/${Names.PROFILER_RECEIVER}\n" +
                    "adb shell am broadcast -a ${Names.ACTION_PROFILER_STOP} \\\n" +
                    "  $packageName/${Names.PROFILER_RECEIVER}\n" +
                    "// 리컴포지션 추적을 셸에서 켤 때(문서의 방법)\n" +
                    "adb shell am broadcast -a ${Names.ACTION_START_RECOMPOSE} \\\n" +
                    "  $packageName/${Names.RECOMPOSE_RECEIVER}"
            )

            Text(text = "④ 쓰기 데모 — 같은 일을 하는 두 함수", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = CauseIndigo)
            CauseReaders(a = viewModel.stateA, b = viewModel.stateB)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CauseButton("A 쓰기 — HotSwan 해석") { InterpretedCauseWriter.bump(viewModel.stateA) }
                CauseButton("B 쓰기 — HotSwan 제외") { ExcludedCauseWriter.bump(viewModel.stateB) }
            }
            CauseCode(
                "object InterpretedCauseWriter { fun bump(s: MutableIntState) { s.intValue += 1 } }\n" +
                    "object ExcludedCauseWriter    { fun bump(s: MutableIntState) { s.intValue += 1 } }\n" +
                    "// app/build.gradle: hotSwanCompiler { exclude(\"…ExcludedCauseWriter\") }"
            )

            CauseButton(if (busy) "읽는 중..." else "⑤ flush 하고 원인 읽기", enabled = status.prepared && !busy) { viewModel.flushAndRead() }
            if (result.isNotEmpty()) CauseMono(result.joinToString("\n"))

            Text(text = "⑥ 읽기 비용 — 상태 51개를 읽는 컴포저블을 30프레임 다시 그리기", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = CauseIndigo)
            ReadCostSection(viewModel)
            if (costs.isNotEmpty()) CauseMono(costs.joinToString("\n"))

            MeasuredNotes()

            if (log.isNotEmpty()) CauseMono("기록 (최신이 위)\n" + log.joinToString("\n"))
        }
    }
}

/** 실측 기록 — Pixel 8 API 36 에뮬레이터 · debug(2026-12-10) */
@Composable
private fun MeasuredNotes() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFFFFF8E1), RoundedCornerShape(8.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(text = "실측 — Pixel 8 API 36 에뮬 · debug", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF8D6E00))
        CauseNote(
            "시작 초기화: runtime-tracing 만 넣으면 세 번 실행 → no_backup/perfetto_traces 에 0바이트 파일 3개. " +
                "ComposeTracingInitializer 가 dependencies() 에서 #124 때 뺀 ConnectedProfilerTracingInitializer 를 다시 부른다. " +
                "debug 매니페스트에서 ComposeTracingInitializer 를 빼자 세 번 실행 → 0개. 대가: 이 앱은 카드를 열기 전까지 기록이 없다 — " +
                "켜 둔 채 다시 시작하면 시작 때는 파일이 생기지 않고, 카드를 열 때 새 파일로 이어진다."
        )
        CauseNote(
            "원인 잇기: A 를 쓰면 쓰기마다 다시 그린 그룹 2개 = CauseReaderA · CauseReaderAB, B 를 쓰면 CauseReaderB · CauseReaderAB. " +
                "그룹 BEGIN 의 flow id 에 그 쓰기의 flow id 가 들어 있다. 그 상태를 읽지 않은 리더는 목록에 없다."
        )
        CauseNote(
            "쓴 줄: HotSwan 이 해석하는 함수(A)에서 쓰면 스택 83프레임 중 인터프리터 프레임 17개 · 앱 프레임 0개 — 어느 줄인지 알 수 없다. " +
                "hotSwanCompiler 에서 제외한 함수(B)는 bump(RecompositionCauseWriters.kt:20) 로 남는다. " +
                "debug 에서 원인 줄을 보려면 그 파일을 제외하거나 HotSwan 없는 빌드로 잰다."
        )
        CauseNote(
            "읽기 비용(상태 51개 · 30프레임 중앙값, 조합마다 2~4번): 둘 다 꺼짐 0.03~0.07ms · 리컴포지션 추적만 0.03~0.06ms · " +
                "범주만 0.03~0.10ms · 둘 다 2.86~4.46ms — 나머지 세 조합의 수십 배. 범주가 꺼져 있으면 리스너가 바로 돌아가 " +
                "리컴포지션 추적만 켜 둔 비용은 거의 없다. 둘 다 켠 채로 성능을 재면 이 비용이 그대로 섞인다."
        )
        CauseNote(
            "파일: 둘 다 켜면 비용 재기 한 번(읽기 약 2,100개)에 +5.8MB — 읽기 하나에 약 2.7KB(스택). 범주만 켜면 읽기 · 쓰기는 0 이고 " +
                "컴포저블 함수 구간만 쌓여 같은 측정에 +50KB(이벤트 평균 72바이트). 둘 다 켠 채 카드를 1분쯤 쓰면 19MB. " +
                "옛 파일은 adb START 가 지우기 전까지 남는다(열려 있는 파일은 남김). 앱 안 파서와 꺼낸 파일을 읽은 독립 파이썬 파서의 " +
                "이벤트 · 읽기 · 쓰기 · 그룹 수가 같았다(20.7MB · 이벤트 16,953)."
        )
        CauseNote(
            "켜 둔 상태는 리시버 컴포넌트의 활성 여부로 저장된다. 앱 업데이트(install -r) 뒤에도 남고, 앱을 지우면 사라진다. " +
                "RecompositionTracingReceiver 는 exported · 권한 없음이라 다른 앱도 추적을 켤 수 있다 — 그래서 debugImplementation 으로만 넣었다."
        )
    }
}

@Composable
private fun CauseReaders(a: IntState, b: IntState) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFFE8EAF6), RoundedCornerShape(8.dp))
            .padding(10.dp)
    ) {
        CauseReaderA(a)
        CauseReaderB(b)
        CauseReaderAB(a, b)
    }
}

@Composable
private fun CauseReaderA(a: IntState) {
    Text(text = "CauseReaderA — A = ${a.intValue}", fontSize = 11.sp, fontFamily = FontFamily.Monospace)
}

@Composable
private fun CauseReaderB(b: IntState) {
    Text(text = "CauseReaderB — B = ${b.intValue}", fontSize = 11.sp, fontFamily = FontFamily.Monospace)
}

@Composable
private fun CauseReaderAB(a: IntState, b: IntState) {
    Text(text = "CauseReaderAB — A + B = ${a.intValue + b.intValue}", fontSize = 11.sp, fontFamily = FontFamily.Monospace)
}

@Composable
private fun ReadCostSection(viewModel: RecompositionTracingViewModel) {
    val trigger = remember { mutableIntStateOf(0) }
    val probeStates = remember { List(50) { mutableIntStateOf(it) } }
    val samples = remember { mutableListOf<Long>() }
    var measuring by remember { mutableStateOf(false) }

    ReadCostProbe(trigger = trigger, states = probeStates, samples = samples)
    CauseButton(if (measuring) "재는 중..." else "읽기 비용 재기", enabled = !measuring) { measuring = true }

    LaunchedEffect(measuring) {
        if (!measuring) return@LaunchedEffect
        viewModel.refresh()
        val label = viewModel.costLabel()
        samples.clear()
        // 프레임마다 트리거를 바꿔 프로브가 한 번씩 다시 그려지게 한다(첫 표본은 버림)
        repeat(31) {
            trigger.intValue += 1
            withFrameNanos { }
        }
        viewModel.recordCost(label, samples.drop(1))
        measuring = false
    }
}

@Composable
private fun CauseButton(label: String, enabled: Boolean = true, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        colors = ButtonDefaults.buttonColors(containerColor = CauseIndigo)
    ) {
        Text(text = label, color = Color.White, fontSize = 12.sp)
    }
}

@Composable
private fun CauseNote(text: String) {
    Text(text = text, fontSize = 11.sp, color = Color(0xFF616161), lineHeight = 16.sp)
}

@Composable
private fun CauseCode(text: String) {
    Text(
        text = text,
        fontSize = 10.sp,
        fontFamily = FontFamily.Monospace,
        color = Color(0xFF263238),
        lineHeight = 14.sp,
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFFF5F5F5), RoundedCornerShape(8.dp))
            .border(1.dp, CauseIndigo.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
            .padding(10.dp)
    )
}

@Composable
private fun CauseMono(text: String) {
    Text(
        text = text,
        fontSize = 10.sp,
        fontFamily = FontFamily.Monospace,
        color = Color(0xFFC5CAE9),
        lineHeight = 15.sp,
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF212121), RoundedCornerShape(8.dp))
            .padding(10.dp)
    )
}
