package com.example.composesample.presentation.example.component.ui.text

import android.os.Build
import android.text.SpannableString
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.text.vertical.TextOrientation
import androidx.text.vertical.compose.VerticalText
import androidx.text.vertical.compose.VerticalTextStyle
import com.example.composesample.presentation.MainHeader
import java.util.Locale
import kotlin.math.ceil

private val Ink = Color(0xFF263238)
private val Muted = Color(0xFF616161)
private val PageBg = Color(0xFFF7F8FA)
private val StageBg = Color(0xFFF1F3F4)
private val OkColor = Color(0xFF2E7D32)
private val BadColor = Color(0xFFC62828)
private val Accent = Color(0xFF1565C0)

private val VtStyle = VerticalTextStyle(fontSize = VT_FONT_SP.sp, color = Ink)
private val BodyStyle = TextStyle(fontSize = VT_FONT_SP.sp, color = Ink)

/** ① 높이 선택지 — 가로 Text 는 같은 길이를 폭으로 받는다 */
private val PARAGRAPH_HEIGHTS = listOf(120.dp, 160.dp, 200.dp)

/** ② 무대 높이 — 세 방향 모두 열 하나에 들어가는 높이(API 36 세운 라틴이 가장 길다) */
private val ORIENTATION_STAGE = 300.dp

/** ④ 무대 높이 · 좁은 폭에 들어가는 열 수 */
private val CONSTRAINT_STAGE = 140.dp
private const val NARROW_COLUMNS = 3

/** ⓘ 반쪽 폭 상자 두 개의 높이 — 140dp 면 반쪽 폭에 열이 다 안 들어가 끝 열이 잘린다(④ b 의 함정) */
private val PLATFORM_STAGE = 180.dp

/** 한 칸 대조 결과 — 잰 값이 0 이면 아직 안 잰 것 */
private data class Check(val card: String, val key: String, val measured: Int, val expected: Float)

@Composable
fun VerticalTextExampleUI(onBackEvent: () -> Unit) {
    val density = LocalDensity.current
    val em = with(density) { VT_FONT_SP.sp.toPx() }
    val metrics = remember(em) { VerticalMetrics(em) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PageBg)
    ) {
        MainHeader(
            title = "세로 쓰기 VerticalText",
            onBackIconClicked = onBackEvent
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item { OverviewCard() }
            item { ParagraphCard(metrics) }
            item { OrientationCard(metrics) }
            item { WidthCard(metrics) }
            item { ConstraintCard(metrics) }
            item { RebuildCard() }
            item { PlatformCard() }
        }
    }
}

@Composable
private fun SectionCard(title: String, subtitle: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(text = title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Ink)
            Text(text = subtitle, fontSize = 12.sp, color = Muted, lineHeight = 18.sp)
            content()
        }
    }
}

@Composable
private fun CodeLine(code: String) {
    Text(
        text = code,
        fontSize = 10.sp,
        fontFamily = FontFamily.Monospace,
        color = Ink,
        lineHeight = 14.sp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(Accent.copy(alpha = 0.06f))
            .padding(8.dp)
    )
}

/** 잰 값 · 기대값 한 줄 — 둘 다 px, 괄호에 em 배수 */
@Composable
private fun CheckRow(label: String, check: Check, em: Float) {
    val measured = check.measured
    val ok = measured > 0 && pxMatches(measured, check.expected)
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(text = label, fontSize = 11.sp, color = Ink, modifier = Modifier.weight(1f))
        Text(
            text = if (measured > 0) "${measured}px(${emText(measured / em)})" else "—",
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace,
            color = Ink
        )
        Text(
            text = "기대 ${ceil(check.expected).toInt()}px",
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace,
            color = Muted
        )
        Text(
            text = if (measured == 0) "…" else if (ok) "일치" else "다름",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = if (ok) OkColor else BadColor
        )
    }
}

private fun emText(value: Float): String = String.format(Locale.US, "%.2fem", value)

