package com.example.composesample.presentation.example.component.system.ai

/**
 * AI / 온디바이스 ML 예제 참고 자료
 *
 * ## Gemini Nano (ML Kit GenAI API)
 * - 공식 문서: https://developers.google.com/ml-kit/genai
 * - Summarization API: https://developers.google.com/ml-kit/genai/summarization/android
 * - Android 공식 AICore: https://developer.android.com/ai/aicore
 *
 * ### 핵심 개념
 * - Gemini Nano는 AICore 시스템 서비스를 통해 온디바이스에서 실행되는 소형 모델
 * - ML Kit GenAI는 AICore 위에 공식 Android API 레이어를 제공 (Summarization / Rewriting / Proofreading / Image Description)
 * - 모델 가중치는 기기에 다운로드되며, 네트워크 없이 추론 가능 → 프라이버시·레이턴시·비용 이점
 *
 * ### Feature Availability 플로우
 * - `FeatureStatus.AVAILABLE` — 모델 준비 완료, 즉시 호출 가능
 * - `FeatureStatus.DOWNLOADABLE` — 지원 기기지만 모델 미다운로드 → `downloadFeature()` 트리거 필요
 * - `FeatureStatus.DOWNLOADING` — 다운로드 진행 중 (진행률 콜백으로 UI 반영)
 * - `FeatureStatus.UNAVAILABLE` — 기기 미지원 (Pixel 8+, Galaxy S24+ 등 AICore 탑재 기기만 해당)
 *
 * ### 하이브리드 라우팅 패턴
 * - 가용성 확인 → AVAILABLE이면 Nano 사용, UNAVAILABLE이면 Cloud API(Gemini API) fallback
 * - 장점: 고사양 기기는 온디바이스로 프라이버시/비용 절감, 저사양 기기는 품질 유지
 * - 주의: Cloud fallback은 네트워크/API 키/과금 조건이 Nano와 달라 일관된 UX 설계 필요
 *
 * ### 제약 사항
 * - 지원 기기 제한 (AICore 탑재 모델 기준)
 * - API가 preview/alpha 단계로 버전 변화 가능성
 * - 입력 길이 제한 (Summarization은 토큰 한도 있음) 및 안전 필터로 거부될 수 있음
 * - 실기기 없이는 실제 추론 확인 불가 → 본 예제는 상태/호출 구조를 Mock으로 시뮬레이션
 *
 * ## AppFunctions (#169, 2026-12-02 — appfunctions/ 하위 패키지)
 * - 개요: https://developer.android.com/ai/appfunctions · 추가 방법: https://developer.android.com/ai/appfunctions/add-appfunctions
 * - 릴리스: https://developer.android.com/jetpack/androidx/releases/appfunctions (1.0.0 정식 2026-11-18)
 * - 원문 사례: AW #752 John O'Reilly "Exposing Confetti sessions and bookmarks to AI agents using Android AppFunctions"
 *   https://johnoreilly.dev/posts/confetti-appfunctions/ · AW #754 BikeShare 온디바이스 에이전트(에이전트 쪽은 범위 밖)
 * - 소스 대조: appfunctions 1.0.0 sources(AppFunctionManager.getInstance · AppSearchAppFunctionReader · AppFunctionService ·
 *   AppFunctionExecutionDispatcher) · appfunctions-compiler 1.0.0 sources(AppFunctionCompilerOptions · ServiceEntryPointProcessor ·
 *   LegacySchemaXmlGenerator) · AOSP android-16.0.0_r1 frameworks/base AppFunctionManager · CallerValidatorImpl,
 *   packages/modules/AppSearch AppsUtil(v1/v2 속성 고르기)
 * 구성: `@AppFunctionServiceEntryPoint` 추상 서비스(BaseSampleNoteAppFunctionService) + `@AppFunctionDeclaration` 4개 + `@AppFunctionSerializable` Note.
 *   KSP(appfunctions-compiler, app 에만)가 구체 서비스 · inventory · `$NoteFactory` · assets XML 을 만들고 매니페스트에 서비스를 등록한다.
 *   의존성은 사용자 승인(2026-12-02). appfunctions-testing 은 Robolectric 4.17-beta-3 을 끌고 와 넣지 않았다
 * 다른 예제 영향(의존성만 붙인 단계 — snap 대조): app 클래스 · KSP 산출물 기존 9,103개 해시 동일(새 파일은 빈 컴포넌트 레지스트리 2종 ×
 *   클래스/소스 × debug/release = 8), 최종 해석 버전이 바뀐 기존 아티팩트 0 · 새 8(appfunctions · appsearch 2 · coroutines-guava ·
 *   jsr305 · j2objc · checker-qual · auto-service-annotations — guava 는 이미 33.3.1-android), 병합 매니페스트 +uses-library(required=false) ·
 *   property · receiver(exported=false), app HotSwan SKIPPED 동일(coordinator 줄은 그 모듈이 다시 컴파일될 때만 찍힘), 소스 경고 동일.
 *   release APK(서명 전) 31,919,921 → 32,349,233 B(+429KB). debug APK 는 증분 dex 라 비교에서 뺐다
 * 실측(Pixel 8 API 36 에뮬 BE2A.250530 · AppSearch 모듈 360527520, debug · release 같음):
 * - getInstance → 플랫폼(API 36) 경로 인스턴스. Pixel Tablet API 35 는 /system_ext 에 확장 라이브러리가 없어 null(화면은 조건만)
 * - **색인**: v2 XML(`android.app.appfunctions.v2`)만 두면 플랫폼 색인 0(dumpsys app_function 비어 있음). AOSP AppsUtil 은 동적 스키마가
 *   정의된 경우에만 v2 를 읽는다. KSP 인자 `appfunctions:generateV1Xml=true` 로 `-v1.xml` 을 만들고 서비스에 `android.app.appfunctions`
 *   속성으로 걸자 네 함수가 옛 형식(AppFunctionStaticMetadata — functionId · enabledByDefault 만)으로 색인됐다
 * - **SDK 경로(Jetpack AppFunctionManager)**: searchAppFunctions 0개 — AppSearchAppFunctionReader 가 `AppFunctionMetadataDocument`(v2)만
 *   거른다. executeAppFunction 도 먼저 메타데이터를 조회해 AppFunctionFunctionNotFoundException. 새 AppSearch 모듈이 있는 기기에서 결과가 나온다
 * - **플랫폼 경로(android.app.appfunctions, API 36)**: 같은 패키지는 권한 없이 실행(CallerValidatorImpl). 생성 서비스는 앱 안 inventory 로
 *   메타데이터를 읽어 실제로 돈다 — createNote → Note 반환, 빈 제목 → AppFunctionInvalidArgumentException(1001), 예상 못 한 예외 →
 *   AppFunctionAppUnknownException(3000) + 원래 메시지(앱은 안 죽음), 기본 꺼짐 → AppFunctionDisabledException(1002), setAppFunctionEnabled
 *   ENABLED → 실행 · DEFAULT → 선언값(꺼짐)으로
 * - **생략한 매개변수**: listNotes(limit: Int = 3) 를 limit 없이 부르면 함수에 0 이 도착(Kotlin 기본값 아님) — 본문에서 기본값을 다시 정한다.
 *   생성 XML 에서 기본값 있는 매개변수만 isRequired=false, `content: String?` 는 nullable 인데도 isRequired=true
 * - **스레드**: suspend 든 아니든 함수는 main(생성 서비스 스코프 Dispatchers.Main)
 * - **ID 상수**: 생성 서비스 companion 의 `FUNCTION_ID_*`(문서 예시의 `…Ids` 클래스는 1.0.0 생성물에 없음)
 * - **셸**: 이 이미지의 `cmd app_function` 은 "No shell command implementation." — 문서의 list/execute 명령은 더 새 플랫폼용, dumpsys 로 확인
 * - ⚠️ **HotSwan(debug)**: 생성 `$NoteFactory` 를 재작성하면 인터프리터가 등록하지 못해("class '$NoteFactory' not registered — returning default")
 *   반환값 직렬화가 실패 → 호출자는 AppFunctionAppUnknownException("Something went wrong when executing an app function"). 생성 직렬화기 ·
 *   inventory 를 hotSwanCompiler exclude 로 뺐다(release 는 원래 정상)
 */
