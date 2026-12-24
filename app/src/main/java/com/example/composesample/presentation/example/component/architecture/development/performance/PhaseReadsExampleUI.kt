package com.example.composesample.presentation.example.component.architecture.development.performance

import android.annotation.SuppressLint
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.example.composesample.presentation.MainHeader
import com.example.composesample.util.findActivity
import kotlinx.coroutines.launch
import java.util.Locale

private val Ink = Color(0xFF263238)
private val Muted = Color(0xFF757575)
private val StageBg = Color(0xFFF1F3F4)
private val BeforeColor = Color(0xFFC62828)
private val LayoutColor = Color(0xFFEF6C00)
private val AfterColor = Color(0xFF2E7D32)
private val BotGreen = Color(0xFF3DDC84)
private val SplashColor = Color(0xFF7E57C2)
private val BarBase = Color(0xFFE0E0E0)
private val BarHighlight = Color(0xFFFAFAFA)

/** ① 원문의 처음 값 · maxFontSize(220.sp)를 이 무대 크기에 맞춰 줄였다 */
private val HEADLINE_MAX_FONT = 40.sp
private const val BOT_ID = "bot"
private const val NARROW_FRACTION = 0.62f
private val SHORT_STAGE_HEIGHT = 150.dp
private const val LONG_MAX_LINES = 5
private const val SHORT_MAX_LINES = 4

/** 긴 글 — 줄 수가 글자 크기를 정한다(원문 헤드라인과 같은 처지) */
private val LongHeadlineText = buildAnnotatedString {
    append("나만의 ")
    appendInlineContent(BOT_ID, "[봇]")
    append(" 안드로이드 봇을 꾸며 보세요. 모자와 안경, 배경색까지 고르면 친구에게 보낼 카드가 만들어집니다.")
}

/** 짧은 글 — 봇 자리가 글자 크기를 정한다 */
private val ShortHeadlineText = buildAnnotatedString {
    append("나만의 ")
    appendInlineContent(BOT_ID, "[봇]")
    append(" 안드로이드 봇을 꾸며 보세요")
}
private val HeadlineStyle = TextStyle(fontWeight = FontWeight.Bold, color = Ink)

/** ② 원의 가장 큰 지름 */
private val SPLASH_MAX = 150.dp

/** ④ 무대 높이 · 줄 수(2줄은 다 들어가고 8줄은 넘친다) */
private val SCROLL_VIEWPORT = 120.dp
private const val FEW_ROWS = 2
private const val MANY_ROWS = 8

/** ⑤ 반짝임 주기 · 띠 폭 · 쓸고 지나가는 거리 · 스크롤 거리 */
private const val SHIMMER_MILLIS = 1_200
private val SHIMMER_BAND = 60.dp
private val SHIMMER_SWEEP = 360.dp
private val SKELETON_SCROLL_DISTANCE = 120.dp
private const val STALE_TOLERANCE_PX = 0.5f
private val SkeletonRowWidths = listOf(0.9f, 0.7f, 0.8f)

@Composable
fun PhaseReadsExampleUI(onBackEvent: () -> Unit) {
    // 기록이 LazyColumn 항목 재생성에도 남도록 화면 루트에 둔다
    val lab = remember { PhaseReadsLab() }
    val view = LocalView.current
    val window = remember(view) { view.context.findActivity()?.window }
    val refreshHz = remember(view) { view.display?.refreshRate ?: 60f }
    val meter = remember(window) { window?.let { IdleWindowMeter(it) } }
    DisposableEffect(meter) {
        onDispose { meter?.close() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF7F8FA))
    ) {
        MainHeader(
            title = "Compose 단계 읽기 · 역방향 쓰기",
            onBackIconClicked = onBackEvent
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                // 측정 창 안의 터치(스크롤 · 물결)는 그 자체가 프레임이라 결과를 무효로 표시한다 — 이벤트는 소비하지 않는다
                .pointerInput(lab) {
                    awaitPointerEventScope {
                        while (true) {
                            awaitPointerEvent(PointerEventPass.Initial)
                            lab.onUserTouch()
                        }
                    }
                },
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item { OverviewCard(lab) }
            item { PlaceholderCard(lab, meter, refreshHz) }
            item { GrowCard(lab, meter, refreshHz) }
            item { RotationCard(lab, meter, refreshHz) }
            item { ScrollEnabledCard(lab, meter, refreshHz) }
            item { SkeletonCard(lab, meter, refreshHz) }
            item { SummaryCard() }
        }
    }
}

// ==================== 공통 ====================

/** 카드가 화면에 있는 동안만 실행한다 — 카드가 빠지면 LaunchedEffect 취소로 측정도 멈춘다 */
@Composable
private fun RunEffect(lab: PhaseReadsLab, cases: List<PhaseCase>, meter: IdleWindowMeter?, refreshHz: Float) {
    LaunchedEffect(lab.runToken) {
        val case = lab.plan ?: return@LaunchedEffect
        if (case in cases && meter != null) lab.execute(case, meter, refreshHz)
    }
}

@Composable
private fun CaseCard(title: String, subtitle: String, content: @Composable ColumnScope.() -> Unit) {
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
private fun CodePair(before: String, after: String) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        CodeBlock(label = "전", color = BeforeColor, code = before)
        CodeBlock(label = "후", color = AfterColor, code = after)
    }
}

@Composable
private fun CodeBlock(label: String, color: Color, code: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.06f))
            .padding(8.dp)
    ) {
        Text(text = label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = color, modifier = Modifier.padding(end = 8.dp))
        Text(text = code, fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = Ink, lineHeight = 14.sp)
    }
}

private fun variantColor(variant: Variant): Color = when (variant) {
    Variant.Before -> BeforeColor
    Variant.LayoutRead -> LayoutColor
    Variant.After -> AfterColor
}

@Composable
private fun VariantChips(lab: PhaseReadsLab, case: PhaseCase) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text = "보기", fontSize = 12.sp, color = Muted)
        variantsOf(case).forEach { variant ->
            FilterChip(
                selected = lab.variantOf(case) == variant,
                onClick = { lab.select(case, variant) },
                enabled = lab.running == null,
                label = { Text(text = variant.label, fontSize = 12.sp) }
            )
        }
    }
}

