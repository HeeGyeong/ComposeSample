package com.example.composesample.presentation.example.component.architecture.pattern.appstate

import androidx.appstate.datastore.PersistToDataStore
import androidx.appstate.datastore.syncToDataStore
import androidx.appstate.statestore.StateStore
import androidx.appstate.statestore.StateStoreKey
import androidx.appstate.transform.listener
import androidx.appstate.transform.transform
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Recomposer
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.nullable
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import java.io.File
import java.util.concurrent.atomic.AtomicInteger
import kotlin.time.TimeSource

/*
 * AppState(#163) — androidx.appstate statestore · statestore-datastore · transform 1.0.0-alpha05(DEP-CURRENCY-60 에서 alpha02 → alpha05).
 * 화면(AppStateExampleUI)과 JVM 단위 테스트(AppStateLabTest)가 같은 시나리오 함수를 부른다 — 화면 없이 도는 Compose runtime 이라 JVM 에서도 그대로 돈다.
 */

// ==================== 키 ====================

/** 방문 수 — object 키(한 개뿐이라 어디서 읽어도 같은 칸) */
object VisitCountKey : StateStoreKey<Int>(0)

/** 같은 뜻의 class 키 — StateStoreKey 는 data class 가 아니라 open class 라 인스턴스마다 다른 키가 된다(함정) */
class VisitCountClassKey : StateStoreKey<Int>(0)

/** 로그인한 사용자 — null 이면 손님 */
object UserIdKey : StateStoreKey<String?>(null)

/** 사용자 장바구니 — alpha04 에서 autoClearKey 가 빠져, 사용자가 바뀔 때 비우는 일은 listener 가 맡는다(② · 라이브 카드) */
object CartKey : StateStoreKey<List<String>>(emptyList())

/** 구독 등급 */
enum class Tier { Free, Premium }

object TierKey : StateStoreKey<Tier>(Tier.Free)

/** DataStore 로 남기는 값 */
@Serializable
data class Profile(val name: String, val premium: Boolean)

// alpha03 부터 PersistToDataStore<T> 는 저장 이름과 KSerializer 를 키가 직접 준다(alpha02 는 qualifiedName + kotlin-reflect 로 찾았다)
object ThemeKey : StateStoreKey<String>("system"), PersistToDataStore<String> {
    override val name: String = "theme"
    override val serializer: KSerializer<String> = String.serializer()
}

object ProfileKey : StateStoreKey<Profile?>(null), PersistToDataStore<Profile?> {
    override val name: String = "profile"
    override val serializer: KSerializer<Profile?> = Profile.serializer().nullable
}

object SavedCartKey : StateStoreKey<List<String>>(emptyList()), PersistToDataStore<List<String>> {
    override val name: String = "saved_cart"
    override val serializer: KSerializer<List<String>> = ListSerializer(String.serializer())
}

/** 조건이 될 때까지 기다린다(타임아웃이면 null) — 리스너 · 헤드리스 컴포지션은 Default 스레드에서 비동기로 돈다 */
private suspend fun awaitUntil(timeoutMillis: Long, condition: () -> Boolean): Long? {
    val mark = TimeSource.Monotonic.markNow()
    return withTimeoutOrNull(timeoutMillis) {
        while (!condition()) delay(5)
        mark.elapsedNow().inWholeMilliseconds
    }
}

private fun runningRecomposers(): Int = Recomposer.runningRecomposers.value.size

// ==================== ① 키 동일성 ====================

data class KeyIdentityResult(val objectRead: Int, val classRead: Int, val freshInStore: Boolean, val keyCount: Int)

/**
 * object 키는 다시 읽으면 3, class 키는 새 인스턴스로 읽으면 기본값 0.
 * contains(in)는 키를 넣지 않고, get 은 없는 키를 기본값으로 넣는다 — 저장소에는 키가 3개(object 1 + class 인스턴스 2).
 */
