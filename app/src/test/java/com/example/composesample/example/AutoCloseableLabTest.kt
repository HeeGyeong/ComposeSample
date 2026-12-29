package com.example.composesample.example

import com.example.composesample.presentation.example.component.architecture.lifecycle.ClearScenario
import com.example.composesample.presentation.example.component.architecture.lifecycle.runClearScenario
import com.example.composesample.presentation.example.component.architecture.lifecycle.runSharedScope
import com.example.composesample.presentation.example.component.architecture.lifecycle.threadFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Test
import kotlin.test.assertEquals

/**
 * AutoCloseable ViewModel 실측 (#207) — 화면과 같은 함수를 돌려 '무엇이 어떤 순서로 닫혔나' 를 고정한다.
 * 실제 ViewModelStore.clear() 를 부르므로 lifecycle-viewmodel 의 clear() 구현을 그대로 탄다.
 */
class AutoCloseableLabTest {

    private fun lines(scenario: ClearScenario) = runClearScenario(scenario).lines

    @Test
    fun `확장 속성은 두 번 읽어도 같은 인스턴스이고 clear 때 한 번 닫힌다`() {
        assertEquals(
            listOf(
                "create(tracker#1)",
                "두 번 읽음 — 같은 인스턴스 true",
                "— store.clear() —",
                "close(tracker#1)",
                "onCleared()",
                "tracker 닫힌 횟수 1"
            ),
            lines(ClearScenario.EXTENSION)
        )
    }

    @Test
    fun `같은 키로 다시 넣으면 이전 자원이 그 자리에서 닫힌다`() {
        assertEquals(
            listOf(
                "addCloseable(\"db\", dbA)",
                "close(dbA)",
                "addCloseable(\"db\", dbB) — 지금 꺼내면 dbB",
                "— store.clear() —",
                "close(dbB)",
                "onCleared()",
                "닫힌 횟수 dbA 1 · dbB 1"
            ),
            lines(ClearScenario.SAME_KEY)
        )
    }

    @Test
    fun `잠금 없는 확장 속성을 둘이 처음 읽으면 먼저 넣은 쪽이 쥔 자원이 닫힌다`() {
        assertEquals(
            listOf(
                "A 조회 null · B 조회 null",
                "create(tracker#1)",
                "create(tracker#2)",
                "close(tracker#1)",
                "A 가 쥔 tracker#1 닫힘 true · B 가 쥔 tracker#2 닫힘 false",
                "— store.clear() —",
                "close(tracker#2)",
                "onCleared()"
            ),
            lines(ClearScenario.RACE)
        )
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `기본 viewModelScope 는 처음 읽은 자리에서 취소되고 생성자 자원은 키 자원 다음 넣은 순서대로 닫힌다`() {
        // 기본 viewModelScope 는 Dispatchers.Main.immediate 로 만들어진다 — JVM 에는 Main 이 없어 이 테스트만 바꿔 끼운다
        Dispatchers.setMain(UnconfinedTestDispatcher())
        try {
            assertEquals(
                listOf(
                    "— store.clear() —",
                    "close(k1)",
                    "viewModelScope 취소",
                    "close(k2)",
                    "close(c1)",
                    "close(c2)",
                    "close(loose)",
                    "onCleared() — viewModelScope.isActive=false"
                ),
                lines(ClearScenario.ORDER_DEFAULT)
            )
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun `생성자로 주입한 scope 는 맨 먼저 취소된다 — Main 없이 돈다`() {
        assertEquals(
            listOf(
                "— store.clear() —",
                "주입 scope 취소",
                "close(k1)",
                "close(k2)",
                "close(c1)",
                "close(c2)",
                "onCleared() — viewModelScope.isActive=false"
            ),
            lines(ClearScenario.ORDER_INJECTED)
        )
    }

    @Test
    fun `clear 뒤에 넣은 자원은 바로 닫히고 getCloseable 은 닫힌 자원을 그대로 돌려준다`() {
        assertEquals(
            listOf(
                "— store.clear() —",
                "close(db)",
                "onCleared()",
                "close(late)",
                "close(loose)",
                "getCloseable(\"late\") = null",
                "getCloseable(\"db\") = db (닫힌 횟수 1)"
            ),
            lines(ClearScenario.AFTER_CLEAR)
        )
    }

    @Test
    fun `같은 scope 를 주입한 두 ViewModel 은 하나만 clear 해도 둘 다 멈춘다`() = runTest {
        assertEquals(
            listOf(
                "vm1.viewModelScope 의 Job = 주입한 scope 의 Job true",
                "launch 가 돈 스레드 DefaultDispatcher-worker",
                "— store1.clear() (vm1 만) —",
                "onCleared()",
                "vm2.viewModelScope.isActive=false · 주입 scope.isActive=false",
                "vm2 에서 새로 띄운 async — 시작도 못 하고 취소",
                "onCleared()"
            ),
            runSharedScope().lines
        )
    }

    @Test
    fun `스레드 이름 끝 번호와 코루틴 디버그 꼬리만 뗀다`() {
        assertEquals("DefaultDispatcher-worker", threadFamily("DefaultDispatcher-worker-12"))
        assertEquals("DefaultDispatcher-worker", threadFamily("DefaultDispatcher-worker-1 @coroutine#3"))
        assertEquals("main", threadFamily("main"))
        assertEquals("Test worker", threadFamily("Test worker"))
    }

    @Test
    fun `SHARED_SCOPE 를 동기 함수로 부르면 바로 알려 준다`() {
        val message = runCatching { runClearScenario(ClearScenario.SHARED_SCOPE) }.exceptionOrNull()?.message

        assertEquals("⑦ 은 suspend 라 runSharedScope 로 부른다", message)
    }
}