@Composable
private fun RunButton(lab: PhaseReadsLab, case: PhaseCase, text: String) {
    Button(onClick = { lab.request(case) }, enabled = lab.running == null) {
        Text(
            text = if (lab.running == case) "재는 중…" else "$text (약 ${estimatedSeconds(case)}초)",
            fontSize = 13.sp
        )
    }
}

@Composable
private fun StatusLine(lab: PhaseReadsLab, cases: List<PhaseCase>) {
    val running = lab.running
    if (running != null && running in cases) {
        Text(text = lab.status, fontSize = 12.sp, color = LayoutColor)
    } else if (running == null && lab.status.contains("끝") && cases.any { lab.status.startsWith(it.label) }) {
        Text(text = lab.status, fontSize = 12.sp, color = Muted)
    }
}

@Composable
private fun ResultTable(lab: PhaseReadsLab, case: PhaseCase) {
    val variants = variantsOf(case)
    val results = variants.map { lab.results[case to it] }
    if (results.all { it == null }) {
        Text(text = "${case.label} — 아직 잰 결과가 없다", fontSize = 12.sp, color = Muted)
        return
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color(0xFFE0E0E0), RoundedCornerShape(8.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(text = case.label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Ink)
        Row {
            Spacer(modifier = Modifier.weight(1.3f))
            variants.forEach { variant ->
                Text(
                    text = variant.label,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = variantColor(variant),
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Row {
            Text(text = referenceOf(case).label, fontSize = 11.sp, color = Muted, modifier = Modifier.weight(1.3f))
            results.forEach { result ->
                Text(text = result?.reference?.toString() ?: "—", fontSize = 12.sp, color = Ink, modifier = Modifier.weight(1f))
            }
        }
        countersOf(case).forEach { counter ->
            Row(verticalAlignment = Alignment.Top) {
                Text(text = counter.label, fontSize = 11.sp, color = Ink, modifier = Modifier.weight(1.3f))
                results.forEach { result -> ResultCell(result, counter, Modifier.weight(1f)) }
            }
        }
        if (case == PhaseCase.IdleSkeleton) {
            Row {
                Text(text = "메인 CPU (5초)", fontSize = 11.sp, color = Ink, modifier = Modifier.weight(1.3f))
                results.forEach { result ->
                    Text(
                        text = result?.mainCpuMicros?.let { formatMillis(it) } ?: "—",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Ink,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
        results.filterNotNull().forEach { result ->
            result.note?.let { Text(text = "${result.variant.label}: $it", fontSize = 11.sp, color = Muted) }
            if (result.touched) {
                Text(text = "${result.variant.label}: 창 안에서 화면을 건드려 무효 — 다시 재 주세요", fontSize = 11.sp, color = BeforeColor)
            }
        }
    }
}

@Composable
private fun ResultCell(result: RunResult?, counter: Counter, modifier: Modifier) {
    val expect = result?.expect(counter)
    Column(modifier = modifier) {
        if (result == null || expect == null) {
            Text(text = "—", fontSize = 12.sp, color = Muted)
        } else {
            val ok = result.matches(counter) == true
            Text(
                text = "${result.counts[counter] ?: 0} ${if (ok) "✓" else "✗"}",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = if (ok) AfterColor else BeforeColor
            )
            Text(text = expect.label, fontSize = 10.sp, color = Muted)
        }
    }
}

private fun formatMillis(micros: Long): String = String.format(Locale.US, "%.1f ms", micros / 1000f)

/** 측정 횟수를 세는 레이아웃 노드 — 요소가 카운터로만 같음을 판정해 리컴포지션이 노드를 갱신(=측정 무효화)하지 않는다 */
private data class CountMeasuresElement(val counters: StageCounters) : ModifierNodeElement<CountMeasuresNode>() {
    override fun create() = CountMeasuresNode(counters)

    override fun update(node: CountMeasuresNode) {
        node.counters = counters
    }

    // 레이아웃 인스펙터에 이 modifier 가 무엇인지 드러낸다(기본 구현은 이름조차 비어 있다)
    override fun InspectorInfo.inspectableProperties() {
        name = "countMeasures"
    }
}

private class CountMeasuresNode(var counters: StageCounters) : LayoutModifierNode, Modifier.Node() {
    override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
        counters.inc(Counter.Measures)
        val placeable = measurable.measure(constraints)
        return layout(placeable.width, placeable.height) { placeable.place(0, 0) }
    }
}

private fun Modifier.countMeasures(counters: StageCounters): Modifier = this then CountMeasuresElement(counters)

/** 봇 그림 — 멈춘 그림이다(원문의 춤추는 봇은 프레임을 계속 만들어 세기를 흐린다) */
private fun DrawScope.drawBot(topLeft: Offset, side: Float) {
    val x = topLeft.x
    val y = topLeft.y
    drawArc(
        color = BotGreen,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = true,
        topLeft = Offset(x + side * 0.15f, y + side * 0.22f),
        size = Size(side * 0.7f, side * 0.56f)
    )
    drawLine(BotGreen, Offset(x + side * 0.32f, y + side * 0.28f), Offset(x + side * 0.22f, y + side * 0.1f), side * 0.04f, StrokeCap.Round)
    drawLine(BotGreen, Offset(x + side * 0.68f, y + side * 0.28f), Offset(x + side * 0.78f, y + side * 0.1f), side * 0.04f, StrokeCap.Round)
    drawCircle(Color.White, radius = side * 0.045f, center = Offset(x + side * 0.38f, y + side * 0.4f))
    drawCircle(Color.White, radius = side * 0.045f, center = Offset(x + side * 0.62f, y + side * 0.4f))
    drawRoundRect(
        color = BotGreen,
        topLeft = Offset(x + side * 0.15f, y + side * 0.54f),
        size = Size(side * 0.7f, side * 0.34f),
        cornerRadius = CornerRadius(side * 0.08f)
    )
}

// ==================== 0. 개요 ====================

@Composable
private fun OverviewCard(lab: PhaseReadsLab) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF37474F))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(text = "읽은 단계부터 다시 돈다", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Color.White)
            listOf(
                "한 프레임은 컴포지션 → 레이아웃(측정 · 배치) → 그리기 순서로 돈다.",
                "상태를 어느 단계에서 읽었느냐가, 그 상태가 바뀔 때 다시 도는 단계를 정한다 — 컴포지션에서 읽으면 셋 다, 레이아웃에서 읽으면 레이아웃 · 그리기, 그리기에서 읽으면 그리기만.",
                "역방향 쓰기: 앞 단계가 이미 읽은 상태를 뒤 단계(측정 · onTextLayout · 위치 콜백)에서 쓰는 것. 이번 프레임은 옛 값으로 끝나고 다음 프레임에 한 번 더 돈다.",
                "아래 다섯 사례는 Android 블로그(2026-12-15) 성능 스킬 글의 Androidify · Google Photos · Google Health 실례다. 원문은 ⑤ 의 CPU 말고는 숫자가 없어서, 같은 코드를 무대에 놓고 단계마다 센다.",
                "세는 법: 컴포지션은 SideEffect, 측정은 레이아웃 Modifier.Node, 그리기는 drawBehind 안 — 카운터는 평범한 정수다(상태로 세면 세는 일이 쓰기가 된다). " +
                    "지금 재는 카드의 무대에서 온 것만 센다 — 한 카드의 높이가 바뀌면 이웃 카드가 화면에 들어오며 처음 컴포즈 · 측정 · 그리기를 하는데, 그것까지 세면 '후' 에도 컴포지션이 찍힌다."
            ).forEach { line ->
                Text(text = "· $line", fontSize = 12.sp, color = Color.White.copy(alpha = 0.92f), lineHeight = 18.sp)
            }
            Text(text = lab.status, fontSize = 11.sp, color = Color(0xFFB0BEC5))
        }
    }
}

// ==================== ① Placeholder 크기 ====================

@Composable
private fun PlaceholderCard(lab: PhaseReadsLab, meter: IdleWindowMeter?, refreshHz: Float) {
    val case = PhaseCase.PlaceholderSize
    RunEffect(lab, listOf(case, PhaseCase.PlaceholderLoop), meter, refreshHz)
    CaseCard(
        title = "① Placeholder 크기를 onTextLayout 에서 쓰기 (Androidify #220)",
        subtitle = "자동 크기 글자 사이에 봇을 넣은 헤드라인. 전: Placeholder 크기를 컴포지션에서 읽고 onTextLayout(측정 중)에서 " +
            "글자 크기 × 3.5 로 쓴다 → 폭이 바뀐 프레임은 옛 크기로 그리고, 다음 프레임에 다시 컴포즈 · 배치한다. " +
            "이 쓰기는 '자리 크기 → 글자 크기 → 자리 크기' 되먹임이라, 긴 글(줄 수가 글자 크기를 정함)은 한두 번 더 돌고 멈추지만" +
            "(원문 '두 번째 프레임에 바로잡힘') 짧은 글(봇 자리가 글자 크기를 정함)은 두 크기를 오가며 바꾸기를 멈춰도 계속 돈다. " +
            "후: 3.5.em — 텍스트 배치 중에 그 글자 크기로 풀려 상태도 콜백도 없다."
    ) {
        CodePair(
            before = "var placeHolderSize by remember { mutableStateOf(40.sp) }\n" +
                "Placeholder(width = placeHolderSize, …)  // 컴포지션 읽기\n" +
                "onTextLayout = { placeHolderSize =\n" +
                "    it.layoutInput.style.fontSize * 3.5f }  // 레이아웃 쓰기",
            after = "Placeholder(width = 3.5.em, height = 3.5.em, …)"
        )
        VariantChips(lab, case)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(text = "글", fontSize = 12.sp, color = Muted)
            listOf(false to "긴 글 · 높이 자유", true to "짧은 글 · 높이 150dp").forEach { (short, label) ->
                FilterChip(
                    selected = lab.shortHeadline == short,
                    onClick = { lab.shortHeadline = short },
                    enabled = lab.running == null,
                    label = { Text(text = label, fontSize = 12.sp) }
                )
            }
        }
        PlaceholderStage(lab)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            OutlinedButton(onClick = { lab.wide = !lab.wide }, enabled = lab.running == null) {
                Text(text = if (lab.wide) "폭 줄이기" else "폭 넓히기", fontSize = 13.sp)
            }
            RunButton(lab, case, "긴 글 재기")
            RunButton(lab, PhaseCase.PlaceholderLoop, "짧은 글 재기")
        }
        StatusLine(lab, listOf(case, PhaseCase.PlaceholderLoop))
        ResultTable(lab, case)
        ResultTable(lab, PhaseCase.PlaceholderLoop)
        Text(
            text = "어긋난 프레임 = 그린 배치의 Placeholder 폭이 그 배치 글자 크기 × 3.5 와 1.5px 넘게 다른 그리기. " +
                "멈춘 뒤 1초 배치 = 마지막으로 폭을 바꾸고 0.45초 뒤부터 1초 동안의 텍스트 배치 수. " +
                "원문의 처음 값 220.sp 는 무대에 맞춰 40.sp 로 줄였다.",
            fontSize = 11.sp,
            color = Muted,
            lineHeight = 16.sp
        )
    }
}