fun runKeyIdentity(): KeyIdentityResult {
    val store = StateStore()
    store[VisitCountKey] = 3
    store[VisitCountClassKey()] = 3
    val freshInStore = VisitCountClassKey() in store
    return KeyIdentityResult(
        objectRead = store[VisitCountKey].value,
        classRead = store[VisitCountClassKey()].value,
        freshInStore = freshInStore,
        keyCount = store.keys.size
    )
}

// ==================== ② 사용자가 바뀌면 장바구니 비우기 — autoClearKey 대신 listener ====================

enum class ResetPolicy(val label: String) {
    EveryChange("userId 가 바뀔 때마다 비움"),
    LogoutOnly("로그아웃(null)일 때만 비움 — 문서 예"),
    UserLeft("로그인했던 사람이 떠날 때만 비움(이전 값 기억)")
}

private class Last<T>(var value: T)

/**
 * 사용자가 바뀌면 장바구니를 기본값으로 되돌린다 — alpha04 에서 autoClearKey 가 빠진 뒤 문서가 권하는 listener + LaunchedEffect 모양.
 * 키는 지울 수 없어(StateStore 는 항목을 빼지 않는다) 기본값을 다시 쓴다. LaunchedEffect 는 처음 컴포지션에도 한 번 돈다.
 */
@Composable
fun CartResetOnUserChange(store: StateStore, policy: ResetPolicy, onEffect: () -> Unit = {}) {
    val userId by store[UserIdKey]
    val last = remember { Last(userId) }
    LaunchedEffect(userId) {
        val previous = last.value
        last.value = userId
        val reset = when (policy) {
            ResetPolicy.EveryChange -> true
            ResetPolicy.LogoutOnly -> userId == null
            ResetPolicy.UserLeft -> previous != null && previous != userId
        }
        if (reset) store[CartKey] = CartKey.defaultValue
        onEffect()
    }
}

data class ResetStep(val action: String, val cart: List<String>)

data class ResetResult(
    val policy: ResetPolicy,
    val steps: List<ResetStep>,
    /** 비운 뒤에도 CartKey 가 store.keys 에 남는지 */
    val cartStillInKeys: Boolean,
    /** listener 가 도는 동안 / 끝난 뒤 늘어난 Recomposer 수 — 키 수와 상관없이 listener 하나에 하나 */
    val recomposersWhileListening: Int,
    val recomposersAfter: Int
)

/** 다시 켠 앱(alice 로그인 · 지난 장바구니 복원) → 담기 → bob → 담기 → 로그아웃 → 손님 담기 → carol 로그인, 단계마다 장바구니를 적는다 */
suspend fun runReset(policy: ResetPolicy): ResetResult {
    val before = runningRecomposers()
    val store = StateStore()
    store[UserIdKey] = "alice"
    store[CartKey] = listOf("복원된 상품")
    val effects = AtomicInteger()
    val steps = mutableListOf<ResetStep>()
    val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    var listening = 0
    try {
        scope.launch { listener { CartResetOnUserChange(store, policy) { effects.incrementAndGet() } } }
        suspend fun userStep(action: String, change: () -> Unit) {
            val target = effects.get() + 1
            change()
            awaitUntil(1_000) { effects.get() >= target }
            steps += ResetStep(action, store[CartKey].value)
        }
        fun addStep(action: String, item: String) {
            store.update(CartKey) { it + item }
            steps += ResetStep(action, store[CartKey].value)
        }
        userStep("시작(alice · 복원)") {}
        addStep("alice 담기", "사과")
        userStep("사용자 bob") { store[UserIdKey] = "bob" }
        addStep("bob 담기", "배")
        userStep("로그아웃") { store[UserIdKey] = null }
        addStep("손님 담기", "귤")
        userStep("carol 로그인") { store[UserIdKey] = "carol" }
        listening = runningRecomposers() - before
    } finally {
        scope.coroutineContext.job.cancelAndJoin()
    }
    delay(50) // 취소된 Recomposer 가 목록에서 빠지는 시간
    return ResetResult(policy, steps, CartKey in store, listening, runningRecomposers() - before)
}

// ==================== ③ transform 분기 — 떠난 분기는 수집도 멈춘다 ====================

