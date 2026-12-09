package com.example.composesample.presentation.example.component.ui.button

/**
 * Button 예제 참고 자료
 *
 * ## ButtonGroupExampleUI (Material 3 Expressive ButtonGroup)
 * - 출처: https://joebirch.co/android/exploring-jetpack-compose-buttongroup/
 * - material3 1.5.0 소스: https://dl.google.com/android/maven2/androidx/compose/material3/material3-android/1.5.0/material3-android-1.5.0-sources.jar
 *   (commonMain/androidx/compose/material3/ButtonGroup.kt — ButtonGroupMeasurePolicy · ButtonGroupMenuState · EnlargeOnPressNode)
 * - 비교한 다음 버전: material3-android 1.6.0-alpha02 sources(같은 경로)
 *
 * ### 핵심 개념
 * - ButtonGroup: 버튼 수평 배치 + 자동 확장(expandedRatio) + 오버플로우 메뉴 기본 지원
 *   (예제를 쓸 때는 `@ExperimentalMaterial3ExpressiveApi` 였고, material3 1.5.0 바이트코드에는 실험 표시가 없다 — 2026-12-04 javap 확인)
 * - ButtonGroupScope: clickableItem()(단순 클릭) / toggleableItem()(Single·Multi 선택) / customItem()(커스텀)
 * - Connected 스타일: connectedLeadingButtonShapes()/Middle/Trailing로 세그먼트 컨트롤 구현 (deprecated된 SegmentedButton 대체)
 * - 아래쪽 6장은 실험 API 였던 때 Simulated*Button 계열로 동작을 그려 본 시뮬레이션이다. 위쪽 3장은 1.5.0 실물(#197)
 *
 * ### 1.5.0 실물에서 확인한 것 (#197, 2026-12-09 — Pixel 8 API 36 에뮬 debug)
 * - 넘침: 칸 폭(가중치 없는 칸은 maxIntrinsicWidth) 합 + 간격이 그룹 최대 폭 안이면 전부, 아니면 표시기 폭(48dp — 40dp 버튼 +
 *   최소 터치 크기)을 먼저 빼고 앞에서부터 들어가는 데까지. 들어가지 않는 칸에서 멈추므로 뒤의 작은 칸도 메뉴로 간다
 *   (220dp: '즐겨찾기' 99dp 에서 멈춤 → '알림' 74dp 는 남은 86dp 에 들어가는데도 메뉴). 거울 식 = ButtonGroupLab.overflow
 * - 넘침 메뉴의 toggleableItem: DropdownMenuItem(라벨 · 아이콘만) — 켜짐/꺼짐이 화면 · 접근성 트리 모두 같다(checkable false).
 *   1.6.0-alpha02 도 같다. 상태를 보이려면 customItem 의 menuContent 로 직접 그리고 dismiss() 도 직접 부른다
 * - 고정 폭 크래시: 표시기를 `constraints.copy(maxWidth = 남은 폭 + 표시기 폭)` 로 재며 minWidth 를 그대로 둔다 → 그룹에
 *   fillMaxWidth() · width() 를 주고 넘치면 IllegalArgumentException("maxWidth(299) must be >= than minWidth(525)", 200dp 그룹 ·
 *   칸 다섯 실측, 거울 식 예측 299px 과 같음). 칸이 다 들어가면 정상. 바깥 Box 로 최대 폭만 주면 피한다.
 *   1.6.0-alpha02 는 minWidth = 0 으로 고침
 * - expandedRatio: 측정 규칙을 `remember(horizontalArrangement, overflowState)` 로 만든다 — expandedRatio · verticalAlignment 는
 *   키에 없어 그룹이 만들어질 때 값이 굳는다(1.00 을 골라도 0.15 그대로 실측). 실행 중 바꾸려면 key(비율). 1.6.0-alpha02 도 같다
 * - 누름 확장: 가운데 칸은 양쪽 이웃에서 각각 min(비율 × 폭 / 2, 이웃 한계), 첫 · 마지막 칸은 한쪽에서 min(비율 × 폭, 이웃 한계).
 *   이웃 한계(compressionLimit) 기본 = ButtonDefaults.ContentPadding 끝 여백 24dp 라 문서의 '1f = 200%' 는 한계를 넉넉히 줄 때만
 *   (80dp 가운데: 1.00 → 128dp(+60%), 한계 200dp → 160dp). 거울 식 = ButtonGroupLab.pressedWidths, 실측 8조건 모두 같음
 * - 넓어진 칸 측정: 버튼 안쪽은 minimumInteractiveComponentSize 라 그룹이 48dp 아래로 줄여도 48dp 를 보고한다 → onSizeChanged 는 맨 바깥
 * - 메뉴 상태: 1.5.0 은 안에서 `remember { ButtonGroupMenuState() }`(넘침 칸 수만 rememberSaveable) → 재생성(recreate · 다크 모드)
 *   뒤 메뉴가 닫힌다. 우회 = overflowIndicator 로 받은 상태를 snapshotFlow 로 따라 적는 rememberSaveable 깃발 + 다시 시작될 때 show().
 *   1.6.0-alpha02 는 rememberSaveable(ButtonGroupMenuState.Saver) 로 바뀌었지만 foundation 1.14.0-alpha02 를 요구해 앱 전체
 *   Compose 가 알파가 된다(AppState alpha03 과 같은 이유로 보류)
 * - BlogExampleActivity 는 회전을 configChanges 로 직접 처리 — 재생성 실측은 recreate() · 다크 모드(uiMode)로
 */
