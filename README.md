# ComposeSample

## 목차
- [소개](#소개)
- [개발 환경](#개발-환경)
- [주요 라이브러리](#주요-라이브러리)
- [프로젝트 구조](#프로젝트-구조)
- [Cursor Rules 설정](#cursor-rules-설정)
- [주요 컴포넌트](#주요-컴포넌트)
- [주요 기능](#주요-기능)
- [컴포넌트 예제](#컴포넌트-예제)
- [참고 사항](#참고-사항)
- [더 알아보기](#더-알아보기)

## 소개
Jetpack Compose를 학습하고 실무에 적용하면서 마주친 이슈들과 자주 사용하는 다양한 기능들을 예제로 정리한 프로젝트입니다.

Clean Architecture 기반으로 구성되어 있으며, 원하는 예제를 쉽게 찾을 수 있도록 컴포넌트를 기능별로 체계적으로 분류했습니다.

최신 변경 이력은 [CHANGELOG.md](CHANGELOG.md)에서 확인할 수 있습니다.

## 개발 환경
- Kotlin 2.5.0
- Android Studio
- AGP 9.5.3(내장 Kotlin) / Gradle 9.9.4
- ComposeBom 2026.12.00 + Material3 1.6.0-alpha03 (Compose 1.14.0-alpha03 로 해석 — #200 · DEP-CURRENCY-61) · compileSdk 37.2
- Compile SDK 37
- Target SDK 35
- Min SDK 24
- Java 21

## 주요 라이브러리
- Room 2.8.5 + Room 3.0.3 (`androidx.room3`, 예제 전용)
- Koin 4.2.2 (+ Koin Compiler Plugin 1.3.0-Beta1)
- WorkManager 2.12.0
- ViewModel 2.11.0
- Material 1.12.1
- Material3 1.4.0
- Lottie Compose 6.7.1
- Coil3 3.6.3

## 프로젝트 구조

```
ComposeSample
├── app
│ ├── presentation # UI 레이어 (Activity, Compose UI)
│ │ └─ example # 예제 기능 패키지
│ │   ├── component # 컴포넌트 예제
│ │   │   ├── ui # UI 컴포넌트 & 레이아웃
│ │   │   ├── interaction # 사용자 상호작용 & 제스처
│ │   │   ├── navigation # 네비게이션
│ │   │   ├── data # 데이터 관리 & 네트워크
│ │   │   ├── system # 시스템 연동 & 플랫폼
│ │   │   └── architecture # 아키텍처 & 개발 도구
│ │   ├── list # ExampleObject 목록 정의
│ │   └── model # ExampleObject 등 UI 모델
│ ├── coordinator # Coordinator 패턴 초기화
│ ├── di # 의존성 주입
│ └── util # 유틸리티 클래스
│
├── coordinator
│ └── coordinator # Coordinator 패턴 구현체
│
├── core
│ └── navigation # Coordinator 인터페이스
│
├── companionlab # Kotlin companion 블록 · 확장 예제(#126) — 실험 플래그는 이 모듈에만, app 은 자바 진입점 CompanionLab 만 부름
│
├── valueclasslab # Kotlin 2.5.0 full value class 예제(#195) — -Xfull-value-classes 는 이 모듈에만, app 은 자바 진입점 ValueClassLab 만 부름
│
├── data
│ ├── api # API 인터페이스
│ ├── repository # Repository 구현체
│ └── db # 로컬 데이터베이스 (데이터 모델 포함)
│
└── domain
  ├── repository # Repository 인터페이스
  ├── useCase # UseCase 정의
  └── model # 도메인 모델
 
```

## AI 코딩 어시스턴트 설정

이 프로젝트는 **Cursor IDE**와 **Claude Code** 사용자 모두를 위한 **AI 코딩 어시스턴트 규칙**을 제공합니다.

### Claude Code
프로젝트 루트의 `CLAUDE.md` 파일은 아키텍처 규칙, 파일 네이밍 컨벤션, 예제 추가 방법 등을 정의하며, Claude Code 세션 시작 시 자동으로 로드됩니다.

### Cursor Rules 설정

Cursor IDE를 사용하는 개발자를 위한 **AI 코딩 어시스턴트 규칙**도 함께 제공합니다.

`.cursor/rules` 디렉터리에는 Cursor AI가 프로젝트의 아키텍처와 코딩 스타일을 자동으로 이해하고 일관된 코드를 생성할 수 있도록 9개의 mdc 파일이 포함되어 있습니다.

### 규칙 파일 구성

```
.cursor/rules/
├── data-rules.mdc                  # 데이터 클래스 구현 규칙
├── api-creation-guide.mdc          # API 생성 가이드
├── api-ui-binding.mdc              # API-UI 바인딩 규칙
├── code-style.mdc                  # Kotlin & Compose 코드 스타일
├── comprehensive-ui-guide.mdc      # 종합 UI 시스템 가이드
├── dependency-management.mdc       # Koin 의존성 주입 가이드
├── performance-optimization.mdc    # 성능 최적화 가이드
├── project-structure.mdc           # Clean Architecture 구조 가이드
└── testing-guide.mdc               # 테스트 가이드
```

### 주요 규칙 주제

- **아키텍처**: Clean Architecture + MVVM 패턴
- **UI 프레임워크**: Jetpack Compose + Material3
- **의존성 주입**: Koin 프레임워크
- **코딩 스타일**: Kotlin 네이밍 컨벤션, 한글 주석
- **데이터 클래스**: @SerializedName, @Parcelize 어노테이션 규칙 · Gson 응답 모델은 nullable 필드 + 매퍼에서 기본값·필수값 처리(Gson 은 Kotlin 기본값을 건너뜀)
- **성능**: Compose 리컴포지션, 메모리 관리
- **테스트**: 단위 테스트, UI 테스트 커버리지

### 규칙 문서 참조

규칙 내용은 두 곳에 나뉘어 있습니다.

- **`app/src/main/java/com/example/composesample/docs/`** — 사람/Claude Code를 위한 상세 규칙 문서(`DataRules`, `DIRules`, `UIRules` 등)와 프롬프트 가이드.
- **`.cursor/rules/*.mdc`** — Cursor IDE 전용 규칙(frontmatter 포함, 영어). 이 중 `code-style`, `performance-optimization`, `project-structure`, `testing-guide` 4개는 **`.cursor/rules`에만 존재**하며 docs/ 아래에는 대응 문서가 없습니다.

두 출처는 주제별로 완전히 1:1 매핑되지 않으므로, 규칙을 확인할 때 두 곳을 모두 참고하세요. (문서 인덱스: `docs/README.md`)

## 주요 컴포넌트
- **MainActivity**: 가장 기본적인 Compose 사용 예제
- **BlogExampleActivity**: 실무에 적용 가능한 다양한 기능 구현
  - BottomSheet
  - Navigation Drawer
  - LazyColumn
  - WorkManager
  - 권한 처리
  - WebView
  - Drag & Drop
  - 그 외 다양한 실무 예제

## 주요 기능
1. **UI 컴포넌트**
   - BottomSheet, Navigation Drawer 등 다양한 UI 컴포넌트 예제
   - Compose Preview를 활용한 UI 미리보기
   - 커스텀 애니메이션과 전환 효과

2. **상태 관리**
   - ViewModel을 활용한 상태 관리
   - Compose State와 Side Effect 처리
   - LaunchedEffect, RememberCoroutineScope 활용

3. **성능 최적화**
   - LazyColumn 최적화
   - 메모리 누수 방지
   - 리컴포지션 최소화

## 컴포넌트 예제

> 아래 목록은 실제 코드를 기준으로 AI(Claude Code)가 디렉터리를 탐색해 정리한 카탈로그입니다. 새 예제가 추가될 때마다 코드와의 diff를 확인해 자동으로 갱신하고 있어(DOC-DRIFT 사이클), 사람이 손으로 나열한 것보다 기계적으로 느껴질 수 있습니다.

### **ui** - UI 컴포넌트 & 레이아웃
**layout**:
- **animation**: Compose 애니메이션, Shared Element Transition(공유 범위 — 컨테이너 vs 요소마다, 크기가 바뀌는 칩은 `sharedElement` 가 잘라 `scaleToBounds` 로, 두 목록의 같은 글은 key 에 목록 이름), AnimatedContent 심화(탭 전환, 카운터, 상태 전환, transitionSpec 갤러리), Spring/Tween/Snap/Keyframes 비교(물리 기반 바운스, 시간 기반 이징, 즉시 전환, 구간별 커스텀), 2D 경로 애니메이션(`ArcAnimationSpec`/`ArcMode` 호(arc), `keyframesWithSpline` 경유점 스무딩, 구간별 `using ArcMode`, `DeferredTargetAnimation` + `approachLayout` — 스펙 자체를 샘플링해 그린 경로), FAB → 다이얼로그 모핑(Surface 하나를 `Animatable` 진행값 하나로 — 위치·크기·모서리·색·스크림 계산, 내용은 1/3·0.55 로 창을 나눠 페이드, `requiredSize` 로 본문 한 번만 배치(끄면 10~15회 줄바꿈), 펼치는 동안만 창 원점 `Popup`(`clippingEnabled = false`)과 트리 FAB 의 같은 픽셀 넘김(보정 끄면 상태 바 높이만큼 튐), `excludeFromSystemGesture` 기본값 true 면 아래쪽 200dp 에서 가장자리 뒤로가기가 막히는 것, 비포커스 Popup 은 배경이 접근성 활성 창으로 남고 `clearAndSetSemantics` 는 아래 깔린 화면을 드러내며 포커스 Popup 이 플랫폼 Dialog 처럼 TalkBack 포커스를 다이얼로그로 옮기는 것, 시스템 '애니메이션 삭제'는 `MotionDurationScale` 로 이미 반영되는 것을 실측) / 모션 패턴 쇼케이스(공통 duration/easing 슬라이더 하나로 animateXxxAsState · AnimatedVisibility+Crossfade · AnimatedContent+updateTransition · InfiniteTransition · Drag spring 5가지를 한 화면에서 동시 비교) / Shared Element 디버그 도구(Compose 1.11 `LookaheadAnimationVisualDebugging` → 1.14.0-alpha03 `LocalLookaheadAnimationVisualDebugConfig` 오버레이로 matched · multipleMatches · unmatched 공유 요소를 디버그 모드 on/off 로 시각화)
- **bottomsheet**: BottomSheet, ModalBottomSheet, 커스텀 BottomSheet
- **drawer**: Navigation Drawer, Modal Drawer
- **flexbox**: FlexBox 레이아웃과 반응형 디자인, 공식 FlowRow/FlowColumn Flexbox(CSS Flexbox에서 영감을 받은 줄바꿈, maxItemsInEachRow 제한, weight 공간 분배) + Compose 1.13 정식 `FlexBox` 와 나란히(기본 config 는 한 줄 · shrink 1 이라 FlowRow 를 그대로 바꾸면 칩이 눌리고 넘침, `wrap(FlexWrap.Wrap)` + `gap` 이면 FlowRow 와 같은 자리, `maxItemsInEachLine` 을 config 블록에서 읽으면 바뀔 때 리컴포지션 0 · 측정만, grow · shrink 는 basis 기준 배분 식대로이고 weight 와 다름, `fillMaxWidth` 는 grow 로 바뀌어 한 줄을 차지하지 않음 — onPlaced 로 읽은 칸 자리로 검산), Flow 오버플로 제어(`maxLines`, `FlowRowOverflow.expandIndicator`/`expandOrCollapseIndicator`, `ContextualFlowRow`의 인덱스 기반 지연 컴포지션, 일반 `FlowRow`와의 컴포지션 항목 수 실측 비교)
- **header**: 스크롤 상태와 연동되는 Sticky Header
- **lazycolumn**: LazyColumn 성능 최적화, FlingBehavior 커스터마이징, targetSDK 35 대응, ReverseLazyColumn, LazyStaggeredGrid 폭포수 그리드(동적 높이, 필터링 애니메이션), LazyList `contentType` 재사용 풀 함정(아이템별 고유 contentType이 재사용 버킷을 폭증시켜 슬롯이 회수되지 않는 현상 — GC 이후 `WeakReference`로 실측), LazyList 캐시 윈도우와 노출 추적(Compose 1.12 `LazyLayoutCacheWindow` 를 `rememberLazyListState(cacheWindow)` 로 걸어 Dp·뷰포트 비율별로 미리 컴포즈(ahead)·유지(behind)되는 아이템 수 실측, 그 상태에서 `LaunchedEffect` 노출 로그가 화면 밖 아이템까지 세는 함정 vs `onVisibilityChanged`(리스트 경계 `layoutBounds` / 윈도우 기준 차이), 1.11 에서 deprecated 된 `onFirstVisible` 의 재부착 중복과 본 key 집합 대안, 무거운 아이템의 Pausable composition prefetch 분할 — 정지 화면은 예산 무제한·평균 학습 뒤 측정 패스 전락·debug HotSwan 제외)
- **pager**: ViewPager와 페이지 전환
- **topappbar**: FancyTopAppBar(Collapsing Toolbar, 다양한 스크롤 동작)
- **adaptive**: Adaptive Layout — WindowSizeClass(Compact/Medium/Expanded)를 통한 폰/태블릿/폴더블 적응형 레이아웃, Compose MediaQuery API — 윈도우 크기·폴더블 자세·포인터 정밀도·키보드 종류·시청 거리를 다루는 선언적 환경 쿼리(Compose 1.11 실험적 API) / Adaptive Pane Scaffold(Material3 Adaptive 1.3.0) — `ListDetailPaneScaffold`·`SupportingPaneScaffold` + `ThreePaneScaffoldNavigator`: 창 크기대로(`calculatePaneScaffoldDirective(currentWindowAdaptiveInfoV2())` — Compact 1 · Large 3분할)와 `PaneScaffoldDirective.copy(maxHorizontalPartitions)` 로 강제한 2·1분할 비교, `BackNavigationBehavior` 4종 실측(2분할에서 기본 PopUntilScaffoldValueChange 는 돌아갈 곳이 없어 예제가 닫힘 · CurrentDestinationChange 는 한 번에 목록 · ContentChange/PopLatest 는 글 단위, 같은 글이 겹치면 갈림)
- **custom**: Custom Layout — Layout 컴포저블과 MeasurePolicy로 직접 측정/배치하는 커스텀 레이아웃
- **grid**: Compose Grid API — non-lazy 2D 트랙 레이아웃(Compose 1.11 실험적 API → 1.13 정식): 6가지 트랙 크기 + minmax, gap, 자동/명시적 `gridItem` 배치와 span(행·열 번호는 1부터 — 0 은 자동 배치), 이름 붙인 영역 `area(id, …)` + `gridItem(id)`(config 만 바꿔 가로형·세로형 전환, 기대 칸 vs `onPlaced` 실측 칸 표, 없는 id 의 조용한 자동 배치·영역이 자리를 예약하지 않음·행 → 열 정렬이 정하는 그리는 순서·1차원 영역의 암시 열), `GridFlow` 방향, `LazyVerticalGrid`와의 실시간 비교로 Grid가 모든 자식을 컴포즈함을 확인
- **modifier**: Modifier Order — modifier 순서가 레이아웃/드로잉/히트 테스트에 미치는 영향
- **insets**: 디스플레이 컷아웃 & 인셋 — `safeDrawing`/`safeGestures`/`safeContent`가 어떤 기본 인셋의 합집합인지 바이트코드로 확인해 대조(waterfall은 safeDrawing에 없음), 컷아웃이 있는 기기에서도 창이 확장하지 않으면 `displayCutout` 인셋이 0인 것을 `layoutInDisplayCutoutMode`·edge-to-edge 토글로 실측, `consumeWindowInsets`/`recalculateWindowInsets`로 인셋 패딩이 0이 되는 과정, `WindowInsets.cutoutPath`(Compose 1.11 신규)와 `displayShape` Path 렌더링 / 시스템 바 아이콘 색 선언 — 화면마다 `isAppearanceLightStatusBars` 를 선언하고 되돌리는 두 방식(들어올 때 저장·나갈 때 복원 vs 창마다 요청을 쌓아 가장 최근 요청이 이기는 요청 스택, 원문 composablehorizons/systembars) + `enableEdgeToEdge` 의 `SystemBarStyle` auto/light/dark/바 뒤 색 판정 4종(auto 는 다크 모드로 골라 노란 바 위에 밝은 아이콘, 숨은 설정 변경 리스너 뷰 · API 35 `FORCE_LIGHT_NAVIGATION_BARS` 비트까지 되돌리기)을 즉시 교체·`AnimatedContent`·`NavDisplay` 무대에서 12개 자동 대조(전환 애니메이션은 들어오는 화면의 효과가 나가는 화면의 onDispose 보다 먼저 돌아 저장·복원이 새 요청을 잃거나 나간 뒤 남의 값을 남김), Compose `Dialog` 는 자기 창(`DialogWindowProvider`)이라 그 안 선언은 뒤 화면 바를 바꾸지 않고 액티비티 창에 걸면 바꾸는데 dim 이 켜져 있으면 겉으로 안 보이는 것, PixelCopy 로 읽은 바 뒤 색(API 35 edge-to-edge 강제에서 `statusBarColor` 는 투명 · 노란 여백 위 밝은 아이콘)을 dumpsys(SystemUI LightBarController)와 함께 실측

**media**:
- **image**: Coil 3 이미지 로딩(AsyncImage, GIF 디코딩, 캐싱과 placeholder/error 상태) / 대용량 이미지 타일 딥줌 — 8000×6000 원본을 `BitmapRegionDecoder` 로 보이는 512px 타일만, 배율에 맞춘 `inSampleSize` 로 디코딩(전용 스레드·지나간 요청 취소·바이트 기준 LruCache·한 단계 성긴 개요 바닥), 한 번에 디코딩한 183MB 비트맵은 하드웨어 가속 캔버스가 그리기를 거부하는 것과 아래쪽 타일일수록 디코딩이 길어지는 JPEG 특성을 실측
- **lottie**: Lottie 애니메이션 구현과 제어
- **picker**: Embedded Photo Picker, BottomSheet 연동과 URI 수명 관리 + 두 화면의 실물 탭(photopicker-embedded · embedded-compose 1.0.0-beta01, API 34 + U 확장 15 기기) — `deselectUri` 뒤 약 0.5초에 회수 콜백이 오는 것(원문 주장과 다름), 열린 세션은 바뀐 설정을 무시, 같은 state 로 피커 컴포저블을 새로 만들면 API 36 에서 앱이 죽는 라이브러리 함정과 치우고 → 닫힘 확인 → 다시 놓기, 다시 연 세션의 미리 선택(id 순 번호), 닫을 때 오는 메시지 없는 `onError`, 스크롤 영역 밖까지 그려지는 피커 SurfaceView 를 실측 / 시스템 Photo Picker 실물 — `PickVisualMedia`·`PickMultipleVisualMedia` 를 실제로 띄워 기기마다 고르는 단계(시스템 피커 → 시스템 앱 대체 → 문서 선택기, API 레벨이 아니라 SDK 확장 버전으로)와 실제로 뜨는 앱(`<queries>` 없으면 엉뚱한 처리 앱이 보임), 요청 옵션이 엑스트라로 가는 모양, 여러 장 최대 개수 min(생성자, 요청) 과 1·한도 초과 launch 예외(문서 선택기 기기에선 무시), 결과 플래그 READ | PERSISTABLE · 표시 이름 `<id>.jpg`, 받은 URI 권한이 받은 액티비티에 묶이는 것과 `takePersistableUriPermission`, 피커가 EXIF GPS 를 0 으로 덮는데 같은 사진을 문서 선택기로 받으면 위치가 그대로 남는 것·피커 URI `setRequireOriginal` 예외를 실측 / 올리기 전 위치 정리 — 0 으로 덮인 GPS 를 `getLatLong` 이 true·(0, 0) 으로 읽는 Null Island 판정, 캐시 사본을 그대로·GPS 태그 제거(`saveAttributes`)·재인코딩·방향을 픽셀에 반영한 재인코딩 네 가지로 내보내 같은 판정으로 대조(재인코딩은 방향 태그를 잃어 세로 사진이 눕는다), 형식별 저장 지원(HEIC 불가 · API 30 WebP 불가), 피커가 PNG eXIf 의 GPS 바이트만 0 으로 바꾸고 CRC 를 그대로 둬 프레임워크가 EXIF 전체를 버리는 함정
- **shimmer**: UI Shimmer, Text Shimmer 로딩 효과, 자동 스켈레톤 로딩 감지 Modifier(`CompositionLocal`로 로딩 상태·shimmer 애니메이션을 자동 전파해 요소마다 `isLoading` 분기 없이 `Modifier.autoSkeleton()`만 붙이는 방식 — 실제 콘텐츠의 측정된 크기를 그대로 재사용, 기존 수동 스켈레톤 트리 방식과 대비)

**form**:
- **폼 상태와 검증**: 다중 필드 폼 — 검증 시점 3종(입력 즉시/포커스 이탈/제출)을 같은 규칙으로 대조하고 에러 표시 전환 횟수를 화면에서 실측, `isError`/`supportingText`와 IME 액션 기반 포커스 이동(`FocusRequester`), `derivedStateOf` 제출 게이팅의 리컴포지션 차이, 에러 문구가 필드 높이를 늘려 아래를 밀어내는 레이아웃 점프

**text**:
- 텍스트 스타일링, AutoSizing, 커스텀 TextMeasurer 렌더링 / 줄마다 다른 줄 높이(Compose 1.13 `LineHeightStyle.Mode.PerLine`) — 같은 문단을 Fixed · Minimum · Tight · PerLine 으로 배치하고 줄마다 따로 오프스크린에 그려 상자 밖 잉크 · 이웃 줄 잉크 간격 · 겹친 픽셀 실측(Fixed 는 큰 줄을 요청 높이로 눌러 잉크가 윗줄과 겹침, PerLine 은 큰 줄만 늘림, 첫 줄이 크면 Minimum 은 모든 줄을 그 높이로), PerLine 은 잉크가 아니라 폴백 글꼴 메트릭을 따라 키 큰 문자 줄을 늘림, **자동 줄바꿈 문단에서는 큰 줄 다음 줄들이 그 높이를 물려받는** StaticLayout 동작(줄이 스타일 구간 안에서 끝나면 바뀐 메트릭을 이어받음 — 글자마다 span 대조군으로 원인 확인, 그 대신 배치가 느려지고 복합 문자 셰이핑이 깨짐)
- **텍스트 선택 제어**: 읽기 전용 텍스트 선택(`SelectionContainer`/`DisableSelection`)과 컨텍스트 메뉴 — Compose 1.11 이 선택 메뉴를 `text.contextmenu` 로 옮기면서 `LocalTextToolbar` 교체가 기본값에서 동작하지 않게 된 사실을 실기기 계측으로 확인(`isNewContextMenuEnabled` 기본 true → showMenu 0회, 끄면 copy·selectAll 수신) + 1.11 시절 선택 문자열을 얻던 클립보드 우회 + Compose 1.12 `SelectionState` 실적용(`selectedTexts` 관찰, `selectAll`·`clear`·`extendSelectionByWord`·`select(TextRange)`·`getSelectableTexts`), 1~4번 카드 1.11.4 실측을 1.12.1 에서 재측정(동일), 재생성 복원은 리스트 밖에서만 온전하고 LazyColumn 항목 안에서는 0조각·반쪽 복원으로 깨지는 것을 Saver 로그로 규명
- TextOverflow(Start/Middle Ellipsis), LocalContext 문자열 안티패턴
- Rich Content in Text Input(contentReceiver를 통한 이미지/파일 붙여넣기 — 키보드/클립보드/드래그앤드롭 소스별 처리)
- TextField Max Length 숨겨진 버그(프로그래밍적 변경에는 InputTransformation이 적용되지 않는 버그 + LaunchedEffect+snapshotFlow 해결책)
- Document Editing TextField(TextFieldState 심화 — `undoState` Undo/Redo, selection 조작, AnnotatedString 마크다운 미리보기, 멀티 커서 시뮬레이션 / foundation 1.12.1 서식 편집 — `TextFieldBuffer.addStyle`·`TrackedRange`·`ExpandPolicy` 4종 경계 표·`state.textStyles` 툴바, undo/redo 는 살아 있는 서식 범위만 되돌리고 사라진 서식은 못 되살림, InputTransformation 서식은 상태에 남고 OutputTransformation 은 그리기만, 기본 `TextFieldState.Saver` 가 서식을 버리는 것을 재생성·프로세스 종료로 실측 + 서식 범위까지 저장하는 Saver)
- Syntax Highlighting(AnnotatedString + 정규식 토크나이저로 구현한 Kotlin 코드 하이라이팅 미니 데모)
- **세로 쓰기 VerticalText**(androidx.text 1.0.0 `VerticalText` · `buildVerticalText`) — 열 수는 높이로만 정해지고 폭 제약은 열을 바꾸지 않아 좁으면 끝 열이 잘림(말줄임 없음), Mixed · Upright · Sideways 열 높이(API 36+ 는 글꼴 세로 advance 로 세운 라틴이 ≈1.17em, 35 는 백포트라 1em), 가로짜기 1.1em 칸과 가로 눌림 · 루비 · 권점이 더하는 폭(눕힌 라틴에는 권점이 없음), 높이 무한 · 폭 부족 · 고유 크기 질의 함정, remember 없이 만든 `buildVerticalText` 는 다시 그릴 때마다 새 배치(고유 높이 질의는 같은 캐시를 서로 밀어내 두 배), API 28 이하 한글이 눕는 판정 재현 — 기대값 31칸을 API 36 · 35 에뮬 debug · release 에서 모두 일치

**material3**:
- Material 3 Expressive(1.4 · 1.5) — M3 1.5.0 에서 정식이 된 Wavy 진행 표시 · SplitButtonLayout · HorizontalFloatingToolbar · HorizontalCenteredHeroCarousel 을 실물로 두고 잰다(선형 Wavy 는 0% · 100% 근처에서 그리지 않아도 프레임 시계가 돌고 원형은 멈춘다, trailing 우선 폭과 광학 중앙, 툴바가 부모 밖으로 나가는 거리와 clipToBounds, 캐러셀 칸 마스크와 drawInfo 읽는 자리, LoadingIndicator 는 아직 실험) + SecureTextField/OutlinedSecureTextField(비밀번호 입력 + TextObfuscationMode 4종) + foundation 1.12 `TextObfuscationMode.System`(시스템 '비밀번호 표시' 설정을 따름, API 37+ 터치·물리 키보드 분리)과 1.12 에서 설정을 무시하게 된 `RevealLastTyped` 를 설정 켬/끔으로 나란히 실측(M3 1.4.0 기본값이 RevealLastTyped 라 설정을 꺼도 노출 — 1.5.0 부터 System), `LocalTextFieldContentObserverRegistrationExecutor` 로 관찰자 등록·해제를 백그라운드 스레드로
- M3 날짜 · 시간 선택기 — DatePicker · DateRangePicker · TimePicker · TimePickerDialog(1.4.0), 날짜 값이 그날 UTC 자정 millis 라 기기 시간대로 읽으면 LA 에서 하루 전(서울에선 숨음) · 서울 로컬 자정을 넘기면 실제 DatePickerState 가 하루 전을 선택, SelectableDates 의 `utcTimeMillis >= 지금` 은 낮에 오늘을 막고 기기 시간대 요일은 LA 에서 토요일을 열고 월요일을 막음, 날짜 millis 에 시·분을 더하면 UTC 벽시계(서울 9:00 → 18:00, PM 9:00 → 다음 날 06:00), 기간 4일 · 3박 · 끝 null

**others**:
- **accessibility**: Large Content Viewer(iOS 스타일 접근성, 키보드 & 스크린 리더 지원) / Accessible Focus Indicator(키보드/D-pad 사용자를 위한 포커스 시각화 — 기본 indication · Outline(`collectIsFocusedAsState` + border) · Scale+Pulse · 커스텀 `IndicationNodeFactory` 4가지 비교)
- **autofill**: semantics API를 통한 Compose Autofill(`contentType` 힌트 + `LocalAutofillManager` commit/cancel)
- **button**: ButtonGroup(Material 3 Expressive — 시뮬레이션 6장 + material3 실물 3장(#197 1.5.0 → #200 1.6.0-alpha02 → alpha03): 넘침은 앞에서부터 들어가는 데까지(뒤의 작은 칸도 메뉴로) · 메뉴로 간 `toggleableItem` 은 켜짐 표시가 없어 `customItem` 으로 ✓ 를 그리기 · 1.5.0 에서 그룹에 `width(…)` 를 주고 넘치면 나던 `IllegalArgumentException` 이 1.6.0-alpha02 에서 사라진 것(C 그룹 실측 — 보이는 칸마다 간격을 빼서 내용 폭이 고정 폭을 넘기도 함) · `expandedRatio` 는 만들어질 때 값이 굳고(`key` 로 다시 만들기) 누름 확장은 이웃 한계 24dp 에서 멈춤(80dp 칸 1.00 → 128dp, 한계 200dp → 160dp) · 재생성(recreate · 다크 모드) 뒤 넘침 메뉴가 1.5.0 은 닫히고 1.6.0-alpha02 는 `ButtonGroupMenuState.Saver` 로 다시 열리는 것과 1.5.0 시절 `rememberSaveable` 깃발 + `show()` 우회. 앱 전체 Compose 가 1.14.0-alpha02 로 따라왔고, 같은 날 Style API · `LookaheadAnimationVisualDebugging` 을 지운 alpha03 으로 예제 둘을 옮겨 올림 — ButtonGroup 실측은 alpha02 와 같음)
- **canvas**: Canvas 도형과 애니메이션, Dial 컴포넌트, Motion Blur(회전하는 바퀴), Compose Loaders 수학 곡선 기반 로딩 애니메이션(Rose/Lissajous/Lemniscate/Spirograph/Cardioid/Butterfly — 6가지 곡선) + 3D 궤도 로더(z 순 정렬 화가 알고리즘 · 브러시 재사용 측정) / Ribbon Modifier — 원을 끌며 만든 나선 경로를 `PathMeasure.getTangent` 부호로 앞뒤 구간으로 나눠 `drawContent()` 앞뒤에 번갈아 그리고 `chainPathEffect` 로 감기는 진행률을 더하는 Modifier, 원문의 `phase = 첫 구간` 대시가 구간 길이가 모두 같을 때만 맞아 시작 각을 옮기면 앞 그리기가 최대 72% 어긋나는 것(`getSegment` 분리와 대조)·`chainPathEffect` 인자 순서·진행률을 값으로 넘기면 `drawWithCache` 캐시가 프레임마다 버려지는 것을 실측 / 원형 월 선택기(Canvas + `atan2` 로 구현한 Airbnb 스타일 Month Picker Dial) / Particle Emitter(Canvas + `withFrameNanos` 기반 물리 파티클 — 폭죽 · 별가루) / Freehand Drawing(`awaitEachGesture` 자유 곡선 그리기 + MVI Intent/Reducer 로 undo/redo 스택 · 색상 · 굵기 관리 — 한 프레임에 묶여 온 중간 샘플 `PointerInputChange.historical` 까지 쌓고 `position` 만 쌓은 선(빨강)과 겹쳐 비교, 240Hz 원 1바퀴를 60Hz 프레임으로 묶은 MotionEvent(`addBatch`)를 캔버스에 넣어 9각형 17.4px vs 36각형 1.1px, 시스템 입력 경로(240Hz 주입)에서 샘플 전부 회수 · 프레임이 늦으면 한 이벤트에 18개 · position 의 60% 이상이 리샘플링 보간점인 것과 `detectDragGestures` 가 획 시작을 슬롭 넘은 위치(35~53px)로 · 탭을 0획으로 · 손 뗀 위치를 빼는 것을 실측, `androidx.input:input-motionprediction` 의 `MotionEventPredictor` 로 다음 위치 예측 — 모든 MotionEvent 를 record 하고 이벤트마다 predict 한 경로를 그 프레임에만 주황 점선으로 덧그리기, 손가락은 API 34+ 에서도 시스템 예측 미지원이라 칼만 필터, 재생 곡선 세 가지로 예측한 시각의 실제 위치와 비교 — 원 600ms 34/37 예측 · 32.8ms 앞 · 5.5px vs 예측 없음 71.7px, 직선 300ms 3.0px vs 204.7px, 빠르게 휘는 원 150ms 는 흔들림이 커서 예측 0) / Realtime Waveform(고정 샘플레이트 생체신호를 링 버퍼에 쌓아 Canvas 로 실시간 렌더링 — ECG/PPG 합성, Sweep/Scroll 모드, 드로우 단계 상태 읽기로 리컴포지션 회피, 그리기 무효화가 다시 기록하는 범위 — `graphicsLayer()` 를 `drawBehind` 앞에 두면 같은 카드의 이웃이 프레임마다 다시 기록되던 것이 0회, 뒤에 두면 효과 없음)
- **graphics**: New Shadow API(Compose 1.9), 다이얼로그 배경 블러(`blurBehindRadius`+`FLAG_BLUR_BEHIND` 크로스 윈도우 · `setBackgroundBlurRadius` 윈도우 배경 · `Modifier.blur` 컴포저블 세 가지를 구분하고, `isCrossWindowBlurEnabled` 를 리스너로 구독해 "코드는 성공하고 그림만 없는" 상태를 드러냄 + API 31 미만용 GraphicsLayer 캡처·소프트웨어 블러 폴백 비용 실측 + Compose 1.13 `DialogProperties`(blurBehindRadius · backgroundBlurRadius · scrimAlpha · windowShape)로 선언하고 열린 창을 되읽기 — `Dp.Unspecified` · `NaN` 은 창을 안 건드려 이전 값이 남음, windowShape 는 왼쪽 위 반경 하나만 가고 블러 영역은 카드가 아니라 창, 손으로 깐 창 배경은 1.13 이 덮음, 블러가 꺼진 기기에서는 `LocalWindowInfo.current.isCrossWindowBlurEnabled` 로 scrim 을 고름), Mesh Gradient(Compose 1.12 `MeshGradientPainter` — 꼭짓점 위치·색·베지어 제어점, bilinear/bicubic 대조, 꼭짓점 드래그 편집과 제어점 추론 규칙의 픽셀 단위 검증, OkLab 보간 실측, draw 단계 애니메이션 비용. 렌더러가 기본 검정 Paint 로 `drawVertices` 를 불러 Paint 색을 곱하는 기기(Galaxy A72/API 33 실측)에서는 전부 검게 나오는 문제를 판정하고 흰 Paint 소프트웨어 캔버스 호환 모드로 우회. Compose 1.13 렌더러 재측정(#196) — API 34+ 화면은 `Mesh` 셰이더(`BlendMode.DST` 라 Paint 무시)인데 `Canvas(bitmap)` 은 `drawVertices` 로 되돌아가 비트맵 측정이 화면과 다른 렌더러를 쟀던 것을 `HardwareRenderer` GPU 오프스크린 측정으로 분리, 24px 띠 OkLab 차이 화면 1 · 비트맵 28, 추론 규칙 두 경로 차이 0, 생성자의 `MeshSpecification` 컴파일 비용. 실기기 Galaxy A72 Android 14 재측정(#199) — 업데이트 뒤 `drawVertices` 가 Paint 색을 곱하지 않아 두 경로 모두 정상, 실 GPU 에서 Mesh 셰이더 1회 0.27~0.67ms · 초당 58~60회(호환 13.6~17.3ms), 움직이는 메시 + ripple 에서 RenderThread 가 `Mesh::updateSkMesh` 널 역참조로 죽는 Android 14 hwui 해제 뒤 사용(표시 목록이 Mesh 를 원시 포인터로만 가짐)을 재현 · 기기 libhwui 디스어셈블로 확인하고 API 34 에서만 Painter 두 개를 번갈아 그려 우회), Pixelate 모자이크 Modifier(값을 그대로 컴포즈한 채 그리기 단계에서만 가림 — 높이 기준 셀 · 셀 1개 = 픽셀 1개 비트맵 · `FilterQuality.Low` 2배 보간 · `None` 확대 · `saveLayer`+`DstIn` 페더 4단계, blockRatio 0.08/0.14/0.18/0.22 판독성, Text 마다 vs 부모 하나, 함정 3가지 — 재사용 비트맵을 안 지우면 옛 값이 누적(평균 어둡기 27 vs 66) · 레이어 없는 `DstIn` 은 가장자리를 검은 띠로 · `drawWithCache` 요소가 람다 동일성 비교라 호출부 리컴포즈마다 비트맵 재할당(`remember`·`Modifier.Node` 로 고정), 시맨틱 누출과 `clearAndSetSemantics`, API 31 미만에서 무시되는 `Modifier.blur` 대조, release 그리기 0.40~0.55ms), Gooey 텍스트 모핑(겹친 두 단어에 블러 `blurBase/t − blurBase` · 알파 `t^0.4` 를 주고 부모 레이어 한 곳의 `graphicsLayer { colorFilter = ColorFilter.colorMatrix(알파 행 gain · bias) }` 로 임계해 녹여 붙이기, 진행은 graphicsLayer 블록에서만 읽어 단어가 바뀔 때만 리컴포즈, 코드 기본값 18 · −7 과 데모 페이지 값 3.9 · −38.25 비교. 원문 주장 세 가지를 PixelCopy 화면 픽셀로 실측 — 오프셋 열은 0~255 척도(견본 5개 소프트웨어 · 화면 128/64/128/173/255), 블러는 임계 레이어 경계에서 잘림(패딩 0 은 가장자리 잉크 255~450px · 48dp 는 0), "단어마다 따로 임계하면 안 붙는다"는 부풀린 주장(따로도 맞닿으면 이어지고 부모가 더하는 것은 2dp 다리 · 6~14px 목, 겹친 두 단어는 잉크 차 0.2~8%)), Canvas.drawMesh 리본(API 34 `Mesh` · `MeshSpecification` — 정점 162개 TRIANGLE_STRIP 의 위치 · 굵기를 정점 셰이더가 uniform 으로 계산하고 프레임마다 `uTime` 하나만 넣기, drawLine 80회 반복(굵기 하나 · 조각마다 굵기 — 틈과 겹침) 대조와 CPU 기록 시간, `drawMesh` 의 blendMode 가 메시 색 = dst · Paint = src · 기본 MODULATE 라 기본 Paint() 면 검게 나오는 것, 함정 — 원문 스니펫처럼 uTime 만 넣으면 빈 화면 · uniform 이름 오타는 debug(CheckJNI)에서 네이티브 abort · 비트맵 캔버스 예외 · 정점 버퍼는 생성 때 복사, API 34 미만은 같은 식의 CPU Path 대체) / `Modifier.blur { }` 점진 블러(Compose 1.13) — `BlurRadiusSpec` 일곱 가지를 PixelCopy 선명도로 판정(균일 API 31+ · 그라데이션 · stop · 방사형 · 셰이더 마스크 API 33+, API 30 은 모두 무시), `edgeTreatment` Unbounded 만 칸 밖으로 번짐, satin glass 헤더(블러는 목록에 세로 stop, 스크롤은 블록에서 읽어 리컴포지션 0), 공유 요소가 헤더 밑으로 돌아오면 오버레이라 끝나는 프레임에 한꺼번에 흐려지는 함정과 `renderInOverlayDuringTransition = false` · 원문 해법(끝난 뒤 800ms) 실측 / Wide Color Gamut(#181) — Display P3 색과 창 `colorMode`: 원문 조건 `window.isWideColorGamut` 은 이미 광색역 모드일 때만 true 라 켜지지 않음, `Configuration.isScreenWideColorGamut` 은 색 관리 여부까지 봐서 삼성 '선명한 화면'(NATIVE)에서는 false → 요청이 DEFAULT 로 렌더(창 버퍼 V0_SRGB), 같은 기기를 '자연스러운 화면' 으로 바꾸면 true → WIDE 창 버퍼 DISPLAY_P3(8비트) · P3 빨강 (1, 0, 0) 이 살아나고 창 그라데이션이 P3 에서 섞이며 screencap 은 Display P3 ICC 로 저장(#198), PixelCopy 로 창에 남은 P3 값 대조, Compose 1.12 부터 API 29+ 색 공간째 전달(1.11 `toArgb`) · 섞는 공간은 그리는 곳(Oklab 정지점) · sRGB 와 P3 를 한 Brush 에 넣으면 `IllegalArgumentException` · 사진 비트맵 RGB_565 띠(단계 116 → 15)
- **navigation**: Navigation3 중첩 라우팅(NestedRoutesNav3)
- **notification**: SnapNotify(Snackbar 간소화 라이브러리)
- **overlay**: 좌표 기반 스포트라이트 오버레이(코치마크) — `onGloballyPositioned`로 타깃 좌표 수집 → `Popup` 전체화면 오버레이(부모 클리핑에 갇히지 않음) → `Path.op(Difference)` + `clipPath`로 스크림에 구멍 뚫기 → `animateFloatAsState`로 스텝 전환 애니메이션
- **scroll**: 커스텀 TopAppBarScrollBehavior, nested scroll, IME 인터랙티브 제어(`Modifier.imeNestedScroll()`로 스크롤 제스처를 키보드 표시/숨김 애니메이션에 연결 + `imeAnimationSource`/`imeAnimationTarget`로 실제 애니메이션 진행률을 커스텀 UI에 동기화), 커스텀 오버스크롤(`OverscrollEffect` 직접 구현으로 기본 스트레치/글로우를 고무줄로 교체 + `LocalOverscrollFactory` 로 하위 트리 일괄 적용및 null 비활성화 + `withoutVisualEffect()`/`withoutEventHandling()` 로 이벤트와 시각 효과 분리)
- **shader**: AGSL Shader Live Tuning(API 33+ `RuntimeShader` + `graphicsLayer` renderEffect, 실시간 uniform 슬라이더와 셰이더 소스 재컴파일) + API 36 `RuntimeColorFilter` 카드 — 입력 색이 프리멀티플라이드인지(흰색 a=128 → 128), `saveLayer` 로 하위 트리에 걸기, 같은 필터를 같은 `Paint` 에 다시 넣으면 옛 유니폼으로 그리는 플랫폼 캐시(원문 주장 참 — null 뒤 다시 넣기, Compose `Image` 도 혼자 다시 그려지면 멈춰 필터 둘 번갈아 · renderEffect 로), AGSL 문자열은 만들 때마다 파싱(유니폼만 바꾸기의 약 30배) / 스크래치 아트 — 셰이더 배경을 통째로 그리고 `saveLayer` 안의 검은 판에 획마다 `BlendMode.Clear` 로 구멍(레이어 없으면 clip 이 있어도 획 자리가 검정 · `CompositingStrategy.Offscreen` 은 같은 결과), `ShaderBrush` 의 크기별 `createShader` 캐시(remember 한 브러시는 리컴포즈 10회에 0 · 매번 새 브러시는 createShader · 셰이더 컴파일 10), 기울기 State 를 `drawBehind` 안에서만 읽어 리컴포지션 0(8자 궤적 120 프레임 — 컴포지션에서 읽으면 120), `TYPE_GAME_ROTATION_VECTOR` → 저역 통과 + 작은 변화 무시(탁자 위 200 입력 중 1 만 내보냄) · 중립 자세에 수직인 두 축으로 기울기 · onPause 해제 · 시스템 애니메이션 꺼짐이면 정지, API 33 미만 정적 그라데이션
- **shapes**: CardCorners(모서리 스타일) / PolygonShape · MorphPolygonShape(Compose 1.13) — 팩토리와 `CornerRounding` fraction 기준(정다각형 · 별은 반지름, 사각형은 짧은 변), 진행률을 람다로 주면 리컴포지션 0 · 커지면서 모핑하면 크기는 scale 로(레이아웃 크기가 바뀌면 매 프레임 Morph 를 다시 만들어 15~65배), `transform` 은 제자리 변경이라 클릭에서 부르면 화면이 안 바뀌다가 다시 붙을 때 나눠 쓴 곳이 전부 바뀐다(`copy()`) · 캐시는 마지막 크기 하나, PolygonShape 일부(star · pill · CutCornerShape 변환)는 크기 0 에서 `IllegalArgumentException`(graphics-shapes 1.1.0 기준 — 1.0.1 은 regularPolygon · circle 까지, `ZeroSafeShape` 로 감싸기), `toPolygonShape()` 픽셀 차, 다각형 + RuntimeShader 테두리는 1.13 새 border 구현에서만
- **style**: Foundation Style API(Compose 1.11 도입 실험적 API, 1.12 에서 스코프 인터페이스 구조로 재편, 1.14.0-alpha03 에서 `styleable` · `Style` · 기본 속성이 지워지고 `StyleResolver` 구조로) — `stylePropertyOf` 로 속성 정의 + `CommonStyle { }` + `rememberStyleResolver` · `Modifier.styleResolver` · `appearance`(해석 값은 그리기 · 배치 단계에서만), 상태 블록(`pressed { }` 등)이 레이어를 올려 뒤에 선언한 기본값이 켜진 상태를 못 덮는 것(styleable 시절 선언 순서와 대조 · 거울 단위 테스트), `animate(spec) { }` 전환, 커스텀 `StyleStateKey`
- **tab**: ResponsiveTabRow(SubcomposeLayout 기반 반응형 탭)
- **visibility**: Visibility 처리 패턴 — `alpha(0f)` 로 숨긴 indeterminate 스피너는 창이 쉬지 않고 다시 그리게 한다(프레임 콜백 · 그린 프레임 · 스피너 그리기를 5초 창으로 실측, `dumpsys gfxinfo` 대조), 배치를 빼면 그리기는 멈춰도 무한 트랜지션의 프레임 요청은 계속되고 `if`/`AnimatedVisibility` 로 컴포지션에서 빼야 모두 0. 불투명 덮개 · Dialog 덮개 · 창 밖 `offset` · 크기 0 은 그리기 경로에 거르는 검사가 없어 보일 때와 똑같이 그리고, LazyRow 화면 밖 칸은 그리기 0 이지만 컴포지션에 남는 동안(멈추기 직전 마지막 측정이 지나친 칸 · 기본 미리 가져오기 · `LazyLayoutCacheWindow` 안) 시계가 돈다 — 손가락처럼 나눠 끌어 지나간 칸만 재사용 풀에서 비활성화되어 0 / `CapturedAnimatedVisibility`(Compose 1.13) — 닫으며 선택을 바로 null 로 지우면 `AnimatedVisibility` 는 닫는 프레임에 빈 칸이 되고도 내용 람다가 퇴장 내내 컴포지션에 남는다, 마지막 값을 붙들거나 Captured 를 쓰면 끝까지 나가며 Captured 는 내용을 첫 프레임에 놓는다(패널 높이 · `DisposableEffect` 실측), 선택을 먼저 비우고 visible 을 늦게 내리면 Captured 도 빈 그림을 들고 나간다, 나가는 동안 멈춘 그림(무한 스피너 그리기 0 · 터치 없음) · 다시 열면 내용 remember 가 처음부터, 원문 "퇴장 프레임 7~8% 빠름" 을 FrameMetrics 로 재측정(에뮬레이터 release: 전체는 빠르고 메인 스레드는 내용이 멈춰 있으면 오히려 조금 느림)
- **dynamic**: A2UI 컴포넌트 트리 렌더링(androidx.a2ui 1.0.0-alpha03) — 에이전트가 JSON(v0.9)으로 보낸 UI 트리를 `A2uiMessageProcessor` + `materialA2uiBasicCatalogV1` + `A2uiSurface` 로 Material 3 화면에 그린다. 미리 써 둔 대본 에이전트(네트워크 0)로 createSurface → updateComponents(바인딩 값이 없으면 준비 중) → updateDataModel → 버튼 이벤트가 데이터 모델에서 풀린 문맥과 함께 `outboundEvents` 로 나가고 답이 돌아오는 왕복, 틀린 메시지 4종이 파서 · 처리 중 · 렌더러 어디서 거절되는지

### **interaction** - 사용자 상호작용 & 제스처
- **clickevent**: 다양한 클릭 이벤트 처리와 중복 방지
- **drag**: 아이템 재정렬이 가능한 LazyColumn 드래그 앤 드롭
- **pointer**: IndirectPointerInputModifierNode 원시 트랙패드 캡처와 PointerEventType.Pan*/Scale* 표준 파이프라인 대조
- **refresh**: Pull-to-Refresh 구현과 새로고침 애니메이션
- **sticker**: 스티커 캔버스(드래그, 핀치 리사이즈, 회전, 스프링 물리, peel-off 애니메이션)
- **swipe**: Swipe to Dismiss, Material 3 SwipeToDismissBox

### **navigation** - 네비게이션
- Bottom Navigation 구현
- Navigation3(신규 네비게이션 컴포넌트)
- NestedRoutesNav3(중첩 라우팅)

### **data** - 데이터 관리 & 네트워크
- **api**: Retrofit API 호출, UseCase 패턴, 연결 끊김 처리, Ktor 고급 구성(MockEngine 위 Auth 토큰 리프레시·HttpRequestRetry 백오프 + 오리진 페일오버 — 원문의 검증 상황 10가지를 Ktor 플러그인으로 실행해 GET 만 재생·502~504 만 전환·POST 의 모호한 실패는 호출자에게·동시 실패는 실제로 쓴 오리진으로 판정·취소 시 폴백 없음·쿨다운 뒤 주 오리진 복귀를 기대값과 대조, 같은 판정을 단위 테스트로 고정), Gson 누락 필드 — 같은 응답(누락·명시적 null·키 이름 변경·낯선 값)을 일부만 기본값·전부 기본값·nullable 응답 모델 + 매퍼로 파싱해 Kotlin 기본값·non-null 이 우회되는 지점, 파싱은 성공하고 hashCode·copy()·when 등 값을 쓰는 줄에서 나는 NPE, Boolean 의 꺼짐/모름과 "Y"→false, `disableJdkUnsafe()` 의 한계, Retrofit·Ktor 컨버터 동일 결과를 실측 + 같은 응답을 kotlinx.serialization 1.13 Json 으로 — 생성자를 거쳐 누락 키는 기본값, 계약 위반은 파싱하는 줄에서 경로와 함께 실패, `coerceInputValues` 는 기본값 있는 프로퍼티의 null·모르는 enum 만, `MissingFieldException` 은 `JsonException` 이 아니라 `catch (e: JsonException)` 를 빠져나감, init 검증 실패는 `IllegalArgumentException` 그대로(1.12.0 의 `JsonDecodingException` 감싸기는 1.13.0 에서 되돌려짐), 중첩 한도 400(release 401 겹 too nested · 기기 debug 는 230~240 겹 StackOverflowError), value class private 생성자의 팩토리 우회와 필드에도 걸리는 serializer, 예외 메시지에 붙는 입력 JSON(다른 필드의 카드번호)과 `exceptionsWithDebugInfo`
- **cache**: Room 로컬 데이터 캐싱과 CRUD, 실시간 검색 / Ktor HTTP 캐시 — `HttpCache` 플러그인과 MockEngine 원 서버로 max-age·no-cache·no-store·ETag·Last-Modified 응답별 서버 도달·조건부 헤더·304 를 요청 단위로 대조(304 는 앱에 200 으로 보인다), private 응답 × `isShared`, Ktor 3.6.0 신규 `clearAllCaches()`·`FileStorage(Path, SystemFileSystem)` 디스크 영속·`acceptHeaderMergeStrategy`
- **download**: 이어받기·분할 다운로드(HTTP Range) — MockEngine 가짜 서버(Range·If-Range·ETag, Range 미지원·HEAD 거부·도중 끊김·파일 교체 스위치) 위에서 HEAD/`bytes=0-0` Resolve → 연결 N개 구간 병렬 + `FileChannel.write(buf, position)` → 공유 토큰 버킷(256KiB/s 에서 연결 1·4개 같은 합계) → `.part`·`.state` 일시정지·프로세스 종료 뒤 이어받기, 재개 확인 3가지(If-Range · 재개 전 HEAD 비교 · 확인 없음) × 교체 시점 2가지에서 HEAD 비교는 확인과 요청 사이 교체를 놓쳐 v1·v2 가 섞이는 것, 200 을 206 처럼 이어 쓰면 파일이 커지고 끊긴 응답을 완료로 보면 크기는 같은 채 구멍이 남는 것(CRC 로만 잡힘)을 실측
- **outbox**: 오프라인 아웃박스 전송 — 보내기를 Room `PENDING` 행(기기에서 만든 clientId 가 기본 키)으로 먼저 저장해 말풍선을 바로 그리고 WorkManager 워커가 그 행을 보낸다. MockEngine 가짜 서버(같은 clientId 는 한 번만 저장하는 멱등 · 대화별 seq · 파일 영속, 응답 유실·503·400·401·오프라인 스위치) 위에서 응답만 잃은 뒤 같은 id 재시도는 서버 1건 · 시도마다 새 id 는 2건, 응답 유실 직후 `am kill` 해도 시스템이 새 프로세스로 워커를 띄워 같은 id 로 재전송, 일시 장애 때 대화별 체인은 순서를 지키되 뒤 메시지가 백오프만큼 기다리고 따로 걸면 서버 순서가 뒤집히는 것, 워커가 `Result.failure()` 로 끝내면 함께 매단 메시지는 정책과 무관하게 FAILED·`APPEND` 는 끝난 뒤 등록한 메시지까지 FAILED(행은 PENDING 으로 멈춤) vs 행만 FAILED + `success()`, `@Upsert` 가 고유 인덱스 충돌 뒤 기본 키로 UPDATE 해 자동 증가 키 설계에서는 중복 도착의 seq 가 조용히 버려지고 `REPLACE` 는 local_id 를 바꾸는 것을 실측
- **paging**: 페이징과 무한 스크롤; Paging3 `RemoteMediator` 오프라인 우선 페이징(네트워크 + DB 이중 소스, DB를 단일 진실 공급원으로 — `LoadType` REFRESH/PREPEND/APPEND 분기, RemoteKeys 테이블, `initialize()` 캐시 게이팅, `loadState.source`와 `loadState.mediator`를 별개 축으로 관찰)
- **repository**: Advanced Repository Pattern — Memory → Disk → Network 다중 소스 우선순위 해석과 캐시 채우기
- **room**: Room `@Fts4` MATCH 검색 vs `LIKE '%q%'` 전체 스캔, `@Index` 단일/복합 인덱스 쿼리 성능, DAO 인터페이스 상속 + `withTransaction`을 통한 멀티 테이블 삽입
- **room3**: Room 3.0 — 드라이버별(플랫폼 · 번들) FTS5 유무, 같은 문서로 LIKE · FTS4 · FTS5 unicode61 · trigram 한국어 검색 비교, `withWriteTransaction` · `rollback` · `useReaderConnection`, `@Upsert` 의 UNIQUE 충돌, suspend 아닌 DAO
- **sse**: Server-Sent Events와 실시간 데이터 스트리밍(okhttp-eventsource 5.0.0 `BackgroundEventSource` — 호출자가 close() 하면 onClosed 가 오지 않는 4.0+ 동작을 반영) / Ktor 3.6.0 SSE 클라이언트로 같은 스트림을 Flow 로 받아 콜백 방식과 대조 — 전용 스레드 유무, 종료를 정한 뒤 도착하는 이벤트(콜백 0~15개 vs Flow 0개), Job 취소·화면 이탈 시 정리, Ktor 기본 재연결 0회
- **storage**: DataStore ↔ SharedPreferences 대조 — 동시 증가 100회(SP 의 잃어버린 갱신 vs `updateData` 직렬화), 쓰기 200회 비용(apply·commit·개별/묶은 `updateData`), 손상 파일(SP 는 빈 값으로 넘어가고 DataStore 는 `CorruptionException`·`ReplaceFileCorruptionHandler` 복구), `SharedPreferencesMigration` 전체·일부 키, 같은 파일 두 인스턴스 `IllegalStateException`, 프로세스 경계(`:remote` 와 같은 파일 동시 증가 — SP·단일용 DataStore 는 갱신을 잃고 단일용은 `.tmp` 이름 바꾸기 실패, `MultiProcessDataStoreFactory` 만 200/200·다른 프로세스 쓰기 수신) · 밀린 `apply` 를 `QueuedWork.waitToFinish` 로 메인 스레드가 치르는 시간 · 한 번 읽기 `fetchCurrentData()`(1.4.0-alpha01) vs `data.first()` — release AOT 회당 0.24~0.40µs vs 3.7~8.3µs, `by` 위임 래퍼는 `fetchCurrentData` 까지 delegate 로 넘겨 `data` 변환을 건너뛰고 손 래퍼는 기본 구현(`data.first()`)을 탐, scope 를 끝낸 store 는 두 길 모두 `CancellationException` 이라 잡지 않은 `launch` 가 조용히 '취소'로 끝남

### **system** - 시스템 연동 & 플랫폼
**platform**:
- **clipboard**: 클립보드 제한과 텍스트 처리 메뉴 — 창 포커스가 없으면 `getPrimaryClip()` 이 예외 없이 null(알림창만 내려 RESUMED 여도 거부, 홈은 CREATED)이고 변경 리스너도 오지 않는 것(API 31+ 는 텍스트 분류 뒤 쓰기 1회에 리스너 2회), 다른 앱 클립 읽기 알림(같은 클립·자기 앱 클립은 없음), `EXTRA_IS_SENSITIVE` 로 AOSP 복사 미리보기 가리기, 실험 전 클립 보관·복원 / PROCESS_TEXT 메뉴 항목 액티비티(기본 꺼짐·화면에서만 켜기)를 Compose·View·다른 앱 필드에서 대조 — Compose 기본 메뉴는 `startActivity` 로 열어 결과가 안 돌아오고 READONLY 가 뒤집힘, `filterTextContextMenuComponents`+`appendTextContextMenuComponents` 로 직접 연결, View 는 id 가 없으면 항목이 안 뜸, `<queries>` 없으면 다른 처리기 0개
- **contacts**: 연락처 쓰기는 편집기 인텐트로 · 읽기는 Contact Picker 로 — 다음 릴리스 타깃 시 막히는 `WRITE_CONTACTS` 직접 쓰기(`applyBatch` back-reference, 원문 Before)와 `ACTION_INSERT`·`ACTION_EDIT`·`ACTION_INSERT_OR_EDIT`(권한 없음)을 나란히: 저장했는데 `RESULT_CANCELED`(연락처 앱 첫 사용)·Samsung 피커 취소 1100 처럼 결과 코드로 저장을 못 가리는 것, `finishActivityOnSaveCompleted` 무관, `Insert.DATA` 의 표준 밖 MIME·사진 행이 Google 편집기에서 사라짐(Samsung 은 사진 표시), provider 의 이름 나누기 / API 37 Contact Picker(`ACTION_PICK_CONTACTS` — targetSdk 37 미만은 `EXTRA_USE_SYSTEM_CONTACTS_PICKER` 없으면 처리 앱 없음) 세션 URI(`0@` 사용자 id)·필드당 한 행·selection 예외·계정 열 제거, 레거시 `PickContact` 대조, URI 임시 권한이 프로세스가 아니라 받은 액티비티에 묶이는 것, `WRITE_CONTACTS` `maxSdkVersion` 으로 API 37 기기에서 쓰기 거부 미리 보기
- **display**: 디스플레이 주사율과 프레임 간격 — `Display.supportedModes`(사용자 설정에 따라 걸러지는 모드 목록)와 `preferredDisplayModeId` 창 단위 60/90Hz 요청을 `DisplayListener` 로 반영 확인(화면을 떠날 때 원복), `withFrameNanos` 2초 창으로 FPS·늦은 프레임 비율·p95/p99·최악 간격을 재고 부하(50ms 멈춤·매 프레임 13ms)로 평균 FPS 가 숨기는 끊김과 90Hz 의 줄어든 예산을 실측, Compose `preferredFrameRate` 가 API 35+ 에서만 `View.requestedFrameRate` 로 전달되는 경로(레이어가 다시 그려질 때 투표·움직이면 High 자동 투표), 지속 성능 모드, `FrameMetrics`(`Window.addOnFrameMetricsAvailableListener`) 단계별 프레임 시간 — 같은 13ms 부하를 컴포지션·`withFrameNanos`·`Modifier.layout`·`drawBehind` 에 두면 앞의 둘은 애니메이션, 뒤의 둘은 그리기 기록 단계로 잡히고 Compose 의 측정·배치는 FrameMetrics 측정·배치가 0 인 것(`dispatchDraw` 안에서 `measureAndLayout`)·`TOTAL_DURATION` 을 1/주사율이 아니라 `DEADLINE`(API 31+)과 비교해야 하는 이유를 실측
- **file**: 파일 선택과 SAF(Storage Access Framework) 처리
- **haptic**: Haptic Feedback(LocalHapticFeedback vs HapticFeedbackConstants 비교와 API 레벨별 지원 범위) + Compose 1.12 상호작용 사운드 — clickable·toggleable 이 탭마다 `LocalSoundEffect.playClickSound()` 를 자동 요청하는 기본값과 `SoundEffectOnInteraction(enabled = false)` 구역별 끄기를 구역별 "탭 수 · 요청 수"로 대조, pointerInput 제스처는 자동 재생이 없어 햅틱과 함께 직접 호출, 실제 재생 조건(시스템 터치음 + 무음·진동 모드 아님)을 실시간 표시
- **intent**: Intent 처리와 앱 간 데이터 공유
- **language**: 지역화, 시스템 언어 설정, 앱 내 언어 변경 / 시스템 앱별 언어 탭 — API 33 `LocaleManager.setApplicationLocales` 로 앱 전체 언어를 시스템에 맡기고 컨텍스트 교체 방식과 대조: 값이 바뀌면 액티비티 재생성(ViewModel·pid 유지), configuration 이 [앱 언어, 시스템 목록] 으로 합쳐져 `Locale.getDefault`·날짜 형식까지 바뀌고 `Resources.getSystem()` 도 섞인 값을 주는 것, `ja,en` 이 영어가 아니라 기본 values(한국어)로 떨어지는 이유(APK 에 라이브러리의 values-ja), ComponentActivity 에서 `AppCompatDelegate.setApplicationLocales` 가 조용히 무시되는 것, `android:localeConfig` 선언 전후 시스템 설정 "앱 언어" 화면, 시스템이 저장(프로세스 종료·재설치 유지, `pm clear` 로 초기화), `adb shell cmd locale set-app-locales` 를 실측
- **pip**: Picture-in-Picture compat(core 1.18.0) — `PictureInPictureParamsCompat`로 9개 필드를 버전 분기 없이 구성하고 `toPictureInPictureParams()`가 API 33/31/26으로 잘라내는 규칙을 플랫폼 getter 되읽기로 확인, 종횡비 허용 범위(0.418410~2.390000)와 `enterPictureInPictureMode`(RESUMED 필요) vs `setPictureInPictureParams`(정지 상태에서도 가능) 대조
- **powersave**: 절전 모드 감지와 배터리 최적화 / 백그라운드 제한 진단 탭 — 푸시·작업이 기기마다 늦거나 안 오는 이유를 앱이 스스로 읽어 판정: 앱 대기 버킷(`getAppStandbyBucket` — 앱이 앞이면 ACTIVE 라 백그라운드 때 값은 `queryEventsForSelf` 의 `STANDBY_BUCKET_CHANGED` 이력으로), 사용자의 '제한'(`isBackgroundRestricted` = 설정 '백그라운드 사용 허용' 끔), 배터리 최적화 예외('제한 없음' — 버킷도 숨은 값 5), Doze 깊은/가벼운·배터리 세이버·저전력 대기 브로드캐스트, 종료 기록(`REASON_USER_REQUESTED` 가 강제 중지·최근 앱 제거·Android 14 전 업데이트에 함께 쓰이고 설명 문자열로만 갈림)과 시작 기록(`wasForceStopped` 는 fork 시각이 이번 프로세스와 맞는 기록에서만 — API 35 에뮬레이터에서 목록 첫 기록이 지난 부팅 것이었고 부팅 직후엔 이번 실행 기록이 없었음), 설정 화면 이동(최적화 목록·앱 정보)과 adb 재현 명령
- **exitinfo**: 프로세스 종료 사후 분석 — ANR(메인 스레드 30초 막기)·크래시·`exitProcess(0)`·`Process.killProcess` 를 일으키기 직전에 종류·pid·시각을 남기고, 다음 실행에서 `getHistoricalProcessExitReasons`(API 30) 기록과 pid 로 대조: ANR = REASON_ANR(설명 'user request after error: Input dispatching timed out …'·트레이스) · 크래시 = REASON_CRASH(설명 'crash' 뿐 — 예외 클래스·메시지는 앱의 기본 처리기가 따로 기록) · exit = EXIT_SELF(status 0) · killProcess = SIGNALED(status 9), `setProcessStateSummary` 로 남긴 '하던 일'(128바이트 — 129바이트부터 IllegalArgumentException, 한글 42자), ANR 트레이스 main 스레드 스택(debug(HotSwan)는 앱 프레임 0줄 · release 는 `blockMainThreadForAnr` 가 6~7번째 줄), 입력 대기 한도 에뮬레이터 5초·Galaxy 10초
- **predictiveback**: Predictive Back Gesture(Android 14+ Flow 기반 엣지 스와이프 진행률 실시간 애니메이션)
- **process**: 멀티프로세스 앱 구조 — 같은 서비스를 기본 프로세스·`:remote`·`:isolated`(`isolatedProcess`)에 띄워 Messenger 로 왕복하며 프로세스별 PID·싱글턴·Koin 초기화 분리(`Application.onCreate` 프로세스 가드), 같은 프로세스는 통과하고 프로세스를 넘으면 `TransactionTooLargeException` 이 되는 바인더 한계(이진 탐색 경계 · 동기 1,040,384 B / oneway 520,096 B 실측), 원격 kill·크래시 후 자동 재연결과 1분 안 두 번째 크래시의 `onBindingDied`, 옛 Messenger 의 `DeadObjectException`, 격리 UID 의 권한·파일(ENOENT)·소켓(EACCES) 박탈, `getRunningAppProcesses` 프로세스 표와 PSS
- **biometric**: Biometric Authentication(biometric-compose 1.4.0 — Compose 연동. 폴백 없음=기본 취소 버튼, `CustomOption` → `CustomFallbackSelected` 결과, 폴백 여러 개(최대 4)는 Android 16 QPR2 미만에서 첫 번째만 쓰이는 규칙 + 본문 `PlainText` · `VerticalList`(API 35+, 항목 21개면 `launch()` 에서 IllegalArgumentException · 641자는 잘림), 권한(`SET_BIOMETRIC_DIALOG_ADVANCED`, signature|privileged)이 필요한 추가 옵션 버튼 · 로고는 `launch()` 에서 SecurityException, Class3 + `CryptoObject` 로 AES-GCM 암호화 · ECDSA 서명 — 인증 없이 쓰면 'Key user not authenticated', 지문 추가 등록 시 KeyPermanentlyInvalidatedException 실측)
- **quicksettings**: Quick Settings Tile
- **sensor**: 센서 퓨전 나침반(TYPE_ROTATION_VECTOR 방위각 파이프라인, remapCoordinateSystem 화면 회전 보정, 각도 랩어라운드를 견디는 저역통과 필터)
- **shortcut**: 앱 바로가기(dynamic, static, pin)
- **version**: Android SDK 버전 처리(targetSDK 34 권한 처리)
- **webview**: YouTube 임베드 WebView(전체 화면 커스텀 뷰) / JS ↔ 네이티브 브리지 — `addJavascriptInterface` 가 JavaBridge 스레드에서 동기로 불리는 것(JS 308ms 정지, 브리지 안 WebView 호출은 예외 → JS 오류)·인자/반환 타입 변환(`undefined`·객체 → "undefined", Int 버림, null 반환 → `undefined`, 돌려준 객체도 브리지)·`evaluateJavascript` 결과가 JSON 텍스트(예외도 null, Promise `{}`, 로드 직후엔 이전 문서)·`WebMessagePort` 대상 오리진 불일치는 조용히 미전달·dari 식 requestId 짝짓기(도착 순서 큐는 셋 다 엇갈리는데 앱 기록은 SUCCESS)·손 이스케이프 `\r` 로 응답 스크립트 SyntaxError·인터페이스가 모든 iframe·이동한 다른 오리진에 주입되고 `onPageStarted` 기반 오리진 검사는 로드 즉시 호출에 늦는 것·`removeJavascriptInterface` 는 다음 로드부터를 실측 / WebContent(androidx.web 1.0.0-alpha01, #170) — 웹 세션을 액티비티 재생성 너머로: 기기 WebView 가 광고하는 기능 이름 판정(alpha02 는 `WEB_CONTENT_V2` 를 물어 WebView 158 에서 미지원 · 133 은 `UnsupportedOperationException`), `recreate()` 에서 일반 WebView 는 새 페이지 · WebContent 는 같은 페이지(JS 메모리 · 폼 · 스크롤 · 타이머 · 설정 · `WebViewClient` 가 세션을 따라감), Compose 1.13.1 은 `onRelease` 때 뷰가 이미 부모에서 빠져 있어 detach 순서 예외가 안 나는 것 · 로드 가드 · 숨긴 채 다시 만들면 detach 해도 다음 attach 전까지 옛 액티비티 하나가 남는 것(GC 뒤 2개) · 금지된 attach 세 가지 예외를 실측

**deeplink**:
- **Dynamic App Links**: 서버의 Digital Asset Links JSON을 통해 앱 업데이트 없이 실시간으로 딥링크 동작을 제어(Android 15+) / 실제 수신 탭 — 매니페스트의 커스텀 스킴 액티비티 두 개(`composesample://` singleTop · `composesample-standard://` standard)로 링크를 받아, `order` 가 path 가 아니라 host 로 잡히는 함정(path 만 보면 "알 수 없는 경로: 4821"), 콜드 `onCreate` 의 링크를 첫 컴포지션 전까지 보류했다가 배출(보류 칸이 없으면 빈 화면), 재생성·프로세스 종료 복원 때 `savedInstanceState` 를 안 보면 같은 링크를 다시 처리하는데 그게 마지막 웜 링크가 아니라 처음 링크라 보던 화면이 바뀌는 것, singleTop 의 `onNewIntent` vs standard 의 인스턴스 쌓임, 백스택 합성(뒤로 = 홈 vs 앱 종료), 값 검증과 잘못된 링크 화면을 실측

**media**:
- **ffmpeg**: 비디오/오디오 인코딩/디코딩(2025.06 기준 라이브러리 호환성 문제로 주석 처리)
- **recorder**: 오디오/비디오 녹화와 미디어 녹화 상태 관리
- **video**: Media3(ExoPlayer) 비디오 재생 — 네트워크 비디오를 위한 `PlayerView`의 Compose 연동

**background**:
- **location**: Background Location Tracking — 실제 `foregroundServiceType="location"` 서비스, 순차적 권한 처리(포그라운드 → 알림 → 백그라운드), `CoroutineWorker`와 대비해 WorkManager가 지속적인 위치 추적을 대체할 수 없는 이유 설명
- **workmanager**: 백그라운드 작업과 태스크 스케줄링 / 주기 작업 재등록 탭 — 앱 업데이트에서 주기를 15분 → 30분으로 바꿔 같은 이름으로 다시 등록할 때 `ExistingPeriodicWorkPolicy` KEEP·UPDATE·CANCEL_AND_REENQUEUE 를 고유 이름 셋에서 동시에 실행해 대조: KEEP 은 기존 사용자에게 새 주기·태그가 끝내 안 가고(신규 설치에선 셋이 같아 데모에서 안 보임), UPDATE 는 같은 id·generation +1·주기 기준 시각 유지로 추가 실행 없음(같은 사양이어도 등록마다 generation 상승), CANCEL_AND_REENQUEUE 는 새 id 의 첫 실행이 곧바로 돌아 앱 시작마다 등록하면 매번 실행, 실행 중 재등록 시 UPDATE 는 끊지 않고 다음 실행부터(워커 gen 0 · WorkInfo gen 1) · CANCEL_AND_REENQUEUE 는 stopReason 1 로 중단을 실측 / Worker 예외 핸들러 — work-runtime 2.11 의 `setWorkerExecutionExceptionHandler`·`setWorkerInitializationExceptionHandler` 로 워커가 예외로 죽는 사각지대를 열고, 실행 중 throw / `Result.failure()` / 생성자 throw / 생성자 시그니처 불일치 4종을 넣어 무엇이 핸들러를 깨우는지 실측 대조(넷 다 WorkInfo 는 FAILED, 생성자 예외만 `InvocationTargetException` 으로 감싸져 message 가 null) / WorkManager 이벤트 리스너 — work 2.12 의 `setExecutionEventListener`·`setScheduleEventListener` 로 작업 수명주기를 suspend 스트림으로 관찰. 정상 체인·체인 실패·실행 중 취소·예외 4개 시나리오의 콜백 순서를 타임라인으로 대조하고(체인 실패 시 실행 축은 조용하고 스케줄 축만 `onPrerequisiteFailed` 를 준다), 같은 실패를 2.11 Consumer 핸들러와 나란히 받아 호출 모델·순서 차이를 비교 / 주기 작업 실행 시각 탭 — 다음 실행이 "마지막 실행 끝 + 주기"라 실행 시각에 끌려가는 것(…:46.810)과 워커가 실행 안에서 다음 :00/:30 슬롯을 `setNextScheduleTimeOverride` + `updateWork` 로 지정해 정각(…:00.000)에 고정하는 것을 대조, 오버라이드의 최소 15분(첫 실행만 예외)·한 번만(실행 후 지워짐, 태그만 바꾼 updateWork 에는 남음, clear)·재시도에서 백오프보다 우선·flex 첫 실행(주기 − flex)·CANCEL_AND_REENQUEUE 와 함께면 IllegalArgumentException 을 WorkInfo.nextScheduleTimeMillis 와 소스 규칙 기대값으로 실측

**notification**:
- **Live Updates 알림**: Android 16 승격(promoted) 알림 — `NotificationCompat.ProgressStyle`의 세그먼트/포인트/트래커 아이콘, 설정자가 없고 세그먼트 길이 합으로 정해지는 `progressMax`, API 36 미만에서 단색 진행 막대 한 줄로 축약되는 폴백을 빌드된 Notification의 extras 실측으로 확인
- **Notification MetricStyle**: androidx.core 1.19 의 지표 알림 — `NotificationCompat.MetricStyle` + `Metric` 값 6종(FixedInt·FixedFloat·FixedText·FixedDate·FixedTime·TimeDifference)과 semantic style, 앱 도메인 값 하나에서 (API 37+) MetricStyle 과 (전 버전) content text·크로노미터 폴백을 함께 만드는 구조(생성자·TimeDifference 팩토리가 `@RequiresApi(37)`), API 37 미만에서 `apply()` 가 아무것도 그리지 않고 extras 에만 싣는 것을 앱 경로/강제 부착 extras 대조로 실측, `setCriticalMetric` 범위 미검사와 Api37Impl 의 `indexOf` 변환(범위 밖 → -1, 같은 지표 둘 → 첫 번째), 생성·빌드 시점 검증 예외, `NotificationCompat.Builder(context, notification)` 왕복 복원

**ui**:
- **widget**: Glance 위젯(App Widget)

**others**:
- **ai**: Gemini Nano 온디바이스 추론(AICore), AppFunctions 1.0.0(앱 기능을 에이전트용 함수로 — `@AppFunctionServiceEntryPoint` · `@AppFunctionDeclaration` 을 KSP 가 서비스 · 스키마 XML · inventory 로, 자기 패키지는 권한 없이 검색 · 실행. SDK 검색은 기기 AppSearch 가 v2 를 색인해야 결과가 나오고(Pixel 8 API 36 에뮬은 0개), 플랫폼 API 로 ID 실행하면 생성 서비스가 돌아 생략한 매개변수는 0 · 함수는 main 스레드 · 예외 매핑 · 실행 중 켜고 끄기를 실측. debug 핫 리로드가 생성 직렬화기를 깨뜨려 제외)
- **security**: App Security 진단(실제 TLS 인증서 피닝 · 인증서 차단 목록을 애플리케이션 Interceptor / 네트워크 Interceptor / `HostnameVerifier` 에서 검사해 `EventListener` 타임라인으로 차단 전에 나간 것 비교 — 응답 뒤 / 요청 전 / TLS 직후, Play Integrity mock), API 요청 서명(HMAC + 재전송 방지), Hardware-Backed Keystore, IPC/Exported Component 보안, Screenshot Detection / Security State(androidx.security:security-state 1.1.0) — 기기 SPL·커널·모듈 버전을 로컬로 읽고(`getGlobalSecurityState`·`getDeviceSecurityPatchLevel`), `createVulnerabilityReportUrl()` 로 받은 OSV 보고서를 `loadVulnerabilityReport` 에 넣어 게시 SPL·아직 없는 수정(게시 SPL 기준 `getPatchedCves` − 기기 SPL 기준)·`isDeviceFullyUpdated`·`areCvesPatched`, 업데이트 제공자 IPC(`queryAllAvailableUpdates` — GMS 1곳 응답). SYSTEM_MODULES SPL 은 감시 모듈 중 최솟값, 지원 종료 커널 계열은 비교 제외 / TLS ClientHello(loopback 서버로 HttpsURLConnection · OkHttp · HttpEngine 의 첫 메시지를 받아 키 교환 목록 · 양자 내성 X25519MLKEM768 · 크기 비교, 1,400B 조각 수신)

### **architecture** - 아키텍처 & 개발 도구
**pattern**:
- **compositionLocal**: CompositionLocal 기초, Static/Dynamic 비교, 트리 시각화
- **coroutine**: 코루틴 기초, 내부 동작, withContext vs launch 비교
- **effect**: Side Effect 처리(LaunchedEffect, SideEffect, SnapshotFlow 등)
- **error**: Sealed 인터페이스 도메인 에러 처리 — 예외 던지기 대신 sealed interface를 함수 반환 타입으로 써서 실패 케이스를 시그니처에 직접 드러내고, exhaustive when으로 처리 누락을 컴파일 타임에 강제
- **molecule**: Molecule 프리젠터(Cash App molecule-runtime 2.3.0) — 같은 이벤트를 Flow(`combine`·`flatMapLatest`·`stateIn`) 프리젠터와 `@Composable` 프리젠터(`launchMolecule`)에 흘려 전이·검색 수를 대조(둘 다 검색어를 바꾼 첫 모델이 '새 검색어 + 이전 결과'), `RecompositionMode` Immediate/ContextClock 의 쓰기 패턴별 방출 수, `launchMolecule`(핫) vs `moleculeFlow`(콜드) 두 수집기의 컴포지션·검색 수(5/2 vs 10/4), 시계 없는 ContextClock 이 처리기에는 원인을 주고 호출자는 예외 없이 첫 값을 받는 것(2.2.0 은 'The composition is disposed') 실측
- **appstate**: AppState(androidx.appstate 1.0.0-alpha05 — 2026-12-28 alpha02 에서 올림, 앱이 이미 Compose 1.14 알파라 끌어올림 없음) — 두 화면이 한 `StateStore` 를 나눠 쓰는 라이브 카드, `StateStoreKey` 가 data class 가 아니라 class 키는 인스턴스마다 다른 칸(`in` 은 키를 넣지 않음), alpha04 에서 빠진 `autoClearKey` 대신 `listener` + `LaunchedEffect(userId)` 로 장바구니를 비울 때 조건별 결과(매번 비우면 복원 · 손님 장바구니까지 지우고, 문서 예 `userId == null` 은 alice → bob 에서 장바구니가 넘어감), `transform` 의 when 분기 안 `collectAsState` 가 분기를 떠나면 수집 취소(Flow `flatMapLatest` 판과 같은 값 · 수집자 수), `syncToDataStore` 가 null 은 안 쓰고 기본값으로 되돌린 값은 쓰며 복원 전 쓰기를 덮는 것, `PersistToDataStore.name` 저장 이름, JVM 테스트의 `Trace` 목과 `transformTest` 가 먼저 돌면 전역 스냅샷 알림이 테스트 dispatcher 에 묶이는 함정을 실측
- **mvi**: MVI 아키텍처 패턴과 단방향 데이터 흐름
- **remember**: rememberSaveable(재생성 생존), rememberSerializable(Compose 1.12 — @Serializable 데이터 클래스를 Saver 없이 저장, 손으로 쓴 Saver 가 새 필드를 놓치는 대조, SnapshotStateSetSerializer 로 mutableStateSetOf 저장, 다크 모드 재생성·프로세스 종료 후 복원 실측, 1.12.1 SnapshotStateSet Parcelable 버그와 LazyColumn 의 보이는 항목만 저장 규칙), rememberUpdatedState(최신 콜백), derivedStateOf(연산 최적화) 비교
- **retain**: Compose retain API 실물(runtime-retain 1.12.1) — 같은 카운터를 remember·rememberSaveable·retain·ViewModel 로 보관해 `Activity.recreate()`·다크 모드·헤더 ← 로 닫고 다시 열기·프로세스 종료에서 남는 것과 진행 중 작업이 재생성을 넘는지 대조, `RetainObserver` 다섯 콜백의 실제 순서(RESUMED 에서 if 로 숨기면 곧바로 onRetired — remember 와 같음, `ManagedRetainedValuesStore` 안에서는 숨겨도 같은 객체, 키 변경, 미리 컴포즈 후 cancel 의 onUnused, 재생성에서 `DisposableEffect` 만 재시작하는 `RetainedEffect`), `RetainedValuesStoreRegistry` 로 탭별 보존과 `clearChild`, `key()` 를 빠뜨리면 다른 탭의 객체가 돌아오는 함정

**development**:
- **compose17**: Compose 1.7 신규 기능(Graphics Layer, Path Graphics, LookaheadScope 등)
- **concurrency**: 코루틴 내부 동작, withContext 패턴, Race Condition(공유 가변 상태 보호 4전략 — 비보호 · Atomic · Mutex · 단일 스레드 confinement 를 같은 부하로 돌려 정확성 · 소요시간 비교), Select Expressions(`select { }` 로 여러 suspending 작업을 경쟁시켜 먼저 끝난 결과만 채택 — `onAwait` 최속 미러 · `onTimeout` 폴백 · `onReceiveCatching` 다중 채널), Coroutine Bridges(suspendCoroutine/suspendCancellableCoroutine으로 콜백 기반 API를 suspend 함수로 변환 + 콜백 대신 사람의 응답을 `CompletableDeferred` 로 기다리기 — 질문을 `StateFlow` 에 올리고 `await()` 에서 멈췄다가 다이얼로그가 `complete` 로 깨우는 구조, 원문에 없는 대기 중 취소 시 유령 다이얼로그와 `finally` 정리·identity 확인, 밀려난 요청의 `null`, 재생성에는 남고 프로세스 종료엔 사라지는 상태), 스택 트레이스 복구(suspend 경계에서 호출자 프레임이 사라지는 것을 실측 + assertion 기반 DEBUG 스위치가 안드로이드에서 꺼져 있는 이유 + 필드가 하나만 있어도 반사 복사가 스킵되는 규칙과 `CopyableThrowable` + stdlib `StackTraceRecoverable` — 코루틴 1.11.0 은 인터페이스가 아니라 `copyForStackTraceRecovery` 라는 메서드 이름으로 찾아 이름만 같은 public 메서드도 쓰이고, 둘 다 구현하면 `createCopy` 가 이기며 `null` 은 생성자 복사로 넘어가지 않고 복사를 끔(라이브러리 복사 함수를 직접 불러 복구가 꺼진 기기에서 확인) + `_COROUTINE` 경계 프레임 직접 재현), 구조적 동시성 가드레일(coroutines 1.11 이 `launch(Job())`·`launch(NonCancellable)`·`runInterruptible(Job())` 에 붙인 경고 오버로드의 구조 + 실제로 돌려 부모 취소가 닿지 않고 `coroutineScope` 가 기다리지 않으며 인터럽트가 안 되는 것을 실측, 정적 타입이 `CoroutineContext` 면 경고 없이 통과하는 빈틈과 대안, `StateFlow.onSubscription`·`SharedFlow.asFlow`·`CompletableDeferred.asDeferred` 노출 대조, 가드레일이 못 잡는 취소 경로 버그 — stdlib `runCatching`·`catch (e: Exception)` 이 `CancellationException` 을 삼켜 취소된 루프가 남은 항목을 전부 '실패'로 처리하고 끝까지 도는 것을 `runCatchingCancellable`·`ensureActive()` 와 대조, 예외를 잡는 함수에 `EXACTLY_ONCE` 계약을 붙이면 초기화 안 된 non-null `val` 이 null 로 읽히는 것, 함수 속에 숨은 `viewModelScope.launch` 때문에 `collectLatest` 가 옛 검색을 끊지 못하는 경쟁)
- **coordinator**: Coordinator 패턴 구현
- **cursor**: Cursor IDE 관련 예제(AI 코딩 어시스턴트 활용)
- **di**: Koin Compiler Plugin 1.3.0-Beta1 실적용 — 빌드가 startKoin · koinApplication 진입점마다 DI 그래프를 검사(빠진 생성자 매개변수 D001 · get()/koinViewModel() 호출 위치 D002 · 순환 D004, 이 앱에서 낸 오류 원문), 빌드를 통과하고 실행 중에 터지는 한정자 불일치 · parametersOf 누락을 격리 그래프에서 실행, 조건부 모듈 목록 하나가 컴파일 단위 전체의 검사를 끄는 동작과 Kotlin 버전 호환 실측(1.2.4 는 2.4.21 경고 한 줄 · 2.5.0 오검출 → 1.3.0-Beta1)
- **featureflag**: Type-Safe Feature Flag(컴파일 타임에 안전한 플래그 정의와 롤아웃 제어)
- **flow**: FlatMap vs FlatMapLatest 비교 / 속도 제어 연산자(buffer · conflate · debounce · sample 을 빠른 emit + 느린 collect 타임라인으로 비교) / onEachBatch(크기 · 시간 윈도우 기준 배치 집계 커스텀 연산자 — 단건 처리 vs bulk insert) / Flow 함정 — 같은 콜드 Flow 를 두 곳에서 수집하면 업스트림이 두 번 돌아 두 화면이 서로 다른 응답(v1·v2)을 그리는 것과 `shareIn(WhileSubscribed(), replay = 1)` 공유(1번)를 API 호출 수로 대조, 늦은 구독자(replay 0 → 받은 값 없음 · 1 → 캐시 v1)와 구독자 0 뒤 재구독(업스트림 재실행 + 옛 값 v1 을 먼저 받고 v2 — `replayExpirationMillis` 기본값 Long.MAX_VALUE, `stopTimeoutMillis` 5초 안이면 재실행 없음, `replayExpirationMillis = 0` 이면 v2 만), `catch` 가 자기보다 상류만 잡는 것(아래 `onEach`·`collect` 람다 예외는 catch 0번으로 밖으로)과 취소의 관계(수집 코루틴 취소·수집을 감싼 `withTimeout` 은 그냥 통과, 상류 안 `withTimeout` 의 `TimeoutCancellationException` 은 잡혀 -1, 그 핸들러에서 `CancellationException` 을 다시 던지면 launch 가 실패 보고 없이 취소로 끝남) 실측 — 참고 글의 catch 예제는 `flowOf(1000)` 에 `it == 1` 이라 예외가 나지 않음 + 5번 카드(#205): `catch` 는 내부에서 `Throwable` 을 받아 상류의 `AssertionError` · `TODO()`(NotImplementedError) · `StackOverflowError` 도 폴백 -1 로 삼킴, `retry(3)` 은 기본 조건 `{ true }` 라 Error 에도 상류 4번, `runCatching` 도 같음 — `if (it !is Exception) throw it` 은 Error 만 내보내고 IllegalStateException 은 여전히 삼키며, IOException 만 받는 catch · retry 가 나머지를 모두 밖으로 내보내는 것을 처리 방식 6 × 던진 것 5 로 대조
- **init**: 초기화 로직과 상태 관리, 앱 시작 최적화(App Startup / Baseline Profile / Koin lazy 초기화)
- **internals**: How Compose Works(Composition/Layout/Draw 단계), RememberObserver와 컴포지션 생명주기(onRemembered/onForgotten/onAbandoned 실측), Composition Observer(어떤 상태가 어떤 스코프를 무효화했는지 알려주는 인과 로그, `Snapshot` 관찰 API와의 상호 보완적 커버리지 대비), Slot Tree Inspector(`parseSourceInformation`으로 `compositionData`를 순회해 각 슬롯 그룹을 함수명/파일/라인/파라미터로 해석), Recomposer 레지스트리 관찰(`Recomposer.runningRecomposers`(옵트인 불필요) + `RecomposerInfo.observe(CompositionRegistrationObserver)`로 프로세스 전역의 컴포지션 등록/해제 관찰)
- **language**: Sealed Class Interface(타입 안전 계층 구조), Name-Based Destructuring(Kotlin 2.3.20 이름 기반 구조 분해), Kotlin 2.4 언어 기능(Collection Literals / Context Parameters) / 민감 값·불법 상태를 타입으로 막기 — 결제 시스템 패턴(Verifone, KotlinConf 2026)을 옮겨 가림 value class `Pan`(private 생성자 + toString 재정의 + `toNetwork()` 출구)이 문자열 템플릿·data class·`Pan?`·List·예외 메시지(logcat 스택 트레이스 포함)를 전부 `PAN[****1111]` 로 가리는 것과 거부 결과의 입력도 `RawPan` 으로 감싸야 하는 이유, Gson 이 그 장치를 우회하는 두 경로(직렬화는 toString 을 거치지 않아 원문 · `{"value":…}` — Pan 전용 TypeAdapter 도 value class 필드는 JVM 에서 String 이라 안 걸림 / 역직렬화는 private 생성자·검증 팩토리를 건너뜀 → nullable 응답 DTO + 팩토리), `@ExposedCopyVisibility` 의 public `copy()` 로 팩토리가 거부할 객체를 만드는 것 vs `@ConsistentCopyVisibility`(private — 표시 없는 선언·바깥 copy 호출은 2.5.0 에서도 경고, 오류 전환은 "이후 릴리스"), 타임아웃을 `TimedOut` 결과로 받아 재시도 대신 조회하면 승인 2건 → 1건을 실측 / Kotlin companion 블록 · 확장(실험 — `companion { }` 멤버는 클래스 자체의 static(`$Companion` 없음), `companion fun T.f()` 는 파일 파사드의 수신 없는 static 이라 자바는 `FileKt.f()`, companion object 만 값으로 넘어감 · 블록 안 `init` 불가 · 같은 이름 확장 platform declaration clash. 결합 플래그(2.4.21 · 2.5.0)가 컴파일 결과 전체를 pre-release 로 표시해 `:companionlab` 모듈에만 켜고 app 은 자바 진입점만 부름 — 모듈 추가 전후 app 클래스 · KSP 산출물 9,095개 해시 동일) / Kotlin 2.5.0 full value class(실험 — 프로퍼티 여럿인 `value class Point(val x, val y)` 는 equals · hashCode · toString 만 생기고 copy · componentN 이 없으며, 같은 `val (y, x)` 가 data class 는 위치로 · value class 는 이름으로 풀려 값이 바뀜. JVM 은 펼쳐지지 않는 일반 클래스(자바 `==` 는 false), sealed value class · value object, 막히는 것 10가지 원문. `-Xfull-value-classes` 가 같은 컴파일의 data class 까지 pre-release 로 표시해 `:valueclasslab` 모듈에만 켬) / Java 플랫폼 타입 String!(주석 없는 Java 가 돌려준 null 을 받는 방법 6가지 — Kotlin 2.5.0 은 타입을 적은 줄 · non-null 인자 자리 · Kotlin 메서드와 람다 입구에만 검사를 넣어, 추론으로 받은 값은 쓰는 함수에서 VM 메시지로 터지고 변수를 넘기면 메시지 없는 `checkNotNull`. androidx.annotation · JSpecify 주석은 경고가 아니라 컴파일 오류, 거짓 `@NonNull` 은 받는 줄에서 터지고 `?:` 는 '항상 왼쪽' 경고와 달리 폴백이 동작. R8 을 켜면 검사가 `getClass()` 로 바뀌어 메시지가 사라짐 — 같은 소스를 R8 9.5.29 로 줄여 에뮬 ART 에서 실측. app 모듈의 첫 `.java` 소스)
- **performance**: Inline Value Class(성능 최적화), Stability Annotations(@Stable/@Immutable로 불필요한 리컴포지션 방지), Phase Reads(상태를 읽은 단계 · 역방향 쓰기 — 원문 5사례를 단계별 횟수로)
- **preview**: Compose Preview 기능, @Preview 내부 동작(렌더링 파이프라인, LocalInspectionMode, MultiPreview), Preview-only Annotation(@RequiresOptIn으로 컴파일 타임에 Preview 전용 Composable 제한)
- **rebound**: 역할 기반 리컴포지션 예산 모니터링
- **strictmode**: StrictMode 정책 위반 감지(메인 스레드 디스크/네트워크 I/O, 미해제 closeable)
- **test**: UI 테스트 TDD(+ ui-test 1.13 `TestFailurePolicy` — 일부러 틀린 단언으로 실패 순간 스크린샷 · UI 트리 자동 저장, 산출물 위치 · 스위트 인자 · 핸들러 예외 실측), 리컴포지션 감지, Coroutine Flow Testing(Turbine), Screenshot Testing(Paparazzi/Roborazzi), Preview-Driven Screenshot Testing(@Preview를 source of truth로 locale/fontScale/theme 매트릭스 파생), 스크린샷 테스트 이미지 결정론화(LocalAsyncImagePreviewHandler로 비동기 이미지 픽셀 고정), Compose UI Testing(createComposeRule, onNodeWithTag, performClick 등 테스트 패턴 가이드), WorkManager 테스트 하네스(work-testing의 TestDriver로 네트워크·충전 제약과 24시간 초기 지연을 기다리지 않고 통과, TestListenableWorkerBuilder 격리 실행 + runAttemptCount 주입으로 재시도 분기 검증) / Power-Assert(Kotlin 2.4.20) — 같은 조건을 plain·`@PowerAssert` 함수에 넣어 실패 메시지 대조, `PowerAssert.explanation` 의 `CallExplanation` 구조(인자 구간·부분식 값으로 직접 메시지 만들기), 한 번만 평가·실패 시에만 설명 생성·리플렉션 호출은 설명 null 실측, 기존 `kotlin.test` 단위 테스트에 그대로 적용, AGP 컴파일 이름 때문에 기본 `compilationFilter`(TESTS)가 안드로이드에 안 걸리는 함정과 debug HotSwan 제외
- **time**: kotlin.time 시간 API — Clock.System.now()/Instant 벽시계 vs TimeSource.Monotonic.markNow()/elapsedNow() 단조시계, measureTimedValue의 Duration 정밀도, TestTimeSource로 실시간 대기 없이 시간 전진
- **tracing**: Perfetto 커스텀 트레이스 이벤트(`Trace.beginSection`/`endSection`의 스레드 페어링 함정을 실측 + `beginAsyncSection`/`endAsyncSection`·`setCounter`로 안전하게 트레이싱) / tracing 2.0(tracing-wire 2.0.5) — 앱이 `TraceDriver`·`TraceSink` 로 직접 쓴 Perfetto 파일을 다시 읽어 `traceCoroutine` 구간이 스레드마다 조각나도 BEGIN=END·flow 1개로 이어지는 것, 같은 Tracer 의 동기 `beginSection` 을 다른 스레드에서 닫으면 `IllegalArgumentException`, 토큰(`tokenFromCoroutineContext`·`tokenForManualPropagation`) 없이는 끊기는 흐름 연결, 의존성만 넣어도 App Startup 이 시작마다 빈 트레이스 파일을 쌓는 것(매니페스트에서 제거) 실측 / 리컴포지션 원인 트레이싱(runtime-tracing 1.13, debug 전용) — 상태 쓰기와 그 쓰기가 연 리컴포지션 그룹을 in-process Perfetto 파일의 flow id 로 이어 앱 안에서 '어느 줄의 쓰기 → 어느 리더' 를 보이고(HotSwan 이 해석한 함수의 쓰기는 앱 줄 없음 · 제외한 함수는 파일:줄), 리컴포지션 추적 · 범주 네 조합의 읽기 비용(둘 다 켜면 나머지 조합의 수십 배) · 파일 증가 · 시작 초기화가 #124 의 빈 파일을 되살리는 것(debug 매니페스트에서 제거 → 카드에서 늦게 초기화) 실측 / ProfilingManager(API 35) — 같은 메인 스레드 Gson 부하를 `Debug.startMethodTracing*`(앱 프로세스 안 추적기 — 추적 스레드 1~2개가 늘어남)와 `ProfilingManager` 스택 샘플링(시스템 traced_perf 가 기록 — 앱 스레드 0개)으로 기록하고, 결과 파일을 앱 안에서 다시 읽어 메인 스레드 샘플 중 Gson 프레임 수 · 맨 안쪽 Java 프레임 순위 · 거절 오류 코드(이미 기록 중 3 · 앱 한도 2) · 전역 수신기를 실측 + Java 힙 덤프(`JavaHeapDumpRequestBuilder`) — 정적 레지스트리에 리스너를 남기는 화면을 5번 열고 닫은 뒤 덤프를 앱 안에서 읽어 리스너 인스턴스를 세고(누수 5 → 5 · 해제 0 → 0 · GC 없이 찍으면 버린 5개도 남음), 시스템이 앱을 fork 한 복제 프로세스에서 덤프해 메인 스레드 멈춤이 평소와 구분되지 않는 것과 앱 안 `Debug.dumpHprofData`(백그라운드 스레드에서 불러도 덤프 내내 멈춤 · 50~557MB)를 대조 + API 36 시스템 트리거(`ProfilingTrigger` APP_FULLY_DRAWN · ANR) — 시험 모드로 상시 트레이스를 켜고 ANR · 콜드 스타트 `reportFullyDrawn` 순간 복제된 스냅숏(앱 몫 17~20MB · 사건 전 83~197초)을 전역 수신기로 받아 앱 안에서 읽어 막은 구간이 담긴 것을 확인, 트레이스가 없으면 조용히 버려짐 · WARM 실행의 보고는 결과 없음 · 쿨다운 1시간과 재등록 초기화 · 앱이 죽으면 다음 실행에서 수신 · 등록 없이 제거하면 시스템 서버에만 NPE 실측 + 앱이 정한 구간의 시스템 트레이스(`SystemTraceRequestBuilder` + `CancellationSignal`) — 화면이 들어올 때 요청 · 떠날 때 취소해 떠난 순간까지 담긴 파일(6초 1.7~2.0MB · 떠난 뒤 2.2~2.3초)과 androidx.tracing 틱이 남은 수를 세고, 256KB RING_BUFFER 는 마지막 0.3~0.4초만 · DISCARD 는 차면 결과 5(파일 없음) + 힙 임계값 감시 덤프 — 1초마다 사용률을 읽어 3번 연속이면 요청하는 순수 함수 판정 · 앱 쿨다운, 연달아 넘을 때 시스템 한도(2)가 먼저 막는 것과 덤프를 읽은 직후 사용률이 튀는 것(53% → 72% → GC 뒤 53%) 실측
- **type**: 변수 타입 활용과 컴파일 타임 최적화

**others**:
- **lifecycle**: AutoCloseable(자동 리소스 정리 + 실제 `ViewModelStore.clear()` 로 재는 규칙 7가지 — 키 자원은 확장 속성(`getCloseable ?: also { addCloseable }`)으로 두 번 읽어도 같은 인스턴스, 같은 키 재등록은 이전 자원을 그 자리에서 닫음, 닫힘 순서는 키 자원(넣은 순서 · 기본 `viewModelScope` 는 처음 읽은 자리) → 생성자 · 키 없는 자원(넣은 순서 — 역순 아님) → `onCleared()`, clear 뒤 등록은 바로 닫히지만 `getCloseable` 은 닫힌 자원을 그대로 돌려줌, 잠금 없는 확장 속성의 경합, `ViewModel(viewModelScope)` 주입 scope 는 clear 때 취소되어 공유하면 다른 ViewModel 작업까지 멈춤) / Composable 범위 LifecycleOwner — lifecycle 2.10 의 `rememberLifecycleOwner(maxLifecycle, parent)` 로 하위 트리에 상한 걸린 수명주기를 준다. HorizontalPager 의 현재 페이지만 RESUMED, 이웃 페이지는 STARTED 로 캡해 `repeatOnLifecycle(RESUMED)` 작업이 멈추는 것을 틱 수로 대조(상한 적용 10/0/0 vs 상한 없음 10/10/10), 상한 변경·백그라운드 왕복·컴포지션 이탈(ON_DESTROY) 이벤트 로그 / SavedState 저장 층(savedstate 1.6 — `encodeToSavedState` 기본 설정은 기본값과 같은 필드를 저장하지 않아 기본값을 바꾼 다음 버전에서 사용자 선택을 잃고, enum 은 순번으로 저장돼 앞에 항목을 끼우면 값이 밀림. 같은 ViewModel 의 `saved { }` 를 세 owner 에 두고 `am kill` 뒤 복원 대조 — 부모 레지스트리를 같이 쓰는 owner 는 `SavedStateHandle` 이 저장되지 않음(이 앱 호스트의 버그였고 `SaveableStateProvider` 로 고침), `asContainer()` 키 목록, `SavedStateContainer` 규칙 6가지: 늦은 등록 복원 · 미소비 보관 · `restoreState(null)` 초기화 · 같은 키 교체와 `ClassCastException` · 등록 전 `remove` · Compose `SaveableStateRegistry` 브리지)
- **modularization**: 모듈화 전략
- **navigation**: Navigation3(개념 시뮬레이션 + `NavDisplay` · `entryProvider` · `rememberNavBackStack` 실물 카드), NestedRoutesNav3(시뮬레이터 + 탭마다 `rememberNavBackStack` · `rememberDecoratedNavEntries` 실물 카드), Nav3 ViewModel 스코프(Nav2 자동 스코프 vs Nav3 기본 — pop 해도 ViewModel 이 남는 것과 NavKey 별 ViewModelStore 로 복원하는 패턴을 시뮬레이션으로 보이고, 실물 카드에서 lifecycle-viewmodel-navigation3 의 `rememberViewModelStoreNavEntryDecorator` 유무로 엔트리별 인스턴스 · Pop 시 onCleared 를 대조), Nav3 SavedStateHandle(복합 객체를 담은 NavKey 의 역직렬화 크래시 재현과 id + Repository 복원을 시뮬레이션으로 보이고, 실물 카드에서 `@Serializable` 키 + 엔트리 ViewModel 의 SavedStateHandle 이 재생성 · 프로세스 종료를 넘기는 것과 람다 필드 키는 컴파일은 되지만 저장 순간 SerializationException 인 것을 확인), NavigationEvent 디스패처(androidx.navigationevent 로 back/forward 양방향 이벤트 — DirectNavigationEventInput 으로 제스처 없이 주입해 콜백 순서를 결정론적으로 재현, 진행률은 콜백이 아니라 transitionState 로만 오는 설계, currentInfo/backInfo/forwardInfo 와 게이팅 실측 · 1.2.0 의 입력원 핸들러 상태 질의(`hasEnabled*Handlers`·`onHasEnabled*Changed`)·Owner 팩토리·fallback·뗀 입력원 무시를 실측), Nav3 SceneStrategy 바텀시트(실제 androidx.navigation3 로 `SceneStrategy` 를 구현해 `OverlayScene` 시트를 층층이 쌓기 — 시트 아래 화면은 컴포지션에 남아 Lifecycle 만 STARTED 로 캡되는 것, pop 후 `onRemove` 가 끝날 때까지 남는 퇴장 타이밍, 시트가 직접 `NavigationBackHandler` 를 가져야 back 이 새지 않는 이유 실측), Nav3 딥링크·결과 전달(navigation3 1.2.0 Deep Link API — `UriDeepLinkMatcher`(직렬화 키) · `withBackStack` 합성 백스택(조건부) · `StaticKeyDeepLinkMatcher`+action/mimeType 필터 · `DeepLinkRequest(intent)` 를 매처 13개에 대고 `MatchResult.compareTo` 로 고르기 — 정확한 경로 우선, 커스텀 스킴의 authority, 빈 쿼리·Boolean·enum·`Int?` 디코딩 규칙, Map 필드 키는 null 이 아니라 예외 / Result API — `ResultEventBus` 의 `ResultEffect`·`conflateAsState` 가 키마다 채널 하나를 나눠 받는 것(버퍼 결과는 먼저 붙은 수집기가 전부, 둘 다 대기 중이면 분배), 버퍼 64 초과 결과의 조용한 손실, 재생성·프로세스 종료에 백스택은 복원되고 결과는 사라지는 것 실측)
- **state**: SnapshotFlow(State → Flow 변환), Compose Snapshot System(State<T> 내부 동작 — Snapshot 격리 모델, derivedStateOf 최적화, withMutableSnapshot을 통한 원자적 상태 변경), Per-Item ViewModels(아이템별 ViewModel 스코프 — 수작업 per-key Store vs lifecycle 2.11 `rememberViewModelStoreProvider`·`rememberViewModelStoreOwner`, 구성 변경·삭제(`clearKey`)·접기·스크롤 이탈·화면 이탈별 정리 시점 실측, Provider 는 LazyColumn 밖에), derivedStateOf 의 숨은 비용(리컴포지션은 건너뛰어도 재계산은 한다 — 축소 페이월에서 탭 하나가 부르는 오버라이드 해석·속성 재계산·리컴포지션·폰트 로드를 킬 스위치 3개(조건 입력 미리 읽기·기반 `structuralEqualityPolicy`·폰트 equals)로 측정해 런타임 규칙으로 계산한 예상과 대조 + Compose 1.13 `computedStateOf` 로 바꿔 보기 — 캐시가 없어 결과가 같으면 읽은 스코프마다 검사 1 + 구독 재읽기(`rereadTrackedInstances`) 1, 위층이 기반을 읽을 때마다 기반을 다시 계산해 페이월 탭의 기반 해석이 3 → 15~20, 같은 쓰기를 두 API 로 기기의 실제 컴포지션과 JVM 하네스에서 세어 대조, 계산 안 쓰기는 `IllegalStateException`)

### **etc.**
- 실무에서 활용 가능성이 높은 다양한 기타 예제

## 참고 사항
- 일부 예제(예: 권한 관련)는 기본 설정이 필요할 수 있습니다
- Compose 1.4.0-alpha04 이하 버전에서는 키보드 관련 이슈가 있을 수 있습니다
- 실제 앱에 필요한 기본 로직이 구현되어 있어 그대로 재사용할 수 있습니다
- 라이브러리 버전이 업데이트되면서 구현된 일부 기능이 동작하지 않을 수 있습니다
- 버전 호환성이 깨진 예제는 삭제하지 않고 전체 주석 처리하여 보존합니다
- **`local.properties`**: git 으로 추적하지 않습니다(`.gitignore` 대상). 클론 후 Android Studio 가 자동 생성하거나, 직접 만들어 `sdk.dir=<Android SDK 경로>` 를 넣으면 됩니다
- **Cursor Rules**: `.cursor/rules`의 mdc 파일은 Cursor IDE에서만 동작하며 다른 IDE에서는 영향을 주지 않습니다

## 더 알아보기
- **앱 설치 및 실행**: 프로젝트를 clone해서 직접 빌드/설치하면 다양한 컴포넌트와 UI 예제를 실기기에서 확인할 수 있어 더 편리합니다. 코드만으로는 파악하기 어려운 애니메이션, 제스처, 상호작용을 직접 체험해 보세요.
- **예제 설명**: 각 예제에 대한 상세 설명은 [티스토리 블로그](https://heegs.tistory.com/category/Android/Jetpack%20Compose)에서 확인할 수 있습니다.
- **규칙 문서**: 상세 규칙은 `app/src/main/java/com/example/composesample/docs/`(사람/Claude용)와 `.cursor/rules/*.mdc`(Cursor 전용)에 나뉘어 있습니다. 두 출처는 일부만 매핑되므로 함께 참고하세요. 전체 문서 목록은 `docs/README.md`를 확인하세요.
- **AI 코딩 어시스턴트**: Cursor IDE 사용 시 자동으로 적용되는 규칙이 일관된 코드 생성을 돕습니다.

## 라이선스

이 프로젝트는 [MIT License](LICENSE)를 따릅니다. 학습 및 참고 목적으로 자유롭게 사용하실 수 있습니다.
