package com.example.composesample.presentation.example.component.ui.layout.animation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.SharedTransitionScope.ResizeMode.Companion.scaleToBounds
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/*
 * Shared Element Transitions 보강(#194) — 공유 범위를 어디까지 묶나.
 * 원문 · 소스 근거 · 실측 기록은 exampleGuide.kt 의 SharedElementTransitionExampleUI 절.
 */

/**
 * 한 번의 동작(탭)에서 실제로 매칭돼 날아간 공유 요소 key 와, 전환 중 잘려서 측정된 글자를 모은다.
 * 매칭 여부(isMatchFound)와 전환 중 여부(isTransitionActive)는 둘 다 스냅숏 상태라 snapshotFlow 로 관찰된다.
 */
@Stable
internal class FlightLog {
    var action by mutableStateOf("아직 없음")
        private set
    val flown = mutableStateListOf<String>()
    val clipped = mutableStateListOf<String>()
    var clippedLayouts by mutableIntStateOf(0)
        private set

    fun start(label: String) {
        action = label
        flown.clear()
        clipped.clear()
        clippedLayouts = 0
    }

    fun mark(key: String) {
        if (key !in flown) flown += key
    }

    fun markClipped(label: String) {
        clippedLayouts++
        if (label !in clipped) clipped += label
    }
}

/** 목록 이름을 key 에 넣을지 — 넣으면 다른 목록의 같은 글과 짝이 지어지지 않는다. */
internal fun feedKey(perList: Boolean, feed: String, kind: String, id: Int): String =
    if (perList) "$feed/$kind$id" else "$kind$id"

/** 글자가 받은 폭 · 높이에 다 들어가지 못했는지 — 줄바꿈됐거나 넘쳐 잘렸으면 true. */
internal fun isClipped(lineCount: Int, hasVisualOverflow: Boolean): Boolean =
    lineCount > 1 || hasVisualOverflow

@Composable
private fun SharedTransitionScope.TrackFlight(
    state: SharedTransitionScope.SharedContentState,
    log: FlightLog,
) {
    LaunchedEffect(state, log) {
        snapshotFlow { isTransitionActive && state.isMatchFound }
            .collect { flying -> if (flying) log.mark(state.key.toString()) }
    }
}

private data class ScopePost(
    val id: Int,
    val title: String,
    val tags: List<String>,
    val color: Color,
)

private const val BASE_MS = 400
private const val SLOW_FACTOR = 5

private fun durationOf(slow: Boolean) = if (slow) BASE_MS * SLOW_FACTOR else BASE_MS

private fun boundsTween(slow: Boolean) = BoundsTransform { _, _ -> tween(durationOf(slow)) }

private val TitleColor = Color(0xFFE65100)
private val ChipText = Color(0xFF4A148C)
private val ChipBack = Color(0xFFD1C4E9)
private val FormBack = Color(0xFFF3E5F5)

private val singlePost =
    ScopePost(1, "Kotlin 2.5 value class", listOf("kotlin", "jvm", "valhalla"), Color(0xFF7E57C2))

// ==================== 카드 5: 컨테이너 하나 vs 요소마다 ====================

