package com.example.composesample.presentation.example.component.ui.canvas

import android.annotation.SuppressLint
import android.os.Build
import android.os.Debug
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.view.FrameMetrics
import android.view.Window
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * 3D 궤도 로더(#192) ④ — 변형 하나를 2초 창 동안 재는 측정기(#182 RecordScopeMeter 와 같은 구조).
 * 창의 시작 · 끝은 메인 Handler 메시지로 정한다(코루틴을 깨우면 그 자체가 프레임을 부른다).
 * - FrameMetrics: 창 안에서 겨냥한 VSync 의 DRAW_DURATION(UI 스레드 기록) · COMMAND_ISSUE_DURATION(RenderThread 명령)
 * - 그리기 람다 시간: 스테이지의 Canvas 가 [OrbitDrawSamples] 에 넣는다
 * - 할당 · GC: Debug.getRuntimeStat("art.gc.bytes-allocated" · "art.gc.gc-count")의 창 전후 차(앱 전체 — 변형끼리의 차이를 본다)
 * 리스너는 다른 스레드에서 미리 잡은 배열에 넣는다(재는 코드가 할당하면 '프레임당 할당'에 섞인다).
 */
internal class OrbitBenchMeter(private val window: Window) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val thread = HandlerThread("orbit-bench-frames").apply { start() }
    private val reportHandler = Handler(thread.looper)
    private val lock = Any()
    private val recordNanos = LongArray(FRAME_CAPACITY)
    private val commandNanos = LongArray(FRAME_CAPACITY)
    private var frameCount = 0

    @Volatile
    private var startNanos = Long.MAX_VALUE

    @Volatile
    private var endNanos = Long.MAX_VALUE

    private var listening = false
    private var pending: List<Runnable> = emptyList()

    // debug 변형은 HotSwan 때문에 minSdk 26 이라 lintDebug 가 아래 가드를 ObsoleteSdkInt 로 센다 — release(minSdk 24)에는 필요한 가드
    @SuppressLint("ObsoleteSdkInt")
    private val listener = Window.OnFrameMetricsAvailableListener { _, metrics, _ ->
        val counted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            metrics.getMetric(FrameMetrics.INTENDED_VSYNC_TIMESTAMP) in startNanos until endNanos
        } else {
            // API 24 · 25 는 겨냥한 VSync 시각이 없어 리스너를 붙여 둔 동안 온 보고를 모두 센다
            true
        }
        if (counted) {
            synchronized(lock) {
                if (frameCount < FRAME_CAPACITY) {
                    recordNanos[frameCount] = metrics.getMetric(FrameMetrics.DRAW_DURATION)
                    commandNanos[frameCount] = metrics.getMetric(FrameMetrics.COMMAND_ISSUE_DURATION)
                }
                frameCount++
            }
        }
    }

    /** 안정 대기 → 창 → 늦은 보고 대기. 취소되면(카드가 화면에서 빠지면) 메시지 · 리스너를 그 자리에서 뗀다 */
    suspend fun measure(variant: OrbitVariant, load: OrbitBenchLoad, round: Int, samples: OrbitDrawSamples): OrbitBenchWindow =
        suspendCancellableCoroutine { cont ->
            var bytesAt = -1L
            var gcAt = -1L
            var bytes = -1L
            var gc = -1L
            var lambdaMicros: Double? = null
            var touched = false
            val finish = Runnable {
                stopListening()
                pending = emptyList()
                val (frames, record, command) = synchronized(lock) {
                    val n = frameCount.coerceAtMost(FRAME_CAPACITY)
                    Triple(frameCount, medianMillisOf(recordNanos, n), medianMillisOf(commandNanos, n))
                }
                cont.resume(
                    OrbitBenchWindow(
                        variant = variant,
                        load = load,
                        round = round,
                        frames = frames,
                        drawLambdaMicros = lambdaMicros,
                        recordMillis = record,
                        commandMillis = command,
                        allocatedBytes = bytes,
                        gcCount = gc,
                        touched = touched,
                    )
                )
            }
            val end = Runnable {
                endNanos = System.nanoTime()
                val bytesNow = runtimeStat("art.gc.bytes-allocated")
                val gcNow = runtimeStat("art.gc.gc-count")
                bytes = if (bytesAt >= 0 && bytesNow >= 0) bytesNow - bytesAt else -1L
                gc = if (gcAt >= 0 && gcNow >= 0) gcNow - gcAt else -1L
                lambdaMicros = samples.medianMicros()
                touched = samples.touched
                mainHandler.postDelayed(finish, ORBIT_LATE_REPORT_MILLIS)
            }
            val start = Runnable {
                synchronized(lock) { frameCount = 0 }
                samples.reset()
                endNanos = Long.MAX_VALUE
                bytesAt = runtimeStat("art.gc.bytes-allocated")
                gcAt = runtimeStat("art.gc.gc-count")
                startNanos = System.nanoTime()
                startListening()
                mainHandler.postDelayed(end, ORBIT_WINDOW_MILLIS)
            }
            pending = listOf(start, end, finish)
            mainHandler.postDelayed(start, ORBIT_SETTLE_MILLIS)
            cont.invokeOnCancellation {
                if (Looper.myLooper() == Looper.getMainLooper()) cancelPending() else mainHandler.post { cancelPending() }
            }
        }

    /** 카드가 사라질 때 — 남은 메시지 · 리스너 · 스레드를 모두 정리한다 */
    fun close() {
        cancelPending()
        thread.quitSafely()
    }

    private fun cancelPending() {
        pending.forEach { mainHandler.removeCallbacks(it) }
        pending = emptyList()
        stopListening()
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

    private companion object {
        const val FRAME_CAPACITY = 1024

        /** 값이 없거나 숫자가 아니면 -1 (기기 런타임이 그 통계를 안 주는 경우) */
        fun runtimeStat(name: String): Long = Debug.getRuntimeStat(name)?.toLongOrNull() ?: -1L

        fun medianMillisOf(values: LongArray, n: Int): Double? {
            if (n == 0) return null
            val sorted = values.copyOf(n).also { it.sort() }
            val mid = n / 2
            val median = if (n % 2 == 1) sorted[mid].toDouble() else (sorted[mid - 1] + sorted[mid]) / 2.0
            return median / 1_000_000.0
        }
    }
}
