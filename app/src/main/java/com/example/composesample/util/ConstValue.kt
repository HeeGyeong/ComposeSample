package com.example.composesample.util

// [UTIL-01 — 결정 완료, 미진행(won't-do)] ConstValue 분할은 영구 보류한다. (재논의 불필요)
//  ExampleRouter 의 146분기 when 은 레지스트리(ExampleUiRegistry.kt)로 분리 완료(커밋 da927855)되어
//  가독성 핵심 문제는 이미 해소됨. 반면 이 ConstValue 분할은 전 코드베이스의 `ConstValue.Xxx`
//  참조 355곳(15개 파일) + 멤버 import ~140건을 대량 파손시키는데 이득은 파일 길이 단축(미관)뿐 →
//  이득 < 위험으로 의도적 미진행(중앙 상수 파일 패턴 유지). object 는 Kotlin 에서 파일 분할 불가.
object ConstValue {
    // ==================== Intent & Code Type ====================
    const val IntentType = "type"
    const val ExampleType = "example"

    // ==================== Shortcut 관련 ====================
    // ShortCutKey: 숏컷 키, ShortCutTypeXML: XML 정의, ShortCutTypeDynamic: 동적 생성, ShortCutTypePin: 핀 고정
    const val ShortCutKey = "shortcut_key"
    const val ShortCutTypeXML = "type_xml"
    const val ShortCutTypeDynamic = "type_dynamic"
    const val ShortCutTypePin = "type_pin"

    // ==================== 외부 URL ====================
    const val SSEWikiURL = "https://stream.wikimedia.org/v2/stream/recentchange"

