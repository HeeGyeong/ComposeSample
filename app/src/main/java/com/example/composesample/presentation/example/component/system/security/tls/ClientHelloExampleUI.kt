package com.example.composesample.presentation.example.component.system.security.tls

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
 * TLS ClientHello 예제(#211) — 앱이 연결 첫 메시지에서 어떤 키 교환 방식을 제안하는지, 양자 내성 방식이 들어 있는지.
 * - 1번: 클라이언트 5가지의 실제 ClientHello 를 앱 안 loopback 서버로 받아 비교(외부 서버 · 인증서 불필요)
 * - 2번: 커진 ClientHello 가 조각으로 나뉘어 올 때 read() 한 번으로 끝내는 서버가 깨지는 것
 * - 3번: 2027년 일정과 점검 목록(Android 블로그 2026-12-29)
 * - 실행부는 ClientHelloLab.kt, 해석기는 ClientHelloParser.kt(Android API 없음), 참고 자료는 같은 폴더의 exampleGuide.kt
 */
@Composable
fun ClientHelloExampleUI(onBackEvent: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        MainHeader(
            title = "TLS ClientHello",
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
            CaptureCard()
            SplitCard()
            ScheduleCard()
            ChecklistCard()
        }
    }
}

@Composable
private fun OverviewCard() {
    SectionCard(title = "ClientHello — 암호화 전에 나가는 첫 메시지") {
        BodyText(
            "TLS 연결은 클라이언트가 **어떤 키 교환 방식을 쓸 수 있는지** 평문으로 알리며 시작한다. " +
                "지금 녹음한 통신을 나중에 양자 컴퓨터로 푸는 공격을 막으려면 여기에 양자 내성 방식 **X25519MLKEM768** 이 있어야 한다. " +
                "같은 앱에서도 **어느 네트워크 클라이언트를 쓰느냐**에 따라 다르다."
        )
        CodeBlock(
            "supported_groups  받아들이는 방식(앞이 우선)\n" +
                "key_share         왕복을 줄이려고 미리 보내는 공개 키\n" +
                "                  X25519 32B · X25519MLKEM768 1,216B"
        )
    }
}

