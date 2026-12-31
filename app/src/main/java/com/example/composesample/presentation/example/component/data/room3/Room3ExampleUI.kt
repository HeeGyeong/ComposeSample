package com.example.composesample.presentation.example.component.data.room3

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.composesample.presentation.MainHeader
import com.example.composesample.util.boldMarkup
import kotlinx.coroutines.launch

/**
 * Room 3.0 예제(#210) — Room 2.8.5 예제 옆에서 달라진 점.
 * - 1번: 드라이버마다 SQLite 버전 · FTS5 모듈 유무 · @Fts5 가 있는 DB 가 열리는지
 * - 2번: 같은 문서 6개를 LIKE · FTS4(Room 2.8.5) · FTS5 두 토크나이저(Room 3)로 검색
 * - 3번: withWriteTransaction · useReaderConnection · @Upsert · suspend 가 아닌 DAO
 * - 4번: KSP 가 막는 것과 막지 않는 것(임시 DAO 로 확인한 진단)
 * - 실행부는 Room3Lab.kt, DB 선언은 Room3Database.kt, 참고 자료(URL/핵심 개념)는 같은 폴더의 exampleGuide.kt
 */
@Composable
fun Room3ExampleUI(onBackEvent: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        MainHeader(
            title = "Room 3.0",
            onBackIconClicked = onBackEvent
        )
        // 카드 수가 적고 실행 결과를 붙잡아 둬야 해서 LazyColumn 대신 Column
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            OverviewCard()
            DriverCard()
            SearchCard()
            TransactionCard()
            CompileCard()
            ChecklistCard()
        }
    }
}

@Composable
private fun OverviewCard() {
    SectionCard(title = "androidx.room3 — 2.x 와 나란히 둘 수 있는 새 패키지") {
        BodyText(
            "Room 3.0 은 패키지가 **androidx.room3** 로 바뀌어 2.x 와 한 모듈에 같이 둘 수 있다(이 앱이 그렇다). " +
                "SupportSQLite 대신 **SQLiteDriver** 위에서 돌고, 처리기는 KSP 전용이다. " +
                "대신 androidx.sqlite 는 하나뿐이라 **Room 2.8.5 와 WorkManager 도 2.7.1 로 같이 올라간다**."
        )
        CodeBlock(
            "Room.databaseBuilder<AppDatabase>(context, \"app.db\")\n" +
                "    .setDriver(BundledSQLiteDriver())   // 앱에 넣은 SQLite\n" +
                "    .build()"
        )
    }
}

@Composable
private fun DriverCard() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var reports by remember { mutableStateOf<List<DriverReport>>(emptyList()) }
    var noDriver by remember { mutableStateOf("") }

    SectionCard(title = "1. 드라이버 — @Fts5 는 어디서 열리나") {
        BodyText("드라이버마다 메모리 DB 를 열어 가상 테이블을 실제로 만들어 보고, @Fts5 엔티티가 있는 Room DB 도 열어 본다.")
        Spacer(modifier = Modifier.height(8.dp))
        DemoButton(text = "드라이버 검사", color = Color(0xFF1565C0)) {
            scope.launch {
                reports = LabDriver.entries.map { inspectDriver(context, it) }
                noDriver = queryWithoutDriver(context)
            }
        }
        reports.forEach { report ->
            RowTitle(report.driver.label)
            ResultRow("SQLite", report.sqliteVersion)
            ResultRow("fts4", report.fts4, alert = report.fts4 != LAB_OK)
            ResultRow("fts5", report.fts5, alert = report.fts5 != LAB_OK)
            ResultRow("trigram", report.trigram, alert = report.trigram != LAB_OK)
            ResultRow("Room DB", report.roomOpen, alert = report.roomOpen != LAB_OK)
        }
        if (noDriver.isNotEmpty()) {
            RowTitle("setDriver 없음")
            ResultRow("쿼리", noDriver)
        }
        Spacer(modifier = Modifier.height(6.dp))
        CaptionText(
            "**@Fts5 는 컴파일이 되지만 플랫폼 SQLite 에는 모듈이 없어 첫 쿼리에서 터진다** — FTS5 표만이 아니라 그 DB 전체가 열리지 않는다. " +
                "릴리스 노트는 드라이버가 필수라고 하지만 Android 에서는 setDriver 를 빠뜨려도 오류 없이 플랫폼 SQLite 로 열린다. " +
                "번들 드라이버의 값은 APK 크기다: 네이티브 라이브러리 4 ABI 4.9MB(arm64 하나는 1.3MB)."
        )
    }
}