    // ==================== UI 컴포넌트 예제 ====================
    // LazyColumn(키보드 이슈), LazyStaggeredGrid(폭포수 그리드), ClickEvent(중복 방지), FlexBox(유동 레이아웃), WebView(YouTube), TextStyle(스타일링 + Compose 1.13 LineHeightStyle.Mode 줄마다 줄 높이 — Fixed 는 큰 줄을 눌러 잉크가 상자 밖으로 · PerLine 은 큰 줄만, 자동 줄바꿈 문단에서는 큰 줄 다음 줄이 높이를 물려받음 · 오프스크린 줄별 잉크 실측), StickyHeader(고정 헤더), ReverseLazyColumn(역방향), AutoSizingText(자동 크기), CardCorners(모서리 스타일), ButtonGroup(M3 Expressive — 1.5.0 실물: 넘침 메뉴의 토글은 켜짐 표시 없음 · 고정 폭 그룹이 넘치면 크래시 · expandedRatio 는 처음 값이 굳고 이웃 한계 24dp 에서 멈춤 · 재생성 뒤 메뉴 닫힘), Visibility(가시성 처리 + alpha(0f) 로 숨긴 무한 애니메이션이 만드는 프레임 — 프레임 콜백 · 그린 프레임 · 그리기 실측, 배치 안 함 · if · AnimatedVisibility 대조 + 덮개 · Dialog · 창 밖 offset · 크기 0 은 계속 그리고 Lazy 화면 밖 칸은 컴포지션에 남은 동안 시계만 — 마지막 측정이 지나친 칸 · 미리 가져오기 · 캐시 창), FancyTopAppBar(고급 TopAppBar), CanvasShapes(Canvas 도형 그리기), ResponsiveTabRow(반응형 탭), CustomTextRendering(커스텀 텍스트 렌더링), DialComponent(Dial 컴포넌트), EmbeddedPhotoPicker(임베디드 포토 피커 + photopicker-embedded alpha03 실물 탭 — EmbeddedPhotoPickerView 설정은 세션 열 때만 · setProvider 로 다시 열기 · visibility 자동 전달), LargeContentViewer(Large Content Viewer 접근성), MotionBlur(스피닝 휠 모션 블러), EmbeddedPickerCompose(BottomSheet 통합 + URI 수명 + 선택 동기화 + EmbeddedPhotoPicker alpha03 실물 탭 — deselectUri 회수 콜백 실측 · 같은 state 재생성 API 36 크래시와 치우고 다시 놓기 · 닫힐 때 onError · 스크롤 밖 SurfaceView), AdaptiveLayout(WindowSizeClass 반응형 레이아웃), CustomLayout(MeasurePolicy 커스텀 레이아웃), RichContentTextInput(contentReceiver로 이미지/파일 붙여넣기), FlowRowLayout(FlowRow/FlowColumn 공식 Flexbox 레이아웃 + Compose 1.13 FlexBox 대조 — 기본 NoWrap 눌림 · Wrap 이면 FlowRow 와 같은 자리 · maxItemsInEachLine 을 config 블록에서 읽어 리컴포지션 0 · grow/shrink/weight 폭 검산 · fillMaxWidth 가 grow 로), ComposeLoaders(Rose/Lissajous/Lemniscate/Spirograph/Cardioid/Butterfly 수학 곡선 로딩 애니메이션 + 3D 궤도 로더 — Matrix.map 은 z 를 안 돌려줘 values 로 map3 · z 순 정렬(화가 알고리즘) 픽셀 검사 · 프레임마다 새 브러시 vs 재사용 측정), TextFieldMaxLength(InputTransformation이 프로그래매틱 변경에 미적용되는 숨겨진 버그 + LaunchedEffect 해결책), DocumentEditingTextField(undoState/selection/AnnotatedString 미리보기/멀티 커서 시뮬레이션 + foundation 1.12.1 서식 편집 — addStyle·TrackedRange·ExpandPolicy·textStyles, undo 와 서식, 입력/출력 변환, 서식 저장 Saver), TextSelectionControl(읽기 전용 텍스트 선택 — SelectionContainer/DisableSelection 부분 제외/controlled 오버로드로 Selection 오프셋 관찰/LocalTextToolbar 교체로 플로팅 툴바 가로채기 + 1.12 SelectionState 와의 차이 대조), SyntaxHighlighting(AnnotatedString + 정규식 토크나이저로 Kotlin 코드 하이라이팅 미니 데모), ParticleEmitter(Canvas + withFrameNanos 기반 물리 파티클: 폭죽/별가루), Material3Expressive(M3 1.4.0 SecureTextField 난독화 모드 + M3 1.5.0 정식 Expressive 실측 — 선형 Wavy 는 0% · 100% 근처에서 그리지 않아도 프레임 시계가 돌고 원형은 멈춤 · SplitButtonLayout trailing 우선 폭 · 같은 높이 · 광학 중앙 −2dp, HorizontalFloatingToolbar exitAlways 가 부모 밖까지 나가 카드 안이면 clipToBounds · 반 넘게 내려야 나옴, Hero 캐러셀 칸은 모두 큰 폭 배치 + 마스크 · drawInfo 는 그리기에서 읽기, LoadingIndicator 는 아직 실험), ModifierOrder(modifier 순서가 layout/draw/hit-test에 미치는 영향 비교), FreehandDrawing(Canvas + awaitEachGesture 자유 곡선 그리기 — 닿은 곳부터 historical 중간점까지 쌓고 position 만 쌓은 선과 겹쳐 비교 · 원 재생 · MotionEventPredictor 다음 위치 예측(재생 곡선 3종), MVI Intent/Reducer로 undo/redo 스택·색상·굵기 관리), WaveformCanvas(고정 샘플레이트 생체신호를 링 버퍼에 적재해 Canvas로 실시간 렌더링 — ECG/PPG 합성, Sweep/Scroll 모드, 드로우 단계 상태 읽기로 리컴포지션 회피, graphicsLayer() 로 다시 기록 범위 좁히기), LazyListReusePool(contentType에 아이템 고유값을 넘겨 재사용 풀 버킷이 폭증하면 슬롯이 회수되지 않는 함정을 GC 후 생존 페이로드 수로 실측), GridLayout(Compose 1.11 실험 Grid API — CSS Grid 착안 non-lazy 2D 트랙 레이아웃), MediaQuery(Compose 1.11 실험 MediaQuery API — 창 크기·기기 자세·포인터 정밀도를 선언적으로 질의, ComposeUiFlags 활성화 함정 + mediaQuery/computedMediaQuery 리컴포지션 범위 실측), FlowOverflow(FlowRow/FlowColumn maxLines + FlowRowOverflow.expandIndicator/expandOrCollapseIndicator "+N개 더보기" 인디케이터 + ContextualFlowRow 인덱스 기반 지연 생성 — SideEffect 계측으로 FlowRow는 전량 컴포즈·ContextualFlowRow는 화면에 보이는 만큼만 컴포즈됨을 실측 대조), SpotlightOverlay(onGloballyPositioned로 타깃 좌표 수집 → Popup 전체화면 오버레이 → Path.op(Difference)+clipPath로 스크림에 구멍 뚫기 → animateFloatAsState 스텝 전환 애니메이션인 코치마크 패턴), DialogBlur(다이얼로그 배경 블러 — blurBehindRadius/FLAG_BLUR_BEHIND 크로스 윈도우 vs setBackgroundBlurRadius 윈도우 배경 vs Modifier.blur 구분 + isCrossWindowBlurEnabled 실시간 구독 + GraphicsLayer 캡처 후 소프트웨어 박스 블러 폴백 비용 실측 + Compose 1.13 DialogProperties 블러 선언 — Unspecified · NaN 은 창을 안 건드려 이전 값이 남음 · windowShape 는 왼쪽 위 반경 하나 · 블러 영역은 카드가 아니라 창 · 손으로 깐 창 배경은 1.13 이 덮음 · 블러가 꺼지면 isCrossWindowBlurEnabled 로 scrim 고르기), DisplayCutoutInsets(디스플레이 컷아웃 & 인셋 — safeDrawing/safeGestures/safeContent 합집합 구성 대조 + 기기 컷아웃(Display.getCutout)과 내 윈도우 인셋의 불일치를 layoutInDisplayCutoutMode/edge-to-edge 토글로 실측 + 인셋 패딩 modifier 가 실제로 넣는 여백을 측정해 consumeWindowInsets/recalculateWindowInsets 로 0 이 되는 과정 + WindowInsets.cutoutPath(Compose 1.11 신규)와 displayShape Path 렌더링), MeshGradient(Compose 1.12 신규 MeshGradientPainter — 공개 진입점은 Painter 하나(Config/Renderer 는 Kotlin internal), 격자 크기·bilinear/bicubic 색 보간 대조, 꼭짓점 드래그·제어점(자동 추론 vs 직접 지정)·색 편집과 추론 규칙 픽셀 검증, OkLab 보간 실측, draw 단계 애니메이션 비용·리컴포지션 실측, 기본 검정 Paint 로 drawVertices 를 불러 기기에 따라 전부 검게 나오는 문제의 판정과 흰 Paint 소프트웨어 캔버스 호환 모드, 꼭짓점 누락·고유 크기 없음·그리는 시점 예외 함정 + 1.13 렌더러 — API 34+ 화면은 Mesh 셰이더 · Canvas(bitmap) 은 drawVertices 대체 경로라 HardwareRenderer GPU 오프스크린으로 화면 판정 분리, 생성자의 MeshSpecification 컴파일), LazyListCacheWindow(LazyLayoutCacheWindow ahead/behind 로 미리 컴포즈·유지되는 아이템 실측, LaunchedEffect 노출 로그 함정 vs onVisibilityChanged·onFirstVisible, Pausable composition prefetch 프레임 분할), RibbonModifier(컴포저블을 감아 도는 리본 Modifier — 극좌표 나선 경로 + PathMeasure.getTangent 부호로 앞뒤 구간 분할 + dashPathEffect phase 로 drawContent() 앞뒤 번갈아 그리기 + chainPathEffect 진행률, phase 트릭이 구간 길이가 같을 때만 맞는 함정·progress 값 전달 시 drawWithCache 캐시 무효화 실측), Pixelate(값을 그대로 컴포즈한 채 그리기 단계에서만 가리는 모자이크 Modifier — 높이 기준 셀·coarse/fine 비트맵·None 확대, 지우기 생략 비침·레이어 없는 DstIn 함정, 시맨틱 누출과 clearAndSetSemantics, API 31 미만에서 무시되는 blur 대조, 매 프레임 오프스크린 비용), SystemPhotoPicker(시스템 Photo Picker 실물 — PickVisualMedia/PickMultipleVisualMedia 폴백 사슬(시스템·시스템 앱 대체·문서 선택기)과 SDK 확장 버전, 요청 옵션이 엑스트라로 가는 모양, 여러 장 한도 초과 launch 예외, 받은 URI 권한 플래그·수명·takePersistableUriPermission, EXIF GPS 위치 제거 대조), AdaptivePaneScaffold(Material3 Adaptive ListDetail/SupportingPaneScaffold + ThreePaneScaffoldNavigator — 창 크기대로·강제 2분할·강제 1분할 배치, BackNavigationBehavior 4종 비교), DateTimePicker(M3 날짜·시간 선택기 — DatePicker/DateRangePicker/TimePicker·TimePickerDialog, 날짜 값이 UTC 자정 millis 라 기기 시간대로 읽으면 UTC 보다 늦은 곳에서 하루 전 · 로컬 자정을 넘기면 서울에서 하루 전 선택, SelectableDates 의 now 비교·기기 시간대 요일 함정, 날짜 millis 에 시·분을 더하면 UTC 벽시계 시각), SystemBarAppearance(시스템 바 아이콘 색 선언 — 들어올 때 저장·나갈 때 복원하는 방식과 창마다 요청을 쌓는 요청 스택을 즉시 교체/AnimatedContent/NavDisplay 전환 순서로 실측 대조, 다이얼로그 자기 창(DialogWindowProvider), PixelCopy 로 읽은 바 뒤 색으로 아이콘 대비 판정 + enableEdgeToEdge 의 SystemBarStyle auto/light/dark/바 뒤 색 판정 4종 — auto 는 다크 모드로 아이콘을 고른다, 남는 설정 변경 리스너 뷰·API 35 FORCE_LIGHT_NAVIGATION_BARS 비트까지 되돌리기), GooeyTextMorph(Gooey 텍스트 모핑 — 겹친 두 단어에 블러 · t^0.4 알파를 주고 부모 레이어 한 곳의 알파 임계 ColorMatrix 로 녹여 붙이기, PixelCopy 로 잰 원문 주장 3가지: 부모 한 레이어 vs 따로 · 오프셋 0~255 척도 · 레이어 경계에서 잘리는 블러), MeshRibbon(Canvas.drawMesh 리본 — API 34 Mesh · MeshSpecification 의 정점 셰이더가 정점마다 위치 · 굵기를 정하는 TRIANGLE_STRIP, drawLine 반복 대조 · BlendMode DST/MODULATE/SRC × Paint 색 · 함정 4가지 PixelCopy 실측), CapturedAnimatedVisibility(Compose 1.13 — 닫으며 선택을 바로 null 로 지워도 마지막 그림이 나가는 퇴장: AnimatedVisibility + null(빈 칸) · 마지막 값 붙들기와 패널 높이 · 내용 해제 시점 대조, 늦은 visible 이면 빈 그림, 나가는 동안 멈춘 그림 · 다시 열면 처음부터, 원문 '퇴장 프레임 7~8% 빠름' FrameMetrics 재측정), PolygonShape(Compose 1.13 PolygonShape · MorphPolygonShape — 팩토리 · CornerRounding fraction 기준, 람다 진행률 리컴포지션 0 · 크기는 scale 로(레이아웃 크기면 매 프레임 Morph), transform 제자리 변경이 화면에 안 나오다 공유한 곳 전부 바뀌는 함정 · copy() · 마지막 크기 캐시, 크기 0 IllegalArgumentException 과 ZeroSafeShape, toPolygonShape 픽셀 차 · 다각형 RuntimeShader 테두리), ProgressiveBlur(Compose 1.13 Modifier.blur { } — BlurRadiusSpec 균일 · 그라데이션 · stop · 방사형 · 셰이더 마스크와 API 31/33 경계 PixelCopy 선명도 판정, edgeTreatment 번짐, satin glass 헤더 스크롤 연동(블록에서 읽기 리컴포지션 0), 공유 요소가 헤더 밑으로 돌아올 때 오버레이라 끝 프레임에 갑자기 흐려지는 함정 3방식 실측), WideColorGamut(광색역 — Display P3 색과 창 colorMode: 원문 조건 window.isWideColorGamut 은 이미 광색역 모드일 때만 true 라 켜지지 않음 · 창 픽셀 PixelCopy 로 기본 모드 sRGB 잘림 대조 · Compose 1.12 부터 API 29+ 색 공간째 전달(1.11 toArgb) · 섞는 공간은 그리는 곳 · sRGB 와 P3 를 한 Brush 에 넣으면 IllegalArgumentException · 사진 비트맵 RGB_565/HARDWARE/F16), VerticalText(androidx.text 세로 쓰기 1.0.0 — 높이가 열 수를 정하고 폭은 따라감 · Mixed/Upright/Sideways 열 높이(API 36+ 글꼴 세로 advance vs 1em 가정) · 가로짜기 1.1em · 루비 · 권점 폭(눕힌 라틴 권점 없음) · 높이 무한 한 열 · 폭 부족 잘림 · 고유 높이 · remember 없는 buildVerticalText 매번 새 배치 · API 28 이하 한글 눕힘 재현)
    const val LazyColumnExample = "lazyColumnExample"
    const val LazyStaggeredGridExample = "lazyStaggeredGridExample"
    const val LazyListReusePoolExample = "lazyListReusePoolExample"
    const val LazyListCacheWindowExample = "lazyListCacheWindowExample"
    const val GridLayoutExample = "gridLayoutExample"
    const val FancyTopAppBarExample = "fancyTopAppBarExample"
    const val CanvasShapesExample = "canvasShapesExample"
    const val ResponsiveTabRowExample = "responsiveTabRowExample"
    const val CustomTextRenderingExample = "customTextRenderingExample"
    const val DialComponentExample = "dialComponentExample"
    const val MonthPickerDialExample = "monthPickerDialExample"
    const val ParticleEmitterExample = "particleEmitterExample"
    const val FreehandDrawingExample = "freehandDrawingExample"
    const val WaveformCanvasExample = "waveformCanvasExample"
    const val RibbonModifierExample = "ribbonModifierExample"
    const val EmbeddedPhotoPickerExample = "embeddedPhotoPickerExample"
    const val ClickEventExample = "clickEventExample"
    const val FlexBoxLayoutExample = "flexBoxLayoutExample"
    const val WebViewIssueExample = "webViewIssueExample"
    const val TextStyleExample = "textStyleExample"
    const val StickyHeaderExample = "stickyHeaderExample"
    const val ReverseLazyColumnExample = "reverseLazyColumnExample"
    const val AutoSizingTextExample = "autoSizingTextExample"
    const val CardCornersExample = "cardCornersExample"
    const val ButtonGroupExample = "buttonGroupExample"
    const val VisibilityExample = "visibilityExample"
    const val LargeContentViewerExample = "largeContentViewerExample"
    const val MotionBlurExample = "motionBlurExample"
    const val EmbeddedPickerComposeExample = "embeddedPickerComposeExample"
    const val AdaptiveLayoutExample = "adaptiveLayoutExample"
    const val MediaQueryExample = "mediaQueryExample"
    const val AdaptivePaneScaffoldExample = "adaptivePaneScaffoldExample"
    const val CustomLayoutExample = "customLayoutExample"
    const val RichContentTextInputExample = "richContentTextInputExample"
    const val FlowRowLayoutExample = "flowRowLayoutExample"
    const val FlowOverflowExample = "flowOverflowExample"
    const val ComposeLoadersExample = "composeLoadersExample"
    const val TextFieldMaxLengthExample = "textFieldMaxLengthExample"
    const val DocumentEditingTextFieldExample = "documentEditingTextFieldExample"
    const val TextSelectionControlExample = "textSelectionControlExample"
    const val FormValidationExample = "formValidationExample"
    const val SyntaxHighlightingExample = "syntaxHighlightingExample"
    const val Material3ExpressiveExample = "material3ExpressiveExample"
    const val ModifierOrderExample = "modifierOrderExample"
    const val SpotlightOverlayExample = "spotlightOverlayExample"
    const val DialogBlurExample = "dialogBlurExample"
    const val DisplayCutoutInsetsExample = "displayCutoutInsetsExample"
    const val MeshGradientExample = "meshGradientExample"
    const val PixelateExample = "pixelateExample"
    const val SystemPhotoPickerExample = "systemPhotoPickerExample"
    const val DateTimePickerExample = "dateTimePickerExample"
    const val SystemBarAppearanceExample = "systemBarAppearanceExample"
    const val GooeyTextMorphExample = "gooeyTextMorphExample"
    const val MeshRibbonExample = "meshRibbonExample"
    const val CapturedAnimatedVisibilityExample = "capturedAnimatedVisibilityExample"
    const val PolygonShapeExample = "polygonShapeExample"
    const val ProgressiveBlurExample = "progressiveBlurExample"
    const val WideColorGamutExample = "wideColorGamutExample"
    const val VerticalTextExample = "verticalTextExample"

