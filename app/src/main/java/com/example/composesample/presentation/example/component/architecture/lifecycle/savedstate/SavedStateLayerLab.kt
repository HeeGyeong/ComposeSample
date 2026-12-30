package com.example.composesample.presentation.example.component.architecture.lifecycle.savedstate

import android.os.Parcel
import androidx.compose.runtime.saveable.SaveableStateRegistry
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleObserver
import androidx.savedstate.SavedState
import androidx.savedstate.SavedStateContainer
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.SavedStateValue
import androidx.savedstate.read
import androidx.savedstate.savedState
import androidx.savedstate.serialization.SavedStateConfiguration
import androidx.savedstate.serialization.decodeFromSavedState
import androidx.savedstate.serialization.encodeToSavedState
import kotlinx.serialization.Serializable

/**
 * SavedState 저장 층 예제의 측정 함수 — SavedState 는 Android 에서 Bundle 이라 JVM 단위 테스트(android.jar 스텁)로는 못 돌리고,
 * 같은 함수를 계측 테스트 SavedStateLayerLabTest(androidTest)와 화면이 함께 부른다.
 *
 * savedstate 1.6.0-rc01 바이트코드에서 읽은 규칙(실측 대상):
 * - encodeToSavedState 는 SavedStateConfiguration.DEFAULT(encodeDefaults = false)면 기본값과 같은 필드를 Bundle 에 넣지 않는다
 * - enum 은 SavedStateEncoder.encodeEnum 이 putInt(순번)로 넣는다 — 이름이 아니다
 * - SavedStateContainer: put 은 미소비(unconsumed) 상태가 있으면 그때 restoreState, restoreState 는 등록된 모든 값에
 *   unconsumed.remove(key) 를 넘긴다(키가 없으면 null), saveState 는 미소비 상태를 먼저 담고 등록된 값으로 덮는다,
 *   remove 는 미소비 상태까지 지운다
 */

// ==================== 1. encodeToSavedState — 기본값 생략 · enum 순번 ====================

@Serializable
internal enum class SortOrder(val label: String) { NEWEST("최신순"), POPULAR("인기순"), PRICE("가격순") }

/** 앱 v1 의 검색 필터 — 기본 정렬은 최신순 */
@Serializable
internal data class SearchFilterV1(
    val query: String = "",
    val sort: SortOrder = SortOrder.NEWEST,
    val onlyFavorites: Boolean = false,
)

/** 다음 버전 ① — 기본 정렬만 인기순으로 바꿨다. 필드 이름 · 타입이 v1 과 같아 v1 이 저장한 Bundle 을 그대로 읽는다 */
@Serializable
internal data class SearchFilterV2(
    val query: String = "",
    val sort: SortOrder = SortOrder.POPULAR,
    val onlyFavorites: Boolean = false,
)

/** 다음 버전 ② — 정렬 맨 앞에 '관련도순' 을 끼웠다(기본값은 v1 과 같은 최신순) */
@Serializable
internal enum class SortOrderInserted(val label: String) {
    RELEVANCE("관련도순"), NEWEST("최신순"), POPULAR("인기순"), PRICE("가격순")
}

@Serializable
internal data class SearchFilterInserted(
    val query: String = "",
    val sort: SortOrderInserted = SortOrderInserted.NEWEST,
    val onlyFavorites: Boolean = false,
)

internal enum class EncodeMode(val label: String, val config: SavedStateConfiguration) {
    DEFAULT("기본 — encodeDefaults = false", SavedStateConfiguration.DEFAULT),
    WITH_DEFAULTS("SavedStateConfiguration { encodeDefaults = true }", SavedStateConfiguration { encodeDefaults = true }),
}

internal data class EncodeRow(
    val mode: EncodeMode,
    val stored: String,
    val bytes: Int,
    val restoredV1: SearchFilterV1,
    val restoredV2: SearchFilterV2,
    val restoredInserted: SearchFilterInserted,
)

/** 고른 필터를 두 설정으로 저장하고, 같은 Bundle 을 v1 · 다음 버전 ① · ② 클래스로 읽는다 */
internal fun encodeRows(chosen: SearchFilterV1): List<EncodeRow> = EncodeMode.entries.map { mode ->
    val state = encodeToSavedState(chosen, mode.config)
    EncodeRow(
        mode = mode,
        stored = describe(state),
        bytes = parcelSize(state),
        restoredV1 = decodeFromSavedState(state, mode.config),
        restoredV2 = decodeFromSavedState(state, mode.config),
        restoredInserted = decodeFromSavedState(state, mode.config),
    )
}

/** Bundle 안을 키 순으로 펼친다 — 문자열은 따옴표, 안쪽 SavedState 는 중괄호 */
internal fun describe(state: SavedState?): String {
    if (state == null) return "null"
    val map = state.read { toMap() }
    if (map.isEmpty()) return "(키 없음)"
    return map.keys.sorted().joinToString(", ") { key ->
        val value = map[key]
        "$key=" + when (value) {
            is SavedState -> "{${describe(value)}}"
            is String -> "\"$value\""
            else -> value.toString()
        }
    }
}

