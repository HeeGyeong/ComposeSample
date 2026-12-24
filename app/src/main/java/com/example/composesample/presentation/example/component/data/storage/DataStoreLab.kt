package com.example.composesample.presentation.example.component.data.storage

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataStore
import androidx.datastore.core.Serializer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.io.InputStream
import java.io.OutputStream
import java.util.concurrent.atomic.AtomicInteger

/**
 * DataStore 예제의 순수 부분 — 타입 DataStore 가 쓸 값·직렬화기와 결과 표현. 화면·ViewModel·단위 테스트가 함께 쓴다.
 *
 * 타입 DataStore 는 Serializer 가 파일 형식을 정한다. 이 예제는 의존성을 늘리지 않으려고 손으로 쓴 텍스트 형식을 쓰고,
 * 읽을 수 없는 내용이면 CorruptionException 을 던져 DataStore 의 손상 처리기(ReThrow / ReplaceFile)로 넘긴다.
 * 7번 카드의 원격 프로세스도 같은 직렬화기로 같은 파일을 읽고 쓴다.
 */

/** 타입 DataStore 에 저장할 값 */
data class DemoSettings(val count: Int = 0, val label: String = "기본값")

/** "v1" 헤더 + key=value 줄 — 첫 줄이 다르거나 count 가 숫자가 아니면 손상으로 본다 */
fun formatSettings(settings: DemoSettings): String =
    "v1\ncount=${settings.count}\nlabel=${settings.label.replace('\n', ' ')}"

fun parseSettings(text: String): DemoSettings? {
    val lines = text.lines()
    if (lines.firstOrNull() != "v1") return null
    val values = lines.drop(1).mapNotNull { line -> line.split('=', limit = 2).takeIf { it.size == 2 }?.let { it[0] to it[1] } }.toMap()
    val count = values["count"]?.toIntOrNull() ?: return null
    return DemoSettings(count, values["label"].orEmpty())
}

object DemoSettingsSerializer : Serializer<DemoSettings> {
    override val defaultValue: DemoSettings = DemoSettings()

    override suspend fun readFrom(input: InputStream): DemoSettings {
        val text = input.readBytes().toString(Charsets.UTF_8)
        return parseSettings(text) ?: throw CorruptionException("읽을 수 없는 형식: \"${escapeControl(text.take(16))}\"")
    }

    override suspend fun writeTo(t: DemoSettings, output: OutputStream) {
        output.write(formatSettings(t).toByteArray(Charsets.UTF_8))
    }
}

/** 같은 값을 여러 코루틴이 동시에 1씩 올렸을 때 — 기대값과 실제값의 차이가 잃어버린 갱신 */
data class RaceResult(val name: String, val expected: Int, val actual: Int, val millis: Long) {
    val lost: Int get() = expected - actual
}

/** 쓰기 비용 측정 한 줄 */
data class CostResult(val name: String, val writes: Int, val diskWrites: String, val millis: Long)

/** 7번 카드 — 두 프로세스가 같은 방식으로 같은 파일을 연다 */
enum class BoundaryMode(val label: String) {
    PREFS("SharedPreferences · commit"),
    SINGLE("DataStore · FileStorage 기본(단일 프로세스용)"),
    MULTI("MultiProcessDataStoreFactory")
}

/**
 * 한 프로세스가 보고하는 자기 몫 — lastSeen 은 그 프로세스가 마지막에 읽은 값(읽지 못했으면 null).
 * failed 는 실패한 쓰기·읽기 수 — 실패해도 멈추지 않고 다음 +1 을 한다.
 */
data class BoundarySide(val process: String, val lastSeen: Int?, val millis: Long, val failed: Int = 0, val firstError: String? = null)

/**
 * 방식 하나의 결과.
 * race: 두 프로세스가 perProcess 번씩 +1 한 뒤 파일 값(onDisk) / observed: 원격이 몇 번 더 쓰는 동안 기본 프로세스가 받은 값 /
 * reread·diskAfter: 그 뒤 기본 프로세스가 다시 읽은 값과 파일 값
 */
data class BoundaryResult(
    val mode: BoundaryMode,
    val perProcess: Int,
    val main: BoundarySide,
    val remote: BoundarySide,
    val onDisk: Int?,
    val observed: List<Int>,
    val reread: Int?,
    val diskAfter: Int?,
    val observeError: String? = null
) {
    val expected: Int get() = perProcess * 2
    val lost: Int? get() = onDisk?.let { expected - it }
}

/** 메시지 속 절대 경로를 파일 이름만 남긴다 — "/data/data/…/datastore_demo/a.tmp -> /data/…/a" → "a.tmp -> a" */
fun shortenPaths(text: String): String = text.replace(Regex("""/\S*/"""), "")

/** SharedPreferences XML 의 int 하나 — `<int name="count" value="3" />` */
fun readPrefsInt(xml: String, key: String): Int? =
    Regex("""<int name="${Regex.escape(key)}" value="(-?\d+)" />""").find(xml)?.groupValues?.get(1)?.toIntOrNull()

/** 8번 카드 — 밀린 apply 를 메인 스레드가 치른 시간 한 줄. sinceQueuedMillis 는 마지막 apply 부터 잰 시점까지(쌓지 않았으면 null) */
data class WaitResult(val trigger: String, val pendingFiles: Int, val blockedMillis: Long, val sinceQueuedMillis: Long? = null)

