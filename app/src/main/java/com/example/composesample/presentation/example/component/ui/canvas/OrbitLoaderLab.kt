package com.example.composesample.presentation.example.component.ui.canvas

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Matrix
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

/**
 * 3D 궤도 로더(#192) — ComposeLoadersExampleUI 의 3D 칸들이 쓴다.
 * 원문: sinasamaki 'Orbit Loader'(코드 전문 공개). 점 32개를 원 궤도에 놓고 Matrix.rotateX(tilt) 로 기울인 뒤
 * z 로 원근을 직접 나누고, z 순으로 정렬해 뒤에서부터 그린다(화가 알고리즘).
 * 이 파일은 Android 클래스 없이 단위 테스트(OrbitLoaderLabTest)로 검증한다 — 그리기는 OrbitLoaderDrawing.kt.
 *
 * 근거(ui-graphics-android 1.13.0 sources):
 * - Matrix 는 this[row, column] = values[row * 4 + column] 이고 점은 행 벡터다(p' = p · M) — 원문 map3 의 v[0] · v[4] · v[8] · v[12] 가 x 열
 * - Matrix.map(point: Offset) 은 행 0 · 1 · 3 만 읽는다 — 입력 z 를 0 으로 두고, z 가 나오는 열 2 는 계산하지 않는다(w 나눗셈만 한다)
 * - rotateX(degrees) 는 단위 행렬을 this[1,1] = cos · this[1,2] = sin · this[2,1] = −sin · this[2,2] = cos 로 만든다
 *   → 원 위의 점 (x, y, 0) 은 (x, y·cos t, y·sin t) 로 간다. 화면 아래쪽(y > 0)이 z > 0, 곧 가까운 쪽
 */

/** 원문 OrbitLoader 의 매개변수 — 기본값은 원문 그대로 */
internal data class OrbitSpec(
    val dotCount: Int = 32,
    /** 기울기(도) — rotateX 에 그대로 넘긴다 */
    val tilt: Float = 80f,
    val durationMillis: Int = 8000,
    /** 한 바퀴(진행률 0→1) 동안 점들이 몇 칸 돌아가는지 */
    val orbitSteps: Int = 12,
    /** 한 바퀴 동안 물결이 몇 번 지나가는지 */
    val waveCycles: Int = 4,
    /** 궤도 한 바퀴에 물결 마루가 몇 개인지 */
    val waveCount: Int = 2,
)

/** 원문의 3차원 점 — map3 결과와 원근을 나눈 화면 좌표(z 는 나누기 전 값 그대로)를 담는다 */
internal data class Point3(val x: Float, val y: Float, val z: Float)

/** 원문 map3 — Matrix.map(Offset) 이 버리는 z 열까지 values 로 직접 곱한다 */
internal fun Matrix.map3(x: Float, y: Float, z: Float): Point3 {
    val v = values
    return Point3(
        x = v[0] * x + v[4] * y + v[8] * z + v[12],
        y = v[1] * x + v[5] * y + v[9] * z + v[13],
        z = v[2] * x + v[6] * y + v[10] * z + v[14],
    )
}

/** 원문처럼 기울기만 넣은 행렬 */
internal fun orbitMatrix(tilt: Float): Matrix = Matrix().apply { rotateX(tilt) }

/**
 * 원문 Canvas 람다의 점 계산을 식 그대로 옮긴 것 — 프레임마다 List(32) · Point3 64개(map3 + copy) · sortedBy 의 복사본을 새로 만든다.
 * 같은 점을 배열로 계산하는 [OrbitFrame.update] 와 비트 단위로 같은지 단위 테스트가 확인한다. 그리기는 drawOrbitOriginal.
 */
internal fun originalPoints(progress: Float, spec: OrbitSpec, matrix: Matrix, minDimension: Float): List<Point3> {
    val dotCount = spec.dotCount
    val radius = minDimension * .4f
    val camera = radius * 2.5f
    val orbit = progress * spec.orbitSteps * 2f * PI.toFloat() / dotCount
    val wave = progress * spec.waveCycles * 2f * PI.toFloat()

    return List(dotCount) { index ->
        val angle = orbit + index * 2f * PI.toFloat() / dotCount
        val point = matrix.map3(
            x = cos(angle) * radius,
            y = sin(angle) * radius,
            z = 0f,
        )
        val bob = sin(wave + angle * spec.waveCount) * radius * .2f
        val perspective = camera / (camera - point.z)
        point.copy(
            x = point.x * perspective,
            y = (point.y + bob) * perspective,
        )
    }
        .sortedBy { it.z }
}

