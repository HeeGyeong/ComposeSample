package com.example.composesample.presentation.example.component.ui.shader

import android.os.Build
import androidx.activity.compose.LocalActivity
import androidx.annotation.RequiresApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.asComposeColorFilter
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.createBitmap
import com.example.composesample.presentation.example.component.ui.graphics.MeasuredBounds
import com.example.composesample.presentation.example.component.ui.graphics.WindowCapture
import com.example.composesample.presentation.example.component.ui.graphics.measured
import com.example.composesample.presentation.example.component.ui.graphics.pixelCopyAvailable
import com.example.composesample.util.component.ValueSlider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.roundToInt
import android.graphics.Paint as AndroidPaint
import android.graphics.RenderEffect as AndroidRenderEffect

/**
 * #180 — RuntimeColorFilter(API 36) 카드 다섯 장. AgslShaderTuningExampleUI 의 LazyColumn 아래에 붙는다.
 * ① 기본(Image(colorFilter =)) ② 입력은 프리멀티플라이드 ③ 하위 트리에 걸기(saveLayer) ④ 같은 필터를 다시 넣기(원문의 Skia 함정)
 * ⑤ AGSL 문자열은 한 번만 파싱. 원문: Arda Kazancı(Android Weekly #753 — exampleGuide.kt).
 */
@RequiresApi(Build.VERSION_CODES.BAKLAVA)
internal fun LazyListScope.runtimeColorFilterItems() {
    item { BasicCard() }
    item { PremultipliedCard() }
    item { SubtreeCard() }
    item { ReassignCard() }
    item { ParseCostCard() }
}

/** API 33~35 — 위의 RuntimeShader 카드는 되지만 RuntimeColorFilter 는 없다 */
@Composable
internal fun RuntimeColorFilterUnavailableCard() {
    RcfCard(title = "RuntimeColorFilter (API 36) — 이 기기에서는 없음", color = Color(0xFF757575)) {
        RcfText(
            "AGSL 로 픽셀 색을 받아 바꾸는 RuntimeColorFilter 는 Android 16(API 36) 부터다. 이 기기는 API ${Build.VERSION.SDK_INT} 라 " +
                "카드 다섯 장(기본 · 프리멀티플라이드 입력 · 하위 트리 · 같은 필터 다시 넣기 · 파싱 비용)을 숨겼다. " +
                "그 전의 색 필터는 고정된 식(4×5 ColorMatrix · Lighting 곱하기/더하기 · 블렌드 모드)뿐이었다."
        )
    }
}

private val GradeColor = Color(0xFF6A1B9A)

@RequiresApi(Build.VERSION_CODES.BAKLAVA)
private fun grayBitmap() = createBitmap(4, 4).apply { eraseColor(RuntimeColorFilterApi36.GRAY) }.asImageBitmap()

// ==================== ① 기본 ====================

