package com.example.composesample.presentation.example.component.system.security.tls

/**
 * TLS ClientHello Example 참고 자료(#211)
 * - Android 블로그(2026-12-29): https://developer.android.com/blog/posts/securing-androids-network-connections-for-the-quantum-era
 * - TLS 1.3 ClientHello · key_share: https://www.rfc-editor.org/rfc/rfc8446#section-4.1.2
 * - GREASE: https://www.rfc-editor.org/rfc/rfc8701
 * - HttpEngine: https://developer.android.com/reference/android/net/http/HttpEngine
 *
 * ### 실측 (Pixel 8 API 36 에뮬레이터, 2026-12-31, Conscrypt 모듈 360527520)
 * - HttpsURLConnection · OkHttp 5.5.1 · 직접 만든 SSLContext: 512B, X25519 → P-256 → P-384, key_share 는 X25519 32B
 * - OkHttp 를 TLS 1.2 로 제한: 169B, supported_versions · key_share 없음
 * - HttpEngine: 1,714 · 1,746 · 1,810B(연결마다 다름), GREASE → X25519MLKEM768 → X25519 → P-256 → P-384, key_share 1,216B + 32B
 * - 1,400B 씩 나눠 보내면 read() 한 번으로 끝내는 서버는 HttpEngine 의 ClientHello 만 해석하지 못한다
 *
 * ### 한계
 * - 조각 나누기는 흉내다(loopback MTU 가 커서 저절로 나뉘지 않음)
 * - SSLParameters.setNamedGroups 는 API 37.0 부터라 API 36 에뮬레이터에서는 NoSuchMethodError — 예제에서 뺐다
 * - 앱의 기본 Conscrypt 가 X25519MLKEM768 로 바뀌면 카드 1 설명과 ClientHelloLabTest 를 함께 고친다
 */
