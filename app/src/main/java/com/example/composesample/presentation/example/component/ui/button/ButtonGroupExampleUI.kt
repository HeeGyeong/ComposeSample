package com.example.composesample.presentation.example.component.ui.button

import androidx.activity.compose.LocalActivity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ButtonGroupMenuState
import androidx.compose.material3.ButtonGroupScope
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.CardDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Star
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.composesample.presentation.MainHeader
import com.example.composesample.util.component.ValueSlider
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun ButtonGroupExampleUI(
    onBackEvent: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        MainHeader(
            title = "ButtonGroup",
            onBackIconClicked = onBackEvent
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item { SectionLabel("실물 — material3 1.6.0-alpha03 ButtonGroup") }
            item { RealOverflowCard() }
            item { RealExpandedRatioCard() }
            item { RecreateMenuCard() }
            item { SectionLabel("아래 6장 — 실험 API 시절 시뮬레이션(직접 그린 버튼)") }
            item { BasicButtonGroupCard() }
            item { SingleSelectCard() }
            item { MultiSelectCard() }
            item { IconOnlyButtonGroupCard() }
            item { ExpandedRatioCard() }
            item { ConnectedButtonGroupCard() }
        }
    }
}

// ==================== 실물 카드 (material3 1.6.0-alpha03 ButtonGroup) ====================

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        modifier = Modifier.padding(top = 4.dp),
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        color = Color(0xFF455A64)
    )
}

@Composable
private fun RealCard(
    title: String,
    description: String,
    accent: Color,
    container: Color,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = container),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = title, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = accent)
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = description, fontSize = 12.sp, color = Color.Gray)
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun NoteBox(text: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color = Color(0xFF455A64).copy(alpha = 0.08f)
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(10.dp),
            fontSize = 12.sp,
            color = Color(0xFF37474F),
            fontStyle = FontStyle.Italic
        )
    }
}

@Composable
private fun ChoiceChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(selected = selected, onClick = onClick, label = { Text(text = label, fontSize = 11.sp) })
}

private fun onOff(on: Boolean): String = if (on) "켬" else "끔"

private fun ratioText(ratio: Float): String = if (ratio.isNaN()) "—" else "%.2f".format(java.util.Locale.ROOT, ratio)

/**
 * 실물 ① 넘침 메뉴 — 같은 상태를 두 그룹이 보여 주고, C 가 고정 폭 그룹을 보여 준다.
 * - A: toggleableItem 그대로. 메뉴로 넘어가면 DropdownMenuItem(라벨 · 아이콘만)이라 켜졌는지 보이지 않는다(1.6.0-alpha02 · alpha03 도 같음)
 * - B: customItem. menuContent 에서 ✓ 와 상태 설명을 직접 그리고, 누른 뒤 state.dismiss() 도 직접 부른다
 * - A · B 는 1.5.0 시절 우회 그대로 그룹 자신에는 폭을 주지 않고 바깥 Box 로 최대 폭만 준다
 * - C: 그룹 자신에 width(…) — 1.5.0 은 넘치면 크래시였고 1.6.0-alpha01 부터 표시기를 minWidth 0 으로 재서 그려진다(#200).
 *   표시기가 받은 최대 폭을 layout 으로 읽어 1.5.0 규칙(ButtonGroupLab.indicatorThrows)에 대어 본다
 */
