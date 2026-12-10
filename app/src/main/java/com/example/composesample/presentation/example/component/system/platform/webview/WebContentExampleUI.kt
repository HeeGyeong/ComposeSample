package com.example.composesample.presentation.example.component.system.platform.webview

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.view.ViewGroup
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.web.WebContent
import androidx.web.WebContentView
import com.example.composesample.presentation.MainHeader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.koin.androidx.compose.koinViewModel
import java.lang.ref.WeakReference
import kotlin.coroutines.resume

/**
 * androidx.web WebContent 예제(#170) — 화면보다 오래 사는 웹 세션
 *
 * WebContent 는 웹 엔진 세션(페이지 · JS 메모리 · 폼 · 설정 · 클라이언트)을 View · Activity 밖에 두고, WebContentView 를
 * 붙였다 뗀다. 카드 1 은 이 기기 WebView 가 기능을 광고하는지, 카드 2 는 액티비티를 다시 만들 때 일반 WebView 와 무엇이 다른지,
 * 카드 3 은 AndroidView 의 factory · onRelease 에서 지켜야 할 순서와 금지된 호출을 실제로 불러 본다.
 * 페이지는 전부 앱에 들어 있는 로컬 HTML(WebContentLab.pageHtml), 세션은 예제 ViewModel(WebContentViewModel)이 가진다.
 *
 * 카드 사이를 오가도 WebView 가 다시 만들어지지 않도록 LazyColumn 대신 스크롤 Column 을 쓴다(WebViewBridge 예제와 같은 이유).
 */
@Composable
fun WebContentExampleUI(
    onBackEvent: () -> Unit
) {
    val viewModel: WebContentViewModel = koinViewModel()
    val activity = LocalActivity.current
    // 이 예제가 본 액티비티를 약하게 기록 — 3번 카드가 GC 뒤 살아 있는 수로 누수를 본다
    LaunchedEffect(activity) { activity?.let(LiveActivities::track) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        MainHeader(
            title = "WebContent Example",
            onBackIconClicked = onBackEvent
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            FeatureCard(viewModel)
            RecreateCard(viewModel)
            AttachRulesCard(viewModel)
        }
    }
}

// ==================== 1. 기능 판정 ====================

@Composable
private fun FeatureCard(viewModel: WebContentViewModel) {
    val webViewPackage = remember { currentWebViewPackage() }
    val debuggable = Build.TYPE == "eng" || Build.TYPE == "userdebug"
    var directCall by remember { mutableStateOf("—") }
    SectionCard(
        title = "🔎 이 기기 WebView 가 WebContent 를 광고하는가",
        description = "WebContent 는 앱에 들어 있는 코드가 아니라 기기의 WebView APK 가 구현한다. 라이브러리는 WebView 가 광고하는 " +
            "기능 이름 목록에서 자기가 아는 이름을 찾고, 없으면 WebContent() 에서 UnsupportedOperationException 을 던진다. " +
            "그래서 같은 앱이라도 기기의 WebView 버전에 따라 되거나 안 된다.",
        containerColor = Color(0xFFE3F2FD)
    ) {
        InfoLine("WebView", webViewPackage)
        InfoLine("빌드 유형", Build.TYPE + if (debuggable) " — ':dev' 기능도 인정" else " — ':dev' 기능은 무시")
        InfoLine("WEB_CONTENT", viewModel.webContentSupported.toString())
        // alpha01 의 WebFeature.WEB_SURFACE 는 @RestrictTo(LIBRARY_GROUP) — 앱이 부르면 lint RestrictedApi 오류라 묻지 않는다
        InfoLine("WEB_SURFACE", "alpha01 에서는 라이브러리 내부용 — 앱이 물을 수 없다(alpha02 에서 공개)")
        Spacer(modifier = Modifier.height(8.dp))
        DemoButton("검사 없이 WebContent() 부르기", Color(0xFF1565C0)) { directCall = callWebContentWithoutCheck() }
        SmallLabel("결과: $directCall")
        Spacer(modifier = Modifier.height(8.dp))
        CodeBox(
            """
            // 판마다 WebView 에 묻는 이름이 다르다 (WebFeature.isFeatureSupported)
            // alpha01: WEB_CONTENT     → "WEB_CONTENT"     (이 앱)
            //          WEB_SURFACE     → "WEB_SURFACE"     (@RestrictTo — 라이브러리 내부용)
            // alpha02: WEB_CONTENT     → "WEB_CONTENT_V2"  (다시 붙일 때 감싼 리소스 컨텍스트 유지)
            //          WEB_SURFACE     → "WEB_SURFACE_V2"  (공개 — WebSurface 컴포저블과 함께)
            if (WebFeature.isFeatureSupported(WebFeature.WEB_CONTENT)) {
                val content = WebContent()   // 미지원이면 UnsupportedOperationException
            }
            """.trimIndent()
        )
        Spacer(modifier = Modifier.height(8.dp))
        NoteBox(
            "실측(2026-12-10): SM-A725F(Android 14) · Pixel 8 API 36 에뮬 모두 WebView 158.0.8127.92(정식) → WEB_CONTENT " +
                "true, 검사 없이 부르기 = 만들어짐. 에뮬의 WebView 업데이트를 지워 시스템 기본 133.0.6943.137 로 " +
                "돌리면 false 이고, 검사 없이 부르면 UnsupportedOperationException('This method is not supported by the " +
                "current WebView APK')."
        )
        Spacer(modifier = Modifier.height(6.dp))
        NoteBox(
            "158 의 기능 목록(WebView APK 바이트코드)에는 'WEB_CONTENT' · 'WEB_SURFACE' 만 있고 V2 이름이 없다. alpha02 는 " +
                "'버그 수정이 들어간 더 새 WebView' 를 요구하도록 V2 를 물어(릴리스 노트) 같은 158 에서 false 가 된다 — 그래서 이 앱은 " +
                "alpha01 에 둔다. WebSurface 컴포저블(web-compose)도 alpha02 전용이라 아래 카드는 AndroidView 로 붙인다."
        )
    }
}

