package com.example.composesample.presentation.example.component.architecture.lifecycle

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.isActive
import kotlinx.coroutines.job

/**
 * AutoCloseable ViewModel 의 '실제 clear()' 실측 재료 (#207) — 화면(ClearRulesCard)과 JVM 단위 테스트(AutoCloseableLabTest)가 같은 함수를 쓴다.
 *
 * - 시나리오마다 새 ViewModelStore 에 ViewModelProvider 로 ViewModel 을 만들고 store.clear() 를 부른다.
 *   ViewModel.clear() 는 internal 이라 앱이 부를 수 있는 진짜 경로는 ViewModelStore.clear() 다
 *   (기존 카드의 버튼은 서비스 close() 를 직접 부르는 흉내)
 * - 결과는 '무엇이 어떤 순서로 닫혔나' 문자열 목록 — 시간에 기대지 않아 debug(인터프리터)에서도 같다
 * - lifecycle-viewmodel 2.11.1 바이트코드: clear() = 키 자원(LinkedHashMap, 넣은 순서) → 생성자 · 키 없는 자원(LinkedHashSet, 넣은 순서)
 *   → onCleared(). 기본 viewModelScope 는 처음 읽을 때 키 자원으로 들어간다
 */

/** 닫힘을 기록하는 자원 — close 횟수도 센다(두 번 닫히는지 확인용) */
internal class LabResource(val name: String, private val log: MutableList<String>) : AutoCloseable {
    var closeCount = 0
        private set

    override fun close() {
        closeCount++
        log += "close($name)"
    }
}

/**
 * 생성자 두 갈래 — ViewModel(vararg closeables) 와 ViewModel(viewModelScope, vararg closeables).
 * onCleared() 에서 viewModelScope 를 다시 읽지 않는다: 한 번도 안 읽은 상태면 그 자리에서 Main 기반 scope 를 새로 만들기 때문(JVM 에는 Main 이 없다)
 */
internal class LabViewModel : ViewModel {
    val log: MutableList<String>
    private var createdTrackers = 0

    /** onCleared 시점에 scope 가 살아 있는지 보려고, 시나리오가 읽어 둔 scope 를 기억한다 */
    var watchedScope: CoroutineScope? = null

    constructor(log: MutableList<String>, vararg closeables: AutoCloseable) : super(*closeables) {
        this.log = log
    }

    constructor(log: MutableList<String>, scope: CoroutineScope, vararg closeables: AutoCloseable) : super(scope, *closeables) {
        this.log = log
    }

    fun newTracker(): LabResource {
        createdTrackers++
        log += "create(tracker#$createdTrackers)"
        return LabResource("tracker#$createdTrackers", log)
    }

    override fun onCleared() {
        log += "onCleared()" + (watchedScope?.let { " — viewModelScope.isActive=${it.isActive}" } ?: "")
    }
}

/** 패키지 이름을 붙인 키 — 라이브러리끼리 키가 겹치지 않게(글의 권고) */
internal const val TRACKER_KEY = "com.example.composesample.lifecycle.TRACKER_KEY"

/**
 * 글의 패턴 그대로 — BaseViewModel 없이 확장 속성으로 자원을 붙인다(실제로는 ViewModel 에 선언하면 된다; 여기서는 생성 기록 때문에 LabViewModel).
 * 조회와 등록 사이에 잠금이 없어, 여러 스레드가 처음 읽으면 둘 다 만든다 — viewModelScope 는 전역 잠금으로 감싼다(③)
 */
internal val LabViewModel.tracker: LabResource
    get() = getCloseable(TRACKER_KEY) ?: newTracker().also { addCloseable(TRACKER_KEY, it) }