data class TierStep(
    val action: String,
    val transformValue: String,
    val flowValue: String,
    /** 화질 흐름을 수집 중인 수 — transform 판 · Flow 판 따로 */
    val transformCollectors: Int,
    val flowCollectors: Int,
    /** 이 단계에서 transform 블록이 다시 돈 횟수 */
    val transformRuns: Int,
    val transformMillis: Long?,
    val flowMillis: Long?
)

data class TierBranchResult(val steps: List<TierStep>, val transformThread: String)

private fun policyOf(tier: Tier, quality: String?): String =
    if (tier == Tier.Premium) "광고 없음 · $quality" else "광고 + 저화질"

/**
 * 같은 정책을 transform(헤드리스 컴포지션 — when 분기 안에서 collectAsState)과 Flow(flatMapLatest + stateIn)로 만들어
 * 등급 · 화질을 바꿔 가며 값 · 수집자 수 · 다시 돈 횟수를 잰다.
 */
@OptIn(ExperimentalCoroutinesApi::class)
suspend fun runTierBranch(): TierBranchResult {
    val store = StateStore()
    val qualityForTransform = MutableStateFlow("HD")
    val qualityForFlow = MutableStateFlow("HD")
    val runs = AtomicInteger()
    var thread = ""
    val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    try {
        val transformed = transform(initialValue = "준비 전", scope = scope) {
            runs.incrementAndGet()
            thread = Thread.currentThread().name
            when (val tier = store[TierKey].value) {
                Tier.Free -> policyOf(tier, null)
                Tier.Premium -> {
                    // 이 분기가 컴포지션에 있는 동안만 수집한다 — Free 로 바뀌면 분기가 빠지며 수집이 취소된다
                    val quality by qualityForTransform.collectAsState()
                    policyOf(tier, quality)
                }
            }
        }
        val flowed = snapshotFlow { store[TierKey].value }
            .flatMapLatest { tier ->
                if (tier == Tier.Premium) qualityForFlow.map { policyOf(tier, it) } else flowOf(policyOf(tier, null))
            }
            .stateIn(scope, SharingStarted.Eagerly, "준비 전")

        val steps = mutableListOf<TierStep>()
        suspend fun step(action: String, expected: String, change: () -> Unit) {
            val runsBefore = runs.get()
            change()
            // 둘을 동시에 기다려 각자 도착한 시간을 잰다(앞의 것을 기다리는 동안 뒤의 것이 끝나 0ms 로 나오지 않게)
            val (t, f) = coroutineScope {
                val tWait = async { awaitUntil(1_000) { transformed.value == expected } }
                val fWait = async { awaitUntil(1_000) { flowed.value == expected } }
                tWait.await() to fWait.await()
            }
            delay(60) // 취소된 수집이 subscriptionCount 에 반영될 시간
            steps += TierStep(
                action = action,
                transformValue = transformed.value,
                flowValue = flowed.value,
                transformCollectors = qualityForTransform.subscriptionCount.value,
                flowCollectors = qualityForFlow.subscriptionCount.value,
                transformRuns = runs.get() - runsBefore,
                transformMillis = t,
                flowMillis = f
            )
        }
        step("시작(Free)", policyOf(Tier.Free, null)) {}
        step("Premium 으로", policyOf(Tier.Premium, "HD")) { store[TierKey] = Tier.Premium }
        step("화질 4K", policyOf(Tier.Premium, "4K")) {
            qualityForTransform.value = "4K"
            qualityForFlow.value = "4K"
        }
        step("Free 로", policyOf(Tier.Free, null)) { store[TierKey] = Tier.Free }
        step("Free 인 채 화질 SD", policyOf(Tier.Free, null)) {
            qualityForTransform.value = "SD"
            qualityForFlow.value = "SD"
        }
        return TierBranchResult(steps, thread)
    } finally {
        scope.coroutineContext.job.cancelAndJoin()
    }
}

// ==================== ④ DataStore 동기화 ====================

data class PersistStep(val label: String, val detail: String)

data class PersistResult(
    val steps: List<PersistStep>,
    val fileAfterFirstRun: String,
    /** 파일 안 JSON 맵의 키 — alpha03 부터 PersistToDataStore.name */
    val keyNames: List<String>
)