/** 잰 값이 바뀔 때마다 logcat 에 남긴다(아직 안 잰 칸은 건너뛴다) */
@Composable
private fun LogChecks(checks: List<Check>) {
    LaunchedEffect(checks) {
        checks.filter { it.measured > 0 }.forEach {
            Log.i(VT_LOG_TAG, vtProbeLine(it.card, it.key, it.measured, it.expected))
        }
    }
}

@Composable
private fun OverviewCard() {
    SectionCard(
        title = "androidx.text 세로 쓰기 1.0.0",
        subtitle = "VerticalText 는 열을 오른쪽에서 왼쪽으로 쌓는다. 열 수는 받은 높이가 정하고 폭은 그 열들을 따라간다. " +
            "배치 결과를 돌려주지 않아(onTextLayout 없음) 크기는 onSizeChanged 로 재고, 기대값은 라이브러리 소스 규칙을 " +
            "플랫폼 Paint 로 다시 계산해 대조한다. 이 기기 API ${Build.VERSION.SDK_INT}."
    ) {
        CodeLine(
            "implementation(\"androidx.text:text-vertical-compose:1.0.0\")\n\n" +
                "VerticalText(\n" +
                "    text = remember { buildVerticalText {\n" +
                "        text(\"세로 \"); combineUpright(\"12\"); text(\"월\")\n" +
                "        withRuby(\"한자\") { text(\"漢字\") }\n" +
                "        withEmphasis { text(\"강조\") }\n" +
                "    } },\n" +
                "    modifier = Modifier.height(160.dp), // 높이 제약이 열을 만든다\n" +
                "    style = VerticalTextStyle(fontSize = 18.sp),\n" +
                ")"
        )
    }
}

@Composable
private fun ParagraphCard(metrics: VerticalMetrics) {
    val em = metrics.em
    var heightDp by remember { mutableStateOf(PARAGRAPH_HEIGHTS[1]) }
    var size by remember { mutableStateOf(IntSize.Zero) }
    var horizontalLines by remember { mutableIntStateOf(0) }
    val heightPx = with(LocalDensity.current) { heightDp.roundToPx() }
    val columns = remember(heightPx, metrics) { metrics.layoutColumns(VT_PARAGRAPH, heightPx.toFloat()) }
    val widthCheck = Check("paragraph", "width_h${heightDp.value.toInt()}", size.width, columns * em)
    LogChecks(listOf(widthCheck))

    SectionCard(
        title = "① 가로 Text 와 나란히 — 높이가 열 수를 정한다",
        subtitle = "같은 문단을 VerticalText(높이 고정)와 가로 Text(같은 길이를 폭으로)에 둔다. 보통 글자만 있으면 열 하나가 1em 이라 " +
            "폭 ÷ 1em = 열 수다. 기대 열 수는 라이브러리 공개 API VerticalTextLayout(…, height).lineCount 로 계산한다."
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PARAGRAPH_HEIGHTS.forEach { h ->
                FilterChip(selected = h == heightDp, onClick = { heightDp = h }, label = { Text("높이 ${h.value.toInt()}dp") })
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(heightDp)
                .background(StageBg),
            contentAlignment = Alignment.TopEnd
        ) {
            VerticalText(
                text = VT_PARAGRAPH,
                modifier = Modifier
                    .border(0.5.dp, Muted)
                    .onSizeChanged { size = it },
                style = VtStyle
            )
        }
        Text(
            text = VT_PARAGRAPH,
            style = BodyStyle,
            onTextLayout = { horizontalLines = it.lineCount },
            modifier = Modifier
                .width(heightDp)
                .background(StageBg)
        )
        CheckRow("폭 = 열 수 × 1em", widthCheck, em)
        Text(
            text = "열 수 ${columnsFromWidth(size.width, em)}(기대 $columns) · 가로 Text 줄 수 $horizontalLines(폭 ${heightDp.value.toInt()}dp) · " +
                "열 높이 ${size.height}px ≤ ${heightPx}px",
            fontSize = 12.sp,
            color = Ink
        )
    }
}