@Composable
internal fun ContainerVsElementsCard() {
    var perElement by remember { mutableStateOf(false) }
    var slow by remember { mutableStateOf(false) }
    var open by remember { mutableStateOf(false) }
    val log = remember { FlightLog() }

    ScopeCard(
        title = "5. 컨테이너 하나 vs 요소마다",
        description = "컨테이너 하나(sharedBounds 하나)는 상자만 커지고, 안쪽 내용은 두 상태가 제자리에서 겹쳐 페이드된다 — "
            + "전환 중 제목이 두 번 보인다. 요소마다 짝을 지으면 썸네일 · 제목 · 태그 줄이 각자 자기 자리로 날아간다. "
            + "아래 칸은 이번 탭에서 실제로 짝이 지어진 key 다.",
    ) {
        ModeChips(
            options = listOf("컨테이너 하나", "요소마다"),
            selected = if (perElement) 1 else 0,
            onSelect = {
                perElement = it == 1
                open = false
                log.start("모드 변경")
            },
        )
        SlowRow(slow = slow, onChange = { slow = it })
        Spacer(modifier = Modifier.height(8.dp))
        SharedTransitionLayout {
            AnimatedContent(
                targetState = open,
                transitionSpec = { fadeIn(tween(durationOf(slow))) togetherWith fadeOut(tween(durationOf(slow))) },
                label = "container_vs_elements",
            ) { isOpen ->
                PostForm(
                    detail = isOpen,
                    perElement = perElement,
                    bt = boundsTween(slow),
                    log = log,
                    scope = this@SharedTransitionLayout,
                    visibility = this@AnimatedContent,
                    onToggle = {
                        log.start(if (isOpen) "상세 → 목록" else "목록 → 상세")
                        open = !isOpen
                    },
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        FlightLogPanel(log, showClip = false)
    }
}

@Composable
private fun PostForm(
    detail: Boolean,
    perElement: Boolean,
    bt: BoundsTransform,
    log: FlightLog,
    scope: SharedTransitionScope,
    visibility: AnimatedVisibilityScope,
    onToggle: () -> Unit,
) {
    val post = singlePost
    with(scope) {
        val container = rememberSharedContentState("post${post.id}")
        val thumb = rememberSharedContentState("thumb${post.id}")
        val title = rememberSharedContentState("title${post.id}")
        val tags = rememberSharedContentState("tags${post.id}")
        TrackFlight(container, log)
        TrackFlight(thumb, log)
        TrackFlight(title, log)
        TrackFlight(tags, log)

        // 컨테이너 하나: 바깥 상자만 짝을 짓는다 — 안쪽 내용은 두 상태가 제자리에서 겹쳐 페이드된다
        val containerModifier =
            if (perElement) Modifier else Modifier.sharedBounds(container, visibility, boundsTransform = bt)
        // 요소마다: 그림은 sharedElement, 크기가 바뀌는 글자 · 태그 줄은 sharedBounds + scaleToBounds(이유는 6번 카드)
        val thumbModifier =
            if (perElement) Modifier.sharedElement(thumb, visibility, boundsTransform = bt) else Modifier
        val titleModifier =
            if (perElement) {
                Modifier.sharedBounds(title, visibility, boundsTransform = bt, resizeMode = scaleToBounds())
            } else {
                Modifier
            }
        val tagsModifier =
            if (perElement) {
                Modifier.sharedBounds(tags, visibility, boundsTransform = bt, resizeMode = scaleToBounds())
            } else {
                Modifier
            }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(containerModifier)
                .clip(RoundedCornerShape(8.dp))
                .background(FormBack)
                .clickable(onClick = onToggle)
                .padding(12.dp),
        ) {
            if (!detail) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = thumbModifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(post.color),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = post.title,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = TitleColor,
                            modifier = titleModifier,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        ChipRow(post.tags, big = false, modifier = tagsModifier)
                    }
                }
            } else {
                Box(
                    modifier = thumbModifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(post.color),
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = post.title,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = TitleColor,
                    modifier = titleModifier,
                )
                Spacer(modifier = Modifier.height(8.dp))
                ChipRow(post.tags, big = true, modifier = tagsModifier)
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = "누르면 목록 모양으로 돌아갑니다.", fontSize = 13.sp, color = Color(0xFF757575))
            }
        }
    }
}

@Composable
private fun ChipRow(tags: List<String>, big: Boolean, modifier: Modifier = Modifier) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        tags.forEach { tag -> Chip(tag, big) }
    }
}

@Composable
private fun Chip(
    tag: String,
    big: Boolean,
    modifier: Modifier = Modifier,
    onTextLayout: (TextLayoutResult) -> Unit = {},
) {
    Text(
        text = tag,
        fontSize = if (big) 14.sp else 11.sp,
        color = ChipText,
        onTextLayout = onTextLayout,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(ChipBack)
            .padding(horizontal = if (big) 10.dp else 6.dp, vertical = if (big) 4.dp else 2.dp),
    )
}

// ==================== 카드 6: 칩마다 vs 줄 하나 vs scaleToBounds ====================

