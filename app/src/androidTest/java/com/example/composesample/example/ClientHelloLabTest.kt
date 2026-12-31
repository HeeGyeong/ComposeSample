package com.example.composesample.example

import androidx.test.filters.SdkSuppress
import androidx.test.platform.app.InstrumentationRegistry
import com.example.composesample.presentation.example.component.system.security.tls.ClientHello
import com.example.composesample.presentation.example.component.system.security.tls.GROUP_X25519_MLKEM768
import com.example.composesample.presentation.example.component.system.security.tls.KeyShare
import com.example.composesample.presentation.example.component.system.security.tls.TlsClient
import com.example.composesample.presentation.example.component.system.security.tls.captureClientHello
import com.example.composesample.presentation.example.component.system.security.tls.runSplitExperiment
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * TLS ClientHello 예제(#211)의 측정 함수 — 플랫폼 TLS 구현이 필요해 기기에서만 돈다.
 * given : 앱 안 loopback 서버
 * when : 클라이언트마다 https 로 접속한다
 * then : 제안한 그룹 · 미리 보낸 키 · 조각 수신 결과가 카드 설명과 같다
 *
 * 기본 Conscrypt 의 순서는 Play 시스템 업데이트로 바뀔 예정(2027-01)이라 고정하지 않고, 클라이언트끼리 같은지만 본다.
 */
class ClientHelloLabTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    private suspend fun hello(client: TlsClient): ClientHello {
        val result = captureClientHello(context, client)
        return requireNotNull(result.hello) { "${client.label}: ${result.error}" }
    }

    @Test
    fun okhttp_and_custom_context_follow_platform_groups() = runBlocking {
        val platform = hello(TlsClient.URL_CONNECTION).groups
        assertTrue(platform.isNotEmpty())
        assertEquals(platform, hello(TlsClient.OKHTTP).groups)
        assertEquals(platform, hello(TlsClient.OKHTTP_CUSTOM_FACTORY).groups)
    }

    @Test
    fun tls12_only_sends_no_key_share() = runBlocking {
        val hello = hello(TlsClient.OKHTTP_TLS12)
        assertEquals(emptyList<KeyShare>(), hello.keyShares)
        assertEquals(emptyList<Int>(), hello.versions)
    }

    @Test
    @SdkSuppress(minSdkVersion = 34)
    fun http_engine_offers_post_quantum_and_breaks_single_read_server() = runBlocking {
        assertTrue(KeyShare(GROUP_X25519_MLKEM768, 1216) in hello(TlsClient.HTTP_ENGINE).keyShares)

        val split = requireNotNull(runSplitExperiment(context, TlsClient.HTTP_ENGINE))
        assertEquals(2, split.segments)
        assertTrue(split.singleRead, split.singleRead.startsWith("실패 · 1400B"))
        assertEquals("성공 · ${split.recordBytes}B", split.readFully)
    }
}