@Composable
private fun SearchCard() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var rows by remember { mutableStateOf<List<SearchRow>>(emptyList()) }

    SectionCard(title = "2. 같은 문서 6개, 네 가지 검색") {
        labDocs.forEach { CaptionText("${it.id}. **${it.title}** — ${it.body}") }
        Spacer(modifier = Modifier.height(8.dp))
        DemoButton(text = "검색 실행", color = Color(0xFF2E7D32)) {
            scope.launch { rows = runSearches(context) }
        }
        rows.forEach { row ->
            RowTitle("검색어  ${row.query}")
            ResultRow("LIKE", row.like)
            ResultRow("FTS4 (2.x)", row.fts4)
            ResultRow("FTS5", row.fts5, alert = !row.fts5.startsWith("["))
            ResultRow("trigram", row.trigram, alert = !row.trigram.startsWith("["))
        }
        Spacer(modifier = Modifier.height(6.dp))
        CaptionText(
            "FTS5 는 **ORDER BY rank** 로 잘 맞는 문서가 먼저 온다(kotlin → 5번이 1번보다 앞). FTS4 에는 rank 가 없어 rowid 순이다.\n" +
                "한국어는 조사가 붙어 낱말 단위로는 '검색' 이 안 잡힌다. '검색*' 도 앞부분만 보므로 '전문검색' 은 빠진다. " +
                "**trigram** 은 낱말 중간도 찾지만 세 글자부터다 — 두 글자 '검색' 은 0건이라 LIKE 로 받쳐야 한다.\n" +
                "**room-ktx** 처럼 기호가 든 입력은 FTS5 에서 문법으로 읽혀 예외가 된다(FTS4 는 '-' 를 제외로 읽어 조용히 0건). " +
                "사용자 입력은 큰따옴표로 감싸고 안쪽 큰따옴표는 두 번 쓴다."
        )
    }
}

@Composable
private fun TransactionCard() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var driver by remember { mutableStateOf(LabDriver.BUNDLED) }
    var ranWith by remember { mutableStateOf<LabDriver?>(null) }
    var rows by remember { mutableStateOf<List<TransactionRow>>(emptyList()) }
    var running by remember { mutableStateOf(false) }

    SectionCard(title = "3. 트랜잭션 · 연결 · @Upsert") {
        CodeBlock(
            "db.withWriteTransaction {              // 2.x: withTransaction\n" +
                "    dao.insert(account)\n" +
                "    rollback(\"돌려줄 값\")              // 예외 없이 되돌리기\n" +
                "}\n" +
                "db.useReaderConnection { connection -> // 2.x: query(...).use { cursor -> }\n" +
                "    connection.usePrepared(sql) { it.step(); it.getLong(0) }\n" +
                "}"
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LabDriver.entries.forEach { entry ->
                FilterChip(
                    selected = driver == entry,
                    onClick = { driver = entry },
                    label = { Text(entry.label, fontSize = 12.sp) }
                )
            }
        }
        DemoButton(text = "11가지 실행", color = Color(0xFF6A1B9A)) {
            // 같은 파일 DB 를 지우고 다시 만들므로 겹쳐 돌리지 않는다
            if (!running) {
                running = true
                scope.launch {
                    try {
                        rows = runTransactions(context, driver)
                        ranWith = driver
                    } finally {
                        running = false
                    }
                }
            }
        }
        ranWith?.let { CaptionText("마지막 실행: **${it.label}** · 매 줄은 1행(id 1, a@x)에서 시작") }
        rows.forEach { row ->
            RowTitle(row.label)
            ResultRow("결과", row.result)
            ResultRow("남은 행", "${row.rowsAfter}")
        }
        Spacer(modifier = Modifier.height(6.dp))
        CaptionText(
            "④ **읽기 연결에 쓰기를 넣으면 드라이버마다 다르다** — 번들은 readonly 예외, 플랫폼 드라이버는 그대로 써 버린다.\n" +
                "⑦⑧ @Upsert 는 기본 키로만 갱신한다. 새 id 로 이미 있는 email 을 넣으면 3.0.3 은 **아무것도 안 바꾸고 오류도 없다**(Long 반환은 -1). " +
                "3.1.0-rc01 로 바꿔 돌리면 두 드라이버 모두 'UNIQUE constraint failed: account.email' 예외가 된다."
        )
    }
}

