package com.example.composesample.presentation.example.component.system.ai.appfunctions

import android.os.Build
import androidx.appfunctions.AppFunctionManager
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.composesample.presentation.MainHeader
import com.example.composesample.util.boldMarkup
import org.koin.compose.viewmodel.koinViewModel

/**
 * AppFunctions — 앱 기능을 에이전트용 함수로 노출 · 검색 · 실행(#169)
 * - `@AppFunctionServiceEntryPoint` 추상 서비스에 `@AppFunctionDeclaration` 함수를 두면 KSP 가 구체 서비스 · 스키마 XML · ID 상수를 만들고,
 *   플랫폼(Android 16+)이 그 XML 로 함수를 색인한다. 에이전트(EXECUTE_APP_FUNCTIONS 권한)는 검색 · 실행한다.
 * - 이 화면은 에이전트 없이 **같은 앱이 자기 함수를 검색 · 실행**한다 — 자기 패키지는 권한이 필요 없다.
 * - 참고 자료(URL/핵심 개념)는 상위 폴더 system/ai 의 exampleGuide.kt "AppFunctions" 절.
 */
@Composable
fun AppFunctionsExampleUI(onBackEvent: () -> Unit) {
    val viewModel: AppFunctionsViewModel = koinViewModel()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        MainHeader(title = "AppFunctions", onBackIconClicked = onBackEvent)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item { SupportCard(viewModel) }
            item { DeclareCard() }
            if (viewModel.supported) {
                item { SearchCard(viewModel) }
                item { ExecuteCard(viewModel) }
                item { EnableCard(viewModel) }
            }
            item { ExternalCallerCard() }
            item { PitfallCard() }
        }
    }
}

// ==================== 1. 조건 ====================

@Composable
private fun SupportCard(viewModel: AppFunctionsViewModel) {
    AfCard("1. 이 기기에서 쓸 수 있나") {
        AfBody(
            "AppFunctions 는 앱이 기기 안의 MCP 서버처럼 '도구'를 내놓는 Android 16 플랫폼 API 다. 지원 여부는 앱이 따로 재지 않는다 — " +
                "`AppFunctionManager.getInstance(context)` 가 **지원하면 인스턴스, 아니면 null** 을 준다."
        )
        Spacer(modifier = Modifier.height(8.dp))
        AfResult("SDK_INT", "${Build.VERSION.SDK_INT}")
        AfResult("getInstance", if (viewModel.supported) "인스턴스" else "null")
        AfResult("경로", viewModel.supportPath)
        Spacer(modifier = Modifier.height(8.dp))
        AfTable(
            "조건" to "getInstance(1.0.0 소스)",
            "API 34 미만" to "null(AppSearch 없음)",
            "API 34 · 35" to "기기에 com.android.extensions.appfunctions 가 있을 때만",
            "API 36" to "플랫폼 + AppSearch 로 읽기",
            "API 37+" to "플랫폼으로 읽기",
            "업무 프로필 사용자" to "늘 null",
        )
    }
}

// ==================== 2. 선언 ====================