@Composable
private fun OrientationCard(metrics: VerticalMetrics) {
    val em = metrics.em
    val modes = listOf(TextOrientation.Mixed, TextOrientation.Upright, TextOrientation.Sideways)
    val sizes = remember { mutableStateMapOf<TextOrientation, IntSize>() }
    val checks = modes.map { mode ->
        Check("orientation", mode.name, sizes[mode]?.height ?: 0, metrics.columnHeight(VT_ORIENTATION_SAMPLE, mode))
    }
    LogChecks(checks)

    SectionCard(
        title = "② 글자 방향 — Mixed · Upright · Sideways",
        subtitle = "Mixed(기본)는 유니코드 Vertical_Orientation 으로 한글 · 한자는 세우고 라틴 · 숫자 · 물음표는 눕힌다. " +
            "열 높이 기대값: 눕힌 글자 = 가로 advance, 세운 글자 = API 36+ 는 글꼴 세로 advance(VERTICAL_TEXT_FLAG), " +
            "그 아래는 글자마다 1em(라이브러리 백포트의 가정)."
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(ORIENTATION_STAGE)
                .background(StageBg)
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            modes.forEach { mode ->
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(text = mode.name, fontSize = 11.sp, color = Muted)
                    VerticalText(
                        text = VT_ORIENTATION_SAMPLE,
                        modifier = Modifier
                            .border(0.5.dp, Muted)
                            .onSizeChanged { sizes[mode] = it },
                        style = VtStyle,
                        orientation = mode
                    )
                }
            }
        }
        checks.forEach { CheckRow("${it.key} 열 높이", it, em) }
        Text(
            text = "Upright 는 라틴도 한 글자씩 세운다. API 36 미만은 'i' 도 'W' 도 1em, 36+ 는 글꼴의 세로 advance — " +
                "세로 메트릭(vmtx)이 없는 라틴 글꼴은 그 값이 1em 과 다르다(두 에뮬 대조는 exampleGuide).",
            fontSize = 12.sp,
            color = Ink,
            lineHeight = 18.sp
        )
    }
}

@Composable
private fun WidthCard(metrics: VerticalMetrics) {
    val em = metrics.em
    val density = LocalDensity.current
    val texts = remember(density) { WidthCase.entries.associateWith { widthCaseText(it, density) } }
    val sizes = remember { mutableStateMapOf<WidthCase, IntSize>() }
    val expected = remember(metrics) {
        WidthCase.entries.associateWith { case ->
            val tcy = metrics.widthCaseTcy(case)
            Triple(expectedWidthEm(case, tcy) * em, metrics.widthCaseHeight(case), tcy)
        }
    }
    val checks = WidthCase.entries.flatMap { case ->
        val (w, h, _) = expected.getValue(case)
        listOf(
            Check("width", "${case.name}_w", sizes[case]?.width ?: 0, w),
            Check("width", "${case.name}_h", sizes[case]?.height ?: 0, h)
        )
    }
    LogChecks(checks)

    SectionCard(
        title = "③ 열 폭을 바꾸는 장식 — 가로짜기 · 루비 · 권점",
        subtitle = "테두리가 VerticalText 의 크기다. 가로짜기는 글자 폭이 1em 을 넘으면 열이 1.1em 으로 넓어지고(10% 넘게 넘치면 " +
            "가로로 눌러 담는다), 루비는 0.5em, 권점은 0.5em 을 오른쪽에 더한다. 눕힌 라틴(f)의 권점은 폭도 그림도 없다."
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .background(StageBg)
                .padding(8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            WidthCase.entries.forEachIndexed { index, case ->
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(text = "${'a' + index}", fontSize = 11.sp, color = Muted)
                    VerticalText(
                        text = texts.getValue(case),
                        modifier = Modifier
                            .border(0.5.dp, Muted)
                            .onSizeChanged { sizes[case] = it },
                        style = VtStyle
                    )
                }
            }
        }
        WidthCase.entries.forEachIndexed { index, case ->
            val (w, h, tcy) = expected.getValue(case)
            val squeeze = tcy?.let { String.format(Locale.US, " · 글자 폭 %.3fem → 가로 %.4f배", it.textEm, it.scaleX) } ?: ""
            Text(text = "${'a' + index}. ${case.label} '${case.note}'$squeeze", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Ink)
            CheckRow("  폭", Check("width", case.name, sizes[case]?.width ?: 0, w), em)
            CheckRow("  높이", Check("width", case.name, sizes[case]?.height ?: 0, h), em)
        }
        CodeLine(
            "// 우회: 라틴에 권점이 필요하면 세워서 쓴다(g)\n" +
                "withEmphasis { upright(\"Text\") }"
        )
    }
}

