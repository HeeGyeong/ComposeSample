package com.example.composesample.presentation.example.component.ui.canvas

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.util.Log
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.composesample.BuildConfig
import com.example.composesample.util.component.ValueSlider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * 3D 궤도 로더(#192) 칸들 — ComposeLoadersExampleUI 의 수학 곡선 로더 6종 아래에 붙는다.
 * 계산은 OrbitLoaderLab.kt(단위 테스트 OrbitLoaderLabTest), 그리기는 OrbitLoaderDrawing.kt, ④ 측정기는 OrbitBenchMeter.kt.
 * 출처는 exampleGuide.kt.
 */

private const val ORBIT_TAG = "OrbitLoader"
private val CardBackground = Color(0xFF161B22)
private val TitleColor = Color(0xFFE8E8E8)
private val BodyColor = Color(0xFF9AA4AF)
private val MutedColor = Color(0xFF6E7681)
private val AccentColor = Color(0xFF0EA5E9)
private val GoodColor = Color(0xFF3FB950)
private val BadColor = Color(0xFFF85149)

// ==================== 원문 로더 ====================

/** 원문 OrbitLoader — 점 계산과 그리기는 원문 식 그대로(drawOrbitOriginal) */
@Composable
internal fun OrbitLoader(modifier: Modifier = Modifier, spec: OrbitSpec = OrbitSpec()) {
    val transition = rememberInfiniteTransition(label = "orbit")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(spec.durationMillis, easing = LinearEasing)),
        label = "orbit_p",
    )
    val matrix = remember(spec.tilt) { orbitMatrix(spec.tilt) }
    Canvas(modifier = modifier) {
        drawOrbitOriginal(progress, spec, matrix)
    }
}

// ==================== ①②③ 깊이를 다루는 자리 ====================

/**
 * 같은 로더를 정렬 · 깊이 음영 · 물결 · 기울기를 바꿔 가며 본다. 멈추면 진행률을 손으로 옮기고,
 * ① 그 프레임에서 Matrix.map(Offset) 과 map3 를 나란히, ② 오프스크린 픽셀로 '가까운 점 자리에 먼 점이 그려졌는지'를 센다.
 */
