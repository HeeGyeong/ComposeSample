package com.example.composesample.presentation.example.component.system.security.tls

import android.content.Context
import android.net.http.HttpEngine
import android.net.http.HttpException
import android.net.http.UrlRequest
import android.net.http.UrlResponseInfo
import android.os.Build
import androidx.annotation.RequiresApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.ConnectionSpec
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.TlsVersion
import java.io.IOException
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.URL
import java.nio.ByteBuffer
import java.security.KeyStore
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManagerFactory
import javax.net.ssl.X509TrustManager

private const val TIMEOUT_MS = 5_000

enum class TlsClient(val label: String) {
    URL_CONNECTION("HttpsURLConnection"),
    OKHTTP("OkHttp 기본"),
    OKHTTP_CUSTOM_FACTORY("OkHttp + 직접 만든 SSLSocketFactory"),
    OKHTTP_TLS12("OkHttp + TLS 1.2 만 허용한 ConnectionSpec"),
    HTTP_ENGINE("HttpEngine")
}

/** @param hello null 이면 [error] 에 이유 */
data class CaptureResult(val client: TlsClient, val hello: ClientHello?, val error: String?)

/**
 * 앱 안 loopback 서버가 [client] 의 첫 메시지만 받고 끊는다. 인증서를 내주지 않으므로 클라이언트 쪽 요청은 늘 실패한다(정상).
 */
suspend fun captureClientHello(context: Context, client: TlsClient): CaptureResult {
    if (client == TlsClient.HTTP_ENGINE && Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        return CaptureResult(client, null, "API 34 부터 — 이 기기는 ${Build.VERSION.SDK_INT}")
    }
    return try {
        CaptureResult(client, parseClientHello(captureRecords { port -> connect(context, client, port) }), null)
    } catch (e: IOException) {
        CaptureResult(client, null, "${e.javaClass.simpleName}: ${e.message}")
    }
}

private suspend fun captureRecords(connect: (port: Int) -> Unit): ByteArray = withContext(Dispatchers.IO) {
    coroutineScope {
        ServerSocket(0, 1, InetAddress.getByName("127.0.0.1")).use { server ->
            server.soTimeout = TIMEOUT_MS
            val request = async {
                try {
                    connect(server.localPort)
                } catch (_: IOException) {
                    // 서버가 ClientHello 만 받고 끊으므로 핸드셰이크 실패가 정상이다
                }
            }
            val records = server.accept().use { socket ->
                socket.soTimeout = TIMEOUT_MS
                readClientHelloRecords(socket.getInputStream())
            }
            server.close()
            request.await()
            records
        }
    }
}

private fun connect(context: Context, client: TlsClient, port: Int) {
    val url = "https://localhost:$port/"
    when (client) {
        TlsClient.URL_CONNECTION -> {
            val connection = URL(url).openConnection() as HttpsURLConnection
            connection.connectTimeout = TIMEOUT_MS
            connection.readTimeout = TIMEOUT_MS
            try {
                connection.connect()
            } finally {
                connection.disconnect()
            }
        }
        TlsClient.OKHTTP -> OkHttpClient().call(url)
        TlsClient.OKHTTP_CUSTOM_FACTORY -> {
            val trustManager = systemTrustManager()
            val sslContext = SSLContext.getInstance("TLS").apply { init(null, arrayOf(trustManager), null) }
            OkHttpClient.Builder().sslSocketFactory(sslContext.socketFactory, trustManager).build().call(url)
        }
        TlsClient.OKHTTP_TLS12 -> {
            val spec = ConnectionSpec.Builder(ConnectionSpec.MODERN_TLS).tlsVersions(TlsVersion.TLS_1_2).build()
            OkHttpClient.Builder().connectionSpecs(listOf(spec)).build().call(url)
        }
        TlsClient.HTTP_ENGINE ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) callHttpEngine(context, url)
    }
}

private fun OkHttpClient.call(url: String) {
    newCall(Request.Builder().url(url).build()).execute().close()
}

