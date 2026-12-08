package com.example.composesample.presentation.example.component.ui.graphics

import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.view.Window
import androidx.annotation.ChecksSdkIntAtLeast
import androidx.annotation.RequiresApi
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.LinearGradientShader
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.graphics.createBitmap
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * 광색역 예제의 플랫폼 호출(API 29+) — 창 colorMode · 화면 판정 · 오프스크린 비트맵에 Compose 로 그려 읽기 · PixelCopy.
 * Bitmap.getColor(색 공간 성분 읽기)와 Display.getPreferredWideGamutColorSpace 가 API 29 라 객체 하나에 모았다.
 * Compose 가 색을 색 공간째 넘기는 경로도 API 29 부터다(1.12+ setNativeColor · 그라데이션 color long).
 */
@ChecksSdkIntAtLeast(api = Build.VERSION_CODES.Q)
internal fun wideGamutProbeAvailable(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q

@RequiresApi(Build.VERSION_CODES.Q)
internal object WideGamutApi29 {

    /** 이 기기 · 이 창의 광색역 상태 */
    class WindowGamut(
        val screenWide: Boolean,
        val displayWide: Boolean?,
        val preferredSpace: String,
        val displayHdr: Boolean?,
        val colorMode: Int,
        val windowWide: Boolean
    )

    fun read(window: Window): WindowGamut {
        val display = window.decorView.display
        return WindowGamut(
            screenWide = window.context.resources.configuration.isScreenWideColorGamut,
            displayWide = display?.isWideColorGamut,
            preferredSpace = display?.preferredWideGamutColorSpace?.name ?: "없음",
            displayHdr = display?.isHdr,
            colorMode = window.colorMode,
            windowWide = window.isWideColorGamut
        )
    }

    fun colorMode(window: Window): Int = window.colorMode

    fun setColorMode(window: Window, mode: Int) {
        window.colorMode = mode
    }

    /** 원문 스니펫 그대로 — window.isWideColorGamut 일 때만 켠다. 돌려준 값은 실행 전 조건 */
    fun runOriginalSnippet(window: Window): Boolean {
        val condition = window.isWideColorGamut
        if (condition) window.colorMode = ActivityInfo.COLOR_MODE_WIDE_COLOR_GAMUT
        return condition
    }

    /** 원문 스니펫의 onDispose 그대로 — 들어올 때 값과 상관없이 DEFAULT */
    fun runOriginalDispose(window: Window) {
        window.colorMode = ActivityInfo.COLOR_MODE_DEFAULT
    }

    /**
     * Compose 로 오프스크린 비트맵(지정한 저장 형식 · 색 공간)에 그린 뒤 (x, y) 픽셀을 그 비트맵 공간 성분으로 읽는다.
     * 창이 아니라 비트맵이라 화면이 광색역이 아니어도(에뮬레이터 포함) 'Compose 가 무엇을 넘겼나' 가 그대로 남는다.
     */
    fun drawAndRead(
        width: Int,
        height: Int,
        config: Bitmap.Config,
        space: android.graphics.ColorSpace.Named,
        x: Int,
        y: Int,
        block: DrawScope.() -> Unit
    ): FloatArray {
        val bitmap = createBitmap(width, height, config, true, android.graphics.ColorSpace.get(space))
        try {
            drawInto(bitmap, block)
            val c = bitmap.getColor(x, y)
            return floatArrayOf(c.red(), c.green(), c.blue())
        } finally {
            bitmap.recycle()
        }
    }

    private fun drawInto(bitmap: Bitmap, block: DrawScope.() -> Unit) {
        val canvas = Canvas(bitmap.asImageBitmap())
        CanvasDrawScope().draw(
            Density(1f),
            LayoutDirection.Ltr,
            canvas,
            Size(bitmap.width.toFloat(), bitmap.height.toFloat()),
            block
        )
    }

    /** 단색 칸 하나 */
    fun solid(color: Color, config: Bitmap.Config, space: android.graphics.ColorSpace.Named): FloatArray =
        drawAndRead(9, 9, config, space, 4, 4) { drawRect(color) }

    /** 같은 색 두 개로 만든 그라데이션(셰이더 경로) */
    fun viaShader(color: Color, config: Bitmap.Config, space: android.graphics.ColorSpace.Named): FloatArray =
        drawAndRead(9, 9, config, space, 4, 4) { drawRect(Brush.horizontalGradient(listOf(color, color))) }

    /** 가로 그라데이션 101px 의 가운데(진행 0.5) 픽셀 */
    fun gradientMiddle(
        colors: List<Color>,
        config: Bitmap.Config,
        space: android.graphics.ColorSpace.Named
    ): FloatArray = drawAndRead(101, 1, config, space, 50, 0) { drawRect(Brush.horizontalGradient(colors)) }

    /** Compose 그라데이션 셰이더를 만들어 본다 — 색 공간이 섞이면 플랫폼이 던지는 예외를 그대로 보인다 */
    fun tryShader(colors: List<Color>): String = try {
        LinearGradientShader(Offset.Zero, Offset(100f, 0f), colors)
        "만들어짐"
    } catch (e: IllegalArgumentException) {
        "IllegalArgumentException: ${e.message}"
    }

    /** 사진 비트맵 저장 형식 비교 한 줄 */
    class BitmapVariant(
        val label: String,
        val image: ImageBitmap?,
        val space: String,
        val levels: Int,
        val averageRun: Float,
        val endInP3: FloatArray?,
        val note: String
    )

    /**
     * P3 공간에서 그린 채도 높은 그라데이션(ARGB_8888 · Display P3)을 RGB_565 · HARDWARE · RGBA_F16 으로 복사해
     * 저장된 색 공간 · 가운데 줄의 빨강 단계 수 · 띠 폭 · 오른쪽 끝 색(P3 성분)을 비교한다.
     * HARDWARE 는 픽셀을 직접 못 읽어(getPixel 예외) ARGB_8888 로 다시 복사해 읽는다.
     */
    fun bitmapVariants(start: Color, end: Color, width: Int, height: Int): List<BitmapVariant> {
        val p3 = android.graphics.ColorSpace.get(android.graphics.ColorSpace.Named.DISPLAY_P3)
        val source = createBitmap(width, height, Bitmap.Config.ARGB_8888, true, p3)
        drawInto(source) { drawRect(Brush.horizontalGradient(listOf(start, end))) }

        val result = mutableListOf(analyze("ARGB_8888 (원본)", source, source, ""))
        val rgb565 = source.copy(Bitmap.Config.RGB_565, false)
        result += if (rgb565 != null) analyze("RGB_565", rgb565, rgb565, "") else failed("RGB_565")
        val hardware = source.copy(Bitmap.Config.HARDWARE, false)
        val readable = hardware?.copy(Bitmap.Config.ARGB_8888, false)
        result += if (hardware != null && readable != null) {
            analyze("HARDWARE", hardware, readable, "읽기는 ARGB_8888 로 다시 복사해서")
        } else {
            failed("HARDWARE")
        }
        val f16 = source.copy(Bitmap.Config.RGBA_F16, false)
        result += if (f16 != null) analyze("RGBA_F16", f16, f16, "") else failed("RGBA_F16")
        return result
    }

    private fun analyze(label: String, shown: Bitmap, readable: Bitmap, note: String): BitmapVariant {
        val y = readable.height / 2
        val reds = FloatArray(readable.width) { x -> readable.getColor(x, y).red() }
        val p3 = android.graphics.ColorSpace.get(android.graphics.ColorSpace.Named.DISPLAY_P3)
        val endColor = readable.getColor(readable.width - 2, y).convert(p3)
        return BitmapVariant(
            label = label,
            image = shown.asImageBitmap(),
            space = shown.colorSpace?.name ?: "없음",
            levels = WideGamutLab.distinctLevels(reds),
            averageRun = WideGamutLab.averageRun(reds),
            endInP3 = floatArrayOf(endColor.red(), endColor.green(), endColor.blue()),
            note = note
        )
    }

    private fun failed(label: String) = BitmapVariant(label, null, "-", 0, 0f, null, "copy() 가 null — 이 기기에서 만들 수 없음")

    /**
     * 창에 실제로 그려진 값 — PixelCopy 로 Display P3 비트맵에 읽어 가운데 4×4 평균을 P3 성분으로.
     * 창이 sRGB(기본 모드)면 넓은 색은 이미 잘린 뒤라 P3 로 읽어도 sRGB 끝 색의 P3 좌표가 나온다.
     */
    suspend fun readWindowP3(window: Window, rect: android.graphics.Rect): FloatArray? {
        if (rect.width() <= 0 || rect.height() <= 0) return null
        return suspendCancellableCoroutine { continuation ->
            val bitmap = createBitmap(
                rect.width(), rect.height(), Bitmap.Config.ARGB_8888, true,
                android.graphics.ColorSpace.get(android.graphics.ColorSpace.Named.DISPLAY_P3)
            )
            PixelCopy.request(
                window, rect, bitmap,
                { result ->
                    if (result != PixelCopy.SUCCESS) {
                        bitmap.recycle()
                        continuation.resume(null)
                        return@request
                    }
                    val sum = FloatArray(3)
                    var n = 0
                    val cx = bitmap.width / 2
                    val cy = bitmap.height / 2
                    for (dy in -2 until 2) for (dx in -2 until 2) {
                        val c = bitmap.getColor((cx + dx).coerceIn(0, bitmap.width - 1), (cy + dy).coerceIn(0, bitmap.height - 1))
                        sum[0] += c.red()
                        sum[1] += c.green()
                        sum[2] += c.blue()
                        n++
                    }
                    bitmap.recycle()
                    continuation.resume(floatArrayOf(sum[0] / n, sum[1] / n, sum[2] / n))
                },
                Handler(Looper.getMainLooper())
            )
        }
    }
}