/**
 * API 26 미만은 현재 WebView 패키지를 묻는 공개 API 가 없다.
 * lint 는 WebViewCompat 을 권하지만 그것은 androidx.webkit 직접 의존이 필요하다(이 앱은 런타임 전이로만 가짐) — API 26 가드로 대신한다.
 */
@SuppressLint("WebViewApiAvailability")
private fun currentWebViewPackage(): String =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        WebView.getCurrentWebViewPackage()?.let { "${it.packageName} ${it.versionName}" } ?: "알 수 없음"
    } else {
        "API 26 미만 — 알 수 없음"
    }

// 미지원 기기에서 어떤 예외가 나는지 보이려고 일부러 isFeatureSupported 검사 없이 부른다
@SuppressLint("RequiresFeature")
private fun callWebContentWithoutCheck(): String = try {
    WebContent().close()
    "만들어짐 — 바로 close()"
} catch (e: UnsupportedOperationException) {
    "UnsupportedOperationException: ${e.message}"
}

// ==================== 2. 재생성 비교 ====================

@Composable
private fun RecreateCard(viewModel: WebContentViewModel) {
    val activity = LocalActivity.current
    val scope = rememberCoroutineScope()
    val plainSlot = remember { ViewSlot() }
    val contentSlot = remember { ViewSlot() }
    // 재생성 전에 읽은 상태(JSON) — rememberSaveable 이라 새 액티비티에서도 남는다
    var beforePlain by rememberSaveable { mutableStateOf<String?>(null) }
    var beforeContent by rememberSaveable { mutableStateOf<String?>(null) }
    var plainLoadsAtRecreate by rememberSaveable { mutableIntStateOf(-1) }
    var plainNow by remember { mutableStateOf<String?>(null) }
    var contentNow by remember { mutableStateOf<String?>(null) }
    var carryOver by remember { mutableStateOf("— (처음 붙인 뷰)") }

    suspend fun readBoth() {
        plainNow = plainSlot.view?.evaluate(WebContentLab.READ_SCRIPT)
        contentNow = contentSlot.view?.evaluate(WebContentLab.READ_SCRIPT)
    }

    // 다시 만든 뒤: 새 A 가 로드를 마치면 둘 다 읽는다(B 는 다시 로드하지 않으므로 기다릴 것이 없다)
    LaunchedEffect(Unit) {
        if (plainLoadsAtRecreate >= 0) {
            withTimeoutOrNull(10_000) {
                snapshotFlow { viewModel.plainLoads }.first { it > plainLoadsAtRecreate }
            }
            delay(300)
            readBoth()
            plainLoadsAtRecreate = -1
        }
    }

    SectionCard(
        title = "♻️ 액티비티를 다시 만들면 — 일반 WebView vs WebContent",
        description = "이 앱의 예제 화면은 회전을 configChanges 로 직접 처리해 다시 만들어지지 않는다. 다크 모드 · 언어처럼 그 밖의 " +
            "설정이 바뀌면 액티비티가 다시 만들어진다 — 여기서는 기기 설정을 건드리지 않고 recreate() 로 같은 경로를 만든다. " +
            "A 는 컴포지션이 WebView 를 가져 새 액티비티에서 새로 만들고, B 는 예제 ViewModel 이 가진 WebContent 에 새 " +
            "WebContentView 를 붙인다.",
        containerColor = Color(0xFFE8F5E9)
    ) {
        SubTitle("A. 일반 WebView — 컴포지션이 가진다")
        PlainPane(viewModel.plainClient, plainSlot)
        SmallLabel("로드 ${viewModel.plainLoads}번 · 지금: ${WebContentLab.describe(WebContentLab.parseState(plainNow))}")
        Spacer(modifier = Modifier.height(10.dp))
        SubTitle(
            if (viewModel.recreateContent != null) "B. WebContentView — WebContent 를 예제 ViewModel 이 가진다"
            else "B. 미지원 기기 — WebContentView 를 일반 WebView 로(세션 없음)"
        )
        SessionPane(
            content = viewModel.recreateContent,
            title = "B. WebContentView",
            client = viewModel.contentClient,
            slot = contentSlot,
            onReattached = { carryOver = it }
        )
        SmallLabel("로드 ${viewModel.contentLoads}번 · 지금: ${WebContentLab.describe(WebContentLab.parseState(contentNow))}")
        SmallLabel("B 를 다시 붙인 뷰: $carryOver")
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DemoButton("상태 만들기", Color(0xFF2E7D32)) {
                scope.launch {
                    plainNow = plainSlot.view?.evaluate(WebContentLab.MAKE_SCRIPT)
                    contentNow = contentSlot.view?.evaluate(WebContentLab.MAKE_SCRIPT)
                }
            }
            DemoButton("상태 읽기", Color(0xFF2E7D32)) { scope.launch { readBoth() } }
            DemoButton("액티비티 다시 만들기", Color(0xFFC62828)) {
                scope.launch {
                    // 지금 상태를 저장해 두고 다시 만든다 — 새 액티비티의 이 카드가 같은 값을 읽어 비교한다
                    beforePlain = plainSlot.view?.evaluate(WebContentLab.READ_SCRIPT)
                    beforeContent = contentSlot.view?.evaluate(WebContentLab.READ_SCRIPT)
                    plainLoadsAtRecreate = viewModel.plainLoads
                    activity?.recreate()
                }
            }
        }
        if (beforePlain != null || beforeContent != null) {
            Spacer(modifier = Modifier.height(8.dp))
            SubTitle("다시 만들기 전 → 지금")
            CompareLines("A", beforePlain, plainNow)
            CompareLines("B", beforeContent, contentNow)
        }
        Spacer(modifier = Modifier.height(8.dp))
        NoteBox(
            "실측(A72 · Pixel 8 API 36 에뮬, WebView 158, debug · release 같음): 상태를 만든 뒤 다시 만들면 A 는 새 페이지" +
                "(id 바뀜 · 로드 2번 · 카운터 0 · 입력 빈칸 · scrollY 0), B 는 같은 페이지(id 그대로 · 로드 1번 · 카운터 3 · 입력 · " +
                "scrollY 600). 1초 타이머 틱이 페이지 나이와 같다(85/85 · 135/135) — 다시 만드는 동안에도 JS 가 멈추지 않는다. " +
                "WebView 133(미지원)에서는 B 도 일반 WebView 라 A 처럼 다시 로드된다."
        )
        Spacer(modifier = Modifier.height(6.dp))
        NoteBox(
            "B 의 새 뷰에는 설정 · 클라이언트를 다시 넣지 않았는데 JS 켜짐 true · WebViewClient 같은 객체 — 세션이 들고 간다. " +
                "그래서 클라이언트는 액티비티를 붙잡지 않는 객체로 ViewModel 에 둔다. view.scrollY 는 CSS 600px × 밀도(에뮬 2.625 → " +
                "1575 · A72 2.8125 → 1688). factory 에 들어오는 context 는 액티비티 그대로가 아니라 WebView APK 의 래퍼" +
                "(난독화 이름 yy2 → BlogExampleActivity)이고, 뷰는 그 context 로 만들어야 한다(문서)."
        )
    }
}

