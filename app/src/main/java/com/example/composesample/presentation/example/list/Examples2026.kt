package com.example.composesample.presentation.example.list

import com.example.composesample.util.ConstValue
import com.example.composesample.presentation.example.model.ExampleObject

val examples2026 = listOf(
    ExampleObject(
        lastUpdate = "26. 01. 10",
        title = "Quick Settings Tile",
        description = "빠른 설정 타일을 활용한 마이크로 인터랙션 패턴 구현",
        blogUrl = blogUrl(194),
        exampleType = ConstValue.QuickSettingsTileExample
    ),
    ExampleObject(
        lastUpdate = "26. 01. 17",
        title = "Fancy TopAppBar",
        description = "Collapsing Toolbar와 다양한 스크롤 동작을 가진 고급 TopAppBar 구현",
        blogUrl = blogUrl(195),
        exampleType = ConstValue.FancyTopAppBarExample
    ),
    ExampleObject(
        lastUpdate = "26. 01. 19",
        title = "Canvas Shapes & Animations",
        description = "Canvas를 활용한 도형 그리기와 애니메이션 기초",
        blogUrl = blogUrl(196),
        exampleType = ConstValue.CanvasShapesExample
    ),
    ExampleObject(
        lastUpdate = "26. 01. 20",
        title = "Responsive TabRow",
        description = "SubcomposeLayout을 활용한 반응형 탭 구현",
        blogUrl = blogUrl(197),
        exampleType = ConstValue.ResponsiveTabRowExample
    ),
    ExampleObject(
        lastUpdate = "26. 01. 25",
        title = "Custom Text Rendering",
        description = "TextMeasurer와 Canvas를 활용한 커스텀 텍스트 렌더링",
        blogUrl = blogUrl(198),
        exampleType = ConstValue.CustomTextRenderingExample
    ),
    ExampleObject(
        lastUpdate = "26. 01. 26",
        title = "Swipe to Dismiss (Material 3)",
        description = "Material 3의 SwipeToDismissBox를 활용한 스와이프 제스처",
        blogUrl = blogUrl(199),
        exampleType = ConstValue.SwipeToDismissM3Example
    ),
    ExampleObject(
        lastUpdate = "26. 12. 08",
        title = "Shared Element Transitions",
        description = "화면 간 요소를 부드럽게 전환하는 공유 요소 애니메이션 · 컨테이너 vs 요소 · 칩 잘림(scaleToBounds) · 두 목록의 같은 key",
        blogUrl = blogUrl(200),
        exampleType = ConstValue.SharedElementTransitionExample
    ),
    ExampleObject(
        lastUpdate = "26. 02. 07",
        title = "Dial Component",
        description = "Canvas로 구현하는 원형 다이얼: 범위 설정, 스냅, 멀티턴",
        blogUrl = blogUrl(201),
        exampleType = ConstValue.DialComponentExample
    ),
    ExampleObject(
        lastUpdate = "26. 11. 27",
        title = "Embedded Photo Picker",
        description = "앱 내에서 직접 포토 피커를 임베드하여 사진/영상을 선택하는 방법 + 실물 탭(photopicker-embedded alpha03 EmbeddedPhotoPickerView) — 열린 세션은 새 설정을 무시하고 setProvider 로 다시 열기, 다시 연 세션은 선택이 비어도 앞 권한은 남음, visibility 자동 전달",
        blogUrl = blogUrl(190),
        exampleType = ConstValue.EmbeddedPhotoPickerExample
    ),
    ExampleObject(
        lastUpdate = "26. 02. 16",
        title = "CompositionLocal Tree Visualization",
        description = "Composition Tree에서 CompositionLocal의 데이터 흐름, 룩업, 섀도잉을 시각화",
        blogUrl = blogUrl(191),
        exampleType = ConstValue.CompositionLocalTreeExample
    ),
    ExampleObject(
        lastUpdate = "26. 10. 15",
        title = "Retain API (Goodbye ViewModel)",
        description = "retain 실물로 재생성 보존·RetainObserver 콜백 순서·탭별 보존 저장소 실측",
        blogUrl = blogUrl(192),
        exampleType = ConstValue.RetainApiExample
    ),
    ExampleObject(
        lastUpdate = "26. 02. 22",
        title = "Custom TopAppBarScrollBehavior",
        description = "RecyclerView 스크롤 이벤트를 커스텀 TopAppBarScrollBehavior로 처리하는 패턴",
        blogUrl = blogUrl(193),
        exampleType = ConstValue.CustomScrollBehaviorExample
    ),
    ExampleObject(
        lastUpdate = "26. 02. 28",
        title = "Sticker Canvas (Gestures & Physics)",
        description = "드래그·핀치·회전·스프링 물리로 구현한 스티커 캔버스",
        blogUrl = blogUrl(202),
        exampleType = ConstValue.StickerCanvasExample
    ),
    ExampleObject(
        lastUpdate = "26. 03. 04",
        title = "Large Content Viewer",
        description = "iOS Large Content Viewer를 Compose로 구현, 키보드·스크린 리더 지원",
        blogUrl = blogUrl(203),
        exampleType = ConstValue.LargeContentViewerExample
    ),
    ExampleObject(
        lastUpdate = "26. 03. 11",
        title = "Motion Blur (Spinning Wheel)",
        description = "스피닝 휠 모션 블러 — Ghost Frames, BlurMaskFilter, RenderEffect 비교",
        blogUrl = blogUrl(204),
        exampleType = ConstValue.MotionBlurExample
    ),
    ExampleObject(
        lastUpdate = "26. 03. 15",
        title = "LocalContext for Strings (Anti-Pattern)",
        description = "Compose 문자열에 LocalContext 사용 금지 — stringResource vs UiText 패턴",
        blogUrl = blogUrl(205),
        exampleType = ConstValue.LocalContextStringsExample
    ),
    ExampleObject(
        lastUpdate = "26. 11. 27",
        title = "Embedded Photo Picker (Compose 통합)",
        description = "BottomSheet 포토 피커 통합 아키텍처와 선택 동기화·URI 수명 관리 패턴 + 실물 탭(EmbeddedPhotoPicker alpha03) — deselectUri 뒤 0.5초에 회수 콜백, 같은 state 로 피커를 새로 만들면 API 36 크래시와 치우고 다시 놓기, 닫을 때 오는 onError, 스크롤 밖까지 그려지는 SurfaceView",
        blogUrl = "",
        exampleType = ConstValue.EmbeddedPickerComposeExample
    ),
    ExampleObject(
        lastUpdate = "26. 03. 22",
        title = "Rebound - 리컴포지션 모니터링",
        description = "역할 기반 리컴포지션 예산 할당으로 과도한 리컴포지션 감지 (Screen/Leaf/Animated 등)",
        blogUrl = "",
        exampleType = ConstValue.ReboundExample
    ),
    ExampleObject(
        lastUpdate = "26. 03. 23",
        title = "Coroutine Flow Testing (Turbine)",
        description = "StateFlow는 독립 테스트로, SharedFlow는 Turbine으로 검증하는 코루틴 테스트 패턴",
        blogUrl = "",
        exampleType = ConstValue.TurbineFlowTestExample
    ),
    ExampleObject(
        lastUpdate = "26. 03. 24",
        title = "Compose Preview Internals",
        description = "@Preview 렌더링 파이프라인과 MultiPreview·PreviewParameter 고급 활용",
        blogUrl = "",
        exampleType = ConstValue.PreviewInternalsExample
    ),
    ExampleObject(
        lastUpdate = "26. 03. 30",
        title = "AnimatedContent 심화",
        description = "탭 전환·숫자 카운터 등 AnimatedContent의 transitionSpec 패턴 비교",
        blogUrl = "",
        exampleType = ConstValue.AnimatedContentExample
    ),
    ExampleObject(
        lastUpdate = "26. 03. 27",
        title = "Startup Optimization",
        description = "App Startup·Baseline Profile·Koin 지연 초기화로 앱 시작 속도 최적화",
        blogUrl = "",
        exampleType = ConstValue.StartupOptimizationExample
    ),
    ExampleObject(
        lastUpdate = "26. 10. 08",
        title = "Remember Patterns",
        description = "rememberSaveable·rememberSerializable 저장 비교와 효과 패턴",
        blogUrl = "",
        exampleType = ConstValue.RememberPatternsExample
    ),
    ExampleObject(
        lastUpdate = "26. 04. 01",
        title = "LazyStaggeredGrid (폭포수 그리드)",
        description = "LazyVerticalStaggeredGrid로 Pinterest 스타일 폭포수 레이아웃 구현",
        blogUrl = "",
        exampleType = ConstValue.LazyStaggeredGridExample
    ),
    ExampleObject(
        lastUpdate = "26. 04. 02",
        title = "Adaptive Layout (WindowSizeClass)",
        description = "WindowSizeClass로 폰·태블릿·폴더블에 반응하는 적응형 레이아웃 구현",
        blogUrl = "",
        exampleType = ConstValue.AdaptiveLayoutExample
    ),
    ExampleObject(
        lastUpdate = "26. 04. 02",
        title = "Custom Layout (MeasurePolicy)",
        description = "Layout + MeasurePolicy로 직접 측정·배치하는 커스텀 레이아웃 구현",
        blogUrl = "",
        exampleType = ConstValue.CustomLayoutExample
    ),
    ExampleObject(
        lastUpdate = "26. 10. 19",
        title = "Dynamic App Links",
        description = "동적 App Links 규칙 시뮬레이션과 커스텀 스킴 딥링크 실제 수신",
        blogUrl = "",
        exampleType = ConstValue.DynamicAppLinksExample
    ),
    ExampleObject(
        lastUpdate = "26. 04. 02",
        title = "Screenshot Testing (Paparazzi / Roborazzi)",
        description = "Paparazzi·Roborazzi로 Compose UI 스크린샷 회귀 테스트",
        blogUrl = "",
        exampleType = ConstValue.ScreenshotTestingExample
    ),
    ExampleObject(
        lastUpdate = "26. 04. 02",
        title = "Compose Snapshot System",
        description = "State<T> 내부 동작 — Snapshot 격리 모델과 derivedStateOf 최적화",
        blogUrl = "",
        exampleType = ConstValue.ComposeSnapshotExample
    ),
    ExampleObject(
        lastUpdate = "26. 04. 02",
        title = "Compose UI Testing",
        description = "createComposeRule·onNodeWithTag 등 Compose UI 테스트 패턴 가이드",
        blogUrl = "",
        exampleType = ConstValue.ComposeTestingExample
    ),
    ExampleObject(
        lastUpdate = "26. 04. 02",
        title = "Predictive Back Gesture",
        description = "PredictiveBackHandler로 엣지 스와이프 진행률을 애니메이션과 연동 (Android 14+)",
        blogUrl = "",
        exampleType = ConstValue.PredictiveBackExample
    ),
    ExampleObject(
        lastUpdate = "26. 04. 02",
        title = "Spring / Tween / Snap 애니메이션",
        description = "AnimationSpec 4종(spring/tween/snap/keyframes)의 움직임 차이 비교",
        blogUrl = "",
        exampleType = ConstValue.SpringTweenSnapExample
    ),
    ExampleObject(
        lastUpdate = "26. 10. 07",
        title = "Haptic Feedback",
        description = "진동 타입 비교와 Compose 1.12 클릭음 자동 재생·구역별 끄기",
        blogUrl = "",
        exampleType = ConstValue.HapticFeedbackExample
    ),
    ExampleObject(
        lastUpdate = "26. 04. 02",
        title = "Stability Annotations (@Stable / @Immutable)",
        description = "@Stable·@Immutable로 불필요한 리컴포지션을 막는 안정성 분석 패턴",
        blogUrl = "",
        exampleType = ConstValue.StabilityAnnotationsExample
    ),
    ExampleObject(
        lastUpdate = "26. 04. 03",
        title = "Rich Content in Text Input",
        description = "receiveContent로 TextField에 이미지·파일 붙여넣기 처리하는 패턴",
        blogUrl = "",
        exampleType = ConstValue.RichContentTextInputExample
    ),
    ExampleObject(
        lastUpdate = "26. 11. 25",
        title = "FlowRow / FlowColumn (Compose Flexbox)",
        description = "FlowRow 줄바꿈 배치와 FlowColumn 세로 흐름 + Compose 1.13 FlexBox 와 나란히(기본값 · maxItemsInEachLine · grow/shrink · fill)",
        blogUrl = "",
        exampleType = ConstValue.FlowRowLayoutExample
    ),
    ExampleObject(
        lastUpdate = "26. 04. 03",
        title = "Preview-only Composable (@RequiresOptIn)",
        description = "@RequiresOptIn으로 Preview 전용 Composable 오사용을 컴파일 타임 차단",
        blogUrl = "",
        exampleType = ConstValue.PreviewOnlyAnnotationExample
    ),
    ExampleObject(
        lastUpdate = "26. 10. 12",
        title = "Coroutine Bridges (콜백 → suspend 변환)",
        description = "콜백·사용자 응답을 suspend 로 기다리는 브리지와 취소 시 정리",
        blogUrl = "",
        exampleType = ConstValue.CoroutineBridgesExample
    ),
    ExampleObject(
        lastUpdate = "26. 12. 03",
        title = "Compose Loaders (수학 곡선 애니메이션)",
        description = "Canvas와 삼각함수로 구현한 수학 로딩 애니메이션 6종 + 3D 궤도 로더(z 로 원근 · 크기 · 그리는 순서를 정하는 화가 알고리즘, 정렬을 바꿔 픽셀로 세기, 프레임마다 새로 만드는 브러시 · 점 객체의 비용 측정)",
        blogUrl = "",
        exampleType = ConstValue.ComposeLoadersExample
    ),
    ExampleObject(
        lastUpdate = "26. 04. 09",
        title = "TextField Max Length 숨겨진 버그",
        description = "maxLength()가 프로그래매틱 state 변경엔 미적용되는 버그와 해결책",
        blogUrl = blogUrl(207),
        exampleType = ConstValue.TextFieldMaxLengthExample
    ),
    ExampleObject(
        lastUpdate = "26. 04. 14",
        title = "Kotlin Name-Based Destructuring",
        description = "Kotlin 2.3.20 이름 기반 구조 분해로 리팩토링 안전성 확보",
        blogUrl = "",
        exampleType = ConstValue.NameBasedDestructuringExample
    ),
    ExampleObject(
        lastUpdate = "26. 12. 24",
        title = "Foundation Style API (Compose 1.11 → 1.14.0-alpha03)",
        description = "stylePropertyOf + StyleResolver 상태별 스타일 · 상태 블록 레이어 규칙",
        blogUrl = "",
        exampleType = ConstValue.FoundationStyleApiExample
    ),
    ExampleObject(
        lastUpdate = "26. 11. 26",
        title = "Material 3 Expressive (1.4 · 1.5)",
        description = "M3 1.5.0 정식 Wavy 진행 표시 · SplitButton · FloatingToolbar · Hero 캐러셀 실측과 SecureTextField 난독화 모드",
        blogUrl = "",
        exampleType = ConstValue.Material3ExpressiveExample
    ),
    ExampleObject(
        lastUpdate = "26. 04. 28",
        title = "Flow Operators (Buffer/Conflate/Debounce/Sample)",
        description = "buffer/conflate/debounce/sample Flow 속도 제어 연산자 비교",
        blogUrl = "",
        exampleType = ConstValue.FlowOperatorsExample
    ),
    ExampleObject(
        lastUpdate = "26. 06. 05",
        title = "Flow onEachBatch (배치 집계)",
        description = "onEachBatch로 원소를 배치 처리 — 단건 vs bulk insert 비교",
        blogUrl = "",
        exampleType = ConstValue.FlowBatchingExample
    ),
    ExampleObject(
        lastUpdate = "26. 06. 08",
        title = "코루틴 Race Condition 방지",
        description = "비보호/Atomic/Mutex/단일스레드 race condition 보호 전략 비교",
        blogUrl = "",
        exampleType = ConstValue.RaceConditionExample
    ),
    ExampleObject(
        lastUpdate = "26. 06. 15",
        title = "Kotlin Select Expressions",
        description = "select { }로 여러 suspending 작업을 경쟁시켜 최속 결과 채택",
        blogUrl = "",
        exampleType = ConstValue.SelectExpressionExample
    ),
    ExampleObject(
        lastUpdate = "26. 04. 27",
        title = "Modifier Order in Compose",
        description = "modifier 순서에 따른 layout/draw/hit-test 결과 차이 비교",
        blogUrl = blogUrl(208),
        exampleType = ConstValue.ModifierOrderExample
    ),
    ExampleObject(
        lastUpdate = "26. 04. 23",
        title = "Gemini Nano (ML Kit GenAI 온디바이스)",
        description = "ML Kit GenAI Feature Availability와 Cloud fallback 라우팅 Mock 데모",
        blogUrl = "",
        exampleType = ConstValue.GeminiNanoExample
    ),
    ExampleObject(
        lastUpdate = "26. 04. 22",
        title = "Month Picker Dial (Airbnb ChromaDial)",
        description = "Canvas + atan2로 구현한 Airbnb 스타일 원형 월 선택기",
        blogUrl = "",
        exampleType = ConstValue.MonthPickerDialExample
    ),
    ExampleObject(
        lastUpdate = "26. 11. 05",
        title = "Koin Compiler Plugin (컴파일 타임 DI 그래프 검사)",
        description = "빠진 정의를 빌드에서 막는 Koin 컴파일러 플러그인과 실행 중에만 드러나는 경계",
        blogUrl = "",
        exampleType = ConstValue.KoinCompilerPluginExample
    ),
    ExampleObject(
        lastUpdate = "26. 05. 26",
        title = "Room Database Indices 성능 비교",
        description = "단일/복합 인덱스와 무인덱스 테이블의 응답 시간 비교",
        blogUrl = "",
        exampleType = ConstValue.RoomIndexExample
    ),
    ExampleObject(
        lastUpdate = "26. 05. 21",
        title = "Room FTS4 vs LIKE 검색 성능 비교",
        description = "@Fts4 MATCH와 LIKE 전체 스캔의 응답 시간·결과 수 비교",
        blogUrl = "",
        exampleType = ConstValue.RoomFtsSearchExample
    ),
    ExampleObject(
        lastUpdate = "26. 04. 29",
        title = "Multi-Table Inserts in Room",
        description = "withTransaction으로 4개 테이블 원자적 insert, 실패 시 롤백",
        blogUrl = "",
        exampleType = ConstValue.MultiTableInsertExample
    ),
    ExampleObject(
        lastUpdate = "26. 12. 29",
        title = "Biometric Auth in Compose",
        description = "가용성 · 폴백 · 본문 목록 한도 · 권한 함정 · Class3 실제 암호화/서명",
        blogUrl = "",
        exampleType = ConstValue.BiometricAuthExample
    ),
    ExampleObject(
        lastUpdate = "26. 05. 04",
        title = "Accessible Focus Indicator (Indication API)",
        description = "키보드/D-pad 사용자를 위한 포커스 시각화 4가지 비교",
        blogUrl = "",
        exampleType = ConstValue.AccessibleFocusIndicatorExample
    ),
    ExampleObject(
        lastUpdate = "26. 11. 16",
        title = "Document Editing TextField",
        description = "TextFieldState 심화 — Undo/Redo, 선택 조작, 서식 편집(addStyle)",
        blogUrl = "",
        exampleType = ConstValue.DocumentEditingTextFieldExample
    ),
    ExampleObject(
        lastUpdate = "26. 05. 08",
        title = "Particle Emitter (물리 기반 파티클)",
        description = "Canvas + withFrameNanos로 구현한 물리 기반 파티클 시스템",
        blogUrl = "",
        exampleType = ConstValue.ParticleEmitterExample
    ),
    ExampleObject(
        lastUpdate = "26. 05. 07",
        title = "Syntax Highlighting (간소화 데모)",
        description = "정규식 토크나이저로 구현한 Kotlin 코드 하이라이팅 미니 데모",
        blogUrl = "",
        exampleType = ConstValue.SyntaxHighlightingExample
    ),
    ExampleObject(
        lastUpdate = "26. 10. 28",
        title = "App Security 실무 (Cert Pinning + KeyStore AES-GCM + Play Integrity)",
        description = "실제 TLS 핀·인증서 차단 목록 검사 시점·KeyStore·Play Integrity 비교",
        blogUrl = "",
        exampleType = ConstValue.AppSecurityExample
    ),
    ExampleObject(
        lastUpdate = "26. 11. 20",
        title = "Nav3 ViewModel Scope",
        description = "Navigation 3의 ViewModel 스코프 변화 비교 + 엔트리 데코레이터 실물",
        blogUrl = "",
        exampleType = ConstValue.Nav3ViewModelScopeExample
    ),
    ExampleObject(
        lastUpdate = "26. 11. 20",
        title = "Nav3 SavedStateHandle 크래시 & 복원",
        description = "NavKey에 복합 객체를 담을 때의 크래시와 안전한 대안 + 실물 저장 · 복원",
        blogUrl = "",
        exampleType = ConstValue.Nav3SavedStateHandleExample
    ),
    ExampleObject(
        lastUpdate = "26. 05. 13",
        title = "Hardware-Backed Keystore 검증",
        description = "AndroidKeyStore 키의 TEE/StrongBox 보관 여부 런타임 진단",
        blogUrl = "",
        exampleType = ConstValue.HardwareKeystoreExample
    ),
    ExampleObject(
        lastUpdate = "26. 07. 09",
        title = "Screenshot Detection (Android 14 콜백 vs 레거시 MediaStore)",
        description = "registerScreenCaptureCallback과 레거시 MediaStore 캡처 감지 비교",
        blogUrl = "",
        exampleType = ConstValue.ScreenshotDetectionExample
    ),
    ExampleObject(
        lastUpdate = "26. 07. 21",
        title = "IPC / Exported Component 보안 진단",
        description = "exported 컴포넌트 스캔 진단과 PendingIntent 변조 가능성 비교",
        blogUrl = "",
        exampleType = ConstValue.IpcExportedComponentExample
    ),
    ExampleObject(
        lastUpdate = "26. 05. 12",
        title = "Compose Animations Showcase (카탈로그)",
        description = "공통 duration/easing 슬라이더로 5가지 모션 패턴을 한 화면에서 동시 비교",
        blogUrl = "",
        exampleType = ConstValue.AnimationsShowcaseExample
    ),
    ExampleObject(
        lastUpdate = "26. 10. 01",
        title = "Per-Item ViewModels in Compose",
        description = "아이템별 ViewModel — 수작업 Store와 lifecycle 2.11 공식 API 대조",
        blogUrl = "",
        exampleType = ConstValue.PerItemViewModelExample
    ),
    ExampleObject(
        lastUpdate = "26. 12. 24",
        title = "Shared Element Debug Tooling (Compose 1.11 → 1.14)",
        description = "디버그 설정 CompositionLocal 로 SharedTransition 매칭 시각화",
        blogUrl = "",
        exampleType = ConstValue.SharedElementDebugToolingExample
    ),
    ExampleObject(
        lastUpdate = "26. 12. 01",
        title = "AGSL Shader Live Tuning",
        description = "RuntimeShader + renderEffect로 AGSL 셰이더 실시간 튜닝 + API 36 RuntimeColorFilter",
        blogUrl = "",
        exampleType = ConstValue.AgslShaderTuningExample
    ),
    ExampleObject(
        lastUpdate = "26. 05. 28",
        title = "Type-Safe Feature Flag",
        description = "sealed class 기반 type-safe flag와 StateFlow reactive 토글 구현",
        blogUrl = "",
        exampleType = ConstValue.FeatureFlagExample
    ),
    ExampleObject(
        lastUpdate = "26. 06. 04",
        title = "Compose Autofill (semantics API)",
        description = "semantics contentType으로 TextField에 자동완성 힌트 부여",
        blogUrl = "",
        exampleType = ConstValue.AutofillExample
    ),
    ExampleObject(
        lastUpdate = "26. 06. 09",
        title = "StrictMode 위반 감지",
        description = "디스크/네트워크 I/O와 Closeable 누수를 penaltyListener로 실시간 수집",
        blogUrl = "",
        exampleType = ConstValue.StrictModeExample
    ),
    ExampleObject(
        lastUpdate = "26. 10. 12",
        title = "Advanced Ktor Config (Auth/Retry)",
        description = "MockEngine으로 Auth 갱신·재시도 백오프와 오리진 페일오버 정책 검증",
        blogUrl = "",
        exampleType = ConstValue.KtorAdvancedConfigExample
    ),
    ExampleObject(
        lastUpdate = "26. 06. 19",
        title = "Kotlin 2.4 Language Features",
        description = "컬렉션 리터럴과 컨텍스트 파라미터 등 Kotlin 2.4 신규 문법",
        blogUrl = "",
        exampleType = ConstValue.Kotlin24FeaturesExample
    ),
    ExampleObject(
        lastUpdate = "26. 06. 22",
        title = "How Compose Works (내부 동작)",
        description = "Compose 선언형 UI의 컴파일러 변환·SlotTable·Snapshot 파이프라인 시연",
        blogUrl = "",
        exampleType = ConstValue.HowComposeWorksExample
    ),
    ExampleObject(
        lastUpdate = "26. 07. 15",
        title = "RememberObserver / Composition Lifecycle",
        description = "remember 객체의 RememberObserver 콜백 발화 시점을 실동작 시연",
        blogUrl = "",
        exampleType = ConstValue.RememberObserverExample
    ),
    ExampleObject(
        lastUpdate = "26. 08. 12",
        title = "Composition Observer (왜 리컴포즈됐나)",
        description = "CompositionObserver·Snapshot 관찰 API로 리컴포지션 원인을 인과 로그로 추적",
        blogUrl = "",
        exampleType = ConstValue.CompositionObserverExample
    ),
    ExampleObject(
        lastUpdate = "26. 06. 23",
        title = "Coil 3 이미지 로딩 & 캐시",
        description = "Coil 3의 AsyncImage 상태 표시와 캐시 정책 핵심 패턴 시연",
        blogUrl = "",
        exampleType = ConstValue.Coil3ImageExample
    ),
    ExampleObject(
        lastUpdate = "26. 06. 24",
        title = "Preview-Driven Screenshot Testing",
        description = "@Preview 기반 locale×fontScale×theme 스크린샷 매트릭스 자동 파생",
        blogUrl = "",
        exampleType = ConstValue.PreviewDrivenScreenshotExample
    ),
    ExampleObject(
        lastUpdate = "26. 11. 18",
        title = "Freehand Drawing (Signature Canvas)",
        description = "중간점(historical) · 다음 위치 예측까지 그리는 자유 곡선과 MVI Undo/Redo",
        blogUrl = "",
        exampleType = ConstValue.FreehandDrawingExample
    ),
    ExampleObject(
        lastUpdate = "26. 07. 10",
        title = "Advanced Repository Pattern",
        description = "Memory→Disk→Network 우선순위 Repository 패턴과 캐시 무효화 비교",
        blogUrl = "",
        exampleType = ConstValue.AdvancedRepositoryPatternExample
    ),
    ExampleObject(
        lastUpdate = "26. 07. 16",
        title = "Media3 비디오 재생 (ExoPlayer)",
        description = "ExoPlayer + PlayerView를 Compose에 통합해 네트워크 비디오 재생",
        blogUrl = "",
        exampleType = ConstValue.Media3VideoPlayerExample
    ),
    ExampleObject(
        lastUpdate = "26. 11. 19",
        title = "Realtime Waveform Canvas (ECG/PPG)",
        description = "생체신호 파형(ECG/PPG) 링 버퍼 렌더링과 graphicsLayer 로 좁히는 다시 기록 범위",
        blogUrl = "",
        exampleType = ConstValue.WaveformCanvasExample
    ),
    ExampleObject(
        lastUpdate = "26. 07. 31",
        title = "백그라운드 위치 추적 (Foreground Service + WorkManager)",
        description = "Foreground Service 위치 추적과 WorkManager의 한계를 대조",
        blogUrl = "",
        exampleType = ConstValue.BackgroundLocationExample
    ),
    ExampleObject(
        lastUpdate = "26. 08. 03",
        title = "LazyList contentType 재사용 풀 함정",
        description = "contentType에 고유값을 넘기면 재사용 풀이 무력화되는 메모리 누수 실측",
        blogUrl = blogUrl(206),
        exampleType = ConstValue.LazyListReusePoolExample
    ),
    ExampleObject(
        lastUpdate = "26. 10. 27",
        title = "Compose Grid API (non-lazy 2D 레이아웃)",
        description = "Grid 2차원 트랙 레이아웃 — 좌표·이름 붙인 영역 배치와 겹침·순서 함정",
        blogUrl = blogUrl(209),
        exampleType = ConstValue.GridLayoutExample
    ),
    ExampleObject(
        lastUpdate = "26. 08. 06",
        title = "Compose MediaQuery API (선언적 환경 적응)",
        description = "Compose 1.11 MediaQuery로 환경 조건을 람다로 질의하는 실험 API",
        blogUrl = "",
        exampleType = ConstValue.MediaQueryExample
    ),
    ExampleObject(
        lastUpdate = "26. 08. 11",
        title = "Paging3 RemoteMediator (오프라인 우선 페이징)",
        description = "네트워크+DB 이중 소스로 DB를 단일 진실 공급원 삼는 페이징 구성",
        blogUrl = "",
        exampleType = ConstValue.RemoteMediatorExample
    ),
    ExampleObject(
        lastUpdate = "26. 08. 13",
        title = "Slot Tree Inspector (컴포지션 구조 덤프)",
        description = "compositionData를 순회해 슬롯 그룹을 함수명·파일·줄번호로 해석",
        blogUrl = "",
        exampleType = ConstValue.SlotTreeInspectorExample
    ),
    ExampleObject(
        lastUpdate = "26. 08. 14",
        title = "2D 경로 애니메이션 (Arc / Spline)",
        description = "두 점 사이를 직선이 아닌 호·스플라인으로 잇는 경로 제어 스펙",
        blogUrl = "",
        exampleType = ConstValue.ArcPathAnimationExample
    ),
    ExampleObject(
        lastUpdate = "26. 08. 15",
        title = "Flow 레이아웃 오버플로 제어",
        description = "FlowRow의 maxLines·펼치기 표시와 ContextualFlowRow 지연 생성 실측",
        blogUrl = "",
        exampleType = ConstValue.FlowOverflowExample
    ),
    ExampleObject(
        lastUpdate = "26. 08. 16",
        title = "Recomposer 레지스트리 관찰",
        description = "runningRecomposers와 등록 옵저버로 컴포지션 등록/해제를 실시간 관찰",
        blogUrl = "",
        exampleType = ConstValue.RecomposerRegistryExample
    ),
    ExampleObject(
        lastUpdate = "26. 12. 10",
        title = "Perfetto 코루틴/Flow 트레이싱",
        description = "동기 구간 스레드 함정 · traceCoroutine · 리컴포지션 원인 트레이싱(어느 쓰기가 어느 리더를 다시 그렸나) 실측",
        blogUrl = "",
        exampleType = ConstValue.PerfettoTracingExample
    ),
    ExampleObject(
        lastUpdate = "26. 08. 18",
        title = "IME 인터랙티브 제어",
        description = "드래그로 키보드를 여닫는 imeNestedScroll과 IME 애니메이션 진행률 동기화",
        blogUrl = "",
        exampleType = ConstValue.ImeNestedScrollExample
    ),
    ExampleObject(
        lastUpdate = "26. 08. 19",
        title = "간접 포인터 입력 파이프라인",
        description = "트랙패드 원시 입력 캡처와 Pan/Scale 표준 파이프라인 대조",
        blogUrl = "",
        exampleType = ConstValue.IndirectPointerExample
    ),
    ExampleObject(
        lastUpdate = "26. 08. 20",
        title = "kotlin.time 시간 API",
        description = "벽시계 Instant와 단조시계 TimeSource 대조, 테스트 시계로 대기 없이 시간 전진",
        blogUrl = "",
        exampleType = ConstValue.KotlinTimeApiExample
    ),
    ExampleObject(
        lastUpdate = "26. 08. 24",
        title = "Sealed 인터페이스 도메인 에러 처리",
        description = "예외 대신 sealed interface로 실패를 반환하고 when으로 모든 처리를 강제",
        blogUrl = "",
        exampleType = ConstValue.SealedDomainErrorExample
    ),
    ExampleObject(
        lastUpdate = "26. 08. 25",
        title = "좌표 기반 스포트라이트 오버레이",
        description = "타깃 좌표를 모아 스크림에 구멍을 뚫는 단계별 스포트라이트 오버레이",
        blogUrl = "",
        exampleType = ConstValue.SpotlightOverlayExample
    ),
    ExampleObject(
        lastUpdate = "26. 08. 31",
        title = "스크린샷 테스트 이미지 결정론화",
        description = "회차마다 달라지는 네트워크 이미지를 프리뷰 핸들러로 고정해 스크린샷 결정론화",
        blogUrl = "",
        exampleType = ConstValue.DeterministicImageTestExample
    ),
    ExampleObject(
        lastUpdate = "26. 09. 01",
        title = "센서 퓨전 나침반",
        description = "회전 벡터 센서 방위각 파이프라인, 화면 회전 보정과 랩어라운드 필터 함정",
        blogUrl = "",
        exampleType = ConstValue.SensorFusionCompassExample
    ),
    ExampleObject(
        lastUpdate = "26. 09. 02",
        title = "Live Updates 알림",
        description = "ProgressStyle 세그먼트·포인트·트래커 알림과 API 36 미만 폴백 실측",
        blogUrl = "",
        exampleType = ConstValue.LiveUpdateNotificationExample
    ),
    ExampleObject(
        lastUpdate = "26. 09. 03",
        title = "Picture-in-Picture compat",
        description = "PiP 파라미터 compat의 버전별 필드 절삭 규칙과 종횡비 허용 범위 실측",
        blogUrl = "",
        exampleType = ConstValue.PictureInPictureExample
    ),
    ExampleObject(
        lastUpdate = "26. 09. 07",
        title = "WorkManager 테스트 하네스",
        description = "TestDriver로 제약·지연을 즉시 통과시키고 워커를 격리 실행해 재시도 분기 검증",
        blogUrl = "",
        exampleType = ConstValue.WorkManagerTestExample
    ),
    ExampleObject(
        lastUpdate = "26. 09. 08",
        title = "폼 상태와 검증",
        description = "다중 필드 폼의 검증 시점 3종(즉시·포커스 이탈·제출)을 같은 규칙으로 대조",
        blogUrl = "",
        exampleType = ConstValue.FormValidationExample
    ),
    ExampleObject(
        lastUpdate = "26. 11. 02",
        title = "코루틴 스택 트레이스 복구",
        description = "잘린 코루틴 트레이스 복구 규칙 실측 + stdlib StackTraceRecoverable",
        blogUrl = "",
        exampleType = ConstValue.CoroutineStackTraceExample
    ),
    ExampleObject(
        lastUpdate = "26. 10. 08",
        title = "NavigationEvent 디스패처",
        description = "back/forward 이벤트 주입과 1.2.0 입력원의 핸들러 상태 질의",
        blogUrl = "",
        exampleType = ConstValue.NavigationEventDispatcherExample
    ),
    ExampleObject(
        lastUpdate = "26. 10. 07",
        title = "텍스트 선택 제어",
        description = "SelectionContainer 범위 제어와 1.12 SelectionState 선택 읽기·조작",
        blogUrl = "",
        exampleType = ConstValue.TextSelectionControlExample
    ),
    ExampleObject(
        lastUpdate = "26. 12. 02",
        title = "다이얼로그 배경 블러",
        description = "뒤 윈도우·내 윈도우 배경·컴포저블 세 가지 블러의 차이와 API 31 미만 폴백 + Compose 1.13 DialogProperties 블러",
        blogUrl = "",
        exampleType = ConstValue.DialogBlurExample
    ),
    ExampleObject(
        lastUpdate = "26. 09. 16",
        title = "디스플레이 컷아웃 & 인셋",
        description = "safe 인셋 합집합 대조, 컷아웃 모드별 인셋 실측과 중복 여백 제거",
        blogUrl = "",
        exampleType = ConstValue.DisplayCutoutInsetsExample
    ),
    ExampleObject(
        lastUpdate = "26. 09. 17",
        title = "Worker 예외 핸들러",
        description = "work 2.11 워커 예외 핸들러 — 실행·생성 실패 4종 중 무엇이 핸들러를 깨우는지 대조",
        blogUrl = "",
        exampleType = ConstValue.WorkerExceptionHandlerExample
    ),
    ExampleObject(
        lastUpdate = "26. 09. 18",
        title = "커스텀 오버스크롤",
        description = "OverscrollEffect를 직접 구현해 기본 스트레치를 고무줄 효과로 교체하고 delta 실측",
        blogUrl = "",
        exampleType = ConstValue.CustomOverscrollExample
    ),
    ExampleObject(
        lastUpdate = "26. 09. 21",
        title = "Nav3 SceneStrategy 바텀시트",
        description = "SceneStrategy로 바텀시트를 오버레이 씬으로 쌓고 수명주기·back 처리 실측",
        blogUrl = "",
        exampleType = ConstValue.Nav3SceneStrategyExample
    ),
    ExampleObject(
        lastUpdate = "26. 10. 12",
        title = "구조적 동시성 가드레일",
        description = "1.11 가드레일이 잡는 구조 이탈과 못 잡는 취소 삼킴·숨은 launch",
        blogUrl = "",
        exampleType = ConstValue.StructuredConcurrencyGuardrailExample
    ),
    ExampleObject(
        lastUpdate = "26. 09. 28",
        title = "API 요청 서명 (HMAC + 재전송 방지)",
        description = "OkHttp 인터셉터 HMAC 서명으로 변조·만료·재전송 거절을 서버 없이 대조",
        blogUrl = "",
        exampleType = ConstValue.RequestSigningExample
    ),
    ExampleObject(
        lastUpdate = "26. 09. 28",
        title = "WorkManager 이벤트 리스너 (work 2.12)",
        description = "work 2.12 이벤트 리스너로 작업 수명주기를 관찰하고 2.11 예외 핸들러와 대조",
        blogUrl = "",
        exampleType = ConstValue.WorkEventListenerExample
    ),
    ExampleObject(
        lastUpdate = "26. 09. 29",
        title = "Composable 범위 LifecycleOwner (lifecycle 2.10)",
        description = "rememberLifecycleOwner로 화면 밖 페이지를 STARTED로 묶어 작업 정지",
        blogUrl = "",
        exampleType = ConstValue.ComposeLifecycleOwnerExample
    ),
    ExampleObject(
        lastUpdate = "26. 12. 09",
        title = "Mesh Gradient (Compose 1.12 · 1.13)",
        description = "꼭짓점·제어점·색 보간 편집 · 1.13 화면 Mesh 셰이더 vs 비트맵 drawVertices 실측",
        blogUrl = "",
        exampleType = ConstValue.MeshGradientExample
    ),
    ExampleObject(
        lastUpdate = "26. 09. 30",
        title = "Ktor HTTP 캐시 (HttpCache · 3.6.0)",
        description = "MockEngine 서버로 HttpCache의 캐시 정책별 서버 도달과 304 재검증 실측",
        blogUrl = "",
        exampleType = ConstValue.KtorHttpCacheExample
    ),
    ExampleObject(
        lastUpdate = "26. 10. 01",
        title = "멀티프로세스 앱 구조 (android:process · isolatedProcess)",
        description = "같은 서비스를 세 프로세스에 띄워 싱글턴 분리·바인더 한계·크래시 격리 실측",
        blogUrl = "",
        exampleType = ConstValue.MultiProcessExample
    ),
    ExampleObject(
        lastUpdate = "26. 10. 01",
        title = "Power-Assert (단언 실패 메시지 도식)",
        description = "plain·@PowerAssert 함수의 실패 메시지와 CallExplanation 구조 비교",
        blogUrl = "",
        exampleType = ConstValue.PowerAssertExample
    ),
    ExampleObject(
        lastUpdate = "26. 10. 02",
        title = "Notification MetricStyle (core 1.19)",
        description = "MetricStyle 지표 알림과 API 37 미만 폴백·critical 인덱스 실측",
        blogUrl = "",
        exampleType = ConstValue.MetricStyleNotificationExample
    ),
    ExampleObject(
        lastUpdate = "26. 10. 02",
        title = "LazyList 캐시 윈도우와 노출 추적",
        description = "캐시 윈도우로 미리 컴포즈되는 아이템과 노출 콜백·LaunchedEffect 로그 대조",
        blogUrl = "",
        exampleType = ConstValue.LazyListCacheWindowExample
    ),
    ExampleObject(
        lastUpdate = "26. 10. 14",
        title = "디스플레이 주사율과 프레임 간격",
        description = "60/90Hz 모드 요청·늦은 프레임 측정과 FrameMetrics 단계별 시간",
        blogUrl = "",
        exampleType = ConstValue.DisplayRefreshRateExample
    ),
    ExampleObject(
        lastUpdate = "26. 10. 26",
        title = "Gson 누락 필드와 Kotlin 기본값",
        description = "누락 키·명시적 null 을 Gson 과 kotlinx Json 으로 파싱해 실패 지점 대조",
        blogUrl = "",
        exampleType = ConstValue.GsonMissingFieldExample
    ),
    ExampleObject(
        lastUpdate = "26. 10. 13",
        title = "대용량 이미지 타일 딥줌",
        description = "보이는 타일만 inSampleSize 로 디코딩하는 8000×6000 딥줌과 통째 디코딩 대조",
        blogUrl = "",
        exampleType = ConstValue.TiledImageDeepZoomExample
    ),
    ExampleObject(
        lastUpdate = "26. 10. 14",
        title = "Ribbon Modifier",
        description = "PathMeasure 접선으로 앞뒤를 나눠 컴포저블을 감아 도는 리본 Modifier",
        blogUrl = "",
        exampleType = ConstValue.RibbonModifierExample
    ),
    ExampleObject(
        lastUpdate = "26. 10. 15",
        title = "Pixelate 모자이크 Modifier",
        description = "값을 그대로 둔 채 그리기 단계에서 모자이크로 가리는 Modifier와 함정",
        blogUrl = "",
        exampleType = ConstValue.PixelateExample
    ),
    ExampleObject(
        lastUpdate = "26. 10. 16",
        title = "WebView JS ↔ 네이티브 브리지",
        description = "JS 인터페이스·evaluateJavascript·메시지 포트의 스레드·타입·보안 비교",
        blogUrl = "",
        exampleType = ConstValue.WebViewBridgeExample
    ),
    ExampleObject(
        lastUpdate = "26. 10. 16",
        title = "이어받기·분할 다운로드 (HTTP Range)",
        description = "Range 분할 병렬 다운로드와 If-Range 이어받기, 응답 확인 생략 시 손상 실측",
        blogUrl = "",
        exampleType = ConstValue.RangeDownloadExample
    ),
    ExampleObject(
        lastUpdate = "26. 10. 19",
        title = "오프라인 아웃박스 전송 (멱등 키)",
        description = "보내기를 Room 행으로 먼저 저장하고 같은 clientId로 재시도하는 아웃박스",
        blogUrl = "",
        exampleType = ConstValue.OfflineOutboxExample
    ),
    ExampleObject(
        lastUpdate = "26. 10. 21",
        title = "민감 값·불법 상태를 타입으로 막기",
        description = "카드번호 가림 value class와 Gson·copy()가 검증을 우회하는 함정",
        blogUrl = "",
        exampleType = ConstValue.SensitiveTypesExample
    ),
    ExampleObject(
        lastUpdate = "26. 10. 22",
        title = "클립보드 제한과 텍스트 처리 메뉴",
        description = "포커스 없는 클립보드 읽기·민감 표시와 텍스트 선택 메뉴(PROCESS_TEXT) 함정",
        blogUrl = "",
        exampleType = ConstValue.ClipboardProcessTextExample
    ),
    ExampleObject(
        lastUpdate = "26. 10. 23",
        title = "연락처 편집기 인텐트와 Contact Picker",
        description = "WRITE_CONTACTS 직접 쓰기는 편집기 인텐트로, 읽기는 Contact Picker로",
        blogUrl = "",
        exampleType = ConstValue.ContactEditorPickerExample
    ),
    ExampleObject(
        lastUpdate = "26. 10. 28",
        title = "시스템 Photo Picker 실물",
        description = "PickVisualMedia가 고르는 피커와 받은 URI의 권한 수명·위치, 올리기 전 위치 정리",
        blogUrl = "",
        exampleType = ConstValue.SystemPhotoPickerExample
    ),
    ExampleObject(
        lastUpdate = "26. 10. 26",
        title = "프로세스 종료 사후 분석",
        description = "ANR·크래시 뒤 다음 실행에서 읽는 종료 이유·트레이스·상태 요약",
        blogUrl = "",
        exampleType = ConstValue.ProcessExitAnalysisExample
    ),
    ExampleObject(
        lastUpdate = "26. 10. 26",
        title = "Security State Example",
        description = "기기 보안 패치 수준과 OSV 보고서로 계산한 아직 없는 CVE 수정",
        blogUrl = "",
        exampleType = ConstValue.SecurityStateExample
    ),
    ExampleObject(
        lastUpdate = "26. 10. 26",
        title = "Adaptive Pane Scaffold Example",
        description = "ListDetail·SupportingPaneScaffold 배치와 뒤로가기 동작 4종 비교",
        blogUrl = "",
        exampleType = ConstValue.AdaptivePaneScaffoldExample
    ),
    ExampleObject(
        lastUpdate = "26. 12. 24",
        title = "DataStore Example",
        description = "SharedPreferences 대조 — 동시 갱신·손상·이관·프로세스 경계·apply·한 번 읽기",
        blogUrl = "",
        exampleType = ConstValue.DataStoreExample
    ),
    ExampleObject(
        lastUpdate = "26. 10. 29",
        title = "FAB → 다이얼로그 모핑",
        description = "FAB 표면 하나를 진행값 하나로 키워 창을 덮는 다이얼로그 오버레이",
        blogUrl = "",
        exampleType = ConstValue.FabDialogMorphExample
    ),
    ExampleObject(
        lastUpdate = "26. 10. 29",
        title = "Nav3 딥링크·결과 전달",
        description = "딥링크 매처로 백스택을 합성하고 결과 버스로 화면 간 값 돌려받기",
        blogUrl = "",
        exampleType = ConstValue.Nav3DeepLinkResultExample
    ),
    ExampleObject(
        lastUpdate = "26. 10. 30",
        title = "Molecule 프리젠터",
        description = "@Composable 프리젠터를 StateFlow 로 만들어 Flow 프리젠터와 대조",
        blogUrl = "",
        exampleType = ConstValue.MoleculePresenterExample
    ),
    ExampleObject(
        lastUpdate = "26. 12. 29",
        title = "Flow 함정 (다중 수집 · catch)",
        description = "콜드 Flow 다중 수집 · shareIn 설정 · catch 범위와 Error 까지 삼키는 폴백",
        blogUrl = "",
        exampleType = ConstValue.FlowPitfallsExample
    ),
    ExampleObject(
        lastUpdate = "26. 11. 03",
        title = "스크래치 아트 (BlendMode.Clear · ShaderBrush)",
        description = "검은 판에 BlendMode.Clear 로 긁는 자국과 기울기로 움직이는 셰이더 배경",
        blogUrl = "",
        exampleType = ConstValue.ScratchFoilExample
    ),
    ExampleObject(
        lastUpdate = "26. 11. 04",
        title = "M3 날짜 · 시간 선택기 (DatePicker · TimePicker)",
        description = "UTC 자정 millis 로 오가는 M3 날짜·시간 선택기와 하루 밀림 함정",
        blogUrl = "",
        exampleType = ConstValue.DateTimePickerExample
    ),
    ExampleObject(
        lastUpdate = "26. 12. 15",
        title = "ProfilingManager 프로파일링",
        description = "앱 밖에서 기록하는 ProfilingManager 샘플링 · 힙 덤프 · API 36 시스템 트리거(ANR · 콜드 스타트) · 화면 구간 시스템 트레이스 · 힙 임계값 감시 덤프와 앱 안 도구의 대조",
        blogUrl = "",
        exampleType = ConstValue.ProfilingManagerExample
    ),
    ExampleObject(
        lastUpdate = "26. 11. 16",
        title = "시스템 바 아이콘 색 선언",
        description = "화면마다 선언한 바 아이콘 색의 복원과 enableEdgeToEdge 가 고르는 색",
        blogUrl = "",
        exampleType = ConstValue.SystemBarAppearanceExample
    ),
    ExampleObject(
        lastUpdate = "26. 11. 23",
        title = "derivedStateOf 의 숨은 비용",
        description = "리컴포지션은 건너뛰어도 재계산은 한다 — 탭 하나가 부르는 계산 세기 + computedStateOf 와 대조",
        blogUrl = "",
        exampleType = ConstValue.DerivedStateCostExample
    ),
    ExampleObject(
        lastUpdate = "26. 11. 18",
        title = "Gooey 텍스트 모핑 (블러 + 알파 임계)",
        description = "흐린 두 단어를 알파 임계 ColorMatrix 로 녹여 붙이는 모핑",
        blogUrl = "",
        exampleType = ConstValue.GooeyTextMorphExample
    ),
    ExampleObject(
        lastUpdate = "26. 11. 18",
        title = "Canvas.drawMesh 리본 (정점 셰이더 · API 34)",
        description = "정점 셰이더가 정점마다 굵기를 정하는 drawMesh 리본과 BlendMode 함정",
        blogUrl = "",
        exampleType = ConstValue.MeshRibbonExample
    ),
    ExampleObject(
        lastUpdate = "26. 11. 20",
        title = "A2UI 컴포넌트 트리 렌더링",
        description = "에이전트가 보낸 UI 트리 JSON 을 androidx.a2ui 로 Material 3 화면에",
        blogUrl = "",
        exampleType = ConstValue.A2uiRenderingExample
    ),
    ExampleObject(
        lastUpdate = "26. 11. 23",
        title = "CapturedAnimatedVisibility (Compose 1.13)",
        description = "닫으며 선택을 바로 null 로 지워도 마지막 그림이 나가는 퇴장 애니메이션",
        blogUrl = "",
        exampleType = ConstValue.CapturedAnimatedVisibilityExample
    ),
    ExampleObject(
        lastUpdate = "26. 11. 24",
        title = "PolygonShape · MorphPolygonShape (Compose 1.13)",
        description = "다각형 도형 · 모핑과 transform 제자리 변경 · 크기 0 함정을 기기에서 잰다",
        blogUrl = "",
        exampleType = ConstValue.PolygonShapeExample
    ),
    ExampleObject(
        lastUpdate = "26. 11. 24",
        title = "Modifier.blur { } 점진 블러 (Compose 1.13)",
        description = "자리마다 반경이 다른 블러와 satin glass 헤더 · 공유 요소 함정",
        blogUrl = "",
        exampleType = ConstValue.ProgressiveBlurExample
    ),
    ExampleObject(
        lastUpdate = "26. 12. 28",
        title = "AppState — StateStore · Transform (alpha)",
        description = "UI 밖 Compose 상태 계층 — 키 · 리셋 조건 · 분기 수집 · DataStore 함정",
        blogUrl = "",
        exampleType = ConstValue.AppStateExample
    ),
    ExampleObject(
        lastUpdate = "26. 12. 02",
        title = "Kotlin companion 블록 · 확장 (실험)",
        description = "companion { } 은 클래스 static, companion fun T.f() 는 파일 파사드 — 플래그는 모듈 하나에만",
        blogUrl = "",
        exampleType = ConstValue.KotlinCompanionBlocksExample
    ),
    ExampleObject(
        lastUpdate = "26. 12. 02",
        title = "AppFunctions — 앱 기능을 에이전트 함수로",
        description = "선언 · KSP 생성 · 자기 패키지 검색 · 실행 · 켜고 끄기 (API 36)",
        blogUrl = "",
        exampleType = ConstValue.AppFunctionsExample
    ),
    ExampleObject(
        lastUpdate = "26. 12. 08",
        title = "Wide Color Gamut — Display P3 색과 창 colorMode",
        description = "기본 모드 창은 sRGB 로 자른다 · 원문 조건으로는 안 켜짐 · 1.12 색 공간 전달 · 섞인 Brush 예외",
        blogUrl = "",
        exampleType = ConstValue.WideColorGamutExample
    ),
    ExampleObject(
        lastUpdate = "26. 12. 10",
        title = "WebContent — 화면보다 오래 사는 웹 세션",
        description = "androidx.web alpha01 · 재생성 뒤 페이지 · JS · 폼 유지 · attach/detach 규칙 · 기능 판정",
        blogUrl = "",
        exampleType = ConstValue.WebContentExample
    ),
    ExampleObject(
        lastUpdate = "26. 12. 11",
        title = "Kotlin 2.5 full value class (실험)",
        description = "프로퍼티 여럿인 value class · copy · componentN 없음 · 같은 val (y, x) 가 이름으로 풀림 · JVM 은 일반 클래스",
        blogUrl = "",
        exampleType = ConstValue.FullValueClassExample
    ),
    ExampleObject(
        lastUpdate = "26. 12. 24",
        title = "Compose 단계 읽기 · 역방향 쓰기",
        description = "읽은 단계부터 다시 돈다 — 원문 5사례를 컴포지션 · 측정 · 그리기 횟수로",
        blogUrl = "",
        exampleType = ConstValue.PhaseReadsExample
    ),
    ExampleObject(
        lastUpdate = "26. 12. 24",
        title = "세로 쓰기 VerticalText",
        description = "androidx.text 1.0.0 — 열 수 · 글자 방향 · 가로짜기 · 루비 · 권점을 재다",
        blogUrl = "",
        exampleType = ConstValue.VerticalTextExample
    ),
    ExampleObject(
        lastUpdate = "26. 12. 30",
        title = "SavedState 저장 층",
        description = "기본값 생략 · enum 순번 · saved { } 의 프로세스 종료 복원 · 컨테이너",
        blogUrl = "",
        exampleType = ConstValue.SavedStateLayerExample
    ),
    ExampleObject(
        lastUpdate = "26. 12. 31",
        title = "Java 플랫폼 타입 (String!)",
        description = "Java 의 null 이 터지는 곳 · 주석의 컴파일 오류 · R8 이 지우는 메시지",
        blogUrl = "",
        exampleType = ConstValue.PlatformTypeExample
    ),
    ExampleObject(
        lastUpdate = "26. 12. 31",
        title = "Room 3.0",
        description = "드라이버별 FTS5 · trigram 한국어 검색 · 새 트랜잭션 API · @Upsert 충돌",
        blogUrl = "",
        exampleType = ConstValue.Room3Example
    ),
    ExampleObject(
        lastUpdate = "26. 12. 31",
        title = "TLS ClientHello",
        description = "앱이 제안하는 키 교환 방식 · 양자 내성 여부 · 조각난 첫 메시지",
        blogUrl = "",
        exampleType = ConstValue.ClientHelloExample
    )
)