@Composable
private fun RealOverflowCard() {
    var widthDp by remember { mutableFloatStateOf(240f) }
    var favorite by remember { mutableStateOf(true) }
    var alarm by remember { mutableStateOf(false) }
    var share by remember { mutableStateOf(true) }
    var lastAction by remember { mutableStateOf("—") }
    // C 그룹 실측(px) — 그룹이 받은 minWidth(= 고정 폭) · 그룹이 잰 내용 폭 · 표시기가 받은 최대 폭 · 표시기 폭
    var fixedMinPx by remember { mutableIntStateOf(0) }
    var contentPx by remember { mutableIntStateOf(0) }
    var indicatorMaxPx by remember { mutableIntStateOf(0) }
    var indicatorPx by remember { mutableIntStateOf(0) }

    RealCard(
        title = "🧩 실물 ButtonGroup — 넘침 메뉴",
        description = "폭이 모자라면 뒤쪽 칸부터 ⋮ 메뉴로 간다(앞에서부터 들어가는 데까지). A · B 는 같은 상태를 보여 준다",
        accent = Color(0xFF00695C),
        container = Color(0xFFE0F2F1)
    ) {
        Text(
            text = "그룹이 쓸 수 있는 최대 폭 ${widthDp.roundToInt()}dp",
            fontSize = 12.sp,
            color = Color(0xFF00695C)
        )
        ValueSlider(value = widthDp, onValueChange = { widthDp = it }, valueRange = 140f..360f)

        Text(text = "A. toggleableItem 그대로", fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(4.dp))
        Box(modifier = Modifier.width(widthDp.dp)) {
            ButtonGroup(overflowIndicator = { menuState -> ButtonGroupDefaults.OverflowIndicator(menuState) }) {
                clickableItem(onClick = { lastAction = "A 검색" }, label = "검색")
                toggleableItem(
                    checked = favorite,
                    label = "즐겨찾기",
                    onCheckedChange = { favorite = it; lastAction = "A 즐겨찾기 → ${onOff(it)}" }
                )
                toggleableItem(
                    checked = alarm,
                    label = "알림",
                    onCheckedChange = { alarm = it; lastAction = "A 알림 → ${onOff(it)}" }
                )
                toggleableItem(
                    checked = share,
                    label = "공유",
                    onCheckedChange = { share = it; lastAction = "A 공유 → ${onOff(it)}" }
                )
                clickableItem(onClick = { lastAction = "A 설정" }, label = "설정")
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text(text = "B. customItem — 메뉴 줄에 ✓ 를 직접 그림", fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(4.dp))
        Box(modifier = Modifier.width(widthDp.dp)) {
            ButtonGroup(overflowIndicator = { menuState -> ButtonGroupDefaults.OverflowIndicator(menuState) }) {
                clickableItem(onClick = { lastAction = "B 검색" }, label = "검색")
                checkedMenuItem("즐겨찾기", favorite) { checked, place ->
                    favorite = checked; lastAction = "B($place) 즐겨찾기 → ${onOff(checked)}"
                }
                checkedMenuItem("알림", alarm) { checked, place ->
                    alarm = checked; lastAction = "B($place) 알림 → ${onOff(checked)}"
                }
                checkedMenuItem("공유", share) { checked, place ->
                    share = checked; lastAction = "B($place) 공유 → ${onOff(checked)}"
                }
                clickableItem(onClick = { lastAction = "B 설정" }, label = "설정")
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text(text = "C. 그룹에 폭 고정 — width(${widthDp.roundToInt()}dp)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(4.dp))
        ButtonGroup(
            overflowIndicator = { menuState ->
                ButtonGroupDefaults.OverflowIndicator(
                    menuState,
                    modifier = Modifier
                        .layout { measurable, constraints ->
                            // 그룹이 표시기에 준 최대 폭(1.5.0 은 여기서 minWidth 가 그룹 폭이라 copy 가 예외).
                            // 측정 블록에서 바로 쓰면 안 된다 — ButtonGroup 이 먼저 maxIntrinsicWidth 로 물을 때도 이 블록이
                            // 무한 폭 제약으로 돌아, 무한 폭 ↔ 실제 폭이 번갈아 써지며 매 프레임 다시 구성된다.
                            // 배치 블록은 실제 측정에서만 돌므로 거기서 적는다
                            val maxWidth = constraints.maxWidth
                            val placeable = measurable.measure(constraints)
                            layout(placeable.width, placeable.height) {
                                if (indicatorMaxPx != maxWidth) indicatorMaxPx = maxWidth
                                placeable.place(0, 0)
                            }
                        }
                        .onSizeChanged { indicatorPx = it.width }
                )
            },
            modifier = Modifier
                .width(widthDp.dp)
                .layout { measurable, constraints ->
                    // width(…) 뒤라 minWidth = maxWidth = 고정 폭(카드 안쪽 폭을 넘으면 그 폭).
                    // measuredWidth 는 그룹이 스스로 잰 내용 폭 — 고정 폭보다 크면 바깥이 잘라 가운데에 놓는다
                    val minWidth = constraints.minWidth
                    val placeable = measurable.measure(constraints)
                    val measured = placeable.measuredWidth
                    layout(placeable.width, placeable.height) {
                        if (fixedMinPx != minWidth) fixedMinPx = minWidth
                        if (contentPx != measured) contentPx = measured
                        placeable.place(0, 0)
                    }
                }
        ) {
            clickableItem(onClick = { lastAction = "C 검색" }, label = "검색")
            clickableItem(onClick = { lastAction = "C 즐겨찾기" }, label = "즐겨찾기")
            clickableItem(onClick = { lastAction = "C 알림" }, label = "알림")
            clickableItem(onClick = { lastAction = "C 공유" }, label = "공유")
            clickableItem(onClick = { lastAction = "C 설정" }, label = "설정")
        }
        if (fixedMinPx > 0 && indicatorMaxPx > 0) {
            val legacyThrows = ButtonGroupLab.indicatorThrows(fixedMinPx, indicatorMaxPx, ButtonGroupLab.IndicatorRule.V1_5_0)
            Text(
                text = "C 실측: 고정 폭 ${fixedMinPx}px · 그룹이 잰 내용 ${contentPx}px · " +
                    "표시기가 받은 최대 폭 ${indicatorMaxPx}px → 표시기 ${indicatorPx}px",
                fontSize = 12.sp,
                color = Color(0xFF00695C)
            )
            Text(
                text = "1.5.0 규칙이면: maxWidth(${indicatorMaxPx}) · minWidth(${fixedMinPx}) 그대로 → " +
                    if (legacyThrows) "IllegalArgumentException" else "정상",
                fontSize = 12.sp,
                color = Color(0xFF00695C)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "상태: 즐겨찾기 ${onOff(favorite)} · 알림 ${onOff(alarm)} · 공유 ${onOff(share)}",
            fontSize = 12.sp,
            color = Color(0xFF00695C)
        )
        Text(text = "마지막 동작: $lastAction", fontSize = 12.sp, color = Color(0xFF00695C))

        Spacer(modifier = Modifier.height(8.dp))
        NoteBox(
            "A 의 메뉴 줄은 DropdownMenuItem(라벨 · 아이콘만) — 켜진 '공유' 와 꺼진 '알림' 이 접근성 트리까지 똑같다(checkable " +
                "false · 설명 없음, 2026-12 Pixel 8 API 36 에뮬). 누르면 onCheckedChange(!checked) 뒤 메뉴가 닫힌다. " +
                "이 앱을 1.6.0-alpha02 · alpha03 으로 올린 뒤(2026-12-24)에도 같다. B 는 customItem 의 menuContent 로 ✓ 와 상태 설명을 그리고 dismiss() 를 직접 부른다. " +
                "버튼 쪽은 ToggleButton + Modifier.animateWidth 로 A 와 같은 여백 · 같은 누름 확장이라 두 그룹이 같은 폭에서 같은 칸을 넘긴다"
        )
        Spacer(modifier = Modifier.height(8.dp))
        NoteBox(
            "넘침은 앞에서부터 들어가는 데까지 — 220dp 에서는 '즐겨찾기'(약 99dp)가 안 들어가 멈추고, 뒤의 '알림'(약 74dp)은 " +
                "남은 자리(약 86dp)에 들어가는데도 메뉴로 간다"
        )
        Spacer(modifier = Modifier.height(8.dp))
        NoteBox(
            "⚠️ 1.5.0 은 그룹에 fillMaxWidth() · width(…) 처럼 폭을 고정하고 칸이 넘치면 크래시 — 넘침 표시기를 " +
                "constraints.copy(maxWidth = 남은 폭 + 표시기 폭) 으로 재면서 minWidth(= 그룹 폭)를 그대로 둔다. 실측(1.5.0): 200dp " +
                "그룹에 칸 다섯 → IllegalArgumentException 'maxWidth(299) must be >= than minWidth(525)' (거울 식 예측과 같은 " +
                "299px), 칸 둘(넘침 없음)은 정상. 1.6.0-alpha01 부터 표시기를 minWidth = 0 으로 재서 C 처럼 그룹 자신에 폭을 줘도 " +
                "된다 — 1.6.0-alpha02 · 이 앱(alpha03) 실측: 140 · 200 · 240dp · 카드 끝(347dp)에서 크래시 없이 보이는 칸 1 · 1 · 2 · 3, " +
                "표시기는 받은 최대 폭(142 · 298 · 112 · 168px)과 상관없이 제 크기 48dp(126px). A · B 는 1.5.0 시절 우회 " +
                "(그룹 자신에는 폭을 주지 않고 바깥 Box 로 최대 폭만)를 그대로 둔다"
        )
        Spacer(modifier = Modifier.height(8.dp))
        NoteBox(
            "넘칠 때는 보이는 칸마다 '칸 폭 + 간격(12dp)' 을 빼므로 마지막 칸 뒤 간격 때문에 남은 폭이 음수가 될 수 있다 — " +
                "240dp(630px)에서 남은 폭 −14px → 그룹이 잰 내용 644px 가 고정 폭보다 14px 넓고(바깥이 가운데에 놓아 양쪽 7px 씩 " +
                "삐져나옴), 표시기도 받은 최대 폭 112px 보다 큰 126px(최소 터치 크기)로 그려진다. 1.5.0 ~ 1.6.0-alpha03 의 같은 " +
                "계산이라 바깥 Box 로 최대 폭만 주는 A · B 도 같은 폭에서 같다(소스)"
        )
    }
}

/** customItem 으로 만든 토글 — 버튼은 ToggleButton(toggleableItem 과 같은 여백 · 누름 확장), 메뉴 줄은 ✓ 와 상태 설명을 직접 그린다 */
private fun ButtonGroupScope.checkedMenuItem(
    label: String,
    checked: Boolean,
    onCheckedChange: (checked: Boolean, place: String) -> Unit
) {
    customItem(
        buttonGroupContent = {
            val source = remember { MutableInteractionSource() }
            ToggleButton(
                checked = checked,
                onCheckedChange = { onCheckedChange(it, "버튼") },
                modifier = Modifier.animateWidth(source),
                interactionSource = source,
                contentPadding = ButtonDefaults.ContentPadding
            ) {
                Text(text = label, maxLines = 1, softWrap = false)
            }
        },
        menuContent = { state ->
            DropdownMenuItem(
                text = { Text(label) },
                onClick = {
                    onCheckedChange(!checked, "메뉴")
                    state.dismiss()
                },
                modifier = Modifier.semantics { stateDescription = if (checked) "켜짐" else "꺼짐" },
                trailingIcon = if (checked) {
                    { Icon(Icons.Filled.Check, contentDescription = "켜짐") }
                } else {
                    null
                }
            )
        }
    )
}

private val RatioChoices = listOf(0f, 0.15f, 0.5f, 1f)
private val RatioItemLabels = listOf("왼쪽", "가운데", "오른쪽")
private val RatioItemWidth = 80.dp
private val WideCompressionLimit = 200.dp

/** 자동 누르기 한 번의 결과 — 폭은 px */
private class PressReading(
    val ratio: Float,
    val bornRatio: Float,
    val wideLimit: Boolean,
    val rest: IntArray,
    val pressed: IntArray,
    val predictedNow: IntArray,
    val predictedBorn: IntArray
)

/**
 * 실물 ② expandedRatio — 가운데 칸을 코드로 눌러(PressInteraction 을 보냄) 칸 폭을 잰다.
 * 칸 폭을 80dp 로 고정해 1.5.0 식(ButtonGroupLab.pressedWidths)으로 결정적으로 예측할 수 있다.
 */
@Composable
private fun RealExpandedRatioCard() {
    val density = LocalDensity.current
    var ratio by remember { mutableFloatStateOf(ButtonGroupDefaults.ExpandedRatio) }
    var wideLimit by remember { mutableStateOf(false) }
    var rebuildOnRatio by remember { mutableStateOf(false) }
    var bornRatio by remember { mutableFloatStateOf(Float.NaN) }
    val sources = remember { List(RatioItemLabels.size) { MutableInteractionSource() } }
    val widths = remember { mutableStateListOf(*Array(RatioItemLabels.size) { 0 }) }
    var reading by remember { mutableStateOf<PressReading?>(null) }
    var running by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val limit = if (wideLimit) WideCompressionLimit else null

    RealCard(
        title = "📏 실물 expandedRatio — 누르면 얼마나 넓어지나",
        description = "가운데 칸을 코드로 눌러 칸 폭을 잰다(80dp 세 칸). 예측은 측정 규칙(1.5.0 ~ 1.6.0-alpha03 같음)을 옮긴 식",
        accent = Color(0xFFC2185B),
        container = Color(0xFFFCE4EC)
    ) {
        Text(text = "expandedRatio", fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            RatioChoices.forEach { choice ->
                ChoiceChip(label = ratioText(choice), selected = ratio == choice) { ratio = choice }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ChoiceChip(label = "이웃 한계 기본(24dp)", selected = !wideLimit) { wideLimit = false }
            ChoiceChip(label = "한계 200dp", selected = wideLimit) { wideLimit = true }
        }
        ChoiceChip(label = "비율이 바뀌면 그룹 다시 만들기(key)", selected = rebuildOnRatio) {
            rebuildOnRatio = !rebuildOnRatio
        }

        Spacer(modifier = Modifier.height(8.dp))
        if (rebuildOnRatio) {
            key(ratio) { RatioGroup(ratio, limit, sources, widths) { bornRatio = it } }
        } else {
            RatioGroup(ratio, limit, sources, widths) { bornRatio = it }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Button(
            enabled = !running,
            onClick = {
                running = true
                scope.launch {
                    val pressRatio = ratio
                    val pressWide = wideLimit
                    val born = if (bornRatio.isNaN()) pressRatio else bornRatio
                    val rest = widths.toIntArray()
                    val press = PressInteraction.Press(Offset.Zero)
                    sources[1].emit(press)
                    val pressed = awaitStableWidths { widths.toIntArray() }
                    sources[1].emit(PressInteraction.Release(press))
                    val limitDp = if (pressWide) WideCompressionLimit else ButtonDefaults.ContentPadding.calculateEndPadding(LayoutDirection.Ltr)
                    val limits = FloatArray(rest.size) { with(density) { limitDp.toPx() } }
                    reading = PressReading(
                        ratio = pressRatio,
                        bornRatio = born,
                        wideLimit = pressWide,
                        rest = rest,
                        pressed = pressed,
                        predictedNow = ButtonGroupLab.pressedWidths(rest, rest.size, 1, 1f, pressRatio, limits),
                        predictedBorn = ButtonGroupLab.pressedWidths(rest, rest.size, 1, 1f, born, limits)
                    )
                    running = false
                }
            }
        ) {
            Text(text = if (running) "누르는 중…" else "가운데 칸 자동 누르기", fontSize = 12.sp)
        }
        Text(
            text = "그룹이 만들어질 때 비율 ${ratioText(bornRatio)} · 지금 고른 비율 ${ratioText(ratio)}",
            fontSize = 12.sp,
            color = Color(0xFFC2185B)
        )
        reading?.let { PressReadingLines(it) }

        Spacer(modifier = Modifier.height(8.dp))
        NoteBox(
            "ButtonGroup 은 측정 규칙을 remember(horizontalArrangement, overflowState) 로 만든다(1.5.0 ~ 1.6.0-alpha03 같음) — " +
                "expandedRatio 는 키에 없어서 그룹이 만들어질 때 값이 굳는다. 실행 중 바꾸려면 key(비율) 로 그룹을 다시 만든다. " +
                "누름 확장은 '비율 × 폭' 이 아니라 이웃이 내줄 수 있는 만큼(compressionLimit)까지 — clickableItem 과 " +
                "animateWidth(src) 의 기본 한계는 ButtonDefaults.ContentPadding 끝 여백 24dp 다"
        )
        Spacer(modifier = Modifier.height(8.dp))
        NoteBox(
            "실측(80dp 세 칸 · 가운데, Pixel 8 API 36 에뮬 — 1.5.0 · 1.6.0-alpha02 · 이 앱 alpha03 의 7조건이 모두 같음): " +
                "0.15 → 92dp(+15%). 1.00 을 골라도 92dp 그대로(키 없음). " +
                "key 로 다시 만들면 1.00 → 128dp(+60% — 양쪽 24dp 한계에서 멈춤, 문서의 200% 가 아님), 한계 200dp 면 " +
                "160dp(+100% = 200%), 0.50 → 120dp. 키 없이 0.00 을 골라도 만들어질 때 0.50 그대로 넓어진다. " +
                "이웃이 48dp 아래로 눌리면 버튼 안쪽(minimumInteractiveComponentSize)은 48dp 를 보고하므로 칸 폭은 맨 바깥에서 잰다"
        )
    }
}

/** 비율 실측용 그룹. born = 이 그룹(과 ButtonGroup 안의 측정 규칙 remember)이 만들어질 때의 비율 */
@Composable
private fun RatioGroup(
    ratio: Float,
    limit: Dp?,
    sources: List<MutableInteractionSource>,
    widths: SnapshotStateList<Int>,
    onBorn: (Float) -> Unit
) {
    val born = remember { ratio }
    LaunchedEffect(Unit) { onBorn(born) }
    ButtonGroup(
        overflowIndicator = { menuState -> ButtonGroupDefaults.OverflowIndicator(menuState) },
        expandedRatio = ratio
    ) {
        RatioItemLabels.forEachIndexed { index, label ->
            customItem(
                buttonGroupContent = {
                    val source = sources[index]
                    val pressModifier = if (limit == null) {
                        Modifier.animateWidth(source)
                    } else {
                        Modifier.animateWidth(source, limit)
                    }
                    // 크기는 맨 바깥에서 잰다 — width() 안쪽(버튼 자신)은 minimumInteractiveComponentSize 라
                    // 그룹이 48dp 아래로 줄여도 48dp 를 보고한다(배정된 칸 폭이 아니라 터치 영역)
                    Button(
                        onClick = {},
                        modifier = Modifier
                            .onSizeChanged { widths[index] = it.width }
                            .then(pressModifier)
                            .width(RatioItemWidth),
                        interactionSource = source,
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Text(text = label, maxLines = 1, softWrap = false)
                    }
                },
                menuContent = { state -> DropdownMenuItem(text = { Text(label) }, onClick = { state.dismiss() }) }
            )
        }
    }
}

/** 칸 폭이 8프레임 연속 그대로이면(최소 150ms, 최대 2초) 그 값을 돌려준다 */
private suspend fun awaitStableWidths(read: () -> IntArray): IntArray {
    val start = withFrameNanos { it }
    var last = read()
    var stableFrames = 0
    while (true) {
        val now = withFrameNanos { it }
        val current = read()
        if (current.contentEquals(last)) stableFrames++ else {
            stableFrames = 0
            last = current
        }
        val elapsed = now - start
        if ((elapsed > 150_000_000L && stableFrames >= 8) || elapsed > 2_000_000_000L) return current
    }
}

@Composable
private fun PressReadingLines(reading: PressReading) {
    val density = LocalDensity.current
    fun dp(px: Int): Int = with(density) { px.toDp().value.roundToInt() }
    fun dps(widths: IntArray): String = widths.joinToString(" · ") { dp(it).toString() } + "dp"
    fun gap(a: IntArray, b: IntArray): Int = a.indices.maxOf { abs(a[it] - b[it]) }

    val growth = reading.pressed[1] - reading.rest[1]
    val percent = if (reading.rest[1] > 0) growth * 100 / reading.rest[1] else 0
    val gapNow = gap(reading.pressed, reading.predictedNow)
    val gapBorn = gap(reading.pressed, reading.predictedBorn)
    val verdict = when {
        gapNow == 0 && gapBorn == 0 -> "측정 = 예측"
        gapBorn == 0 -> "측정 = 만들어질 때 비율 ${ratioText(reading.bornRatio)} 의 식 — 고른 ${ratioText(reading.ratio)} 는 반영 안 됨"
        gapNow == 0 -> "측정 = 누를 때 비율 식"
        else -> "두 예측과 다름(차 최소 ${minOf(gapNow, gapBorn)}px)"
    }
    val limitText = if (reading.wideLimit) "한계 200dp" else "한계 24dp"
    Text(
        text = "평소 ${dps(reading.rest)} → 누름 ${dps(reading.pressed)} (가운데 +${dp(growth)}dp · +$percent%, $limitText)",
        fontSize = 12.sp,
        color = Color(0xFF37474F)
    )
    Text(
        text = "예측 — 누를 때 비율 ${ratioText(reading.ratio)}: ${dps(reading.predictedNow)} / " +
            "만들어질 때 비율 ${ratioText(reading.bornRatio)}: ${dps(reading.predictedBorn)}",
        fontSize = 12.sp,
        color = Color(0xFF37474F)
    )
    Text(text = "판정: $verdict", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFFC2185B))
}

private val RecreateLabels = listOf("복사", "붙여넣기", "잘라내기", "삭제", "공유", "인쇄")

/**
 * 실물 ③ 다시 만들어지면 넘침 메뉴는 — 1.6.0-alpha02 부터 ButtonGroup 이 메뉴 상태를 rememberSaveable(ButtonGroupMenuState.Saver)
 * 로 저장한다(1.5.0 은 안에서 remember — 바깥에서 넘길 매개변수가 없어 닫혔다).
 * - 기본: 다시 만들어져도 열린 채로 돌아온다(1.6.0-alpha02 · 이 앱 alpha03)
 * - 1.5.0 시절 우회: overflowIndicator 가 받은 상태의 isShowing 을 rememberSaveable 깃발에 따라 적고, 다시 만들어지면
 *   닫혀 있을 때만 show() — 지금은 복원된 상태가 이미 열림이라 아무 일도 하지 않는다(팝업이 두 번 뜨지 않음)
 */
@Composable
private fun RecreateMenuCard() {
    val activity = LocalActivity.current
    val scope = rememberCoroutineScope()
    var restore by rememberSaveable { mutableStateOf(false) }
    val wasShowing = rememberSaveable { mutableStateOf(false) }
    // 이 카드가 시작될 때 복원된 값 = 다시 만들어지기 직전의 메뉴 상태(효과가 깃발을 고치기 전에 읽어 둔다)
    val restoredWasShowing = remember { wasShowing.value }
    var creations by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { creations++ }
    var menuState by remember { mutableStateOf<ButtonGroupMenuState?>(null) }
    var lastAction by remember { mutableStateOf("—") }

    RealCard(
        title = "🔁 다시 만들어지면 넘침 메뉴는",
        description = "메뉴를 연 채로 액티비티를 다시 만든다(recreate — 다크 모드 · 언어 변경과 같은 경로). " +
            "이 화면은 회전을 직접 처리해서 회전으로는 다시 만들어지지 않는다",
        accent = Color(0xFF4527A0),
        container = Color(0xFFEDE7F6)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ChoiceChip(label = "기본(1.6.0 Saver)", selected = !restore) { restore = false }
            ChoiceChip(label = "1.5.0 시절 우회(깃발 → show)", selected = restore) { restore = true }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Box(modifier = Modifier.width(220.dp)) {
            ButtonGroup(
                overflowIndicator = { state ->
                    LaunchedEffect(state) { menuState = state }
                    RecordingOverflowIndicator(state, wasShowing, restore)
                }
            ) {
                RecreateLabels.forEach { label -> clickableItem(onClick = { lastAction = label }, label = label) }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Button(
            enabled = activity != null,
            onClick = {
                scope.launch {
                    menuState?.show()
                    delay(600)
                    activity?.recreate()
                }
            }
        ) {
            Text(text = "메뉴 열고 다시 만들기", fontSize = 12.sp)
        }
        Text(
            text = "카드 생성 ${creations}번째 — 직전 기록: 메뉴 ${if (restoredWasShowing) "열림" else "닫힘"} → " +
                "지금: 메뉴 ${if (menuState?.isShowing == true) "열림" else "닫힘"}",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF4527A0)
        )
        Text(text = "마지막 동작: $lastAction", fontSize = 12.sp, color = Color(0xFF4527A0))

        Spacer(modifier = Modifier.height(8.dp))
        NoteBox(
            "1.6.0-alpha02 · alpha03 소스: 메뉴 열림은 ButtonGroup 안의 rememberSaveable(saver = ButtonGroupMenuState.Saver) — 저장하는 " +
                "값은 isShowing 하나. 1.5.0 은 remember { ButtonGroupMenuState() }(넘침 칸 수만 rememberSaveable)이고 메뉴 상태를 " +
                "바깥에서 넘길 매개변수가 없어 다시 만들어지면 닫혔다. 그때의 우회가 overflowIndicator 로 받은 상태를 snapshotFlow " +
                "로 따라 적는 rememberSaveable 깃발 + 다시 시작될 때 show(). 이 앱은 2026-12-24 에 1.6.0-alpha02 로, 같은 날 alpha03 으로 " +
                "올렸다(compileSdk 37.2 · 앱 전체 Compose 1.14.0-alpha03 이 따라옴)"
        )
        Spacer(modifier = Modifier.height(8.dp))
        NoteBox(
            "실측(Pixel 8 API 36 에뮬 debug, 2026-12-24 같은 조작을 올리기 전후로): 메뉴를 연 채 recreate · 다크 모드 켜기 — " +
                "1.5.0 은 기본이 두 경로 모두 팝업 창 0(닫힘), 우회만 팝업 1 · 넘친 칸 다섯(붙여넣기 ~ 인쇄). 1.6.0-alpha02 · alpha03 은 " +
                "기본도 두 경로 모두 팝업 1 · 같은 다섯 칸이고, 우회를 켜도 팝업 1 — 복원된 isShowing 이 이미 true 라 우회의 " +
                "'닫혀 있으면 show()' 조건이 거짓이 된다"
        )
    }
}

/** 기본 넘침 표시기 + 메뉴 열림 기록. restore 면 다시 시작될 때 깃발이 열림이었으면 show() 로 되살린다 */
@Composable
private fun RecordingOverflowIndicator(
    state: ButtonGroupMenuState,
    wasShowing: MutableState<Boolean>,
    restore: Boolean
) {
    LaunchedEffect(state, restore) {
        if (restore && wasShowing.value && !state.isShowing) state.show()
        snapshotFlow { state.isShowing }.collect { wasShowing.value = it }
    }
    ButtonGroupDefaults.OverflowIndicator(state)
}

@Composable
private fun BasicButtonGroupCard() {
    var clickedButton by remember { mutableStateOf<Int?>(null) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFE3F2FD)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "🔘 기본 ButtonGroup",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1976D2)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "클릭 가능한 버튼 그룹 (clickableItem 흉내 — ⋮ 는 모양만, 실물 넘침 메뉴는 맨 위 🧩 카드)",
                fontSize = 12.sp,
                color = Color.Gray
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (i in 0 until 4) {
                    SimulatedClickableButton(
                        label = "Btn $i",
                        isPressed = clickedButton == i,
                        onClick = { clickedButton = if (clickedButton == i) null else i },
                        modifier = Modifier.weight(if (clickedButton == i) 1.3f else 1f)
                    )
                }
                Surface(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable { },
                    color = Color(0xFF1976D2)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Filled.MoreVert,
                            contentDescription = "More",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            if (clickedButton != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "✅ Button $clickedButton 클릭됨",
                    fontSize = 11.sp,
                    color = Color(0xFF1976D2)
                )
            }
        }
    }
}

@Composable
private fun SimulatedClickableButton(
    label: String,
    isPressed: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressedState by interactionSource.collectIsPressedAsState()

    Surface(
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        color = if (isPressed) Color(0xFF1976D2) else Color(0xFFBBDEFB),
        shape = RoundedCornerShape(20.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = if (isPressed) Color.White else Color(0xFF1976D2)
            )
        }
    }
}

@Composable
private fun SingleSelectCard() {
    val options = listOf("Home", "Star", "Heart")
    val icons = listOf(Icons.Outlined.Home, Icons.Outlined.Star, Icons.Outlined.FavoriteBorder)
    val selectedIcons = listOf(Icons.Filled.Home, Icons.Filled.Star, Icons.Filled.Favorite)
    var selectedIndex by remember { mutableIntStateOf(0) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3E0)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "🔘 Single-Select 토글",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFE65100)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "하나만 선택 가능 (toggleableItem)",
                fontSize = 12.sp,
                color = Color.Gray
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                options.forEachIndexed { index, label ->
                    SimulatedToggleButton(
                        label = label,
                        icon = if (selectedIndex == index) selectedIcons[index] else icons[index],
                        isSelected = selectedIndex == index,
                        onClick = { selectedIndex = index },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "✅ 선택됨: ${options[selectedIndex]}",
                fontSize = 11.sp,
                color = Color(0xFFE65100)
            )
        }
    }
}

@Composable
private fun SimulatedToggleButton(
    label: String,
    icon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val backgroundColor by animateColorAsState(
        targetValue = if (isSelected) Color(0xFFE65100) else Color(0xFFFFE0B2),
        animationSpec = tween(200),
        label = "bgColor"
    )

    val contentColor by animateColorAsState(
        targetValue = if (isSelected) Color.White else Color(0xFFE65100),
        animationSpec = tween(200),
        label = "contentColor"
    )

    Surface(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick),
        color = backgroundColor,
        shape = RoundedCornerShape(24.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = contentColor
            )
        }
    }
}