@Composable
private fun CompareLines(label: String, before: String?, now: String?) {
    val b = WebContentLab.parseState(before)
    val n = WebContentLab.parseState(now)
    val verdict = when (WebContentLab.verdict(b, n)) {
        WebContentLab.Verdict.KEPT -> "같은 페이지 — JS 메모리 · 폼 · 스크롤이 그대로"
        WebContentLab.Verdict.RELOADED -> "다시 로드 — 상태를 잃음"
        WebContentLab.Verdict.UNKNOWN -> "비교 못 함(읽기 전이거나 실패)"
    }
    InfoLine(label, verdict)
    SmallLabel("전: ${WebContentLab.describe(b)}")
    SmallLabel("뒤: ${WebContentLab.describe(n)}")
}

// ==================== 3. 붙이고 떼는 규칙 ====================

private enum class ReleaseMode(val label: String) {
    REMOVE_THEN_DETACH("부모에서 뗀 뒤 detach (원문)"),
    DETACH_ONLY("바로 detach"),
    SKIP("detach 안 함")
}

private enum class LoadMode(val label: String) {
    GUARD("url 이 없을 때만 로드 (원문)"),
    ALWAYS("붙일 때마다 로드")
}

@Composable
private fun AttachRulesCard(viewModel: WebContentViewModel) {
    val content = viewModel.ruleContent
    val activity = LocalActivity.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val slot = remember { ViewSlot() }
    // detach 하지 않았거나 실패해 세션에 남은 뷰 — 복구 버튼이 부모에서 뗀다(카드 컴포지션 수명이라 재생성 너머로 붙잡지 않는다)
    val leftover = remember { ViewSlot() }
    // 재생성 너머로 남긴다 — 숨긴 채 액티비티를 다시 만들어야 detach 를 빼먹은 누수가 보인다
    var shown by rememberSaveable { mutableStateOf(true) }
    var releaseMode by rememberSaveable { mutableStateOf(ReleaseMode.REMOVE_THEN_DETACH) }
    var loadMode by rememberSaveable { mutableStateOf(LoadMode.GUARD) }
    var stateNow by remember { mutableStateOf<String?>(null) }

    SectionCard(
        title = "🔌 붙이고 떼는 규칙 — factory · onRelease",
        description = "AndroidView 의 factory 에서 attach 하고 onRelease 에서 뗀다. 원문(11월 Compose 블로그 · Nav Singh)은 " +
            "onRelease 에서 뷰를 부모에서 먼저 뗀 뒤 detach() 하고, factory 가 다시 돌 때 이미 페이지가 있으면 로드하지 말라고 " +
            "한다. 칩으로 그 둘을 빼 보고 '숨기기 → 보이기' 로 떼었다 붙인다. 아래 버튼 셋은 금지된 호출을 직접 불러 예외를 기록한다.",
        containerColor = Color(0xFFFFF3E0)
    ) {
        if (content == null) {
            NoteBox("이 기기 WebView 는 WEB_CONTENT 를 광고하지 않아 세션을 만들 수 없다 — 이 카드는 지원 기기에서만 동작한다(1번 카드).")
            return@SectionCard
        }
        SubTitle("onRelease 에서")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ReleaseMode.entries.forEach { mode ->
                FilterChip(selected = releaseMode == mode, onClick = { releaseMode = mode }, label = { Text(mode.label, fontSize = 11.sp) })
            }
        }
        SubTitle("factory 에서")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            LoadMode.entries.forEach { mode ->
                FilterChip(selected = loadMode == mode, onClick = { loadMode = mode }, label = { Text(mode.label, fontSize = 11.sp) })
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        if (shown) {
            RulePane(
                content = content,
                viewModel = viewModel,
                slot = slot,
                leftover = leftover,
                releaseMode = { releaseMode },
                loadMode = { loadMode }
            )
        } else {
            Box(
                modifier = Modifier.webPane().background(Color(0xFFECEFF1)),
                contentAlignment = Alignment.Center
            ) {
                Text("숨김 — 세션은 ViewModel 의 WebContent 에 남아 있다", fontSize = 12.sp, color = Color(0xFF546E7A))
            }
        }
        SmallLabel("로드 ${viewModel.ruleLoads}번 · 지금: ${WebContentLab.describe(WebContentLab.parseState(stateNow))}")
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DemoButton(if (shown) "숨기기" else "보이기", Color(0xFFE65100)) { shown = !shown }
            DemoButton("상태 만들기", Color(0xFFE65100)) {
                scope.launch { stateNow = slot.view?.evaluate(WebContentLab.MAKE_SCRIPT) }
            }
            DemoButton("상태 읽기", Color(0xFFE65100)) {
                scope.launch { stateNow = slot.view?.evaluate(WebContentLab.READ_SCRIPT) }
            }
        }
        SubTitle("누수 확인 — 숨긴 채 다시 만들고 GC 뒤 세기")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DemoButton("액티비티 다시 만들기", Color(0xFF4E342E)) { activity?.recreate() }
            DemoButton("GC 뒤 살아 있는 액티비티 세기", Color(0xFF4E342E)) {
                scope.launch {
                    val alive = withContext(Dispatchers.Default) { LiveActivities.countAfterGc() }
                    viewModel.logRule("GC 뒤 살아 있는 액티비티 ${alive}개(지금 것 포함) · 숨김 ${!shown} · ${releaseMode.label}")
                }
            }
        }
        SubTitle("금지된 호출")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DemoButton("붙은 채로 다시 attach", Color(0xFF6D4C41)) {
                val host = activity
                if (!shown || slot.view == null || host == null) {
                    viewModel.logRule("먼저 '보이기' — 붙은 뷰가 있어야 한다")
                } else {
                    viewModel.logRule(
                        tryAttach("붙은 채 attach") { content.attach(host, ::WebContentView) }
                    )
                }
            }
            DemoButton("applicationContext 로 attach", Color(0xFF6D4C41)) {
                viewModel.logRule(
                    tryAttach("앱 컨텍스트 attach") { content.attach(context.applicationContext, ::WebContentView) }
                )
            }
            DemoButton("닫은 WebContent 에 attach", Color(0xFF6D4C41)) {
                val host = activity
                val closed = viewModel.newClosedContent()
                if (closed != null && host != null) {
                    viewModel.logRule(tryAttach("닫은 세션 attach") { closed.attach(host, ::WebContentView) })
                }
            }
            DemoButton("남은 뷰 떼고 detach", Color(0xFF6D4C41)) {
                val view = leftover.view
                (view?.parent as? ViewGroup)?.removeView(view)
                leftover.view = null
                viewModel.logRule(
                    try {
                        content.detach()
                        "복구: 남은 뷰 ${if (view == null) "없음" else "부모에서 뗌"} → detach 성공"
                    } catch (e: IllegalStateException) {
                        "복구 실패 → IllegalStateException: ${e.message}"
                    }
                )
            }
        }
        if (viewModel.ruleLog.isNotEmpty()) {
            SubTitle("기록 (최신이 위)")
            viewModel.ruleLog.forEach { SmallLabel(it) }
        }
        Spacer(modifier = Modifier.height(8.dp))
        NoteBox(
            "onRelease 순서 — 실측: onRelease 가 불릴 때 뷰는 이미 '부모 없음 · 창 떨어짐'. Compose ui 1.13.1 의 AndroidView 는 " +
                "layoutNode.onDetach 에서 removeAllViewsInLayout() 으로 뷰를 먼저 빼고 onRelease 는 그 뒤에 온다. 그래서 '바로 " +
                "detach' 도 성공하고, 'detach 안 함' 으로 숨겼다 보여도 다음 attach 가 예외 없이 된다. 원문의 IllegalStateException 은 " +
                "뷰가 아직 화면 계층에 있을 때 난다 — '붙은 채로 다시 attach' 로 재현. 부모에서 먼저 떼는 줄은 이 경로에서 할 일이 " +
                "없지만 해가 없어 원문대로 둔다."
        )
        Spacer(modifier = Modifier.height(6.dp))
        NoteBox(
            "로드 가드 — '붙일 때마다 로드' 로 숨겼다 보이면 세션이 살아 있어도 페이지가 다시 로드된다(id 바뀜 · 로드 2번 · " +
                "카운터 0). 원문 가드(url 이 있으면 로드 생략)를 지키면 숨긴 8초 동안에도 타이머가 돌아 틱 = 나이(194/194)."
        )
        Spacer(modifier = Modifier.height(6.dp))
        NoteBox(
            "누수 — 보이는 채 다시 만들면 GC 뒤 액티비티 1개, 숨긴 채(세션이 떼어진 채) 다시 만들면 원문 순서로 detach 했어도 " +
                "2개. 마지막에 붙었던 액티비티 하나를 세션이 다음 attach 까지 쥔다(두 번 다시 만들어도 2개 · 2번 카드 세션이 새 " +
                "액티비티에 붙어도 그대로). 다시 보이면 1개, 예제를 닫아 close() 해도 1개. 'detach 안 함' 도 같은 숫자라 alpha01 + " +
                "WebView 158 에서 detach() 는 옛 액티비티를 놓게 하지 못했다 — 숨긴 채 오래 둘 세션이면 액티비티 하나만큼을 " +
                "예상하고, 화면을 떠날 때 close() 로 끝낸다. debug · release 같음."
        )
        Spacer(modifier = Modifier.height(6.dp))
        NoteBox(
            "금지된 호출 — 붙은 채 attach: IllegalStateException('Previous WebContentView must be detached from the view " +
                "hierarchy …') · applicationContext: IllegalArgumentException('WebContent must be attached with an Activity " +
                "context.') · 닫은 세션: IllegalStateException('Cannot attach to a destroyed WebContent.'). 셋 다 뷰를 만들기 전에 " +
                "검사해 화면은 그대로다."
        )
    }
}