@Composable
private fun DeclareCard() {
    AfCard("2. 선언 — 추상 서비스 하나 + 매니페스트") {
        AfCode(
            "@RequiresApi(36)\n" +
                "@AppFunctionServiceEntryPoint(\n" +
                "    serviceName = \"SampleNoteAppFunctionService\",\n" +
                "    appFunctionXmlFileName = \"sample_note_app_functions\",\n" +
                ")\n" +
                "abstract class BaseSampleNoteAppFunctionService : AppFunctionService() {\n" +
                "    /** 메모를 하나 만든다. @param title … */\n" +
                "    @AppFunctionDeclaration(isDescribedByKDoc = true)\n" +
                "    suspend fun createNote(title: String, content: String?): Note\n" +
                "    @AppFunctionDeclaration(isDescribedByKDoc = true)\n" +
                "    fun listNotes(limit: Int = 3): List<Note>\n" +
                "    @AppFunctionDeclaration(isDescribedByKDoc = true, isEnabled = false)\n" +
                "    fun deleteAllNotes(): Int\n" +
                "}"
        )
        AfCode(
            "<service android:name=\".…appfunctions.SampleNoteAppFunctionService\"\n" +
                "    android:permission=\"android.permission.BIND_APP_FUNCTION_SERVICE\"\n" +
                "    android:exported=\"true\" tools:targetApi=\"36\">\n" +
                "    <property android:name=\"android.app.appfunctions.schema\" android:value=\"app_functions_schema.xsd\" />\n" +
                "    <property android:name=\"android.app.appfunctions.v2\" android:value=\"sample_note_app_functions.xml\" />\n" +
                "    <intent-filter><action android:name=\"android.app.appfunctions.AppFunctionService\" /></intent-filter>\n" +
                "</service>"
        )
        AfBody(
            "KSP(appfunctions-compiler)가 만드는 것(1.0.0 실측): 구체 서비스 `SampleNoteAppFunctionService`(실행 스코프 " +
                "`Dispatchers.Main`) · 그 **companion 의 함수 ID 상수** `FUNCTION_ID_CREATE_NOTE` 등(문서 예시의 `…Ids` 클래스는 없다) · " +
                "inventory · 직렬화기 `\$NoteFactory` · assets 의 `sample_note_app_functions.xml`. " +
                "`isDescribedByKDoc = true` 면 **KDoc 이 그대로 XML 의 description** 이 된다."
        )
        AfTable(
            "생성 XML" to "isRequired · 기타",
            "createNote(title)" to "required",
            "createNote(content: String?)" to "**nullable 인데도 required** — 기본값이 없으면 생략 가능이 아니다",
            "listNotes(limit = 3)" to "기본값이 있어 required = false",
            "deleteAllNotes" to "enabledByDefault = false(isEnabled = false)",
        )
        Spacer(modifier = Modifier.height(6.dp))
        AfCaption(
            "Android 16 초기 AppSearch 모듈은 v2 XML 을 색인하지 않는다 — KSP 인자 `appfunctions:generateV1Xml=true` 로 " +
                "`sample_note_app_functions-v1.xml` 도 만들고 서비스에 `android.app.appfunctions` 속성으로 걸어야 플랫폼이 이 함수들을 색인했다(3번 카드)."
        )
    }
}

// ==================== 3. 검색 ====================

@Composable
private fun SearchCard(viewModel: AppFunctionsViewModel) {
    val functions by viewModel.functions.collectAsStateWithLifecycle()
    val info by viewModel.searchInfo.collectAsStateWithLifecycle()

    AfCard("3. 검색(SDK) — 자기 패키지는 권한 없이") {
        AfBody(
            "`searchAppFunctions(AppFunctionSearchSpec(packageNames = setOf(packageName)))` — 다른 앱의 함수를 찾으려면 " +
                "EXECUTE_APP_FUNCTIONS(에이전트용 권한)가 필요하지만 **자기 패키지는 권한 없이** 된다. 다만 Jetpack 1.0.0 은 " +
                "AppSearch 에 **v2 형식**으로 색인된 메타데이터만 읽는다 — 기기의 AppSearch 모듈이 v2 XML 을 색인해야 결과가 나온다."
        )
        Spacer(modifier = Modifier.height(4.dp))
        AfCaption(
            "Pixel 8 API 36 에뮬(AppSearch 모듈 360527520) 실측: v2 XML 만 두면 플랫폼 색인 0, v1 XML 을 더하면 플랫폼은 네 함수를 " +
                "옛 형식으로 색인하지만(dumpsys app_function) SDK 검색은 **0개** — 라이브러리가 그 형식을 거른다. 4번 카드의 플랫폼 경로로 실행한다."
        )
        Spacer(modifier = Modifier.height(6.dp))
        AfButton("검색", Color(0xFF3949AB)) { viewModel.search() }
        info?.let { AfCaption("결과: $it") }
        functions.forEach { row ->
            Spacer(modifier = Modifier.height(6.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFE8EAF6), RoundedCornerShape(6.dp))
                    .padding(8.dp)
            ) {
                Text(text = AppFunctionsLab.shortName(row.id), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1A237E))
                Text(text = row.id, fontSize = 9.sp, fontFamily = FontFamily.Monospace, color = Color(0xFF616161))
                Text(text = "설명: " + row.description.replace("\n", " "), fontSize = 10.sp, color = Color(0xFF424242), lineHeight = 14.sp)
                Text(text = "매개변수: ${row.parameters}", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = Color(0xFF424242))
                Text(
                    text = "켜짐: " + when (row.enabledNow) { true -> "예"; false -> "아니오"; null -> "-" },
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    color = if (row.enabledNow == false) Color(0xFFC62828) else Color(0xFF2E7D32)
                )
            }
        }
    }
}