    // Autofill(Compose Foundation 자동완성 — Modifier.semantics { contentType } 로 Username/Password/Email/PostalCode 힌트 부여 + LocalAutofillManager commit/cancel 트리거, 가용성은 OS/단말 의존)
    const val AutofillExample = "autofillExample"

    // AgslShaderTuning(API 33+ RuntimeShader + graphicsLayer renderEffect 로 AGSL 셰이더 실시간 튜닝: uniform 슬라이더 조절 + 셰이더 소스 라이브 편집/재컴파일, 미지원 단말 placeholder + API 36 RuntimeColorFilter 카드 5 — 입력은 프리멀티플라이드 · saveLayer 로 하위 트리 · 같은 필터를 같은 Paint 에 다시 넣으면 옛 유니폼(원문 Skia 함정 참, Compose Image 도 혼자 다시 그려지면 멈춤 → 필터 둘 번갈아 · renderEffect) · AGSL 은 만들 때마다 파싱(유니폼만 바꾸기의 약 30배)), ScratchFoil(스크래치 아트 — 셰이더 배경을 통째로 그리고 오프스크린 레이어의 검은 판에 획마다 BlendMode.Clear 구멍, ShaderBrush 크기별 createShader 캐시와 브러시 수명, 기울기 센서 → 저역 통과·작은 변화 무시 → drawBehind 안에서만 읽어 리컴포지션 0, API 33 미만 정적 그라데이션)
    const val AgslShaderTuningExample = "agslShaderTuningExample"
    const val ScratchFoilExample = "scratchFoilExample"

    // FoundationStyleApi(Compose 1.11 Foundation Style API: Modifier.styleable + Style{} DSL 로 컴포넌트 상태별 스타일 선언 — pressed/hovered/focused/checked/selected/disabled 변형 + animate() 전이 + 커스텀 StyleStateKey + 조건부 Modifier 체이닝과 리컴포지션 대조, 부록으로 디자인 토큰 전파 패턴)
    const val FoundationStyleApiExample = "foundationStyleApiExample"

    // Coil3Image(Coil 3 이미지 로딩: AsyncImage crossfade/placeholder/error 상태 + memoryCachePolicy ENABLED/DISABLED 토글로 dataSource(NETWORK/MEMORY_CACHE/DISK) 추적 — 같은 요청으로 보는 AsyncImage 는 key() 로 다시 만들어야 재실행 + 커스텀 ImageLoader 메모리/디스크 캐시 구성 — coil3 네임스페이스로 기존 Coil 2와 공존), TiledImageDeepZoom(BitmapRegionDecoder 타일 딥줌 — 보이는 512px 타일만 배율에 맞춘 inSampleSize 로 디코딩, 전용 스레드·지난 요청 취소·바이트 LRU 캐시, 개요 바닥, 한 번에 디코딩한 183MB 비트맵과 대조)
    const val Coil3ImageExample = "coil3ImageExample"
    const val TiledImageDeepZoomExample = "tiledImageDeepZoomExample"

    // ==================== 스크롤 & 제스처 예제 ====================
    // PullToRefresh(당겨서 새로고침), PullScreenPager(풀스크린 페이저), FlingBehavior(스크롤 커스텀), SwipeToDismiss(스와이프 삭제), SwipeToDismissM3(M3 스와이프 삭제), DragAndDrop(드래그 앤 드롭), NestedScrolling(중첩 스크롤), CustomScrollBehavior(커스텀 TopAppBarScrollBehavior), StickerCanvas(스티커 제스처 캔버스), ImeNestedScroll(스크롤 제스처로 키보드 열고/닫기 + imeAnimationSource/Target로 애니메이션 진행률에 커스텀 UI 동기화), IndirectPointer(IndirectPointerInputModifierNode 원시 트랙패드 캡처 + PointerEventType.Pan*/Scale* 표준 파이프라인 대조 — 터치스크린 멀티터치로는 Pan*/Scale*가 켜지지 않음을 실측), CustomOverscroll(커스텀 오버스크롤 — OverscrollEffect 직접 구현으로 기본 스트레치/글로우를 고무줄로 교체 + LocalOverscrollFactory 로 하위 트리 일괄 적용/null 비활성화 + withoutVisualEffect()/withoutEventHandling() 로 이벤트와 시각 효과를 서로 다른 컴포저블에 분리)
    const val PullToRefreshExample = "pullToRefreshExample"
    const val PullScreenPager = "pullScreenPager"
    const val FlingBehaviorExample = "flingBehaviorExample"
    const val SwipeToDismissExample = "swipeToDismissExample"
    const val SwipeToDismissM3Example = "swipeToDismissM3Example"
    const val DragAndDropExample = "dragAndDropExample"
    const val NestedScrollingExample = "nestedScrollingExample"
    const val CustomScrollBehaviorExample = "customScrollBehaviorExample"
    const val StickerCanvasExample = "stickerCanvasExample"
    const val ImeNestedScrollExample = "imeNestedScrollExample"
    const val IndirectPointerExample = "indirectPointerExample"
    const val CustomOverscrollExample = "customOverscrollExample"

