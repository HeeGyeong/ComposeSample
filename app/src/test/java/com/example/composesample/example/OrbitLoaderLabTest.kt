package com.example.composesample.example

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.example.composesample.presentation.example.component.ui.canvas.OrbitBenchLoad
import com.example.composesample.presentation.example.component.ui.canvas.OrbitBenchWindow
import com.example.composesample.presentation.example.component.ui.canvas.OrbitDrawSamples
import com.example.composesample.presentation.example.component.ui.canvas.OrbitFrame
import com.example.composesample.presentation.example.component.ui.canvas.OrbitPixelMath
import com.example.composesample.presentation.example.component.ui.canvas.OrbitSort
import com.example.composesample.presentation.example.component.ui.canvas.OrbitSpec
import com.example.composesample.presentation.example.component.ui.canvas.OrbitVariant
import com.example.composesample.presentation.example.component.ui.canvas.map3
import com.example.composesample.presentation.example.component.ui.canvas.mapReadout
import com.example.composesample.presentation.example.component.ui.canvas.orbitDotSize
import com.example.composesample.presentation.example.component.ui.canvas.orbitMatrix
import com.example.composesample.presentation.example.component.ui.canvas.orbitNearness
import com.example.composesample.presentation.example.component.ui.canvas.originalPoints
import com.example.composesample.presentation.example.component.ui.canvas.summarizeBench
import com.example.composesample.presentation.example.component.ui.canvas.wrongOrderPairs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * 3D 궤도 로더(#192)의 계산 — 원문 식 · 배열판 · 정렬 · 겹침 판정 · 픽셀 판정 · 측정 집계를 JVM 에서 고정한다.
 * given : 원문 기본값(점 32 · 기울기 80° · 물결 2)과 크기 240
 * when : 진행률 0~1 을 잘게 나눠 원문 List 경로와 배열 경로를 나란히 계산한다
 * then : 두 경로는 비트 단위로 같고, z 순 정렬이면 순서가 틀린 겹친 쌍이 하나도 없다
 */
class OrbitLoaderLabTest {

    private val spec = OrbitSpec()
    private val matrix = orbitMatrix(spec.tilt)

    @Test
    fun `배열판은 원문 List 계산과 비트 단위로 같은 점을 같은 순서로 만든다`() {
        val frame = OrbitFrame()
        for (k in 0 until 480) {
            val progress = k / 480f
            val original = originalPoints(progress, spec, matrix, 240f)
            frame.update(progress, spec, matrix, 240f, OrbitSort.DEPTH)
            assertEquals(original.size, frame.count)
            original.forEachIndexed { position, point ->
                val i = frame.order[position]
                assertEquals("x k=$k p=$position", point.x.toRawBits(), frame.x[i].toRawBits())
                assertEquals("y k=$k p=$position", point.y.toRawBits(), frame.y[i].toRawBits())
                assertEquals("z k=$k p=$position", point.z.toRawBits(), frame.z[i].toRawBits())
            }
        }
    }

    @Test
    fun `map(Offset) 은 x · y 만 같고 z 는 map3 에만 — rotateX 하나면 z = y·sin(tilt)`() {
        for (index in 0 until spec.dotCount) {
            val r = mapReadout(matrix, index, progress = 0.1f, spec = spec)
            assertEquals(r.map3X, r.mapX, 0f)
            assertEquals(r.map3Y, r.mapY, 0f)
            assertEquals(r.zFromY, r.map3Z, 1e-6f)
        }
        // 화면 아래쪽(y > 0)이 z > 0 — 가까운 쪽
        val below = matrix.map3(0f, 1f, 0f)
        assertTrue(below.z > 0f)
        assertEquals(sin(80.0 * PI / 180.0).toFloat(), below.z, 1e-6f)
    }

    @Test
    fun `z 순이면 순서가 틀린 겹친 쌍 0 · 정렬하지 않으면 생긴다`() {
        val frame = OrbitFrame()
        var unsortedWrongFrames = 0
        for (k in 0 until 120) {
            val progress = k / 120f
            frame.update(progress, spec, matrix, 240f, OrbitSort.DEPTH)
            assertEquals("k=$k", 0, wrongOrderPairs(frame))
            frame.update(progress, spec, matrix, 240f, OrbitSort.NONE)
            if (wrongOrderPairs(frame) > 0) unsortedWrongFrames++
        }
        assertTrue("정렬 안 함에서 틀린 프레임 $unsortedWrongFrames", unsortedWrongFrames > 0)
    }

    @Test
    fun `물결이 없으면 화면 y 순도 틀린 겹침 0 — 물결이 끼면 대부분의 프레임에서 틀린다`() {
        val byScreenY = OrbitFrame()
        var wrongFramesWithBob = 0
        var wrongPairsWithBob = 0
        for (k in 0 until 120) {
            val progress = k / 120f
            // 물결이 없으면 화면 y 와 z 는 둘 다 y 의 증가 함수 — 좌우 대칭인 점(겹치지 않음)끼리만 float 반올림으로 순서가 갈린다
            byScreenY.update(progress, spec, matrix, 240f, OrbitSort.SCREEN_Y, bob = false)
            assertEquals("k=$k", 0, wrongOrderPairs(byScreenY))
            byScreenY.update(progress, spec, matrix, 240f, OrbitSort.SCREEN_Y, bob = true)
            val pairs = wrongOrderPairs(byScreenY)
            if (pairs > 0) wrongFramesWithBob++
            wrongPairsWithBob += pairs
        }
        // 물결(위아래 ±0.2·반지름)이 궤도 높이(반지름·cos 80° ≈ 0.17)보다 커서 화면 위치가 깊이를 따르지 않는다 — 120프레임 중 108(쌍 964)
        assertTrue("틀린 프레임 $wrongFramesWithBob · 쌍 $wrongPairsWithBob", wrongFramesWithBob > 60)
    }

    @Test
    fun `가장 가까운 점이 dotRadius · 기울기 0 이면 가까움이 NaN 이고 sRGB 색은 NaN 알파를 0 으로`() {
        val frame = OrbitFrame()
        frame.update(0.1f, spec, matrix, 240f, OrbitSort.DEPTH)
        assertEquals(frame.dotRadius, orbitDotSize(frame.dotRadius, frame.camera, frame.depth, frame.depth), 1e-5f)
        val farthest = frame.order[0]
        val nearest = frame.order[frame.count - 1]
        assertTrue(frame.size[farthest] < frame.size[nearest])

        assertTrue(orbitNearness(0f, depth = 0f).isNaN())
        // 원문 그림자 색 — 크래시 없이 알파 0(그림자 겹이 사라진다)
        assertEquals(0f, Color.Black.copy(alpha = Float.NaN).alpha, 0f)
        val flat = OrbitFrame().apply { update(0.1f, OrbitSpec(tilt = 0f), orbitMatrix(0f), 240f, OrbitSort.DEPTH) }
        assertTrue((0 until flat.count).all { flat.nearness[it].isNaN() })
    }

    @Test
    fun `점 번호 색은 32개 모두 다르고 검정이 아니며 되읽힌다`() {
        val colors = (0 until 32).map { OrbitPixelMath.idColor(it) }
        assertEquals(32, colors.toSet().size)
        assertFalse(colors.contains(0xFF000000.toInt()))
        colors.forEachIndexed { i, argb -> assertEquals(i, OrbitPixelMath.decode(argb, 32)) }
        assertEquals(-1, OrbitPixelMath.decode(0xFF000000.toInt(), 32))
    }

    @Test
    fun `픽셀 판정 — 순서대로 칠한 버퍼에서 z 순은 0 · 순서가 틀린 쌍이 있는 프레임은 틀린 픽셀`() {
        val size = 240
        val frame = OrbitFrame()
        val zBuffer = FloatArray(size * size)
        val covers = IntArray(size * size)
        var checkedWrongFrame = false
        for (k in 0 until 120) {
            val progress = k / 120f
            frame.update(progress, spec, matrix, size.toFloat(), OrbitSort.DEPTH)
            val sorted = OrbitPixelMath.scan(frame, paint(frame, size), size, size, zBuffer, covers)
            assertEquals("k=$k", 0, sorted.wrongPixels)

            frame.update(progress, spec, matrix, size.toFloat(), OrbitSort.NONE)
            if (!checkedWrongFrame && wrongOrderPairs(frame) > 0) {
                val unsorted = OrbitPixelMath.scan(frame, paint(frame, size), size, size, zBuffer, covers)
                assertTrue("k=$k wrong=${unsorted.wrongPixels}", unsorted.wrongPixels > 0)
                assertTrue(unsorted.overlapPixels > 0)
                checkedWrongFrame = true
            }
        }
        assertTrue(checkedWrongFrame)
    }

    @Test
    fun `그리기 표본 중앙값과 측정 집계 — 건드린 창은 뺀다`() {
        val samples = OrbitDrawSamples(capacity = 4)
        assertNull(samples.medianMicros())
        listOf(3_000L, 1_000L, 2_000L, 10_000L, 99_000L).forEach(samples::record)
        // 용량 4 까지만 담는다 → 1 · 2 · 3 · 10µs 의 중앙값 2.5µs
        assertEquals(2.5, samples.medianMicros()!!, 1e-9)

        fun window(variant: OrbitVariant, round: Int, lambda: Double, bytes: Long, touched: Boolean = false) =
            OrbitBenchWindow(variant, OrbitBenchLoad.ONE, round, 120, lambda, 0.5, 0.3, bytes, 1, touched)

        val rows = summarizeBench(
            listOf(
                window(OrbitVariant.ORIGINAL, 1, 300.0, 120 * 1024 * 20),
                window(OrbitVariant.ORIGINAL, 2, 100.0, 120 * 1024 * 10),
                window(OrbitVariant.ORIGINAL, 3, 900.0, 120 * 1024 * 99, touched = true),
                window(OrbitVariant.ARRAYS, 1, 50.0, 120 * 1024 * 4),
            )
        )
        val original = rows.first { it.variant == OrbitVariant.ORIGINAL }
        assertEquals(2, original.windows)
        assertEquals(200.0, original.drawLambdaMicros!!, 1e-9)
        assertEquals(15.0, original.allocatedKbPerFrame!!, 1e-9)
        assertEquals(listOf(OrbitVariant.ORIGINAL, OrbitVariant.ARRAYS), rows.map { it.variant })
    }

    /** 순서대로 원을 채운다(픽셀 중심이 원 안이면 그 점 색) — 안티에일리어싱 없는 렌더의 JVM 거울 */
    private fun paint(frame: OrbitFrame, size: Int): IntArray {
        val pixels = IntArray(size * size) { 0xFF000000.toInt() }
        val center = Offset(size / 2f, size / 2f)
        for (k in 0 until frame.count) {
            val i = frame.order[k]
            val c = frame.centerOf(i, center)
            val r = frame.size[i]
            for (py in 0 until size) {
                val dy = py + .5f - c.y
                if (abs(dy) > r) continue
                for (px in 0 until size) {
                    val dx = px + .5f - c.x
                    if (dx * dx + dy * dy <= r * r) pixels[py * size + px] = OrbitPixelMath.idColor(i)
                }
            }
        }
        return pixels
    }
}
