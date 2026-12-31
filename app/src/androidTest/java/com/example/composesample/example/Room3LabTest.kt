package com.example.composesample.example

import androidx.test.platform.app.InstrumentationRegistry
import com.example.composesample.presentation.example.component.data.room3.LAB_OK
import com.example.composesample.presentation.example.component.data.room3.LabDriver
import com.example.composesample.presentation.example.component.data.room3.inspectDriver
import com.example.composesample.presentation.example.component.data.room3.queryWithoutDriver
import com.example.composesample.presentation.example.component.data.room3.runSearches
import com.example.composesample.presentation.example.component.data.room3.runTransactions
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Room 3.0 예제(#210)의 측정 함수 — SQLite 가 필요해 기기에서만 돈다.
 * given : room3 3.0.3 · 플랫폼 드라이버와 번들 드라이버 · 문서 6개
 * when : 화면의 1 · 2 · 3번 카드와 같은 함수를 부른다
 * then : FTS5 유무 · 검색 결과 · 트랜잭션 결과가 카드 설명과 같다
 *
 * room3 를 3.1 로 올리면 upsert 테스트가 깨진다(충돌이 예외로 바뀜) — 그때 카드 문구 · 가이드를 함께 고친다.
 */
class Room3LabTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun fts5_opens_only_with_bundled_driver() = runBlocking {
        val framework = inspectDriver(context, LabDriver.FRAMEWORK)
        assertEquals(LAB_OK, framework.fts4)
        assertTrue(framework.fts5, "no such module: fts5" in framework.fts5)
        assertTrue(framework.roomOpen, "no such module" in framework.roomOpen)

        val bundled = inspectDriver(context, LabDriver.BUNDLED)
        assertEquals(List(4) { LAB_OK }, listOf(bundled.fts4, bundled.fts5, bundled.trigram, bundled.roomOpen))
    }

    @Test
    fun missing_driver_falls_back_to_platform_sqlite() = runBlocking {
        val platform = inspectDriver(context, LabDriver.FRAMEWORK).sqliteVersion
        assertEquals("열림 · SQLite $platform", queryWithoutDriver(context))
    }

    @Test
    fun search_results_match_card() = runBlocking {
        val rows = runSearches(context).associateBy { it.query }
        fun row(query: String) = rows.getValue(query).let { listOf(it.like, it.fts4, it.fts5, it.trigram) }

        assertEquals(listOf("[1, 5, 6]", "[1, 5]", "[5, 1]", "[5, 6, 1]"), row("kotlin"))
        assertEquals(listOf("[1, 5, 6]", "[]", "[]", "[5, 6, 1]"), row("otl"))
        assertEquals(listOf("[1, 2, 4]", "[]", "[]", "[]"), row("검색"))
        assertEquals(listOf("[1, 2, 4]", "[1, 2]", "[2, 1]", "[]"), row("검색*"))
        assertEquals(listOf("[2]", "[]", "[]", "[2]"), row("검색어"))
        assertTrue("no such column: ktx" in rows.getValue("room-ktx").fts5)
        assertEquals("[]", rows.getValue("room-ktx").fts4)
        assertEquals(List(4) { "[3]" }, row("\"room-ktx\""))
    }

    @Test
    fun transactions_roll_back_and_reader_write_differs_by_driver() = runBlocking {
        val framework = runTransactions(context, LabDriver.FRAMEWORK)
        val bundled = runTransactions(context, LabDriver.BUNDLED)
        listOf(framework, bundled).forEach { rows ->
            assertEquals(listOf(1, 1, 1), rows.take(3).map { it.rowsAfter })
            assertEquals("안에서 센 행 2", rows[2].result)
            assertTrue(rows[8].result, rows[8].result.startsWith("IllegalStateException"))
            assertEquals("1행", rows[9].result)
            assertEquals("1 · 기본 배지", rows[10].result)
        }
        assertEquals(LAB_OK to 2, framework[3].result to framework[3].rowsAfter)
        assertTrue(bundled[3].result, "readonly" in bundled[3].result)
        assertEquals(1, bundled[3].rowsAfter)
    }

    @Test
    fun upsert_ignores_unique_conflict_in_3_0() = runBlocking {
        LabDriver.entries.forEach { driver ->
            val rows = runTransactions(context, driver)
            assertEquals("1=바뀜", rows[5].result)
            assertEquals("1=처음", rows[6].result)
            assertEquals("반환 -1", rows[7].result)
        }
    }
}