/** 금지된 attach 를 불러 결과를 한 줄로 — 성공하면 만들어진 뷰는 쓰지 않는다. */
private fun tryAttach(label: String, block: () -> WebContentView): String = try {
    val _ = block()
    "$label → 예외 없이 성공"
} catch (e: IllegalStateException) {
    "$label → IllegalStateException: ${e.message}"
} catch (e: IllegalArgumentException) {
    "$label → IllegalArgumentException: ${e.message}"
}

@SuppressLint("SetJavaScriptEnabled") // 앱에 들어 있는 로컬 HTML 의 상태(JS 메모리)를 읽어야 한다
@Composable
private fun RulePane(
    content: WebContent,
    viewModel: WebContentViewModel,
    slot: ViewSlot,
    leftover: ViewSlot,
    releaseMode: () -> ReleaseMode,
    loadMode: () -> LoadMode
) {
    AndroidView(
        modifier = Modifier.webPane(),
        factory = { ctx ->
            val view = try {
                content.attach(ctx, ::WebContentView)
            } catch (e: IllegalStateException) {
                viewModel.logRule("factory attach → IllegalStateException: ${e.message}")
                null
            }
            if (view == null) {
                // 붙이지 못했다 — 화면이 비지 않게 안내만 띄우는 일반 뷰(세션과 무관)
                WebContentView(ctx).apply {
                    tag = PLACEHOLDER_TAG
                    loadDataWithBaseURL(null, ATTACH_FAILED_HTML, "text/html", "utf-8", null)
                }
            } else {
                val firstTime = view.url == null
                if (firstTime) {
                    view.settings.javaScriptEnabled = true
                    view.webViewClient = viewModel.ruleClient
                }
                if (firstTime || loadMode() == LoadMode.ALWAYS) {
                    view.loadDataWithBaseURL(null, WebContentLab.pageHtml("3. 붙이고 떼기"), "text/html", "utf-8", null)
                    viewModel.logRule(if (firstTime) "factory attach 성공 · 첫 로드" else "factory attach 성공 · 다시 로드(가드 없음)")
                } else {
                    viewModel.logRule("factory attach 성공 · 로드 생략 — ${describeCarryOver(view, viewModel.ruleClient)}")
                }
                slot.view = view
                view
            }
        },
        onRelease = { view ->
            slot.view = null
            if (view.tag == PLACEHOLDER_TAG) {
                view.destroy()
                return@AndroidView
            }
            val where = "부모 ${if (view.parent != null) "있음" else "없음"} · 창 ${if (view.isAttachedToWindow) "붙음" else "떨어짐"}"
            when (releaseMode()) {
                ReleaseMode.REMOVE_THEN_DETACH -> {
                    (view.parent as? ViewGroup)?.removeView(view)
                    viewModel.logRule(tryDetach(content, view, leftover, "onRelease($where) → 부모에서 뗀 뒤 detach"))
                }
                ReleaseMode.DETACH_ONLY ->
                    viewModel.logRule(tryDetach(content, view, leftover, "onRelease($where) → 바로 detach"))
                ReleaseMode.SKIP -> {
                    leftover.view = view
                    viewModel.logRule("onRelease($where) → detach 안 함 — 세션이 이 뷰에 남는다")
                }
            }
        }
    )
}