@Composable
private fun ConstraintCard(metrics: VerticalMetrics) {
    val em = metrics.em
    val density = LocalDensity.current
    val stagePx = with(density) { CONSTRAINT_STAGE.roundToPx() }
    val singleHeight = remember(metrics) { metrics.columnHeight(VT_PARAGRAPH, TextOrientation.Mixed) }
    val stageColumns = remember(metrics, stagePx) { metrics.layoutColumns(VT_PARAGRAPH, stagePx.toFloat()) }

    var unboundedSize by remember { mutableStateOf(IntSize.Zero) }
    var narrowMode by remember { mutableStateOf(NarrowMode.Clip) }
    var narrowSize by remember { mutableStateOf(IntSize.Zero) }
    var intrinsic by remember { mutableStateOf(IntSize.Zero) }
    val narrowWidth: Dp = with(density) { (NARROW_COLUMNS * em).toDp() }

    val checks = listOf(
        Check("constraint", "unbounded_w", unboundedSize.width, em),
        Check("constraint", "unbounded_h", unboundedSize.height, singleHeight),
        Check("constraint", "narrow_w_${narrowMode.name}", narrowSize.width, NARROW_COLUMNS * em),
        Check("constraint", "intrinsic_maxH", intrinsic.height, singleHeight),
        Check("constraint", "intrinsic_minW", intrinsic.width, stageColumns * em)
    )
    LogChecks(checks)

    SectionCard(
        title = "④ 제약 함정 — 높이 무한 · 폭 부족 · 고유 크기",
        subtitle = "LazyColumn · verticalScroll 안은 높이가 무한이라 문단 전체가 열 하나가 된다. 폭은 열 수를 바꾸지 못해 " +
            "모자라면 왼쪽(글의 끝) 열이 말없이 잘린다(말줄임 없음). 고유 높이 질의도 높이 무한으로 재서 열 하나 길이를 답한다."
    ) {
        Text(text = "(a) verticalScroll 안 — 높이 ${CONSTRAINT_STAGE.value.toInt()}dp 창, 스크롤해 끝까지 볼 수 있다", fontSize = 12.sp, color = Ink)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(CONSTRAINT_STAGE)
                .background(StageBg)
                .verticalScroll(rememberScrollState()),
            contentAlignment = Alignment.TopEnd
        ) {
            VerticalText(
                text = VT_PARAGRAPH,
                modifier = Modifier
                    .border(0.5.dp, Muted)
                    .onSizeChanged { unboundedSize = it },
                style = VtStyle
            )
        }
        CheckRow("  폭 = 1열", checks[0], em)
        CheckRow("  높이 = 문단 전체", checks[1], em)

        Text(text = "(b) 폭 ${NARROW_COLUMNS}em — 이 높이에 필요한 열 ${stageColumns}개", fontSize = 12.sp, color = Ink)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NarrowMode.entries.forEach { mode ->
                FilterChip(selected = mode == narrowMode, onClick = { narrowMode = mode }, label = { Text(mode.label, fontSize = 11.sp) })
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(CONSTRAINT_STAGE)
                .background(StageBg),
            contentAlignment = Alignment.TopEnd
        ) {
            VerticalText(
                text = VT_PARAGRAPH,
                modifier = Modifier
                    .width(narrowWidth)
                    .border(1.dp, Accent)
                    .onSizeChanged { narrowSize = it },
                style = VtStyle,
                overflow = narrowMode.overflow,
                maxColumns = narrowMode.maxColumns
            )
        }
        CheckRow("  폭 = ${NARROW_COLUMNS}em 로 깎임", checks[2], em)
        Text(
            text = "보이는 열 ${minOf(NARROW_COLUMNS, stageColumns)} · 테두리 밖 ${(stageColumns - NARROW_COLUMNS).coerceAtLeast(0)}열 — " +
                narrowMode.result,
            fontSize = 12.sp,
            color = Ink,
            lineHeight = 18.sp
        )

        Text(text = "(c) 높이 ${CONSTRAINT_STAGE.value.toInt()}dp 에 두고 고유 크기를 물었다", fontSize = 12.sp, color = Ink)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(CONSTRAINT_STAGE)
                .background(StageBg),
            contentAlignment = Alignment.TopEnd
        ) {
            VerticalText(
                text = VT_PARAGRAPH,
                modifier = Modifier.layout { measurable, constraints ->
                    // 측정할 때 고유 크기도 물어 기록한다(높이는 폭 제약만 주고, 폭은 무대 높이로)
                    val asked = IntSize(
                        measurable.minIntrinsicWidth(constraints.maxHeight),
                        measurable.maxIntrinsicHeight(constraints.maxWidth)
                    )
                    if (asked != intrinsic) intrinsic = asked
                    val placeable = measurable.measure(constraints)
                    layout(placeable.width, placeable.height) { placeable.place(0, 0) }
                },
                style = VtStyle
            )
        }
        CheckRow("  maxIntrinsicHeight = 열 하나 길이", checks[3], em)
        CheckRow("  minIntrinsicWidth(높이) = 열 수 × 1em", checks[4], em)
    }
}