internal enum class ClearScenario(val label: String, val code: String) {
    EXTENSION(
        "① 확장 속성으로 자원 붙이기",
        "val ViewModel.tracker get() =\n" +
            "    getCloseable(KEY) ?: Tracker().also { addCloseable(KEY, it) }\n" +
            "vm.tracker; vm.tracker; store.clear()"
    ),
    SAME_KEY(
        "② 같은 키로 다시 addCloseable",
        "vm.addCloseable(\"db\", dbA)\n" +
            "vm.addCloseable(\"db\", dbB)\n" +
            "store.clear()"
    ),
    RACE(
        "③ 잠금 없는 확장 속성을 두 스레드가 처음 읽으면",
        "// 순서를 손으로 끼워 넣어 재현\n" +
            "A: getCloseable(KEY) == null   B: getCloseable(KEY) == null\n" +
            "A: addCloseable(KEY, a)         B: addCloseable(KEY, b)"
    ),
    ORDER_DEFAULT(
        "④ 닫힘 순서 — 기본 viewModelScope",
        "class VM : ViewModel(c1, c2)\n" +
            "vm.addCloseable(\"k1\", k1); vm.viewModelScope; vm.addCloseable(\"k2\", k2)\n" +
            "vm.addCloseable(loose)  // 키 없음\n" +
            "store.clear()"
    ),
    ORDER_INJECTED(
        "⑤ 닫힘 순서 — 생성자로 주입한 scope",
        "class VM(scope) : ViewModel(scope, c1, c2)\n" +
            "vm.addCloseable(\"k1\", k1); vm.addCloseable(\"k2\", k2)\n" +
            "store.clear()"
    ),
    AFTER_CLEAR(
        "⑥ clear 뒤에 붙이기 · 꺼내기",
        "store.clear()\n" +
            "vm.addCloseable(\"late\", late); vm.addCloseable(loose)\n" +
            "vm.getCloseable(\"late\"); vm.getCloseable(\"db\")"
    ),
    SHARED_SCOPE(
        "⑦ 주입한 scope 는 clear 때 함께 취소된다",
        "val shared = CoroutineScope(SupervisorJob() + Dispatchers.Default)\n" +
            "vm1 = VM(shared); vm2 = VM(shared)\n" +
            "vm1.viewModelScope.async { 스레드 이름 }.await()\n" +
            "store1.clear()  // vm1 만"
    )
}

internal data class ClearRun(val scenario: ClearScenario, val lines: List<String>)

private fun labViewModel(store: ViewModelStore, create: () -> LabViewModel): LabViewModel =
    ViewModelProvider.create(store, viewModelFactory { initializer { create() } })[LabViewModel::class]

