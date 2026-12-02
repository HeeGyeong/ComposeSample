package com.example.composesample.presentation.example.component.ui.canvas

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.util.lerp

/**
 * 3D 궤도 로더(#192)의 그리기 — 같은 그림을 세 가지로 그린다(OrbitVariant).
 * 프레임마다 도는 그리기 반복문이라 HotSwan(debug) 재작성 아래 그리기 시간이 틀린다 → 이 파일(OrbitLoaderDrawingKt)과
 * OrbitBrushCache 를 app/build.gradle 에서 뺀다(RecordScopeDrawingKt · MeshRibbonDrawingKt 와 같은 이유).
 *
 * 원문 색은 테마 상수(theme.Sky500 · Violet400)라 Tailwind 같은 이름의 값으로 바꿨다. 배경 · 그림자는 원문대로 검정.
 */
internal val OrbitDot = Color(0xFF0EA5E9)
internal val OrbitDiffuse = Color(0xFFA78BFA)
internal val OrbitShadow = Color(0xFF000000)

/**
 * 원문 Canvas 람다 그대로 — 점 계산([originalPoints])에서 List · Point3 · sortedBy 복사본을 만들고,
 * 점마다 Brush.radialGradient 두 개(색 목록 포함)를 새로 만든다. 브러시를 처음 칠할 때 ShaderBrush.applyTo 가
 * TransformShader · 색 LongArray · 플랫폼 RadialGradient(네이티브 셰이더)를 만든다(ui-graphics 1.13.0 Brush.kt · AndroidShader.android.kt).
 */
internal fun DrawScope.drawOrbitOriginal(progress: Float, spec: OrbitSpec, matrix: Matrix) {
    val radius = size.minDimension * .4f
    val dotRadius = size.minDimension * .05f
    val depth = radius * kotlin.math.sin(spec.tilt * kotlin.math.PI.toFloat() / 180f)
    val camera = radius * 2.5f

    originalPoints(progress, spec, matrix, size.minDimension)
        .forEach { point ->
            val scale = (camera - depth) / (camera - point.z)
            val size = dotRadius * scale * scale
            val dotCenter = center + Offset(point.x, point.y)
            val nearness = ((point.z + depth) / (2f * depth)).coerceIn(0f, 1f)
            drawCircle(
                color = OrbitDot,
                radius = size,
                center = dotCenter,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        OrbitShadow.copy(alpha = lerp(.9f, 0f, nearness)),
                        OrbitShadow.copy(alpha = lerp(1f, .85f, nearness)),
                    ),
                    center = dotCenter - Offset(point.x, point.y) / radius * size * .5f,
                    radius = size * 1.5f,
                ),
                radius = size,
                center = dotCenter,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        OrbitDiffuse.copy(alpha = .6f),
                        OrbitDiffuse.copy(alpha = 0f),
                    ),
                    center = dotCenter + Offset(point.x, point.y) / radius * size * .6f,
                    radius = size,
                ),
                radius = size,
                center = dotCenter,
            )
        }
}

/**
 * 배열판 — [frame] 은 그리기 전에 update 한다. [brushes] 가 null 이면 원문처럼 점마다 브러시를 새로 만들고(ARRAYS),
 * 있으면 미리 만든 브러시를 캔버스 변환으로 옮겨 쓴다(CACHED_BRUSH). [shading] 을 끄면 그림자 · 확산 두 겹을 건너뛴다.
 */
internal fun DrawScope.drawOrbitFrame(frame: OrbitFrame, shading: Boolean, brushes: OrbitBrushCache?) {
    val canvasCenter = center
    for (k in 0 until frame.count) {
        val i = frame.order[k]
        val point = Offset(frame.x[i], frame.y[i])
        val dotSize = frame.size[i]
        val nearness = frame.nearness[i]
        val dotCenter = canvasCenter + point
        drawCircle(color = OrbitDot, radius = dotSize, center = dotCenter)
        if (!shading) continue
        // 그림자는 궤도 중심 쪽으로 · 확산광은 바깥쪽으로 비킨 방사형 그라데이션(원문 식)
        val toward = point / frame.radius
        val shadowCenter = dotCenter - toward * dotSize * .5f
        val diffuseCenter = dotCenter + toward * dotSize * .6f
        if (brushes == null) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        OrbitShadow.copy(alpha = lerp(.9f, 0f, nearness)),
                        OrbitShadow.copy(alpha = lerp(1f, .85f, nearness)),
                    ),
                    center = shadowCenter,
                    radius = dotSize * 1.5f,
                ),
                radius = dotSize,
                center = dotCenter,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(OrbitDiffuse.copy(alpha = .6f), OrbitDiffuse.copy(alpha = 0f)),
                    center = diffuseCenter,
                    radius = dotSize,
                ),
                radius = dotSize,
                center = dotCenter,
            )
        } else {
            // 브러시는 원점 · 단위 반지름에 고정 — 그라데이션 중심으로 옮기고 점 크기만큼 키운 좌표계에서 원을 그린다
            brushes.shadow(nearness)?.let { shadow ->
                withTransform({
                    translate(shadowCenter.x, shadowCenter.y)
                    scale(dotSize, dotSize, pivot = Offset.Zero)
                }) {
                    drawCircle(brush = shadow, radius = 1f, center = toward * .5f)
                }
            }
            withTransform({
                translate(diffuseCenter.x, diffuseCenter.y)
                scale(dotSize, dotSize, pivot = Offset.Zero)
            }) {
                drawCircle(brush = brushes.diffuse, radius = 1f, center = toward * -.6f)
            }
        }
    }
}