private fun readJson(file: File): String = if (file.exists()) file.readText() else "(파일 없음)"

private fun topLevelNames(json: String): List<String> =
    runCatching { Json.parseToJsonElement(json).jsonObject.keys.toList() }.getOrDefault(emptyList())

/** 실행 한 번 = StateStore 하나 + syncToDataStore 하나. 같은 파일에 DataStore 를 둘 열 수 없어 끝날 때 scope 를 닫고 기다린다 */
private class Launch(val store: StateStore, private val scope: CoroutineScope) {
    suspend fun close() = scope.coroutineContext.job.cancelAndJoin()
}

private fun launchSynced(file: File): Launch {
    val store = StateStore()
    val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    scope.launch { store.syncToDataStore(file.absolutePath, scope) }
    return Launch(store, scope)
}

/**
 * 같은 파일로 세 번 '앱을 켠다'.
 * 1회차: 테마 · 프로필 · 장바구니를 저장한 뒤 로그아웃(프로필 null) · 사용자 변경(장바구니를 기본값으로)
 * 2회차: 키를 읽어 복원 — null 로 지운 프로필 · 기본값으로 비운 장바구니가 어떻게 돌아오는지
 * 3회차: 복원 전에 쓴 값(테마 light)이 복원에 덮이는지
 */
suspend fun runPersistence(dir: File): PersistResult {
    val file = File(dir, "appstate_demo.json")
    file.delete()
    val steps = mutableListOf<PersistStep>()

    // 1회차
    val first = launchSynced(file)
    first.store[ThemeKey] = "dark"
    first.store[ProfileKey] = Profile("민지", premium = true)
    first.store[SavedCartKey] = listOf("사과")
    val saved = awaitUntil(3_000) { topLevelNames(readJson(file)).containsAll(listOf("theme", "profile", "saved_cart")) }
    steps += PersistStep("1회차 저장", "세 키가 파일에 쓰이기까지 ${saved ?: "3,000+"}ms")
    first.store[ProfileKey] = null // 로그아웃
    first.store[SavedCartKey] = SavedCartKey.defaultValue // 사용자 변경 — 키는 못 지우니 기본값으로
    val cartWritten = awaitUntil(1_000) { "사과" !in readJson(file) }
    delay(500) // 프로필 쓰기가 있다면 끝날 시간
    val fileAfterFirst = readJson(file)
    steps += PersistStep(
        "1회차 로그아웃(null) · 장바구니 기본값",
        "파일: 프로필 ${if ("민지" in fileAfterFirst) "민지 그대로" else "지워짐"} · 장바구니 ${if ("사과" in fileAfterFirst) "사과 그대로" else "빈 목록이 쓰임(${cartWritten}ms)"}"
    )
    first.close()

    // 2회차 — 키가 저장소에 들어와야(읽혀야) 복원된다
    val second = launchSynced(file)
    val themeState = second.store[ThemeKey]
    val profileState = second.store[ProfileKey]
    val cartState = second.store[SavedCartKey]
    val firstSeen = themeState.value
    val restored = awaitUntil(3_000) { themeState.value == "dark" && profileState.value != null }
    steps += PersistStep(
        "2회차 복원",
        "처음 읽은 테마 '$firstSeen'(기본값) → ${restored ?: "3,000+"}ms 뒤 '${themeState.value}' · 프로필 ${profileState.value?.name ?: "null"} · 장바구니 ${cartState.value}"
    )
    second.close()

    // 3회차 — 복원 전에 쓴 값
    val third = launchSynced(file)
    third.store[ThemeKey] = "light"
    delay(1_000)
    steps += PersistStep(
        "3회차 복원 전 쓰기",
        "앱이 쓴 'light' → 1초 뒤 저장소 '${third.store[ThemeKey].value}' · 파일 ${if ("light" in readJson(file)) "light" else "dark 그대로"}"
    )
    third.close()

    return PersistResult(steps, fileAfterFirst, topLevelNames(fileAfterFirst))
}