@Composable
private fun PlaceholderStage(lab: PhaseReadsLab) {
    val variant = lab.variantOf(PhaseCase.PlaceholderSize)
    val fraction = if (lab.wide) 1f else NARROW_FRACTION
    val short = lab.shortHeadline
    // 긴 글은 높이를 묶지 않는다(LazyColumn 안이라 최대 높이가 무한) — maxLines 만 넘침으로 센다
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (short) Modifier.height(SHORT_STAGE_HEIGHT) else Modifier)
            .clip(RoundedCornerShape(8.dp))
            .background(StageBg)
    ) {
        Box(
            modifier = Modifier
                .then(if (short) Modifier.fillMaxHeight() else Modifier)
                .fillMaxWidth(fraction)
                .border(1.dp, Color(0xFFBDBDBD), RoundedCornerShape(8.dp))
                .padding(8.dp)
        ) {
            key(variant, short, lab.stageEpoch) {
                if (variant == Variant.Before) HeadlineBefore(lab, short) else HeadlineAfter(lab, short)
            }
        }
    }
}

/** 배치마다 센다 — 이번 배치의 Placeholder 폭이 그 글자 크기 × 3.5 와 맞는지 */
private fun recordTextLayout(lab: PhaseReadsLab, result: TextLayoutResult) {
    lab.stageCounters(PhaseCase.PlaceholderSize).inc(Counter.TextLayouts)
    val fontPx = with(result.layoutInput.density) { result.layoutInput.style.fontSize.toPx() }
    val placeholderPx = result.placeholderRects.firstOrNull()?.width
    lab.lastLayoutConsistent = isPlaceholderConsistent(placeholderPx, fontPx)
    val pxPerSp = fontPx / result.layoutInput.style.fontSize.value
    lab.recordTrail(
        String.format(Locale.US, "%.0f/%s", result.layoutInput.style.fontSize.value, placeholderPx?.let { String.format(Locale.US, "%.0f", it / pxPerSp) } ?: "잘림")
    )
}

