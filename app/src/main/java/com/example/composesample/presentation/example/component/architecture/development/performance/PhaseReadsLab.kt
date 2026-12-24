package com.example.composesample.presentation.example.component.architecture.development.performance

import android.annotation.SuppressLint
import android.os.Build
import android.os.Debug
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import android.util.Printer
import android.view.FrameMetrics
import android.view.Window
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.layout.LayoutCoordinates
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.concurrent.atomic.AtomicInteger
import kotlin.coroutines.resume
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * Compose 단계 읽기 · 역방향 쓰기(#202) — PhaseReadsExampleUI 가 쓴다.
 * 위쪽(사례 · 변형 · 기대 · 판정 · 로그 줄)은 Android 클래스 없이 단위 테스트(PhaseReadsLabTest)로 검증한다.
 */

// ==================== 사례 · 변형 · 세는 것 (Android 밖에서 단독으로 검증 가능) ====================

/**
 * 원문(Android 블로그 2026-12-15)의 다섯 사례 — ① 은 글 길이(수렴 · 진동), ⑤ 는 쉬는 동안과 스크롤하는 동안을 따로 잰다
 */
internal enum class PhaseCase(val label: String) {
    PlaceholderSize("① 긴 글 Placeholder"),
    PlaceholderLoop("① 짧은 글 Placeholder"),
    AnimatedSize("② 커지는 원"),
    Rotation("③ 회전"),
    ScrollEnabled("④ 스크롤 enabled"),
    IdleSkeleton("⑤ 쉬는 스켈레톤"),
    SkeletonScroll("⑤ 스크롤 중 스켈레톤")
}

/** 원문의 전 · 후. LayoutRead 는 ② 에만 있는 중간 단계(원문에는 없다 — 읽은 단계부터 다시 돈다는 규칙을 보이려고 넣었다) */
internal enum class Variant(val label: String) {
    Before("전"),
    LayoutRead("레이아웃 읽기"),
    After("후")
}

internal fun variantsOf(case: PhaseCase): List<Variant> =
    if (case == PhaseCase.AnimatedSize) listOf(Variant.Before, Variant.LayoutRead, Variant.After)
    else listOf(Variant.Before, Variant.After)

/** 창 하나에서 세는 것 — 카운터는 스냅숏 상태가 아닌 평범한 정수다(상태로 세면 세는 일이 쓰기가 되어 다시 컴포지션을 부른다) */
internal enum class Counter(val label: String) {
    Compositions("컴포지션"),
    Measures("측정"),
    Draws("그리기"),
    LayerBlocks("레이어 블록"),
    TextLayouts("텍스트 배치"),
    StaleFrames("어긋난 프레임"),
    BackWrites("역방향 쓰기"),
    QuietLayouts("멈춘 뒤 1초 배치"),
    PositionCallbacks("위치 콜백"),
    FrameCallbacks("프레임 콜백"),
    RenderedFrames("그린 프레임")
}

/** 기준 수 — ①④ 는 바꾼 횟수, 애니메이션 · 스크롤은 그동안의 프레임 수, 쉬는 창은 창 안 VSync 수 */
internal enum class Reference(val label: String) {
    Changes("바꾼 횟수"),
    Frames("애니메이션 프레임"),
    Vsyncs("창 안 VSync")
}

internal fun referenceOf(case: PhaseCase): Reference = when (case) {
    PhaseCase.PlaceholderSize, PhaseCase.PlaceholderLoop, PhaseCase.ScrollEnabled -> Reference.Changes
    PhaseCase.AnimatedSize, PhaseCase.Rotation, PhaseCase.SkeletonScroll -> Reference.Frames
    PhaseCase.IdleSkeleton -> Reference.Vsyncs
}

/** 기대 — 프레임 수는 기기 · 빌드마다 달라서 '기준 수에 비례하느냐 · 0 이냐 · 바꿀 때마다 몇 번이냐' 로 비교한다 */
internal enum class Expect(val label: String) {
    Zero("0"),
    PerFrame("매 프레임"),
    OncePerChange("바꿀 때마다 1"),
    TwicePerChange("바꿀 때마다 2"),
    AtLeastOncePerChange("바꿀 때마다 1 이상"),
    AtLeastTwicePerChange("바꿀 때마다 2 이상"),
    PerTargetChange("목표를 바꿀 때만"),
    LayerSwaps("0° 를 지날 때만"),
    Continuous("계속"),
    Nonzero("0 아님 — 멈추지 않음")
}

/** 매 프레임 = 기준 프레임의 절반 이상, 기준 + 여유 이하(첫 · 끝 프레임은 값이 안 바뀔 수 있고, 목표 변경 컴포지션이 더해진다) */
internal const val PER_FRAME_RATIO = 0.5f
internal const val PER_FRAME_SLACK = 3

/** 계속 = 창 안 VSync 수의 25% 이상 — 느린 에뮬레이터도 넘고, 가끔 깨는 것은 못 넘는다(HiddenSpinnerFrameLab 과 같은 값) */
internal const val CONTINUOUS_RATIO = 0.25f

/** ③ 의 한 번 재기 = 0° → 90° → 0° 왕복이라 목표가 두 번 바뀐다 */
internal const val ROTATION_TARGET_CHANGES = 2

/** ③ 전: 0° 를 떠날 때 레이어 노드가 들어오고 0° 에 닿을 때 빠진다 — 왕복 두 번, 한 번에 2회까지 */
internal const val LAYER_SWAP_MAX = 4

internal fun Expect.matches(count: Int, reference: Int): Boolean = when (this) {
    Expect.Zero -> count == 0
    Expect.PerFrame -> reference > 0 && count >= ceil(reference * PER_FRAME_RATIO).toInt() && count <= reference + PER_FRAME_SLACK
    Expect.OncePerChange -> count == reference
    Expect.TwicePerChange -> count == reference * 2
    Expect.AtLeastOncePerChange -> reference > 0 && count >= reference
    Expect.AtLeastTwicePerChange -> reference > 0 && count >= reference * 2
    Expect.PerTargetChange -> count == ROTATION_TARGET_CHANGES
    Expect.LayerSwaps -> count in 1..LAYER_SWAP_MAX
    Expect.Continuous -> reference > 0 && count >= reference * CONTINUOUS_RATIO
    Expect.Nonzero -> count > 0
}

/**
 * 기대 표 — null 은 그 변형에서 세지 않는 칸.
 * 근거(Compose 1.13.1 소스):
 * - ① onTextLayout 은 측정 중에 불린다 → 거기서 쓴 상태는 이미 끝난 컴포지션이 읽은 값이라 다음 프레임에 다시 컴포즈 → 그 프레임은 옛 크기로
 *   그린다. autoSize 가 고른 크기는 결과의 layoutInput.style.fontSize 로 온다(MultiParagraphLayoutCache.performLayout).
 *   em 은 텍스트 배치 중에 그 글자 크기로 풀린다 → 상태 · 콜백이 없다.
 *   전은 '자리 크기 → 글자 크기' 반복 f(n+1) = F(3.5 × f(n)) 이다(F 는 고정된 자리 크기에서 autoSize 가 고르는 크기, 자리가 클수록 작다).
 *   글이 길어 줄 수가 크기를 정하면 F 의 기울기가 작아 한두 번에 멈추고(원문 '두 번째 프레임에 바로잡힘'),
 *   글이 짧아 봇 자리가 크기를 정하면 3.5 × 기울기가 1 을 넘어 두 값을 오가며 멈추지 않는다
 * - ② 읽은 단계부터 끝까지 다시 돈다 — 컴포지션에서 읽으면 컴포지션 · 측정 · 그리기, 측정에서 읽으면 측정 · 그리기, 그리기에서 읽으면 그리기만
 * - ③ Modifier.rotate(값) 은 graphicsLayer(rotationZ = 값) 이라 값이 바뀔 때마다 컴포지션이 새 값을 넘긴다. 단 rotate(0f) 는 this 를 돌려줘
 *   (Rotate.kt) 0° 를 지날 때 레이어 노드가 체인에 들어오고 빠진다. graphicsLayer { } 블록은 레이어 속성만 바꾼다
 * - ④ ScrollState.maxValue 는 측정 블록에서 정해지고 그 전까지 Int.MAX_VALUE 다(Scroll.kt). 내용이 다 들어가면 canScrollForward ·
 *   canScrollBackward 가 둘 다 false 라 오버스크롤도 보내지 않는다(Scrollable.kt shouldDispatchOverscroll) — enabled 조건이 필요 없다
 * - ⑤ 무한 전환은 애니메이션이 하나라도 있으면 매 VSync 프레임을 요청하고, 하나도 없으면 첫 프레임에서 isRunning = false 로 루프를 떠난다
 *   (InfiniteTransition.run). onGloballyPositioned 는 조상이 다시 배치될 때마다 위치가 바뀌었는지 보지 않고 자손 전체에 불린다
 *   (OnPositionedDispatcher.dispatchHierarchy) — 스크롤 프레임마다. onPlaced 는 부모가 그 노드를 배치할 때마다 불린다(MeasurePassDelegate
 *   "Call onPlaced callback on each placement"). 무대의 컨테이너는 스크롤 내용 Column 의 직접 자식이고, verticalScroll 은 그 Column 과 같은
 *   노드의 레이아웃 수정자라 배치 블록에서 스크롤 값을 읽는다 → 스크롤 프레임마다 Column 이 다시 배치하며 컨테이너의 onPlaced 도 불린다.
 *   그래서 후도 콜백 수는 프레임마다 — 줄어드는 것은 상태 쓰기와 그 뒤의 컴포지션 · 어긋난 프레임이다
 */
internal fun expectation(case: PhaseCase, variant: Variant, counter: Counter): Expect? {
    val before = variant == Variant.Before
    return when (case) {
        PhaseCase.PlaceholderSize, PhaseCase.PlaceholderLoop -> when (counter) {
            Counter.TextLayouts -> if (before) Expect.AtLeastTwicePerChange else Expect.OncePerChange
            Counter.Compositions, Counter.StaleFrames, Counter.BackWrites ->
                if (before) Expect.AtLeastOncePerChange else Expect.Zero
            Counter.QuietLayouts -> if (before && case == PhaseCase.PlaceholderLoop) Expect.Nonzero else Expect.Zero
            else -> null
        }
        PhaseCase.AnimatedSize -> when (counter) {
            Counter.Compositions -> if (before) Expect.PerFrame else Expect.Zero
            Counter.Measures -> if (variant == Variant.After) Expect.Zero else Expect.PerFrame
            Counter.Draws -> Expect.PerFrame
            else -> null
        }
        PhaseCase.Rotation -> when (counter) {
            Counter.Compositions -> if (before) Expect.PerFrame else Expect.PerTargetChange
            Counter.Measures, Counter.Draws -> if (before) Expect.LayerSwaps else Expect.Zero
            Counter.LayerBlocks -> if (before) null else Expect.PerFrame
            else -> null
        }
        PhaseCase.ScrollEnabled -> when (counter) {
            Counter.Compositions -> if (before) Expect.TwicePerChange else Expect.OncePerChange
            Counter.Measures -> Expect.OncePerChange
            else -> null
        }
        PhaseCase.IdleSkeleton -> when (counter) {
            Counter.FrameCallbacks -> if (before) Expect.Continuous else Expect.Zero
            Counter.RenderedFrames -> Expect.Zero
            else -> null
        }
        PhaseCase.SkeletonScroll -> when (counter) {
            Counter.PositionCallbacks -> Expect.PerFrame
            Counter.BackWrites, Counter.Compositions, Counter.StaleFrames -> if (before) Expect.PerFrame else Expect.Zero
            else -> null
        }
    }
}

/** 사례가 표에 보이는 칸 — 어느 변형에서든 기대가 있는 것만 */
internal fun countersOf(case: PhaseCase): List<Counter> =
    Counter.entries.filter { counter -> variantsOf(case).any { expectation(case, it, counter) != null } }

/** ① Placeholder 가 이번 배치의 글자 크기 × 3.5 와 맞는가 — 픽셀 반올림 여유 1.5px. 잘린 자리(null)는 판정하지 않는다 */
internal const val PLACEHOLDER_EM = 3.5f
internal const val PLACEHOLDER_TOLERANCE_PX = 1.5f

internal fun isPlaceholderConsistent(placeholderWidthPx: Float?, fontSizePx: Float): Boolean =
    placeholderWidthPx == null || abs(placeholderWidthPx - fontSizePx * PLACEHOLDER_EM) <= PLACEHOLDER_TOLERANCE_PX

/** 창 하나의 결과 */
internal data class RunResult(
    val case: PhaseCase,
    val variant: Variant,
    val counts: Map<Counter, Int>,
    /** referenceOf(case) 의 값 */
    val reference: Int,
    /** ⑤ 쉬는 창의 메인 스레드 CPU 시간(µs) — 기대 판정 없이 전 · 후를 나란히 보인다 */
    val mainCpuMicros: Long? = null,
    val windowMillis: Long? = null,
    /** 기대 판정과 상관없는 관찰(④ 처음 두 컴포지션의 enabled 등) */
    val note: String? = null,
    /** 창 안에서 화면을 건드렸다 — 스크롤 · 물결이 프레임을 만들어 결과가 무효 */
    val touched: Boolean = false
) {
    fun expect(counter: Counter): Expect? = expectation(case, variant, counter)

    /** null = 이 변형에서 세지 않는 칸 */
    fun matches(counter: Counter): Boolean? {
        val expect = expect(counter) ?: return null
        val count = counts[counter] ?: return false
        return expect.matches(count, reference)
    }

    val allMatch: Boolean
        get() = !touched && countersOf(case).all { matches(it) != false }

    /** logcat 한 줄(태그 PhaseReads) — 기기 측정 스크립트가 읽는다 */
    fun probeLine(): String = buildString {
        append("case=${case.name} variant=${variant.name} ref=$reference")
        countersOf(case).forEach { counter ->
            if (expect(counter) != null) append(" ${counter.name}=${counts[counter] ?: -1}")
        }
        mainCpuMicros?.let { append(" cpuUs=$it") }
        windowMillis?.let { append(" window=$it") }
        note?.let { append(" note=${it.replace(' ', '_')}") }
        append(" touched=$touched ok=$allMatch")
    }
}

/**
 * 카운터 묶음 — 메인 스레드에서만 센다. 카드 여럿이 같은 묶음을 쓰므로 지금 재는 무대([active])에서 온 것만 센다
 * (LazyColumn 에서 이웃 카드가 화면에 들어오며 처음 컴포즈되거나 다시 배치되는 것이 섞이지 않게)
 */
internal class PhaseCounters {
    private val counts = IntArray(Counter.entries.size)

    /** 재는 동안의 무대 — null 이면 아무것도 세지 않는다 */
    var active: PhaseCase? = null

    fun inc(stage: PhaseCase, counter: Counter) {
        if (stage == active) counts[counter.ordinal]++
    }

    operator fun get(counter: Counter): Int = counts[counter.ordinal]

    fun reset() = counts.fill(0)

    fun snapshot(): Map<Counter, Int> = Counter.entries.associateWith { counts[it.ordinal] }
}

/**
 * 한 무대가 쓰는 카운터 — 랩이 무대마다 하나만 만들어 두고 계속 준다([PhaseReadsLab.stageCounters]).
 * 불안정한 필드를 품어 strong skipping 에서 === 로 비교되므로, 컴포지션마다 새로 만들면 이것을 받는 컴포저블과 붙잡은 람다가
 * 매번 바뀐 것으로 판정된다(③ 에서 그리기가 프레임마다 무효화된 적이 있다). 데이터 클래스인 것은 측정 노드 요소의 equals 용
 */
internal data class StageCounters(private val target: PhaseCounters, private val stage: PhaseCase) {
    fun inc(counter: Counter) = target.inc(stage, counter)
}

/** ①④ 바꾸는 횟수(짝수 — 처음 상태로 돌아온다) · 간격, 애니메이션 길이, 창 길이 */
internal const val CHANGE_COUNT = 6
internal const val CHANGE_GAP_MILLIS = 450L
internal const val GROW_MILLIS = 600
internal const val ROTATE_MILLIS = 700
internal const val SCROLL_MILLIS = 600
internal const val SETTLE_MILLIS = 1_500L
internal const val TAIL_MILLIS = 300L
internal const val IDLE_WINDOW_MILLIS = 5_000L
internal const val QUIET_MILLIS = 1_000L
internal const val WINDOW_OPEN_DELAY_MILLIS = 100L
internal const val TRAIL_SIZE = 6

/** 창이 끝난 뒤 늦게 오는 FrameMetrics 보고를 기다리는 시간 */
internal const val LATE_REPORT_MILLIS = 300L

/** 사례 하나를 전 · 후 차례로 재는 대략 시간(초) */
internal fun estimatedSeconds(case: PhaseCase): Int {
    val perVariant = SETTLE_MILLIS + TAIL_MILLIS + when (case) {
        PhaseCase.PlaceholderSize, PhaseCase.PlaceholderLoop -> CHANGE_COUNT * CHANGE_GAP_MILLIS + QUIET_MILLIS
        PhaseCase.ScrollEnabled -> CHANGE_COUNT * CHANGE_GAP_MILLIS
        PhaseCase.AnimatedSize -> GROW_MILLIS.toLong()
        PhaseCase.Rotation -> ROTATE_MILLIS * 2L + 400L
        PhaseCase.IdleSkeleton -> IDLE_WINDOW_MILLIS * 2 + LATE_REPORT_MILLIS
        PhaseCase.SkeletonScroll -> SCROLL_MILLIS.toLong()
    }
    return ceil(perVariant * variantsOf(case).size / 1000f).toInt()
}

/** Looper 메시지 로그에서 VSync 로 시작한 Choreographer 프레임 디스패치를 알아보는 표식(HiddenSpinnerFrameLab 과 같은 판별) */
internal const val VSYNC_DISPATCH_MARK = "Choreographer\$FrameDisplayEventReceiver"

internal fun isVsyncDispatch(line: String): Boolean =
    line.startsWith(">>>>> Dispatching") && line.contains(VSYNC_DISPATCH_MARK)

/** API 26+ 는 프레임이 겨냥한 VSync 시각으로 창 안 프레임만 센다 — FrameMetrics 보고는 렌더가 끝난 뒤 늦게 온다 */
internal fun inWindow(intendedVsyncNanos: Long, startNanos: Long, endNanos: Long): Boolean =
    intendedVsyncNanos in startNanos until endNanos

private const val LOG_TAG = "PhaseReads"

// ==================== 화면 상태 ====================

/**
 * 화면의 상태 홀더 — 컴포저블 밖 객체라 HotSwan 의 지역 변수 쓰기 함정이 없다.
 * 카운터 · 좌표 · 터치 표시는 그리기 · 배치 · 입력에서 바꾸는 평범한 필드다(상태로 두면 그 쓰기가 다시 프레임을 부른다).
 */
internal class PhaseReadsLab {
    val counters = PhaseCounters()

    /** 카드마다 지금 보이는 변형 — 재는 동안에는 실행기가 바꾼다 */
    val variants = mutableStateMapOf<PhaseCase, Variant>()

    fun variantOf(case: PhaseCase): Variant = variants[stageCase(case)] ?: Variant.Before

    /** 칩으로 고른 변형 — 재는 동안에는 바꾸지 않는다 */
    fun select(case: PhaseCase, variant: Variant) {
        if (running == null) variants[stageCase(case)] = variant
    }

    /** 무대가 세는 카운터 — 그 무대를 재는 동안에만 센다. 같은 무대에는 늘 같은 인스턴스(메인 스레드에서만 부른다) */
    private val stageCounterCache = HashMap<PhaseCase, StageCounters>()

    fun stageCounters(stage: PhaseCase): StageCounters =
        stageCounterCache.getOrPut(stageCase(stage)) { StageCounters(counters, stageCase(stage)) }

    /** ① 두 사례 · ⑤ 두 사례는 각각 무대 하나를 같이 쓴다 */
    private fun stageCase(case: PhaseCase): PhaseCase = when (case) {
        PhaseCase.PlaceholderLoop -> PhaseCase.PlaceholderSize
        PhaseCase.SkeletonScroll -> PhaseCase.IdleSkeleton
        else -> case
    }

    /** ② 손으로 한 번 키우기 */
    suspend fun growOnce() {
        if (running != null) return
        growth.snapTo(0f)
        growth.animateTo(1f, tween(GROW_MILLIS, easing = LinearEasing))
    }

    /** 무대 세대 — 재기는 변형마다 이 값을 올려 무대를 새로 만든다(remember 상태 · 처음 컴포지션부터 다시) */
    var stageEpoch by mutableIntStateOf(0)
        private set

    // ① 무대 폭
    var wide by mutableStateOf(true)

    // ② 0 → 1 진행
    val growth = Animatable(0f)

    // ③ 목표 각도 · 지금 보이는 각도(전은 컴포지션, 후는 레이어 블록이 적는다)
    var rotationTarget by mutableFloatStateOf(0f)
    var rotationShown = 0f

    // ④ 줄 수 · 처음 두 컴포지션의 enabled
    var manyRows by mutableStateOf(false)
    val firstEnabled = mutableListOf<Boolean>()

    // ⑤ 로딩 여부 · 무대 스크롤 · 그리기 때 실제 컨테이너 위치를 재는 기준(두 변형 모두 onPlaced 로 받는다)
    var loading by mutableStateOf(false)
    val skeletonScroll = ScrollState(0)
    var containerTruth: LayoutCoordinates? = null
    var scrollDistancePx = 0f

    // ① 짧은 글 무대인가 · 마지막 텍스트 배치가 3.5em 과 맞았는가 · 최근 배치(글자/자리 sp)
    var shortHeadline by mutableStateOf(false)
    var lastLayoutConsistent = true
    val layoutTrail = ArrayDeque<String>()

    fun recordTrail(entry: String) {
        layoutTrail.addLast(entry)
        while (layoutTrail.size > TRAIL_SIZE) layoutTrail.removeFirst()
    }

    var status by mutableStateOf("대기 — 카드의 버튼을 누르면 1.5초 기다린 뒤 변형마다 잰다")
        private set
    var running by mutableStateOf<PhaseCase?>(null)
        private set

    /** 실행 요청 — 바뀔 때마다 그 카드의 LaunchedEffect 가 계획을 돈다 */
    var runToken by mutableIntStateOf(0)
        private set
    var plan: PhaseCase? = null
        private set
    val results = mutableStateMapOf<Pair<PhaseCase, Variant>, RunResult>()

    var measuring = false
    var touchedInWindow = false

    fun onUserTouch() {
        if (measuring) touchedInWindow = true
    }

    fun request(case: PhaseCase) {
        if (running != null) return
        plan = case
        runToken++
    }

    private fun startWindow() {
        counters.reset()
        touchedInWindow = false
        measuring = true
    }

    private fun endWindow() {
        measuring = false
    }

    /** 계획을 차례로 돈다 — 무대를 바꾸는 쓰기(변형 · 초기 상태)는 전부 안정 대기 전에 끝낸다 */
    suspend fun execute(case: PhaseCase, meter: IdleWindowMeter, refreshHz: Float) {
        if (plan != case) return
        running = case
        counters.active = stageCase(case)
        try {
            if (case == PhaseCase.PlaceholderSize || case == PhaseCase.PlaceholderLoop) {
                shortHeadline = case == PhaseCase.PlaceholderLoop
            }
            val variantList = variantsOf(case)
            variantList.forEachIndexed { index, variant ->
                status = "${case.label} ${index + 1}/${variantList.size} ${variant.label} — 세는 중, 화면을 건드리지 마세요"
                variants[stageCase(case)] = variant
                firstEnabled.clear()
                stageEpoch++
                val result = when (case) {
                    PhaseCase.PlaceholderSize, PhaseCase.PlaceholderLoop -> runChanges(case, variant) { wide = !wide }
                    PhaseCase.ScrollEnabled -> {
                        manyRows = false
                        runChanges(case, variant) { manyRows = !manyRows }
                    }
                    PhaseCase.AnimatedSize -> runGrow(variant)
                    PhaseCase.Rotation -> runRotate(variant)
                    PhaseCase.IdleSkeleton -> runIdle(variant, meter, refreshHz)
                    PhaseCase.SkeletonScroll -> runScroll(variant)
                }
                results[case to variant] = result
                Log.i(LOG_TAG, result.probeLine())
            }
            val done = variantList.mapNotNull { results[case to it] }
            status = "${case.label} 끝 — ${done.size}개 변형 가운데 예상과 같음 ${done.count { it.allMatch }}"
        } finally {
            // 끝났든 카드가 빠져 취소됐든 계획을 비운다 — 카드가 다시 컴포즈될 때 같은 runToken 으로 다시 돌지 않게
            plan = null
            measuring = false
            running = null
            counters.active = null
        }
    }

    /** ①④ — 안정 대기 뒤 CHANGE_COUNT 번 바꾼다. 기준 = 바꾼 횟수 */
    private suspend fun runChanges(case: PhaseCase, variant: Variant, toggle: () -> Unit): RunResult {
        delay(SETTLE_MILLIS)
        val firstTwo = firstEnabled.toList()
        startWindow()
        repeat(CHANGE_COUNT) {
            toggle()
            delay(CHANGE_GAP_MILLIS)
        }
        endWindow()
        var counts = counters.snapshot()
        val touched = touchedInWindow
        val note = when (case) {
            PhaseCase.ScrollEnabled ->
                if (variant == Variant.Before && firstTwo.isNotEmpty()) "처음 컴포지션 enabled ${firstTwo.joinToString(" → ")}" else null
            PhaseCase.PlaceholderSize, PhaseCase.PlaceholderLoop -> {
                // 바꾸기를 멈춘 뒤 1초 동안의 배치 — 0 이 아니면 쓰기가 스스로를 다시 부르며 멈추지 않는다
                val layoutsBefore = counters[Counter.TextLayouts]
                delay(QUIET_MILLIS)
                counts = counts + (Counter.QuietLayouts to counters[Counter.TextLayouts] - layoutsBefore)
                "마지막 배치(글자/자리 sp) ${layoutTrail.joinToString(" → ")}"
            }
            else -> null
        }
        return RunResult(case, variant, counts, CHANGE_COUNT, note = note, touched = touched)
    }

    /** ② — 0 에서 1 까지 GROW_MILLIS 동안. 기준 = 애니메이션이 값을 낸 프레임 수 */
    private suspend fun runGrow(variant: Variant): RunResult {
        growth.snapTo(0f)
        delay(SETTLE_MILLIS)
        startWindow()
        var frames = 0
        growth.animateTo(1f, tween(GROW_MILLIS, easing = LinearEasing)) { frames++ }
        delay(TAIL_MILLIS)
        endWindow()
        return RunResult(PhaseCase.AnimatedSize, variant, counters.snapshot(), frames, touched = touchedInWindow)
    }

    /** ③ — 0° → 90° → 0° 왕복. 기준 = 보이는 각도가 바뀐 프레임 수 */
    private suspend fun runRotate(variant: Variant): RunResult {
        rotationTarget = 0f
        delay(SETTLE_MILLIS)
        startWindow()
        rotationTarget = 90f
        var frames = awaitRotation(90f)
        rotationTarget = 0f
        frames += awaitRotation(0f)
        delay(TAIL_MILLIS)
        endWindow()
        return RunResult(PhaseCase.Rotation, variant, counters.snapshot(), frames, touched = touchedInWindow)
    }

    /** 보이는 각도가 목표에 닿을 때까지 프레임을 따라가며 바뀐 횟수를 센다 — 애니메이션이 어차피 프레임을 요청하는 동안만 돈다 */
    private suspend fun awaitRotation(target: Float): Int {
        var frames = 0
        var last = rotationShown
        val deadline = SystemClock.uptimeMillis() + ROTATE_MILLIS * 3L
        while (SystemClock.uptimeMillis() < deadline) {
            withFrameNanos { }
            if (rotationShown != last) {
                frames++
                last = rotationShown
            }
            if (rotationShown == target && frames > 0) break
        }
        return frames
    }

    /** ⑤ 쉬는 동안 — 로딩을 끄고 CPU · 그린 프레임 창, 이어서 프레임 콜백 창(로그 프린터가 CPU 를 쓰므로 창을 나눈다) */
    private suspend fun runIdle(variant: Variant, meter: IdleWindowMeter, refreshHz: Float): RunResult {
        loading = false
        delay(SETTLE_MILLIS)
        counters.reset()
        val cpu = meter.measureCpu(this)
        val callbacks = meter.measureCallbacks(this)
        val vsyncs = (callbacks.windowMillis * refreshHz / 1000f).roundToInt()
        return RunResult(
            case = PhaseCase.IdleSkeleton,
            variant = variant,
            counts = mapOf(Counter.FrameCallbacks to callbacks.count, Counter.RenderedFrames to cpu.rendered),
            reference = vsyncs,
            mainCpuMicros = cpu.cpuMicros,
            windowMillis = cpu.windowMillis,
            touched = cpu.touched || callbacks.touched
        )
    }

    /** ⑤ 스크롤 중 — 로딩을 켠 채 무대를 SCROLL_MILLIS 동안 일정하게 내린다. 기준 = 스크롤 애니메이션 프레임 수 */
    private suspend fun runScroll(variant: Variant): RunResult {
        loading = true
        skeletonScroll.scrollTo(0)
        delay(SETTLE_MILLIS)
        startWindow()
        var frames = 0
        val distance = scrollDistancePx
        skeletonScroll.scroll {
            var last = 0f
            animate(0f, distance, animationSpec = tween(SCROLL_MILLIS, easing = LinearEasing)) { value, _ ->
                scrollBy(value - last)
                last = value
                frames++
            }
        }
        delay(TAIL_MILLIS)
        endWindow()
        val result = RunResult(PhaseCase.SkeletonScroll, variant, counters.snapshot(), frames, touched = touchedInWindow)
        // 창을 닫은 뒤 무대를 처음 위치로 — 내린 채로 두면 스켈레톤 줄이 무대 밖에 있어 빈 무대로 보인다
        skeletonScroll.scrollTo(0)
        return result
    }
}

// ==================== ⑤ 쉬는 창 계측기 ====================

internal data class CpuWindow(val cpuMicros: Long, val rendered: Int, val windowMillis: Long, val touched: Boolean)
internal data class CallbackWindow(val count: Int, val windowMillis: Long, val touched: Boolean)

/**
 * 쉬는 창 두 가지를 잰다 — ① 메인 스레드 CPU 시간 + 창이 그린 프레임(FrameMetrics, 다른 스레드에서 받음)
 * ② Choreographer 프레임 콜백 수(Looper 메시지 로그). ② 의 프린터는 메시지마다 문자열을 만들어 CPU 를 쓰므로 ① 과 창을 나눈다.
 *
 * 창의 시작 · 끝은 메인 Handler 메시지로 정한다 — Compose 의 메인 디스패처는 코루틴을 이어 갈 때마다 프레임 콜백도 요청하므로,
 * 창 안에서 코루틴이 깨면 측정 자체가 프레임 하나를 만든다(HiddenSpinnerFrameLab 의 FrameWindowMeter 와 같은 방식).
 * 이 함수를 부른 코루틴 재개가 건 프레임 콜백도 있으므로 시작은 [WINDOW_OPEN_DELAY_MILLIS] 늦춰 그 프레임이 지난 뒤에 연다
 * (곧바로 열면 '후' 에서 프레임 콜백 1 이 그 몫으로 세어졌다).
 */
internal class IdleWindowMeter(private val window: Window) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val thread = HandlerThread("phase-reads-frames").apply { start() }
    private val reportHandler = Handler(thread.looper)
    private val rendered = AtomicInteger()

    @Volatile
    private var startNanos = Long.MAX_VALUE

    @Volatile
    private var endNanos = Long.MAX_VALUE

    /** 메인 스레드에서만 바꾼다 */
    private var callbacks = 0
    private var logging = false
    private var listening = false
    private var pending: List<Runnable> = emptyList()

    private val printer = Printer { line -> if (isVsyncDispatch(line)) callbacks++ }

    // debug 변형은 HotSwan 때문에 minSdk 26 이라 lintDebug 가 아래 가드를 ObsoleteSdkInt 로 센다 — release(minSdk 24)에는 필요한 가드
    @SuppressLint("ObsoleteSdkInt")
    private val listener = Window.OnFrameMetricsAvailableListener { _, metrics, _ ->
        val counted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            inWindow(metrics.getMetric(FrameMetrics.INTENDED_VSYNC_TIMESTAMP), startNanos, endNanos)
        } else {
            // API 24 · 25 는 겨냥한 VSync 시각이 없어 리스너를 붙여 둔 동안 온 보고를 모두 센다
            true
        }
        if (counted) rendered.incrementAndGet()
    }

    suspend fun measureCpu(lab: PhaseReadsLab): CpuWindow = suspendCancellableCoroutine { cont ->
        var cpuStart = 0L
        var cpuMicros = 0L
        var windowMillis = 0L
        val finish = Runnable {
            stopListening()
            pending = emptyList()
            cont.resume(CpuWindow(cpuMicros, rendered.get(), windowMillis, lab.touchedInWindow))
        }
        val end = Runnable {
            cpuMicros = (threadCpuNanos() - cpuStart) / 1_000L
            endNanos = System.nanoTime()
            lab.measuring = false
            windowMillis = (endNanos - startNanos) / 1_000_000L
            mainHandler.postDelayed(finish, LATE_REPORT_MILLIS)
        }
        val start = Runnable {
            rendered.set(0)
            lab.touchedInWindow = false
            lab.measuring = true
            endNanos = Long.MAX_VALUE
            startNanos = System.nanoTime()
            startListening()
            cpuStart = threadCpuNanos()
            mainHandler.postDelayed(end, IDLE_WINDOW_MILLIS)
        }
        pending = listOf(start, end, finish)
        mainHandler.postDelayed(start, WINDOW_OPEN_DELAY_MILLIS)
        cont.invokeOnCancellation { mainHandler.post { cancelPending(lab) } }
    }

    suspend fun measureCallbacks(lab: PhaseReadsLab): CallbackWindow = suspendCancellableCoroutine { cont ->
        var startMillis = 0L
        val end = Runnable {
            stopLogging()
            lab.measuring = false
            pending = emptyList()
            cont.resume(CallbackWindow(callbacks, SystemClock.uptimeMillis() - startMillis, lab.touchedInWindow))
        }
        val start = Runnable {
            callbacks = 0
            lab.touchedInWindow = false
            lab.measuring = true
            startMillis = SystemClock.uptimeMillis()
            Looper.getMainLooper().setMessageLogging(printer)
            logging = true
            mainHandler.postDelayed(end, IDLE_WINDOW_MILLIS)
        }
        pending = listOf(start, end)
        mainHandler.postDelayed(start, WINDOW_OPEN_DELAY_MILLIS)
        cont.invokeOnCancellation { mainHandler.post { cancelPending(lab) } }
    }

    /** 카드가 사라질 때 — 남은 메시지 · 로그 · 리스너 · 스레드를 모두 정리한다 */
    fun close() {
        pending.forEach { mainHandler.removeCallbacks(it) }
        pending = emptyList()
        stopLogging()
        stopListening()
        thread.quitSafely()
    }

    private fun cancelPending(lab: PhaseReadsLab) {
        pending.forEach { mainHandler.removeCallbacks(it) }
        pending = emptyList()
        lab.measuring = false
        stopLogging()
        stopListening()
    }

    /** 이 스레드의 CPU 시간 — 지원하지 않는 기기(-1)는 ms 단위 값으로 대신한다 */
    private fun threadCpuNanos(): Long {
        val nanos = Debug.threadCpuTimeNanos()
        return if (nanos >= 0) nanos else SystemClock.currentThreadTimeMillis() * 1_000_000L
    }

    private fun startListening() {
        if (listening) return
        window.addOnFrameMetricsAvailableListener(listener, reportHandler)
        listening = true
    }

    /** 붙인 적 없는 리스너를 떼면 IllegalArgumentException 이라 listening 으로 거른다 */
    private fun stopListening() {
        if (!listening) return
        window.removeOnFrameMetricsAvailableListener(listener)
        listening = false
    }

    /** Looper 프린터는 이 계측기와 Visibility 예제(FrameWindowMeter)만 쓴다 — 둘은 같은 화면에 없고, 창이 끝나면 null 로 되돌린다 */
    private fun stopLogging() {
        if (!logging) return
        Looper.getMainLooper().setMessageLogging(null)
        logging = false
    }
}