/**
 * 미리 만든 브러시 — 그라데이션 중심이 원점에 고정이라 ShaderBrush 가 셰이더를 한 번만 만든다(캔버스 크기가 같은 동안).
 * 그림자 색은 가까움에 따라 연속으로 바뀌므로 [levels] 단계로 나눠 만든다(64단계면 알파 차이 ≤ 0.007).
 * 가까움이 NaN(기울기 0)이면 원문처럼 그림자 겹을 그리지 않는다(원문은 NaN 알파가 0 이 되어 안 보인다).
 */
internal class OrbitBrushCache(private val levels: Int = 64) {
    private val shadows = arrayOfNulls<Brush>(levels)
    var created = 0
        private set

    val diffuse: Brush = Brush.radialGradient(
        colors = listOf(OrbitDiffuse.copy(alpha = .6f), OrbitDiffuse.copy(alpha = 0f)),
        center = Offset.Zero,
        radius = 1f,
    ).also { created++ }

    fun shadow(nearness: Float): Brush? {
        if (nearness.isNaN()) return null
        val level = (nearness * (levels - 1) + .5f).toInt().coerceIn(0, levels - 1)
        return shadows[level] ?: run {
            val n = level / (levels - 1f)
            Brush.radialGradient(
                colors = listOf(
                    OrbitShadow.copy(alpha = lerp(.9f, 0f, n)),
                    OrbitShadow.copy(alpha = lerp(1f, .85f, n)),
                ),
                center = Offset.Zero,
                radius = 1.5f,
            ).also {
                shadows[level] = it
                created++
            }
        }
    }
}

/**
 * 픽셀 검사용 오프스크린 렌더러 — 검정으로 지운 비트맵에 점마다 다른 단색을 **안티에일리어싱 없이** 그리고(경계에서 섞인 색이
 * 다른 점 번호로 읽히지 않게) 픽셀을 읽는다. 소프트웨어 Canvas 라 백그라운드 스레드에서 부른다. 검사 한 번에 하나씩 만든다.
 */
internal class OrbitIdRenderer(val sizePx: Int) {
    private val bitmap = ImageBitmap(sizePx, sizePx)
    private val canvas = Canvas(bitmap)
    private val scope = CanvasDrawScope()
    private val paint = Paint().apply { isAntiAlias = false }
    val pixels = IntArray(sizePx * sizePx)

    fun render(frame: OrbitFrame): IntArray {
        val area = Size(sizePx.toFloat(), sizePx.toFloat())
        scope.draw(Density(1f), LayoutDirection.Ltr, canvas, area) {
            drawRect(Color.Black)
            val canvasCenter = center
            drawIntoCanvas { target ->
                for (k in 0 until frame.count) {
                    val i = frame.order[k]
                    paint.color = Color(OrbitPixelMath.idColor(i))
                    target.drawCircle(frame.centerOf(i, canvasCenter), frame.size[i], paint)
                }
            }
        }
        bitmap.readPixels(pixels)
        return pixels
    }
}

/**
 * ② 픽셀 검사 — 진행률 0~1 을 [frames] 개로 나눠 정렬 세 가지를 모두 그려 센다. 백그라운드에서 부른다.
 * suspend 람다는 facade 제외에 안 드는 별도 클래스로 컴파일되므로 반복문은 이 일반 함수에 둔다(HotSwan 가이드).
 */
internal fun scanOrbitPixels(spec: OrbitSpec, bob: Boolean, sizePx: Int = 240, frames: Int = 120): List<PixelScanResult> {
    val renderer = OrbitIdRenderer(sizePx)
    val frame = OrbitFrame(spec.dotCount)
    val matrix = orbitMatrix(spec.tilt)
    val zBuffer = FloatArray(sizePx * sizePx)
    val covers = IntArray(sizePx * sizePx)
    return OrbitSort.entries.map { sort ->
        var framesWithWrong = 0
        var wrongPixels = 0L
        var overlapPixels = 0L
        var wrongPairs = 0L
        for (f in 0 until frames) {
            frame.update(f / frames.toFloat(), spec, matrix, sizePx.toFloat(), sort, bob)
            val pixels = renderer.render(frame)
            val scan = OrbitPixelMath.scan(frame, pixels, sizePx, sizePx, zBuffer, covers)
            if (scan.wrongPixels > 0) framesWithWrong++
            wrongPixels += scan.wrongPixels
            overlapPixels += scan.overlapPixels
            wrongPairs += wrongOrderPairs(frame)
        }
        PixelScanResult(sort, frames, framesWithWrong, wrongPixels, overlapPixels, wrongPairs)
    }
}