    // ==================== BottomSheet 예제 ====================
    // BottomSheet(Scaffold), ModalBottomSheet(Modal), CustomBottomSheet(커스텀)
    const val BottomSheetExample = "bottomSheetExample"
    const val ModalBottomSheetExample = "modalBottomSheetExample"
    const val CustomBottomSheetExample = "customBottomSheetExample"

    // ==================== Navigation Drawer 예제 ====================
    // ScaffoldDraw(Scaffold 기반), ModalDraw(Modal 기반)
    const val ScaffoldDrawExample = "scaffoldDrawExample"
    const val ModalDrawExample = "modalDrawExample"

    // ==================== 애니메이션 & 효과 예제 ====================
    // Animation(다양한 애니메이션), AnimatedContent(콘텐츠 전환 심화), Lottie(Lottie/GIF), UIShimmer(로딩 효과), TextShimmer(텍스트 효과), AutoSkeletonModifier(CompositionLocal 기반 자동 스켈레톤 감지 Modifier — UIShimmer/TextShimmer의 수동 상태 분기 방식과 대비), NewShadowApi(Compose 1.9 Shadow), SharedElementTransition(공유 요소 전환 + 공유 범위 카드 — 컨테이너 vs 요소마다 · sharedElement 고정 크기 재측정으로 칩이 잘리는 원인과 scaleToBounds · 두 목록에 같은 글이 있을 때 key 이름 공간), SharedElementDebugTooling(Compose 1.11 LookaheadAnimationVisualDebugging 오버레이로 matched/multipleMatches/unmatched 시각화 + test coroutine API 안내), SpringTweenSnap(spring/tween/snap/keyframes 비교), AnimationsShowcase(공통 duration/easing 슬라이더로 5가지 패턴 동시 비교 — animateXxxAsState / AnimatedVisibility+Crossfade / AnimatedContent+updateTransition / InfiniteTransition+Drag spring), ArcPathAnimation(2D 값의 "경로 모양" 축 — ArcAnimationSpec/ArcMode로 직선 대신 호, keyframesWithSpline로 경유점 부드럽게 통과, keyframes 구간별 ArcMode, DeferredTargetAnimation pendingTarget), FabDialogMorph(FAB 표면 하나를 진행값 하나로 다이얼로그까지 — 펼치는 동안만 창 원점 Popup 오버레이, 넘김 오차·닫기 경로·접근성 보완)
    const val AnimationExample = "animationExample"
    const val AnimatedContentExample = "animatedContentExample"
    const val LottieExample = "lottieExample"
    const val UIShimmerExample = "uiShimmerExample"
    const val TextShimmerExample = "textShimmerExample"
    const val AutoSkeletonModifierExample = "autoSkeletonModifierExample"
    const val NewShadowApiExample = "newShadowApiExample"
    const val SharedElementTransitionExample = "sharedElementTransitionExample"
    const val SharedElementDebugToolingExample = "sharedElementDebugToolingExample"
    const val SpringTweenSnapExample = "springTweenSnapExample"
    const val AnimationsShowcaseExample = "animationsShowcaseExample"
    const val ArcPathAnimationExample = "arcPathAnimationExample"
    const val FabDialogMorphExample = "fabDialogMorphExample"

    // ==================== 네비게이션 예제 ====================
    // BottomNavigation(하단 탭), Navigation3(새 Navigation + 실물 카드: NavDisplay · entryProvider · rememberNavBackStack), NestedRoutesNav3(중첩 라우팅 + 실물 카드: 탭마다 rememberNavBackStack · rememberDecoratedNavEntries), Nav3ViewModelScope(Nav3 ViewModel 스코프 변화 + 복원 패턴 + 실물 카드: rememberViewModelStoreNavEntryDecorator 유무 대조), Nav3SavedStateHandle(복합 객체 NavKey 역직렬화 크래시 재현 + id+Repository 복원 + 실물 카드: @Serializable 키 · 엔트리 ViewModel 의 SavedStateHandle 이 재생성 · 프로세스 종료를 넘김), NavigationEventDispatcher(androidx.navigationevent 의 back/forward 양방향 디스패처 — DirectNavigationEventInput 으로 제스처 없이 주입 + transitionState/currentInfo·backInfo·forwardInfo 실측), Nav3SceneStrategy(실제 androidx.navigation3 — SceneStrategy/OverlayScene 으로 레이어드 바텀시트 스택 + overlaidEntries 재귀 씬 계산·onRemove 퇴장 타이밍·씬별 Lifecycle 상한 실측), Nav3DeepLinkResult(navigation3 1.2.0 Deep Link API — UriDeepLinkMatcher·withBackStack·StaticKeyDeepLinkMatcher·DeepLinkRequest(intent) 매칭과 우선순위 + Result API — ResultEventBus 의 ResultEffect/conflateAsState, 결과가 사라지는 경우)
    const val BottomNavigationExample = "bottomNavigationExample"
    const val Navigation3Example = "navigation3Example"
    const val NestedRoutesNav3Example = "nestedRoutesNav3Example"
    const val Nav3ViewModelScopeExample = "nav3ViewModelScopeExample"
    const val Nav3SavedStateHandleExample = "nav3SavedStateHandleExample"
    const val NavigationEventDispatcherExample = "navigationEventDispatcherExample"
    const val Nav3SceneStrategyExample = "nav3SceneStrategyExample"
    const val Nav3DeepLinkResultExample = "nav3DeepLinkResultExample"

    // ==================== 앱 시작 최적화 예제 ====================
    // StartupOptimization(App Startup / Baseline Profile / Koin 지연 초기화 비교)
    const val StartupOptimizationExample = "startupOptimizationExample"

    // ==================== 개발 도구 / 정책 위반 감지 예제 ====================
    // StrictMode(메인 스레드 디스크/네트워크 I/O ThreadPolicy + leaked Closeable VmPolicy 위반을 의도적으로 재현하고 penaltyListener 로 감지 — API 28+ 분기), PerfettoTracing(androidx.tracing 의 Trace.beginSection/endSection vs beginAsyncSection/endAsyncSection 비교 — 코루틴이 멀티스레드 디스패처에서 재개될 때 스레드가 바뀌어 동기 트레이스 페어링이 깨지는 함정을 실기기 스레드명 로그로 실증, setCounter 로 Flow 활성 구독자 수 트랙 + tracing 2.0 tracing-wire 로 앱이 직접 쓰는 Perfetto 파일 — traceCoroutine 구간 조각·flow 연결, 동기 beginSection 의 다른 스레드 close 예외, 토큰 전파 4가지를 파일을 다시 읽어 실측), ProfilingManager(API 35 ProfilingManager 스택 샘플링 — 시스템 Perfetto 가 앱 밖에서 기록 vs Debug.startMethodTracing* 앱 프로세스 안 추적기, 결과 파일을 앱이 다시 읽어 메인 스레드 Gson 프레임 집계 · 거절 오류 코드 · 전역 수신기 + Java 힙 덤프 — 떠난 화면이 정적 레지스트리에 남긴 리스너를 덤프에서 셈, GC 없이 찍으면 버린 객체도 셈, 시스템이 fork 한 복제 프로세스에서 덤프 vs 앱 안 Debug.dumpHprofData 는 덤프 내내 메인 스레드 멈춤 + API 36 시스템 트리거 — ANR · 콜드 스타트 reportFullyDrawn 순간 상시 트레이스를 복제한 결과를 전역 수신기로 받아 앱 안에서 읽음, 트레이스가 없으면 버려짐 · 쿨다운 · 제거 · 다음 실행 보관 실측)
    const val StrictModeExample = "strictModeExample"
    const val PerfettoTracingExample = "perfettoTracingExample"
    const val ProfilingManagerExample = "profilingManagerExample"