@Composable
private fun CaptureCard() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var results by remember { mutableStateOf<List<CaptureResult>>(emptyList()) }
    var running by remember { mutableStateOf(false) }

    SectionCard(title = "1. 이 기기의 클라이언트가 실제로 제안하는 것") {
        BodyText("앱 안에 연 127.0.0.1 서버로 접속해 첫 메시지만 받고 끊는다. 인증서를 주지 않으므로 요청 자체는 늘 실패한다(정상).")
        Spacer(modifier = Modifier.height(8.dp))
        DemoButton(text = "ClientHello 받기", color = Color(0xFF1565C0)) {
            if (!running) {
                running = true
                scope.launch {
                    try {
                        results = TlsClient.entries.map { captureClientHello(context, it) }
                    } finally {
                        running = false
                    }
                }
            }
        }
        results.forEach { result ->
            RowTitle(result.client.label)
            val hello = result.hello
            if (hello == null) {
                ResultRow("결과", result.error.orEmpty(), alert = true)
            } else {
                ResultRow("크기", "${hello.handshakeBytes}B")
                ResultRow("그룹", hello.groups.joinToString(" → ", transform = ::groupName))
                ResultRow("미리 보낸 키", hello.keyShares.joinToString { "${groupName(it.group)} ${it.bytes}B" }.ifEmpty { "없음" })
                ResultRow("양자 내성", if (hello.offersPostQuantum) "있음" else "없음", alert = !hello.offersPostQuantum)
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        CaptionText(
            "API 36 에뮬레이터(2026-12-31)에서는 **HttpEngine 만** X25519MLKEM768 을 제안했다(1,714~1,810B, 누를 때마다 조금 다르다). HttpsURLConnection 과 OkHttp 는 둘 다 " +
                "플랫폼의 Conscrypt 를 써서 X25519 → P-256 → P-384, 512B 로 같다.\n" +
                "TrustManager 를 직접 넣은 SSLContext 도 지금은 기본값과 같은 목록이다. **TLS 1.2 만 허용**하면 key_share 가 없어 양자 내성 방식은 쓸 수 없다.\n" +
                "GREASE 는 서버가 모르는 값을 무시하는지 보려고 일부러 섞는 값이다."
        )
    }
}

@Composable
private fun SplitCard() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var results by remember { mutableStateOf<List<SplitResult>>(emptyList()) }
    var message by remember { mutableStateOf("") }
    var running by remember { mutableStateOf(false) }

    SectionCard(title = "2. 첫 메시지가 한 조각에 안 들어갈 때") {
        BodyText(
            "HttpEngine 의 첫 메시지(1,700B 이상)는 보통의 TCP 조각 하나(약 1,400B)를 넘는다. 1번에서 받은 실제 바이트를 1,400B 씩 나눠 보내 두 가지 서버로 받아 본다. " +
                "loopback 은 저절로 나뉘지 않아 **나누는 것만 흉내 낸 것**이다."
        )
        CodeBlock(
            "// ❌ 첫 조각만 보고 해석\n" +
                "val count = input.read(buffer)\n\n" +
                "// ✅ 레코드 머리의 길이만큼 끝까지\n" +
                "DataInputStream(input).readFully(body)"
        )
        DemoButton(text = "나눠 보내기", color = Color(0xFF6A1B9A)) {
            if (!running) {
                running = true
                scope.launch {
                    try {
                        val clients = listOf(TlsClient.URL_CONNECTION, TlsClient.HTTP_ENGINE)
                        results = clients.mapNotNull { runSplitExperiment(context, it) }
                        message = if (results.size < clients.size) "ClientHello 를 받지 못한 클라이언트는 뺐다(1번 카드의 이유 참고)" else ""
                    } finally {
                        running = false
                    }
                }
            }
        }
        results.forEach { result ->
            RowTitle("${result.client.label} · ${result.recordBytes}B · ${result.segments}조각")
            ResultRow("read() 1번", result.singleRead, alert = !result.singleRead.startsWith("성공"))
            ResultRow("끝까지", result.readFully, alert = !result.readFully.startsWith("성공"))
        }
        if (message.isNotEmpty()) CaptionText(message)
        Spacer(modifier = Modifier.height(6.dp))
        CaptionText(
            "512B 시절에는 우연히 되던 서버 · 방화벽 · 봇 차단 장비가 양자 내성 방식이 켜지는 날 연결을 끊을 수 있다. 앱 코드는 그대로인데 접속만 안 되는 모양이라 원인을 찾기 어렵다."
        )
    }
}

@Composable
private fun ScheduleCard() {
    SectionCard(title = "3. 예고된 변경") {
        TableRow("시기", "내용", isHeader = true)
        TableRow("이미 적용", "WebView · HttpEngine · Cronet · Chrome — X25519MLKEM768 우선(2024~2025)")
        TableRow("2027-01", "Android 12+ 지원 기기의 기본 Conscrypt 순서가 X25519MLKEM768 → P-384 → X25519 → P-256 으로. Google Play 시스템 업데이트로 배포")
        TableRow("2027-03", "ECDSA P-256 을 쓰는 공개 루트 · 중간 CA 신뢰 중단(Chrome 일정). 서버 인증서(leaf)는 계속 허용")
        Spacer(modifier = Modifier.height(6.dp))
        CaptionText("Android 블로그 2026-12-29 글의 계획이고 이 화면에서 잰 것이 아니다. 업데이트 뒤 1번을 다시 누르면 바뀌었는지 보인다.")
    }
}

@Composable
private fun ChecklistCard() {
    SectionCard(title = "정리") {
        PitfallRow("서버도 지원해야 한다", "앱이 제안해도 서버가 모르면 X25519 로 내려간다. CDN · 로드밸런서 설정을 함께 확인한다.")
        PitfallRow("키 교환 방식을 앱에 고정하지 않는다", "API 37 의 SSLParameters.setNamedGroups 처럼 목록을 직접 정하면 플랫폼의 순서 변경을 물려받지 못한다(이 예제에서는 재지 않음).")
        PitfallRow("앱에 넣은 TLS 라이브러리", "직접 넣은 BoringSSL · OpenSSL · Conscrypt 는 시스템 업데이트를 받지 못하므로 따로 올린다.")
        PitfallRow("P-256 인증서 핀", "루트 · 중간 CA 에 건 P-256 핀은 2027-03 전에 바꾸거나 없앤다. 핀 값 조회는 App Security 예제 1번.")
        PitfallRow("소켓을 직접 읽는 코드", "TCP 의 read() 한 번은 메시지 하나가 아니다. TLS 가 아니어도 길이만큼 읽는다.")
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
