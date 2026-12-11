package com.example.composesample.presentation.example.component.ui.graphics

import android.graphics.Bitmap
import android.os.Build
import android.view.Window
import androidx.activity.compose.LocalActivity
import androidx.annotation.RequiresApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.composesample.presentation.MainHeader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.roundToInt

/**
 * 광색역(Wide Color Gamut) 예제 — Display P3 색과 창 colorMode
 *
 * sRGB 밖의 색(Display P3 빨강 · 초록)을 Compose 로 그리고, 창이 기본 모드일 때와 광색역 모드일 때 창에 실제로 남은 값을
 * PixelCopy 로 읽어 비교한다. 원문(Arda Kazancı, ADS 그래픽 세션 정리)의 주장 — Compose 1.12 부터 넓은 색 공간을 존중한다 ·
 * 넓은/선형 공간에서 섞으면 그라데이션 가운데가 탁하지 않다 · 기본 모드 창은 sRGB 로 자른다 · 사진은 RGB_565 를 피하라 —
 * 을 오프스크린 비트맵과 창 픽셀로 하나씩 잰다. 원문 코드의 조건(`window.isWideColorGamut`)이 광색역을 켜지 못하는 것도 보인다.
 * 플랫폼 호출은 WideColorGamutApi29.kt, 식은 WideColorGamutLab.kt, 출처 · 실측은 exampleGuide.kt.
 */
@Composable
fun WideColorGamutExampleUI(
    onBackEvent: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        MainHeader(
            title = "Wide Color Gamut Example",
            onBackIconClicked = onBackEvent
        )
        if (wideGamutProbeAvailable()) {
            WideGamutScreen()
        } else {
            LegacyNotice()
        }
    }
}

// ==================== 공통 ====================

/** 원문 색 — Color(1.0, 0.05, 0.05, colorSpace = DisplayP3) */
private val VividP3Red = Color(1f, 0.05f, 0.05f, 1f, ColorSpaces.DisplayP3)
private val P3Red = Color(1f, 0f, 0f, 1f, ColorSpaces.DisplayP3)
private val P3Green = Color(0f, 1f, 0f, 1f, ColorSpaces.DisplayP3)
private val SrgbRed = Color(1f, 0f, 0f)
private val SrgbGreen = Color(0f, 1f, 0f)

private class GamutSwatch(val label: String, val color: Color)

/** 왼쪽은 sRGB(대조군 — 모드와 상관없이 같아야 한다), 오른쪽은 sRGB 밖의 P3 색 */
private val SwatchPairs = listOf(
    GamutSwatch("sRGB 빨강", SrgbRed) to GamutSwatch("P3 빨강", P3Red),
    GamutSwatch("sRGB 초록", SrgbGreen) to GamutSwatch("P3 초록", P3Green),
    GamutSwatch("원문 색을 sRGB 로 자른 것", VividP3Red.convert(ColorSpaces.Srgb)) to GamutSwatch("원문 VividP3Red", VividP3Red)
)

/** 창 상태를 다시 읽게 하는 신호와 측정 중 표시 — 화면 하나에 하나 */
private class GamutHolder {
    var version by mutableIntStateOf(0)
    var busy by mutableStateOf(false)
}

private object WideGamutProbe {
    fun log(message: String) {
        android.util.Log.i("WideGamut", message)
    }
}

private fun FloatArray.p3(): String = "P3" + WideGamutLab.fmt(this)

@Composable
private fun LegacyNotice() {
    Column(modifier = Modifier.padding(16.dp)) {
        SectionCard(
            title = "API ${Build.VERSION.SDK_INT} — 이 화면은 API 29 이상",
            description = "색 공간째 색을 넘기는 경로(Paint.setColor(long) · 그라데이션 color long)가 API 29 부터라, " +
                "그 아래에서는 Compose 1.13 도 P3 색을 toArgb() 로 sRGB 로 잘라 넘긴다(AndroidPaint.setNativeColor). " +
                "창 colorMode 는 API 26 부터 있지만 이 예제의 측정(Bitmap.getColor)이 API 29 라 카드를 띄우지 않는다.",
            containerColor = Color(0xFFFFF3E0)
        ) {}
    }
}

