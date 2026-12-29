package com.example.composesample.presentation.example.component.system.platform.biometric

/**
 * Biometric Auth in Compose 참고 자료
 *
 * ## androidx.biometric:biometric-compose:1.4.0
 * - 출처: https://navczydev.medium.com/biometric-auth-in-compose-made-easy-the-new-library-you-need-29814270506d
 * - 공식 릴리스 노트: https://developer.android.com/jetpack/androidx/releases/biometric
 *
 * ### 버전 선택 메모
 * - 1.4.0-alpha07 — `minCompileSdk=36` + **`minCompileMinorSdk=1`**(= 36.1) / `minAGP=8.9.1`, pom 전이 끌어올림 0
 *   (AGP 8.13 은 minor 를 검사하지 않아 compileSdk 36 에서 통과했지만 AGP 9.4 는 36.1 이상을 요구한다 — 현재 compileSdk 37)
 * - 2026-09-29 alpha05 → alpha07 상향. 상향 전후 실기기(SM-A725F/API 33) 결과 동일
 * - 2026-11-06 alpha07 → beta01 상향(DEP-CURRENCY-24). aar 요구치 그대로, 라이브러리 minSdk 23 → 24. 공개 API(internal 제외)는 익명 클래스
 *   2개 말고 같고, API 28 이하 지문 대화상자가 FingerprintDialogActivity → 창 안 FingerprintDialogController 로 바뀌어 매니페스트에서
 *   그 액티비티가 빠졌다(이 경로는 API 26 AVD 가 이 Mac 에서 부팅되지 않아 실행 확인 못 함). Pixel 4 API 30 에뮬에 PIN + 지문을 등록해
 *   7가지(기본 · Class3 · DeviceCredential 폴백을 지문/PIN 으로 · CustomOption · 폴백 여러 개 · 취소)를 두 버전에서 돌린 결과와 프롬프트 글자가
 *   같았다(authType 2/1, CustomFallbackSelected "비밀번호로 로그인", 취소 [10]) — 미등록 상태도 코드 11 · 에러 [11] 로 같음
 * - 2026-11-23 beta01 → rc01 상향(DEP-CURRENCY-31). aar 요구치 · module 의존성 그대로. 고친 것: 끝났거나 버려진
 *   rememberAuthenticationLauncher 가 ON_START 에 다시 구독해 다음 요청 결과를 가로채던 문제(b/555875039 — compose 쪽이 launcher 를
 *   보관 객체로 감쌈), compileSdk 37 에서 R8 이 API 28 미만 FingerprintManager 콜백을 지우던 문제(이 앱 release 는 minify 꺼짐).
 *   Pixel 4 API 30 에뮬(임시 PIN + 지문 1개)에서 전후 같음 — 지문 성공 · 뒤로 취소 · HOME 왕복 뒤 성공/취소 · 다크 모드 재생성 뒤 성공 ·
 *   재생성 + 왕복 뒤 성공 모두 결과 1건씩(가로챔 0), rc01 에서 PIN 폴백 authType=1 · 사용자 지정 폴백 CustomFallbackSelected
 * - 2026-12-03 rc01 → 1.4.0 정식 상향(DEP-CURRENCY-43). 노트는 출시 안내뿐이고, 두 aar 의 클래스(biometric 219 · compose 6) · 나머지 항목 ·
 *   pom(버전 문자열 말고)이 바이트 동일 → 위 rc01 실측이 그대로 유효해 기기 대조는 하지 않았다
 * - 1.1.0(stable)은 Activity 기반 `BiometricPrompt`만 제공하며 Compose 통합 API 없음
 *
 * ### 핵심 API
 * - `rememberAuthenticationLauncher(resultCallback)` — Composable, `AuthenticationResultLauncher` 반환
 *   - 내부적으로 `LocalViewModelStoreOwner`, `LocalLifecycleOwner`, `LocalContext`를 요구하므로 ComponentActivity 안에서 호출되어야 함
 * - `AuthenticationRequest.biometricRequest(title, vararg authFallbacks) { ... }` — DSL 빌더
 *   - 앱이 쓸 수 있는 폴백은 `DeviceCredential`(PIN/Pattern/Password)과 `CustomOption(text, iconType)` 두 가지
 *   - alpha05 의 `NegativeButton(text)` 는 사라졌고, 대응하는 `DefaultCancel`·`OverriddenDeviceCredential` 은
 *     바이트코드상 public 이지만 Kotlin `internal` 이라 앱에서 만들 수 없다(컴파일 에러로 확인)
 *   - 폴백을 하나도 주지 않으면 라이브러리가 시스템 문구의 기본 취소 버튼(DefaultCancel)을 붙인다
 *   - 검증: 최대 4개(5개면 IllegalArgumentException), DeviceCredential 은 하나만 — 둘 다 실기기 실측
 *   - 폴백이 2개 이상일 때 전부 표시되는 것은 `SDK_INT_FULL >= 3600001`(Android 16 QPR2)뿐이다.
 *     그 미만에서는 **첫 번째 폴백만 쓰이고 나머지는 조용히 버려진다**(`multipleFallbackOptionsValid`, 바이트코드 확인).
 *     API 33 에서 여러 개를 넣어도 크래시는 없다(실측)
 *   - `CustomOption` 아이콘: `ICON_TYPE_PASSWORD`/`QR_CODE`/`ACCOUNT`/`GENERIC`(기본값)
 *   - 빌더 옵션: `setSubtitle`, `setMinStrength(Class2|Class3(crypto))`, `setIsConfirmationRequired`,
 *     `setContent(BodyContent)`, `setLogoRes/Bitmap/Description`(권한 필요) — 아래 #203 절
 * - `AuthenticationResultLauncher.launch(request)` / `cancel()`
 *
 * ### 결과 sealed 분기 (`AuthenticationResult` — alpha07 · beta01 동일)
 * - `Success(crypto, authType)` — 성공. `authType`은 BiometricPrompt.AUTHENTICATION_RESULT_TYPE_BIOMETRIC 등
 * - `Error(errorCode, errString)` — 기본 취소 버튼, 사용자 취소, 하드웨어 실패, 잠금 등
 *   (errorCode는 `BiometricPrompt.ERROR_*` 상수. 지문 미등록 기기에서는 다이얼로그 없이 바로 11)
 * - `CustomFallbackSelected(fallback)` — `CustomOption` 폴백을 눌렀을 때. Error 가 아니다
 *
 * ### 시도별 콜백 — `onAuthAttemptFailed`
 * - 잘못된 지문/얼굴 등 매 시도마다 호출. 시스템 UI가 이미 "Not recognized" 메시지를 표시하므로
 *   여기서 Toast/Dialog를 띄우는 것은 보통 안티 패턴 (분석/통계 용도로만 사용)
 *
 * ### 가용성 사전 점검 — `BiometricManager`
 * - `BiometricManager.from(context).canAuthenticate(authenticators)` 결과 코드:
 *   - `BIOMETRIC_SUCCESS` — 즉시 사용 가능
 *   - `BIOMETRIC_ERROR_NO_HARDWARE` — 하드웨어 자체가 없음
 *   - `BIOMETRIC_ERROR_HW_UNAVAILABLE` — 일시적 불가
 *   - `BIOMETRIC_ERROR_NONE_ENROLLED` — 등록된 생체 정보 없음 (설정 화면 유도 필요)
 *   - `BIOMETRIC_ERROR_SECURITY_UPDATE_REQUIRED` — 시스템 보안 업데이트 필요
 *
 * ### 강도(Strength)와 호환성 메모
 * - `Class2()`(Weak) — 얼굴/지문 등 광범위 지원. CryptoObject 사용 불가
 * - `Class3()`(Strong) — Crypto와 결합 가능, 단 API 28/29에서 DeviceCredential 폴백과 동시 사용 불가
 * - API 30 미만에서는 `credentialRequest`(Credential-only) 미지원
 *
 * ### 버전 이력
 * - 1.4.0 은 2026-12-02 정식 — 이 예제는 alpha05 로 시작해 alpha07 · beta01 · rc01 을 거쳤다(아래는 그때의 마이그레이션 기록)
 * - alpha05 → alpha07 마이그레이션: `NegativeButton("취소")` 제거(폴백 생략 또는 `CustomOption`),
 *   `title =`/`authFallback =` 이름 인자 대신 위치 인자, `when(result)` 에 `CustomFallbackSelected` 분기 추가
 *
 * ### 1.4.0 본문 · 권한이 필요한 두 가지 · Class3 + CryptoObject (#203, 2026-12-29 — 카드 6 · 7 · 8)
 * - 출처: Android 블로그 'Introducing the Refreshed AndroidX Biometric Libraries'(2026-12-15, Irene Ang · Austin Delgado)
 *   https://developer.android.com/blog/posts/androidx-biometric-libraries-jetpack-compose-android
 *   글은 '목록 본문' 과 'KeyAgreement · PresentationSession 지원' 을 한 줄씩 소개할 뿐이라 아래는 1.4.0 바이트코드 + 에뮬 실측
 * - 실측 환경: Pixel_8_API_36 에뮬(SDK 36.0) debug — 임시 PIN 1111 + 지문 등록 뒤 측정하고 끝나면 지움(잠금 해제 · 지문 0개 확인)
 * - `setContent(BodyContent)` 세 가지
 *   - `PlainText(description)` → PromptInfo.setDescription — 어느 API 에서나 설명 줄
 *   - `VerticalList(description, items)` → setContentView. 라이브러리(AuthenticationHandlerBiometricPrompt · BiometricFragment 둘 다)가
 *     `SDK_INT >= 35` 일 때만 contentView · 로고를 플랫폼에 넘긴다 — 그 아래는 목록과 그 설명까지 사라지고 제목 · 부제만 남는다
 *   - 한도는 라이브러리 빌더가 아니라 플랫폼 `PromptVerticalListContentView.Builder` 가 본다(getMaxItemCount 20 ·
 *     getMaxEachItemCharacterNumber 640). 항목 21개 → `launch()` 호출 안에서 바로 `IllegalArgumentException: The number of list items
 *     exceeds 20`(스택이 launch 까지 이어져 try 로 잡힌다 — 잡지 않았던 첫 빌드는 앱 크래시). 641자 항목은 예외 없이 640자 + "..."
 *     로 잘린다. 같은 요청이 API 34 이하에서는 그냥 지나가 기기에 따라 크래시가 갈린다
 *   - `ContentViewWithMoreOptionsButton(description)` 과 `setLogoRes` · `setLogoBitmap`(+ `setLogoDescription`) 은
 *     `SET_BIOMETRIC_DIALOG_ADVANCED` 가 필요하다 — 실행 중 PackageManager 로 읽은 보호 수준 signature|privileged, 일반 앱은 못 받는다.
 *     없으면 `launch()` 에서 바로 `SecurityException: Must have SET_BIOMETRIC_DIALOG_ADVANCED permission`(원격 예외, 둘 다 실측).
 *     권한이 있으면 추가 옵션 버튼은 `sendErrorAndDismiss(22)` → Error 22(바이트코드만, 실행 확인 못 함).
 *     기본 프롬프트에도 앱 아이콘 · 이름은 권한 없이 보인다
 * - Class3 + CryptoObject(`BiometricCryptoLab.kt`)
 *   - 키: `setUserAuthenticationRequired(true)` + API 30+ `setUserAuthenticationParameters(0, AUTH_BIOMETRIC_STRONG)`(그 아래 timeout -1)
 *     + `setInvalidatedByBiometricEnrollment(true)`. AES-256-GCM 암호화 · EC P-256 SHA256withECDSA 서명
 *   - 생체 미등록: 키 생성(KeyGenerator.init)에서 `InvalidAlgorithmParameterException ← IllegalStateException: At least one biometric
 *     must be enrolled to create keys requiring user authentication for every use`
 *   - 준비(Cipher.init · initSign)는 인증 없이 되고 연산이 막힌다: `IllegalBlockSizeException ← KeyStoreException: Key user not
 *     authenticated (internal Keystore code: -26)` · `SignatureException ← 같은 원인`
 *   - 프롬프트 성공 뒤 `Success.crypto` 의 Cipher/Signature 로 연산: 암호문 28 B(평문 12 + 태그 16) · IV 12 B / 서명 71 B · 공개 키
 *     검증 true. 그 뒤에도 프롬프트 없이 쓰면 다시 막힌다(매번 인증)
 *   - 지문을 하나 더 등록하면 두 키 모두 준비 단계에서 `KeyPermanentlyInvalidatedException: Key permanently invalidated` →
 *     '키 지우기' 뒤 다시 만들면 새 지문으로 성공
 *   - `getOperationHandle()` 은 Cipher/Signature 로 만든 객체에서 0(실측). `CryptoObject(operationHandle: Long)`(API 35+)은 다른
 *     경로로 만든 Keystore 연산 핸들을 넘길 때 쓴다. `CryptoObject(KeyAgreement)` 는 API 36.1(SDK_INT_FULL) 부터라 이 에뮬(36.0)에서는
 *     문구로만 둔다
 * - debug(HotSwan) 함정: 준비 · 연산을 일반 람다로 넘겼더니 checked 예외(InvalidAlgorithmParameterException)가
 *   `UndeclaredThrowableException` 으로 한 겹 감싸여 보였다 → 연산 종류를 enum(CryptoOp)으로 고르고 try 를 직접 쓴다(제외 목록 불필요)
 * - 같은 에뮬에서 기존 1~5 재확인: 기본 · DeviceCredential 폴백 · Class3 → authType 2, CustomOption → CustomFallbackSelected
 *   "비밀번호로 로그인", 폴백 여러 개 → 36.0(QPR2 미만)이라 첫 번째만 표시, 취소 → Error 10
 *
 * ### 실기기 검증 한계
 * - 보유 기기(SM-A725F)는 지문 미등록이라 생체 다이얼로그 시나리오는 전부 Error 11 로 끝난다.
 *   CustomOption → CustomFallbackSelected 경로는 지문을 임시 등록한 에뮬(Pixel 4 API 30 · Pixel 8 API 36)에서 확인했다
 * - API 34 이하에서 본문 목록 · 로고가 그냥 빠지는 것은 바이트코드로만 확인 — 이 Mac 의 34 이하 AVD 는 쓰지 않는다
 * - DeviceCredential 프롬프트는 보안 창이라 screencap/uiautomator 로 내용을 볼 수 없다
 */