@RequiresApi(Build.VERSION_CODES.BAKLAVA)
@Composable
private fun BasicCard() {
    val pattern = remember { RuntimeColorFilterApi36.testPattern(480, 200) }
    val image = remember(pattern) { pattern.asImageBitmap() }
    // 값마다 필터 하나 — 유니폼을 바꾸지 않으니 ④ 의 함정과 무관하다
    val filters = remember {
        runCatching {
            listOf(0.5f, 1f).map { RuntimeColorFilterApi36.create(RuntimeColorFilterApi36.GRADE_AGSL, it).asComposeColorFilter() }
        }
    }
    // 9만 6천 픽셀 루프 · 소프트웨어 그리기는 메인 스레드 밖에서(느린 기기에서 첫 컴포지션이 막히지 않게)
    val mirror by produceState<ImageBitmap?>(null, pattern) {
        value = withContext(Dispatchers.Default) { RuntimeColorFilterApi36.cpuMirror(pattern, 1f).asImageBitmap() }
    }
    val check by produceState<Result<RuntimeColorFilterApi36.MirrorCheck>?>(null, pattern) {
        value = withContext(Dispatchers.Default) { runCatching { RuntimeColorFilterApi36.softwareVsMirror(pattern, 1f) } }
    }

    RcfCard(title = "① RuntimeColorFilter — 픽셀마다 색을 받아 바꾸는 AGSL 색 필터", color = GradeColor) {
        RcfText(
            "RuntimeShader 는 좌표(x, y)로 색을 만든다. RuntimeColorFilter 의 main(half4 inColor) 은 그려지는 픽셀의 색을 받아 새 색을 돌려준다 " +
                "— 그 전의 색 필터는 고정된 식(4×5 ColorMatrix · Lighting · 블렌드 모드)뿐이었다. 원문의 그레이딩 셰이더(밝기 → 남색 · 분홍 · 청록)를 " +
                "Image(colorFilter = filter.asComposeColorFilter()) 로 건다. 위는 색상 띠, 아래는 회색 여덟 칸."
        )
        Spacer(modifier = Modifier.height(8.dp))
        val list = filters.getOrNull()
        if (list == null) {
            RcfText("❌ 필터 생성 실패: ${filters.exceptionOrNull()?.message}", Color(0xFFD32F2F))
            return@RcfCard
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PatternTile("원본", Modifier.weight(1f)) { m -> Image(image, null, m, contentScale = ContentScale.FillBounds) }
            PatternTile("uIntensity 0.5", Modifier.weight(1f)) { m ->
                Image(image, null, m, contentScale = ContentScale.FillBounds, colorFilter = list[0])
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PatternTile("uIntensity 1", Modifier.weight(1f)) { m ->
                Image(image, null, m, contentScale = ContentScale.FillBounds, colorFilter = list[1])
            }
            PatternTile("CPU 로 같은 식(기대값)", Modifier.weight(1f)) { m ->
                mirror?.let { Image(it, null, m, contentScale = ContentScale.FillBounds) } ?: Box(m.background(Color(0xFFEEEEEE)))
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        check?.getOrNull()?.let {
            RcfSmall(
                "소프트웨어 Canvas 에 같은 필터로 그린 그림 vs CPU 식: 픽셀 ${it.pixels}개 중 가장 큰 채널 차이 ${it.maxDistance}. " +
                    "화면(GPU)의 위 두 칸은 크기를 줄인 뒤 필터가 걸려 회색 칸 경계에서만 다르고, 회색 여덟 칸 가운데 색은 같다(캡처 대조)."
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        RcfCode(
            "val filter = RuntimeColorFilter(AGSL)          // API 36\n" +
                "filter.setFloatUniform(\"uIntensity\", 1f)\n" +
                "Image(bitmap, null, colorFilter = filter.asComposeColorFilter())"
        )
    }
}

@Composable
private fun PatternTile(label: String, modifier: Modifier, content: @Composable (Modifier) -> Unit) {
    Column(modifier = modifier) {
        RcfSmall(label)
        content(
            Modifier
                .fillMaxWidth()
                .aspectRatio(480f / 200f)
        )
    }
}

// ==================== ② 프리멀티플라이드 입력 ====================

private val SwatchBase = Color(0xFFD0D0D0)
private val SwatchAlphas = listOf(1f, 0.5f, 0.25f)

@RequiresApi(Build.VERSION_CODES.BAKLAVA)
@Composable
private fun PremultipliedCard() {
    val probe = remember { runCatching { RuntimeColorFilterApi36.premultipliedProbe() } }
    val filters = remember {
        runCatching {
            listOf(
                RuntimeColorFilterApi36.create(RuntimeColorFilterApi36.GRADE_AGSL, 1f).asComposeColorFilter(),
                RuntimeColorFilterApi36.create(RuntimeColorFilterApi36.NAIVE_AGSL, 1f).asComposeColorFilter()
            )
        }
    }
    val window = LocalActivity.current?.window
    val scope = rememberCoroutineScope()
    val bounds = remember { List(6) { MeasuredBounds() } }
    var readout by rememberSaveable { mutableStateOf("") }

    RcfCard(title = "② 입력은 프리멀티플라이드 RGBA", color = Color(0xFF00838F)) {
        RcfText(
            "inColor 는 알파를 이미 곱한 색이다. 'rgb 를 불투명으로 그대로' 내보내는 필터에 흰색을 알파만 바꿔 칠하고(소프트웨어 Canvas) 읽으면:"
        )
        probe.getOrNull()?.forEach { row ->
            val red = (row.observed ushr 16) and 0xFF
            RcfMono("흰색 a=${row.alpha8} → ${PixelMath.rgbText(row.observed)}  ${PremultipliedJudge.judge(row.alpha8, red)}")
        } ?: RcfText("❌ ${probe.exceptionOrNull()?.message}", Color(0xFFD32F2F))
        Spacer(modifier = Modifier.height(8.dp))
        RcfText(
            "그래서 새 색을 돌려줄 때도 a 를 곱해 돌려줘야 한다(원문: graded * inColor.a). 곱하지 않으면 rgb 가 a 보다 커서 " +
                "반투명한 곳이 실제보다 밝게 합성된다. 검은 바탕에 회색 #D0D0D0 를 알파 1 · 0.5 · 0.25 로:"
        )
        Spacer(modifier = Modifier.height(6.dp))
        val list = filters.getOrNull() ?: return@RcfCard
        listOf("원문(graded × a)", "a 를 안 곱함").forEachIndexed { row, label ->
            RcfSmall(label)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SwatchAlphas.forEachIndexed { col, alpha ->
                    Canvas(
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp)
                            .background(Color.Black)
                            .measured(bounds[row * 3 + col])
                    ) {
                        drawRect(color = SwatchBase.copy(alpha = alpha), colorFilter = list[row])
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
        }
        RcfButton("화면 픽셀 읽기(가운데 4×4)", Color(0xFF00838F)) {
            if (window == null || !pixelCopyAvailable()) return@RcfButton
            if (bounds.any { !it.fullyVisible }) {
                readout = "여섯 칸이 화면에 다 보이게 스크롤한 뒤 다시 누른다"
                return@RcfButton
            }
            scope.launch {
                val lines = bounds.mapIndexed { i, b ->
                    val multiply = i < 3
                    val alpha = SwatchAlphas[i % 3]
                    val expected = ColorGradeMath.onBlack(SwatchBase.copy(alpha = alpha).toArgbInt(), 1f, multiply)
                    val observed = readCenter(window, b)
                    val tag = if (multiply) "× a" else "안 곱함"
                    "$tag a=$alpha  화면 ${observed?.let { PixelMath.rgbText(it) } ?: "실패"}  기대 ${PixelMath.rgbText(expected)}"
                }
                readout = lines.joinToString("\n")
                RuntimeColorFilterApi36.log("swatch " + lines.joinToString(" | "))
            }
        }
        if (readout.isNotEmpty()) RcfMono(readout)
        Spacer(modifier = Modifier.height(6.dp))
        RcfText(
            "반투명 칸은 어두워질 뿐 아니라 색상도 바뀐다(청록 → 분홍 → 남색). 원문 셰이더가 밝기도 프리멀티플라이드 rgb 로 재기 때문이다 " +
                "— 같은 회색이라도 a 가 작을수록 어둡게 재진다. 색 그대로의 밝기로 등급을 매기려면 inColor.rgb / inColor.a 로 먼저 나눈다(a = 0 주의).",
            Color(0xFF616161)
        )
    }
}

// ==================== ③ 하위 트리 ====================

@RequiresApi(Build.VERSION_CODES.BAKLAVA)
@Composable
private fun SubtreeCard() {
    var enabled by rememberSaveable { mutableStateOf(true) }
    val layerPaint = remember {
        runCatching {
            Paint().apply {
                colorFilter = RuntimeColorFilterApi36.create(RuntimeColorFilterApi36.GRADE_AGSL, 1f).asComposeColorFilter()
            }
        }
    }

    RcfCard(title = "③ 아무 컴포저블에나 — saveLayer 로 하위 트리 전체에", color = Color(0xFF2E7D32)) {
        RcfText(
            "Image 가 아닌 하위 트리에 걸려면 레이어를 하나 연다: 내용을 오프스크린 레이어에 그린 뒤 그 레이어를 합칠 때 Paint 의 색 필터가 걸린다. " +
                "글자 · 이모지 · 그라데이션 · 버튼이 한꺼번에 바뀐다 — 대신 레이어 크기만큼 버퍼와 합성 한 번이 든다."
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            RcfText("색 필터 레이어")
            Spacer(modifier = Modifier.width(8.dp))
            Switch(checked = enabled, onCheckedChange = { enabled = it })
        }
        val paint = layerPaint.getOrNull()
        val layer = if (enabled && paint != null) {
            Modifier.drawWithContent {
                drawIntoCanvas { canvas ->
                    canvas.saveLayer(Rect(Offset.Zero, size), paint)
                    drawContent()
                    canvas.restore()
                }
            }
        } else {
            Modifier
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(layer)
                .background(Color(0xFFFFF8E1), RoundedCornerShape(8.dp))
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Compose", fontWeight = FontWeight.Bold, color = Color(0xFF1565C0), fontSize = 16.sp)
            Text("🌈🍊", fontSize = 20.sp)
            Box(
                modifier = Modifier
                    .size(width = 48.dp, height = 24.dp)
                    .background(Brush.horizontalGradient(listOf(Color(0xFFE53935), Color(0xFF43A047))), RoundedCornerShape(12.dp))
            )
            Button(onClick = {}, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFB300))) {
                Text("버튼", color = Color.Black)
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        RcfCode(
            "Modifier.drawWithContent {\n" +
                "    drawIntoCanvas { c ->\n" +
                "        c.saveLayer(Rect(Offset.Zero, size), Paint().apply { colorFilter = filter.asComposeColorFilter() })\n" +
                "        drawContent(); c.restore()\n" +
                "    }\n" +
                "}\n" +
                "// 같은 일: graphicsLayer { renderEffect = RenderEffect.createColorFilterEffect(filter).asComposeRenderEffect() }"
        )
    }
}

// ==================== ④ 같은 필터를 다시 넣기 ====================

private class LiveRow(val label: String)

private val LiveRows = listOf(
    LiveRow("A · android Paint 에 같은 필터를 다시 넣기"),
    LiveRow("B · android Paint 에 null 뒤 다시 넣기(원문 처방)"),
    LiveRow("C · Image(colorFilter = 값마다 새 래퍼) — 옆 칸과 같이 그려짐"),
    LiveRow("D · Image(colorFilter = 래퍼 하나 그대로)"),
    LiveRow("E · graphicsLayer renderEffect(값마다 새 효과)"),
    LiveRow("F · C 와 같은 Image 가 혼자 다시 그려질 때"),
    LiveRow("G · F 처럼 혼자지만 필터 두 개를 번갈아")
)

/** 슬라이더가 움직이는 칸 수(A~E) — F · G 는 버튼이 하나씩 따로 바꾼다 */
private const val LIVE_COUNT = 5
private const val SOLO_F = 5
private const val SOLO_G = 6

@RequiresApi(Build.VERSION_CODES.BAKLAVA)
@Composable
private fun ReassignCard() {
    val probe = remember { runCatching { RuntimeColorFilterApi36.reassignProbe() } }
    val window = LocalActivity.current?.window
    val scope = rememberCoroutineScope()
    var live by remember { mutableFloatStateOf(0.5f) }
    // F · G 가 각자 읽는 값 — 하나만 바꾸면 그 Image 의 레이어 하나만 다시 기록된다(슬라이더 · 다른 칸 그대로)
    val soloF = remember { mutableFloatStateOf(0.5f) }
    val soloG = remember { mutableFloatStateOf(0.5f) }
    var running by remember { mutableStateOf(false) }
    var readout by rememberSaveable { mutableStateOf("") }
    val bounds = remember { List(LiveRows.size) { MeasuredBounds() } }
    // 칸마다 실제 그리기 횟수(Image 는 자기 레이어 안의 painter 에서) — 상태가 아닌 배열이라 세는 일이 다시 그리기를 부르지 않는다
    val drawCounts = remember { IntArray(LiveRows.size) }
    val gray = remember { grayBitmap() }
    // 칸마다 자기 필터(G 는 둘) — 유니폼은 필터 객체에 있으므로 나눠 쓰면 서로 섞인다
    val filters = remember {
        runCatching { List(LiveRows.size + 1) { RuntimeColorFilterApi36.create(RuntimeColorFilterApi36.GRADE_AGSL) } }
    }
    val paintA = remember { AndroidPaint().apply { color = RuntimeColorFilterApi36.GRAY } }
    val paintB = remember { AndroidPaint().apply { color = RuntimeColorFilterApi36.GRAY } }
    val expected0 = RuntimeColorFilterApi36.GRAY
    val expected1 = remember { ColorGradeMath.applyToOpaque(RuntimeColorFilterApi36.GRAY, 1f) }

    RcfCard(title = "④ 같은 필터를 같은 Paint 에 다시 넣기 — 원문의 Skia 함정", color = Color(0xFFC62828)) {
        RcfText(
            "원문: '같은 RuntimeColorFilter 의 유니폼을 바꾸고 같은 Paint 에 다시 넣을 때는 paint.colorFilter = null 을 먼저 — 그래야 SkPaint 가 " +
                "새 유니폼을 가져간다.' 플랫폼 소스(android-16.0.0_r1)로 보면 Paint.setColorFilter 는 같은 객체면 아무것도 하지 않고, " +
                "네이티브 쪽은 넣는 순간의 SkColorFilter 사본을 SkPaint 에 굳힌다. setFloatUniform 은 필터 쪽 사본만 버린다."
        )
        Spacer(modifier = Modifier.height(6.dp))
        RcfSmall("소프트웨어 Canvas(회색 ${PixelMath.opaqueHex(expected0)} → 1 이면 ${PixelMath.opaqueHex(expected1)})")
        probe.getOrNull()?.forEach { step ->
            // 그 단계의 유니폼 값이 기대 색, 다른 값이 '옛 값'
            val verdict = step.intensity?.let { u ->
                val now = if (u >= 0.5f) expected1 else expected0
                val old = if (u >= 0.5f) expected0 else expected1
                RefreshJudge.judge(step.observed, before = old, after = now).label
            }.orEmpty()
            RcfMono("${step.label}\n   ${step.code} → ${PixelMath.rgbText(step.observed)} $verdict")
        } ?: RcfText("❌ ${probe.exceptionOrNull()?.message}", Color(0xFFD32F2F))
        Spacer(modifier = Modifier.height(10.dp))
        RcfText(
            "화면(하드웨어 렌더링)에서 같은 회색에 같은 셰이더를 일곱 가지로 걸고 uIntensity 를 바꿔 본다. 슬라이더는 A~E 를 움직인다 " +
                "— 따라오지 않는 칸이 보인다. 버튼은 F 혼자, G 혼자, 그다음 A~E 를 0 → 1 로 바꾸며 칸마다 가운데 색(PixelCopy)과 그리기 횟수를 읽는다."
        )
        Spacer(modifier = Modifier.height(6.dp))
        val list = filters.getOrNull()
        if (list == null) {
            RcfText("❌ ${filters.exceptionOrNull()?.message}", Color(0xFFD32F2F))
            return@RcfCard
        }
        LiveGrid(live, list, paintA, paintB, gray, bounds, drawCounts)
        SoloImageRow(SOLO_F, soloF, listOf(list[SOLO_F]), gray, bounds[SOLO_F], drawCounts)
        SoloImageRow(SOLO_G, soloG, listOf(list[SOLO_G], list[SOLO_G + 1]), gray, bounds[SOLO_G], drawCounts)
        Spacer(modifier = Modifier.height(4.dp))
        RcfSmall(String.format(Locale.US, "uIntensity(A~E) = %.2f", live))
        ValueSlider(value = live, onValueChange = { live = it }, valueRange = 0f..1f)
        RcfButton(if (running) "재는 중…" else "▶ 0 → 1 로 바꾸며 일곱 칸 읽기", Color(0xFFC62828), enabled = !running) {
            if (window == null || !pixelCopyAvailable()) return@RcfButton
            if (bounds.any { !it.fullyVisible }) {
                readout = "일곱 칸이 화면에 다 보이게 스크롤한 뒤 다시 누른다"
                return@RcfButton
            }
            scope.launch {
                running = true
                // 버튼 물결 · 버튼 색 바뀜이 끝난 뒤에 바꾼다 — 그 사이 다른 그리기가 있으면 F · G 를 '혼자' 그리지 못한다
                delay(800)
                val at0 = arrayOfNulls<Int>(LiveRows.size)
                val at1 = arrayOfNulls<Int>(LiveRows.size)
                val draws = IntArray(LiveRows.size)
                for ((index, state) in listOf(SOLO_F to soloF, SOLO_G to soloG)) {
                    drawCounts.fill(0)
                    state.floatValue = 0f
                    settle()
                    at0[index] = readCenter(window, bounds[index])
                    state.floatValue = 1f
                    settle()
                    at1[index] = readCenter(window, bounds[index])
                    draws[index] = drawCounts[index]
                }
                drawCounts.fill(0)
                live = 0f
                settle()
                for (i in 0 until LIVE_COUNT) at0[i] = readCenter(window, bounds[i])
                live = 1f
                settle()
                for (i in 0 until LIVE_COUNT) {
                    at1[i] = readCenter(window, bounds[i])
                    draws[i] = drawCounts[i]
                }
                readout = LiveRows.indices.joinToString("\n") { i ->
                    val a = at0[i]
                    val b = at1[i]
                    val verdict = if (a == null || b == null) "읽기 실패" else RefreshJudge.judgePair(a, b, expected0, expected1).label
                    "${LiveRows[i].label.take(1)}  0→${a?.let { PixelMath.opaqueHex(it) }}  1→${b?.let { PixelMath.opaqueHex(it) }}  " +
                        "그리기 ${draws[i]}  $verdict"
                }
                RuntimeColorFilterApi36.log("live " + readout.replace("\n", " | "))
                running = false
            }
        }
        if (readout.isNotEmpty()) RcfMono(readout)
        Spacer(modifier = Modifier.height(6.dp))
        RcfText(
            "• A: 원문의 함정 그대로 — 다시 그려도(그리기 2) 처음 그린 0.5 의 색에 멈춘다. B: null 을 거치면 Paint 가 '다른 객체' 로 보고 새 사본을 가져간다.\n" +
                "• F 가 Compose 쪽 함정이다. Image 는 clipToBounds(= 자기 graphicsLayer)라 값이 바뀌면 그 레이어만 다시 기록되고, 그리기는 화면이 함께 쓰는 " +
                "Paint 하나(LayoutNodeDrawScope 의 fillPaint)를 지난다. 새 Compose 래퍼여도 안의 android 필터가 같은 객체면 A 와 같이 옛 사본을 쓴다(그리기 2 · 멈춤). " +
                "코드가 같은 C 가 바뀐 것은 같은 프레임에 다른 그리기(슬라이더 등)가 그 Paint 의 필터를 바꿔 놓았기 때문이다 — 화면 구성에 기대는 동작이다.\n" +
                "• D: 래퍼가 같으면 Image 가 아예 다시 그려지지 않는다(그리기 0).\n" +
                "• 처방: Image 에는 필터 두 개를 번갈아(G) · 레이어 효과로 renderEffect(E — 다시 기록 없이 효과만 새로) · Canvas 직접 그리기는 null 뒤 다시 넣기(B).",
            Color(0xFF616161)
        )
    }
}

/** 값을 바꾼 뒤 몇 프레임 — 기록 · 합성이 끝나 PixelCopy 가 새 화면을 읽게 */
private suspend fun settle() {
    repeat(4) { withFrameNanos { } }
    delay(100)
}

@RequiresApi(Build.VERSION_CODES.BAKLAVA)
@Composable
private fun LiveGrid(
    live: Float,
    filters: List<android.graphics.RuntimeColorFilter>,
    paintA: AndroidPaint,
    paintB: AndroidPaint,
    gray: ImageBitmap,
    bounds: List<MeasuredBounds>,
    drawCounts: IntArray
) {
    val u = RuntimeColorFilterApi36.UNIFORM
    // C: 값이 바뀔 때마다 새 Compose 래퍼(안의 android 필터는 같은 객체)
    val wrapperC = remember(live) { filters[2].apply { setFloatUniform(u, live) }.asComposeColorFilter() }
    // D: 래퍼는 처음 하나 — 유니폼만 바꾼다
    val wrapperD = remember { filters[3].asComposeColorFilter() }
    SideEffect { filters[3].setFloatUniform(u, live) }
    val painterC = remember { CountingPainter(gray) { drawCounts[2]++ } }
    val painterD = remember { CountingPainter(gray) { drawCounts[3]++ } }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for (i in 0 until LIVE_COUNT) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val box = Modifier
                    .size(width = 56.dp, height = 28.dp)
                    .measured(bounds[i])
                when (i) {
                    0 -> Canvas(box) {
                        drawCounts[0]++
                        // 그리기 단계에서 값을 읽는다 → 값이 바뀌면 다시 기록. 같은 필터를 그대로 다시 넣는다
                        filters[0].setFloatUniform(u, live)
                        paintA.colorFilter = filters[0]
                        drawIntoCanvas { it.nativeCanvas.drawRect(0f, 0f, size.width, size.height, paintA) }
                    }
                    1 -> Canvas(box) {
                        drawCounts[1]++
                        filters[1].setFloatUniform(u, live)
                        paintB.colorFilter = null
                        paintB.colorFilter = filters[1]
                        drawIntoCanvas { it.nativeCanvas.drawRect(0f, 0f, size.width, size.height, paintB) }
                    }
                    2 -> Image(painterC, null, box, contentScale = ContentScale.FillBounds, colorFilter = wrapperC)
                    3 -> Image(painterD, null, box, contentScale = ContentScale.FillBounds, colorFilter = wrapperD)
                    else -> Box(
                        box
                            .graphicsLayer {
                                filters[4].setFloatUniform(u, live)
                                renderEffect = AndroidRenderEffect.createColorFilterEffect(filters[4]).asComposeRenderEffect()
                            }
                            .drawBehind { drawCounts[4]++ }
                            .background(Color(RuntimeColorFilterApi36.GRAY))
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                RcfSmall(LiveRows[i].label)
            }
        }
    }
}

/**
 * F · G — 이 칸만 [value] 를 읽어, 값이 바뀌면 이 Image 의 레이어(Image 는 clipToBounds = 자기 graphicsLayer)만 다시 기록된다.
 * [pool] 이 하나면 C 와 같은 방식, 둘이면 바뀔 때마다 다른 android 필터를 넣는다(Paint.setColorFilter 가 '다른 객체' 로 보고 다시 가져감).
 */
@RequiresApi(Build.VERSION_CODES.BAKLAVA)
@Composable
private fun SoloImageRow(
    index: Int,
    value: MutableFloatState,
    pool: List<android.graphics.RuntimeColorFilter>,
    gray: ImageBitmap,
    bounds: MeasuredBounds,
    drawCounts: IntArray
) {
    val v = value.floatValue
    val turn = remember { IntArray(1) }
    val wrapper = remember(v) {
        val filter = pool[turn[0]++ % pool.size]
        filter.setFloatUniform(RuntimeColorFilterApi36.UNIFORM, v)
        filter.asComposeColorFilter()
    }
    val painter = remember { CountingPainter(gray) { drawCounts[index]++ } }
    Row(modifier = Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Image(
            painter,
            null,
            Modifier
                .size(width = 56.dp, height = 28.dp)
                .measured(bounds),
            contentScale = ContentScale.FillBounds,
            colorFilter = wrapper
        )
        Spacer(modifier = Modifier.width(8.dp))
        RcfSmall(LiveRows[index].label)
    }
}

/** BitmapPainter 와 같이 그리되 그릴 때마다 센다 — Image 의 자기 레이어 안에서 불리므로 '실제로 다시 기록됐나' 를 본다 */
private class CountingPainter(private val image: ImageBitmap, private val onDrawn: () -> Unit) : Painter() {
    private var filter: androidx.compose.ui.graphics.ColorFilter? = null

    override val intrinsicSize: Size
        get() = Size(image.width.toFloat(), image.height.toFloat())

    override fun applyColorFilter(colorFilter: androidx.compose.ui.graphics.ColorFilter?): Boolean {
        filter = colorFilter
        return true
    }

    override fun DrawScope.onDraw() {
        onDrawn()
        drawImage(image, dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()), colorFilter = filter)
    }
}

// ==================== ⑤ 파싱 비용 ====================

@RequiresApi(Build.VERSION_CODES.BAKLAVA)
@Composable
private fun ParseCostCard() {
    var readout by rememberSaveable { mutableStateOf("") }

    RcfCard(title = "⑤ AGSL 문자열은 한 번만 파싱 — remember · by lazy", color = Color(0xFFEF6C00)) {
        RcfText(
            "원문: 'GPU 셰이더 바이너리는 캐시되지만 RuntimeShader(SOURCE) · RuntimeColorFilter(SOURCE) 는 컴포넌트가 컴포지션에 들어올 때마다 " +
                "메인 스레드에서 AGSL 문자열을 다시 파싱해 인스턴스마다 수백 µs 가 든다. 만들어 두고 setFloatUniform 만 바꾸니 효과 준비가 약 40배 빨라졌다(JetChat).' " +
                "이 기기에서 30번씩 번갈아 잰다(메인 스레드, 앞에서 세 번 데움)."
        )
        Spacer(modifier = Modifier.height(6.dp))
        RcfButton("▶ 재기", Color(0xFFEF6C00)) {
            val r = RuntimeColorFilterApi36.parseBench()
            readout = listOf(
                "이 프로세스에서 처음 만든 RuntimeColorFilter  ${if (r.firstCreate >= 0) TimingStats.micros(r.firstCreate) else "—"}",
                "RuntimeColorFilter(같은 문자열)      중앙값 ${TimingStats.micros(r.sameSource)}",
                "RuntimeColorFilter(매번 다른 문자열)  중앙값 ${TimingStats.micros(r.uniqueSource)}",
                "만들어 둔 필터의 setFloatUniform     중앙값 ${TimingStats.micros(r.uniformOnly)}",
                "RuntimeShader(같은 그레이딩)          중앙값 ${TimingStats.micros(r.runtimeShader)}",
                "새로 만들기 ÷ 유니폼만 = ${TimingStats.ratio(r.sameSource, r.uniformOnly)}"
            ).joinToString("\n")
        }
        if (readout.isNotEmpty()) RcfMono(readout)
        Spacer(modifier = Modifier.height(6.dp))
        RcfText(
            "같은 문자열과 매번 다른 문자열이 비슷하게 걸리면 문자열 기준 캐시가 없다는 뜻이다 — 만들 때마다 파싱한다. 유니폼 바꾸기는 네이티브 값 쓰기 하나.",
            Color(0xFF616161)
        )
        Spacer(modifier = Modifier.height(6.dp))
        RcfCode(
            "private object CachedColorFilters {           // 원문 — 프로세스에 하나\n" +
                "    @get:RequiresApi(36)\n" +
                "    val grade by lazy(LazyThreadSafetyMode.NONE) { RuntimeColorFilter(AGSL) }\n" +
                "}\n" +
                "val filter = remember { RuntimeColorFilter(AGSL) }   // 화면마다 하나\n" +
                "// 유니폼은 필터 객체에 있다 — 프로세스에 하나를 여러 화면이 나눠 쓰면 값이 섞인다"
        )
    }
}

// ==================== 공통 조각 ====================

// WindowCapture(PixelCopy)는 API 26 부터 — 부르는 카드가 전부 API 36 전용이라 같은 표시를 단다
@RequiresApi(Build.VERSION_CODES.BAKLAVA)
private suspend fun readCenter(window: android.view.Window, bounds: MeasuredBounds): Int? {
    val r = bounds.bounds
    val cx = (r.left + r.right) / 2f
    val cy = (r.top + r.bottom) / 2f
    val captured = WindowCapture.read(window, Rect(cx - 2f, cy - 2f, cx + 2f, cy + 2f)) ?: return null
    return PixelMath.average(captured.pixels)
}

private fun Color.toArgbInt(): Int {
    fun c(v: Float) = (v * 255f + 0.5f).toInt().coerceIn(0, 255)
    return (c(alpha) shl 24) or (c(red) shl 16) or (c(green) shl 8) or c(blue)
}

@Composable
private fun RcfCard(title: String, color: Color, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = color)
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun RcfText(text: String, color: Color = Color(0xFF424242)) {
    Text(text = text, fontSize = 13.sp, color = color)
}

@Composable
private fun RcfSmall(text: String) {
    Text(text = text, fontSize = 11.sp, color = Color(0xFF616161))
}

@Composable
private fun RcfMono(text: String) {
    Text(text = text, fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = Color(0xFF263238))
}

@Composable
private fun RcfCode(code: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF1E1E1E), RoundedCornerShape(8.dp))
            .padding(10.dp)
    ) {
        Text(text = code, fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = Color(0xFFD4D4D4))
    }
}

@Composable
private fun RcfButton(label: String, color: Color, enabled: Boolean = true, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        colors = ButtonDefaults.buttonColors(containerColor = color)
    ) {
        Text(label, fontSize = 13.sp)
    }
}
