package com.example.composesample.example

import com.example.composesample.presentation.example.component.system.platform.webview.WebContentLab
import com.example.composesample.presentation.example.component.system.platform.webview.WebContentLab.Verdict
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * androidx.web WebContent(#170) 거울 검증 — 기능 이름 판정 · 붙이기 검사 · 페이지 상태 읽기.
 * given : WebView 158.0.8127.92(정식)의 기능 목록 일부(dex 바이트코드에서 읽은 그대로) · alpha01/alpha02 의 이름 변환
 * when : 판마다 묻는 이름을 목록에서 찾거나, 직전 뷰의 상태로 attach 를 판정하거나, read() 결과를 읽는다
 * then : alpha01 만 이 WebView 에서 지원 판정 · 부모나 창에 남은 뷰는 막힘 · 같은 페이지 id 면 상태 유지
 */
class WebContentLabTest {

    // WebView 158 의 기능 목록에서 web 경계와 ':dev' 예 몇 개만 — 'WEB_CONTENT_V2' · 'WEB_SURFACE_V2' 는 없다
    private val webView158 = listOf("WEB_CONTENT", "WEB_SURFACE", "SUPPRESS_ERROR_PAGE:dev", "HEADER_INTERCEPTOR:dev")

    @Test
    fun `alpha01 은 V1 이름 · alpha02 는 V2 이름을 묻는다`() {
        assertEquals("WEB_CONTENT", WebContentLab.askedFeature(1, "WEB_CONTENT"))
        assertEquals("WEB_SURFACE", WebContentLab.askedFeature(1, "WEB_SURFACE"))
        assertEquals("WEB_CONTENT_V2", WebContentLab.askedFeature(2, "WEB_CONTENT"))
        assertEquals("WEB_SURFACE_V2", WebContentLab.askedFeature(2, "WEB_SURFACE"))
        assertEquals("OTHER", WebContentLab.askedFeature(2, "OTHER"))
    }

    @Test
    fun `WebView 158 에서는 alpha01 만 지원 판정`() {
        listOf("WEB_CONTENT", "WEB_SURFACE").forEach { feature ->
            assertTrue(WebContentLab.isAdvertised(webView158, WebContentLab.askedFeature(1, feature), debuggableDevice = false))
            assertFalse(WebContentLab.isAdvertised(webView158, WebContentLab.askedFeature(2, feature), debuggableDevice = false))
            // 디버그 기기여도 V2 가 ':dev' 로도 없으니 그대로 미지원
            assertFalse(WebContentLab.isAdvertised(webView158, WebContentLab.askedFeature(2, feature), debuggableDevice = true))
        }
    }

    @Test
    fun `dev 접미사 기능은 eng · userdebug 기기에서만 인정`() {
        assertFalse(WebContentLab.isAdvertised(webView158, "SUPPRESS_ERROR_PAGE", debuggableDevice = false))
        assertTrue(WebContentLab.isAdvertised(webView158, "SUPPRESS_ERROR_PAGE", debuggableDevice = true))
    }

    @Test
    fun `직전 뷰가 창에 붙어 있거나 부모가 있으면 attach 가 막힌다`() {
        // 처음 붙일 때 · 떼어 둔 뒤(DetachedWebContentView) 는 검사하지 않는다
        assertFalse(WebContentLab.attachBlocked(false, false, false, false))
        assertFalse(WebContentLab.attachBlocked(true, true, true, true))
        // 붙은 채로 다시 attach — 창에도 붙고 부모도 있다
        assertTrue(WebContentLab.attachBlocked(true, false, true, true))
        // 창에서는 떨어졌지만 부모(AndroidView 홀더)에 남아 있다
        assertTrue(WebContentLab.attachBlocked(true, false, false, true))
        // 부모에서 뗀 뒤 — 원문 순서
        assertFalse(WebContentLab.attachBlocked(true, false, false, false))
    }

    @Test
    fun `read 결과 JSON 을 읽고 같은 id 면 유지 · 다르면 다시 로드`() {
        val before = WebContentLab.parseState(
            """{"id":"k3x9aa","counter":3,"input":"WebContent","scrollY":600,"ageMs":12000,"ticks":12}"""
        )
        val kept = WebContentLab.parseState(
            """{"id":"k3x9aa","counter":3,"input":"WebContent","scrollY":600,"ageMs":15000,"ticks":15}"""
        )
        val reloaded = WebContentLab.parseState(
            """{"id":"p0q1rs","counter":0,"input":"","scrollY":0,"ageMs":800,"ticks":0}"""
        )
        assertEquals(WebContentLab.PageState("k3x9aa", 3, "WebContent", 600, 12000, 12), before)
        assertEquals(Verdict.KEPT, WebContentLab.verdict(before, kept))
        assertEquals(Verdict.RELOADED, WebContentLab.verdict(before, reloaded))
        assertEquals(Verdict.UNKNOWN, WebContentLab.verdict(before, null))
    }

    @Test
    fun `페이지가 없거나 형식이 틀리면 null`() {
        assertNull(WebContentLab.parseState(null))
        assertNull(WebContentLab.parseState("null"))
        assertNull(WebContentLab.parseState(""))
        assertNull(WebContentLab.parseState("""{"id":"x"}"""))
        assertNull(WebContentLab.parseState("not json"))
    }
}