private fun tryDetach(content: WebContent, view: WebView, leftover: ViewSlot, label: String): String = try {
    content.detach()
    "$label 성공"
} catch (e: IllegalStateException) {
    leftover.view = view
    "$label → IllegalStateException: ${e.message}"
}

// ==================== 공통 ====================

@SuppressLint("SetJavaScriptEnabled") // 앱에 들어 있는 로컬 HTML 의 상태(JS 메모리)를 읽어야 한다
@Composable
private fun PlainPane(client: WebViewClient, slot: ViewSlot) {
    AndroidView(
        modifier = Modifier.webPane(),
        factory = { ctx ->
            WebView(ctx).apply {
                settings.javaScriptEnabled = true
                webViewClient = client
                loadDataWithBaseURL(null, WebContentLab.pageHtml("A. 일반 WebView"), "text/html", "utf-8", null)
                slot.view = this
            }
        },
        onRelease = { view ->
            slot.view = null
            view.stopLoading()
            view.destroy()
        }
    )
}

/**
 * 세션 뷰. 지원 기기면 WebContent 에 붙이고(onRelease 는 원문 순서 — 부모에서 뗀 뒤 detach), 미지원이면
 * WebContentView 를 일반 WebView 로 쓴다(문서: 판정이 실패해도 대신 써도 안전).
 * 로드는 원문 가드 그대로 — 세션에 페이지가 없을 때(url == null)만.
 */