private fun Modifier.countStaleDraws(lab: PhaseReadsLab): Modifier = drawWithContent {
    drawContent()
    if (!lab.lastLayoutConsistent) lab.stageCounters(PhaseCase.PlaceholderSize).inc(Counter.StaleFrames)
}

@Composable
private fun HeadlineBefore(lab: PhaseReadsLab, short: Boolean) {
    val counters = lab.stageCounters(PhaseCase.PlaceholderSize)
    // 원문 전 — 크기를 컴포지션에서 읽고(Placeholder) 레이아웃에서 쓴다(onTextLayout)
    var placeHolderSize by remember { mutableStateOf(HEADLINE_MAX_FONT) }
    SideEffect { counters.inc(Counter.Compositions) }
    val inlineContent = mapOf(
        BOT_ID to InlineTextContent(
            Placeholder(
                width = placeHolderSize,
                height = placeHolderSize,
                placeholderVerticalAlign = PlaceholderVerticalAlign.TextCenter
            )
        ) { BotFace() }
    )
    BasicText(
        text = if (short) ShortHeadlineText else LongHeadlineText,
        modifier = Modifier
            .then(if (short) Modifier.fillMaxSize() else Modifier.fillMaxWidth())
            .countStaleDraws(lab),
        style = HeadlineStyle,
        autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = HEADLINE_MAX_FONT),
        maxLines = if (short) SHORT_MAX_LINES else LONG_MAX_LINES,
        onTextLayout = { result ->
            recordTextLayout(lab, result)
            val next = result.layoutInput.style.fontSize * PLACEHOLDER_EM
            // 비교용으로 읽는 것은 측정 관찰에 잡히지 않게 한다 — 원문은 쓰기만 한다
            if (next != Snapshot.withoutReadObservation { placeHolderSize }) counters.inc(Counter.BackWrites)
            placeHolderSize = next
        },
        inlineContent = inlineContent
    )
}

@Composable
private fun HeadlineAfter(lab: PhaseReadsLab, short: Boolean) {
    val counters = lab.stageCounters(PhaseCase.PlaceholderSize)
    SideEffect { counters.inc(Counter.Compositions) }
    // 원문 후 — em 은 텍스트 배치 중에 자동 크기로 고른 글자 크기로 풀린다(onTextLayout 은 계측용)
    val inlineContent = mapOf(
        BOT_ID to InlineTextContent(
            Placeholder(
                width = 3.5.em,
                height = 3.5.em,
                placeholderVerticalAlign = PlaceholderVerticalAlign.TextCenter
            )
        ) { BotFace() }
    )
    BasicText(
        text = if (short) ShortHeadlineText else LongHeadlineText,
        modifier = Modifier
            .then(if (short) Modifier.fillMaxSize() else Modifier.fillMaxWidth())
            .countStaleDraws(lab),
        style = HeadlineStyle,
        autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = HEADLINE_MAX_FONT),
        maxLines = if (short) SHORT_MAX_LINES else LONG_MAX_LINES,
        onTextLayout = { result -> recordTextLayout(lab, result) },
        inlineContent = inlineContent
    )
}

@Composable
private fun BotFace() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawBehind { drawBot(Offset.Zero, size.minDimension) }
    )
}

// ==================== ② 커지는 원 ====================

@Composable
private fun GrowCard(lab: PhaseReadsLab, meter: IdleWindowMeter?, refreshHz: Float) {
    val case = PhaseCase.AnimatedSize
    val scope = rememberCoroutineScope()
    RunEffect(lab, listOf(case), meter, refreshHz)
    CaseCard(
        title = "② 커지는 원 — 값을 어느 단계에서 읽나 (Androidify #226)",
        subtitle = "화면 전환의 색 번짐 원. 전: 애니메이션 값을 컴포지션에서 읽어 Modifier.size 로 넘긴다 → 프레임마다 " +
            "컴포지션 · 측정 · 그리기. 후: 크기는 고정(fillMaxSize), 값은 drawBehind 안에서 읽는다 → 그리기만. " +
            "가운데 '레이아웃 읽기'는 원문에 없는 중간 단계 — Modifier.layout 람다 안에서 읽으면 측정 · 그리기만."
    ) {
        CodePair(
            before = "val currentSize = sizeAnimation.value\n" +
                "Box(Modifier.size(currentSize).drawBehind { drawCircle(…) })",
            after = "Box(Modifier.fillMaxSize().drawBehind {\n" +
                "    drawCircle(radius = sizeAnimation.value.width.value, …) })"
        )
        VariantChips(lab, case)
        GrowStage(lab)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            OutlinedButton(onClick = { scope.launch { lab.growOnce() } }, enabled = lab.running == null) {
                Text(text = "다시 키우기", fontSize = 13.sp)
            }
            RunButton(lab, case, "세 변형 재기")
        }
        StatusLine(lab, listOf(case))
        ResultTable(lab, case)
    }
}