/** ④ (b) 좁은 폭에서 넘친 열을 다루는 방식 */
private enum class NarrowMode(val label: String, val overflow: TextOverflow, val maxColumns: Int, val result: String) {
    Clip("Clip(기본)", TextOverflow.Clip, Int.MAX_VALUE, "넘친 열은 잘려 안 보인다. 말줄임표도 없다."),
    Visible("Visible", TextOverflow.Visible, Int.MAX_VALUE, "넘친 열이 테두리 왼쪽 밖으로 그려진다."),
    MaxColumns("maxColumns = $NARROW_COLUMNS", TextOverflow.Visible, NARROW_COLUMNS, "Visible 이어도 ${NARROW_COLUMNS}열만 그린다.")
}

@Composable
private fun RebuildCard() {
    val probes = remember { RebuildCase.entries.associateWith { RelayoutProbe() } }
    val tick = remember { mutableIntStateOf(0) }
    var running by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf<Map<RebuildCase, RebuildCount>>(emptyMap()) }

    if (running) {
        LaunchedEffect(Unit) {
            probes.values.forEach { it.reset() }
            repeat(VT_REBUILD_TICKS) {
                withFrameNanos { }
                tick.intValue++
            }
            // 마지막 틱의 측정이 끝나도록 두 프레임 더 기다린다
            repeat(2) { withFrameNanos { } }
            val counted = probes.mapValues { it.value.snapshot() }
            counted.forEach { (case, count) ->
                val expected = expectedRebuild(case, VT_REBUILD_TICKS)
                Log.i(
                    VT_LOG_TAG,
                    "card=rebuild key=${case.name} measures=${count.measures}/${expected.measures} " +
                        "builds=${count.builds}/${expected.builds} ok=${count == expected} sdk=${Build.VERSION.SDK_INT}"
                )
            }
            results = counted
            running = false
        }
    }

    SectionCard(
        title = "⑤ 같은 글을 다시 그릴 때 — 배치를 새로 만드나",
        subtitle = "두 번 거른다. ① 호출: VerticalText 는 text 를 equals 로 비교해 같으면 건너뛴다(1.0.0 바이트코드 · 이 앱 호출 지점 " +
            "확인). ② 측정: 다시 재면 캐시가 직전 입력과 equals 로 비교한다. Spanned 의 equals 는 span 을 equals 로 비교하는데 " +
            "RubySpan 등은 equals 가 없어 새 객체면 다르다. 프레임마다 $VT_REBUILD_TICKS 번 다시 그리며 측정 수와 새 배치 수를 센다."
    ) {
        Button(onClick = { running = true }, enabled = !running) {
            Text(if (running) "다시 그리는 중…" else "$VT_REBUILD_TICKS 번 다시 그리기")
        }
        RebuildCase.entries.forEach { case ->
            RebuildRow(case, probes.getValue(case), tick, results[case])
        }
    }
}