@SuppressLint("SetJavaScriptEnabled") // 앱에 들어 있는 로컬 HTML 의 상태(JS 메모리)를 읽어야 한다
@Composable
private fun SessionPane(
    content: WebContent?,
    title: String,
    client: WebViewClient,
    slot: ViewSlot,
    onReattached: (String) -> Unit
) {
    AndroidView(
        modifier = Modifier.webPane(),
        factory = { ctx ->
            val view = content?.attach(ctx, ::WebContentView) ?: WebContentView(ctx)
            if (view.url == null) {
                view.settings.javaScriptEnabled = true
                view.webViewClient = client
                view.loadDataWithBaseURL(null, WebContentLab.pageHtml(title), "text/html", "utf-8", null)
            } else {
                onReattached(describeCarryOver(view, client))
            }
            slot.view = view
            view
        },
        onRelease = { view ->
            slot.view = null
            if (content != null) {
                (view.parent as? ViewGroup)?.removeView(view)
                content.detach()
            } else {
                view.stopLoading()
                view.destroy()
            }
        }
    )
}

/**
 * 다시 붙인 새 뷰에 세션의 무엇이 따라왔는가 — 이 뷰에는 설정 · 클라이언트를 다시 넣지 않았다.
 * WebView.getWebViewClient 는 API 26 부터라 가드한다(WebViewCompat 대신인 이유는 currentWebViewPackage 와 같다).
 */