@Composable
internal fun OrbitDepthLabCard() {
    var tilt by remember { mutableFloatStateOf(80f) }
    var sort by remember { mutableStateOf(OrbitSort.DEPTH) }
    var shading by remember { mutableStateOf(true) }
    var bob by remember { mutableStateOf(true) }
    var paused by remember { mutableStateOf(false) }
    var inspect by remember { mutableFloatStateOf(0.1f) }
    var scanning by remember { mutableStateOf(false) }
    var scanResults by remember { mutableStateOf<List<PixelScanResult>>(emptyList()) }
    var scannedWith by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val spec = OrbitSpec(tilt = tilt)

    OrbitCard {
        OrbitTitle("3D 궤도 — 깊이를 다루는 자리")
        OrbitBody(
            "원 위의 점을 rotateX 로 기울이면 화면 아래쪽 반이 앞(z > 0)으로 나옵니다. 원문은 그 z 로 세 가지를 합니다 — " +
                "원근(c / (c − z)로 위치를 나눔) · 크기(가까울수록 크게) · 그리는 순서(z 순 정렬 = 화가 알고리즘). 정렬을 바꾸고, " +
                "멈춘 뒤 진행률을 옮겨 보세요."
        )
        Spacer(modifier = Modifier.height(12.dp))
        OrbitLabStage(spec = spec, sort = sort, shading = shading, bob = bob, paused = paused, inspect = inspect)

        Spacer(modifier = Modifier.height(10.dp))
        OrbitLabel("그리는 순서")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            OrbitSort.entries.forEach { option ->
                OrbitChip(label = option.label, selected = sort == option, onClick = { sort = option })
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            OrbitChip(label = "깊이 음영", selected = shading, onClick = { shading = !shading })
            OrbitChip(label = "위아래 물결", selected = bob, onClick = { bob = !bob })
            OrbitChip(label = if (paused) "멈춤 — 누르면 재생" else "멈추기", selected = paused, onClick = { paused = !paused })
        }
        Spacer(modifier = Modifier.height(8.dp))
        OrbitCode("List(32) { … }${sort.code}")

        OrbitSlider(
            label = "기울기 rotateX(${tilt.toInt()}°)",
            value = tilt,
            range = 0f..90f,
            onValueChange = { tilt = it.toInt().toFloat() },
        )
        if (paused) {
            OrbitSlider(
                label = "진행률 " + "%.3f".format(Locale.ROOT, inspect),
                value = inspect,
                range = 0f..1f,
                onValueChange = { inspect = it },
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        OrbitMapReadout(spec = spec, inspect = inspect, bob = bob, sort = sort, paused = paused)

        Spacer(modifier = Modifier.height(12.dp))
        OrbitLabel("② 그린 픽셀로 확인 — 기울기 ${tilt.toInt()}° · 물결 ${if (bob) "켬" else "끔"}")
        OrbitBody(
            "오프스크린에 점마다 다른 단색으로(안티에일리어싱 없이) 그린 뒤 픽셀을 읽어, 더 가까운 점이 확실히 덮는 자리에 더 먼 점의 색이 " +
                "있는지 셉니다. 진행률 0~1 을 120프레임으로 나눠 정렬 세 가지를 모두 봅니다(240×240px)."
        )
        Spacer(modifier = Modifier.height(6.dp))
        OrbitChip(
            label = if (scanning) "세는 중…" else "픽셀로 세기",
            selected = scanning,
            onClick = {
                if (scanning) return@OrbitChip
                scanning = true
                val scanSpec = spec
                val scanBob = bob
                scope.launch {
                    try {
                        val started = System.nanoTime()
                        val results = withContext(Dispatchers.Default) { scanOrbitPixels(scanSpec, scanBob) }
                        val millis = (System.nanoTime() - started) / 1_000_000L
                        results.forEach { Log.i(ORBIT_TAG, it.probeLine(scanSpec.tilt, scanBob)) }
                        scanResults = results
                        scannedWith = "기울기 ${scanSpec.tilt.toInt()}° · 물결 ${if (scanBob) "켬" else "끔"} · ${millis}ms"
                    } finally {
                        scanning = false
                    }
                }
            },
        )
        if (scanResults.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            OrbitSmall(scannedWith)
            scanResults.forEach { result ->
                val ok = result.wrongPixels == 0L
                Text(
                    text = "${if (ok) "✓" else "✗"} ${result.sort.label}: 틀린 픽셀 ${result.wrongPixels} · 틀린 프레임 " +
                        "${result.framesWithWrong}/${result.frames} · 겹친 픽셀 ${result.overlapPixels} · 순서가 틀린 겹친 쌍 ${result.wrongPairs}",
                    color = if (ok) GoodColor else BadColor,
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    modifier = Modifier.padding(top = 3.dp),
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        OrbitSmall(
            "실측(Pixel 8 API 36 에뮬, debug · release 같은 값 — 기울기 80°): 겹친 픽셀 18,752 중 z 순 0 · 화면 y 순 15,256(92/120 프레임) · " +
                "정렬 안 함 16,336(110/120). 물결을 끄면 화면 y 순도 0 이고(화면 y 와 z 가 둘 다 y 의 증가 함수), 정렬 안 함은 120/120 프레임. " +
                "'아래쪽이 가깝다'는 짐작은 물결(±0.2·반지름)이 궤도 높이(반지름·cos 80° ≈ 0.17)보다 커지는 순간 깨집니다."
        )

        Spacer(modifier = Modifier.height(12.dp))
        OrbitLabel("③ 깊이 음영")
        OrbitBody(
            "점 하나에 원 세 개를 겹칩니다 — 바탕색 · 그림자(궤도 중심 쪽으로 비킨 검정 방사형, 멀수록 진함) · 확산광(바깥쪽으로 비킨 보라). " +
                "가까움 = (z + depth) / 2·depth 로 늘 0~1 전 범위를 쓰므로, 기울기를 1° 만 줘도 점 크기는 거의 같은데 위쪽 반이 거의 검게 됩니다. " +
                "기울기 0 이면 depth 가 0 이 되어 0/0 = NaN — coerceIn 은 NaN 을 그대로 두고, sRGB Color 는 NaN 알파를 0 으로 만들어 " +
                "크래시 없이 그림자 겹만 사라집니다(0° · 1° 를 번갈아 보세요). 음영이 0° 근처에서 끊기는 것은 원문 식 그대로입니다."
        )
    }
}

@Composable
private fun OrbitLabStage(spec: OrbitSpec, sort: OrbitSort, shading: Boolean, bob: Boolean, paused: Boolean, inspect: Float) {
    val transition = rememberInfiniteTransition(label = "orbit_lab")
    val progress = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(spec.durationMillis, easing = LinearEasing)),
        label = "orbit_lab_p",
    )
    val matrix = remember(spec.tilt) { orbitMatrix(spec.tilt) }
    val frame = remember { OrbitFrame() }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color.Black),
        contentAlignment = Alignment.Center,
    ) {
        // 자기 레이어 — 매 프레임 그리기 무효화가 카드의 글 · 칩까지 다시 기록하지 않게(#182)
        Canvas(
            modifier = Modifier
                .padding(8.dp)
                .size(220.dp)
                .graphicsLayer()
        ) {
            val p = if (paused) inspect else progress.value
            frame.update(p, spec, matrix, size.minDimension, sort, bob)
            drawOrbitFrame(frame, shading, brushes = null)
        }
    }
}

/** ① 멈춘 프레임(진행률 슬라이더)에서 가장 가까운 점 · 가장 먼 점을 두 함수에 넣어 본다 */
@Composable
private fun OrbitMapReadout(spec: OrbitSpec, inspect: Float, bob: Boolean, sort: OrbitSort, paused: Boolean) {
    val matrix = remember(spec.tilt) { orbitMatrix(spec.tilt) }
    val frame = remember(spec.tilt, inspect, bob, sort) {
        OrbitFrame().apply { update(inspect, spec, matrix, 250f, sort, bob) }
    }
    val byDepth = remember(spec.tilt, inspect, bob) {
        OrbitFrame().apply { update(inspect, spec, matrix, 250f, OrbitSort.DEPTH, bob) }
    }
    val nearest = byDepth.order[byDepth.count - 1]
    val farthest = byDepth.order[0]

    OrbitLabel("① Matrix.map(Offset) 은 z 를 돌려주지 않는다 — 진행률 " + "%.3f".format(Locale.ROOT, inspect))
    OrbitBody(
        "map(point: Offset) 은 행렬의 행 0 · 1 · 3 만 읽습니다 — 입력 z 를 0 으로 두고 x · y 만 돌려주며(w 로 나눔), z 가 나오는 열은 계산하지 않습니다. " +
            "그래서 원문은 values 로 map3 를 직접 씁니다. 반지름 1 인 원 위의 점:"
    )
    listOf(nearest to "가장 가까움", farthest to "가장 멂").forEach { (index, name) ->
        val r = mapReadout(matrix, index, inspect, spec)
        OrbitCode(
            "점 #$index ($name)\n" +
                "map(Offset)  → (${f3(r.mapX)}, ${f3(r.mapY)})\n" +
                "map3(x,y,0)  → (${f3(r.map3X)}, ${f3(r.map3Y)}, z ${f3(r.map3Z)})\n" +
                "y·sin(${spec.tilt.toInt()}°)   →  z ${f3(r.zFromY)}"
        )
        Spacer(modifier = Modifier.height(4.dp))
    }
    OrbitSmall(
        "x · y 는 두 함수가 같고(기울기만 넣은 행렬은 w = 1), z 는 map3 에만 있습니다. 회전이 rotateX 하나뿐이면 z = y·sin(tilt) 로도 " +
            "구해지지만, 회전을 더 섞으면 그 지름길이 없어집니다."
    )
    Spacer(modifier = Modifier.height(4.dp))
    val pairs = wrongOrderPairs(frame)
    Text(
        text = if (paused) {
            "이 프레임(${sort.label}): 순서가 틀린 겹친 쌍 $pairs"
        } else {
            "멈추면 이 프레임의 '순서가 틀린 겹친 쌍'을 셉니다(지금 진행률 기준 ${sort.label}: $pairs)"
        },
        color = if (pairs == 0) GoodColor else BadColor,
        fontSize = 11.sp,
        lineHeight = 15.sp,
    )
}

// ==================== ④ 프레임마다 새로 만드는 것 ====================

/**
 * 같은 그림을 세 가지로 그려 2초 창씩 번갈아 잰다(변형 3 × 라운드 3, 약 28초). 스테이지의 Canvas 는 자기 graphicsLayer 를 가져
 * 다시 기록이 로더 안에서 멈춘다. 재는 동안 카드를 건드리면(스크롤 · 탭) 그 창은 빼고 중앙값을 낸다.
 */
@Composable
internal fun OrbitBenchCard() {
    val view = LocalView.current
    val window = remember(view) { view.context.findOrbitActivity()?.window }
    val meter = remember(window) { window?.let { OrbitBenchMeter(it) } }
    DisposableEffect(meter) {
        onDispose { meter?.close() }
    }
    val samples = remember { OrbitDrawSamples() }
    var load by remember { mutableStateOf(OrbitBenchLoad.TWELVE) }
    var variant by remember { mutableStateOf(OrbitVariant.ORIGINAL) }
    var measuring by remember { mutableStateOf(false) }
    var progressText by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<Map<OrbitBenchLoad, List<OrbitBenchRow>>>(emptyMap()) }
    val scope = rememberCoroutineScope()

    OrbitCard(
        modifier = Modifier.pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    awaitPointerEvent(PointerEventPass.Initial)
                    samples.touched = true
                }
            }
        }
    ) {
        OrbitTitle("④ 프레임마다 새로 만드는 것 — 재 보기")
        OrbitBody(
            "원문 Canvas 람다는 프레임마다 List(32) · Point3 64개(map3 + copy) · sortedBy 복사본 · Brush.radialGradient 64개(색 목록 포함)를 " +
                "새로 만듭니다. 브러시는 처음 칠할 때 셰이더(TransformShader · 색 배열 · 플랫폼 RadialGradient)까지 만듭니다. " +
                "같은 그림을 세 가지로 그려 번갈아 잽니다."
        )
        Spacer(modifier = Modifier.height(6.dp))
        OrbitVariant.entries.forEach { option ->
            OrbitSmall("• ${option.label} — ${option.detail}")
        }
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            OrbitBenchLoad.entries.forEach { option ->
                OrbitChip(label = option.label, selected = load == option, onClick = { if (!measuring) load = option })
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        OrbitSmall(
            "빌드: ${if (BuildConfig.DEBUG) "debug — 시간은 참고만(release 에서 재세요)" else "release"} · API ${Build.VERSION.SDK_INT}"
        )
        Spacer(modifier = Modifier.height(6.dp))
        OrbitChip(
            label = when {
                meter == null -> "창을 찾지 못해 잴 수 없음"
                measuring -> progressText
                else -> "${load.label} — 세 가지 번갈아 재기(약 28초)"
            },
            selected = measuring,
            onClick = {
                val activeMeter = meter ?: return@OrbitChip
                if (measuring) return@OrbitChip
                measuring = true
                val measuredLoad = load
                scope.launch {
                    try {
                        val windows = mutableListOf<OrbitBenchWindow>()
                        val total = ORBIT_BENCH_ROUNDS * OrbitVariant.entries.size
                        for (round in 1..ORBIT_BENCH_ROUNDS) {
                            OrbitVariant.entries.forEach { option ->
                                variant = option
                                progressText = "재는 중 ${windows.size + 1}/$total — ${option.label} (화면을 건드리지 마세요)"
                                val window = activeMeter.measure(option, measuredLoad, round, samples)
                                Log.i(ORBIT_TAG, window.probeLine())
                                windows += window
                            }
                        }
                        // 결과는 모든 창이 끝난 뒤 한 번에 — 창 사이에 표가 자라면 뒤 변형일수록 다시 기록할 내용이 많아진다
                        results = results + (measuredLoad to summarizeBench(windows))
                    } finally {
                        measuring = false
                    }
                }
            },
        )
        if (measuring) {
            Spacer(modifier = Modifier.height(10.dp))
            OrbitBenchStage(variant = variant, load = load, samples = samples)
        }
        OrbitBenchLoad.entries.forEach { measuredLoad ->
            results[measuredLoad]?.let { rows -> OrbitBenchResults(load = measuredLoad, rows = rows) }
        }
        Spacer(modifier = Modifier.height(10.dp))
        OrbitSmall(
            "release 실측(Pixel 8 API 36 에뮬 · 소프트웨어 GPU, 2초 창 × 3라운드를 두 번): 로더 12개 — 로더 하나 그리기 원문 42~48µs · " +
                "배열 40~69µs(중앙 44) · 재사용 18~23µs, UI 기록 0.63~0.78 · 0.58~1.29 · 0.29~0.34ms, 할당 프레임당 약 348 · 284 · 2KB 이하, " +
                "GC 2초에 4 · 2~3 · 0회. 로더 1개 — 83~178 · 89~159 · 36~39µs, 할당 약 30 · 26 · 2KB 이하. 프레임 수는 세 가지가 같았습니다" +
                "(12개 85~90 · 1개 95~108 — 이 에뮬은 RenderThread 명령 8~10ms 가 프레임을 정한다)."
        )
        Spacer(modifier = Modifier.height(4.dp))
        OrbitSmall(
            "→ 할당의 약 80% 는 브러시입니다(로더 하나 · 한 프레임 약 29KB 중 24KB — 브러시 하나에 약 370B). 점 객체(List · Point3 · " +
                "sortedBy 복사본 — 비교자는 비교마다 Float 를 두 번 박싱한다)는 약 5KB 이고, 그것만 없애면 시간은 거의 그대로입니다. " +
                "브러시를 재사용하면 그리기 시간 절반 · 할당 0 · GC 0 이지만, 이 기기에서 프레임 수 차이는 없었습니다. debug 는 같은 측정이 " +
                "로더 하나 140~680µs 로 5~14배 느려 숫자를 비교에 쓰지 않습니다."
        )
    }
}

