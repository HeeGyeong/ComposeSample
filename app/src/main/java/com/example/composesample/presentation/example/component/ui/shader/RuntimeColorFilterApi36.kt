package com.example.composesample.presentation.example.component.ui.shader

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RuntimeColorFilter
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import android.os.SystemClock
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.core.graphics.createBitmap
import androidx.core.graphics.get

/**
 * RuntimeColorFilter(API 36) 를 직접 만지는 코드를 한곳에 둔다 — 호출부는 SDK_INT >= BAKLAVA 로 막는다.
 * 소프트웨어 Canvas(비트맵) 프로브와 파싱 시간 측정은 release 와 같은 조건으로 재려고 HotSwan 에서 뺀다(app/build.gradle).
 */
@RequiresApi(Build.VERSION_CODES.BAKLAVA)
internal object RuntimeColorFilterApi36 {
    const val UNIFORM = "uIntensity"

    /** 원문(Arda Kazancı) 의 그레이딩 셰이더 그대로 — 입력 · 출력은 프리멀티플라이드라 등급 색에 a 를 곱해 돌려준다 */
    const val GRADE_AGSL = """uniform float uIntensity;

half4 main(half4 inColor) {
    float lum = dot(inColor.rgb, half3(0.299, 0.587, 0.114));
    half3 shadow = half3(0.06, 0.04, 0.28);
    half3 mid = half3(0.95, 0.10, 0.62);
    half3 high = half3(0.12, 0.96, 0.98);
    half3 graded = lum < 0.5 ? mix(shadow, mid, lum * 2.0) : mix(mid, high, (lum - 0.5) * 2.0);
    return half4(mix(inColor.rgb, graded * inColor.a, uIntensity), inColor.a);
}"""

    /** a 를 곱하지 않은 판 — 반투명 픽셀이 rgb > a 인 '틀린 프리멀티플라이드' 색이 된다 */
    const val NAIVE_AGSL = """uniform float uIntensity;

half4 main(half4 inColor) {
    float lum = dot(inColor.rgb, half3(0.299, 0.587, 0.114));
    half3 shadow = half3(0.06, 0.04, 0.28);
    half3 mid = half3(0.95, 0.10, 0.62);
    half3 high = half3(0.12, 0.96, 0.98);
    half3 graded = lum < 0.5 ? mix(shadow, mid, lum * 2.0) : mix(mid, high, (lum - 0.5) * 2.0);
    return half4(mix(inColor.rgb, graded, uIntensity), inColor.a);
}"""

    /** 입력 rgb 를 불투명으로 그대로 내보낸다 — inColor 가 프리멀티플라이드인지 보는 프로브 */
    const val PASS_RGB_AGSL = """half4 main(half4 inColor) {
    return half4(inColor.rgb, 1.0);
}"""

    /** 파싱 시간 비교용 RuntimeShader — 같은 그레이딩을 하위 콘텐츠에 거는 셰이더 */
    private const val GRADE_SHADER_AGSL = """uniform shader contents;
uniform float uIntensity;

half4 main(float2 coord) {
    half4 inColor = contents.eval(coord);
    float lum = dot(inColor.rgb, half3(0.299, 0.587, 0.114));
    half3 shadow = half3(0.06, 0.04, 0.28);
    half3 mid = half3(0.95, 0.10, 0.62);
    half3 high = half3(0.12, 0.96, 0.98);
    half3 graded = lum < 0.5 ? mix(shadow, mid, lum * 2.0) : mix(mid, high, (lum - 0.5) * 2.0);
    return half4(mix(inColor.rgb, graded * inColor.a, uIntensity), inColor.a);
}"""

    /** 그리기 시험에 쓰는 회색 — 밝기 0.5 바로 위라 등급 색은 mid(분홍) 근처 */
    const val GRAY = 0xFF808080.toInt()

    private const val TAG = "RuntimeColorFilter"

    /** 이 프로세스에서 처음 만든 RuntimeColorFilter 의 생성 시간(나노초) — 처음 한 번만 기록 */
    @Volatile
    var firstCreateNanos: Long = -1L
        private set

    fun create(agsl: String, intensity: Float? = null): RuntimeColorFilter {
        val start = SystemClock.elapsedRealtimeNanos()
        val filter = RuntimeColorFilter(agsl)
        if (firstCreateNanos < 0) firstCreateNanos = SystemClock.elapsedRealtimeNanos() - start
        if (intensity != null) filter.setFloatUniform(UNIFORM, intensity)
        return filter
    }

