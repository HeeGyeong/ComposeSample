package com.example.composesample.presentation.example.component.data.room3

import android.content.Context
import android.database.SQLException
import androidx.room3.Room
import androidx.room3.executeSQL
import androidx.room3.useReaderConnection
import androidx.room3.withWriteTransaction
import androidx.sqlite.SQLiteDriver
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import com.example.composesample.presentation.example.component.data.room.DocFtsEntity
import com.example.composesample.presentation.example.component.data.room.FtsSearchDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class LabDriver(val label: String, val create: () -> SQLiteDriver) {
    FRAMEWORK("AndroidSQLiteDriver", { AndroidSQLiteDriver() }),
    BUNDLED("BundledSQLiteDriver", { BundledSQLiteDriver() })
}

/** @param fts5 · trigram 가상 테이블을 실제로 만들어 본 결과("됨" 또는 예외 메시지) */
data class DriverReport(
    val driver: LabDriver,
    val sqliteVersion: String,
    val fts4: String,
    val fts5: String,
    val trigram: String,
    val roomOpen: String
)

data class LabDoc(val id: Long, val title: String, val body: String)

val labDocs = listOf(
    LabDoc(1, "코루틴 기초", "kotlin 의 suspend 함수로 데이터베이스를 검색한다"),
    LabDoc(2, "Compose 검색창", "입력한 검색어를 상태로 받는다"),
    LabDoc(3, "room-ktx 인덱스", "단일 인덱스와 복합 인덱스를 비교한다"),
    LabDoc(4, "전문검색", "가상 테이블은 역색인을 쓴다"),
    LabDoc(5, "Kotlin Kotlin", "kotlin 만 여러 번 나오는 글"),
    LabDoc(6, "KotlinX", "직렬화 라이브러리")
)

/** 검색어는 네 검색에 그대로 넘긴다. LIKE 에만 FTS 문법(* 와 큰따옴표)을 뗀 글자를 넘긴다 */
val labQueries = listOf("kotlin", "kotl*", "otl", "검색", "검색*", "검색어", "room-ktx", "\"room-ktx\"")

data class SearchRow(val query: String, val like: String, val fts4: String, val fts5: String, val trigram: String)

data class TransactionRow(val label: String, val result: String, val rowsAfter: Int)

const val LAB_OK = "됨"

/** SQLite 오류는 이 예제가 보여 줄 결과라 문구로 바꾼다. 다른 예외는 그대로 던진다 */
private inline fun sqlResult(block: () -> String): String = try {
    block()
} catch (e: SQLException) {
    "${e.javaClass.simpleName}: ${e.message}"
}

/** 드라이버마다 SQLite 버전과 FTS 모듈 유무, 그리고 @Fts5 가 있는 Room DB 가 열리는지 */
suspend fun inspectDriver(context: Context, driver: LabDriver): DriverReport = withContext(Dispatchers.IO) {
    val connection = driver.create().open(":memory:")
    val raw = try {
        val version = connection.prepare("SELECT sqlite_version()").use { it.step(); it.getText(0) }
        fun createTable(sql: String) = sqlResult { connection.execSQL(sql); LAB_OK }
        DriverReport(
            driver = driver,
            sqliteVersion = version,
            fts4 = createTable("CREATE VIRTUAL TABLE t4 USING fts4(body)"),
            fts5 = createTable("CREATE VIRTUAL TABLE t5 USING fts5(body)"),
            trigram = createTable("CREATE VIRTUAL TABLE t3 USING fts5(body, tokenize = 'trigram')"),
            roomOpen = ""
        )
    } finally {
        connection.close()
    }
    val db = Room3SearchDatabase.create(context, driver.create())
    try {
        raw.copy(roomOpen = sqlResult { db.searchDao().searchLike("x"); LAB_OK })
    } finally {
        db.close()
    }
}

/** 같은 문서 6개를 Room 2.8.5(@Fts4)와 Room 3(@Fts5 두 가지)에 넣고 같은 검색어로 찾는다 */
suspend fun runSearches(context: Context): List<SearchRow> {
    val room2 = FtsSearchDatabase.create(context)
    val room3 = Room3SearchDatabase.create(context, BundledSQLiteDriver())
    try {
        room2.docFtsDao().insertAll(labDocs.map { DocFtsEntity(it.id, it.title, it.body) })
        val dao = room3.searchDao()
        dao.insertDocs(labDocs.map { Room3Doc(it.id, it.title, it.body) })
        dao.insertWords(labDocs.map { Room3DocWords(it.id, it.title, it.body) })
        dao.insertTrigrams(labDocs.map { Room3DocTrigram(it.id, it.title, it.body) })
        return labQueries.map { query ->
            SearchRow(
                query = query,
                like = dao.searchLike(query.filter { it != '*' && it != '"' }).toString(),
                fts4 = sqlResult { room2.docFtsDao().searchMatch(query, labDocs.size).map { it.id }.toString() },
                fts5 = sqlResult { dao.searchWords(query).toString() },
                trigram = sqlResult { dao.searchTrigram(query).toString() }
            )
        }
    } finally {
        room2.close()
        room3.close()
    }
}