/** Binder 로 넘어갈 때의 크기 — Bundle 을 Parcel 에 써 본 바이트 수 */
internal fun parcelSize(state: SavedState): Int {
    val parcel = Parcel.obtain()
    return try {
        parcel.writeBundle(state)
        parcel.dataSize()
    } finally {
        parcel.recycle()
    }
}

// ==================== 2. SavedStateContainer ====================

/** 글(SavedState Container)의 IntSavedStateValue 그대로 — restoreState(null) 이면 0 으로 돌아간다 */
internal class IntValue(override var value: Int = 0) : SavedStateValue<Int> {
    override fun saveState(): SavedState = savedState { putInt("value", value) }
    override fun restoreState(savedState: SavedState?) {
        value = savedState?.read { getIntOrNull("value") } ?: 0
    }
}

internal class TextValue(override var value: String = "") : SavedStateValue<String> {
    override fun saveState(): SavedState = savedState { putString("value", value) }
    override fun restoreState(savedState: SavedState?) {
        value = savedState?.read { getStringOrNull("value") } ?: ""
    }
}

internal enum class ContainerScenario(val label: String, val code: String) {
    LATE_REGISTER(
        "① 복원 뒤에 늦게 등록한 값",
        "after.restoreState(snapshot)   // 아직 아무것도 등록 안 함\nafter.getOrPut(\"counter\") { IntValue() }"
    ),
    PASS_THROUGH(
        "② 등록하지 않은 키는 다음 저장에도 실려 간다",
        "after.restoreState(snapshot)\nafter.getOrPut(\"counter\") { IntValue() }.value = 8   // title 은 등록 안 함\nafter.saveState()"
    ),
    REGISTERED_RESET(
        "③ 이미 등록된 값에 restoreState",
        "c[\"counter\"] = IntValue(5)\nc.restoreState(savedState { putSavedState(\"other\", …) })   // counter 키 없음\nc.restoreState(null)"
    ),
    SAME_KEY(
        "④ 같은 키로 다시 put · 레지스트리의 같은 키 등록",
        "val first = c.getOrPut(\"counter\") { IntValue() }; first.value = 9\nc.put(\"counter\", IntValue())\nregistry.registerSavedStateProvider(\"counter\", 다른 provider)\nregistry.asContainer().put(\"counter\", IntValue(3)); registry.getSavedStateProvider(\"counter\")"
    ),
    REMOVE_BEFORE(
        "⑤ 등록하기 전에 remove",
        "after.restoreState(snapshot)\nafter.remove<Int>(\"counter\")\nafter.getOrPut(\"counter\") { IntValue() }"
    ),
    COMPOSE_BRIDGE(
        "⑥ Compose SaveableStateRegistry 를 자식 컨테이너 위에",
        "val child = parent.getOrCreateContainer(\"compose\")\nval saveable = SaveableStateRegistry(child) { true }\nsaveable.registerProvider(\"count\") { 3 }"
    ),
}

/**
 * 시나리오 ④ 용 독립 레지스트리 — SavedStateRegistry(container) 생성자는 Kotlin internal 이라(바이트코드로는 public 으로 보인다)
 * 공개 경로인 SavedStateRegistryController 로 만든다. 컨트롤러가 수명주기에서 쓰는 것은 currentState(INITIALIZED 여야 attach,
 * STARTED 전이어야 restore)와 addObserver(ON_START/ON_STOP 로 저장 허용 여부) 뿐이라, INITIALIZED 에 머무는 고정 수명주기로 충분하다.
 * (LifecycleRegistry 는 메인 스레드를 요구하고, createUnsafe 는 @VisibleForTesting — 계측 테스트가 이 함수를 테스트 스레드에서 부른다)
 */
private object InitializedLifecycle : Lifecycle() {
    override val currentState: State get() = State.INITIALIZED
    override fun addObserver(observer: LifecycleObserver) = Unit // 상태가 움직이지 않으니 보낼 이벤트도 없다
    override fun removeObserver(observer: LifecycleObserver) = Unit
}

private class LabRegistryOwner : SavedStateRegistryOwner {
    private val controller = SavedStateRegistryController.create(this)
    override val lifecycle: Lifecycle get() = InitializedLifecycle
    override val savedStateRegistry: SavedStateRegistry get() = controller.savedStateRegistry

    init {
        controller.performAttach()
        controller.performRestore(null)
    }
}

internal data class ContainerRun(val scenario: ContainerScenario, val lines: List<String>)

/** 모든 시나리오가 같은 출발점 — counter=7 · title="초안" 을 저장한 스냅숏 */
private fun startSnapshot(): SavedState {
    val before = SavedStateContainer()
    before["counter"] = IntValue(7)
    before["title"] = TextValue("초안")
    return before.saveState()
}