// ==================== 4. 실행 ====================

@Composable
private fun ExecuteCard(viewModel: AppFunctionsViewModel) {
    val logs by viewModel.logs.collectAsStateWithLifecycle()
    val calls by viewModel.calls.collectAsStateWithLifecycle()
    val notes by viewModel.notes.collectAsStateWithLifecycle()

    AfCard("4. 실행 — SDK 경로와 플랫폼 경로") {
        AfBody(
            "**SDK** — 검색으로 받은 매개변수 메타데이터로 `AppFunctionData.Builder(parameters, components)` 를 만들고 " +
                "`AppFunctionManager.executeAppFunction` 을 부른다. 실행 전에 메타데이터를 다시 조회하므로 v2 색인이 없으면 '함수 없음'이다."
        )
        Spacer(modifier = Modifier.height(6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            AfButton("SDK 메모 만들기", Color(0xFF3949AB)) { viewModel.sdkCreateNote("장보기", "우유 · 빵") }
            AfButton("SDK failUnexpectedly", Color(0xFF3949AB)) { viewModel.sdkExecuteNoArgs("failUnexpectedly") }
        }
        Spacer(modifier = Modifier.height(8.dp))
        AfBody(
            "**플랫폼** — `android.app.appfunctions.AppFunctionManager`(API 36)는 함수 ID 와 매개변수 문서(GenericDocument)만으로 " +
                "실행한다. 자기 패키지는 권한 없이 되고, 실행을 받는 생성 서비스는 메타데이터를 앱 안 inventory 에서 읽는다."
        )
        Spacer(modifier = Modifier.height(6.dp))
        if (viewModel.platformAvailable) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                AfButton("메모 만들기", Color(0xFF00897B)) { viewModel.platformCreateNote("장보기", "우유 · 빵") }
                AfButton("빈 제목으로", Color(0xFF6D4C41)) { viewModel.platformCreateNote("   ", null) }
                AfButton("listNotes(limit 생략)", Color(0xFF00897B)) { viewModel.platformListOmittingLimit() }
                AfButton("listNotes(limit = 1)", Color(0xFF00897B)) { viewModel.platformListWithLimit(1) }
                AfButton("예상 못 한 오류", Color(0xFFC62828)) { viewModel.platformNoArgs("failUnexpectedly") }
                AfButton("처음으로", Color(0xFF546E7A)) { viewModel.resetNotes() }
            }
        } else {
            AfCaption("플랫폼 경로는 API 36 부터 — 이 기기 SDK ${Build.VERSION.SDK_INT}")
        }
        AfSubTitle("호출자가 받은 결과")
        if (logs.isEmpty()) AfCaption("아직 없음")
        logs.forEach { log ->
            Text(
                text = (if (log.success) "✅ " else "❌ ") + "[${log.path}] ${log.call} → ${log.outcome}  (${log.elapsedMs}ms)",
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                color = if (log.success) Color(0xFF1B5E20) else Color(0xFFB71C1C),
                lineHeight = 14.sp
            )
        }
        AfSubTitle("함수 쪽에서 본 호출(스레드 · 도착한 값)")
        calls.forEach { call ->
            Text(
                text = "${call.function}(${call.arguments}) @ ${call.thread}",
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                color = Color(0xFF424242),
                lineHeight = 14.sp
            )
        }
        AfSubTitle("저장소의 메모 ${notes.size}개")
        notes.forEach { Text(text = AppFunctionsLab.noteLine(it), fontSize = 11.sp, color = Color(0xFF37474F)) }
    }
}