@Composable
internal fun ChipsCard() {
    var mode by remember { mutableIntStateOf(0) } // 0 칩마다 · 1 줄 하나 · 2 칩마다 + scaleToBounds
    var sameSize by remember { mutableStateOf(false) }
    var slow by remember { mutableStateOf(false) }
    var open by remember { mutableStateOf(false) }
    val log = remember { FlightLog() }

    ScopeCard(
        title = "6. 칩마다 vs 줄 하나",
        description = "sharedElement 는 전환 중 자식을 매 프레임 애니메이션 크기로 고정해 다시 잰다. 두 상태의 칩 크기가 다르면 "
            + "좁은 폭에서 줄이 바뀌어 글자가 잘린다 — 칩마다든 줄 하나로 묶든 칩 3개가 다 잘린다. 크기가 같으면 둘 다 0번이고, "
            + "scaleToBounds 는 목표 크기로 한 번만 재고 배율만 바꿔 늘 0번이다.",
    ) {
        ModeChips(
            options = listOf("칩마다", "줄 하나", "칩마다 + scaleToBounds"),
            selected = mode,
            onSelect = {
                mode = it
                open = false
                log.start("모드 변경")
            },
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "두 상태의 칩 크기 같게",
                fontSize = 13.sp,
                color = Color(0xFF424242),
                modifier = Modifier.weight(1f),
            )
            Switch(
                checked = sameSize,
                onCheckedChange = {
                    sameSize = it
                    open = false
                    log.start("크기 설정 변경")
                },
            )
        }
        SlowRow(slow = slow, onChange = { slow = it })
        Spacer(modifier = Modifier.height(8.dp))
        SharedTransitionLayout {
            AnimatedContent(
                targetState = open,
                transitionSpec = { fadeIn(tween(durationOf(slow))) togetherWith fadeOut(tween(durationOf(slow))) },
                label = "chips",
            ) { isOpen ->
                ChipsForm(
                    detail = isOpen,
                    mode = mode,
                    big = isOpen && !sameSize,
                    bt = boundsTween(slow),
                    log = log,
                    scope = this@SharedTransitionLayout,
                    visibility = this@AnimatedContent,
                    onToggle = {
                        log.start(if (isOpen) "상세 → 목록" else "목록 → 상세")
                        open = !isOpen
                    },
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        FlightLogPanel(log, showClip = true)
    }
}

@Composable
private fun ChipsForm(
    detail: Boolean,
    mode: Int,
    big: Boolean,
    bt: BoundsTransform,
    log: FlightLog,
    scope: SharedTransitionScope,
    visibility: AnimatedVisibilityScope,
    onToggle: () -> Unit,
) {
    val post = singlePost
    with(scope) {
        val rowState = rememberSharedContentState("tags${post.id}")
        TrackFlight(rowState, log)
        val rowModifier =
            if (mode == 1) Modifier.sharedElement(rowState, visibility, boundsTransform = bt) else Modifier

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(FormBack)
                .clickable(onClick = onToggle)
                .padding(12.dp),
        ) {
            if (detail) {
                // 상세에서는 태그 줄이 아래로 · 오른쪽으로 옮겨 간다
                Spacer(modifier = Modifier.height(56.dp))
            }
            Row(
                // 여백은 공유 요소 바깥에 — 안쪽에 두면 줄의 크기 자체가 두 상태에서 달라진다
                modifier = (if (detail) Modifier.padding(start = 40.dp) else Modifier).then(rowModifier),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                post.tags.forEach { tag ->
                    val chipState = rememberSharedContentState("tag${post.id}-$tag")
                    TrackFlight(chipState, log)
                    val chipModifier = when (mode) {
                        0 -> Modifier.sharedElement(chipState, visibility, boundsTransform = bt)
                        2 -> Modifier.sharedBounds(
                            chipState,
                            visibility,
                            boundsTransform = bt,
                            resizeMode = scaleToBounds(),
                        )
                        else -> Modifier
                    }
                    Chip(
                        tag = tag,
                        big = big,
                        modifier = chipModifier,
                        onTextLayout = { result ->
                            // 전환 중에 받은 크기로 다시 잰 결과가 잘렸으면 센다
                            if (isTransitionActive && isClipped(result.lineCount, result.hasVisualOverflow)) {
                                log.markClipped(tag)
                            }
                        },
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (detail) "누르면 처음 자리로 돌아갑니다." else "누르면 칩이 아래로 옮겨 갑니다.",
                fontSize = 13.sp,
                color = Color(0xFF757575),
            )
        }
    }
}

// ==================== 카드 7: 같은 글이 두 목록에 ====================

private val hotFeed = listOf(
    ScopePost(11, "Compose 1.13 정식", emptyList(), Color(0xFF42A5F5)),
    ScopePost(12, "Kotlin 2.5 정식", emptyList(), Color(0xFFEF5350)),
    ScopePost(13, "AGP 9.5", emptyList(), Color(0xFF66BB6A)),
)
private val newFeed = listOf(
    ScopePost(14, "Android 18 Beta 1", emptyList(), Color(0xFFFFA726)),
    ScopePost(15, "HotSwan 오픈소스", emptyList(), Color(0xFF26A69A)),
    ScopePost(12, "Kotlin 2.5 정식", emptyList(), Color(0xFFEF5350)),
)

private data class FeedTarget(val feed: String, val openId: Int)

private const val HOT = "인기"
private const val NEW = "최신"

@Composable
internal fun TwoListsCard() {
    var perList by remember { mutableStateOf(false) }
    var slow by remember { mutableStateOf(false) }
    var target by remember { mutableStateOf(FeedTarget(HOT, -1)) }
    val log = remember { FlightLog() }

    ScopeCard(
        title = "7. 같은 글이 두 목록에 있을 때",
        description = "인기 · 최신 두 목록에 같은 글(12번)이 있다. key 를 글 id 로만 지으면 탭을 바꿀 때마다 그 글이 한 목록 자리에서 "
            + "다른 목록 자리로 날아가고, 최신에서 연 상세를 인기 탭으로 닫아도 인기 목록 쪽으로 날아간다. 목록 이름을 key 에 넣으면 "
            + "탭 전환에서는 아무것도 날아가지 않고 자기 목록과 상세만 짝이 지어진다.",
    ) {
        ModeChips(
            options = listOf("key = 글 id", "key = 목록 + 글 id"),
            selected = if (perList) 1 else 0,
            onSelect = {
                perList = it == 1
                target = FeedTarget(target.feed, -1)
                log.start("모드 변경")
            },
        )
        SlowRow(slow = slow, onChange = { slow = it })
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(HOT, NEW).forEach { feed ->
                FilterChip(
                    selected = target.feed == feed,
                    onClick = {
                        if (target.feed != feed || target.openId >= 0) {
                            log.start(if (target.openId >= 0) "상세 → $feed 목록" else "${target.feed} → $feed")
                            target = FeedTarget(feed, -1)
                        }
                    },
                    label = { Text("$feed 탭", fontSize = 13.sp) },
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        SharedTransitionLayout {
            AnimatedContent(
                targetState = target,
                transitionSpec = { fadeIn(tween(durationOf(slow))) togetherWith fadeOut(tween(durationOf(slow))) },
                label = "two_lists",
            ) { t ->
                val posts = if (t.feed == HOT) hotFeed else newFeed
                val bt = boundsTween(slow)
                if (t.openId < 0) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        posts.forEach { post ->
                            val thumb = rememberSharedContentState(feedKey(perList, t.feed, "thumb", post.id))
                            val title = rememberSharedContentState(feedKey(perList, t.feed, "title", post.id))
                            TrackFlight(thumb, log)
                            TrackFlight(title, log)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFFFAFAFA))
                                    .clickable {
                                        log.start("${t.feed} 목록 → 상세")
                                        target = FeedTarget(t.feed, post.id)
                                    }
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .sharedElement(thumb, this@AnimatedContent, boundsTransform = bt)
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(post.color),
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = post.title,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF212121),
                                    modifier = Modifier.sharedBounds(
                                        title,
                                        this@AnimatedContent,
                                        boundsTransform = bt,
                                        resizeMode = scaleToBounds(),
                                    ),
                                )
                            }
                        }
                    }
                } else {
                    val post = posts.first { it.id == t.openId }
                    val thumb = rememberSharedContentState(feedKey(perList, t.feed, "thumb", post.id))
                    val title = rememberSharedContentState(feedKey(perList, t.feed, "title", post.id))
                    TrackFlight(thumb, log)
                    TrackFlight(title, log)
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .sharedElement(thumb, this@AnimatedContent, boundsTransform = bt)
                                .fillMaxWidth()
                                .height(100.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(post.color),
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = post.title,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF212121),
                            modifier = Modifier.sharedBounds(
                                title,
                                this@AnimatedContent,
                                boundsTransform = bt,
                                resizeMode = scaleToBounds(),
                            ),
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = {
                                log.start("상세 → ${t.feed} 목록")
                                target = FeedTarget(t.feed, -1)
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("목록으로") }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        FlightLogPanel(log, showClip = false)
    }
}

// ==================== 공통 부품 ====================

@Composable
private fun ScopeCard(
    title: String,
    description: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = RoundedCornerShape(12.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = title, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF212121))
            Text(text = description, fontSize = 14.sp, color = Color(0xFF757575), lineHeight = 20.sp)
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun ModeChips(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEachIndexed { index, label ->
            FilterChip(
                selected = index == selected,
                onClick = { onSelect(index) },
                label = { Text(label, fontSize = 13.sp) },
            )
        }
    }
}

@Composable
private fun SlowRow(slow: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = "느리게(${SLOW_FACTOR}배)",
            fontSize = 13.sp,
            color = Color(0xFF424242),
            modifier = Modifier.weight(1f),
        )
        Switch(checked = slow, onCheckedChange = onChange)
    }
}

@Composable
private fun FlightLogPanel(log: FlightLog, showClip: Boolean) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFFECEFF1))
            .padding(10.dp),
    ) {
        Text(text = "마지막 동작: ${log.action}", fontSize = 13.sp, color = Color(0xFF37474F))
        Text(
            text = if (log.flown.isEmpty()) {
                "날아간 공유 요소: 없음"
            } else {
                "날아간 공유 요소 ${log.flown.size}개: ${log.flown.joinToString()}"
            },
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF263238),
        )
        if (showClip) {
            Text(
                text = if (log.clippedLayouts == 0) {
                    "전환 중 잘린 측정: 0번"
                } else {
                    "전환 중 잘린 측정: ${log.clippedLayouts}번 · 잘린 칩 ${log.clipped.size}개(${log.clipped.joinToString()})"
                },
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFB71C1C),
            )
        }
    }
}
