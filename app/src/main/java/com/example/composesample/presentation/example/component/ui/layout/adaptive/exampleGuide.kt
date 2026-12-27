package com.example.composesample.presentation.example.component.ui.layout.adaptive

/**
 * Adaptive Layout (WindowSizeClass) 예제 참고 자료
 *
 * - 공식 문서: https://developer.android.com/develop/ui/compose/layouts/adaptive
 * - WindowSizeClass API (androidx.window): https://developer.android.com/reference/kotlin/androidx/window/core/layout/WindowSizeClass
 * - WindowSizeClass API (Material3, 이 예제가 사용하는 API): https://developer.android.com/reference/kotlin/androidx/compose/material3/windowsizeclass/WindowSizeClass
 *
 * 핵심 개념:
 * - WindowSizeClass: 화면 너비/높이를 Compact/Medium/Expanded 3단계로 분류
 *   - Compact: 600dp 미만 (일반 폰 세로 모드)
 *   - Medium: 600~840dp (폴더블 반 접힘, 태블릿 세로)
 *   - Expanded: 840dp 이상 (태블릿 가로, 데스크탑)
 * - calculateWindowSizeClass(): Activity 컨텍스트에서 현재 WindowSizeClass 계산
 *
 * 패턴:
 * - Compact → 단일 컬럼 (ListDetail 순차 표시)
 * - Medium → 2컬럼 그리드
 * - Expanded → 사이드바 + 메인 영역 (ListDetail 동시 표시)
 *
 * 의존성:
 * implementation(libs.material3WindowSizeClass)
 */