@Composable
private fun IconOnlyButtonGroupCard() {
    val icons = listOf(
        Icons.Outlined.Home,
        Icons.Outlined.Star,
        Icons.Outlined.FavoriteBorder,
        Icons.Outlined.Search,
        Icons.Outlined.Person
    )
    val filledIcons = listOf(
        Icons.Filled.Home,
        Icons.Filled.Star,
        Icons.Filled.Favorite,
        Icons.Filled.Search,
        Icons.Filled.Person
    )
    var selectedIndex by remember { mutableIntStateOf(0) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "🎨 아이콘 전용 ButtonGroup",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF2E7D32)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "텍스트 없이 아이콘만 사용",
                fontSize = 12.sp,
                color = Color.Gray
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                icons.forEachIndexed { index, icon ->
                    IconOnlyButton(
                        icon = if (selectedIndex == index) filledIcons[index] else icon,
                        isSelected = selectedIndex == index,
                        onClick = { selectedIndex = index },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            val labels = listOf("Home", "Star", "Heart", "Search", "Person")
            Text(
                text = "✅ 선택됨: ${labels[selectedIndex]}",
                fontSize = 11.sp,
                color = Color(0xFF2E7D32)
            )
        }
    }
}

@Composable
private fun IconOnlyButton(
    icon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val backgroundColor by animateColorAsState(
        targetValue = if (isSelected) Color(0xFF2E7D32) else Color(0xFFC8E6C9),
        animationSpec = tween(200),
        label = "bgColor"
    )

    val contentColor by animateColorAsState(
        targetValue = if (isSelected) Color.White else Color(0xFF2E7D32),
        animationSpec = tween(200),
        label = "contentColor"
    )

    Surface(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        color = backgroundColor,
        shape = CircleShape
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun ExpandedRatioCard() {
    var selectedRatio by remember { mutableIntStateOf(1) }
    val ratios = listOf(0f, 0.5f, 1f)
    val ratioLabels = listOf("0f (비활성)", "0.5f (50%)", "1f (100%)")
    var clickedButton by remember { mutableStateOf<Int?>(null) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFCE4EC)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "📏 ExpandedRatio 비교",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFC2185B)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "버튼 클릭 시 확장 비율 설정",
                fontSize = 12.sp,
                color = Color.Gray
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ratioLabels.forEachIndexed { index, label ->
                    RatioSelectorButton(
                        label = label,
                        isSelected = selectedRatio == index,
                        onClick = { 
                            selectedRatio = index
                            clickedButton = null
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (i in 0 until 3) {
                    ExpandableButton(
                        label = "Btn $i",
                        isPressed = clickedButton == i,
                        expandedRatio = ratios[selectedRatio],
                        onClick = { clickedButton = if (clickedButton == i) null else i },
                        modifier = Modifier.weight(
                            if (clickedButton == i) 1f + ratios[selectedRatio] else 1f
                        )
                    )
                }
            }

            if (clickedButton != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "✅ Button $clickedButton 클릭됨 (확장비율: ${ratioLabels[selectedRatio]})",
                    fontSize = 11.sp,
                    color = Color(0xFFC2185B)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            NoteBox(
                "시뮬레이션은 weight(1 + 비율)로 넓힌다. 실물은 누르는 동안만 넓어지고, 이웃이 내줄 수 있는 만큼(기본 24dp)에서 " +
                    "멈추며, 실행 중 비율을 바꿔도 그룹이 만들어질 때 값이 굳는다 — 맨 위 📏 카드"
            )
        }
    }
}

@Composable
private fun RatioSelectorButton(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val backgroundColor by animateColorAsState(
        targetValue = if (isSelected) Color(0xFFC2185B) else Color(0xFFF8BBD0),
        animationSpec = tween(200),
        label = "bgColor"
    )

    val contentColor by animateColorAsState(
        targetValue = if (isSelected) Color.White else Color(0xFFC2185B),
        animationSpec = tween(200),
        label = "contentColor"
    )

    Surface(
        modifier = modifier
            .height(36.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        color = backgroundColor,
        shape = RoundedCornerShape(18.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontSize = 9.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = contentColor
            )
        }
    }
}

@Composable
private fun ExpandableButton(
    label: String,
    isPressed: Boolean,
    expandedRatio: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        color = if (isPressed) Color(0xFFC2185B) else Color(0xFFF8BBD0),
        shape = RoundedCornerShape(20.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = if (isPressed) Color.White else Color(0xFFC2185B)
            )
        }
    }
}