@Composable
private fun GrowStage(lab: PhaseReadsLab) {
    val variant = lab.variantOf(PhaseCase.AnimatedSize)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(170.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(StageBg),
        contentAlignment = Alignment.Center
    ) {
        key(variant, lab.stageEpoch) {
            when (variant) {
                Variant.Before -> SplashBefore(lab)
                Variant.LayoutRead -> SplashLayoutRead(lab)
                Variant.After -> SplashAfter(lab)
            }
        }
    }
}

// FrequentlyChangingValue 억제: 애니메이션 값을 컴포지션에서 읽는 비용을 세는 것이 이 변형의 목적이다
@SuppressLint("FrequentlyChangingValue")
@Composable
private fun SplashBefore(lab: PhaseReadsLab) {
    val counters = lab.stageCounters(PhaseCase.AnimatedSize)
    SideEffect { counters.inc(Counter.Compositions) }
    // 원문 전 — 값을 컴포지션에서 읽어 Modifier.size 로 넘긴다
    val currentSize = SPLASH_MAX * lab.growth.value
    Box(
        modifier = Modifier
            .countMeasures(counters)
            .size(currentSize)
            .drawBehind {
                counters.inc(Counter.Draws)
                drawCircle(SplashColor, radius = size.minDimension / 2f)
            }
    )
}

@Composable
private fun SplashLayoutRead(lab: PhaseReadsLab) {
    val counters = lab.stageCounters(PhaseCase.AnimatedSize)
    SideEffect { counters.inc(Counter.Compositions) }
    Box(
        modifier = Modifier
            .countMeasures(counters)
            .layout { measurable, _ ->
                // 측정 단계에서 읽기 — 값이 바뀌면 이 노드의 측정부터 다시 돈다
                val side = (SPLASH_MAX * lab.growth.value).roundToPx()
                val placeable = measurable.measure(Constraints.fixed(side, side))
                layout(side, side) { placeable.place(0, 0) }
            }
            .drawBehind {
                counters.inc(Counter.Draws)
                drawCircle(SplashColor, radius = size.minDimension / 2f)
            }
    )
}

@Composable
private fun SplashAfter(lab: PhaseReadsLab) {
    val counters = lab.stageCounters(PhaseCase.AnimatedSize)
    SideEffect { counters.inc(Counter.Compositions) }
    // 원문 후 — 크기는 고정, 값은 그리기 단계에서 읽는다
    Box(
        modifier = Modifier
            .countMeasures(counters)
            .fillMaxSize()
            .drawBehind {
                counters.inc(Counter.Draws)
                drawCircle(SplashColor, radius = (SPLASH_MAX * lab.growth.value).toPx() / 2f, center = center)
            }
    )
}

// ==================== ③ 회전 ====================

@Composable
private fun RotationCard(lab: PhaseReadsLab, meter: IdleWindowMeter?, refreshHz: Float) {
    val case = PhaseCase.Rotation
    RunEffect(lab, listOf(case), meter, refreshHz)
    CaseCard(
        title = "③ 회전 — by 로 풀기 vs graphicsLayer 블록 (Androidify #227)",
        subtitle = "전: by animateFloatAsState 가 컴포지션에서 값을 풀어 Modifier.rotate(값) 에 넘긴다 → 회전하는 프레임마다 " +
            "컨테이너를 다시 컴포즈. 후: State 를 들고 graphicsLayer { rotationZ = state.value } → 레이어 블록만 돈다. " +
            "한 번 재기 = 0° → 90° → 0° 왕복."
    ) {
        CodePair(
            before = "val rotation by animateFloatAsState(target)\n" +
                "Box(Modifier.rotate(rotation))",
            after = "val rotation = animateFloatAsState(target)\n" +
                "Box(Modifier.graphicsLayer { rotationZ = rotation.value })"
        )
        VariantChips(lab, case)
        RotationStage(lab)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            OutlinedButton(
                onClick = { lab.rotationTarget = if (lab.rotationTarget == 0f) 90f else 0f },
                enabled = lab.running == null
            ) {
                Text(text = if (lab.rotationTarget == 0f) "90° 로" else "0° 로", fontSize = 13.sp)
            }
            RunButton(lab, case, "전 · 후 재기")
        }
        StatusLine(lab, listOf(case))
        ResultTable(lab, case)
        Text(
            text = "Modifier.rotate(0f) 는 this 를 돌려준다(Rotate.kt). 그래서 전은 0° 를 떠날 때 레이어 노드가 체인에 들어오고 " +
                "0° 에 닿을 때 빠진다 — 측정 · 그리기는 그때만 돈다. 후의 graphicsLayer 블록은 레이어 속성만 바꿔 안쪽 그림을 다시 그리지 않는다.",
            fontSize = 11.sp,
            color = Muted,
            lineHeight = 16.sp
        )
    }
}

@Composable
private fun RotationStage(lab: PhaseReadsLab) {
    val variant = lab.variantOf(PhaseCase.Rotation)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(170.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(StageBg),
        contentAlignment = Alignment.Center
    ) {
        key(variant, lab.stageEpoch) {
            if (variant == Variant.Before) RotationBefore(lab) else RotationAfter(lab)
        }
    }
}

@Composable
private fun RotationBefore(lab: PhaseReadsLab) {
    val counters = lab.stageCounters(PhaseCase.Rotation)
    // 원문 전 — by 가 컴포지션에서 값을 푼다
    val rotationAnimation by animateFloatAsState(
        targetValue = lab.rotationTarget,
        animationSpec = tween(ROTATE_MILLIS),
        label = "rotation"
    )
    SideEffect {
        counters.inc(Counter.Compositions)
        lab.rotationShown = rotationAnimation
    }
    Box(
        modifier = Modifier
            .size(120.dp)
            .countMeasures(counters)
            .rotate(rotationAnimation)
    ) {
        BotCard(counters)
    }
}

