package com.example.composesample.presentation.example.component.ui.button

/**
 * Button 예제 참고 자료
 *
 * ## ButtonGroupExampleUI (Material 3 Expressive ButtonGroup)
 * - 출처: https://joebirch.co/android/exploring-jetpack-compose-buttongroup/
 * - material3 1.5.0 소스: https://dl.google.com/android/maven2/androidx/compose/material3/material3-android/1.5.0/material3-android-1.5.0-sources.jar
 *   (commonMain/androidx/compose/material3/ButtonGroup.kt — ButtonGroupMeasurePolicy · ButtonGroupMenuState · EnlargeOnPressNode)
 * - 지금 쓰는 버전: material3-android 1.6.0-alpha03 sources(같은 경로 — #200 에서 alpha02, DEP-CURRENCY-61 에서 alpha03 으로 올림)
 *
 * ### 핵심 개념
 * - ButtonGroup: 버튼 수평 배치 + 자동 확장(expandedRatio) + 오버플로우 메뉴 기본 지원
 *   (예제를 쓸 때는 `@ExperimentalMaterial3ExpressiveApi` 였고, material3 1.5.0 바이트코드에는 실험 표시가 없다 — 2026-12-04 javap 확인)
 * - ButtonGroupScope: clickableItem()(단순 클릭) / toggleableItem()(Single·Multi 선택) / customItem()(커스텀)
 * - Connected 스타일: connectedLeadingButtonShapes()/Middle/Trailing로 세그먼트 컨트롤 구현 (deprecated된 SegmentedButton 대체)
 * - 아래쪽 6장은 실험 API 였던 때 Simulated*Button 계열로 동작을 그려 본 시뮬레이션이다. 위쪽 3장은 실물(#197 1.5.0 → #200 1.6.0-alpha02 → DEP-CURRENCY-61 alpha03)
 *
 * ### 1.5.0 실물에서 확인한 것 (#197, 2026-12-09 — Pixel 8 API 36 에뮬 debug)
 * - 넘침: 칸 폭(가중치 없는 칸은 maxIntrinsicWidth) 합 + 간격이 그룹 최대 폭 안이면 전부, 아니면 표시기 폭(48dp — 40dp 버튼 +
 *   최소 터치 크기)을 먼저 빼고 앞에서부터 들어가는 데까지. 들어가지 않는 칸에서 멈추므로 뒤의 작은 칸도 메뉴로 간다
 *   (220dp: '즐겨찾기' 99dp 에서 멈춤 → '알림' 74dp 는 남은 86dp 에 들어가는데도 메뉴). 거울 식 = ButtonGroupLab.overflow
 * - 넘침 메뉴의 toggleableItem: DropdownMenuItem(라벨 · 아이콘만) — 켜짐/꺼짐이 화면 · 접근성 트리 모두 같다(checkable false).
 *   1.6.0-alpha02 · alpha03 도 같다. 상태를 보이려면 customItem 의 menuContent 로 직접 그리고 dismiss() 도 직접 부른다
 * - 고정 폭 크래시: 표시기를 `constraints.copy(maxWidth = 남은 폭 + 표시기 폭)` 로 재며 minWidth 를 그대로 둔다 → 그룹에
 *   fillMaxWidth() · width() 를 주고 넘치면 IllegalArgumentException("maxWidth(299) must be >= than minWidth(525)", 200dp 그룹 ·
 *   칸 다섯 실측, 거울 식 예측 299px 과 같음). 칸이 다 들어가면 정상. 바깥 Box 로 최대 폭만 주면 피한다.
 *   1.6.0-alpha01 에서 minWidth = 0 으로 고침 — 이 앱은 1.6.0-alpha03 이라 카드 1 의 C 그룹이 그대로 그려진다(아래 절)
 * - expandedRatio: 측정 규칙을 `remember(horizontalArrangement, overflowState)` 로 만든다 — expandedRatio · verticalAlignment 는
 *   키에 없어 그룹이 만들어질 때 값이 굳는다(1.00 을 골라도 0.15 그대로 실측). 실행 중 바꾸려면 key(비율). 1.6.0-alpha02 · alpha03 도 같다
 * - 누름 확장: 가운데 칸은 양쪽 이웃에서 각각 min(비율 × 폭 / 2, 이웃 한계), 첫 · 마지막 칸은 한쪽에서 min(비율 × 폭, 이웃 한계).
 *   이웃 한계(compressionLimit) 기본 = ButtonDefaults.ContentPadding 끝 여백 24dp 라 문서의 '1f = 200%' 는 한계를 넉넉히 줄 때만
 *   (80dp 가운데: 1.00 → 128dp(+60%), 한계 200dp → 160dp). 거울 식 = ButtonGroupLab.pressedWidths, 실측 8조건 모두 같음
 * - 넓어진 칸 측정: 버튼 안쪽은 minimumInteractiveComponentSize 라 그룹이 48dp 아래로 줄여도 48dp 를 보고한다 → onSizeChanged 는 맨 바깥
 * - 메뉴 상태: 1.5.0 은 안에서 `remember { ButtonGroupMenuState() }`(넘침 칸 수만 rememberSaveable) → 재생성(recreate · 다크 모드)
 *   뒤 메뉴가 닫힌다. 우회 = overflowIndicator 로 받은 상태를 snapshotFlow 로 따라 적는 rememberSaveable 깃발 + 다시 시작될 때 show().
 *   1.6.0-alpha02 부터 rememberSaveable(ButtonGroupMenuState.Saver) — 이 앱이 그 버전으로 올라가 기본으로 다시 열린다(아래 절)
 * - BlogExampleActivity 는 회전을 configChanges 로 직접 처리 — 재생성 실측은 recreate() · 다크 모드(uiMode)로
 *
 * ### 1.6.0-alpha02 로 올림 (#200, 2026-12-24 — 사용자 지시 '알파 라이브러리도 문제가 없다면 적용')
 * - 1단계(2026-12-16, `9c513f65`)에서는 정식이 없어 잠시 올려 재기만 했고, 이번에 실제로 올렸다. 같은 날 같은 조작을
 *   올리기 전(1.5.0) · 뒤(1.6.0-alpha02)로 Pixel 8 API 36 에뮬 debug 에서 쟀다
 * - 올리는 조건(aar-metadata): material3-android 와 foundation · ui · animation 1.14.0-alpha 가 모두 minCompileSdk 37 ·
 *   **minCompileMinorSdk 2** · minAGP 9.4.0 (runtime 만 34, alpha03 도 같음) → compileSdkMinor 1 → 2(android-37.2 플랫폼은 AGP 가
 *   자동 설치)와 material3 · window-size-class = "1.6.0-alpha02". BOM 2026.12.00 은 그대로 두고 더 높은 전이 요구가 이긴다
 * - **최신 alpha03(12-16)은 쓰지 않았다**: 올려 보니 함께 오는 Compose 1.14.0-alpha03 이 Foundation Style API(styleable · Style —
 *   1.14.0-alpha01 부터 deprecated, styleResolver 기반으로 대체)와 LookaheadAnimationVisualDebugging(LocalLookaheadAnimationVisualDebugConfig
 *   로 재설계)을 지워 FoundationStyleApiExampleUI · SharedElementDebugToolingExampleUI 가 컴파일되지 않았다. ButtonGroup 쪽 차이는
 *   EnlargeOnPressElement.equals 가 Node 타입과 비교하던 것을 고친 한 줄(다시 구성될 때마다 돌던 update · 자동 무효화가 줄 뿐, 폭 계산 같음)
 * - release 런타임 해석 좌표 45개: Compose animation · foundation · runtime · ui 31개 1.13.1 → 1.14.0-alpha02, material3 · ripple ·
 *   window-size-class 6개 → 1.6.0-alpha02, savedstate 5개 1.5.0 → 1.6.0-alpha07, collection 3개 1.6.0 → 1.7.0
 *   (1단계의 core 1.20.0-alpha01 은 이미 1.20.0 이라 빠짐). M2 material · material-ripple 은 BOM 대로 1.13.1 에 남는다
 * - 링크 확인(클래스 파일 상수 풀 대조): release 런타임에서 다른 아티팩트가 부르는 compose · savedstate · collection 클래스와 멤버
 *   약 29만 곳이 새 집합에 모두 있다(1.13.1 대조군도 0). debug 의 37곳은 ui-tooling → 미리보기 전용 animation-tooling 으로 전후 같음
 * - 컴파일 경고 2 → 58(새 56): 값 기반 TextField · OutlinedTextField 29(18파일) · Foundation Style API 26(FoundationStyleApiExampleUI) ·
 *   derivedMediaQuery → computedMediaQuery 1. 플랫폼 37.2 의 Settings.System.TEXT_SHOW_PASSWORD 2 는 foundation 도 같은 값을
 *   @Suppress 로 읽고 있어 같은 억제(Material3ExpressiveExampleUI)
 * - 전 화면 렌더(232화면, 시계를 멈추고 1.5초): 전후 모두 232/232. 크기가 다른 두 화면(flexBox · languageSetting)은 같은 빌드를
 *   다시 돌리면 값이 뒤바뀌는 흔들림이었고(1406 ↔ 1485 · 2158 ↔ 2300), 실제 화면의 글자 노드는 전후 같다
 * - 메뉴 상태(카드 3): 1.5.0 은 메뉴를 연 채 recreate · 다크 모드 켜기 뒤 팝업 창 0(닫힘), 우회만 다섯 칸으로 다시 열림.
 *   1.6.0-alpha02 는 기본도 두 경로 모두 팝업 1 · 같은 다섯 칸(붙여넣기 ~ 인쇄) — Saver 효과. 우회를 같이 켜도 팝업 1:
 *   복원된 isShowing 이 이미 true 라 우회의 `!state.isShowing` 조건이 거짓이 되어 show() 를 부르지 않는다
 * - 고정 폭(카드 1 C 그룹 — 1단계의 임시 프로브를 화면으로 옮김): width(…) 를 그룹 자신에 줘도 크래시 없음. 140 · 200 · 240dp ·
 *   카드 끝(347dp)에서 보이는 칸 1 · 1 · 2 · 3, 표시기가 받은 최대 폭 142 · 298 · 112 · 168px 인데 표시기는 늘 126px(48dp).
 *   같은 값을 1.5.0 규칙(ButtonGroupLab.indicatorThrows V1_5_0)에 대면 넷 다 예외. 측정은 표시기 Modifier.layout 의 배치 블록에서 —
 *   측정 블록에서 상태를 쓰면 ButtonGroup 의 maxIntrinsicWidth 질의(무한 폭 제약)와 실제 측정이 번갈아 써져 매 프레임 다시 구성된다
 *   (전 화면 렌더 점검이 끝나지 않아 발견 — CPU 88% · 13MB GC 반복)
 * - 넘칠 때의 내용 폭: 보이는 칸마다 '칸 폭 + 간격(12dp)' 을 빼서 마지막 칸 뒤 간격 때문에 남은 폭이 음수가 될 수 있다 — 240dp(630px)
 *   에서 −14px → 그룹이 잰 내용 644px(바깥이 잘라 가운데에 둠), 표시기는 받은 112px 보다 큰 126px. 1.5.0 과 같은 계산(A · B 도)
 * - 남은 두 결함은 1.6.0-alpha02 에서도 같다: 메뉴로 간 toggleableItem 줄은 켜짐 · 꺼짐 노드가 같음(checkable false · 설명 없음,
 *   customItem 줄만 ✓), expandedRatio 는 키에 없어 7조건(0.15 → 92dp · 키 없이 1.00 → 92dp · key 1.00 → 128dp · 한계 200dp → 160dp ·
 *   0.50 → 120dp · 키 없이 0.00 → 120dp · key 0.00 → 80dp)이 1.5.0 과 같다
 *
 * ### 1.6.0-alpha03 으로 올림 (DEP-CURRENCY-61, 2026-12-24 — 사용자 지시 '개선 리스트 전체 적용')
 * - 위 '최신 alpha03 은 쓰지 않았다'의 두 예제를 새 API 로 옮기고 올렸다(FoundationStyleApiExampleUI → stylePropertyOf + StyleResolver,
 *   SharedElementDebugToolingExampleUI → LocalLookaheadAnimationVisualDebugConfig). app/lint.xml 의 material3 무시 줄도 지웠다
 * - aar-metadata 는 alpha02 와 같다(minCompileSdk 37 · minCompileMinorSdk 2 · minAGP 9.4.0, runtime 34). 해석 좌표 차이는 Compose ·
 *   material3 묶음 1.14.0-alpha02 → alpha03 · 1.6.0-alpha02 → alpha03 과 savedstate 5개 1.6.0-alpha07 → 1.6.0-rc01 뿐
 * - ButtonGroup.kt 차이는 EnlargeOnPressElement.equals 한 줄. 같은 조작을 Pixel 8 API 36 에뮬 debug 로 다시 재어 alpha02 결과와 같다:
 *   카드 1(넘침 · 메뉴 줄 노드) · 카드 2(7조건) · 카드 3(recreate · 다크 모드 모두 팝업 1 · 다섯 칸, 우회도 팝업 1) · 카드 1 C 그룹
 *   (140 · 200 · 240dp · 카드 끝에서 보이는 칸 1 · 1 · 2 · 3, 받은 최대 폭 142 · 298 · 112 · 168px, 표시기 126px), 크래시 0
 */