@Composable
private fun RebuildRow(case: RebuildCase, probe: RelayoutProbe, tick: MutableIntState, result: RebuildCount?) {
    val density = LocalDensity.current
    val remembered = remember(density, probe) { rebuildText(density, probe) }
    // 고유 높이 질의 행은 측정 안에서만 읽는다 — 나머지는 이 범위가 틱마다 다시 실행되게 여기서 읽는다
    val frames = if (case == RebuildCase.IntrinsicQuery) -1 else tick.intValue
    val text: CharSequence = when (case) {
        RebuildCase.Remembered, RebuildCase.IntrinsicQuery -> remembered
        // 일부러 remember 없이 — 다시 그릴 때마다 RubySpan · 탐침 span 이 새 객체가 된다
        RebuildCase.Rebuilt -> rebuildText(density, probe)
        // 새 문자열이지만 span 객체는 기억한 것 그대로 복사된다
        RebuildCase.CopiedSpans -> SpannableString(remembered)
    }
    val expected = expectedRebuild(case, VT_REBUILD_TICKS)
    val probeModifier = Modifier.then(
        RelayoutProbeElement(probe, askIntrinsic = case == RebuildCase.IntrinsicQuery, tick = if (case == RebuildCase.IntrinsicQuery) tick else null)
    )

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(width = 56.dp, height = 72.dp)
                .background(StageBg),
            contentAlignment = Alignment.TopEnd
        ) {
            VerticalText(text = text, modifier = probeModifier, style = VtStyle)
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = case.label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Ink)
            Text(text = case.code, fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = Muted)
            val line = result?.let {
                "측정 ${it.measures}회 · 새 배치 ${it.builds}회 (기대 ${expected.measures} · ${expected.builds})"
            } ?: "기대: 측정 ${expected.measures}회 · 새 배치 ${expected.builds}회"
            Text(
                text = line + if (frames >= 0) " · 다시 그림 $frames" else "",
                fontSize = 11.sp,
                color = when {
                    result == null -> Ink
                    result == expected -> OkColor
                    else -> BadColor
                }
            )
        }
    }
}

/**
 * 측정마다 [RelayoutProbe.window] 로 감싼다. askIntrinsic 이면 측정 앞에서 고유 높이를 한 번 묻는다(창 하나 더).
 * tick 을 주면 측정 안에서 읽어 틱마다 이 노드를 다시 재게 한다.
 */
private class RelayoutProbeElement(
    private val probe: RelayoutProbe,
    private val askIntrinsic: Boolean,
    private val tick: State<Int>?
) : ModifierNodeElement<RelayoutProbeNode>() {
    override fun create() = RelayoutProbeNode(probe, askIntrinsic, tick)

    override fun update(node: RelayoutProbeNode) {
        node.probe = probe
        node.askIntrinsic = askIntrinsic
        node.tick = tick
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "relayoutProbe"
        properties["askIntrinsic"] = askIntrinsic
    }

    override fun equals(other: Any?): Boolean =
        other is RelayoutProbeElement && other.probe === probe && other.askIntrinsic == askIntrinsic && other.tick === tick

    override fun hashCode(): Int = (System.identityHashCode(probe) * 31 + askIntrinsic.hashCode()) * 31 + System.identityHashCode(tick)
}