@Composable
private fun OrbitBenchStage(variant: OrbitVariant, load: OrbitBenchLoad, samples: OrbitDrawSamples) {
    val transition = rememberInfiniteTransition(label = "orbit_bench")
    val progress = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(OrbitSpec().durationMillis, easing = LinearEasing)),
        label = "orbit_bench_p",
    )
    val cell: Dp = if (load.loaders == 1) 160.dp else 64.dp
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color.Black)
            .padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        repeat(load.loaders) {
            OrbitBenchLoader(variant = variant, progress = progress, samples = samples, cell = cell)
        }
    }
}

@Composable
private fun OrbitBenchLoader(variant: OrbitVariant, progress: State<Float>, samples: OrbitDrawSamples, cell: Dp) {
    val spec = remember { OrbitSpec() }
    val matrix = remember { orbitMatrix(spec.tilt) }
    val frame = remember { OrbitFrame() }
    val brushes = remember { OrbitBrushCache() }
    Canvas(
        modifier = Modifier
            .size(cell)
            .graphicsLayer()
    ) {
        val p = progress.value
        val started = System.nanoTime()
        when (variant) {
            OrbitVariant.ORIGINAL -> drawOrbitOriginal(p, spec, matrix)
            OrbitVariant.ARRAYS -> {
                frame.update(p, spec, matrix, size.minDimension, OrbitSort.DEPTH)
                drawOrbitFrame(frame, shading = true, brushes = null)
            }
            OrbitVariant.CACHED_BRUSH -> {
                frame.update(p, spec, matrix, size.minDimension, OrbitSort.DEPTH)
                drawOrbitFrame(frame, shading = true, brushes = brushes)
            }
        }
        samples.record(System.nanoTime() - started)
    }
}