/** ④ 는 기본 viewModelScope(Dispatchers.Main.immediate)를 만든다 — JVM 테스트는 Dispatchers.setMain 뒤에 부른다 */
internal fun runClearScenario(scenario: ClearScenario): ClearRun {
    val log = mutableListOf<String>()
    val store = ViewModelStore()
    when (scenario) {
        ClearScenario.EXTENSION -> {
            val vm = labViewModel(store) { LabViewModel(log) }
            val first = vm.tracker
            val second = vm.tracker
            log += "두 번 읽음 — 같은 인스턴스 ${first === second}"
            log += "— store.clear() —"
            store.clear()
            log += "tracker 닫힌 횟수 ${first.closeCount}"
        }
        ClearScenario.SAME_KEY -> {
            val vm = labViewModel(store) { LabViewModel(log) }
            val dbA = LabResource("dbA", log)
            val dbB = LabResource("dbB", log)
            vm.addCloseable("db", dbA)
            log += "addCloseable(\"db\", dbA)"
            vm.addCloseable("db", dbB)
            log += "addCloseable(\"db\", dbB) — 지금 꺼내면 ${vm.getCloseable<LabResource>("db")?.name}"
            log += "— store.clear() —"
            store.clear()
            log += "닫힌 횟수 dbA ${dbA.closeCount} · dbB ${dbB.closeCount}"
        }
        ClearScenario.RACE -> {
            val vm = labViewModel(store) { LabViewModel(log) }
            // 두 스레드가 같은 순간에 처음 읽은 상황 — 둘 다 null 을 본 뒤 각자 만들어 넣는다
            val seenByA = vm.getCloseable<LabResource>(TRACKER_KEY)
            val seenByB = vm.getCloseable<LabResource>(TRACKER_KEY)
            log += "A 조회 ${seenByA?.name ?: "null"} · B 조회 ${seenByB?.name ?: "null"}"
            val heldByA = vm.newTracker().also { vm.addCloseable(TRACKER_KEY, it) }
            val heldByB = vm.newTracker().also { vm.addCloseable(TRACKER_KEY, it) }
            log += "A 가 쥔 ${heldByA.name} 닫힘 ${heldByA.closeCount > 0} · B 가 쥔 ${heldByB.name} 닫힘 ${heldByB.closeCount > 0}"
            log += "— store.clear() —"
            store.clear()
        }
        ClearScenario.ORDER_DEFAULT -> {
            val vm = labViewModel(store) { LabViewModel(log, LabResource("c1", log), LabResource("c2", log)) }
            vm.addCloseable("k1", LabResource("k1", log))
            // 처음 읽는 순간 키 자원으로 들어간다 — 자식 코루틴이 없으니 취소 콜백은 cancel() 안에서 바로 불린다
            val scope = vm.viewModelScope
            scope.coroutineContext.job.invokeOnCompletion { log += "viewModelScope 취소" }
            vm.watchedScope = scope
            vm.addCloseable("k2", LabResource("k2", log))
            vm.addCloseable(LabResource("loose", log))
            log += "— store.clear() —"
            store.clear()
        }
        ClearScenario.ORDER_INJECTED -> {
            val injected = CoroutineScope(SupervisorJob())
            injected.coroutineContext.job.invokeOnCompletion { log += "주입 scope 취소" }
            val vm = labViewModel(store) { LabViewModel(log, injected, LabResource("c1", log), LabResource("c2", log)) }
            vm.watchedScope = injected
            vm.addCloseable("k1", LabResource("k1", log))
            vm.addCloseable("k2", LabResource("k2", log))
            log += "— store.clear() —"
            store.clear()
        }
        ClearScenario.AFTER_CLEAR -> {
            val vm = labViewModel(store) { LabViewModel(log) }
            val db = LabResource("db", log)
            vm.addCloseable("db", db)
            log += "— store.clear() —"
            store.clear()
            vm.addCloseable("late", LabResource("late", log))
            vm.addCloseable(LabResource("loose", log))
            log += "getCloseable(\"late\") = ${vm.getCloseable<LabResource>("late")?.name ?: "null"}"
            val stale = vm.getCloseable<LabResource>("db")
            log += "getCloseable(\"db\") = ${stale?.name ?: "null"} (닫힌 횟수 ${stale?.closeCount ?: 0})"
        }
        ClearScenario.SHARED_SCOPE -> error("⑦ 은 suspend 라 runSharedScope 로 부른다")
    }
    return ClearRun(scenario, log.toList())
}

/**
 * 스레드 이름 끝의 번호를 뗀다 — DefaultDispatcher-worker-3 → DefaultDispatcher-worker.
 * 코루틴 디버그 모드(JVM 테스트는 -ea 라 켜짐)가 붙이는 ' @coroutine#3' 꼬리도 뗀다 — 기기에서는 붙지 않는다
 */
internal fun threadFamily(name: String): String = name.substringBefore(" @").replace(Regex("-\\d+$"), "")

/** ⑦ — 같은 scope 를 두 ViewModel 에 주입하고 하나만 clear 한다. Dispatchers.Default 라 Main 없이 JVM 에서도 같은 결과 */
internal suspend fun runSharedScope(): ClearRun {
    val log = mutableListOf<String>()
    val shared = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val store1 = ViewModelStore()
    val store2 = ViewModelStore()
    val vm1 = labViewModel(store1) { LabViewModel(log, shared) }
    val vm2 = labViewModel(store2) { LabViewModel(log, shared) }
    val thread = vm1.viewModelScope.async { Thread.currentThread().name }.await()
    log += "vm1.viewModelScope 의 Job = 주입한 scope 의 Job ${vm1.viewModelScope.coroutineContext.job === shared.coroutineContext.job}"
    log += "launch 가 돈 스레드 ${threadFamily(thread)}"
    log += "— store1.clear() (vm1 만) —"
    store1.clear()
    log += "vm2.viewModelScope.isActive=${vm2.viewModelScope.isActive} · 주입 scope.isActive=${shared.isActive}"
    val late = vm2.viewModelScope.async { "실행됨" }
    log += "vm2 에서 새로 띄운 async — ${if (late.isCancelled) "시작도 못 하고 취소" else "살아 있음"}"
    store2.clear()
    return ClearRun(ClearScenario.SHARED_SCOPE, log.toList())
}