@Composable
private fun RotationAfter(lab: PhaseReadsLab) {
    val counters = lab.stageCounters(PhaseCase.Rotation)
    // 원문 후 — State 를 들고 graphicsLayer 블록 안에서 읽는다
    val rotationAnimation = animateFloatAsState(
        targetValue = lab.rotationTarget,
        animationSpec = tween(ROTATE_MILLIS),
        label = "rotation"
    )
    SideEffect { counters.inc(Counter.Compositions) }
    Box(
        modifier = Modifier
            .size(120.dp)
            .countMeasures(counters)
            .graphicsLayer {
                counters.inc(Counter.LayerBlocks)
                rotationZ = rotationAnimation.value
                lab.rotationShown = rotationZ
            }
    ) {
        BotCard(counters)
    }
}

@Composable
private fun BotCard(counters: StageCounters) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawBehind {
                counters.inc(Counter.Draws)
                drawRoundRect(Color(0xFFE8F5E9), cornerRadius = CornerRadius(16.dp.toPx()))
                drawBot(Offset(size.width * 0.1f, size.height * 0.1f), size.minDimension * 0.8f)
            }
    )
}

// ==================== ④ 스크롤 enabled ====================

@Composable
private fun ScrollEnabledCard(lab: PhaseReadsLab, meter: IdleWindowMeter?, refreshHz: Float) {
    val case = PhaseCase.ScrollEnabled
    RunEffect(lab, listOf(case), meter, refreshHz)
    CaseCard(
        title = "④ verticalScroll(enabled = maxValue > 0) (Google Photos)",
        subtitle = "전: maxValue 는 측정에서 정해지는데 컴포지션에서 읽는다 → 줄 수가 바뀔 때마다 한 번 더 컴포즈한다. " +
            "측정 전 maxValue 는 Int.MAX_VALUE 라 처음 컴포지션의 enabled 는 내용과 상관없이 true. " +
            "후: 조건을 뺀다 — 내용이 다 들어가면 canScrollForward · Backward 가 둘 다 false 라 스크롤도 오버스크롤도 없다."
    ) {
        CodePair(
            before = "Column(Modifier.verticalScroll(\n" +
                "    state = scrollState,\n" +
                "    enabled = scrollState.maxValue > 0))",
            after = "Column(Modifier.verticalScroll(state = scrollState))"
        )
        VariantChips(lab, case)
        ScrollEnabledStage(lab)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            OutlinedButton(onClick = { lab.manyRows = !lab.manyRows }, enabled = lab.running == null) {
                Text(text = if (lab.manyRows) "$FEW_ROWS 줄로" else "$MANY_ROWS 줄로", fontSize = 13.sp)
            }
            RunButton(lab, case, "전 · 후 재기")
        }
        StatusLine(lab, listOf(case))
        ResultTable(lab, case)
    }
}

@Composable
private fun ScrollEnabledStage(lab: PhaseReadsLab) {
    val variant = lab.variantOf(PhaseCase.ScrollEnabled)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(SCROLL_VIEWPORT)
            .clip(RoundedCornerShape(8.dp))
            .background(StageBg)
    ) {
        key(variant, lab.stageEpoch) {
            if (variant == Variant.Before) ScrollListBefore(lab) else ScrollListAfter(lab)
        }
    }
}

@Composable
private fun ScrollListBefore(lab: PhaseReadsLab) {
    val counters = lab.stageCounters(PhaseCase.ScrollEnabled)
    // 원문 전 — 측정에서 정해지는 maxValue 를 컴포지션에서 읽는다(컴포지션 읽기 → 레이아웃 쓰기)
    val scrollState = rememberScrollState()
    val enabled = scrollState.maxValue > 0
    SideEffect {
        counters.inc(Counter.Compositions)
        if (lab.firstEnabled.size < 2) lab.firstEnabled += enabled
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .countMeasures(counters)
            .verticalScroll(state = scrollState, enabled = enabled)
    ) {
        repeat(if (lab.manyRows) MANY_ROWS else FEW_ROWS) { ListRow(it) }
    }
}

@Composable
private fun ScrollListAfter(lab: PhaseReadsLab) {
    val counters = lab.stageCounters(PhaseCase.ScrollEnabled)
    // 원문 후 — 조건 없이. 내용이 다 들어가면 verticalScroll 이 알아서 아무 일도 하지 않는다
    val scrollState = rememberScrollState()
    SideEffect { counters.inc(Counter.Compositions) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .countMeasures(counters)
            .verticalScroll(state = scrollState)
    ) {
        repeat(if (lab.manyRows) MANY_ROWS else FEW_ROWS) { ListRow(it) }
    }
}

@Composable
private fun ListRow(index: Int) {
    Text(
        text = "사진 묶음 ${index + 1}",
        fontSize = 13.sp,
        color = Ink,
        modifier = Modifier
            .fillMaxWidth()
            .height(28.dp)
            .padding(horizontal = 12.dp, vertical = 5.dp)
    )
}

// ==================== ⑤ 쉬는 스켈레톤 ====================

/** 자손에게 주는 반짝임 정보 — 진행값은 State 로 넘겨 그리기에서만 읽고, 위치는 변형마다 다르게 얻는다 */
private class SkeletonInfo(val progress: State<Float>, val origin: () -> Offset)

private val LocalSkeleton = compositionLocalOf<SkeletonInfo?> { null }

/** 원문 후의 고정 State — 항상 0 이라 아무것도 프레임을 요청하지 않는다 */
private object ZeroProgress : State<Float> {
    override val value: Float get() = 0f
}

/** 원문 후의 상태 — 좌표는 스냅숏 상태가 아닌 필드에 들고 있다가 그릴 때 읽는다 */
private class SkeletonLoaderState {
    var containerCoordinates: LayoutCoordinates? = null
}

private class CoordinatesHolder {
    var coordinates: LayoutCoordinates? = null
}

