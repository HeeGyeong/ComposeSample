package com.example.composesample.example

import android.os.Trace
import androidx.appstate.statestore.StateStore
import androidx.appstate.transform.testing.transformTest
import androidx.appstate.transform.transform
import com.example.composesample.presentation.example.component.architecture.pattern.appstate.ResetPolicy
import com.example.composesample.presentation.example.component.architecture.pattern.appstate.Tier
import com.example.composesample.presentation.example.component.architecture.pattern.appstate.TierKey
import com.example.composesample.presentation.example.component.architecture.pattern.appstate.runKeyIdentity
import com.example.composesample.presentation.example.component.architecture.pattern.appstate.runPersistence
import com.example.composesample.presentation.example.component.architecture.pattern.appstate.runReset
import com.example.composesample.presentation.example.component.architecture.pattern.appstate.runTierBranch
import io.mockk.every
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.AfterClass
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.nio.file.Files
import java.util.concurrent.Executors

/**
 * AppState 예제(#163)의 시나리오 — 화면이 부르는 함수를 그대로 JVM 에서 돌린다(androidx.appstate 1.0.0-alpha05).
 * given : StateStore 키 · listener 로 비우는 장바구니 · transform 분기 · syncToDataStore 파일
 * when : 키를 다시 읽고 / 사용자를 바꾸고 / 등급 · 화질을 바꾸고 / 같은 파일로 세 번 켠다
 * then : class 키는 새 칸, 비우는 조건에 따라 복원 · 손님 장바구니가 사라지거나 남의 손에 가고, 떠난 분기는 수집을 멈추며,
 *        null 은 파일에 안 남지만 기본값으로 되돌린 값은 남는다
 */
class AppStateLabTest {

    @Before
    fun mockTrace() {
        // transform · listener 는 runtime-android 컴포지션이라 android.os.Trace 를 부른다 — 단위 테스트 android.jar 엔 구현이 없다
        mockkStatic(Trace::class)
        every { Trace.beginSection(any()) } returns Unit
        every { Trace.endSection() } returns Unit
        startGlobalSnapshotManagerOnOwnThread()
    }

    @After
    fun unmockTrace() {
        unmockkStatic(Trace::class)
    }

    companion object {
        /** 전역 apply 알림 전용 스레드 — 이 클래스가 끝나면 닫는다 */
        private val globalSnapshotDispatcher = Executors.newSingleThreadExecutor { r ->
            Thread(r, "appstate-global-snapshot").apply { isDaemon = true }
        }.asCoroutineDispatcher()

        @Volatile
        private var globalSnapshotManagerStarted = false

        /**
         * transform 의 GlobalSnapshotManager 는 프로세스(JVM)에 한 번, 처음 run() 한 dispatcher 로 전역 apply 알림을 시작하고 멈추지 않는다.
         * ① transformTest 가 먼저 돌면 그 test dispatcher 에 묶여, 테스트가 끝난 뒤 같은 JVM 의 transform · listener 가 전역 쓰기를 못 본다 —
         *    JUnit 순서는 메서드 이름 해시라 이름을 바꾸자 transformTest 가 맨 앞에 와 뒤 세 테스트가 '값이 그대로' 로 실패했다(alpha02 도 같은 코드).
         * ② 그렇다고 Dispatchers.Default 로 시작해 두면 같은 JVM 에서 뒤에 도는 다른 클래스까지 전역 알림이 계속 돌아,
         *    sendApplyNotifications 를 손으로 부르며 프레임마다 쓰기를 세는 하네스(HiddenSpinnerFrameLabTest)와 다른 스레드에서 겹쳐 60 이 57 · 59 가 됐다(이 클래스 → 그 클래스 순서로 다시 돌려 재현).
         * → 이 클래스 전용 스레드로 시작하고(@Before 첫 회 — transform(scope, dispatcher) 는 run() 을 UNDISPATCHED 로 띄워 ensureStarted 가 이 호출 안에서 끝난다)
         *   클래스가 끝나면 그 스레드를 닫아 알림을 멈춘다.
         */
        private fun startGlobalSnapshotManagerOnOwnThread() {
            if (globalSnapshotManagerStarted) return
            globalSnapshotManagerStarted = true
            val scope = CoroutineScope(globalSnapshotDispatcher + SupervisorJob())
            val _ = transform(initialValue = Unit, scope = scope, dispatcher = globalSnapshotDispatcher) { }
            runBlocking { scope.coroutineContext.job.cancelAndJoin() }
        }

        @JvmStatic
        @AfterClass
        fun stopGlobalSnapshotNotifications() {
            globalSnapshotDispatcher.close()
        }
    }

    @Test
    fun class_키는_인스턴스마다_다른_칸이고_contains_는_키를_넣지_않는다() {
        val r = runKeyIdentity()
        assertEquals(3, r.objectRead)
        assertEquals(0, r.classRead)
        assertFalse(r.freshInStore)
        assertEquals("object 1 + set 한 class 인스턴스 1 + get 한 새 인스턴스 1", 3, r.keyCount)
    }

