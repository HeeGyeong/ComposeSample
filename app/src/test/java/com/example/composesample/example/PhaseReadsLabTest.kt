package com.example.composesample.example

import android.os.Trace
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.AbstractApplier
import androidx.compose.runtime.BroadcastFrameClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ControlledComposition
import androidx.compose.runtime.MonotonicFrameClock
import androidx.compose.runtime.Recomposer
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshots.Snapshot
import com.example.composesample.presentation.example.component.architecture.development.performance.CONTINUOUS_RATIO
import com.example.composesample.presentation.example.component.architecture.development.performance.Counter
import com.example.composesample.presentation.example.component.architecture.development.performance.Expect
import com.example.composesample.presentation.example.component.architecture.development.performance.PER_FRAME_SLACK
import com.example.composesample.presentation.example.component.architecture.development.performance.PhaseCase
import com.example.composesample.presentation.example.component.architecture.development.performance.PhaseCounters
import com.example.composesample.presentation.example.component.architecture.development.performance.PhaseReadsLab
import com.example.composesample.presentation.example.component.architecture.development.performance.StageCounters
import com.example.composesample.presentation.example.component.architecture.development.performance.Reference
import com.example.composesample.presentation.example.component.architecture.development.performance.RunResult
import com.example.composesample.presentation.example.component.architecture.development.performance.Variant
import com.example.composesample.presentation.example.component.architecture.development.performance.countersOf
import com.example.composesample.presentation.example.component.architecture.development.performance.estimatedSeconds
import com.example.composesample.presentation.example.component.architecture.development.performance.expectation
import com.example.composesample.presentation.example.component.architecture.development.performance.inWindow
import com.example.composesample.presentation.example.component.architecture.development.performance.isPlaceholderConsistent
import com.example.composesample.presentation.example.component.architecture.development.performance.isVsyncDispatch
import com.example.composesample.presentation.example.component.architecture.development.performance.matches
import com.example.composesample.presentation.example.component.architecture.development.performance.referenceOf
import com.example.composesample.presentation.example.component.architecture.development.performance.variantsOf
import io.mockk.every
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import kotlinx.coroutines.Dispatchers
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Compose 단계 읽기 · 역방향 쓰기 Lab(#202) — 기대 표 · 판정 · 로그 줄과, ⑤ 무한 전환이 프레임을 요청하는 조건.
 * 단계별 횟수(컴포지션 · 측정 · 그리기)는 UI 노드가 있어야 해서 기기 실측으로만 확인한다.
 */
class PhaseReadsLabTest {

    @Before
    fun mockTrace() {
        // runtime-android 의 컴포지션은 android.os.Trace 를 부른다 — 단위 테스트의 android.jar 는 구현이 없다
        mockkStatic(Trace::class)
        every { Trace.beginSection(any()) } returns Unit
        every { Trace.endSection() } returns Unit
    }

    @After
    fun unmockTrace() {
        unmockkStatic(Trace::class)
    }

    @Test
    fun `변형 — ② 만 레이아웃 읽기를 가운데 두고, 나머지는 원문의 전 · 후 둘`() {
        assertEquals(listOf(Variant.Before, Variant.LayoutRead, Variant.After), variantsOf(PhaseCase.AnimatedSize))
        PhaseCase.entries.filter { it != PhaseCase.AnimatedSize }.forEach {
            assertEquals(it.name, listOf(Variant.Before, Variant.After), variantsOf(it))
        }
    }

    @Test
    fun `기대 표 — 모든 사례의 모든 변형에 기대가 있고, 전과 후가 적어도 한 칸은 다르다`() {
        PhaseCase.entries.forEach { case ->
            val counters = countersOf(case)
            assertTrue(case.name, counters.isNotEmpty())
            variantsOf(case).forEach { variant ->
                assertTrue("$case/$variant", counters.any { expectation(case, variant, it) != null })
            }
            assertTrue(case.name, counters.any { expectation(case, Variant.Before, it) != expectation(case, Variant.After, it) })
        }
    }

    @Test
    fun `기대 표 — 읽은 단계부터 끝까지 다시 돈다(②), 후는 컴포지션이 없다(②③), 역방향 쓰기는 후에서 0(①⑤)`() {
        val grow = PhaseCase.AnimatedSize
        assertEquals(Expect.PerFrame, expectation(grow, Variant.Before, Counter.Compositions))
        assertEquals(Expect.PerFrame, expectation(grow, Variant.Before, Counter.Measures))
        assertEquals(Expect.Zero, expectation(grow, Variant.LayoutRead, Counter.Compositions))
        assertEquals(Expect.PerFrame, expectation(grow, Variant.LayoutRead, Counter.Measures))
        assertEquals(Expect.Zero, expectation(grow, Variant.After, Counter.Measures))
        variantsOf(grow).forEach { assertEquals(Expect.PerFrame, expectation(grow, it, Counter.Draws)) }

        assertEquals(Expect.PerFrame, expectation(PhaseCase.Rotation, Variant.Before, Counter.Compositions))
        assertEquals(Expect.PerTargetChange, expectation(PhaseCase.Rotation, Variant.After, Counter.Compositions))
        assertNull(expectation(PhaseCase.Rotation, Variant.Before, Counter.LayerBlocks))
        assertEquals(Expect.PerFrame, expectation(PhaseCase.Rotation, Variant.After, Counter.LayerBlocks))

        assertEquals(Expect.Zero, expectation(PhaseCase.PlaceholderSize, Variant.After, Counter.BackWrites))
        // ① 긴 글은 멈추고(원문), 짧은 글은 바꾸기를 멈춰도 배치가 이어진다 — 후는 둘 다 0
        assertEquals(Expect.Zero, expectation(PhaseCase.PlaceholderSize, Variant.Before, Counter.QuietLayouts))
        assertEquals(Expect.Nonzero, expectation(PhaseCase.PlaceholderLoop, Variant.Before, Counter.QuietLayouts))
        assertEquals(Expect.Zero, expectation(PhaseCase.PlaceholderLoop, Variant.After, Counter.QuietLayouts))
        assertEquals(Expect.Zero, expectation(PhaseCase.SkeletonScroll, Variant.After, Counter.BackWrites))
        // ⑤ 스크롤 — onPlaced 도 배치마다 불리므로 콜백 수는 전 · 후 모두 프레임마다, 줄어드는 것은 쓰기 · 컴포지션
        assertEquals(Expect.PerFrame, expectation(PhaseCase.SkeletonScroll, Variant.Before, Counter.PositionCallbacks))
        assertEquals(Expect.PerFrame, expectation(PhaseCase.SkeletonScroll, Variant.After, Counter.PositionCallbacks))
        assertEquals(Expect.Zero, expectation(PhaseCase.SkeletonScroll, Variant.After, Counter.Compositions))
        assertEquals(Expect.TwicePerChange, expectation(PhaseCase.ScrollEnabled, Variant.Before, Counter.Compositions))
        assertEquals(Expect.OncePerChange, expectation(PhaseCase.ScrollEnabled, Variant.After, Counter.Compositions))
        assertEquals(Expect.Continuous, expectation(PhaseCase.IdleSkeleton, Variant.Before, Counter.FrameCallbacks))
        assertEquals(Expect.Zero, expectation(PhaseCase.IdleSkeleton, Variant.After, Counter.FrameCallbacks))
    }

    @Test
    fun `기준 수 — ①④ 는 바꾼 횟수, 애니메이션 · 스크롤은 프레임, 쉬는 창은 VSync`() {
        assertEquals(Reference.Changes, referenceOf(PhaseCase.PlaceholderSize))
        assertEquals(Reference.Changes, referenceOf(PhaseCase.PlaceholderLoop))
        assertEquals(Reference.Changes, referenceOf(PhaseCase.ScrollEnabled))
        assertEquals(Reference.Frames, referenceOf(PhaseCase.AnimatedSize))
        assertEquals(Reference.Frames, referenceOf(PhaseCase.Rotation))
        assertEquals(Reference.Frames, referenceOf(PhaseCase.SkeletonScroll))
        assertEquals(Reference.Vsyncs, referenceOf(PhaseCase.IdleSkeleton))
    }

    @Test
    fun `판정 — 매 프레임은 기준의 절반 이상 · 기준 + 여유 이하, 바꿀 때마다는 정확히, 계속은 VSync 의 4분의 1 이상`() {
        assertTrue(Expect.Zero.matches(0, 36))
        assertFalse(Expect.Zero.matches(1, 36))

        assertTrue(Expect.PerFrame.matches(18, 36))
        assertFalse(Expect.PerFrame.matches(17, 36))
        assertTrue(Expect.PerFrame.matches(36 + PER_FRAME_SLACK, 36))
        assertFalse(Expect.PerFrame.matches(36 + PER_FRAME_SLACK + 1, 36))
        assertFalse(Expect.PerFrame.matches(0, 0))

        assertTrue(Expect.OncePerChange.matches(6, 6))
        assertFalse(Expect.OncePerChange.matches(7, 6))
        assertTrue(Expect.TwicePerChange.matches(12, 6))
        assertFalse(Expect.TwicePerChange.matches(11, 6))
        assertTrue(Expect.AtLeastOncePerChange.matches(9, 6))
        assertFalse(Expect.AtLeastOncePerChange.matches(5, 6))
        assertTrue(Expect.AtLeastTwicePerChange.matches(12, 6))
        assertFalse(Expect.AtLeastTwicePerChange.matches(11, 6))

        assertTrue(Expect.PerTargetChange.matches(2, 80))
        assertFalse(Expect.PerTargetChange.matches(3, 80))
        assertTrue(Expect.LayerSwaps.matches(2, 80))
        assertFalse(Expect.LayerSwaps.matches(0, 80))
        assertFalse(Expect.LayerSwaps.matches(40, 80))

        val vsyncs = 300
        assertTrue(Expect.Continuous.matches((vsyncs * CONTINUOUS_RATIO).toInt(), vsyncs))
        assertFalse(Expect.Continuous.matches(10, vsyncs))

        assertTrue(Expect.Nonzero.matches(1, 6))
        assertFalse(Expect.Nonzero.matches(0, 6))
    }

    @Test
    fun `Placeholder — 글자 크기 × 3_5 와 1_5px 안이면 맞음, 잘린 자리(null)는 판정하지 않음`() {
        assertTrue(isPlaceholderConsistent(70f, 20f))
        assertTrue(isPlaceholderConsistent(71.4f, 20f))
        assertFalse(isPlaceholderConsistent(72f, 20f))
        assertFalse(isPlaceholderConsistent(140f, 20f))
        assertTrue(isPlaceholderConsistent(null, 20f))
    }

    @Test
    fun `결과 — 한 칸이라도 다르거나 세는 중 건드렸으면 예상과 같다고 하지 않는다, 세지 않는 칸은 null`() {
        val ok = RunResult(
            case = PhaseCase.AnimatedSize,
            variant = Variant.After,
            counts = mapOf(Counter.Compositions to 0, Counter.Measures to 0, Counter.Draws to 36),
            reference = 36
        )
        assertTrue(ok.allMatch)
        assertNull(ok.matches(Counter.LayerBlocks))
        assertFalse(ok.copy(touched = true).allMatch)
        assertFalse(ok.copy(counts = ok.counts + (Counter.Compositions to 36)).allMatch)
        // 칸이 빠지면 맞다고 하지 않는다
        assertFalse(ok.copy(counts = ok.counts - Counter.Draws).allMatch)
    }

    @Test
    fun `로그 한 줄 — 측정 스크립트가 읽는 모양`() {
        val result = RunResult(
            case = PhaseCase.IdleSkeleton,
            variant = Variant.Before,
            counts = mapOf(Counter.FrameCallbacks to 290, Counter.RenderedFrames to 0),
            reference = 300,
            mainCpuMicros = 41_200,
            windowMillis = 5_001,
            note = "a b"
        )
        assertEquals(
            "case=IdleSkeleton variant=Before ref=300 FrameCallbacks=290 RenderedFrames=0 cpuUs=41200 window=5001 note=a_b touched=false ok=true",
            result.probeLine()
        )
    }

    @Test
    fun `카운터 — 재는 무대에서 센 만큼 스냅숏에 남고 reset 이면 0`() {
        val counters = PhaseCounters()
        counters.active = PhaseCase.Rotation
        val rotation = StageCounters(counters, PhaseCase.Rotation)
        repeat(3) { rotation.inc(Counter.Draws) }
        rotation.inc(Counter.Measures)
        assertEquals(3, counters[Counter.Draws])
        assertEquals(mapOf(Counter.Draws to 3, Counter.Measures to 1), counters.snapshot().filterValues { it > 0 })
        counters.reset()
        assertTrue(counters.snapshot().values.all { it == 0 })
    }

    @Test
    fun `카운터 — 다른 무대(화면에 들어온 이웃 카드)나 재지 않는 동안의 증가는 세지 않는다`() {
        val counters = PhaseCounters()
        val placeholder = StageCounters(counters, PhaseCase.PlaceholderSize)
        val grow = StageCounters(counters, PhaseCase.AnimatedSize)
        placeholder.inc(Counter.Compositions)
        assertEquals(0, counters[Counter.Compositions])

        counters.active = PhaseCase.PlaceholderSize
        grow.inc(Counter.Compositions)
        placeholder.inc(Counter.Compositions)
        assertEquals(1, counters[Counter.Compositions])

        // 같은 무대 · 같은 묶음이면 같다 — 측정 노드 요소가 리컴포지션마다 갱신되지 않는다
        assertEquals(placeholder, StageCounters(counters, PhaseCase.PlaceholderSize))
        assertNotEquals(placeholder, grow)
    }

    @Test
    fun `카운터 — 랩은 무대마다 같은 인스턴스를 준다(=== 비교라 새로 만들면 받는 컴포저블 · 람다가 매번 바뀐다), ① · ⑤ 두 사례는 한 무대`() {
        val lab = PhaseReadsLab()
        assertSame(lab.stageCounters(PhaseCase.Rotation), lab.stageCounters(PhaseCase.Rotation))
        assertSame(lab.stageCounters(PhaseCase.PlaceholderSize), lab.stageCounters(PhaseCase.PlaceholderLoop))
        assertSame(lab.stageCounters(PhaseCase.IdleSkeleton), lab.stageCounters(PhaseCase.SkeletonScroll))
        assertNotSame(lab.stageCounters(PhaseCase.Rotation), lab.stageCounters(PhaseCase.AnimatedSize))
    }

    @Test
    fun `로그 줄 · 창 — VSync 로 시작한 디스패치만, 겨냥한 VSync 가 시작 이상 끝 미만인 프레임만`() {
        assertTrue(isVsyncDispatch(">>>>> Dispatching to Handler (android.view.Choreographer\$FrameHandler) {1} android.view.Choreographer\$FrameDisplayEventReceiver@2: 0"))
        assertFalse(isVsyncDispatch("<<<<< Finished to Handler (android.view.Choreographer\$FrameHandler) {1} android.view.Choreographer\$FrameDisplayEventReceiver@2"))
        assertFalse(isVsyncDispatch(">>>>> Dispatching to Handler (android.os.Handler) {3} null: 1"))
        assertTrue(inWindow(100, 100, 200))
        assertFalse(inWindow(200, 100, 200))
        assertFalse(inWindow(99, 100, 200))
    }

    @Test
    fun `시간 — 쉬는 스켈레톤은 5초 창 둘이 변형마다라 20초를 넘고, 나머지는 10초 안팎`() {
        assertTrue(estimatedSeconds(PhaseCase.IdleSkeleton) > 20)
        PhaseCase.entries.filter { it != PhaseCase.IdleSkeleton }.forEach {
            assertTrue(it.name, estimatedSeconds(it) in 3..12)
        }
    }

    // ==================== ⑤ 무한 전환이 프레임을 요청하는 조건 (실제 컴포지션) ====================

    @Test
    fun `원문 전 — 로딩과 상관없이 애니메이션을 단 무한 전환은 매 틱 프레임을 요청한다`() {
        val harness = FrameClockComposition {
            val transition = rememberInfiniteTransition(label = "shimmer")
            transition.animateFloat(0f, 1f, infiniteRepeatable(tween(1_200, easing = LinearEasing)), label = "shimmerProgress")
        }
        try {
            assertEquals(60, harness.tick(60))
        } finally {
            harness.dispose()
        }
    }

    @Test
    fun `원문 후 — 애니메이션을 달지 않은 무한 전환은 첫 프레임 뒤로 요청이 없고, 로딩을 켜면 매 틱, 끄면 다시 0`() {
        val loading = mutableStateOf(false)
        val harness = FrameClockComposition {
            // 원문처럼 전환 객체는 늘 만들고, 애니메이션만 조건부로 단다
            val transition = rememberInfiniteTransition(label = "shimmer")
            if (loading.value) {
                transition.animateFloat(0f, 1f, infiniteRepeatable(tween(1_200, easing = LinearEasing)), label = "shimmerProgress")
            }
        }
        try {
            // isRunning 이 true 로 시작해 첫 프레임 하나는 요청한다 — 애니메이션이 없으니 거기서 false 가 되어 루프를 떠난다
            assertTrue(harness.tick(60) <= 1)
            assertEquals(0, harness.tick(60))

            loading.value = true
            harness.step()
            assertNotEquals(0, harness.tick(60))
            assertEquals(60, harness.tick(60))

            loading.value = false
            harness.step()
            assertTrue(harness.tick(60) <= 1)
            assertEquals(0, harness.tick(60))
        } finally {
            harness.dispose()
        }
    }

    /**
     * Recomposer 의 프레임 루프 없이 컴포지션을 한 단계씩 진행하고, 효과가 기다리는 프레임 시계를 직접 민다(HiddenSpinnerFrameLabTest 와 같은 방식).
     * 효과 컨텍스트에 Unconfined 를 주면 sendFrame 이 기다리던 코루틴을 그 자리에서 이어 가 다음 요청까지 등록한다 — 틱마다 결정적.
     */
    private class FrameClockComposition(content: @Composable () -> Unit) {
        private val recomposer = Recomposer(Dispatchers.Unconfined)
        private val clock = recomposer.effectCoroutineContext[MonotonicFrameClock] as BroadcastFrameClock
        private val modified = mutableSetOf<Any>()
        private val handle = Snapshot.registerApplyObserver { changed, _ -> modified.addAll(changed) }
        private val composition = ControlledComposition(UnitApplier(), recomposer).apply { setContent(content) }
        private var frameTimeNanos = 0L

        init {
            // 첫 컴포지션 뒤 DisposableEffect 가 애니메이션을 등록하며 쓴 상태를 반영한다
            repeat(3) { step() }
        }

        /** 시계에 기다리는 코루틴이 있을 때만 프레임을 보낸다 — 돌려주는 값이 곧 프레임 요청 수 */
        fun tick(frames: Int): Int {
            var requests = 0
            repeat(frames) {
                if (clock.hasAwaiters) {
                    requests++
                    frameTimeNanos += FRAME_NANOS
                    clock.sendFrame(frameTimeNanos)
                }
                step()
            }
            return requests
        }

        fun step() {
            Snapshot.sendApplyNotifications()
            val changes = modified.toSet()
            modified.clear()
            if (changes.isEmpty()) return
            composition.recordModificationsOf(changes)
            val snapshot = Snapshot.takeMutableSnapshot(
                readObserver = { composition.recordReadOf(it) },
                writeObserver = { composition.recordWriteOf(it) }
            )
            val shouldApply = try {
                snapshot.enter { composition.recompose() }.also { snapshot.apply().check() }
            } finally {
                snapshot.dispose()
            }
            if (shouldApply) {
                composition.applyChanges()
                composition.applyLateChanges()
                composition.changesApplied()
            }
        }

        fun dispose() {
            handle.dispose()
            composition.dispose()
            recomposer.cancel()
        }
    }

    private class UnitApplier : AbstractApplier<Unit>(Unit) {
        override fun insertTopDown(index: Int, instance: Unit) = Unit
        override fun insertBottomUp(index: Int, instance: Unit) = Unit
        override fun remove(index: Int, count: Int) = Unit
        override fun move(from: Int, to: Int, count: Int) = Unit
        override fun onClear() = Unit
    }

    private companion object {
        const val FRAME_NANOS = 16_666_667L
    }
}