@Composable
private fun SkeletonCard(lab: PhaseReadsLab, meter: IdleWindowMeter?, refreshHz: Float) {
    val cases = listOf(PhaseCase.IdleSkeleton, PhaseCase.SkeletonScroll)
    RunEffect(lab, cases, meter, refreshHz)
    CaseCard(
        title = "⑤ 쉬는 스켈레톤 · onGloballyPositioned (Google Health)",
        subtitle = "전: 로딩할 것이 없어도 무한 전환이 돌고, onGloballyPositioned 가 컨테이너 위치를 상태에 쓴다(자손에게는 " +
            "컴포지션에서 읽어 준다). 후: 로딩 중인 자리가 있을 때만 전환에 애니메이션을 달고, 아니면 0 을 돌려주는 고정 State. " +
            "좌표는 onPlaced 로 들고 있다가 그릴 때 읽는다. 원문 수치는 Pixel Fold release 의 실제 디자인 시스템에서 " +
            "쉬는 5초 메인 스레드 CPU 1,370ms → 3ms — 이 무대는 원문의 단순화한 코드라 숫자가 작고, 전 · 후의 방향을 본다."
    ) {
        CodePair(
            before = "val progress = transition.animateFloat(…)  // 늘\n" +
                "Box(Modifier.onGloballyPositioned {\n" +
                "    containerPos = it.positionInRoot() })",
            after = "val progress = if (hasActiveLoadingConsumers)\n" +
                "    transition.animateFloat(…) else ZeroProgress\n" +
                "Box(Modifier.onPlaced { state.containerCoordinates = it })"
        )
        VariantChips(lab, PhaseCase.IdleSkeleton)
        SkeletonStage(lab)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Switch(checked = lab.loading, onCheckedChange = { lab.loading = it }, enabled = lab.running == null)
            Text(text = if (lab.loading) "로딩 중 — 반짝임" else "로딩할 것 없음 — 쉬는 화면", fontSize = 12.sp, color = Ink)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            RunButton(lab, PhaseCase.IdleSkeleton, "쉬는 동안 재기")
            RunButton(lab, PhaseCase.SkeletonScroll, "스크롤하며 재기")
        }
        StatusLine(lab, cases)
        ResultTable(lab, PhaseCase.IdleSkeleton)
        ResultTable(lab, PhaseCase.SkeletonScroll)
        Text(
            text = "쉬는 동안: 로딩을 끄고 1.5초 뒤 5초 창 두 개 — CPU · 그린 프레임 창, 이어서 프레임 콜백 창(Looper 로그 프린터가 " +
                "메시지마다 문자열을 만들어 CPU 를 쓰므로 나눴다). 스크롤 중: 로딩을 켠 채 무대를 0.6초 동안 120dp 내린다. " +
                "어긋난 프레임 = 첫 줄이 그릴 때 쓴 컨테이너 위치가 그 순간의 실제 위치와 0.5px 넘게 다른 그리기 — 대각선 반짝임 띠가 그만큼 튄다. " +
                "후도 onPlaced 는 스크롤 프레임마다 불린다 — 컨테이너가 스크롤 내용 Column 의 직접 자식이라 스크롤마다 다시 배치되기 때문(onPlaced 는 " +
                "배치마다 불림). 줄어드는 것은 콜백 수가 아니라 상태 쓰기와 그 뒤의 컴포지션 · 어긋난 프레임이다.",
            fontSize = 11.sp,
            color = Muted,
            lineHeight = 16.sp
        )
    }
}

@Composable
private fun SkeletonStage(lab: PhaseReadsLab) {
    val variant = lab.variantOf(PhaseCase.IdleSkeleton)
    val density = LocalDensity.current
    SideEffect { lab.scrollDistancePx = with(density) { SKELETON_SCROLL_DISTANCE.toPx() } }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(180.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(StageBg)
            .verticalScroll(lab.skeletonScroll)
    ) {
        Text(
            text = "↓ 이 무대를 스크롤하면 아래 컨테이너의 화면 위치가 바뀐다",
            fontSize = 11.sp,
            color = Muted,
            modifier = Modifier.padding(12.dp)
        )
        key(variant, lab.stageEpoch) {
            if (variant == Variant.Before) {
                SkeletonContainerBefore(lab) { SkeletonRows(lab) }
            } else {
                SkeletonContainerAfter(lab) { SkeletonRows(lab) }
            }
        }
        Spacer(modifier = Modifier.height(260.dp))
    }
}

@Composable
private fun SkeletonContainerBefore(lab: PhaseReadsLab, content: @Composable () -> Unit) {
    val counters = lab.stageCounters(PhaseCase.IdleSkeleton)
    // 원문 전 — 로딩할 것이 없어도 무한 전환이 매 프레임 돈다
    val transition = rememberInfiniteTransition(label = "shimmer")
    val progress = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(SHIMMER_MILLIS, easing = LinearEasing)),
        label = "shimmerProgress"
    )
    var containerPos by remember { mutableStateOf(Offset.Zero) }
    SideEffect { counters.inc(Counter.Compositions) }
    Box(
        modifier = Modifier
            // 계측 — 그릴 때 실제 위치를 재는 기준(두 변형 모두 같은 방식)
            .onPlaced { lab.containerTruth = it }
            .onGloballyPositioned {
                counters.inc(Counter.PositionCallbacks)
                val position = it.positionInRoot()
                if (position != Snapshot.withoutReadObservation { containerPos }) counters.inc(Counter.BackWrites)
                // 원문 그대로 — 레이아웃 좌표를 스냅숏 상태에 다시 쓴다
                containerPos = position
            }
    ) {
        // 자손에게 진행값과 컨테이너 위치를 준다 — 위치는 컴포지션에서 읽은 값이다
        val origin = containerPos
        CompositionLocalProvider(LocalSkeleton provides SkeletonInfo(progress) { origin }) { content() }
    }
}