    // ==================== 아키텍처 패턴 예제 ====================
    // MVI(단방향 데이터 흐름), Coordinator(화면 전환 패턴), Modularization(모듈화 전략), PreviewInternals(@Preview 내부 동작 원리), StabilityAnnotations(@Stable/@Immutable 리컴포지션 최적화), PreviewOnlyAnnotation(@RequiresOptIn으로 Preview 전용 Composable 제한), KoinCompilerPlugin(Koin Compiler Plugin 1.2.4 실적용 — 빌드가 진입점마다 DI 그래프를 검사, 한정자·parametersOf 등 실행 중에만 드러나는 경계), FeatureFlag(sealed class type-safe flag 레지스트리 + StateFlow reactive 토글 + ModalBottomSheet 디버그 메뉴 + Remote Config 시뮬레이션), HowComposeWorks(Compose 내부 동작 통합 워크스루 — 컴파일러 변환/SlotTable/snapshot 읽기 추적/layout pipeline), RememberObserver(remember 객체 생명주기 콜백 — onRemembered/onForgotten/onAbandoned 로 컴포지션 진입·이탈·폐기를 추적, DisposableEffect·rememberCoroutineScope 와 비교), CompositionObserver(컴포지션 관찰 API — onScopeInvalidated 로 "왜 리컴포즈됐는가"를 인과 로그로 기록, Snapshot.observeSnapshots/registerGlobalWriteObserver 와 비교), SlotTreeInspector(컴포지션 슬롯 트리 인스펙터 — compositionData 재귀 순회 + parseSourceInformation 으로 그룹을 함수명/파일/줄번호/파라미터로 해석), RecomposerRegistry(Recomposer.runningRecomposers + RecomposerInfo.observe(CompositionRegistrationObserver) 로 컴포지션이 몇 개 살아있고 언제 생겼다 사라지는지 관찰), SealedDomainError(예외 던지기 대신 sealed interface로 도메인 에러를 함수 시그니처에 직접 반환 — exhaustive when으로 컴파일 타임에 모든 실패 케이스 처리를 강제), MoleculePresenter(Cash App Molecule — @Composable 프리젠터를 launchMolecule 로 StateFlow 로, Flow combine 프리젠터와 대조 + RecompositionMode 방출 수·핫/콜드 공유·시계 없는 ContextClock 실측), AppState(androidx.appstate alpha05 — StateStore 타입 키 · autoClearKey 대신 listener 로 비우는 조건 3가지 · transform 헤드리스 컴포지션 분기와 Flow flatMapLatest 대조 · syncToDataStore 복원/저장 함정 실측), PhaseReads(Compose 단계 읽기 · 역방향 쓰기 — Android 블로그 성능 스킬 글의 5사례(Androidify Placeholder em · 커지는 원 drawBehind · graphicsLayer 회전, Google Photos maxValue enabled, Google Health 쉬는 스켈레톤 · onGloballyPositioned)를 단계별 컴포지션 · 측정 · 그리기 횟수 · 쉬는 프레임 · 메인 CPU 로 실측)
    const val MVIExample = "mviExample"
    const val CoordinatorExample = "coordinatorExample"
    const val ModularizationExample = "modularizationExample"
    const val PreviewInternalsExample = "previewInternalsExample"
    const val StabilityAnnotationsExample = "stabilityAnnotationsExample"
    const val PreviewOnlyAnnotationExample = "previewOnlyAnnotationExample"
    const val KoinCompilerPluginExample = "koinCompilerPluginExample"
    const val FeatureFlagExample = "featureFlagExample"
    const val HowComposeWorksExample = "howComposeWorksExample"
    const val RememberObserverExample = "rememberObserverExample"
    const val CompositionObserverExample = "compositionObserverExample"
    const val SlotTreeInspectorExample = "slotTreeInspectorExample"
    const val RecomposerRegistryExample = "recomposerRegistryExample"
    const val SealedDomainErrorExample = "sealedDomainErrorExample"
    const val MoleculePresenterExample = "moleculePresenterExample"
    const val AppStateExample = "appStateExample"
    const val PhaseReadsExample = "phaseReadsExample"

    // ==================== Compose 상태 & Side Effect 예제 ====================
    // SideEffect(부수 효과 함수들), CompositionLocal(암시적 전달), StaticDynamicCompositionLocal(Static vs Dynamic), CompositionLocalTree(트리 시각화), RetainApi(retain API 실물 — 재생성 보존·RetainObserver 콜백·RetainedValuesStoreRegistry), SnapshotFlow(Flow 변환), InitTest(초기화 케이스), LocalContextStrings(LocalContext 문자열 안티패턴), RememberPatterns(rememberSaveable/rememberUpdatedState/derivedStateOf 비교), ComposeSnapshot(Snapshot 시스템 내부 동작), PerItemViewModel(LazyColumn 아이템별 독립 ViewModelStoreOwner), ComposeLifecycleOwner(lifecycle 2.10 rememberLifecycleOwner — Pager 의 화면 밖 페이지를 STARTED 로 캡해 RESUMED 작업을 멈추고, 상한·부모 상태·컴포지션 이탈에 따른 자식 owner 이벤트를 대조), DerivedStateCost(derivedStateOf 는 리컴포지션을 건너뛰어도 재계산은 한다 — 탭 하나가 부르는 해석·속성 재계산·리컴포지션·폰트 로드를 킬 스위치 3개(조건 입력 미리 읽기·기반 정책·폰트 equals)로 측정과 예상 대조 + Compose 1.13 computedStateOf 로 바꿔 보기 — 캐시가 없어 결과가 같으면 스코프마다 검사 1 + 재읽기 1, 쌓으면 기반이 곱해짐, 계산 안 쓰기 IllegalStateException), SavedStateLayer(savedstate 1.6 저장 층 — encodeToSavedState 기본값 생략 · enum 순번, saved { } 를 세 owner 에 두고 프로세스 종료 복원, asContainer() 키, SavedStateContainer 규칙 6가지)
    const val SideEffectExample = "sideEffectExample"
    const val CompositionLocalExample = "compositionLocalExample"
    const val StaticDynamicCompositionLocalExample = "staticDynamicCompositionLocalExample"
    const val CompositionLocalTreeExample = "compositionLocalTreeExample"
    const val RetainApiExample = "retainApiExample"
    const val SnapshotFlowExample = "snapshotFlowExample"
    const val InitTestExample = "initTestExample"
    const val LocalContextStringsExample = "localContextStringsExample"
    const val RememberPatternsExample = "rememberPatternsExample"
    const val ComposeSnapshotExample = "composeSnapshotExample"
    const val PerItemViewModelExample = "perItemViewModelExample"
    const val ComposeLifecycleOwnerExample = "composeLifecycleOwnerExample"
    const val DerivedStateCostExample = "derivedStateCostExample"
    const val SavedStateLayerExample = "savedStateLayerExample"

    // ==================== 코루틴 & 동시성 예제 ====================
    // Coroutine(기본 특징), CoroutinesInternals(내부 동작 원리), WithContext(withContext vs launch), CoroutineBridges(콜백→suspend 변환 패턴 + 사람의 응답을 CompletableDeferred 로 기다리기 — 대기 중 취소 시 유령 다이얼로그·identity 확인·밀려난 요청 null), RaceCondition(공유 가변 상태 보호 4전략 비교 — 비보호/Atomic/Mutex/단일스레드 confinement), SelectExpression(select{}로 여러 suspending 작업 경쟁 — onAwait 최속 미러/onTimeout 폴백/onReceiveCatching 다중 채널 멀티플렉싱), CoroutineStackTrace(suspend 경계에서 잘린 스택 트레이스와 kotlinx.coroutines 의 복구 — DEBUG 스위치 실측/반사 복사가 스킵되는 규칙/CopyableThrowable/stdlib StackTraceRecoverable — 메서드 이름 조회·라이브러리 복사 함수 직접 호출/_COROUTINE 인공 프레임), StructuredConcurrencyGuardrail(coroutines 1.11 가드레일 — launch(Job())·launch(NonCancellable)·runInterruptible(Job()) 경고 오버로드와 런타임에 끊기는 것 실측/정적 타입 빈틈 + StateFlow.onSubscription·SharedFlow.asFlow·CompletableDeferred.asDeferred 노출 대조 + 가드레일 밖 취소 경로 버그 — runCatching·catch(Exception) 이 CancellationException 을 삼켜 루프가 끝까지 도는 것/runCatchingCancellable·ensureActive 대조/예외를 잡는 함수의 EXACTLY_ONCE 계약 함정/collectLatest 와 숨은 launch 경쟁)
    const val CoroutineExample = "coroutineExample"
    const val CoroutinesInternalsExample = "coroutinesInternalsExample"
    const val WithContextExample = "withContextExample"
    const val CoroutineBridgesExample = "coroutineBridgesExample"
    const val RaceConditionExample = "raceConditionExample"
    const val SelectExpressionExample = "selectExpressionExample"
    const val CoroutineStackTraceExample = "coroutineStackTraceExample"
    const val StructuredConcurrencyGuardrailExample = "structuredConcurrencyGuardrailExample"

