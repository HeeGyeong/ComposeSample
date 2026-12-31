package com.example.composesample.presentation.example.component.architecture.development.language.platformtype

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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.composesample.BuildConfig
import com.example.composesample.presentation.MainHeader
import com.example.composesample.util.boldMarkup

/**
 * Java 플랫폼 타입 예제(#209) — 주석 없는 Java 가 돌려준 null 이 Kotlin 의 null 안전을 어디까지 지나가나.
 * - 1번: 같은 null 을 받는 방법 6가지 — Kotlin 2.5.0 이 넣는 검사 · 실제로 터진 곳 · 메시지
 * - 2번: androidx.annotation 주석을 단 판 — 컴파일러 진단(단독 컴파일러 실측) · 거짓 @NonNull
 * - 3번: release(이 앱은 R8 꺼짐)와 R8 을 켰을 때 — 같은 소스를 R8 9.5.29 로 따로 줄여 에뮬 ART 에서 돌린 결과
 * - Java 쪽 소스: JavaProfileSource.java · AnnotatedProfileSource.java (app 모듈의 첫 .java 소스)
 * - 실행부는 PlatformTypeLab.kt(Android API 없음), 참고 자료(URL/핵심 개념)는 같은 폴더의 exampleGuide.kt
 */
@Composable
fun PlatformTypeExampleUI(onBackEvent: () -> Unit) {
    // 1 · 2번 카드가 같이 쓰는 입력 — 미가입이면 Java 가 null 을 돌려준다
    var registered by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        MainHeader(
            title = "Java 플랫폼 타입 (String!)",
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
            OverviewCard(registered = registered, onRegisteredChange = { registered = it })
            PlainJavaCard(registered = registered)
            AnnotatedJavaCard(registered = registered)
            ReleaseCard()
            ChecklistCard()
        }
    }
}

@Composable
private fun OverviewCard(registered: Boolean, onRegisteredChange: (Boolean) -> Unit) {
    SectionCard(title = "String! — Kotlin 이 null 여부를 모르는 타입") {
        BodyText(
            "Java 메서드에 nullability 주석이 없으면 Kotlin 은 반환 타입을 **String!**(플랫폼 타입)로 본다. " +
                "String 으로도 String? 로도 받을 수 있고, Kotlin 은 **받는 쪽이 정한 대로 믿는다**. " +
                "검사는 non-null 을 요구하는 자리에만 생기므로, 같은 null 이 받는 방법에 따라 다른 곳 · 다른 메시지로 터진다."
        )
        CodeBlock(
            "// Java — 주석 없음\n" +
                "public static String nickname(boolean registered) {\n" +
                "    return registered ? \"kotlin\" : null;   // 미가입이면 null\n" +
                "}\n\n" +
                "// Kotlin 이 보는 타입\n" +
                "JavaProfileSource.nickname(registered)   // String!"
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(text = "1 · 2번 카드의 입력", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF37474F))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = !registered,
                onClick = { onRegisteredChange(false) },
                label = { Text("미가입 사용자(별명 null)", fontSize = 12.sp) }
            )
            FilterChip(
                selected = registered,
                onClick = { onRegisteredChange(true) },
                label = { Text("가입 사용자", fontSize = 12.sp) }
            )
        }
        CaptionText("가입 사용자로 바꾸면 아홉 줄 모두 값이 나온다 — 테스트 데이터가 늘 가입 사용자면 이 버그는 숨는다.")
    }
}

@Composable
private fun PlainJavaCard(registered: Boolean) {
    var runs by remember { mutableStateOf<List<CaseRun>>(emptyList()) }
    var ranWith by remember { mutableStateOf<Boolean?>(null) }

    SectionCard(title = "1. 주석 없는 Java — 같은 null, 받는 방법 6가지") {
        BodyText(
            "Kotlin 2.5.0 이 각 자리에 넣은 검사는 바이트코드(javap)로 확인한 것이다. " +
                "**② 만 Kotlin 검사가 없다** — null 이 들어온 함수가 아닌, 쓰는 함수에서 VM 이 던진다."
        )
        DemoButton(text = "6가지 실행", color = Color(0xFF1565C0)) {
            runs = runGroup(CaseGroup.PLAIN_JAVA, registered)
            ranWith = registered
        }
        RunInputLine(ranWith)
        runs.forEach { CaseBlock(it) }
        Spacer(modifier = Modifier.height(4.dp))
        CaptionText(
            "③ 의 메시지가 비는 이유: String! 변수를 넘기면 부르는 쪽에 Intrinsics.checkNotNull(값) 하나만 생긴다(식 이름을 싣지 않음). " +
                "badge 입구의 checkNotNullParameter 는 Java 가 부를 때(⑥) · 람다 입구(⑤)에서만 실제로 터진다."
        )
    }
}