@Composable
private fun MultiSelectCard() {
    val options = listOf("Home", "Star", "Heart")
    val icons = listOf(Icons.Outlined.Home, Icons.Outlined.Star, Icons.Outlined.FavoriteBorder)
    val selectedIcons = listOf(Icons.Filled.Home, Icons.Filled.Star, Icons.Filled.Favorite)
    val checked = remember { mutableStateListOf(false, true, false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF3E5F5)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "🔘 Multi-Select 토글",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF7B1FA2)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "여러 개 선택 가능",
                fontSize = 12.sp,
                color = Color.Gray
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                options.forEachIndexed { index, label ->
                    SimulatedMultiToggleButton(
                        label = label,
                        icon = if (checked[index]) selectedIcons[index] else icons[index],
                        isSelected = checked[index],
                        onClick = { checked[index] = !checked[index] },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            val selectedItems = options.filterIndexed { index, _ -> checked[index] }
            Text(
                text = if (selectedItems.isEmpty()) "선택 없음" else "✅ 선택됨: ${selectedItems.joinToString(", ")}",
                fontSize = 11.sp,
                color = Color(0xFF7B1FA2)
            )
        }
    }
}

@Composable
private fun SimulatedMultiToggleButton(
    label: String,
    icon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val backgroundColor by animateColorAsState(
        targetValue = if (isSelected) Color(0xFF7B1FA2) else Color(0xFFE1BEE7),
        animationSpec = tween(200),
        label = "bgColor"
    )

    val contentColor by animateColorAsState(
        targetValue = if (isSelected) Color.White else Color(0xFF7B1FA2),
        animationSpec = tween(200),
        label = "contentColor"
    )

    Surface(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick),
        color = backgroundColor,
        shape = RoundedCornerShape(24.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = contentColor
            )
            if (isSelected) {
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    Icons.Filled.Check,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
private fun ConnectedButtonGroupCard() {
    val options = listOf("Home", "Star", "Heart", "Search", "Person")
    val icons = listOf(
        Icons.Outlined.Home,
        Icons.Outlined.Star,
        Icons.Outlined.FavoriteBorder,
        Icons.Outlined.Search,
        Icons.Outlined.Person
    )
    val selectedIcons = listOf(
        Icons.Filled.Home,
        Icons.Filled.Star,
        Icons.Filled.Favorite,
        Icons.Filled.Search,
        Icons.Filled.Person
    )
    var selectedIndex by remember { mutableIntStateOf(0) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFE1F5FE)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "🔗 Connected ButtonGroup",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF0277BD)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "세그먼트 컨트롤 스타일 (SegmentedButton 대체)",
                fontSize = 12.sp,
                color = Color.Gray
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                options.take(3).forEachIndexed { index, label ->
                    ConnectedSegmentButton(
                        label = label,
                        icon = if (selectedIndex == index) selectedIcons[index] else icons[index],
                        isSelected = selectedIndex == index,
                        position = when (index) {
                            0 -> SegmentPosition.LEADING
                            2 -> SegmentPosition.TRAILING
                            else -> SegmentPosition.MIDDLE
                        },
                        onClick = { selectedIndex = index },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                options.forEachIndexed { index, label ->
                    ConnectedSegmentButton(
                        label = label,
                        icon = if (selectedIndex == index) selectedIcons[index] else icons[index],
                        isSelected = selectedIndex == index,
                        position = when (index) {
                            0 -> SegmentPosition.LEADING
                            options.lastIndex -> SegmentPosition.TRAILING
                            else -> SegmentPosition.MIDDLE
                        },
                        onClick = { selectedIndex = index },
                        modifier = Modifier
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "✅ 선택됨: ${options[selectedIndex]}",
                fontSize = 11.sp,
                color = Color(0xFF0277BD)
            )
        }
    }
}

enum class SegmentPosition {
    LEADING, MIDDLE, TRAILING
}

@Composable
private fun ConnectedSegmentButton(
    label: String,
    icon: ImageVector,
    isSelected: Boolean,
    position: SegmentPosition,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = if (isSelected) {
        RoundedCornerShape(24.dp)
    } else {
        when (position) {
            SegmentPosition.LEADING -> RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp)
            SegmentPosition.TRAILING -> RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp)
            SegmentPosition.MIDDLE -> RoundedCornerShape(0.dp)
        }
    }

    val backgroundColor by animateColorAsState(
        targetValue = if (isSelected) Color(0xFF0277BD) else Color(0xFFB3E5FC),
        animationSpec = tween(200),
        label = "bgColor"
    )

    val contentColor by animateColorAsState(
        targetValue = if (isSelected) Color.White else Color(0xFF0277BD),
        animationSpec = tween(200),
        label = "contentColor"
    )

    val elevation by animateDpAsState(
        targetValue = if (isSelected) 4.dp else 0.dp,
        animationSpec = tween(200),
        label = "elevation"
    )

    Surface(
        modifier = modifier
            .height(44.dp)
            .clip(shape)
            .clickable(onClick = onClick),
        color = backgroundColor,
        shape = shape,
        shadowElevation = elevation
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = contentColor
            )
        }
    }
}