    @Test
    fun 비우는_조건에_따라_복원_장바구니와_손님_장바구니의_운명이_갈린다() = runBlocking {
        val results = ResetPolicy.entries.associateWith { runReset(it) }
        results.values.forEach { r ->
            println("reset ${r.policy} ${r.steps.joinToString { "${it.action}=${it.cart}" }} inKeys=${r.cartStillInKeys} rec=${r.recomposersWhileListening}/${r.recomposersAfter}")
        }
        fun carts(policy: ResetPolicy) = results.getValue(policy).steps.associate { it.action to it.cart }

        val every = carts(ResetPolicy.EveryChange)
        assertEquals("LaunchedEffect 는 처음에도 돌아 복원된 장바구니를 비운다", emptyList<String>(), every.getValue("시작(alice · 복원)"))
        assertEquals("손님 장바구니도 로그인에서 사라진다", emptyList<String>(), every.getValue("carol 로그인"))

        val logout = carts(ResetPolicy.LogoutOnly)
        assertEquals(listOf("복원된 상품"), logout.getValue("시작(alice · 복원)"))
        assertEquals("alice → bob 은 null 이 아니라 alice 의 장바구니가 bob 에게 간다", listOf("복원된 상품", "사과"), logout.getValue("사용자 bob"))
        assertEquals(listOf("귤"), logout.getValue("carol 로그인"))

        val left = carts(ResetPolicy.UserLeft)
        assertEquals(listOf("복원된 상품"), left.getValue("시작(alice · 복원)"))
        assertEquals(emptyList<String>(), left.getValue("사용자 bob"))
        assertEquals(emptyList<String>(), left.getValue("로그아웃"))
        assertEquals("손님 장바구니는 로그인 뒤로 넘어간다", listOf("귤"), left.getValue("carol 로그인"))

        results.values.forEach { r ->
            assertTrue("키는 지울 수 없어 비워도 keys 에 남는다", r.cartStillInKeys)
            assertEquals("listener 하나 = Recomposer 하나", 1, r.recomposersWhileListening)
            assertEquals("scope 를 닫으면 남지 않는다", 0, r.recomposersAfter)
        }
    }

    @Test
    fun transform_은_떠난_분기의_수집을_멈추고_Flow_판과_같은_값을_낸다() = runBlocking {
        val r = runTierBranch()
        r.steps.forEach { println("tier ${it.action} t='${it.transformValue}' f='${it.flowValue}' tc=${it.transformCollectors} fc=${it.flowCollectors} runs=${it.transformRuns} tms=${it.transformMillis} fms=${it.flowMillis}") }
        println("thread ${r.transformThread}")
        r.steps.forEach { assertEquals(it.action, it.flowValue, it.transformValue) }
        val byAction = r.steps.associateBy { it.action }
        assertEquals(0, byAction.getValue("시작(Free)").transformCollectors)
        assertEquals(1, byAction.getValue("Premium 으로").transformCollectors)
        assertEquals(1, byAction.getValue("Premium 으로").flowCollectors)
        assertEquals("Free 로 바뀌면 분기가 빠지며 수집 취소", 0, byAction.getValue("Free 로").transformCollectors)
        assertEquals(0, byAction.getValue("Free 로").flowCollectors)
        assertEquals("Free 인 채 화질이 바뀌어도 transform 은 다시 돌지 않는다", 0, byAction.getValue("Free 인 채 화질 SD").transformRuns)
        assertTrue(r.transformThread, r.transformThread.startsWith("DefaultDispatcher"))
    }

    @Test
    fun null_은_파일에_안_남고_기본값으로_되돌린_값은_남는다() = runBlocking {
        val dir = Files.createTempDirectory("appstate").toFile()
        try {
            val r = runPersistence(dir)
            r.steps.forEach { println("persist ${it.label}: ${it.detail}") }
            println("file ${r.fileAfterFirstRun}")
            val steps = r.steps.associateBy { it.label }
            val afterFirst = steps.getValue("1회차 로그아웃(null) · 장바구니 기본값").detail
            assertTrue(afterFirst, afterFirst.contains("프로필 민지 그대로"))
            assertTrue(afterFirst, afterFirst.contains("빈 목록이 쓰임"))
            val restore = steps.getValue("2회차 복원").detail
            assertTrue(restore, restore.contains("프로필 민지"))
            assertTrue(restore, restore.contains("장바구니 []"))
            assertTrue("복원이 앞선 쓰기를 덮는다", steps.getValue("3회차 복원 전 쓰기").detail.contains("저장소 'dark'"))
            assertEquals("저장 이름은 PersistToDataStore.name", setOf("theme", "profile", "saved_cart"), r.keyNames.toSet())
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun transformTest_로_프레임을_손으로_민다() = transformTest {
        val store = StateStore()
        // transform-testing 의 TransformTestScope.TransformScope() — transform 본체(alpha05)에는 이 팩토리가 없고 RunnableTransformScope() 를 쓴다
        val scope = TransformScope()
        val policy = scope.launchTransform("") {
            if (store[TierKey].value == Tier.Premium) "광고 없음" else "광고 + 저화질"
        }
        backgroundScope.launch(testDispatcher) { scope.run() }
        advance()
        assertEquals("광고 + 저화질", policy.value)
        store[TierKey] = Tier.Premium
        assertEquals("advance 전에는 그대로", "광고 + 저화질", policy.value)
        advance()
        assertEquals("광고 없음", policy.value)
    }
}