    /** 카드 ① 의 원본 그림 — 위는 색상 띠(빨강 → 보라), 아래는 회색 사다리(검정 → 흰색) */
    fun testPattern(width: Int, height: Int): Bitmap {
        val bitmap = createBitmap(width, height)
        val canvas = Canvas(bitmap)
        val paint = Paint()
        val half = height / 2f
        paint.shader = LinearGradient(
            0f, 0f, width.toFloat(), 0f,
            intArrayOf(0xFFE53935.toInt(), 0xFFFDD835.toInt(), 0xFF43A047.toInt(), 0xFF1E88E5.toInt(), 0xFF8E24AA.toInt()),
            null, Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, width.toFloat(), half, paint)
        val steps = 8
        paint.shader = null
        for (i in 0 until steps) {
            val v = (255 * i / (steps - 1))
            paint.color = (0xFF shl 24) or (v shl 16) or (v shl 8) or v
            canvas.drawRect(width * i / steps.toFloat(), half, width * (i + 1) / steps.toFloat(), height.toFloat(), paint)
        }
        return bitmap
    }

    /** CPU 로 같은 식을 건 그림(기대값) — 픽셀마다 ColorGradeMath */
    fun cpuMirror(src: Bitmap, intensity: Float): Bitmap {
        val w = src.width
        val h = src.height
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)
        for (i in pixels.indices) pixels[i] = ColorGradeMath.applyToOpaque(pixels[i], intensity)
        return createBitmap(w, h).apply { setPixels(pixels, 0, w, 0, 0, w, h) }
    }

    class MirrorCheck(val pixels: Int, val maxDistance: Int)

    /** 소프트웨어 Canvas 에 같은 필터로 그린 그림과 CPU 식의 가장 큰 채널 차이 */
    fun softwareVsMirror(src: Bitmap, intensity: Float): MirrorCheck {
        val w = src.width
        val h = src.height
        val drawn = createBitmap(w, h)
        Canvas(drawn).drawBitmap(src, 0f, 0f, Paint().apply { colorFilter = create(GRADE_AGSL, intensity) })
        val start = SystemClock.elapsedRealtimeNanos()
        val mirror = cpuMirror(src, intensity)
        val mirrorMicros = (SystemClock.elapsedRealtimeNanos() - start) / 1000
        val a = IntArray(w * h)
        val b = IntArray(w * h)
        drawn.getPixels(a, 0, w, 0, 0, w, h)
        mirror.getPixels(b, 0, w, 0, 0, w, h)
        var max = 0
        for (i in a.indices) max = maxOf(max, PixelMath.distance(a[i], b[i]))
        drawn.recycle()
        mirror.recycle()
        log("mirror pixels=${a.size} max=$max cpuMirror=${mirrorMicros}us")
        return MirrorCheck(a.size, max)
    }

    // ==================== 소프트웨어 Canvas 프로브 ====================

    /** 4×4 투명 비트맵에 paint 로 칠하고 가운데 픽셀을 읽는다(Skia CPU 경로) */
    private fun drawOnce(paint: Paint): Int {
        val bitmap = createBitmap(4, 4)
        Canvas(bitmap).drawRect(0f, 0f, 4f, 4f, paint)
        return bitmap[2, 2].also { bitmap.recycle() }
    }

    class PremultipliedRow(val alpha8: Int, val observed: Int)

    /** 흰색(알파 255 · 128 · 64)을 '입력 rgb 를 불투명으로' 필터로 칠해 읽은 색 */
    fun premultipliedProbe(): List<PremultipliedRow> {
        val filter = create(PASS_RGB_AGSL)
        return listOf(255, 128, 64).map { alpha ->
            val paint = Paint().apply {
                color = (alpha shl 24) or 0xFFFFFF
                colorFilter = filter
            }
            PremultipliedRow(alpha, drawOnce(paint))
        }.also { rows -> log("premul " + rows.joinToString(" ") { "a${it.alpha8}=${PixelMath.rgbText(it.observed)}" }) }
    }

    /** [intensity] = 그 단계에서 필터에 들어 있는 유니폼 값(기대 색의 기준), null 이면 판정하지 않는 첫 단계 */
    class ReassignStep(val label: String, val code: String, val observed: Int, val intensity: Float?)

    /**
     * 원문의 Skia 함정 — 같은 RuntimeColorFilter 를 같은 Paint 에 둔 채 유니폼만 바꾸면 어떻게 그려지나.
     * 플랫폼(android-16.0.0_r1): Paint.setColorFilter 는 같은 객체면 캐시를 그대로 두고, 네이티브 nSetColorFilter 는
     * 그 순간의 SkColorFilter 사본을 SkPaint 에 굳힌다. setFloatUniform 은 필터 쪽 사본만 버린다.
     */
    fun reassignProbe(): List<ReassignStep> {
        val filter = create(GRADE_AGSL, intensity = 0f)
        val paint = Paint().apply {
            color = GRAY
            colorFilter = filter
        }
        val steps = mutableListOf<ReassignStep>()
        steps += ReassignStep("① 0 으로 붙여 칠하기", "setFloatUniform(0) → paint.colorFilter = f", drawOnce(paint), null)
        filter.setFloatUniform(UNIFORM, 1f)
        steps += ReassignStep("② 값만 1 로", "f.setFloatUniform(1)", drawOnce(paint), 1f)
        paint.colorFilter = filter
        steps += ReassignStep("③ 같은 객체를 다시 넣기", "paint.colorFilter = f", drawOnce(paint), 1f)
        paint.colorFilter = null
        paint.colorFilter = filter
        steps += ReassignStep("④ null 뒤 다시 넣기(원문 처방)", "paint.colorFilter = null; = f", drawOnce(paint), 1f)
        val fresh = Paint().apply {
            color = GRAY
            colorFilter = filter
        }
        steps += ReassignStep("⑤ 새 Paint 에 넣기", "Paint().colorFilter = f", drawOnce(fresh), 1f)
        filter.setFloatUniform(UNIFORM, 0f)
        steps += ReassignStep("⑥ 값을 다시 0 으로 — ④ 의 Paint 그대로", "f.setFloatUniform(0)", drawOnce(paint), 0f)
        log("reassign " + steps.joinToString(" ") { "${it.label.take(1)}=${PixelMath.rgbText(it.observed)}" })
        return steps
    }

    // ==================== 파싱 시간 ====================

    class ParseBench(
        val rounds: Int,
        val firstCreate: Long,
        val sameSource: Long,
        val uniqueSource: Long,
        val uniformOnly: Long,
        val runtimeShader: Long
    )

    /**
     * 메인 스레드에서 번갈아 잰다(같은 차례 편향을 막으려고 한 바퀴에 네 가지를 한 번씩).
     * 같은 문자열 · 매번 다른 문자열(끝에 주석 — 문자열 기준 캐시가 있다면 비껴가게) · 만들어 둔 필터의 유니폼만 · RuntimeShader.
     */
    fun parseBench(rounds: Int = 30): ParseBench {
        // 데우기 — 첫 호출 비용(클래스 로딩 · Skia 런타임 효과 초기화)을 결과에서 뺀다
        repeat(3) { create(GRADE_AGSL + "\n// warm $it") }
        val cached = create(GRADE_AGSL, intensity = 0f)
        val same = LongArray(rounds)
        val unique = LongArray(rounds)
        val uniform = LongArray(rounds)
        val shader = LongArray(rounds)
        val nonce = SystemClock.elapsedRealtimeNanos()
        for (i in 0 until rounds) {
            var t = SystemClock.elapsedRealtimeNanos()
            RuntimeColorFilter(GRADE_AGSL)
            same[i] = SystemClock.elapsedRealtimeNanos() - t

            val src = GRADE_AGSL + "\n// $nonce-$i"
            t = SystemClock.elapsedRealtimeNanos()
            RuntimeColorFilter(src)
            unique[i] = SystemClock.elapsedRealtimeNanos() - t

            t = SystemClock.elapsedRealtimeNanos()
            cached.setFloatUniform(UNIFORM, i / rounds.toFloat())
            uniform[i] = SystemClock.elapsedRealtimeNanos() - t

            t = SystemClock.elapsedRealtimeNanos()
            RuntimeShader(GRADE_SHADER_AGSL)
            shader[i] = SystemClock.elapsedRealtimeNanos() - t
        }
        return ParseBench(
            rounds = rounds,
            firstCreate = firstCreateNanos,
            sameSource = TimingStats.median(same),
            uniqueSource = TimingStats.median(unique),
            uniformOnly = TimingStats.median(uniform),
            runtimeShader = TimingStats.median(shader)
        ).also {
            log(
                "parse rounds=${it.rounds} first=${it.firstCreate} same=${it.sameSource} unique=${it.uniqueSource} " +
                    "uniform=${it.uniformOnly} shader=${it.runtimeShader}"
            )
        }
    }

    fun log(message: String) {
        Log.i(TAG, message)
    }
}