@SuppressLint("WebViewApiAvailability")
private fun describeCarryOver(view: WebView, client: WebViewClient): String {
    val sameClient = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        if (view.webViewClient === client) "같은 객체" else "다른 객체(${view.webViewClient.javaClass.simpleName})"
    } else {
        "API 26 미만 — 못 읽음"
    }
    return "url ${view.url?.take(20)} · JS 켜짐 ${view.settings.javaScriptEnabled} · WebViewClient $sameClient · " +
        "view.scrollY ${view.scrollY} · context ${contextChain(view.context)}"
}

/** 뷰가 받은 context 의 래퍼 사슬 — 액티비티에서 멈춘다(예: WebView APK 래퍼 → 액티비티). */
private fun contextChain(context: Context): String {
    val names = mutableListOf<String>()
    var current: Context? = context
    while (current != null && names.size < 5) {
        names += current.javaClass.simpleName
        if (current is Activity) break
        current = (current as? ContextWrapper)?.baseContext
    }
    return names.joinToString(" → ")
}

/**
 * 이 예제가 본 액티비티를 WeakReference 로만 기록하고, GC 뒤 몇 개가 남았는지 센다.
 * 재생성 뒤 옛 액티비티가 남아 있으면 누군가(여기서는 detach 하지 않은 WebContent)가 붙잡고 있는 것이다.
 */