@RequiresApi(Build.VERSION_CODES.Q)
@Composable
private fun WideGamutScreen() {
    val window = LocalActivity.current?.window
    val holder = remember { GamutHolder() }

    // 들어올 때의 colorMode 를 기억했다가 나갈 때 그대로 돌린다 — 원문 onDispose 는 DEFAULT 로 덮는다
    DisposableEffect(window) {
        val onEnter = window?.let { WideGamutApi29.colorMode(it) }
        onDispose {
            if (window != null && onEnter != null) {
                WideGamutApi29.setColorMode(window, WideGamutLab.modeToRestore(onEnter))
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item { WindowCard(window, holder) }
        item { SwatchCard(window, holder) }
        item { ComposePathCard() }
        item { GradientCard() }
        item { MixedSpaceCard() }
        item { BitmapCard() }
        item { TrapsCard() }
    }
}

// ==================== 1. 기기 · 창 ====================

@RequiresApi(Build.VERSION_CODES.Q)
@Composable
private fun WindowCard(window: Window?, holder: GamutHolder) {
    var snippetLog by remember { mutableStateOf("") }

    SectionCard(
        title = "🖥️ 이 기기 · 이 창은 광색역인가",
        description = "화면이 광색역이어도 창이 기본 모드(DEFAULT)면 sRGB 로 합성된다. 창을 광색역으로 바꾸는 것은 " +
            "window.colorMode = COLOR_MODE_WIDE_COLOR_GAMUT. 그런데 window.isWideColorGamut 은 '이미 그 모드이고 화면도 광색역' " +
            "일 때만 true 라(Window.java), 이 값을 켤지 말지의 조건으로 쓰면 기본 모드 창에서는 켜지지 않는다 — 원문 코드가 그렇다. " +
            "조건은 Configuration.isScreenWideColorGamut 으로 본다. 이 값은 Display.isWideColorGamut 에 더해 시스템이 색 관리를 하는지까지 " +
            "본다 — persist.sys.sf.native_mode 가 1(패널 원래 색역으로 내보내는 모드)이면 false 이고(AOSP 14 WindowManagerService), " +
            "그때는 colorMode 를 바꿔도 ViewRootImpl 이 DEFAULT 로 렌더한다. SM-A725F 기본 화면 모드('선명한 화면')가 이 경우다: " +
            "Display true · Configuration false · 창을 WIDE 로 바꿔도 창 버퍼는 V0_SRGB 그대로(SurfaceFlinger 덤프). 같은 기기를 " +
            "'자연스러운 화면'(색 관리 — native_mode 0, 디스플레이 SRGB)으로 바꾸면 Configuration true 이고, WIDE 로 바꾼 창 버퍼가 " +
            "DISPLAY_P3(8비트 RGBA_8888 그대로)가 되며 그 창이 앞에 있는 동안 디스플레이 색 모드도 DISPLAY_P3 로 바뀐다.",
        containerColor = Color(0xFFE3F2FD)
    ) {
        if (window == null) {
            SmallLabel("액티비티 창을 찾지 못했다")
            return@SectionCard
        }
        val state = remember(holder.version) { WideGamutApi29.read(window) }
        InfoLine("화면 광색역 (Configuration)", state.screenWide.toString())
        InfoLine("Display.isWideColorGamut", state.displayWide?.toString() ?: "display 없음")
        InfoLine("넓은 색 공간 (Display)", state.preferredSpace)
        InfoLine("Display.isHdr", state.displayHdr?.toString() ?: "display 없음")
        InfoLine("window.colorMode", WideGamutLab.colorModeName(state.colorMode))
        InfoLine("window.isWideColorGamut", state.windowWide.toString())
        Spacer(modifier = Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Switch(
                checked = state.colorMode == WideGamutLab.COLOR_MODE_WIDE_COLOR_GAMUT,
                enabled = !holder.busy,
                onCheckedChange = { on ->
                    WideGamutApi29.setColorMode(
                        window,
                        if (on) WideGamutLab.COLOR_MODE_WIDE_COLOR_GAMUT else WideGamutLab.COLOR_MODE_DEFAULT
                    )
                    holder.version++
                }
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("광색역 모드 (이 화면을 나가면 들어올 때 값으로)", fontSize = 12.sp, color = Color(0xFF37474F))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DemoButton("원문 코드로 켜기", Color(0xFF1565C0)) {
                val before = WideGamutApi29.colorMode(window)
                val condition = WideGamutApi29.runOriginalSnippet(window)
                val after = WideGamutApi29.colorMode(window)
                snippetLog = "조건 window.isWideColorGamut = $condition → colorMode " +
                    "${WideGamutLab.colorModeName(before)} → ${WideGamutLab.colorModeName(after)}"
                WideGamutProbe.log("snippet $snippetLog")
                holder.version++
            }
            DemoButton("원문 onDispose", Color(0xFF546E7A)) {
                val before = WideGamutApi29.colorMode(window)
                WideGamutApi29.runOriginalDispose(window)
                snippetLog = "onDispose → colorMode ${WideGamutLab.colorModeName(before)} → DEFAULT (들어올 때 값과 무관)"
                holder.version++
            }
        }
        if (snippetLog.isNotEmpty()) SmallLabel(snippetLog)
        Spacer(modifier = Modifier.height(8.dp))
        CodeBox(
            "// 원문 — 기본 모드에서는 isWideColorGamut 이 false 라 켜지지 않는다\n" +
                "if (window.isWideColorGamut) window.colorMode = COLOR_MODE_WIDE_COLOR_GAMUT\n" +
                "onDispose { window.colorMode = COLOR_MODE_DEFAULT }\n\n" +
                "// 고친 것 — 화면을 보고 켜고, 나갈 때는 들어올 때 값으로\n" +
                "val before = window.colorMode\n" +
                "if (resources.configuration.isScreenWideColorGamut)\n" +
                "    window.colorMode = COLOR_MODE_WIDE_COLOR_GAMUT\n" +
                "onDispose { window.colorMode = before }"
        )
    }
}

// ==================== 2. 창에 남은 값 ====================

@RequiresApi(Build.VERSION_CODES.Q)
@Composable
private fun SwatchCard(window: Window?, holder: GamutHolder) {
    val scope = rememberCoroutineScope()
    val swatches = remember { SwatchPairs.flatMap { listOf(it.first, it.second) } }
    // 칸 여섯 개 + 마지막은 그라데이션 줄(가운데 = 진행 0.5)
    val bounds = remember { List(swatches.size + 1) { MeasuredBounds() } }
    val gradientIndex = swatches.size
    val srgbMix = remember { WideGamutLab.p3Components(WideGamutLab.naiveMixIn(SrgbRed, SrgbGreen, 0.5f, ColorSpaces.Srgb)) }
    val p3Mix = remember { WideGamutLab.p3Components(WideGamutLab.naiveMixIn(SrgbRed, SrgbGreen, 0.5f, ColorSpaces.DisplayP3)) }
    var readings by remember { mutableStateOf<Map<Int, List<FloatArray?>>>(emptyMap()) }
    var message by remember { mutableStateOf("") }

    SectionCard(
        title = "🎨 같은 '가장 진한 빨강' 두 개 — 창에 남은 값",
        description = "왼쪽은 sRGB 끝 색, 오른쪽은 Display P3 끝 색. P3 빨강을 sRGB 로 옮기면 (1.09, −0.23, −0.15) 처럼 0..1 밖이라 " +
            "sRGB 창에서는 그릴 수 없다. 버튼은 창을 DEFAULT · WIDE_COLOR_GAMUT 으로 차례로 바꿔 각 칸 가운데를 PixelCopy 로 " +
            "Display P3 비트맵에 읽고(그라데이션 줄은 가운데) 원래 모드로 돌린다. 기본 모드에서 P3 칸이 sRGB 칸과 같은 값으로 읽히면 '잘렸다', 광색역 모드에서 " +
            "(1, 0, 0) 가까이 읽히면 '살았다'. 왼쪽(sRGB) 칸은 두 모드에서 같아야 하는 대조군이다. " +
            "SM-A725F 기본 '선명한 화면'(Configuration false)은 두 모드 모두 P3 칸이 sRGB 칸과 같은 P3(0.917, 0.200, 0.137) — 요청이 무시돼 " +
            "잘린다(debug · release 같음). 같은 기기를 '자연스러운 화면'(Configuration true)으로 바꾸면 WIDE 창에서 P3 빨강 (1.000, 0.000, 0.000) · " +
            "P3 초록 (0.000, 1.000, 0.000) · 원문 색 (1.000, 0.051, 0.051) 로 살아나고 DEFAULT 창은 그대로 잘린다. 그라데이션 가운데는 창 버퍼 " +
            "공간에서 섞인다 — DEFAULT 창 P3(0.500, 0.500, 0.149)(sRGB 에서), '자연스러운 화면' 의 WIDE 창 P3(0.687, 0.593, 0.219)(P3 에서).",
        containerColor = Color(0xFFFCE4EC)
    ) {
        // 버튼 · 그라데이션 줄을 위에 — 측정 뒤 칸마다 결과 줄이 늘어도 버튼부터 마지막 칸까지 한 화면에 들어온다
        DemoButton("두 모드로 창 픽셀 읽기", Color(0xFFAD1457)) {
            if (window == null) {
                message = "액티비티 창을 찾지 못했다"
                return@DemoButton
            }
            if (bounds.any { !it.fullyVisible }) {
                message = "그라데이션 줄과 여섯 칸이 화면에 다 보이게 스크롤한 뒤 다시 누른다"
                return@DemoButton
            }
            scope.launch {
                holder.busy = true
                message = "읽는 중…"
                val before = WideGamutApi29.colorMode(window)
                val result = mutableMapOf<Int, List<FloatArray?>>()
                try {
                    for (mode in listOf(WideGamutLab.COLOR_MODE_DEFAULT, WideGamutLab.COLOR_MODE_WIDE_COLOR_GAMUT)) {
                        WideGamutApi29.setColorMode(window, mode)
                        // 모드를 바꾸면 다음 프레임부터 새 버퍼로 합성된다 — 몇 프레임 기다린 뒤 읽는다
                        delay(400)
                        repeat(3) { withFrameNanos { } }
                        result[mode] = bounds.map { b ->
                            val r = b.bounds
                            val cx = ((r.left + r.right) / 2f).roundToInt()
                            val cy = ((r.top + r.bottom) / 2f).roundToInt()
                            WideGamutApi29.readWindowP3(window, android.graphics.Rect(cx - 4, cy - 4, cx + 4, cy + 4))
                        }
                    }
                    readings = result
                    message = "창을 ${WideGamutLab.colorModeName(before)} 로 되돌림"
                } catch (e: IllegalArgumentException) {
                    // 창에 그릴 표면이 아직 없으면 PixelCopy.request 가 던진다
                    message = "PixelCopy 실패: ${e.message}"
                } finally {
                    // 도중에 실패하거나 화면을 나가 취소돼도 창 모드는 누르기 전 값으로
                    WideGamutApi29.setColorMode(window, before)
                    holder.busy = false
                    holder.version++
                }
                val labels = swatches.map { it.label } + "그라데이션 가운데"
                result.forEach { (mode, values) ->
                    WideGamutProbe.log(
                        "window ${WideGamutLab.colorModeName(mode)} " +
                            labels.zip(values).joinToString(" | ") { (label, v) -> "$label=${v?.p3() ?: "실패"}" }
                    )
                }
            }
        }
        if (message.isNotEmpty()) SmallLabel(message)
        Spacer(modifier = Modifier.height(8.dp))
        StripLabel("sRGB 빨강 → sRGB 초록 그라데이션 — 가운데는 창 버퍼 공간에서 섞인다")
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
                .background(Brush.horizontalGradient(listOf(SrgbRed, SrgbGreen)), RoundedCornerShape(6.dp))
                .measured(bounds[gradientIndex])
        )
        SmallLabel("sRGB 에서 섞으면 ${srgbMix.p3()}")
        SmallLabel("P3 에서 섞으면 ${p3Mix.p3()}")
        listOf(WideGamutLab.COLOR_MODE_DEFAULT, WideGamutLab.COLOR_MODE_WIDE_COLOR_GAMUT).forEach { mode ->
            readings[mode]?.getOrNull(gradientIndex)?.let {
                val verdict = WideGamutLab.mixSpaceOf(it, srgbMix, p3Mix) ?: "어느 쪽도 아님"
                SmallLabel("${if (mode == WideGamutLab.COLOR_MODE_DEFAULT) "DEFAULT" else "WIDE"} 창 가운데 ${it.p3()} → $verdict")
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        SwatchPairs.forEachIndexed { row, (left, right) ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(left, right).forEachIndexed { col, swatch ->
                    val index = row * 2 + col
                    Column(modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .background(swatch.color, RoundedCornerShape(6.dp))
                                .measured(bounds[index])
                        )
                        SmallLabel(swatch.label)
                        SmallLabel("값 " + WideGamutLab.fmt(swatch.color.convert(ColorSpaces.DisplayP3)))
                        if (WideGamutLab.isOutsideSrgb(swatch.color)) {
                            SmallLabel("sRGB 로 " + WideGamutLab.fmt(WideGamutLab.srgbCoordinates(swatch.color), 2) + " → 밖")
                        }
                        readings[WideGamutLab.COLOR_MODE_DEFAULT]?.getOrNull(index)?.let { SmallLabel("DEFAULT 창 ${it.p3()}") }
                        readings[WideGamutLab.COLOR_MODE_WIDE_COLOR_GAMUT]?.getOrNull(index)?.let { SmallLabel("WIDE 창 ${it.p3()}") }
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

// ==================== 3. Compose 가 넘기는 색 ====================

private class PathRow(
    val label: String,
    val target: String,
    val expected: FloatArray,
    val measured: FloatArray,
    val legacy: FloatArray
)

@RequiresApi(Build.VERSION_CODES.Q)
private fun pathRows(): List<PathRow> {
    val p3 = android.graphics.ColorSpace.Named.DISPLAY_P3
    val extended = android.graphics.ColorSpace.Named.EXTENDED_SRGB
    fun row(
        label: String,
        target: String,
        color: Color,
        config: Bitmap.Config,
        space: android.graphics.ColorSpace.Named,
        composeSpace: androidx.compose.ui.graphics.colorspace.ColorSpace,
        viaShader: Boolean
    ): PathRow {
        val expected = color.convert(composeSpace).let { floatArrayOf(it.red, it.green, it.blue) }
        val measured = if (viaShader) WideGamutApi29.viaShader(color, config, space) else WideGamutApi29.solid(color, config, space)
        // 1.11 · API 28 이하가 하던 일 — toArgb() 로 sRGB 정수(잘림 · 8비트)로 만들어 넘긴다
        val legacy = WideGamutApi29.solid(Color(color.toArgb()), config, space)
        return PathRow(label, target, expected, measured, legacy)
    }

    val rows = mutableListOf(
        row("drawRect · 원문 VividP3Red", "ARGB_8888 · Display P3", VividP3Red, Bitmap.Config.ARGB_8888, p3, ColorSpaces.DisplayP3, false),
        row("Brush(같은 색 둘) · 원문 VividP3Red", "ARGB_8888 · Display P3", VividP3Red, Bitmap.Config.ARGB_8888, p3, ColorSpaces.DisplayP3, true),
        row(
            "drawRect · extSRGB 흰색 ×1.5", "RGBA_F16 · Extended sRGB",
            Color(1.5f, 1.5f, 1.5f, 1f, ColorSpaces.ExtendedSrgb), Bitmap.Config.RGBA_F16, extended, ColorSpaces.ExtendedSrgb, false
        )
    )
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        rows += row(
            "drawRect · BT2020-HLG (0.9, 0.2, 0.1)", "RGBA_F16 · Extended sRGB",
            Color(0.9f, 0.2f, 0.1f, 1f, ColorSpaces.Bt2020Hlg), Bitmap.Config.RGBA_F16, extended, ColorSpaces.ExtendedSrgb, false
        )
    }
    return rows
}

@RequiresApi(Build.VERSION_CODES.Q)
@Composable
private fun ComposePathCard() {
    val rows = remember { pathRows() }
    LaunchedEffect(rows) {
        rows.forEach { WideGamutProbe.log("path ${it.label} expected=${WideGamutLab.fmt(it.expected)} measured=${WideGamutLab.fmt(it.measured)} legacy=${WideGamutLab.fmt(it.legacy)}") }
    }

    SectionCard(
        title = "🧪 Compose 는 색 공간째 넘기는가 (1.12 변경)",
        description = "Compose 로 오프스크린 비트맵(그 칸의 저장 형식 · 색 공간)에 그린 뒤 픽셀을 그 공간 성분으로 읽는다 — 화면이 광색역이 " +
            "아니어도 'Compose 가 무엇을 넘겼나' 가 남는다. 1.11 은 Paint 색을 toArgb()(sRGB 로 잘라 8비트)로 넣었고, 1.12 부터 API 29+ 는 " +
            "Paint.setColor(long) · 그라데이션 color long 으로 색 공간째 넣는다(ui-graphics 1.11.4 ↔ 1.12.1 소스). " +
            "'그린 값' 이 '기대' 와 같으면 색 공간째 전달, 'toArgb 로 넘긴 값' 은 옛 경로가 남겼을 값이다.",
        containerColor = Color(0xFFE8F5E9)
    ) {
        rows.forEach { row ->
            Text(row.label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2E7D32))
            SmallLabel("그린 곳 ${row.target}")
            SmallLabel("기대     ${WideGamutLab.fmt(row.expected)}")
            SmallLabel("그린 값  ${WideGamutLab.fmt(row.measured)}")
            SmallLabel("toArgb  ${WideGamutLab.fmt(row.legacy)}")
            val kept = WideGamutLab.maxComponentGap(row.expected, row.measured) < 0.01f
            SmallLabel(if (kept) "→ 색 공간째 전달됨" else "→ 기대와 다름 (최대 차 ${WideGamutLab.fmt(floatArrayOf(WideGamutLab.maxComponentGap(row.expected, row.measured)))})")
            Spacer(modifier = Modifier.height(6.dp))
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            SmallLabel("BT2020-HLG 줄은 API 34+ — 그 아래에서 Compose 는 HLG · PQ 색을 sRGB 로 바꿔 넘긴다(toColorLong)")
        }
    }
}

// ==================== 4. 그라데이션 ====================

private class MiddleRow(val label: String, val middle: Color)

@RequiresApi(Build.VERSION_CODES.Q)
private fun middleRows(): List<MiddleRow> {
    val srgb = android.graphics.ColorSpace.Named.SRGB
    val red = SrgbRed
    val green = SrgbGreen
    fun srgbMiddle(colors: List<Color>): Color =
        WideGamutApi29.gradientMiddle(colors, Bitmap.Config.ARGB_8888, srgb).let { Color(it[0], it[1], it[2]) }

    val linearRed = red.convert(ColorSpaces.LinearSrgb)
    val linearGreen = green.convert(ColorSpaces.LinearSrgb)
    val linearTarget = WideGamutApi29.gradientMiddle(
        listOf(red, green), Bitmap.Config.RGBA_F16, android.graphics.ColorSpace.Named.LINEAR_EXTENDED_SRGB
    ).let { Color(it[0], it[1], it[2], 1f, ColorSpaces.LinearExtendedSrgb).convert(ColorSpaces.Srgb) }

    return listOf(
        MiddleRow("계산: sRGB 값 그대로 반반", WideGamutLab.naiveSrgbMix(red, green, 0.5f)),
        MiddleRow("Brush(빨강, 초록) — sRGB 비트맵", srgbMiddle(listOf(red, green))),
        MiddleRow("Brush(선형 sRGB 빨강, 초록) — sRGB 비트맵", srgbMiddle(listOf(linearRed, linearGreen))),
        MiddleRow("Brush(빨강, 초록) — 선형 F16 비트맵", linearTarget),
        MiddleRow("Brush(Oklab 정지점 9개) — sRGB 비트맵", srgbMiddle(WideGamutLab.oklabStops(red, green, 9)))
    )
}

@RequiresApi(Build.VERSION_CODES.Q)
@Composable
private fun GradientCard() {
    val rows = remember { middleRows() }
    LaunchedEffect(rows) {
        rows.forEach { WideGamutProbe.log("middle ${it.label} ${WideGamutLab.fmt(it.middle)} L=${WideGamutLab.relativeLuminance(it.middle)}") }
    }

    SectionCard(
        title = "🌈 그라데이션은 어느 공간에서 섞이나",
        description = "원문은 '넓은 · 선형 공간에서 보간하면 가운데가 탁하지 않다' 고 한다. Compose Brush 에는 보간 공간 설정이 없다. " +
            "아래는 빨강→초록 가운데(진행 0.5) 픽셀이다. 끝 색을 선형 sRGB 색으로 줘도 그리는 곳이 sRGB 비트맵이면 가운데가 같고, " +
            "그리는 곳(비트맵)을 선형으로 바꾸면 달라진다 — 섞는 공간은 색이 아니라 그리는 곳이 정한다. Brush 로 공간을 바꾸려면 " +
            "정지점을 Compose lerp(Oklab 보간)로 미리 계산해 넣는다. 창도 같다 — 2번 카드의 그라데이션 줄은 sRGB 창에서 sRGB 로, " +
            "광색역 모드로 바뀐 창(색 관리 화면)에서 P3 로 섞였다.",
        containerColor = Color(0xFFFFFDE7)
    ) {
        StripLabel("Brush(빨강, 초록)")
        Strip(Brush.horizontalGradient(listOf(SrgbRed, SrgbGreen)))
        StripLabel("Brush(선형 sRGB 빨강, 초록)")
        Strip(Brush.horizontalGradient(listOf(SrgbRed.convert(ColorSpaces.LinearSrgb), SrgbGreen.convert(ColorSpaces.LinearSrgb))))
        StripLabel("Brush(Oklab 정지점 9개 — lerp)")
        Strip(Brush.horizontalGradient(WideGamutLab.oklabStops(SrgbRed, SrgbGreen, 9)))
        Spacer(modifier = Modifier.height(8.dp))
        rows.forEach { row ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .width(20.dp)
                        .height(20.dp)
                        .background(row.middle, RoundedCornerShape(4.dp))
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    SmallLabel(row.label)
                    SmallLabel(
                        "가운데 ${WideGamutLab.fmt(row.middle)} · 휘도 " +
                            WideGamutLab.fmt(floatArrayOf(WideGamutLab.relativeLuminance(row.middle)))
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}

// ==================== 5. 색 공간을 섞은 Brush ====================

@RequiresApi(Build.VERSION_CODES.Q)
@Composable
private fun MixedSpaceCard() {
    val results = remember {
        listOf(
            "Brush(Color.White, P3 색)" to WideGamutApi29.tryShader(listOf(Color.White, VividP3Red)),
            "Brush(Color.Transparent, P3 색)" to WideGamutApi29.tryShader(listOf(Color.Transparent, VividP3Red)),
            "Brush(둘 다 P3 로 convert)" to WideGamutApi29.tryShader(
                WideGamutLab.unify(listOf(Color.White, VividP3Red), ColorSpaces.DisplayP3)
            )
        )
    }
    LaunchedEffect(results) {
        results.forEach { (label, r) -> WideGamutProbe.log("mixed $label → $r") }
    }

    SectionCard(
        title = "⚠️ 색 공간을 섞은 Brush",
        description = "1.12 부터 API 29+ 그라데이션은 색을 색 공간째(color long) 플랫폼 LinearGradient 에 넘긴다. 그런데 플랫폼은 " +
            "'모든 색이 같은 ColorSpace' 여야 하고(Shader.detectColorSpace), Compose Brush 는 색을 한 공간으로 모으지 않는다. " +
            "Color.White · Color.Transparent 는 sRGB 라 P3 색과 한 Brush 에 넣으면 그리는 순간 예외 — 아래는 그 셰이더를 " +
            "try 안에서 직접 만들어 본 결과다(화면에 그리면 앱이 죽는다). 1.11 은 정수 색이라 이 예외가 없었다.",
        containerColor = Color(0xFFFFEBEE)
    ) {
        results.forEach { (label, result) ->
            Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFFC62828))
            SmallLabel("→ $result")
            Spacer(modifier = Modifier.height(4.dp))
        }
        StripLabel("고친 것: 흰색을 P3 로 convert 해서 한 Brush 에")
        Strip(Brush.horizontalGradient(WideGamutLab.unify(listOf(Color.White, VividP3Red), ColorSpaces.DisplayP3)))
        Spacer(modifier = Modifier.height(8.dp))
        CodeBox(
            "// ❌ sRGB(Color.White) + P3 — API 29+ 에서 그릴 때 IllegalArgumentException\n" +
                "Brush.horizontalGradient(listOf(Color.White, vividP3Red))\n\n" +
                "// ✅ 넓은 쪽 공간으로 모은다(좁은 쪽으로 모으면 P3 색이 잘린다)\n" +
                "Brush.horizontalGradient(listOf(Color.White, vividP3Red).map { it.convert(ColorSpaces.DisplayP3) })"
        )
    }
}

// ==================== 6. 사진 비트맵 ====================

@RequiresApi(Build.VERSION_CODES.Q)
@Composable
private fun BitmapCard() {
    val start = remember { Color(0.55f, 0.08f, 0.10f, 1f, ColorSpaces.DisplayP3) }
    val end = remember { Color(1f, 0.25f, 0f, 1f, ColorSpaces.DisplayP3) }
    val variants by produceState<List<WideGamutApi29.BitmapVariant>?>(null) {
        value = withContext(Dispatchers.Default) { WideGamutApi29.bitmapVariants(start, end, 512, 24) }
        value?.forEach {
            WideGamutProbe.log(
                "bitmap ${it.label} space=${it.space} levels=${it.levels} run=${it.averageRun} end=${it.endInP3?.p3()} ${it.note}"
            )
        }
    }

    SectionCard(
        title = "🖼️ 사진 비트맵 — RGB_565 · HARDWARE · F16",
        description = "Display P3 로 그린 채도 높은 그라데이션(ARGB_8888 · 512px)을 다른 저장 형식으로 copy() 한다. 저장된 색 공간, " +
            "가운데 줄 빨강 성분의 서로 다른 단계 수(적을수록 띠가 굵다)와 띠 하나의 평균 폭, 오른쪽 끝 색을 P3 성분으로 읽어 " +
            "비교한다. 원문은 'HARDWARE(Coil · Glide 기본)를 쓰고 RGB_565 는 피하라' 고 한다 — SM-A725F 에서 RGB_565 는 색 공간 " +
            "태그(Display P3)는 남지만 단계가 116 → 15, 띠 폭이 1.3 → 10.4px 로 굵어지고, HARDWARE 는 원본과 같았다. " +
            "Coil · Glide 의 기본값은 이 예제에서 따로 확인하지 않았다.",
        containerColor = Color(0xFFEDE7F6)
    ) {
        val list = variants
        if (list == null) {
            SmallLabel("만드는 중…")
            return@SectionCard
        }
        list.forEach { v ->
            Text(v.label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF4527A0))
            v.image?.let { image ->
                Image(
                    bitmap = image,
                    contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(28.dp)
                )
            }
            SmallLabel("색 공간 ${v.space}")
            SmallLabel("빨강 단계 ${v.levels}개 · 띠 평균 ${String.format(Locale.US, "%.1f", v.averageRun)}px")
            v.endInP3?.let { SmallLabel("오른쪽 끝 ${it.p3()} (그린 값 ${WideGamutLab.fmt(end)})") }
            if (v.note.isNotEmpty()) SmallLabel(v.note)
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

// ==================== 7. 함정 ====================

@Composable
private fun TrapsCard() {
    SectionCard(
        title = "🪤 함정",
        description = "위 카드에서 본 것과 기기에서 따로 잰 것.",
        containerColor = Color(0xFFECEFF1)
    ) {
        NoteBox(
            "① 원문 코드의 조건 window.isWideColorGamut 은 '이미 광색역 모드' 일 때만 true — 기본 모드 창에서 이 조건으로는 " +
                "켜지지 않는다(1번 카드 버튼). 화면은 Configuration.isScreenWideColorGamut 로 본다."
        )
        Spacer(modifier = Modifier.height(6.dp))
        NoteBox(
            "② Display.isWideColorGamut 만 보고 켜면 안 된다 — 패널이 광색역이어도 시스템이 색 관리를 하지 않는 화면 모드" +
                "(SM-A725F 기본 '선명한 화면' = NATIVE)면 Configuration 이 false 이고, 그때 colorMode 요청은 ViewRootImpl 이 DEFAULT 로 " +
                "바꾼다. window.colorMode 를 읽으면 요청한 값(WIDE)이 그대로 나와 켜진 것처럼 보이니, 실제 렌더 여부는 window.isWideColorGamut 으로 본다. " +
                "같은 기기도 사용자가 '자연스러운 화면' 으로 바꾸면 true 가 되고 WIDE 칸이 살아난다 — 결과가 기기 설정 하나로 갈린다."
        )
        Spacer(modifier = Modifier.height(6.dp))
        NoteBox(
            "③ 원문 onDispose 는 DEFAULT 로 덮는다 — 매니페스트(android:colorMode) · 다른 화면이 켜 둔 값도 같이 꺼진다. " +
                "들어올 때 값을 기억했다가 돌린다."
        )
        Spacer(modifier = Modifier.height(6.dp))
        NoteBox(
            "④ API 26~28 은 창을 광색역으로 바꿀 수 있어도 Compose 가 색을 toArgb() 로 sRGB 로 잘라 넘긴다(1.13 도 " +
                "setNativeColor 의 API 29 분기). P3 색이 그 기기에서는 sRGB 끝 색으로 나온다."
        )
        Spacer(modifier = Modifier.height(6.dp))
        NoteBox(
            "⑤ sRGB 색(Color.White · Color.Transparent · Color(0xFF…))과 P3 색을 한 Brush 에 넣으면 API 29+ 에서 그릴 때 " +
                "IllegalArgumentException(5번 카드). 넓은 공간으로 convert 해서 모은다."
        )
        Spacer(modifier = Modifier.height(6.dp))
        NoteBox(
            "⑥ 광색역으로 바뀐 창의 screencap PNG 는 Display P3 ICC 프로필 + P3 값으로 저장된다(SM-A725F '자연스러운 화면'). " +
                "그래서 같은 sRGB 빨강 칸이 기본 모드 캡처에서는 (255, 0, 0), 광색역 캡처에서는 (234, 51, 35) 로 읽힌다 — ICC 를 보지 않고 " +
                "숫자로 비교하는 도구에서는 두 캡처가 다르다."
        )
        Spacer(modifier = Modifier.height(6.dp))
        NoteBox(
            "⑦ 광색역 창이 앞에 있으면 디스플레이 전체 색 모드가 SRGB → DISPLAY_P3 로 바뀐다. 이 기기의 창 버퍼는 그때도 8비트" +
                "(RGBA_8888)라 버퍼 크기는 같았다 — 원문의 '대역폭' 차이는 이 기기에서 보이지 않았고, 전력은 재지 않았다."
        )
    }
}

// ==================== 공통 조각 ====================

@Composable
private fun Strip(brush: Brush) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(28.dp)
    ) {
        drawRect(brush)
    }
    Spacer(modifier = Modifier.height(4.dp))
}

@Composable
private fun StripLabel(text: String) {
    Text(text, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF455A64))
}

@Composable
private fun SectionCard(
    title: String,
    description: String,
    containerColor: Color,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFF212121))
            Spacer(modifier = Modifier.height(6.dp))
            Text(description, fontSize = 13.sp, color = Color(0xFF424242), lineHeight = 19.sp)
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text("$label: ", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF455A64))
        Text(value, fontSize = 12.sp, color = Color(0xFF424242), fontFamily = FontFamily.Monospace)
    }
}

@Composable
private fun SmallLabel(text: String) {
    Text(
        text = text,
        fontSize = 11.sp,
        color = Color(0xFF616161),
        fontFamily = FontFamily.Monospace,
        lineHeight = 15.sp,
        modifier = Modifier.padding(top = 2.dp)
    )
}

@Composable
private fun CodeBox(code: String) {
    Text(
        text = code,
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF263238), RoundedCornerShape(8.dp))
            .horizontalScroll(rememberScrollState())
            .padding(10.dp),
        fontSize = 10.sp,
        lineHeight = 14.sp,
        color = Color(0xFFE0E0E0),
        fontFamily = FontFamily.Monospace
    )
}

@Composable
private fun NoteBox(text: String) {
    Text(
        text = text,
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0x14000000), RoundedCornerShape(8.dp))
            .padding(10.dp),
        fontSize = 12.sp,
        lineHeight = 17.sp,
        color = Color(0xFF424242)
    )
}

@Composable
private fun DemoButton(text: String, color: Color, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = color),
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(text, fontSize = 12.sp)
    }
}