@Composable
private fun OrbitBenchResults(load: OrbitBenchLoad, rows: List<OrbitBenchRow>) {
    Spacer(modifier = Modifier.height(10.dp))
    OrbitLabel("${load.label} — 2초 창 ${ORBIT_BENCH_ROUNDS}회의 중앙값")
    rows.forEach { row ->
        Text(
            text = "${row.variant.label}: 로더 하나 그리기 ${row.drawLambdaMicros?.let { "%.0f".format(Locale.ROOT, it) } ?: "—"}µs · " +
                "UI 기록 ${row.recordMillis?.let { "%.2f".format(Locale.ROOT, it) } ?: "—"}ms · " +
                "RenderThread 명령 ${row.commandMillis?.let { "%.2f".format(Locale.ROOT, it) } ?: "—"}ms · " +
                "할당 ${row.allocatedKbPerFrame?.let { "%.1f".format(Locale.ROOT, it) } ?: "—"}KB/프레임 · " +
                "GC ${row.gcPerWindow?.let { "%.0f".format(Locale.ROOT, it) } ?: "—"}회/창" +
                (if (row.windows < ORBIT_BENCH_ROUNDS) " (창 ${row.windows}개 — 건드린 창 뺌)" else ""),
            color = BodyColor,
            fontSize = 11.sp,
            lineHeight = 15.sp,
            modifier = Modifier.padding(top = 3.dp),
        )
    }
    OrbitSmall("할당은 앱 전체 값(애니메이션 · 측정 자체 포함)이라 변형끼리의 차이를 봅니다.")
}