@Composable
private fun AnnotatedJavaCard(registered: Boolean) {
    var runs by remember { mutableStateOf<List<CaseRun>>(emptyList()) }
    var ranWith by remember { mutableStateOf<Boolean?>(null) }

    SectionCard(title = "2. 주석을 단 Java — 컴파일러가 막는 것, 거짓 주석") {
        BodyText(
            "@Nullable · @NonNull 을 달면 플랫폼 타입이 아니라 String? · String 이 된다. " +
                "Kotlin 2.5.0 은 androidx.annotation 과 JSpecify 를 **경고가 아니라 오류**로 다룬다(단독 컴파일러 실측)."
        )
        Spacer(modifier = Modifier.height(4.dp))
        TableRow("코드", "Kotlin 2.5.0 진단", isHeader = true)
        TableRow("val a: String = nickname()\n// @Nullable(androidx)", "error: initializer type mismatch: expected 'String', actual 'String?'.")
        TableRow("nickname().length\n// @Nullable(androidx)", "error: unsafe call on receiver of nullable type 'String?'. Consider using a safe call '?.' or non-null asserted call '!!.'.")
        TableRow("val b: String = nickname()\n// JSpecify @NullMarked + @Nullable", "error: 위와 같은 initializer type mismatch — JSpecify 도 오류")
        TableRow("displayName() ?: \"손님\"\n// @NonNull(androidx · JSpecify)", "warning: elvis operator (?:) always returns the left operand of non-nullable type 'String'.")
        TableRow("displayName()?.length\n// @NonNull(androidx)", "warning: unnecessary safe call on a receiver of non-null type 'String'.")
        TableRow("nickname().length · ?: \"손님\"\n// 주석 없음", "진단 없음 — 둘 다 통과")
        Spacer(modifier = Modifier.height(8.dp))
        BodyText("주석은 검사가 아니라 약속이다. AnnotatedProfileSource.displayName 은 @NonNull 인데 미가입이면 null 을 돌려준다.")
        DemoButton(text = "3가지 실행", color = Color(0xFF6A1B9A)) {
            runs = runGroup(CaseGroup.ANNOTATED_JAVA, registered)
            ranWith = registered
        }
        RunInputLine(ranWith)
        runs.forEach { CaseBlock(it) }
        Spacer(modifier = Modifier.height(4.dp))
        CaptionText(
            "⑧: @NonNull 이면 타입을 적지 않아도 받는 줄에 검사가 생긴다 — 주석 없는 ② 와 달리 들어온 곳에서 터진다. " +
                "⑨: 컴파일러는 '항상 왼쪽' 이라 경고하지만 바이트코드에 null 비교와 폴백이 남아 '손님' 이 나온다(경고를 믿고 ?: 를 지우면 그때부터 NPE)."
        )
    }
}

