package com.example.composesample.example

import com.example.composesample.presentation.example.component.architecture.lifecycle.savedstate.ContainerScenario
import com.example.composesample.presentation.example.component.architecture.lifecycle.savedstate.EncodeMode
import com.example.composesample.presentation.example.component.architecture.lifecycle.savedstate.SearchFilterV1
import com.example.composesample.presentation.example.component.architecture.lifecycle.savedstate.SortOrder
import com.example.composesample.presentation.example.component.architecture.lifecycle.savedstate.SortOrderInserted
import com.example.composesample.presentation.example.component.architecture.lifecycle.savedstate.encodeRows
import com.example.composesample.presentation.example.component.architecture.lifecycle.savedstate.runContainerScenario
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * SavedState 저장 층 예제(#208)의 측정 함수 — SavedState 가 Bundle 이라 기기에서만 돈다(JVM android.jar 스텁의 Bundle 은 동작하지 않는다).
 * given : savedstate 1.6.0-rc01 의 encodeToSavedState · SavedStateContainer · SavedStateRegistry · runtime-saveable 의 SaveableStateRegistry(container)
 * when : 화면의 1번 · 4번 카드와 같은 함수를 부른다
 * then : 기본값 생략 · enum 순번 · 미소비 보관 · restoreState(null) · 같은 키 · remove · Compose 브리지의 결과 줄이 화면과 같다
 *
 * 라이브러리가 규칙을 바꾸면(예: restoreState 가 키 없는 값은 건너뜀) 해당 테스트가 깨진다 — 그때 카드 문구 · 가이드를 함께 고친다.
 */
class SavedStateLayerLabTest {

    @Test
    fun default_config_drops_fields_equal_to_default() {
        val rows = encodeRows(SearchFilterV1(query = "kotlin", sort = SortOrder.NEWEST, onlyFavorites = true))
        val default = rows.first { it.mode == EncodeMode.DEFAULT }
        val withDefaults = rows.first { it.mode == EncodeMode.WITH_DEFAULTS }

        assertEquals("onlyFavorites=true, query=\"kotlin\"", default.stored)
        assertEquals(SortOrder.NEWEST, default.restoredV1.sort)
        // 다음 버전이 기본값을 인기순으로 바꾸면 사용자가 고른 최신순 대신 인기순이 나온다
        assertEquals(SortOrder.POPULAR, default.restoredV2.sort)

        assertEquals("onlyFavorites=true, query=\"kotlin\", sort=0", withDefaults.stored)
        assertEquals(SortOrder.NEWEST, withDefaults.restoredV2.sort)
        assertTrue("${default.bytes} < ${withDefaults.bytes}", default.bytes < withDefaults.bytes)
    }

    @Test
    fun enum_is_stored_as_ordinal_so_inserting_an_entry_shifts_the_value() {
        val rows = encodeRows(SearchFilterV1(query = "kotlin", sort = SortOrder.PRICE, onlyFavorites = true))
        rows.forEach { row ->
            assertEquals("onlyFavorites=true, query=\"kotlin\", sort=2", row.stored)
            assertEquals(SortOrder.PRICE, row.restoredV2.sort)
            // 순번 2 는 끼운 enum 에서 인기순이다
            assertEquals(SortOrderInserted.POPULAR, row.restoredInserted.sort)
        }
        // 기본값(최신순, 순번 0)을 저장하게 하면 끼운 enum 에서는 순번 0 = 관련도순
        val newest = encodeRows(SearchFilterV1(query = "kotlin", sort = SortOrder.NEWEST, onlyFavorites = true))
        assertEquals(SortOrderInserted.NEWEST, newest.first { it.mode == EncodeMode.DEFAULT }.restoredInserted.sort)
        assertEquals(SortOrderInserted.RELEVANCE, newest.first { it.mode == EncodeMode.WITH_DEFAULTS }.restoredInserted.sort)
    }

    @Test
    fun late_registration_is_restored_from_unconsumed_state() {
        assertEquals(
            listOf(
                "저장한 스냅숏: counter={value=7}, title={value=\"초안\"}",
                "restoreState 직후 keys() = [] · contains(\"counter\") = false",
                "getOrPut(\"counter\") { IntValue() } → value = 7",
                "한 번 더 getOrPut → 같은 인스턴스 true · keys() = [counter]",
            ),
            runContainerScenario(ContainerScenario.LATE_REGISTER).lines
        )
    }

    @Test
    fun unregistered_keys_pass_through_the_next_save() {
        assertEquals(
            listOf(
                "title 은 등록하지 않고 다시 저장: counter={value=8}, title={value=\"초안\"}",
                "그다음 복원에서 getOrPut(\"title\") → \"초안\"",
            ),
            runContainerScenario(ContainerScenario.PASS_THROUGH).lines
        )
    }

    @Test
    fun restore_state_reaches_every_registered_value_with_null_for_missing_keys() {
        assertEquals(
            listOf(
                "등록: counter = 5",
                "restoreState({other}) — counter 키 없음 → counter = 0",
                "다시 5 로 두고 restoreState(null) → counter = 0",
                "other 는 등록 전이라 남아 있음: getOrPut(\"other\") → 1",
            ),
            runContainerScenario(ContainerScenario.REGISTERED_RESET).lines
        )
    }

    @Test
    fun same_key_put_replaces_silently_but_registry_registration_throws() {
        // 컨테이너 put 은 조용히 바꾸고, 레지스트리 등록은 막고, 둘을 섞으면 레지스트리 조회가 ClassCastException
        assertEquals(
            listOf(
                "put 이 돌려준 이전 값 = first true (value 9)",
                "새 IntValue 는 복원되지 않음 → value = 0",
                "다시 저장: counter={value=0}, title={value=\"초안\"} — first 의 9 는 사라짐",
                "registry.registerSavedStateProvider(같은 키, 다른 provider) → " +
                    "IllegalArgumentException(\"SavedStateProvider with key 'counter' already registered\")",
                "registry.asContainer().put(같은 키, IntValue(3)) → 예외 없이 교체",
                "그 뒤 registry.getSavedStateProvider(\"counter\") → ClassCastException — IntValue.value(Int)를 provider 로 캐스팅",
            ),
            runContainerScenario(ContainerScenario.SAME_KEY).lines
        )
    }

    @Test
    fun remove_before_registration_drops_the_restored_state() {
        assertEquals(
            listOf(
                "remove(\"counter\") → null (등록된 값이 없었다)",
                "그 뒤 getOrPut(\"counter\") → value = 0 — 보관하던 복원 상태도 지워짐",
                "다시 저장: counter={value=0}, title={value=\"초안\"}",
            ),
            runContainerScenario(ContainerScenario.REMOVE_BEFORE).lines
        )
    }

    @Test
    fun compose_saveable_registry_round_trips_through_a_child_container() {
        // SaveableStateRegistry 는 자식 컨테이너에 값 하나(SaveableStateValue)를 두고 키마다 값 목록을 담는다
        assertEquals(
            listOf(
                "부모 컨테이너 저장: compose={androidx.compose.runtime.saveable.SaveableStateValue={count=[3], name=[kotlin]}}",
                "새 부모에 복원 → consumeRestored(\"count\") = 3 · consumeRestored(\"name\") = kotlin",
            ),
            runContainerScenario(ContainerScenario.COMPOSE_BRIDGE).lines
        )
    }
}