private fun systemTrustManager(): X509TrustManager {
    val factory = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm())
    factory.init(null as KeyStore?)
    return factory.trustManagers.filterIsInstance<X509TrustManager>().first()
}

@RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
private fun callHttpEngine(context: Context, url: String) {
    val executor = Executors.newSingleThreadExecutor()
    val engine = HttpEngine.Builder(context.applicationContext).build()
    val finished = CountDownLatch(1)
    try {
        engine.newUrlRequestBuilder(url, executor, object : UrlRequest.Callback {
            override fun onRedirectReceived(request: UrlRequest, info: UrlResponseInfo, newLocationUrl: String) = request.cancel()
            override fun onResponseStarted(request: UrlRequest, info: UrlResponseInfo) = request.cancel()
            override fun onReadCompleted(request: UrlRequest, info: UrlResponseInfo, byteBuffer: ByteBuffer) = Unit
            override fun onSucceeded(request: UrlRequest, info: UrlResponseInfo) = finished.countDown()
            override fun onFailed(request: UrlRequest, info: UrlResponseInfo?, error: HttpException) = finished.countDown()
            override fun onCanceled(request: UrlRequest, info: UrlResponseInfo?) = finished.countDown()
        }).build().start()
        // 진행 중인 요청이 남아 있으면 shutdown() 이 예외를 던진다
        if (finished.await(TIMEOUT_MS * 2L, TimeUnit.MILLISECONDS)) engine.shutdown()
    } finally {
        executor.shutdown()
    }
}

/** @param singleRead read() 한 번으로 받은 서버의 결과, @param readFully 길이만큼 끝까지 읽은 서버의 결과 */
data class SplitResult(val client: TlsClient, val recordBytes: Int, val segments: Int, val singleRead: String, val readFully: String)

/** 이더넷 MTU 1,500 에서 TCP 조각 하나에 실리는 크기에 가까운 값. loopback 은 MTU 가 커서 저절로 나뉘지 않으므로 직접 나눠 보낸다 */
private const val SEGMENT_BYTES = 1_400
private const val SEGMENT_GAP_MS = 150L

/** [client] 의 실제 ClientHello 를 1,400바이트씩 나눠 보내고, 두 방식의 서버가 해석해 내는지 본다. 받지 못하면 null */
suspend fun runSplitExperiment(context: Context, client: TlsClient): SplitResult? {
    if (captureClientHello(context, client).hello == null) return null
    val records = captureRecords { port -> connect(context, client, port) }
    val segments = records.asList().chunked(SEGMENT_BYTES).map { it.toByteArray() }
    return SplitResult(
        client = client,
        recordBytes = records.size,
        segments = segments.size,
        singleRead = replay(segments) { socket ->
            val buffer = ByteArray(16 * 1024)
            val count = socket.getInputStream().read(buffer)
            buffer.copyOf(count)
        },
        readFully = replay(segments) { socket -> readClientHelloRecords(socket.getInputStream()) }
    )
}

private suspend fun replay(segments: List<ByteArray>, receive: (Socket) -> ByteArray): String = withContext(Dispatchers.IO) {
    ServerSocket(0, 1, InetAddress.getByName("127.0.0.1")).use { server ->
        server.soTimeout = TIMEOUT_MS
        coroutineScope {
            val received = async { server.accept().use { it.soTimeout = TIMEOUT_MS; receive(it) } }
            Socket("127.0.0.1", server.localPort).use { socket ->
                socket.tcpNoDelay = true
                try {
                    segments.forEachIndexed { index, segment ->
                        if (index > 0) delay(SEGMENT_GAP_MS)
                        socket.getOutputStream().write(segment)
                    }
                } catch (_: IOException) {
                    // 한 번만 읽은 서버가 먼저 끊은 경우 — 서버 쪽 결과로 판단한다
                }
                val bytes = received.await()
                try {
                    parseClientHello(bytes)
                    "성공 · ${bytes.size}B"
                } catch (e: IllegalArgumentException) {
                    "실패 · ${bytes.size}B 만 받음 — ${e.message}"
                }
            }
        }
    }
}
