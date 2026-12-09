package com.example.composesample.presentation.example.component.ui.graphics

import android.graphics.Bitmap
import android.graphics.ColorSpace
import android.graphics.HardwareRenderer
import android.graphics.PixelFormat
import android.graphics.RenderNode
import android.hardware.HardwareBuffer
import android.media.ImageReader
import android.os.Build
import androidx.annotation.ChecksSdkIntAtLeast
import androidx.annotation.RequiresApi
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.graphics.Canvas as ComposeCanvas

/**
 * 화면과 같은 경로(하드웨어 가속 캔버스)로 그려 픽셀을 읽는 GPU 오프스크린 측정기 — API 29+.
 *
 * Compose 1.13 의 MeshGradientPainter 는 API 34+ 에서 캔버스가 하드웨어 가속일 때만 Mesh 셰이더로 그리고,
 * 소프트웨어 캔버스(Canvas(bitmap))에서는 drawVertices 렌더러로 되돌아간다. 그래서 비트맵에 그려 읽는 측정은
 * API 34+ 에서 화면과 다른 렌더러를 잰다. 여기서는 RenderNode 에 기록(RecordingCanvas — isHardwareAccelerated = true)한 뒤
 * HardwareRenderer 로 ImageReader 표면에 GPU 렌더해, 화면이 쓰는 렌더러의 결과를 창 없이 읽는다.
 */
@ChecksSdkIntAtLeast(api = Build.VERSION_CODES.Q)
internal fun gpuOffscreenAvailable(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q

/** GPU 오프스크린 렌더 결과 — 읽을 수 있는 ARGB_8888 사본과 기록 캔버스의 하드웨어 가속 여부 */
internal class GpuRender(val bitmap: Bitmap, val hardwareAccelerated: Boolean)

@RequiresApi(Build.VERSION_CODES.Q)
internal object MeshGpuOffscreen {

    /**
     * block 을 width×height 로 GPU 렌더한다. 이미지가 오지 않으면 IllegalStateException — 호출부가 runCatching 으로 받아
     * 측정 실패 문구로 보인다(조용히 소프트웨어 값으로 바꿔치지 않는다).
     */
    fun render(width: Int, height: Int, density: Density, block: DrawScope.() -> Unit): GpuRender {
        val reader = ImageReader.newInstance(
            width, height, PixelFormat.RGBA_8888, 1,
            HardwareBuffer.USAGE_GPU_SAMPLED_IMAGE or HardwareBuffer.USAGE_GPU_COLOR_OUTPUT
        )
        val node = RenderNode("meshGradientProbe")
        val renderer = HardwareRenderer()
        try {
            node.setPosition(0, 0, width, height)
            val canvas = node.beginRecording(width, height)
            val accelerated = canvas.isHardwareAccelerated
            try {
                CanvasDrawScope().draw(
                    density, LayoutDirection.Ltr, ComposeCanvas(canvas),
                    Size(width.toFloat(), height.toFloat()), block
                )
            } finally {
                node.endRecording()
            }
            // 불투명 표면이면 투명한 곳이 검게 채워져 '빠진 꼭짓점' 같은 투명 영역을 잘못 읽는다
            renderer.isOpaque = false
            renderer.setSurface(reader.surface)
            renderer.setContentRoot(node)
            renderer.createRenderRequest().setWaitForPresent(true).syncAndDraw()
            val image = reader.acquireNextImage() ?: error("GPU 렌더 이미지가 오지 않음")
            image.use {
                val buffer = it.hardwareBuffer ?: error("HardwareBuffer 없음")
                buffer.use { hardwareBuffer ->
                    val wrapped = Bitmap.wrapHardwareBuffer(hardwareBuffer, ColorSpace.get(ColorSpace.Named.SRGB))
                        ?: error("wrapHardwareBuffer 실패")
                    // HARDWARE 비트맵은 픽셀을 직접 못 읽으므로 ARGB_8888 로 복사한다
                    val copy = wrapped.copy(Bitmap.Config.ARGB_8888, false) ?: error("ARGB_8888 복사 실패")
                    wrapped.recycle()
                    return GpuRender(copy, accelerated)
                }
            }
        } finally {
            renderer.destroy()
            node.discardDisplayList()
            reader.close()
        }
    }
}