private object LiveActivities {
    private val refs = mutableListOf<WeakReference<Activity>>()

    @Synchronized
    fun track(activity: Activity) {
        refs.removeAll { it.get() == null }
        if (refs.none { it.get() === activity }) refs.add(WeakReference(activity))
    }

    /** 백그라운드에서 부른다 — GC 를 몇 번 요청하고 기다린다. */
    fun countAfterGc(): Int {
        repeat(3) {
            Runtime.getRuntime().gc()
            Thread.sleep(150)
        }
        synchronized(this) {
            refs.removeAll { it.get() == null }
            return refs.size
        }
    }
}

/** 컴포지션 수명으로 뷰를 잡아 두는 칸 — 재생성 때 컴포지션과 함께 버려져 옛 액티비티를 붙잡지 않는다. */
private class ViewSlot {
    var view: WebView? = null
}

/** evaluateJavascript 결과(JSON 텍스트)를 기다린다 — 뷰가 사라져 콜백이 오지 않으면 2초 뒤 null. */
private suspend fun WebView.evaluate(script: String): String? = withTimeoutOrNull(2_000) {
    suspendCancellableCoroutine { cont ->
        evaluateJavascript(script) { result -> if (cont.isActive) cont.resume(result) }
    }
}

private fun Modifier.webPane(): Modifier = this
    .fillMaxWidth()
    .height(200.dp)
    .clip(RoundedCornerShape(8.dp))
    .border(1.dp, Color(0xFFB0BEC5), RoundedCornerShape(8.dp))

private const val PLACEHOLDER_TAG = "attach-failed"

private const val ATTACH_FAILED_HTML =
    "<p style='font-family:sans-serif;font-size:14px;color:#BF360C'>attach 실패 — 아래 기록 참고. " +
        "'남은 뷰 떼고 detach' 로 세션을 풀고 숨겼다 다시 보인다.</p>"

@Composable
private fun SectionCard(
    title: String,
    description: String,
    containerColor: Color,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFF212121))
            Spacer(modifier = Modifier.height(6.dp))
            Text(description, fontSize = 13.sp, color = Color(0xFF424242), lineHeight = 19.sp)
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun SubTitle(text: String) {
    Text(
        text = text,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        color = Color(0xFF455A64),
        modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
    )
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text("$label: ", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF455A64))
        Text(value, fontSize = 12.sp, color = Color(0xFF424242), fontFamily = FontFamily.Monospace)
    }
}

@Composable
private fun SmallLabel(text: String) {
    Text(
        text = text,
        fontSize = 11.sp,
        color = Color(0xFF616161),
        fontFamily = FontFamily.Monospace,
        lineHeight = 15.sp,
        modifier = Modifier.padding(top = 2.dp)
    )
}

@Composable
private fun CodeBox(code: String) {
    Text(
        text = code,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF263238))
            .horizontalScroll(rememberScrollState())
            .padding(10.dp),
        fontSize = 10.sp,
        lineHeight = 14.sp,
        color = Color(0xFFE0E0E0),
        fontFamily = FontFamily.Monospace
    )
}

@Composable
private fun NoteBox(text: String) {
    Text(
        text = text,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0x14000000))
            .padding(10.dp),
        fontSize = 12.sp,
        lineHeight = 17.sp,
        color = Color(0xFF424242)
    )
}

@Composable
private fun DemoButton(text: String, color: Color, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = color),
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(text, fontSize = 12.sp)
    }
}