// ==================== 5. 켜고 끄기 ====================

@Composable
private fun EnableCard(viewModel: AppFunctionsViewModel) {
    val deleteState by viewModel.deleteState.collectAsStateWithLifecycle()

    AfCard("5. 실행 중에 켜고 끄기") {
        AfBody(
            "`deleteAllNotes` 는 `isEnabled = false` 로 선언해 기본으로 꺼져 있다. 앱이 조건(로그인 · 요금제 등)을 확인한 뒤 " +
                "`setAppFunctionEnabled(id, APP_FUNCTION_STATE_ENABLED)` 로 켠다. DEFAULT 는 선언값으로 돌아간다."
        )
        Spacer(modifier = Modifier.height(6.dp))
        if (viewModel.platformAvailable) {
            AfResult("지금 상태", deleteState ?: "읽기 전")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                AfButton("상태 읽기", Color(0xFF546E7A)) { viewModel.refreshDeleteState() }
                AfButton("deleteAllNotes 실행", Color(0xFF6A1B9A)) { viewModel.platformNoArgs("deleteAllNotes") }
                AfButton("ENABLED", Color(0xFF2E7D32)) { viewModel.platformSetDeleteEnabled(AppFunctionManager.APP_FUNCTION_STATE_ENABLED) }
                AfButton("DISABLED", Color(0xFFC62828)) { viewModel.platformSetDeleteEnabled(AppFunctionManager.APP_FUNCTION_STATE_DISABLED) }
                AfButton("DEFAULT", Color(0xFF546E7A)) { viewModel.platformSetDeleteEnabled(AppFunctionManager.APP_FUNCTION_STATE_DEFAULT) }
            }
            AfCaption("실행 결과는 4번 카드의 '호출자가 받은 결과'에 쌓인다.")
        } else {
            AfCaption("API 36 부터")
        }
    }
}

// ==================== 6. 바깥 호출자 ====================

@Composable
private fun ExternalCallerCard() {
    AfCard("6. 색인 확인 — 셸에서") {
        AfBody(
            "공식 문서의 `adb shell cmd app_function list-app-functions` · `execute-app-function` 은 더 새 플랫폼용이다 — " +
                "Pixel 8 API 36 에뮬(BE2A.250530)은 \"No shell command implementation.\" 으로 답한다. 이 이미지에서는 dumpsys 로 " +
                "플랫폼이 무엇을 색인했는지 본다."
        )
        AfCode(
            "adb shell dumpsys app_function\n" +
                "# AppFunctionMetadata for: …BaseSampleNoteAppFunctionService#createNote\n" +
                "#   Static Metadata: { enabledByDefault, functionId, packageName … }\n" +
                "#   Runtime Metadata: { … }"
        )
    }
}

// ==================== 7. 함정 ====================

