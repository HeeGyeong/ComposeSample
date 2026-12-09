package com.example.composesample.presentation.example.component.system.platform.webview

import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.web.WebContent
import androidx.web.WebFeature

/**
 * WebContent 예제(#170)의 ViewModel — 웹 세션(WebContent)을 액티비티보다 오래 들고 있는 곳.
 *
 * - 예제 ViewModel 은 예제마다 따로인 ViewModelStoreOwner 에 있다(ARCH-07): 액티비티 재생성(설정 변경 · recreate())에는 남고,
 *   예제를 닫으면 onCleared 가 불린다 → 여기서 close() 로 엔진을 끝낸다
 * - View(WebContentView)는 들지 않는다 — 붙인 뷰는 액티비티 컨텍스트로 만들어져, 들고 있으면 재생성 뒤 옛 액티비티가 샌다.
 *   떼어 둔 동안 세션은 applicationContext 로 만든 DetachedWebContentView 에 붙어 있다(라이브러리가 바꿔 붙임)
 * - WebViewClient 도 여기 둔다: 세션이 클라이언트까지 들고 가므로 액티비티를 붙잡지 않는 객체여야 한다(로드 수만 센다)
 */
class WebContentViewModel : ViewModel() {

    /** 이 기기 WebView 가 WEB_CONTENT 를 광고하는가 — false 면 WebContent() 가 UnsupportedOperationException. */
    val webContentSupported: Boolean = WebFeature.isFeatureSupported(WebFeature.WEB_CONTENT)

    /** 2번 카드(재생성 비교)의 세션. 미지원 기기면 null — 카드는 일반 WebContentView 로 대신한다. */
    val recreateContent: WebContent? =
        if (WebFeature.isFeatureSupported(WebFeature.WEB_CONTENT)) WebContent() else null

    /** 3번 카드(붙이고 떼는 규칙)의 세션 — 2번 카드와 따로 둬서 함정 실험이 비교 카드를 망가뜨리지 않게 한다. */
    val ruleContent: WebContent? =
        if (WebFeature.isFeatureSupported(WebFeature.WEB_CONTENT)) WebContent() else null

    var plainLoads by mutableIntStateOf(0)
        private set
    var contentLoads by mutableIntStateOf(0)
        private set
    var ruleLoads by mutableIntStateOf(0)
        private set

    // 로드가 끝날 때마다 센다 — 같은 객체가 세션을 따라가는지(다시 붙인 뷰의 webViewClient)도 이 객체로 대조한다
    val plainClient: WebViewClient = LoadCountingClient { plainLoads++ }
    val contentClient: WebViewClient = LoadCountingClient { contentLoads++ }
    val ruleClient: WebViewClient = LoadCountingClient { ruleLoads++ }

    /** 3번 카드의 붙이기 · 떼기 기록(최신이 위, 8줄). */
    val ruleLog = mutableStateListOf<String>()

    fun logRule(line: String) {
        ruleLog.add(0, line)
        while (ruleLog.size > 8) ruleLog.removeAt(ruleLog.lastIndex)
    }

    /** 닫힌 세션에 붙이는 함정 시연용 — 만들고 바로 close() 한 WebContent. 미지원 기기면 null. */
    fun newClosedContent(): WebContent? =
        if (WebFeature.isFeatureSupported(WebFeature.WEB_CONTENT)) WebContent().also { it.close() } else null

    override fun onCleared() {
        // 예제를 닫을 때 엔진을 끝낸다 — 이미 떼어 둔 상태여도 close() 가 엔진과 리소스를 정리한다
        recreateContent?.close()
        ruleContent?.close()
    }

    private class LoadCountingClient(private val onFinished: () -> Unit) : WebViewClient() {
        override fun onPageFinished(view: WebView?, url: String?) {
            onFinished()
        }
    }
}
