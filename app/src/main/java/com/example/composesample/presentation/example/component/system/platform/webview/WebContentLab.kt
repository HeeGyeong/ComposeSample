package com.example.composesample.presentation.example.component.system.platform.webview

import com.google.gson.JsonParser

/**
 * WebContent 예제(#170)의 순수 로직 — 기기 없이 단위 테스트로 확인한다.
 *
 * - 기능 판정 거울: androidx.web 이 WebView 에 묻는 기능 이름(alpha01 = V1, alpha02 = V2)과
 *   WebView 가 광고하는 목록 대조(`WebFeatures.containsFeature` — eng · userdebug 기기만 ':dev' 접미사도 인정)
 * - 붙이기 검사 거울: `WebContent.internalAttach` 는 직전 뷰가 [DetachedWebContentView] 가 아니면
 *   창에 붙어 있거나 부모가 있을 때 IllegalStateException 을 던진다
 * - 페이지 상태: 카드의 로컬 HTML 이 `read()` 로 돌려주는 JSON 을 읽고, 재생성 전후를 비교한다
 */
internal object WebContentLab {

    /** 라이브러리 alpha 판이 `WebFeature.isFeatureSupported(feature)` 에서 WebView 에 실제로 묻는 이름. */
    fun askedFeature(libraryAlpha: Int, feature: String): String = when (feature) {
        "WEB_CONTENT" -> if (libraryAlpha >= 2) "WEB_CONTENT_V2" else "WEB_CONTENT"
        "WEB_SURFACE" -> if (libraryAlpha >= 2) "WEB_SURFACE_V2" else "WEB_SURFACE"
        else -> feature
    }

    /** WebView 가 광고하는 목록에 물은 이름이 있는가 — ':dev' 는 디버그 가능한 기기(eng · userdebug)에서만 인정. */
    fun isAdvertised(advertised: Collection<String>, asked: String, debuggableDevice: Boolean): Boolean =
        asked in advertised || (debuggableDevice && "$asked:dev" in advertised)

    /** `attach` · `detach` 가 직전 뷰 때문에 막히는가(IllegalStateException). 직전 뷰가 없으면 막히지 않는다. */
    fun attachBlocked(
        hasPreviousView: Boolean,
        previousIsDetachedView: Boolean,
        previousAttachedToWindow: Boolean,
        previousHasParent: Boolean
    ): Boolean = hasPreviousView && !previousIsDetachedView && (previousAttachedToWindow || previousHasParent)

    /**
     * 페이지가 `read()` 로 돌려준 상태. [jsScrollY] 는 CSS 픽셀(window.scrollY).
     * [ticks] 는 1초 setInterval 이 돈 횟수 — 로드 뒤 지난 시간([ageMs])보다 적으면 그동안 타이머가 멈췄거나 늦춰진 것이다.
     */
    data class PageState(
        val pageId: String,
        val counter: Int,
        val input: String,
        val jsScrollY: Int,
        val ageMs: Long,
        val ticks: Int
    )

    /** evaluateJavascript 결과(JSON 텍스트)를 읽는다. 페이지가 아직 없거나 함수가 없으면 "null" 이 와서 null. */
    fun parseState(json: String?): PageState? {
        if (json.isNullOrBlank() || json == "null") return null
        return runCatching {
            val o = JsonParser.parseString(json).asJsonObject
            PageState(
                pageId = o.get("id").asString,
                counter = o.get("counter").asInt,
                input = o.get("input").asString,
                jsScrollY = o.get("scrollY").asInt,
                ageMs = o.get("ageMs").asLong,
                ticks = o.get("ticks").asInt
            )
        }.getOrNull()
    }

    enum class Verdict { KEPT, RELOADED, UNKNOWN }

    /** 같은 페이지 id 면 JS 메모리까지 그대로(KEPT), 다르면 페이지가 다시 로드됨(RELOADED). */
    fun verdict(before: PageState?, after: PageState?): Verdict = when {
        before == null || after == null -> Verdict.UNKNOWN
        before.pageId == after.pageId -> Verdict.KEPT
        else -> Verdict.RELOADED
    }

    fun describe(state: PageState?): String =
        if (state == null) "읽기 실패(페이지 없음)"
        else "id ${state.pageId} · 카운터 ${state.counter} · 입력 '${state.input}' · scrollY ${state.jsScrollY} · " +
            "나이 ${state.ageMs / 1000}초 · 틱 ${state.ticks}"

    /** 상태를 만드는 스크립트 — 폼 입력 · JS 카운터 +3 · 600px 스크롤 뒤 상태를 돌려준다. */
    const val MAKE_SCRIPT = "make()"

    /** 상태를 읽는 스크립트. */
    const val READ_SCRIPT = "read()"

    /**
     * 카드에 띄우는 로컬 HTML. 페이지 id 는 로드할 때마다 새로 만든다 — 같은 id 면 다시 로드되지 않은 것이다.
     * 상태는 전부 JS 메모리(window.__s)와 DOM(입력칸 · 스크롤)에만 있어, 페이지가 다시 로드되면 사라진다.
     */
    fun pageHtml(title: String): String = """
        <!DOCTYPE html><html><head><meta charset="utf-8">
        <meta name="viewport" content="width=device-width,initial-scale=1">
        <style>
        body{font-family:sans-serif;margin:10px;font-size:14px;color:#212121}
        .row{padding:9px 0;border-bottom:1px solid #e0e0e0}
        input{width:70%;font-size:14px;padding:6px}
        b{color:#1565C0}
        </style></head><body>
        <div><b>$title</b></div>
        <div>페이지 id <b id="pid"></b> · 카운터 <b id="c">0</b></div>
        <input id="in" placeholder="폼 입력"> <button onclick="bump()">+1</button>
        <div id="rows"></div>
        <script>
        window.__s = {id: Math.random().toString(36).slice(2, 8), loadedAt: Date.now(), counter: 0, ticks: 0};
        setInterval(function () { __s.ticks++; }, 1000);
        document.getElementById('pid').textContent = __s.id;
        function bump() { __s.counter++; document.getElementById('c').textContent = __s.counter; }
        function read() {
          return {id: __s.id, counter: __s.counter, input: document.getElementById('in').value,
                  scrollY: Math.round(window.scrollY), ageMs: Date.now() - __s.loadedAt, ticks: __s.ticks};
        }
        function make() {
          document.getElementById('in').value = 'WebContent';
          for (var i = 0; i < 3; i++) bump();
          window.scrollTo(0, 600);
          return read();
        }
        var r = '';
        for (var i = 1; i <= 60; i++) r += '<div class="row">줄 ' + i + '</div>';
        document.getElementById('rows').innerHTML = r;
        </script></body></html>
    """.trimIndent()
}