/** 원문의 점 크기 — 가장 가까운 점(z = depth)이 dotRadius, 멀수록 비율의 제곱으로 작아진다 */
internal fun orbitDotSize(dotRadius: Float, camera: Float, depth: Float, z: Float): Float {
    val scale = (camera - depth) / (camera - z)
    return dotRadius * scale * scale
}

/**
 * 원문의 가까움(0 = 가장 먼 점, 1 = 가장 가까운 점). depth 가 0(기울기 0)이면 0/0 = NaN 이고 coerceIn 은 NaN 을 그대로 둔다
 * → 그림자 색의 알파가 NaN 이 되고, sRGB Color 는 NaN 알파를 0 으로 만든다(크래시 없이 그림자 겹만 사라짐 — 단위 테스트로 고정).
 */
internal fun orbitNearness(z: Float, depth: Float): Float = ((z + depth) / (2f * depth)).coerceIn(0f, 1f)

/** 그리는 순서를 정하는 방법 */
internal enum class OrbitSort(val label: String, val code: String) {
    DEPTH("z 순(원문)", ".sortedBy { it.z }"),
    SCREEN_Y("화면 y 순", ".sortedBy { it.y }  // 아래쪽이 가깝다는 짐작"),
    NONE("정렬 안 함", "// 인덱스 순서 그대로")
}

/**
 * 원문과 같은 식을 미리 잡은 배열에 계산한다 — 프레임마다 새 객체를 만들지 않는다.
 * order 는 그리는 순서(앞에서부터 그린다 = 먼저 그린 점이 뒤로 간다). 정렬은 안정 삽입 정렬이고 비교는 Float.compareTo
 * (sortedBy 가 쓰는 compareValues 와 같은 전순서 — −0 < +0 · NaN 이 가장 큼)라 원문의 순서와 같다.
 */
internal class OrbitFrame(val capacity: Int = 32) {
    val x = FloatArray(capacity)
    val y = FloatArray(capacity)
    val z = FloatArray(capacity)
    val size = FloatArray(capacity)
    val nearness = FloatArray(capacity)
    val order = IntArray(capacity)

    var count = 0
        private set
    var radius = 0f
        private set
    var dotRadius = 0f
        private set
    var depth = 0f
        private set
    var camera = 0f
        private set

    /** [bob] — 원문에 없는 스위치(끄면 물결 높이 0). 켠 상태가 원문 */
    fun update(progress: Float, spec: OrbitSpec, matrix: Matrix, minDimension: Float, sort: OrbitSort, bob: Boolean = true) {
        val dotCount = spec.dotCount.coerceAtMost(capacity)
        radius = minDimension * .4f
        dotRadius = minDimension * .05f
        depth = radius * sin(spec.tilt * PI.toFloat() / 180f)
        camera = radius * 2.5f
        val orbit = progress * spec.orbitSteps * 2f * PI.toFloat() / dotCount
        val wave = progress * spec.waveCycles * 2f * PI.toFloat()
        val v = matrix.values
        for (index in 0 until dotCount) {
            val angle = orbit + index * 2f * PI.toFloat() / dotCount
            val px = cos(angle) * radius
            val py = sin(angle) * radius
            val pz = 0f
            // map3 와 같은 식 — 결과를 객체 대신 지역 변수로
            val mx = v[0] * px + v[4] * py + v[8] * pz + v[12]
            val my = v[1] * px + v[5] * py + v[9] * pz + v[13]
            val mz = v[2] * px + v[6] * py + v[10] * pz + v[14]
            val lift = if (bob) sin(wave + angle * spec.waveCount) * radius * .2f else 0f
            val perspective = camera / (camera - mz)
            x[index] = mx * perspective
            y[index] = (my + lift) * perspective
            z[index] = mz
            size[index] = orbitDotSize(dotRadius, camera, depth, mz)
            nearness[index] = orbitNearness(mz, depth)
            order[index] = index
        }
        count = dotCount
        when (sort) {
            OrbitSort.DEPTH -> sortOrderBy(z)
            OrbitSort.SCREEN_Y -> sortOrderBy(y)
            OrbitSort.NONE -> Unit
        }
    }

