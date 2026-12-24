package com.example.composesample.presentation.example.component.ui.graphics

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.IntSize
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Mesh Gradient 예제의 순수 계산 — 렌더러 선택 · 분할 수 거울 · OkLab 기대값과의 차이(JVM 단위 테스트 대상).
 * 근거는 ui-graphics 1.13.1 소스(MeshGradientRenderer.android.kt · MeshGradientTessellation.kt) — 이 앱이 쓰는 1.14.0-alpha02 도
 * 두 파일이 같다(달라진 것은 drawVertices 렌더러의 Paint 색뿐).
 */
internal object MeshGradientLab {

    /** 이 API 부터 하드웨어 가속 캔버스는 MeshGradientRendererV34Impl(Mesh 셰이더) */
    const val MESH_SHADER_API = 34

    private const val TARGET_PX_PER_SEGMENT = 8f
    private const val MIN_SUBDIVISION = 4
    private const val MAX_SUBDIVISION = 64

    /** 화면(하드웨어 가속 캔버스)이 쓰는 렌더러 */
    fun screenRenderer(sdk: Int): String =
        if (sdk >= MESH_SHADER_API) "Mesh 셰이더(MeshGradientRendererV34Impl)" else "drawVertices(MeshGradientRendererImpl)"

    /** 소프트웨어 캔버스(Canvas(bitmap))는 API 와 무관하게 drawVertices — API 34+ 는 V34 렌더러의 대체 경로 */
    fun bitmapRenderer(sdk: Int): String =
        if (sdk >= MESH_SHADER_API) "drawVertices(V34 의 소프트웨어 대체 경로)" else "drawVertices(MeshGradientRendererImpl)"

    /**
     * calculateMeshGradientSubdivisions 거울 — 가장 큰 패치의 평균 가로 · 세로 길이(px)를 8px 로 나눠 올림, 4~64.
     * 두 렌더러 모두 이 값이 바뀌면 정점 · 색 버퍼를 새로 만들고, Mesh 렌더러는 패치마다 Mesh 객체도 다시 만든다.
     * positions 는 행 우선 (rows+1)×(columns+1) 개의 0~1 정규화 좌표.
     */
    fun subdivisions(rows: Int, columns: Int, positions: List<Offset>, width: Float, height: Float): IntSize {
        val stride = columns + 1
        fun point(row: Int, column: Int): Offset {
            val p = positions[row * stride + column]
            return Offset(p.x * width, p.y * height)
        }
        var maxWidth = 0f
        var maxHeight = 0f
        for (row in 0 until rows) {
            for (column in 0 until columns) {
                val topLeft = point(row, column)
                val topRight = point(row, column + 1)
                val bottomLeft = point(row + 1, column)
                val bottomRight = point(row + 1, column + 1)
                val patchWidth = ((topRight - topLeft).getDistance() + (bottomRight - bottomLeft).getDistance()) * 0.5f
                val patchHeight = ((bottomLeft - topLeft).getDistance() + (bottomRight - topRight).getDistance()) * 0.5f
                maxWidth = max(maxWidth, patchWidth)
                maxHeight = max(maxHeight, patchHeight)
            }
        }
        return IntSize(
            ceil(maxWidth / TARGET_PX_PER_SEGMENT).toInt().coerceIn(MIN_SUBDIVISION, MAX_SUBDIVISION),
            ceil(maxHeight / TARGET_PX_PER_SEGMENT).toInt().coerceIn(MIN_SUBDIVISION, MAX_SUBDIVISION)
        )
    }

    /**
     * 왼쪽 start → 오른쪽 end 인 한 줄 픽셀(ARGB)과 OkLab 기대값(Compose lerp)의 최대 채널 차이(0~255).
     * 픽셀 x 의 진행률은 픽셀 가운데 (x + 0.5) / 폭. Mesh 셰이더는 픽셀마다 OkLab 으로 섞어 거의 0,
     * drawVertices 는 꼭짓점에서만 OkLab 값을 구하고 그 사이는 직선으로 이어 꼭짓점 간격이 넓을수록 커진다.
     */
    fun maxGapFromOkLab(row: IntArray, start: Color, end: Color): Int {
        var gap = 0
        for (x in row.indices) {
            val expected = lerp(start, end, (x + 0.5f) / row.size)
            val actual = Color(row[x])
            gap = max(gap, channelGap(actual, expected))
        }
        return gap
    }

    /** 두 색의 RGB 최대 채널 차이(0~255) */
    fun channelGap(a: Color, b: Color): Int = maxOf(
        abs(a.red - b.red), abs(a.green - b.green), abs(a.blue - b.blue)
    ).let { (it * 255).roundToInt() }

    /** 두 그림(ARGB)의 최대 채널 차이 — 알파 포함 */
    fun maxPixelGap(a: IntArray, b: IntArray): Int {
        require(a.size == b.size) { "크기가 다름: ${a.size} vs ${b.size}" }
        var gap = 0
        for (i in a.indices) {
            var shift = 0
            while (shift <= 24) {
                gap = max(gap, abs(((a[i] ushr shift) and 0xFF) - ((b[i] ushr shift) and 0xFF)))
                shift += 8
            }
        }
        return gap
    }
}
