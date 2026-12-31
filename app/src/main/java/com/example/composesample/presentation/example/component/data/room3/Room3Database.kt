package com.example.composesample.presentation.example.component.data.room3

import android.content.Context
import androidx.room3.ColumnInfo
import androidx.room3.Dao
import androidx.room3.Database
import androidx.room3.Entity
import androidx.room3.Fts5
import androidx.room3.FtsOptions
import androidx.room3.Index
import androidx.room3.Insert
import androidx.room3.PrimaryKey
import androidx.room3.Query
import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.room3.Upsert
import androidx.sqlite.SQLiteDriver

// Room 3.0 은 패키지가 androidx.room3 라 같은 모듈의 Room 2.x(data/room/) 와 이름이 겹치지 않는다.

/** 일반 테이블 — LIKE 검색 대상 */
@Entity(tableName = "doc")
data class Room3Doc(
    @PrimaryKey val id: Long,
    val title: String,
    val body: String
)

/** FTS5, 기본 토크나이저 unicode61 — 공백 · 기호로 나눈 낱말 단위 */
@Fts5
@Entity(tableName = "doc_words")
data class Room3DocWords(
    @PrimaryKey @ColumnInfo(name = "rowid") val rowid: Long,
    val title: String,
    val body: String
)

/** FTS5, trigram 토크나이저 — 연속한 세 글자 단위라 낱말 중간도 찾는다. Room 2.x 의 FtsOptions 에는 없다 */
@Fts5(tokenizer = FtsOptions.TOKENIZER_TRIGRAM)
@Entity(tableName = "doc_trigram")
data class Room3DocTrigram(
    @PrimaryKey @ColumnInfo(name = "rowid") val rowid: Long,
    val title: String,
    val body: String
)

/** Room 3 의 DAO 함수는 suspend 이거나 Flow 같은 반응형 타입을 돌려줘야 한다. */
@Dao
interface Room3SearchDao {
    @Insert
    suspend fun insertDocs(items: List<Room3Doc>)

    @Insert
    suspend fun insertWords(items: List<Room3DocWords>)

    @Insert
    suspend fun insertTrigrams(items: List<Room3DocTrigram>)

    @Query("SELECT id FROM doc WHERE title LIKE '%' || :text || '%' OR body LIKE '%' || :text || '%' ORDER BY id")
    suspend fun searchLike(text: String): List<Long>

    // rank = FTS5 의 숨은 열(기본 bm25) — 작을수록 잘 맞는 문서. FTS4 에는 없다
    @Query("SELECT rowid FROM doc_words WHERE doc_words MATCH :query ORDER BY rank, rowid")
    suspend fun searchWords(query: String): List<Long>

    @Query("SELECT rowid FROM doc_trigram WHERE doc_trigram MATCH :query ORDER BY rank, rowid")
    suspend fun searchTrigram(query: String): List<Long>
}

@Database(
    entities = [Room3Doc::class, Room3DocWords::class, Room3DocTrigram::class],
    version = 1,
    exportSchema = false
)
abstract class Room3SearchDatabase : RoomDatabase() {
    abstract fun searchDao(): Room3SearchDao

    companion object {
        // 드라이버를 빠뜨려도 Android 에서는 플랫폼 SQLite 로 조용히 열린다(queryWithoutDriver) → FTS5 가 필요하면 꼭 번들 드라이버를 넣는다
        fun create(context: Context, driver: SQLiteDriver): Room3SearchDatabase =
            Room.inMemoryDatabaseBuilder<Room3SearchDatabase>(context.applicationContext)
                .setDriver(driver)
                .build()
    }
}

/** 이메일에 UNIQUE 보조 인덱스 — @Upsert 가 '기본 키가 아닌' 충돌을 어떻게 다루는지 본다 */
@Entity(tableName = "account", indices = [Index(value = ["email"], unique = true)])
data class Room3Account(
    @PrimaryKey val id: Long,
    val email: String,
    val name: String
)

/** 조회 결과에 없는 열은 생성자 기본값으로 채워진다 — Room 2.8.5 는 같은 선언을 컴파일 오류로 막는다 */
data class Room3AccountBrief(val id: Long, val badge: String = "기본 배지")

@Dao
interface Room3AccountDao {
    @Insert
    suspend fun insert(account: Room3Account)

    @Upsert
    suspend fun upsert(account: Room3Account)

    @Upsert
    suspend fun upsertReturningId(account: Room3Account): Long

    @Query("SELECT COUNT(*) FROM account")
    suspend fun count(): Int

    // suspend 가 아니어도 Android 소스에서는 컴파일된다(생성 코드가 performBlocking). 메인 스레드 검사는 실행할 때 한다
    @Query("SELECT COUNT(*) FROM account")
    fun countBlocking(): Int

    @Query("SELECT id FROM account")
    suspend fun briefs(): List<Room3AccountBrief>

    @Query("SELECT * FROM account ORDER BY id")
    suspend fun all(): List<Room3Account>

    @Query("DELETE FROM account")
    suspend fun clear()
}

@Database(entities = [Room3Account::class], version = 1, exportSchema = false)
abstract class Room3AccountDatabase : RoomDatabase() {
    abstract fun accountDao(): Room3AccountDao

    companion object {
        const val FILE_NAME = "room3_account_lab.db"

        // 파일 DB — 읽기 연결과 쓰기 연결이 따로 있어야 useReaderConnection 의 성질이 보인다(in-memory 는 연결 하나)
        fun create(context: Context, driver: SQLiteDriver): Room3AccountDatabase =
            Room.databaseBuilder<Room3AccountDatabase>(context.applicationContext, FILE_NAME)
                .setDriver(driver)
                .build()
    }
}