    /** 안정 삽입 정렬 — 같은 값이면 앞 인덱스가 앞에 남는다(sortedBy 와 같음) */
    private fun sortOrderBy(keys: FloatArray) {
        for (i in 1 until count) {
            val moving = order[i]
            val key = keys[moving]
            var j = i - 1
            while (j >= 0 && keys[order[j]].compareTo(key) > 0) {
                order[j + 1] = order[j]
                j--
            }
            order[j + 1] = moving
        }
    }

    /** 화면 좌표(중심 기준) — 점 i 의 원 중심 */
    fun centerOf(i: Int, canvasCenter: Offset): Offset = Offset(canvasCenter.x + x[i], canvasCenter.y + y[i])
}

/**
 * 그리는 순서가 틀린 겹친 쌍 — 화면에서 원이 겹치는데(중심 거리 < 반지름 합) 나중에 그린 점이 더 멀다(z 가 작다).
 * z 순 정렬이면 정의상 0 이다. 픽셀 검사([OrbitPixelMath])가 같은 것을 그린 결과로 확인한다(제3의 점이 덮으면 픽셀로는 안 보일 수 있다).
 */
internal fun wrongOrderPairs(frame: OrbitFrame): Int {
    var wrong = 0
    for (a in 0 until frame.count) {
        val earlier = frame.order[a]
        for (b in a + 1 until frame.count) {
            val later = frame.order[b]
            if (frame.z[later].compareTo(frame.z[earlier]) >= 0) continue
            val dx = frame.x[later] - frame.x[earlier]
            val dy = frame.y[later] - frame.y[earlier]
            val reach = frame.size[later] + frame.size[earlier]
            if (dx * dx + dy * dy < reach * reach) wrong++
        }
    }
    return wrong
}

/** ① map(Offset) 과 map3 를 나란히 — 점 하나 */
internal data class MapReadout(
    val index: Int,
    val mapX: Float,
    val mapY: Float,
    val map3X: Float,
    val map3Y: Float,
    val map3Z: Float,
    /** z = y · sin(tilt) — 회전이 rotateX 하나뿐일 때만 성립 */
    val zFromY: Float,
)

/** 기울기 하나만 넣은 행렬로 원 위의 점(반지름 1)을 두 함수에 넣는다 */
internal fun mapReadout(matrix: Matrix, index: Int, progress: Float, spec: OrbitSpec): MapReadout {
    val orbit = progress * spec.orbitSteps * 2f * PI.toFloat() / spec.dotCount
    val angle = orbit + index * 2f * PI.toFloat() / spec.dotCount
    val x = cos(angle)
    val y = sin(angle)
    val mapped = matrix.map(Offset(x, y))
    val full = matrix.map3(x, y, 0f)
    return MapReadout(
        index = index,
        mapX = mapped.x,
        mapY = mapped.y,
        map3X = full.x,
        map3Y = full.y,
        map3Z = full.z,
        zFromY = y * sin(spec.tilt * PI.toFloat() / 180f),
    )
}

// ==================== ② 픽셀 검사 ====================

/** 픽셀 검사 한 정렬 방식의 결과 — 여러 프레임 합 */
internal data class PixelScanResult(
    val sort: OrbitSort,
    val frames: Int,
    /** 틀린 픽셀이 하나라도 나온 프레임 수 */
    val framesWithWrong: Int,
    /** 더 가까운 점이 확실히 덮는 자리에 더 먼 점의 색이 그려진 픽셀 */
    val wrongPixels: Long,
    /** 두 점 이상이 확실히 덮는 픽셀(겹친 자리) */
    val overlapPixels: Long,
    /** 분석상 순서가 틀린 겹친 쌍의 합([wrongOrderPairs]) */
    val wrongPairs: Long,
) {
    fun probeLine(tilt: Float, bob: Boolean): String =
        "pixel sort=${sort.name} tilt=$tilt bob=$bob frames=$frames framesWithWrong=$framesWithWrong " +
            "wrongPx=$wrongPixels overlapPx=$overlapPixels wrongPairs=$wrongPairs"
}

/**
 * 오프스크린에 점마다 다른 단색(안티에일리어싱 없이)으로 그린 결과를 읽어, 가까운 점 자리에 먼 점이 그려졌는지 센다.
 * - 기대: 픽셀 중심이 원 안으로 [margin] 이상 들어간 점들 중 z 가 가장 큰 점(z 버퍼). 경계 픽셀은 판정하지 않는다
 * - 실제: 그 픽셀의 색으로 찾은 점. 기대 z 보다 실제 점의 z 가 작으면 틀린 픽셀
 * 프레임마다 도는 픽셀 반복문이라 HotSwan(debug) 재작성 아래 수백 배 느려진다 → app/build.gradle 에서 이 object 만 뺀다.
 */