private fun restored(snapshot: SavedState) = SavedStateContainer().apply { restoreState(snapshot) }

internal fun runContainerScenario(scenario: ContainerScenario): ContainerRun {
    val lines = mutableListOf<String>()
    val snapshot = startSnapshot()
    when (scenario) {
        ContainerScenario.LATE_REGISTER -> {
            lines += "저장한 스냅숏: ${describe(snapshot)}"
            val after = restored(snapshot)
            lines += "restoreState 직후 keys() = ${after.keys().sorted()} · contains(\"counter\") = ${after.contains("counter")}"
            val counter = after.getOrPut("counter") { IntValue() }
            lines += "getOrPut(\"counter\") { IntValue() } → value = ${counter.value}"
            val again = after.getOrPut("counter") { IntValue(99) }
            lines += "한 번 더 getOrPut → 같은 인스턴스 ${again === counter} · keys() = ${after.keys().sorted()}"
        }

        ContainerScenario.PASS_THROUGH -> {
            val after = restored(snapshot)
            after.getOrPut("counter") { IntValue() }.value = 8
            val second = after.saveState()
            lines += "title 은 등록하지 않고 다시 저장: ${describe(second)}"
            val third = restored(second)
            lines += "그다음 복원에서 getOrPut(\"title\") → \"${third.getOrPut("title") { TextValue() }.value}\""
        }

        ContainerScenario.REGISTERED_RESET -> {
            val c = SavedStateContainer()
            val counter = IntValue(5)
            c["counter"] = counter
            lines += "등록: counter = ${counter.value}"
            c.restoreState(savedState { putSavedState("other", savedState { putInt("value", 1) }) })
            lines += "restoreState({other}) — counter 키 없음 → counter = ${counter.value}"
            counter.value = 5
            c.restoreState(null)
            lines += "다시 5 로 두고 restoreState(null) → counter = ${counter.value}"
            lines += "other 는 등록 전이라 남아 있음: getOrPut(\"other\") → ${c.getOrPut("other") { IntValue() }.value}"
        }

        ContainerScenario.SAME_KEY -> {
            val c = restored(snapshot)
            val first = c.getOrPut("counter") { IntValue() }
            first.value = 9
            val previous = c.put("counter", IntValue())
            lines += "put 이 돌려준 이전 값 = first ${previous === first} (value ${first.value})"
            lines += "새 IntValue 는 복원되지 않음 → value = ${c.get<Int>("counter")?.value}"
            lines += "다시 저장: ${describe(c.saveState())} — first 의 9 는 사라짐"
            val registry = LabRegistryOwner().savedStateRegistry
            registry.registerSavedStateProvider("counter") { savedState { putInt("value", 1) } }
            val failure = runCatching {
                registry.registerSavedStateProvider("counter") { savedState { putInt("value", 2) } }
            }.exceptionOrNull()
            lines += "registry.registerSavedStateProvider(같은 키, 다른 provider) → " +
                (failure?.let { "${it.javaClass.simpleName}(\"${it.message?.substringBefore(". Existing")}\")" } ?: "예외 없음")
            registry.asContainer().put("counter", IntValue(3))
            lines += "registry.asContainer().put(같은 키, IntValue(3)) → 예외 없이 교체"
            // 레지스트리는 컨테이너 값의 value 를 provider 로 캐스팅한다(SavedStateRegistryImpl.getSavedStateProvider)
            val lookup = runCatching { registry.getSavedStateProvider("counter") }.exceptionOrNull()
            lines += "그 뒤 registry.getSavedStateProvider(\"counter\") → " +
                (lookup?.let { "${it.javaClass.simpleName} — IntValue.value(Int)를 provider 로 캐스팅" } ?: "예외 없음")
        }

        ContainerScenario.REMOVE_BEFORE -> {
            val after = restored(snapshot)
            val removed = after.remove<Int>("counter")
            lines += "remove(\"counter\") → $removed (등록된 값이 없었다)"
            lines += "그 뒤 getOrPut(\"counter\") → value = ${after.getOrPut("counter") { IntValue() }.value} — 보관하던 복원 상태도 지워짐"
            lines += "다시 저장: ${describe(after.saveState())}"
        }

        ContainerScenario.COMPOSE_BRIDGE -> {
            val parent = SavedStateContainer()
            val saveable = SaveableStateRegistry(parent.getOrCreateContainer("compose")) { true }
            saveable.registerProvider("count") { 3 }
            saveable.registerProvider("name") { "kotlin" }
            val saved = parent.saveState()
            lines += "부모 컨테이너 저장: ${describe(saved)}"
            val parent2 = restored(saved)
            val saveable2 = SaveableStateRegistry(parent2.getOrCreateContainer("compose")) { true }
            lines += "새 부모에 복원 → consumeRestored(\"count\") = ${saveable2.consumeRestored("count")} · " +
                "consumeRestored(\"name\") = ${saveable2.consumeRestored("name")}"
        }
    }
    return ContainerRun(scenario, lines)
}