private class RelayoutProbeNode(
    var probe: RelayoutProbe,
    var askIntrinsic: Boolean,
    var tick: State<Int>?
) : Modifier.Node(), LayoutModifierNode {
    /** 측정 안에서 읽은 틱 — 읽기 자체가 목적이다(값을 바꾸면 이 노드를 다시 잰다) */
    private var seenTick = 0

    override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
        seenTick = tick?.value ?: seenTick
        if (askIntrinsic) {
            probe.window { measurable.maxIntrinsicHeight(constraints.maxWidth) }
        }
        val placeable = probe.window { measurable.measure(constraints) }
        return layout(placeable.width, placeable.height) { placeable.place(0, 0) }
    }
}

@Composable
private fun PlatformCard() {
    val flipped = remember { countTurnDiff(VT_PARAGRAPH, ::mixedTurn, ::turnBelowQ) }
    val simulated = remember { simulateBelowQ(VT_PARAGRAPH) }
    val annotated = remember {
        buildAnnotatedString {
            withStyle(SpanStyle(textDecoration = TextDecoration.Underline)) { append("밑줄 ") }
            withStyle(SpanStyle(fontWeight = FontWeight.W500)) { append("중간 ") }
            withStyle(SpanStyle(fontWeight = FontWeight.W600)) { append("굵게 ") }
            withStyle(SpanStyle(color = BadColor)) { append("색") }
        }
    }

    SectionCard(
        title = "ⓘ API 로 갈리는 곳 · 아직 막힌 API",
        subtitle = "에뮬에서 못 재는 갈림은 1.0.0 소스 기준이다. API 24~28 의 Mixed 판정은 블록 목록을 쓰는데 한글 블록이 없어 한글이 눕는다. " +
            "오른쪽은 그 규칙대로 눕는 덩어리에 Sideways span 을 씌워 이 기기에서 재현한 것이다(이 문단에서 판정이 갈리는 글자 ${flipped}자)."
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("이 기기(API ${Build.VERSION.SDK_INT})" to VT_PARAGRAPH, "API 28 이하 재현" to simulated).forEach { (label, text) ->
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(text = label, fontSize = 11.sp, color = Muted)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(PLATFORM_STAGE)
                            .background(StageBg),
                        contentAlignment = Alignment.TopEnd
                    ) {
                        VerticalText(text = text, style = VtStyle)
                    }
                }
            }
        }
        CodeLine(
            "// API 28 이하도 지원한다면: 한글만인 글은 Upright, 섞인 글은 한글 덩어리를 세운다\n" +
                "VerticalText(text, orientation = TextOrientation.Upright)\n" +
                "buildVerticalText { upright(\"세로쓰기\"); text(\" Compose\") }"
        )
        Text(text = "AnnotatedString — 가로 Text(위)와 VerticalText(오른쪽)", fontSize = 12.sp, color = Ink)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
            Text(text = annotated, style = BodyStyle, modifier = Modifier.weight(1f))
            VerticalText(text = annotated, modifier = Modifier.height(CONSTRAINT_STAGE), style = VtStyle)
        }
        Text(
            text = "• AnnotatedString 은 color · fontSize · fontWeight · fontStyle · background · letterSpacing 만 옮긴다. 밑줄 · 그림자 · " +
                "문단 스타일은 버리고, 굵기는 W600 기준 보통/굵게 둘뿐이다(W500 은 보통).\n" +
                "• 세운 글자 높이: API 36+ 글꼴 세로 advance · 그 아래 1em 가정(②). 가로짜기 칸 높이: API 34+ 그 글자의 글꼴 메트릭 · " +
                "그 아래 Paint 기본 메트릭.\n" +
                "• 1.0.0 에서 @RestrictTo(1.1.0-alpha01 에서 풀 예정): HorizontalText · FirstLineBottom · TextStyle.toVerticalTextStyle() · " +
                "VerticalTextLayout 의 columnWidth · contentHeight · getLineWidth/Height/Start/End · 범위 draw. 공개된 것은 생성자 · width · " +
                "lineCount · draw 뿐이라 열 수 · 넘침은 VerticalTextLayout 을 직접 만들어 lineCount 로 계산한다.",
            fontSize = 12.sp,
            color = Ink,
            lineHeight = 18.sp
        )
    }
}