internal object OrbitPixelMath {
    private const val NO_DOT = -1

    /** 점 번호 → 불투명 색(ARGB). 검정(배경)과 겹치지 않게 1 부터, 채널마다 다른 걸음으로 */
    fun idColor(index: Int): Int {
        val n = index + 1
        val r = (n * 7) and 0xFF
        val g = (n * 37 + 11) and 0xFF
        val b = (n * 101 + 53) and 0xFF
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }

    /** 색 → 점 번호(없으면 -1) */
    fun decode(argb: Int, dotCount: Int): Int {
        for (i in 0 until dotCount) if (idColor(i) == argb) return i
        return NO_DOT
    }

    /**
     * [pixels] 는 [width]×[height] ARGB(행 우선), 그린 원의 중심은 캔버스 중심 + (x, y).
     * [zBuffer] · [covers] 는 호출자가 같은 크기로 미리 잡아 둔 작업 공간(프레임마다 다시 쓴다).
     */
    fun scan(
        frame: OrbitFrame,
        pixels: IntArray,
        width: Int,
        height: Int,
        zBuffer: FloatArray,
        covers: IntArray,
        margin: Float = 1f,
    ): FrameScan {
        zBuffer.fill(Float.NEGATIVE_INFINITY, 0, width * height)
        covers.fill(0, 0, width * height)
        val cx = width / 2f
        val cy = height / 2f
        for (i in 0 until frame.count) {
            val inner = frame.size[i] - margin
            if (inner <= 0f) continue
            val ox = cx + frame.x[i]
            val oy = cy + frame.y[i]
            val left = floor(ox - inner).toInt().coerceIn(0, width - 1)
            val right = ceil(ox + inner).toInt().coerceIn(0, width - 1)
            val top = floor(oy - inner).toInt().coerceIn(0, height - 1)
            val bottom = ceil(oy + inner).toInt().coerceIn(0, height - 1)
            val inner2 = inner * inner
            for (py in top..bottom) {
                val dy = py + .5f - oy
                for (px in left..right) {
                    val dx = px + .5f - ox
                    if (dx * dx + dy * dy > inner2) continue
                    val at = py * width + px
                    covers[at]++
                    if (frame.z[i] > zBuffer[at]) zBuffer[at] = frame.z[i]
                }
            }
        }
        var wrong = 0
        var overlap = 0
        for (at in 0 until width * height) {
            if (covers[at] == 0) continue
            if (covers[at] >= 2) overlap++
            val drawn = decode(pixels[at], frame.count)
            if (drawn == NO_DOT) continue
            if (frame.z[drawn] < zBuffer[at]) wrong++
        }
        return FrameScan(wrongPixels = wrong, overlapPixels = overlap)
    }

    data class FrameScan(val wrongPixels: Int, val overlapPixels: Int)
}

// ==================== ④ 프레임마다 새로 만드는 것 — 측정 ====================

/** 같은 그림을 그리는 세 가지 */
internal enum class OrbitVariant(val label: String, val detail: String) {
    ORIGINAL("원문 그대로", "List · Point3 64 · sortedBy 복사 · Brush 64"),
    ARRAYS("배열 + 제자리 정렬", "점 계산은 객체 0 · Brush 64 는 그대로"),
    CACHED_BRUSH("배열 + 브러시 재사용", "고정 좌표 브러시 + 캔버스 변환 · 그림자 64단계")
}

/** 스테이지에 놓는 로더 수 */
internal enum class OrbitBenchLoad(val loaders: Int, val label: String) {
    ONE(1, "로더 1개"),
    TWELVE(12, "로더 12개")
}

/**
 * 그리기 람다 시간 표본 — 미리 잡은 배열에 넣는다(재는 코드가 할당하면 그 자체가 '프레임당 할당'에 섞인다).
 * 메인 스레드(그리기)에서만 쓰고, 창이 끝난 뒤 같은 스레드에서 읽는다.
 */
internal class OrbitDrawSamples(capacity: Int = 8192) {
    private val nanos = LongArray(capacity)
    var count = 0
        private set
    var touched = false

    fun record(elapsedNanos: Long) {
        if (count < nanos.size) nanos[count] = elapsedNanos
        count++
    }