@Composable
private fun CompileCard() {
    SectionCard(title = "4. KSP 가 막는 것, 막지 않는 것") {
        TableRow("DAO 선언", "room3-compiler 3.0.3", isHeader = true)
        TableRow("fun count(): Int", "통과 — 생성 코드가 performBlocking. 메인 스레드면 실행 때 예외(3번 ⑨)")
        TableRow("LiveData<…>", "오류 — Not sure how to convert the query result to this function's return type …")
        TableRow("PagingSource<…>", "오류 — 같은 문구. room3-paging 의 변환기를 @DaoReturnTypeConverters 로 등록해야 한다")
        TableRow("Cursor", "오류 — 같은 문구. 2.x 는 허용")
        TableRow("조회에 없는 열 + 기본값", "통과 — 생성자 기본값을 쓴다(3번 ⑪). Room 2.8.5 는 오류")
        Spacer(modifier = Modifier.height(6.dp))
        CaptionText(
            "릴리스 노트에는 'DAO 함수는 suspend 여야 한다' 고 적혀 있지만 **Android 소스에서는 suspend 가 아닌 DAO 도 컴파일된다** — 옮길 때 컴파일러가 찾아 주지 않는다."
        )
    }
}

@Composable
private fun ChecklistCard() {
    SectionCard(title = "정리") {
        PitfallRow("@Fts5 를 쓰면 번들 드라이버", "플랫폼 SQLite 에는 FTS5 가 없었다(API 35 · 36 에뮬레이터). 컴파일도 빌더도 알려 주지 않으니 실제로 열어 보는 테스트를 둔다.")
        PitfallRow("setDriver 는 직접 적는다", "빠뜨려도 플랫폼 SQLite 로 열려서 기기마다 다른 SQLite 버전을 쓰게 된다.")
        PitfallRow("한국어 검색은 토크나이저부터", "낱말 단위는 조사 때문에, trigram 은 두 글자 이하에서 빈손이다. 짧은 검색어는 LIKE 로 받친다.")
        PitfallRow("useReaderConnection 은 읽기에만", "플랫폼 드라이버에서는 쓰기도 통과하므로 드라이버를 바꾸는 날 터진다.")
        PitfallRow("@Upsert 와 UNIQUE 인덱스", "3.0.3 의 -1 은 '저장 안 됨' 이다. 3.1 로 올리기 전에 예외를 받을 준비를 한다.")
    }
}

@Composable
private fun RowTitle(text: String) {
    Spacer(modifier = Modifier.height(8.dp))
    Text(text = text, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF212121))
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFAFAFA)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFF212121))
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun BodyText(text: String) {
    Text(text = text.boldMarkup(), fontSize = 13.sp, color = Color(0xFF424242), lineHeight = 19.sp)
}

@Composable
private fun CaptionText(text: String) {
    Text(text = text.boldMarkup(), fontSize = 11.sp, color = Color(0xFF757575), lineHeight = 16.sp)
}

/** 코드는 줄이 길어 접히면 읽기 어렵다 → 가로 스크롤로 원문 모양을 유지한다. */
@Composable
private fun CodeBlock(text: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .background(Color(0xFF263238), RoundedCornerShape(6.dp))
            .horizontalScroll(rememberScrollState())
            .padding(10.dp)
    ) {
        Text(text = text, fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = Color(0xFFECEFF1), lineHeight = 15.sp)
    }
}

@Composable
private fun TableRow(first: String, second: String, isHeader: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isHeader) Color(0xFFEEEEEE) else Color.Transparent)
            .padding(vertical = 5.dp, horizontal = 6.dp)
    ) {
        Text(
            text = first,
            modifier = Modifier.width(120.dp),
            fontSize = 11.sp,
            fontWeight = if (isHeader) FontWeight.Bold else FontWeight.Normal,
            fontFamily = if (isHeader) FontFamily.Default else FontFamily.Monospace,
            color = Color(0xFF424242)
        )
        Text(
            text = second,
            modifier = Modifier.weight(1f),
            fontSize = 11.sp,
            fontWeight = if (isHeader) FontWeight.Bold else FontWeight.Normal,
            color = Color(0xFF616161),
            lineHeight = 16.sp
        )
    }
}

@Composable
private fun ResultRow(label: String, value: String, alert: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
    ) {
        Text(
            text = label,
            modifier = Modifier.width(84.dp),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF37474F)
        )
        Text(
            text = value,
            modifier = Modifier.weight(1f),
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace,
            color = if (alert) Color(0xFFC62828) else Color(0xFF616161),
            lineHeight = 16.sp
        )
    }
}

@Composable
private fun PitfallRow(title: String, description: String) {
    Column(modifier = Modifier.padding(bottom = 10.dp)) {
        Text(text = title, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF37474F))
        Spacer(modifier = Modifier.height(2.dp))
        CaptionText(description)
    }
}

@Composable
private fun DemoButton(text: String, color: Color, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = color),
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(text = text, fontSize = 12.sp, color = Color.White)
    }
}