private class LabRollback : RuntimeException("일부러 던짐")

/** 파일 DB 로 트랜잭션 · 읽기 연결 · @Upsert 를 돌린다. 매 줄은 1행(id 1, a@x)만 있는 상태에서 시작한다 */
suspend fun runTransactions(context: Context, driver: LabDriver): List<TransactionRow> {
    val appContext = context.applicationContext
    appContext.deleteDatabase(Room3AccountDatabase.FILE_NAME)
    val db = Room3AccountDatabase.create(appContext, driver.create())
    val dao = db.accountDao()

    suspend fun row(label: String, block: suspend () -> String): TransactionRow {
        dao.clear()
        dao.insert(Room3Account(1, "a@x", "처음"))
        return TransactionRow(label, block(), dao.count())
    }

    try {
        return listOf(
            row("① withWriteTransaction 안에서 예외") {
                try {
                    db.withWriteTransaction {
                        dao.insert(Room3Account(2, "b@x", "둘째"))
                        throw LabRollback()
                    }
                } catch (e: LabRollback) {
                    "예외가 밖으로 나옴"
                }
            },
            row("② rollback(값)") {
                db.withWriteTransaction<String> {
                    dao.insert(Room3Account(2, "b@x", "둘째"))
                    rollback("값을 돌려주고 되돌림")
                }
            },
            row("③ 안에서 withContext(IO) 로 DAO 호출 뒤 rollback") {
                db.withWriteTransaction<String> {
                    withContext(Dispatchers.IO) { dao.insert(Room3Account(2, "b@x", "둘째")) }
                    rollback("안에서 센 행 ${dao.count()}")
                }
            },
            row("④ useReaderConnection 에서 INSERT") {
                sqlResult {
                    db.useReaderConnection { it.executeSQL("INSERT INTO account VALUES (2, 'b@x', '둘째')") }
                    LAB_OK
                }
            },
            row("⑤ useReaderConnection + usePrepared 로 집계") {
                db.useReaderConnection { connection ->
                    connection.usePrepared("SELECT COUNT(*), MAX(email) FROM account") {
                        it.step()
                        "${it.getLong(0)}행 · ${it.getText(1)}"
                    }
                }
            },
            row("⑥ @Upsert — 같은 id") {
                dao.upsert(Room3Account(1, "a@x", "바뀜"))
                dao.all().joinToString { "${it.id}=${it.name}" }
            },
            row("⑦ @Upsert — 새 id, 이미 있는 email") {
                sqlResult {
                    dao.upsert(Room3Account(2, "a@x", "바뀜"))
                    dao.all().joinToString { "${it.id}=${it.name}" }
                }
            },
            row("⑧ ⑦ 과 같은데 Long 반환") {
                sqlResult { "반환 ${dao.upsertReturningId(Room3Account(2, "a@x", "바뀜"))}" }
            },
            row("⑨ suspend 아닌 DAO — 메인 스레드에서") {
                withContext(Dispatchers.Main) {
                    try {
                        "${dao.countBlocking()}행"
                    } catch (e: IllegalStateException) {
                        "${e.javaClass.simpleName}: ${e.message}"
                    }
                }
            },
            row("⑩ suspend 아닌 DAO — IO 스레드에서") {
                withContext(Dispatchers.IO) { "${dao.countBlocking()}행" }
            },
            row("⑪ 조회에 없는 열 — 생성자 기본값") {
                dao.briefs().joinToString { "${it.id} · ${it.badge}" }
            }
        )
    } finally {
        db.close()
        appContext.deleteDatabase(Room3AccountDatabase.FILE_NAME)
    }
}

/** setDriver 를 빠뜨린 DB 로 쿼리까지 해 본다 — build() 만으로는 아무 일도 일어나지 않는다 */
suspend fun queryWithoutDriver(context: Context): String {
    val db = Room.inMemoryDatabaseBuilder<Room3AccountDatabase>(context.applicationContext).build()
    return try {
        db.useReaderConnection { connection ->
            connection.usePrepared("SELECT sqlite_version()") { it.step(); "열림 · SQLite ${it.getText(0)}" }
        }
    } catch (e: IllegalArgumentException) {
        "${e.javaClass.simpleName}: ${e.message}"
    } catch (e: IllegalStateException) {
        "${e.javaClass.simpleName}: ${e.message}"
    } finally {
        db.close()
    }
}