@Composable
private fun SkeletonContainerAfter(lab: PhaseReadsLab, content: @Composable () -> Unit) {
    val counters = lab.stageCounters(PhaseCase.IdleSkeleton)
    val state = remember { SkeletonLoaderState() }
    // 원문 후 — 로딩 중인 자리가 있을 때만 애니메이션을 단다(원문의 hasActiveLoadingConsumers 를 로딩 스위치로 단순화)
    val transition = rememberInfiniteTransition(label = "shimmer")
    val progress: State<Float> = if (lab.loading) {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(SHIMMER_MILLIS, easing = LinearEasing)),
            label = "shimmerProgress"
        )
    } else {
        ZeroProgress
    }
    SideEffect { counters.inc(Counter.Compositions) }
    Box(
        modifier = Modifier.onPlaced {
            counters.inc(Counter.PositionCallbacks)
            state.containerCoordinates = it
            lab.containerTruth = it
        }
    ) {
        val info = remember(progress) {
            SkeletonInfo(progress) { state.containerCoordinates?.takeIf { it.isAttached }?.positionInRoot() ?: Offset.Zero }
        }
        CompositionLocalProvider(LocalSkeleton provides info) { content() }
    }
}

@Composable
private fun SkeletonRows(lab: PhaseReadsLab) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SkeletonRowWidths.forEachIndexed { index, fraction ->
            if (lab.loading) SkeletonBar(lab, fraction, countStale = index == 0) else LoadedRow(index)
        }
    }
}

@Composable
private fun SkeletonBar(lab: PhaseReadsLab, fraction: Float, countStale: Boolean) {
    val info = LocalSkeleton.current ?: return
    val holder = remember { CoordinatesHolder() }
    Box(
        modifier = Modifier
            .fillMaxWidth(fraction)
            .height(18.dp)
            .onPlaced { holder.coordinates = it }
            .drawBehind {
                val origin = info.origin()
                if (countStale && lab.measuring) {
                    val truth = lab.containerTruth?.takeIf { it.isAttached }?.positionInRoot()
                    if (truth != null && (truth - origin).getDistance() > STALE_TOLERANCE_PX) lab.stageCounters(PhaseCase.IdleSkeleton).inc(Counter.StaleFrames)
                }
                // 컨테이너 기준 내 위치 — 띠가 여러 줄에 걸쳐 한 줄기로 지나가게 한다
                val mine = holder.coordinates?.takeIf { it.isAttached }?.positionInRoot() ?: origin
                val relative = mine - origin
                val band = SHIMMER_BAND.toPx()
                val sweep = SHIMMER_SWEEP.toPx()
                val diagonal = info.progress.value * (sweep + band * 2f) - band - (relative.x + relative.y)
                val brush = Brush.linearGradient(
                    colors = listOf(BarBase, BarHighlight, BarBase),
                    start = Offset(diagonal - band, 0f),
                    end = Offset(diagonal, band)
                )
                drawRoundRect(brush, cornerRadius = CornerRadius(6.dp.toPx()))
            }
    )
}

@Composable
private fun LoadedRow(index: Int) {
    Text(
        text = "불러온 기록 ${index + 1} — 걸음 수 · 심박",
        fontSize = 12.sp,
        color = Ink,
        modifier = Modifier.height(18.dp)
    )
}

// ==================== 정리 ====================

@Composable
private fun SummaryCard() {
    CaseCard(
        title = "정리",
        subtitle = "원문 결론: 정적 검토는 프로파일링을 대신하지 못한다 — Layout Inspector 리컴포지션 수, Perfetto, release " +
            "Macrobenchmark 로 확인한다. 이 화면은 그 첫 단계(단계마다 횟수)를 같은 코드로 보여 준다."
    ) {
        listOf(
            "애니메이션 · 스크롤 값은 가장 늦은 단계에서 읽는다 — drawBehind · graphicsLayer 블록 · Modifier.layout 람다 안.",
            "레이아웃이 정하는 값(onTextLayout 결과 · maxValue · 좌표)을 컴포지션이 읽는 상태에 쓰지 않는다 — em · 기본 동작 · onPlaced 로 들고 있다가 그릴 때 읽기.",
            "쉬는 화면은 프레임 0 이어야 한다 — 무한 전환은 애니메이션이 하나라도 달려 있으면 VSync 마다 메인 스레드를 깨운다.",
            "이웃 예제: Visibility(alpha(0f) 로 숨긴 스피너의 프레임) · DerivedStateCost(리컴포지션은 건너뛰어도 재계산은 한다) · RecompositionTest."
        ).forEach { line ->
            Text(text = "· $line", fontSize = 12.sp, color = Ink, lineHeight = 18.sp)
        }
        Text(text = "에뮬 실측 (Pixel 8 API 36 · 60Hz, debug · release AOT 같은 방향)", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Ink)
        MeasuredLines.forEach { line ->
            Text(text = "· $line", fontSize = 11.sp, color = Muted, lineHeight = 16.sp)
        }
    }
}

/** 2026-12-24 에뮬 실측 — 모든 칸이 기대와 같았던 실행의 값(범위는 여러 번 잰 값) */
private val MeasuredLines = listOf(
    "① 긴 글: 폭 6번에 전 텍스트 배치 18 · 컴포지션 12 · 어긋난 프레임 12, 멈춘 뒤 0 — 원문처럼 한두 번 더 돌고 멈춘다. 후 배치 6, 나머지 0.",
    "① 짧은 글: 전은 3.2초 동안 배치 93~134(그린 프레임마다 — 에뮬 프레임 수에 따라), 바꾸기를 멈춘 뒤 1초에도 32~50 — 글자 40 ↔ 8sp 를 오가며 멈추지 않는다. 후 배치 6.",
    "② 0.6초 커지기: 전 컴포지션 · 측정 · 그리기가 모두 애니메이션 프레임만큼, 레이아웃 읽기는 컴포지션 0, 후는 그리기만.",
    "③ 0° → 90° → 0°: 전 컴포지션 = 애니메이션 프레임 수 + 2(목표가 바뀔 때), 측정 · 그리기는 0° 를 지날 때 2. 후 컴포지션 2 · 레이어 블록만 프레임마다.",
    "④ 줄 수 6번: 전 컴포지션 12(처음 enabled true → false), 후 6. 측정은 둘 다 6.",
    "⑤ 쉬는 5초: 전 프레임 콜백 300(VSync 전부) · 메인 CPU 90~350ms, 후 0 · 1ms 아래. 스크롤 0.6초: 전 컴포지션 = 어긋난 프레임 = 프레임 수, 후 0."
)