@Composable
private fun PitfallCard() {
    AfCard("7. 걸리는 것들") {
        AfPitfall(
            "Kotlin 기본값은 적용되지 않는다",
            "호출자가 생략한 매개변수는 기본값이 아니라 0 · null · false · 빈 목록으로 도착한다. `limit: Int = 3` 도 생략하면 0 — " +
                "함수 본문에서 기본값을 다시 정한다(4번 카드의 '함수 쪽에서 본 호출')."
        )
        AfPitfall(
            "함수는 메인 스레드에서 돈다 — suspend 여도",
            "생성 서비스의 실행 스코프가 Dispatchers.Main 이라 createNote(suspend) · listNotes 모두 `@ main` 이었다(4번 카드). " +
                "디스크 · 네트워크는 withContext(Dispatchers.IO) 로 넘긴다."
        )
        AfPitfall(
            "정해진 예외를 던진다",
            "AppFunctionInvalidArgumentException 등 AppFunctionException 하위 클래스는 그대로 호출자에게 간다. 그 밖의 예외는 " +
                "AppFunctionAppUnknownException 으로 바뀌어 원래 메시지만 실려 간다 — 에이전트는 실패 종류를 알 수 없다."
        )
        AfPitfall(
            "SDK 가 읽으려면 기기 AppSearch 가 v2 를 색인해야 한다",
            "Jetpack 1.0.0 의 검색 · 실행은 v2 메타데이터 문서만 쓴다. AppSearch 모듈이 오래된 기기(이 에뮬 360527520)에서는 검색 0개 · 실행 " +
                "AppFunctionFunctionNotFoundException. 플랫폼 API(API 36)로 ID 실행하면 생성 서비스는 앱 안 inventory 로 돌아 결과가 온다."
        )
        AfPitfall(
            "debug 핫 리로드가 생성 직렬화기를 깨뜨렸다",
            "HotSwan 이 KSP 가 만든 `\$NoteFactory` 를 재작성하면 반환값 직렬화가 null 이 돼, 함수는 돌았는데 호출자는 " +
                "AppFunctionAppUnknownException(\"Something went wrong when executing an app function\")을 받았다. 생성 직렬화기 · inventory 를 " +
                "app/build.gradle 의 hotSwanCompiler exclude 로 뺐다(release 는 처음부터 정상)."
        )
        AfPitfall(
            "KDoc 이 곧 에이전트 설명이다",
            "isDescribedByKDoc = true 면 KDoc 문장이 메타데이터 설명이 된다. 사람이 읽는 주석이 아니라 모델이 함수를 고르는 근거가 된다."
        )
    }
}

// ==================== 공통 요소 ====================

@Composable
private fun AfCard(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFAFAFA))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1A237E))
            Spacer(modifier = Modifier.height(8.dp))
            content()
        }
    }
}

@Composable
private fun AfBody(text: String) {
    Text(text = text.boldMarkup(), fontSize = 13.sp, color = Color(0xFF424242), lineHeight = 19.sp)
}

@Composable
private fun AfCaption(text: String) {
    Text(text = text.boldMarkup(), fontSize = 11.sp, color = Color(0xFF757575), lineHeight = 16.sp)
}

@Composable
private fun AfSubTitle(text: String) {
    Spacer(modifier = Modifier.height(8.dp))
    Text(text = text, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF37474F))
    Spacer(modifier = Modifier.height(4.dp))
}

@Composable
private fun AfCode(text: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .background(Color(0xFF263238), RoundedCornerShape(6.dp))
            .horizontalScroll(rememberScrollState())
            .padding(10.dp)
    ) {
        Text(text = text, fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = Color(0xFFECEFF1), lineHeight = 15.sp)
    }
}

@Composable
private fun AfResult(label: String, value: String) {
    Row(modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 2.dp)) {
        Text(text = label, modifier = Modifier.width(96.dp), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF37474F))
        Text(text = value, modifier = Modifier.weight(1f), fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = Color(0xFF424242))
    }
}

@Composable
private fun AfTable(header: Pair<String, String>, vararg rows: Pair<String, String>) {
    (listOf(header) + rows).forEachIndexed { index, (first, second) ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (index == 0) Color(0xFFE8EAF6) else Color.Transparent)
                .padding(vertical = 4.dp, horizontal = 6.dp)
        ) {
            Text(
                text = first,
                modifier = Modifier.width(110.dp),
                fontSize = 11.sp,
                fontWeight = if (index == 0) FontWeight.Bold else FontWeight.Normal,
                color = Color(0xFF37474F)
            )
            Text(
                text = second,
                modifier = Modifier.weight(1f),
                fontSize = 11.sp,
                fontWeight = if (index == 0) FontWeight.Bold else FontWeight.Normal,
                color = Color(0xFF616161),
                lineHeight = 15.sp
            )
        }
    }
}

@Composable
private fun AfPitfall(title: String, description: String) {
    Column(modifier = Modifier.padding(bottom = 10.dp)) {
        Text(text = title, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF37474F))
        Spacer(modifier = Modifier.height(2.dp))
        AfCaption(description)
    }
}

@Composable
private fun AfButton(text: String, color: Color, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = color),
        shape = RoundedCornerShape(8.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(text = text, fontSize = 12.sp, color = Color.White)
    }
}