    // ==================== Flow 예제 ====================
    // FlatMap(flatMap vs flatMapLatest 비교), FlowOperators(buffer/conflate/debounce/sample 속도 제어 비교), FlowBatching(onEachBatch 크기/시간 기준 배치 집계), FlowPitfalls(콜드 Flow 다중 수집의 업스트림 중복 실행과 shareIn replay·재구독 설정 + catch 가 잡는 범위 — 연산자 순서·collect 람다·취소/시간 초과)
    const val FlatMapExample = "flatMapExample"
    const val FlowOperatorsExample = "flowOperatorsExample"
    const val FlowBatchingExample = "flowBatchingExample"
    const val FlowPitfallsExample = "flowPitfallsExample"

    // ==================== Kotlin 언어 기능 예제 ====================
    // Type(변수 타입 활용), InlineValueClass(성능 최적화), SealedClassInterface(타입 안전 계층), NameBasedDestructuring(이름 기반 구조 분해 — Kotlin 2.3.20), Kotlin24Features(Kotlin 2.4 컬렉션 리터럴 [ ] / 컨텍스트 파라미터 context(...)), KotlinTimeApi(kotlin.time stdlib — Clock.System.now()/Instant 벽시계 vs TimeSource.Monotonic.markNow()/elapsedNow() 단조시계, measureTimedValue의 Duration 정밀도, TestTimeSource로 실시간 대기 없이 결정론적 시간 전진), SensitiveTypes(민감 값·불법 상태를 타입으로 — 가림 value class Pan·RawPan, 검증 팩토리 sealed 결과, Gson 직렬화·역직렬화가 toString·팩토리를 건너뛰고 Pan TypeAdapter 도 data class 필드엔 안 걸리는 함정, @ExposedCopyVisibility vs @ConsistentCopyVisibility copy() 우회, 타임아웃을 결과로 — 재시도 대신 조회), KotlinCompanionBlocks(Kotlin companion 블록 · companion 확장 실험 — 블록 멤버는 클래스 static · 확장은 파일 파사드의 수신 없는 static, 결합 플래그 -Xcompanion-blocks-and-extensions 가 결과 전체를 pre-release 로 표시해 :companionlab 모듈에만 켜고 자바 진입점으로 부름), FullValueClass(Kotlin 2.5.0 full value class 실험 — 프로퍼티 여럿 · equals/hashCode/toString 만 · copy · componentN 없음 · 괄호 구조 분해가 이름으로 풀림(data class 는 위치), -Xfull-value-classes 가 같은 컴파일의 data class 까지 pre-release 로 표시해 :valueclasslab 모듈에만 켜고 자바 진입점으로 부름), PlatformType(Java 플랫폼 타입 String! — 주석 없는 Java 가 돌려준 null 을 받는 방법 6가지마다 Kotlin 2.5.0 이 넣는 검사 · 터진 곳 · 메시지, androidx.annotation/JSpecify 주석의 컴파일 오류와 거짓 @NonNull, R8 이 Intrinsics 검사를 getClass() 로 바꿔 메시지를 지우는 것)
    const val TypeExample = "typeExample"
    const val InlineValueClassExample = "inlineValueClassExample"
    const val SealedClassInterfaceExample = "sealedClassInterfaceExample"
    const val NameBasedDestructuringExample = "nameBasedDestructuringExample"
    const val Kotlin24FeaturesExample = "kotlin24FeaturesExample"
    const val KotlinTimeApiExample = "kotlinTimeApiExample"
    const val SensitiveTypesExample = "sensitiveTypesExample"
    const val KotlinCompanionBlocksExample = "kotlinCompanionBlocksExample"
    const val FullValueClassExample = "fullValueClassExample"
    const val PlatformTypeExample = "platformTypeExample"

    // ==================== 네트워크 & API 예제 ====================
    // Ktor(API 호출), SSE(실시간 통신), ApiDisconnect(연결 해제 처리), KtorAdvancedConfig(MockEngine 위에서 Auth bearer 토큰 리프레시 / HttpRequestRetry 지수 백오프 재시도 시연 + 오리진 페일오버 — 주/보조 오리진 상태 기계·GET 만 재생·502~504 만 전환·동시 실패는 실제로 쓴 오리진으로 판정·취소·쿨다운, 원문 검증 상황 10가지), GsonMissingField(Gson 이 인자 없는 생성자가 없으면 Unsafe 로 생성 — 누락 키·명시적 null·모르는 enum 이 Kotlin 기본값·non-null 을 우회, 값을 쓰는 줄에서 NPE, Boolean 꺼짐/모름·"Y"→false, disableJdkUnsafe, nullable 응답 모델 + 매퍼, Retrofit·Ktor 동일), RangeDownload(HTTP Range 이어받기·분할 다운로드 — HEAD/bytes=0-0 Resolve, 연결 N개 구간 병렬 + FileChannel 위치 쓰기, 토큰 버킷 속도 제한, .part/.state 일시정지·재개, If-Range vs 재개 전 HEAD 비교 vs 확인 없음 × 교체 시점, 200 을 206 처럼 이어 쓰기·끊긴 응답을 완료로 보는 함정)
    const val KtorExample = "ktorExample"
    const val SSEExample = "sseExample"
    const val ApiDisconnectExample = "apiDisconnectExample"
    const val KtorAdvancedConfigExample = "ktorAdvancedConfigExample"
    const val GsonMissingFieldExample = "gsonMissingFieldExample"
    const val RangeDownloadExample = "rangeDownloadExample"

    // ==================== 데이터 & 캐시 예제 ====================
    // DataCache(캐시 관리), Paging(무한 스크롤), RemoteMediator(네트워크+DB 이중 소스 오프라인 우선 페이징 — LoadType 분기·RemoteKeys·initialize() 캐시 게이트), MultiTableInsert(Room DAO 인터페이스 상속 + withTransaction 다중 테이블 insert), RoomFtsSearch(Room @Fts4 가상 테이블의 MATCH 검색 vs LIKE '%q%' 전체 스캔 성능 비교), RoomIndex(@Index 단일/복합 인덱스의 범위/등호+정렬 쿼리 성능 비교), AdvancedRepositoryPattern(Memory→Disk→Network 다중 소스 우선순위 해석 + cache population), KtorHttpCache(Ktor HttpCache 플러그인 — MockEngine 원 서버로 max-age/no-cache/no-store/ETag/Last-Modified 별 서버 도달·조건부 헤더·304 를 요청 단위로 대조, private 응답 × isShared, 3.6.0 clearAllCaches()·FileStorage(Path, FileSystem) 디스크 영속·acceptHeaderMergeStrategy), OfflineOutbox(오프라인 아웃박스 전송 — 보내기를 Room PENDING 행으로 먼저 저장하고 WorkManager 워커가 행의 clientId 그대로 재시도, MockEngine 가짜 서버의 멱등 저장·파일 영속, 응답 유실 시 같은 id vs 새 id · 일시 장애 순서 체인 vs 따로 · 영구 실패 뒤 failure()+APPEND 체인 멈춤, @Upsert 가 고유 인덱스 충돌 뒤 기본 키로 UPDATE 하는 함정), DataStore(DataStore ↔ SharedPreferences 대조 — 동시 증가 100회 잃어버린 갱신 vs updateData 직렬화, 쓰기 200회 apply·commit·updateData·묶은 updateData 비용, 손상 파일을 SP 는 빈 값으로 넘기고 DataStore 는 CorruptionException·ReplaceFileCorruptionHandler 복구, SharedPreferencesMigration 전체·일부 키와 원본 삭제, 같은 파일 두 인스턴스 IllegalStateException 과 scope 종료 뒤 해제), Room3(Room 3.0 — 드라이버별 FTS5 · trigram 검색 · withWriteTransaction · useReaderConnection · @Upsert)
    const val DataCacheExample = "dataCacheExample"
    const val PagingExample = "pagingExample"
    const val RemoteMediatorExample = "remoteMediatorExample"
    const val MultiTableInsertExample = "multiTableInsertExample"
    const val RoomFtsSearchExample = "roomFtsSearchExample"
    const val Room3Example = "room3Example"
    const val RoomIndexExample = "roomIndexExample"
    const val AdvancedRepositoryPatternExample = "advancedRepositoryPatternExample"
    const val KtorHttpCacheExample = "ktorHttpCacheExample"
    const val OfflineOutboxExample = "offlineOutboxExample"
    const val DataStoreExample = "dataStoreExample"