/** 제어 문자를 \xNN 으로 — 깨진 파일 내용(NUL 등)을 그대로 Text 에 넣으면 접근성 트리 XML 덤프가 깨진다(실측) */
fun escapeControl(text: String): String = buildString {
    text.forEach { c ->
        when {
            c == '\n' -> append(" · ")
            c.code < 0x20 || c.code == 0x7F -> append("\\x%02X".format(c.code))
            else -> append(c)
        }
    }
}

/** 예외를 원인 사슬까지 한 줄로 — FileStorage 는 직렬화기의 CorruptionException 을 파일 경로가 든 CorruptionException 으로 한 번 더 감싼다 */
fun describeFailure(throwable: Throwable): String =
    generateSequence(throwable) { it.cause }.take(4).joinToString(" ← ") { e ->
        // RuntimeException(cause) 처럼 메시지가 원인의 toString() 이면 되풀이하지 않는다
        val message = e.message?.takeUnless { it == e.cause?.toString() }
        if (message.isNullOrEmpty()) e.javaClass.simpleName else "${e.javaClass.simpleName}: ${escapeControl(message)}"
    }

// ==================== 9번 카드 — 한 번 읽기(1.4.0-alpha01 fetchCurrentData) ====================

/** 9번 카드 한 줄 — ok 는 소스로 정해지는 값만(시간 줄은 null) */
data class OneShotRow(val key: String, val label: String, val value: String, val ok: Boolean? = null)

/** 래퍼가 data 를 바꾸는 규칙 — 라벨 앞에 표식을 붙인다(복호화 · 기본값 채우기 같은 변환의 자리) */
const val MASK_PREFIX = "[래퍼] "

fun DemoSettings.masked(): DemoSettings = copy(label = MASK_PREFIX + label)

/** data 를 읽은 횟수를 세는 래퍼 — fetchCurrentData 가 data 를 거쳤는지(기본 구현 data.first()) 가린다 */
interface CountsDataReads {
    val dataReads: Int
}

/**
 * `by` 위임 래퍼 — data 만 map 으로 바꾸고 나머지는 위임한다.
 * fetchCurrentData 는 인터페이스에 기본 구현이 있는 멤버인데도 Kotlin 위임이 delegate 로 넘긴다
 * (1.4.0-alpha01 의 PreferenceDataStore 가 같은 모양 — 바이트코드에 delegate.fetchCurrentData 호출) → map 을 건너뛴 값이 나온다.
 */
class DelegatingMaskStore(private val delegate: DataStore<DemoSettings>) : DataStore<DemoSettings> by delegate, CountsDataReads {
    private val reads = AtomicInteger()
    override val dataReads: Int get() = reads.get()
    override val data: Flow<DemoSettings>
        get() {
            reads.incrementAndGet()
            return delegate.data.map { it.masked() }
        }
}

/** 손으로 쓴 래퍼 — data · updateData 만 구현한다. fetchCurrentData 는 인터페이스 기본 구현(android: data.first()) */
class HandMaskStore(private val delegate: DataStore<DemoSettings>) : DataStore<DemoSettings>, CountsDataReads {
    private val reads = AtomicInteger()
    override val dataReads: Int get() = reads.get()
    override val data: Flow<DemoSettings>
        get() {
            reads.incrementAndGet()
            return delegate.data.map { it.masked() }
        }

    override suspend fun updateData(transform: suspend (t: DemoSettings) -> DemoSettings): DemoSettings = delegate.updateData(transform)
}

/** 래퍼 한 종류에 fetchCurrentData 를 한 번 부른 결과 — 값의 라벨 · 그동안 data 를 읽은 횟수 */
data class WrapperRead(val label: String, val dataReads: Int)

/**
 * 기대값(1.4.0-alpha01 소스 · 이 앱 Kotlin 2.5.0 위임) — by 위임은 delegate 의 fetchCurrentData 로 가서 map 을 건너뛰고(data 0회),
 * 손 래퍼는 기본 구현이 data.first() 라 map 을 거친다(data 1회).
 */
fun expectedWrapperRead(delegating: Boolean, stored: DemoSettings): WrapperRead =
    if (delegating) WrapperRead(stored.label, 0) else WrapperRead(stored.masked().label, 1)

/** 회차별 시간(나노초)의 가운데 값 — 짝수 개면 가운데 둘의 평균 */
fun medianNanos(values: List<Long>): Long {
    require(values.isNotEmpty()) { "빈 목록" }
    val sorted = values.sorted()
    val mid = sorted.size / 2
    return if (sorted.size % 2 == 1) sorted[mid] else (sorted[mid - 1] + sorted[mid]) / 2
}

/** 한 번 읽기 평균 — 회차 시간(나노초) / 회차당 읽기 수를 마이크로초로 */
fun perCallMicros(roundNanos: Long, reads: Int): Double = roundNanos / 1_000.0 / reads

/** 취소 예외 문구의 객체 주소(@1a2b3c)를 지운다 — 실행마다 바뀌는 값이라 비교 · 표시에서 뺀다 */
fun stripIdentity(text: String): String = text.replace(Regex("""@[0-9a-f]{4,}"""), "")