// ==================== 공통 조각 ====================

@Composable
private fun OrbitCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = CardBackground),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) { content() }
    }
}

@Composable
private fun OrbitTitle(text: String) {
    Text(text = text, color = TitleColor, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    Spacer(modifier = Modifier.height(6.dp))
}

@Composable
private fun OrbitLabel(text: String) {
    Text(text = text, color = TitleColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    Spacer(modifier = Modifier.height(4.dp))
}

@Composable
private fun OrbitBody(text: String) {
    Text(text = text, color = BodyColor, fontSize = 12.sp, lineHeight = 18.sp)
}

@Composable
private fun OrbitSmall(text: String) {
    Text(text = text, color = MutedColor, fontSize = 11.sp, lineHeight = 15.sp)
}

@Composable
private fun OrbitCode(code: String) {
    Text(
        text = code,
        fontSize = 11.sp,
        fontFamily = FontFamily.Monospace,
        color = Color(0xFFC9D1D9),
        lineHeight = 16.sp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFF0D1117))
            .padding(8.dp),
    )
}

@Composable
private fun OrbitChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) AccentColor else Color(0xFF21262D))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            color = if (selected) Color.White else Color(0xFFC9D1D9),
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun OrbitSlider(label: String, value: Float, range: ClosedFloatingPointRange<Float>, onValueChange: (Float) -> Unit) {
    Spacer(modifier = Modifier.height(6.dp))
    OrbitSmall(label)
    ValueSlider(
        value = value,
        onValueChange = onValueChange,
        valueRange = range,
        colors = SliderDefaults.colors(
            thumbColor = AccentColor,
            activeTrackColor = AccentColor,
            inactiveTrackColor = AccentColor.copy(alpha = 0.3f),
        ),
    )
}

private fun f3(value: Float): String = "%.3f".format(Locale.ROOT, value)

private tailrec fun Context.findOrbitActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findOrbitActivity()
    else -> null
}