    // ==================== 시스템 & 설정 예제 ====================
    // PowerSaveMode(절전 모드 + 백그라운드 제한 진단 탭: 버킷·사용자 제한·최적화 예외·Doze·저전력 대기·종료/시작 기록으로 '무엇이 막는가' 판정 — 앱이 앞이면 버킷은 ACTIVE 라 이력으로, REASON_USER_REQUESTED 가 강제 중지·최근 앱 제거·업데이트에 함께 쓰이는 함정, 시작 기록 첫 항목이 이번 실행이 아닐 수 있음), TargetSDK34Permission(권한 처리), PassingIntentData(Intent 전달), LanguageSetting(시스템 언어), LocalLanguageChange(앱 내 언어 — 컨텍스트 교체 + 시스템 앱별 언어: LocaleManager·localeConfig, 재생성·configuration 합쳐짐, AppCompatDelegate 무시, 라이브러리 values-ja 로 ja,en 이 기본 values 로 떨어지는 함정, pm clear), Shortcut(앱 숏컷), QuickSettingsTile(빠른 설정 타일), DynamicAppLinks(동적 앱 링크 — 규칙 매칭 시뮬레이션 + 실제 수신 탭: 커스텀 스킴 액티비티 singleTop·standard, 콜드 onCreate vs 웜 onNewIntent, host 함정, 재생성 시 재처리, 준비 전 링크 보류, 백스택 합성, 잘못된 링크 검증), PredictiveBack(예측형 뒤로가기 제스처), HapticFeedback(햅틱 피드백), BiometricAuth(생체 인증 — biometric-compose alpha), SensorFusionCompass(TYPE_ROTATION_VECTOR 퓨전 나침반 — remapCoordinateSystem 화면 회전 보정 + 각도 랩어라운드를 견디는 저역통과 필터), LiveUpdateNotification(Android 16 Live Updates — NotificationCompat.ProgressStyle 세그먼트/포인트/트래커, 설정자 없는 progressMax, API 36 미만 단색 막대 폴백), PictureInPicture(PictureInPictureParamsCompat — 9개 필드를 버전 분기 없이 구성하고 변환 시점에 33/31/26 로 잘라내는 규칙 + 종횡비 허용 범위 실측), MultiProcess(android:process · isolatedProcess — 같은 서비스를 세 프로세스에 띄워 Messenger 로 싱글턴 분리·바인더 트랜잭션 한계·크래시 격리와 재연결·격리 UID 의 권한 박탈 실측, Application.onCreate 프로세스 가드), MetricStyleNotification(core 1.19 NotificationCompat.MetricStyle — 지표 6종·semantic style·critical 인덱스, API 37 미만은 렌더 폴백이 없어 content text·크로노미터로 대신, extras·Builder 왕복 실측), DisplayRefreshRate(Display.supportedModes + preferredDisplayModeId 창 단위 주사율 요청·DisplayListener 실전환 확인, withFrameNanos 프레임 간격 FPS·늦은 프레임·p95/p99·최악, Compose preferredFrameRate 는 API 35+ 에서만 View.requestedFrameRate 로 전달, 지속 성능 모드, FrameMetrics 단계별 프레임 시간 — 같은 13ms 부하를 컴포지션·withFrameNanos·layout·drawBehind 에 두면 애니메이션/그리기 기록 단계로 갈리고 Compose 측정·배치는 그리기로 잡힘), WebViewBridge(WebView JS ↔ 네이티브 브리지 — addJavascriptInterface 는 JavaBridge 스레드·동기·타입 변환, evaluateJavascript 결과는 JSON 텍스트·Promise 안 기다림, WebMessagePort 대상 오리진, requestId 짝짓기와 상태·웹 수신 분리, 손 이스케이프 \r 함정, 모든 프레임·오리진 주입), ClipboardProcessText(클립보드 접근 제한과 텍스트 처리 메뉴 — 포커스 없는 읽기 null·변경 리스너 누락, 다른 앱 클립 읽기 알림, EXTRA_IS_SENSITIVE, PROCESS_TEXT 액티비티와 Compose 메뉴의 startActivity·READONLY 반전 함정, <queries> 패키지 가시성), ContactEditorPicker(연락처 쓰기·읽기 이전 — WRITE_CONTACTS 직접 쓰기(applyBatch back-reference) vs 편집기 인텐트 ACTION_INSERT·EDIT·INSERT_OR_EDIT 결과 코드·finishActivityOnSaveCompleted·Insert.DATA 표준 밖 MIME·사진 행, API 37 Contact Picker 세션 URI·selection 예외·프로세스 종료 뒤 접근 vs 레거시 ACTION_PICK, WRITE_CONTACTS maxSdkVersion), ProcessExitAnalysis(프로세스 종료 사후 분석 — ANR·크래시·System.exit·killProcess 실험 기록을 다음 실행에서 ApplicationExitInfo 와 pid 로 대조, ANR 트레이스 main 스택·setProcessStateSummary 128바이트·앱 기본 처리기 기록 대조), WebContent(androidx.web alpha01 — 웹 세션을 액티비티 재생성 너머로: 기기 WebView 가 광고하는 기능 이름 판정(alpha02 는 V2 를 물어 WebView 158 에서 미지원) · recreate() 에서 일반 WebView 와 페이지 · JS · 폼 · 스크롤 대조 · factory/onRelease 순서와 금지된 attach 세 가지)
    const val PowerSaveModeExample = "powerSaveModeExample"
    const val QuickSettingsTileExample = "quickSettingsTileExample"
    const val TargetSDK34PermissionExample = "targetSDK34PermissionExample"
    const val PassingIntentDataExample = "passingIntentDataExample"
    const val LanguageSettingExample = "languageSettingExample"
    const val LocalLanguageChangeExample = "localLanguageChangeExample"
    const val ShortcutExample = "shortcutExample"
    const val DynamicAppLinksExample = "dynamicAppLinksExample"
    const val PredictiveBackExample = "predictiveBackExample"
    const val HapticFeedbackExample = "hapticFeedbackExample"
    const val BiometricAuthExample = "biometricAuthExample"
    const val SensorFusionCompassExample = "sensorFusionCompassExample"
    const val LiveUpdateNotificationExample = "liveUpdateNotificationExample"
    const val PictureInPictureExample = "pictureInPictureExample"
    const val MultiProcessExample = "multiProcessExample"
    const val MetricStyleNotificationExample = "metricStyleNotificationExample"
    const val DisplayRefreshRateExample = "displayRefreshRateExample"
    const val WebViewBridgeExample = "webViewBridgeExample"
    const val ClipboardProcessTextExample = "clipboardProcessTextExample"
    const val ContactEditorPickerExample = "contactEditorPickerExample"
    const val ProcessExitAnalysisExample = "processExitAnalysisExample"
    const val WebContentExample = "webContentExample"

    // ==================== 보안 예제 ====================
    // AppSecurity(Certificate Pinning + 인증서 차단 목록 검사 시점 — 같은 비밀 요청을 Interceptor·네트워크 Interceptor·HostnameVerifier 에서 검사해 EventListener 로 차단 전 전송 대조 + AndroidKeyStore AES-GCM 암호화 저장 + Play Integrity Mock 응답 디코딩), HardwareKeystore(TEE/StrongBox 하드웨어 키 보관 검증 — API 23+ isInsideSecureHardware / API 31+ SECURITY_LEVEL), ScreenshotDetection(Android 14 registerScreenCaptureCallback vs 레거시 MediaStore ContentObserver 비교), IpcExportedComponent(PackageManager 런타임 매니페스트 진단 + PendingIntent FLAG_MUTABLE/FLAG_IMMUTABLE payload 변조 비교 + signature 권한 강제 패턴), RequestSigning(HMAC-SHA256 요청 서명 — OkHttp 인터셉터로 서명하고 같은 체인의 검증 인터셉터가 응답을 만들어 정상/바디 변조/타임스탬프 만료/nonce 재전송 4분기를 네트워크 없이 대조 + 상수 시간 비교가 읽는 바이트 수 계측), SecurityState(androidx.security:security-state — 기기 SPL·커널·모듈 버전 로컬 조회, OSV 취약점 보고서를 받아 게시 SPL·아직 없는 수정(CVE)·isDeviceFullyUpdated·areCvesPatched, 업데이트 제공자 IPC 조회), ClientHello(TLS 첫 메시지의 키 교환 목록 — 클라이언트별 양자 내성 방식 X25519MLKEM768 유무 · 조각 수신)
    const val AppSecurityExample = "appSecurityExample"
    const val ClientHelloExample = "clientHelloExample"
    const val HardwareKeystoreExample = "hardwareKeystoreExample"
    const val ScreenshotDetectionExample = "screenshotDetectionExample"
    const val IpcExportedComponentExample = "ipcExportedComponentExample"
    const val RequestSigningExample = "requestSigningExample"
    const val SecurityStateExample = "securityStateExample"