/**
 * Compose MediaQuery API 예제 참고 자료
 *
 * - Compose 2026년 4월 릴리스 소개: https://android-developers.googleblog.com/2026/04/jetpack-compose-april-2026-updates.html
 * - Adaptive UI 공식 가이드: https://developer.android.com/develop/ui/compose/layouts/adaptive
 * - 폴더블 자세(FoldingFeature) 참고: https://developer.android.com/reference/kotlin/androidx/window/layout/FoldingFeature
 *
 * 핵심 개념:
 * - UiMediaScope: 환경 질의의 대상이 되는 인터페이스. 8개 속성으로 구성된다.
 *   - windowWidth / windowHeight : Dp
 *   - windowPosture : androidx.window 힌지 상태 기반. 1.12 는 Posture 열거(Flat / Tabletop / Book), 1.13 부터는
 *     WindowPosture(folds: List<WindowFold>) — isFlat(반 접힌 힌지 없음) · isTabletop(가로 힌지 반 접힘) 헬퍼, Book 은
 *     세로 힌지 HalfOpened 를 folds 에서 직접 본다(2026-11-20 Compose 1.13 상향 — DEP-CURRENCY-35)
 *   - pointerPrecision : Fine(마우스·스타일러스) / Coarse(터치) / Blunt(리모컨) / None
 *   - keyboardKind : Physical / Virtual / None
 *   - viewingDistance : Near(폰·태블릿) / Medium(자동차) / Far(TV)
 *   - hasCamera / hasMicrophone : Boolean
 * - mediaQuery { }        : 질의를 즉시 평가해 Boolean 반환. 람다가 읽은 값이 바뀌면 호출한 쪽이 리컴포지션
 * - computedMediaQuery { } : computedStateOf 로 감싼 State<Boolean> 반환. 결과가 뒤집힐 때만 리컴포지션
 *   (Compose 1.14.0-alpha02 에서 derivedMediaQuery { } — derivedStateOf, 값 캐시 — 가 ReplaceWith("computedMediaQuery(query)") 로
 *   deprecated. computedStateOf(runtime, @StateFactoryMarker · 실험 표시 없음)는 캐시하지 않고 읽을 때마다 다시 계산하지만
 *   결과가 정책상 같으면 읽은 쪽을 무효화하지 않는다 — 4번 카드는 DEPRECATION-114-01(2026-12-24)에서 옮김)
 * - 두 함수 모두 LocalUiMediaScope 를 consume 하므로, 이 CompositionLocal 이 제공돼야만 동작한다.
 *
 * 활성화(이 API 를 쓸 때 가장 먼저 막히는 지점):
 * - LocalUiMediaScope 는 기본값이 없다. 값을 읽으면 "CompositionLocal LocalUiMediaScope not present"
 *   IllegalStateException 이 발생한다.
 * - 플랫폼(ComposeViewContext.ProvideCompositionLocals)이 이 값을 제공하는 것은
 *   ComposeUiFlags.isMediaQueryIntegrationEnabled 가 true 일 때뿐이며, 이 플래그의 기본값은 false 다.
 * - 플랫폼 구현을 만드는 obtainUiMediaScope() 는 Kotlin internal 이라 앱 모듈에서 호출할 수 없다.
 *   즉 "직접 만들어 provide 한다"는 우회로가 없고, 플래그를 켜는 것이 유일한 경로다.
 * - 플래그는 컴포지션 루트가 만들어질 때 한 번 읽히므로 반드시 setContent 이전에 설정해야 한다.
 *   이 프로젝트는 BlogExampleActivity.onCreate 에서 켠다.
 * - 컴파일은 언제나 통과하므로 빌드 성공만으로는 이 문제가 드러나지 않는다.
 *
 * 테스트/프리뷰:
 * - UiMediaScope 는 인터페이스라 직접 구현해 CompositionLocalProvider 로 갈아끼울 수 있다.
 *   예제의 mediaQuery/computedMediaQuery 비교 카드가 이 방식으로 창 폭을 시뮬레이션한다.
 * - 제공 지점 함정(2026-12-24 에뮬 실측으로 발견): CompositionLocalProvider 를 부른 스코프가 무효화돼 다시 돌면
 *   runtime 의 startProvider 가 providers 맵을 새로 만들고 providersInvalid 를 켜(skipping 이 false 라서) 그 안의 자식은
 *   인자가 같아도 건너뛰지 못한다. 비교 카드는 처음에 Provider 를 슬라이더 값 · 카운터 글자를 읽는 카드 본문에 두어
 *   기준선 한쪽에서 mediaQuery 30 / computedMediaQuery 30(derivedMediaQuery 판 32 / 32)으로 차이가 안 보였다 →
 *   제공 지점을 인자가 모두 같은 SimulatedQueryProbes 로 떼어 해결. 질의 차이를 보이려면 Provider 위 스코프를 조용히 둘 것.
 * - 이때 windowWidth 는 값이 아니라 getter 로 둬야 질의 시점에 스냅샷 상태를 읽는다.
 *
 * AdaptiveLayout(WindowSizeClass) 예제와의 차이:
 * - WindowSizeClass 는 material3 API 로 Activity 가 필요하고 폭·높이를 3단계로 분류하는 것이 전부다.
 * - MediaQuery 는 ui 레이어 API 로 크기 외 환경(자세·입력 방식·시청 거리)까지 하나의 스코프로 질의한다.
 *
 * 실험 API:
 * - @OptIn(ExperimentalMediaQueryApi::class) 필요 (어노테이션은 ui-util 에 있음)
 * - 플래그 접근에는 @OptIn(ExperimentalComposeUiApi::class) 필요
 *
 * ## AdaptivePaneScaffoldExampleUI (Material3 Adaptive 1.3.0 — ListDetail/SupportingPaneScaffold)
 * - 출처(Android Developers Blog, 2026-09-22): https://android-developers.googleblog.com/2026/09/adaptive-development-scale-app-googlebook.html
 * - 목록-상세 레이아웃: https://developer.android.com/develop/ui/compose/layouts/adaptive/list-detail
 * - 보조 페인 레이아웃: https://developer.android.com/develop/ui/compose/layouts/adaptive/build-a-supporting-pane-layout
 * - 릴리스 노트: https://developer.android.com/jetpack/androidx/releases/compose-material3-adaptive
 * 핵심 개념:
 * - calculatePaneScaffoldDirective(currentWindowAdaptiveInfoV2()) 가 창 폭 클래스로 최대 분할 수를 정한다(Compact 1 · Medium/Expanded 2 · Large/XLarge 3)
 *   V1 currentWindowAdaptiveInfo() 는 1.3.0 에서 deprecated — navigator 기본값도 V2
 * - PaneScaffoldDirective.copy(maxHorizontalPartitions) 로 분할 수를 강제하면 한 기기에서 반대 배치를 재현한다
 * - rememberListDetailPaneScaffoldNavigator<T>(scaffoldDirective) + NavigableListDetailPaneScaffold(defaultBackBehavior) — 뒤로가기 처리(예측 뒤로가기 포함)
 * - BackNavigationBehavior: PopUntilScaffoldValueChange(기본, 보이는 구성이 바뀔 때까지) · PopUntilCurrentDestinationChange · PopUntilContentChange · PopLatest
 *   → 두 페인이 모두 보이는 창에서는 기본 동작으로 돌아갈 곳이 없어 canNavigateBack=false, 시스템 뒤로가기가 화면을 닫는다
 * - AnimatedPane 으로 페인 전환을 애니메이션, scaffoldValue[role] 이 Expanded/Hidden(/Levitated)
 * - 대부분 @ExperimentalMaterial3AdaptiveApi. BackNavigationBehavior(생성자 private value class)를 반환하는 함수는 HotSwan 2.1.0 의 debug 컴파일을 깨서 표로 꺼냈다
 *   (2.4.0 노트의 수정 — 2.4.1 에서 같은 반환 함수 프로브가 debug 컴파일 통과, 2026-12-10. 표는 그대로 둔다)
 * - 같은 폴더 AdaptiveLayoutExampleUI 는 WindowSizeClass 로 손수 나누는 방식(대조군)
 */
