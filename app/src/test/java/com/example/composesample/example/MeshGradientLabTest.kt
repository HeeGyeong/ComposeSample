package com.example.composesample.example

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.IntSize
import com.example.composesample.presentation.example.component.ui.graphics.MeshGradientLab
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Mesh Gradient 예제의 순수 계산 검증 — 렌더러 선택 · 분할 수 거울(1.13.1 calculateMeshGradientSubdivisions) · OkLab 차이.
 * given : 정규화 꼭짓점 위치와 그리는 크기 / 빨강→파랑 한 줄 픽셀
 * when : 분할 수를 구하거나 OkLab 기대값(lerp)과 비교한다
 * then : 8px 간격 올림을 4~64 로 자르고, 픽셀마다 OkLab 이면 차이 ≤ 1 · 꼭짓점 4개 사이를 직선으로 이으면 차이가 커진다
 */
class MeshGradientLabTest {

    private fun grid(rows: Int, columns: Int): List<Offset> = (0..rows).flatMap { row ->
        (0..columns).map { column -> Offset(column / columns.toFloat(), row / rows.toFloat()) }
    }

    @Test
    fun `API 34 부터 화면은 Mesh 셰이더, 비트맵은 언제나 drawVertices`() {
        assertTrue(MeshGradientLab.screenRenderer(34).startsWith("Mesh 셰이더"))
        assertTrue(MeshGradientLab.screenRenderer(33).startsWith("drawVertices"))
        assertTrue(MeshGradientLab.bitmapRenderer(36).startsWith("drawVertices"))
        assertTrue(MeshGradientLab.bitmapRenderer(36).contains("대체 경로"))
        assertTrue(MeshGradientLab.bitmapRenderer(29).startsWith("drawVertices"))
    }

    @Test
    fun `분할 수 — 가장 큰 패치 길이 나누기 8px 올림, 4~64 로 자른다`() {
        // 1×1 패치 256×16 → 가로 32 · 세로 2 → 최소 4
        assertEquals(IntSize(32, 4), MeshGradientLab.subdivisions(1, 1, grid(1, 1), 256f, 16f))
        // 서명용 24px 띠 → 가로 3 → 최소 4(꼭짓점 4개)
        assertEquals(IntSize(4, 4), MeshGradientLab.subdivisions(1, 1, grid(1, 1), 24f, 4f))
        // 아주 크면 최대 64
        assertEquals(IntSize(64, 64), MeshGradientLab.subdivisions(1, 1, grid(1, 1), 2000f, 900f))
        // 2×2 격자 300×200 → 패치 150×100 → 18.75 · 12.5 올림
        assertEquals(IntSize(19, 13), MeshGradientLab.subdivisions(2, 2, grid(2, 2), 300f, 200f))
    }

    @Test
    fun `분할 수는 가장 큰 패치가 정한다 — 가운데 꼭짓점이 움직이면 값이 바뀐다`() {
        val moved = grid(2, 2).toMutableList().apply { this[4] = Offset(0.8f, 0.5f) }
        // 왼쪽 위 패치 가로: 위 변 150, 아래 변 |(240,100)-(0,100)| = 240 → 평균 195 → 25
        // 세로: 왼쪽 변 100, 오른쪽 변 |(240,100)-(150,0)| ≈ 134.5 → 평균 ≈ 117.3 → 15
        assertEquals(IntSize(25, 15), MeshGradientLab.subdivisions(2, 2, moved, 300f, 200f))
    }

    @Test
    fun `픽셀마다 OkLab 으로 섞은 줄은 기대값과 차이 1 이하`() {
        val width = 24
        val row = IntArray(width) { x -> lerp(Color.Red, Color.Blue, (x + 0.5f) / width).toArgb() }
        assertTrue(MeshGradientLab.maxGapFromOkLab(row, Color.Red, Color.Blue) <= 1)
    }

    @Test
    fun `꼭짓점 4개에서만 OkLab 을 구하고 사이를 직선으로 이으면(drawVertices 흉내) 차이가 커진다`() {
        val width = 24
        // drawVertices: 꼭짓점 u = 0, 1/3, 2/3, 1 의 OkLab 색 → 그 사이는 sRGB 성분 직선 보간
        val vertices = List(4) { k -> lerp(Color.Red, Color.Blue, k / 3f) }
        val row = IntArray(width) { x ->
            val u = (x + 0.5f) / width
            val segment = minOf((u * 3).toInt(), 2)
            val t = u * 3 - segment
            val a = vertices[segment]
            val b = vertices[segment + 1]
            Color(
                red = a.red + (b.red - a.red) * t,
                green = a.green + (b.green - a.green) * t,
                blue = a.blue + (b.blue - a.blue) * t
            ).toArgb()
        }
        val gap = MeshGradientLab.maxGapFromOkLab(row, Color.Red, Color.Blue)
        assertTrue("꼭짓점 사이 직선 보간 오차 $gap", gap >= 5)
        // sRGB 성분을 양 끝에서 바로 섞으면(Brush 와 같은 방식) 가운데 초록이 0 이라 훨씬 크다
        val naive = IntArray(width) { x ->
            val u = (x + 0.5f) / width
            Color(red = 1f - u, green = 0f, blue = u).toArgb()
        }
        assertTrue(MeshGradientLab.maxGapFromOkLab(naive, Color.Red, Color.Blue) > 60)
    }

    @Test
    fun `채널 차이 — RGB 는 0~255, 픽셀 비교는 알파까지`() {
        assertEquals(255, MeshGradientLab.channelGap(Color.Red, Color.Blue))
        assertEquals(0, MeshGradientLab.channelGap(Color.White, Color.White))
        val a = intArrayOf(0xFF102030.toInt(), 0x80FFFFFF.toInt())
        val b = intArrayOf(0xFF102031.toInt(), 0x7FFFFFFF)
        assertEquals(1, MeshGradientLab.maxPixelGap(a, b))
        assertEquals(0, MeshGradientLab.maxPixelGap(a, a.copyOf()))
    }
}