    // ==================== AI / 온디바이스 ML 예제 ====================
    // GeminiNano(ML Kit GenAI 온디바이스 추론 + Feature 가용성 + Cloud fallback), A2uiRendering(A2UI 컴포넌트 트리 렌더링 — 에이전트가 보낸 UI JSON(v0.9)을 androidx.a2ui 로 Material 3 Compose 에 그리기, 대본 에이전트의 이벤트 왕복 · 틀린 메시지 거절), AppFunctions(앱 기능을 에이전트용 함수로 — @AppFunctionServiceEntryPoint · @AppFunctionDeclaration 을 KSP 가 서비스 · 스키마 XML 로, 자기 패키지는 권한 없이 검색 · 실행, 생략한 매개변수는 기본값 대신 0 · 실행 중 켜고 끄기)
    const val GeminiNanoExample = "geminiNanoExample"
    const val A2uiRenderingExample = "a2uiRenderingExample"
    const val AppFunctionsExample = "appFunctionsExample"

    // ==================== 백그라운드 작업 예제 ====================
    // WorkManager(백그라운드 작업 + 주기 작업 재등록 탭: KEEP·UPDATE·CANCEL_AND_REENQUEUE 를 고유 이름 셋에서 동시에 — 기존 사용자에게 새 주기가 가는지, generation·주기 기준 시각 유지 vs 재설정, 재등록 즉시 재실행, 실행 중 재등록 시 중단 여부 + 주기 작업 실행 시각 탭: 실행 끝 + 주기 드리프트 vs 워커가 setNextScheduleTimeOverride 로 지정한 슬롯, 최소 15분·한 번만·clear, 재시도 커스텀 백오프, flex 첫 실행, CANCEL_AND_REENQUEUE 와 함께면 예외), AudioRecorder(음성 녹음/재생), BackgroundLocation(Foreground Service 로 앱 이탈 후에도 위치 지속 추적 — 권한 3단계 플로우 + foregroundServiceType + WorkManager 스냅샷 대조), WorkerExceptionHandler(work-runtime 2.11 신규 setWorkerExecutionExceptionHandler/setWorkerInitializationExceptionHandler — 실행 중 throw vs Result.failure() vs 생성자 throw vs 생성자 시그니처 불일치 4종을 넣어 어떤 실패가 핸들러를 깨우는지와 전달되는 Throwable 형태(InvocationTargetException 래핑 vs NoSuchMethodException 그대로)를 대조, 등록은 Application 의 Configuration.Provider + 매니페스트 기본 초기화 제거), WorkEventListener(work 2.12 신규 setExecutionEventListener/setScheduleEventListener — 작업 수명주기를 한 줄기 suspend 스트림으로 관찰. 체인 prerequisite 실패·취소·제약 대기를 타임라인으로 대조하고, 같은 실패를 2.11 의 Consumer 예외 핸들러와 나란히 받아 호출 모델 차이를 비교)
    const val WorkManagerExample = "workManagerExample"
    const val AudioRecorderExample = "audioRecorderExample"
    const val BackgroundLocationExample = "backgroundLocationExample"
    const val WorkerExceptionHandlerExample = "workerExceptionHandlerExample"
    const val WorkEventListenerExample = "workEventListenerExample"

    // ==================== 비디오 재생 예제 ====================
    // Media3VideoPlayer(Media3 ExoPlayer + PlayerView 통합 재생 — AndroidView 로 PlayerView 임베딩, Player.Listener 로 재생 상태/진행률 실시간 추적, 화면 이탈 시 release + 백그라운드 전환 시 자동 일시정지)
    const val Media3VideoPlayerExample = "media3VideoPlayerExample"

    // ==================== 파일 & 문서 예제 ====================
    // SafFile(SAF 파일 선택)
    const val SafFileExample = "safFileExample"

    // ==================== 위젯 예제 ====================
    // GlanceWidget(Glance 위젯)
    const val GlanceWidgetExample = "glanceWidgetExample"

    // ==================== 테스트 예제 ====================
    // Test(UI 테스트 TDD + ui-test 1.13 TestFailurePolicy — 일부러 틀린 단언으로 실패 순간 스크린샷 · UI 트리 자동 저장 실측: 기본값 0개 · 스위트 인자 · Enabled 2개(FileTestStorage 미디어 폴더 · 기기 화면 전체 스크린샷) · Disabled 가 인자를 이김 · 핸들러 예외는 suppressed), RecompositionTest(과도한 Recomposition 감지), Rebound(역할 기반 리컴포지션 예산 모니터링), TurbineFlowTest(StateFlow/SharedFlow 테스트 패턴 비교), ScreenshotTesting(Paparazzi/Roborazzi 스크린샷 테스트), ComposeTesting(Compose UI 테스트 패턴), PreviewDrivenScreenshot(@Preview를 source of truth로 삼아 locale/fontScale/theme 매트릭스 파생 + 라이브 렌더링), DeterministicImageTest(비동기 이미지가 골든 이미지를 깨뜨리는 지점을 회차별 출처/소요시간으로 실측 + LocalAsyncImagePreviewHandler로 픽셀 고정 — inspection 모드 게이팅과 팩토리가 State.Success가 아닌 State.Loading을 반환하는 함정 포함), WorkManagerTest(work-testing TestDriver/격리 실행 빌더로 제약·지연을 기다리지 않고 통과시키는 테스트 하네스), PowerAssert(Power-Assert 컴파일러 플러그인 — plain vs @PowerAssert 실패 메시지, CallExplanation 구조, 평가 횟수·지연 생성·리플렉션 null 실측, 안드로이드 compilationFilter)
    const val TestExample = "testExample"
    const val RecompositionTestExample = "recompositionTestExample"
    const val ReboundExample = "reboundExample"
    const val TurbineFlowTestExample = "turbineFlowTestExample"
    const val ScreenshotTestingExample = "screenshotTestingExample"
    const val ComposeTestingExample = "composeTestingExample"
    const val PreviewDrivenScreenshotExample = "previewDrivenScreenshotExample"
    const val DeterministicImageTestExample = "deterministicImageTestExample"
    const val WorkManagerTestExample = "workManagerTestExample"
    const val PowerAssertExample = "powerAssertExample"

    // ==================== 유틸리티 & 라이브러리 예제 ====================
    // CursorIDE(AI IDE 활용), SnapNotify(Snackbar 간소화), AutoCloseable(자동 리소스 정리)
    const val CursorIDEExample = "cursorIDEExample"
    const val SnapNotifyExample = "snapNotifyExample"
    const val AutoCloseableExample = "autoCloseableExample"

    // ==================== 접근성 예제 ====================
    // AccessibleFocusIndicator(키보드/D-pad 포커스 시각화 — 기본/Outline/Scale/Pulse 4가지 + Indication API 커스텀)
    const val AccessibleFocusIndicatorExample = "accessibleFocusIndicatorExample"

    // ==================== Compose 1.7 새 기능 예제 ====================
    // Compose17Features(새 기능 모음), TextOverflow(Start/Middle Ellipsis), GraphicsLayer(BlendMode/ColorFilter), LookaheadScope(자동 애니메이션), FocusRestorer(포커스 복원), PathGraphics(reverse/contains)
    const val Compose17FeaturesExample = "compose17FeaturesExample"
    const val TextOverflowExample = "textOverflowExample"
    const val GraphicsLayerExample = "graphicsLayerExample"
    const val LookaheadScopeExample = "lookaheadScopeExample"
    const val FocusRestorerExample = "focusRestorerExample"
    const val PathGraphicsExample = "pathGraphicsExample"

    // ==================== SubCategory (하위 카테고리) ====================
    // FlingBehavior(스크롤 예제 그룹), BottomSheet(바텀시트 그룹), NavigationDraw(드로어 그룹), Shimmer(시머 그룹)
    const val FlingBehavior = "flingBehaviorExampleList"
    const val BottomSheet = "bottomSheetExampleList"
    const val NavigationDraw = "navigationDrawExampleList"
    const val Shimmer = "shimmerExampleList"
}