    fun reset() {
        count = 0
        touched = false
    }

    /** 중앙값(마이크로초). 표본이 없으면 null */
    fun medianMicros(): Double? {
        val n = count.coerceAtMost(nanos.size)
        if (n == 0) return null
        val sorted = nanos.copyOf(n).also { it.sort() }
        val mid = n / 2
        val median = if (n % 2 == 1) sorted[mid].toDouble() else (sorted[mid - 1] + sorted[mid]) / 2.0
        return median / 1_000.0
    }
}

/** 2초 창 하나 */
internal data class OrbitBenchWindow(
    val variant: OrbitVariant,
    val load: OrbitBenchLoad,
    val round: Int,
    /** FrameMetrics 로 센 프레임 수(창 안에서 겨냥한 VSync) */
    val frames: Int,
    /** 로더 하나의 그리기 람다 중앙값(µs) */
    val drawLambdaMicros: Double?,
    /** UI 스레드가 표시 목록을 기록한 시간(DRAW_DURATION) 중앙값(ms) */
    val recordMillis: Double?,
    /** RenderThread 가 GPU 명령을 낸 시간(COMMAND_ISSUE_DURATION) 중앙값(ms) */
    val commandMillis: Double?,
    /** 창 동안 앱 전체가 할당한 바이트(art.gc.bytes-allocated 차) — 모르면 -1 */
    val allocatedBytes: Long,
    /** 창 동안의 GC 횟수(art.gc.gc-count 차) — 모르면 -1 */
    val gcCount: Long,
    val touched: Boolean,
) {
    /** 프레임당 할당(KB) — 셀 수 없으면 null */
    val allocatedKbPerFrame: Double?
        get() = if (allocatedBytes < 0 || frames == 0) null else allocatedBytes / 1024.0 / frames

    fun probeLine(): String =
        "bench variant=${variant.name} loaders=${load.loaders} round=$round frames=$frames " +
            "lambdaUs=${drawLambdaMicros?.let { "%.1f".format(java.util.Locale.ROOT, it) } ?: "-"} " +
            "recordMs=${recordMillis?.let { "%.3f".format(java.util.Locale.ROOT, it) } ?: "-"} " +
            "commandMs=${commandMillis?.let { "%.3f".format(java.util.Locale.ROOT, it) } ?: "-"} " +
            "allocBytes=$allocatedBytes gc=$gcCount touched=$touched"
}

/** 같은 변형의 여러 창(라운드)을 중앙값으로 — 건드린 창은 뺀다 */
internal data class OrbitBenchRow(
    val variant: OrbitVariant,
    val windows: Int,
    val drawLambdaMicros: Double?,
    val recordMillis: Double?,
    val commandMillis: Double?,
    val allocatedKbPerFrame: Double?,
    val gcPerWindow: Double?,
)

internal fun summarizeBench(windows: List<OrbitBenchWindow>): List<OrbitBenchRow> =
    OrbitVariant.entries.mapNotNull { variant ->
        val mine = windows.filter { it.variant == variant && !it.touched }
        if (mine.isEmpty()) return@mapNotNull null
        OrbitBenchRow(
            variant = variant,
            windows = mine.size,
            drawLambdaMicros = medianOf(mine.mapNotNull { it.drawLambdaMicros }),
            recordMillis = medianOf(mine.mapNotNull { it.recordMillis }),
            commandMillis = medianOf(mine.mapNotNull { it.commandMillis }),
            allocatedKbPerFrame = medianOf(mine.mapNotNull { it.allocatedKbPerFrame }),
            gcPerWindow = medianOf(mine.filter { it.gcCount >= 0 }.map { it.gcCount.toDouble() }),
        )
    }

/** 중앙값 — 비었으면 null */
internal fun medianOf(values: List<Double>): Double? {
    if (values.isEmpty()) return null
    val sorted = values.sorted()
    val mid = sorted.size / 2
    return if (sorted.size % 2 == 1) sorted[mid] else (sorted[mid - 1] + sorted[mid]) / 2.0
}

/** 변형을 바꾼 뒤 안정 대기 · 창 · 늦은 FrameMetrics 보고 대기 · 라운드 수 */
internal const val ORBIT_SETTLE_MILLIS = 800L
internal const val ORBIT_WINDOW_MILLIS = 2_000L
internal const val ORBIT_LATE_REPORT_MILLIS = 300L
internal const val ORBIT_BENCH_ROUNDS = 3