@Composable
private fun ReleaseCard() {
    SectionCard(title = "3. release 와 R8 — 메시지는 어디까지 남나") {
        ResultRow("이 빌드", if (BuildConfig.DEBUG) "debug" else "release")
        ResultRow("R8", "꺼짐 — 이 앱 release 는 minifyEnabled false")
        Spacer(modifier = Modifier.height(4.dp))
        BodyText(
            "이 앱 release 는 R8 을 돌리지 않아 1 · 2번 결과가 debug 와 같다(Pixel_8_API_36 에뮬 실측). " +
                "R8 을 켜면 어떻게 되는지는 같은 소스(PlatformTypeLab.kt + Java 둘)를 AGP 9.5.3 안의 R8 9.5.29 · " +
                "proguard-android-optimize.txt 로 따로 줄여 에뮬 ART(dalvikvm)에서 돌렸다."
        )
        Spacer(modifier = Modifier.height(4.dp))
        TableRow("시나리오", "R8 판의 메시지", isHeader = true)
        TableRow("①③④⑤⑥⑧", "Attempt to invoke virtual method 'java.lang.Class java.lang.Object.getClass()' on a null object reference")
        TableRow("②", "그대로 — 원래 VM 메시지(String.length())")
        TableRow("⑦⑨", "그대로 — '손님'")
        TableRow("터진 곳", "c.b:30 처럼 이름이 바뀌고 한 메서드로 합쳐짐 → mapping.txt 로 retrace 하면 ProfileRepository.declaredNickname(PlatformTypeLab.kt:116) 까지 돌아온다")
        Spacer(modifier = Modifier.height(4.dp))
        CaptionText(
            "R8 이 Intrinsics.checkNotNull* 호출을 모두 Object.getClass() 로 바꾼다(줄인 dex 에 Intrinsics 0). " +
                "위치는 mapping.txt 로 되찾지만 'nickname(...)' · 'parameter it' 같은 **어떤 값이었는지는 영영 사라진다**. " +
                "입력을 상수 false 로 박았을 때는 R8 이 '언제나 null' 을 알아채 검사 자리를 throw null 로 접어 메시지조차 없었다."
        )
    }
}

@Composable
private fun ChecklistCard() {
    SectionCard(title = "정리") {
        PitfallRow("Java 반환값은 받는 줄에서 타입을 정한다", "String? 로 받으면 처리를 컴파일러가 강제하고, String 으로 받으면 그 줄에서 'nickname(...) must not be null' 로 바로 터진다.")
        PitfallRow("반환 타입을 추론에 맡긴 함수가 String! 을 퍼뜨린다", "fun inferredNickname() = javaCall() 은 경고 없이 String! 을 돌려준다 — 공개 함수는 반환 타입을 적는다.")
        PitfallRow("컬렉션 원소는 검사되지 않는다", "List<String> 으로 받아도 목록만 검사된다. null 원소는 쓰는 곳(⑤ 는 람다 입구)까지 간다.")
        PitfallRow("Java 쪽에 주석을 단다 — 다만 약속일 뿐", "androidx · JSpecify 모두 Kotlin 2.5 에서 오류 수준. 거짓 @NonNull 은 받는 줄에서 터지고, ?: 는 경고와 달리 동작한다.")
        PitfallRow("R8 을 켜면 메시지가 사라진다", "크래시 리포트에는 getClass() NPE 만 남는다 — 빌드마다 mapping.txt 를 보관해 위치라도 되찾는다.")
    }
}

/** 마지막 실행이 어떤 입력이었는지 — 칩을 바꾼 뒤 다시 누르지 않으면 결과와 입력이 어긋난다 */
@Composable
private fun RunInputLine(ranWith: Boolean?) {
    if (ranWith == null) return
    CaptionText("마지막 실행 입력: " + if (ranWith) "가입 사용자" else "미가입 사용자(별명 null)")
}

@Composable
private fun CaseBlock(run: CaseRun) {
    Column(modifier = Modifier.padding(top = 10.dp)) {
        Text(text = run.case.label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF37474F))
        CodeBlock(run.case.code)
        ResultRow("넣은 검사", run.case.insertedCheck)
        if (run.exception == null) {
            ResultRow("결과", run.value.orEmpty())
        } else {
            ResultRow("들어온 곳", run.case.enteredIn)
            // 들어온 함수와 다른 함수에서 터지면 빨간색 — 스택만 보고는 null 의 출처를 찾기 어렵다
            ResultRow("터진 곳", run.failedIn ?: "(이 패키지 밖)", alert = run.failedIn != run.case.enteredIn)
            ResultRow("예외", run.exception)
            ResultRow("메시지", run.message?.withoutLabPackage() ?: "(메시지 없음)", alert = run.message == null)
        }
    }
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
            modifier = Modifier.width(72.dp),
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
