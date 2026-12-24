package com.example.composesample.presentation.example.component.ui.style

/**
 * Foundation Style API 예제 참고 자료
 *
 * ## 개요
 * `androidx.compose.foundation.style` 는 Compose 1.11 에 실험 단계로 들어온 API 로,
 * **한 컴포넌트의 상태별 모양을 하나의 Style 객체에 선언**하고
 * `Modifier.styleable(state, style)` 로 붙이는 구조다.
 * CSS 의 `:hover` / `:active` / `:focus` / `:checked` 에 대응한다고 보면 된다.
 *
 * ## 서술 정정 이력 (중요)
 * 이 예제의 이전 버전은 Style API 를 "디자인 토큰(typography/colors/shapes/spacing)을
 * 단일 Immutable 객체로 묶어 하나의 CompositionLocal 로 전파하는 패턴"이라고 설명했다.
 * **그 설명은 실제 API 와 다르다.**
 * - 실제 API 의 축: 컴포넌트 단위의 상태별 스타일 + 선언적 전이
 * - 이전 설명의 축: 앱 전역 디자인 토큰 전파 (Style API 와 무관한 별개 패턴)
 *
 * 토큰 전파 패턴 자체는 유용하므로 삭제하지 않고 "부록: 디자인 토큰 전파 패턴" 카드로
 * 분리해 남겼고, 혼동을 막기 위해 타입 이름에서 Style 을 제거했다
 * (`AppStyle` → `AppTokens`, `LocalAppStyle` → `LocalAppTokens`, `StylePreset` → `TokenPreset`).
 *
 * ## 1.12.1 에서 바뀐 것 (2026-09-29 compose-bom 2026.09.00 상향, foundation 1.12.1 javap + 컴파일로 확인)
 * 1.11 의 실험 API 가 스코프 인터페이스 구조로 재편되어 이 예제의 컴파일 오류 28건이 났다. 옮긴 규칙:
 * - `Style` 은 `CustomStyle<StyleScope>` 를 확장하는 인터페이스가 됐고 `StyleScope` 는
 *   `LayoutStyleScope`(패딩·크기·위치) · `LayerStyleScope`(alpha·scale·translation·rotation·clip·zIndex) ·
 *   `DrawStyleScope`(border·background·foreground·shape·shadow) · `TextStyleStyleScope` · `StyleStateScope` ·
 *   `AnimateStyleScope` 를 합친 것이다. `Style { }` 람다 생성은 그대로 된다.
 * - `contentPadding` · `scale` · `border` · `animate` · `fillWidth` 등은 멤버가 아니라
 *   **최상위 확장 함수**라 `androidx.compose.foundation.style.*` 를 각각 import 해야 한다(안 하면 Unresolved reference).
 * - 상태 블록은 `pressed(Style { … })` 가 아니라 **`pressed { … }` 람다**를 받는다(checked·selected·focused 등 동일).
 * - 전이는 `animate(spec, style)` → **`animate(spec) { … }`**, 커스텀 상태는 `state(key, style) { 판정 }` →
 *   **`state(key, { … }) { key, state -> 판정 }`**.
 * - 검증: 컴파일 경고 0, 실기기 전 화면 감사에서 이 화면의 삼켜진 컴포지션 오류 0. 상태별 모양 변화(눌림 등)의
 *   상호작용은 다시 재지 않았다.
 *
 * ## 1.14.0-alpha03 에서 바뀐 것 (2026-12-24 DEP-CURRENCY-61 — material3 1.6.0-alpha03 이 끌어옴, foundation 1.14.0-alpha03 소스로 확인)
 * 구조가 다시 짜여 `Modifier.styleable` · `Style { }` 와 미리 정의된 속성(contentPadding · background · border · scale ·
 * alpha · textStyle …, StyleableModifier.kt · StyleableProperties.kt · ResolvedStyle.kt 등)이 지워졌다(1.14.0-alpha01 부터
 * deprecated). 이 예제의 컴파일 오류 · 경고 26건이 그 때문이었다. 옮긴 규칙:
 * - **속성은 디자인 시스템이 정의한다**: `stylePropertyOf(name, interpolate = 기본) { 기본값 }` → `ProvidableStyleProperty<T>`.
 *   값은 `CustomStyleScope`(= `StylePropertyProviderScope`) 안에서 `Property.provide(value)` 로 넣는다. 이 예제는
 *   `CommonStyleScope.background(color)` 같은 확장 함수를 만들어 예전 DSL 과 같은 모양으로 쓴다.
 *   기본 보간은 Color · Dp · Float · Int · Long · TextUnit 과 `Interpolatable` 만 하고, 나머지는 반에서 뚝 바뀐다.
 *   `styleLocalOf` 는 레이아웃 트리 아래로 물려 내려가는 속성(CSS 상속).
 * - **스타일**: `CommonStyle { }`(`fun interface CommonStyle : CustomStyle<CommonStyleScope>`). `CommonStyleScope` 는
 *   상태(StyleStateScope) · animate · styleLayer · 중첩 스타일을 합친 것. 합성은 `CommonStyle(a, b)` / `a then b`.
 * - **해석**: `rememberStyleResolver(style, styleState)` + `Modifier.styleResolver(resolver)`. 해석기 하나는 모디파이어 하나에만
 *   묶인다(두 번 묶으면 예외). 해석된 값은 `resolver.resolve { Property.value }` 로 읽는데, **붙고 해석된 뒤에만** 읽을 수 있어
 *   컴포지션에서 읽으면 "Unresolved style properties" 예외 — 그래서 `appearance { }`(그리기) · `graphicsLayer { }` ·
 *   `placement { }`(배치)처럼 나중 단계 람다에서 읽는다. 상태가 바뀌면 노드가 스타일을 다시 모으고(observeReads) 그 값을 읽은
 *   그리기 · 배치만 다시 돈다 → 컴포지션은 깨지지 않는다(6번 카드).
 * - **그리기 도우미**: `Modifier.appearance { background · foreground · border(Fill) · borderWidth · shape · dropShadow ·
 *   innerShadow }` · `Modifier.placement { left/right/top/bottom(오프셋) · min/max 폭 높이 · width/height(Breadth) }`.
 *   appearance 의 `borderWidth = 0.dp` 는 '1픽셀 테두리'라 테두리가 없을 때는 `Dp.Unspecified` 로 둔다.
 * - **우선순위가 바뀌었다(3번 카드 · StyleLayerLab)**: 옛 styleable 경로(ResolvedStyle)는 상태 블록을 `if (active) block()` 로
 *   그 자리에서 실행해 '마지막 선언이 승'이었다. 새 경로(StylePropertyCollector)는 상태 블록이 `styleLayer` 로 레이어를 하나
 *   올리고, 쓰기는 그 속성에 기록된 가장 높은 레이어 이상일 때만 반영된다 → '가장 높은 레이어 안에서 마지막 선언이 승'.
 *   상태 블록끼리는 결과가 같지만, 기본값을 상태 블록 뒤에 선언하면 옛날엔 기본값이, 지금은 켜진 상태가 이긴다.
 *   (StyleResolver 경로는 1.14.0-alpha02 에도 이미 있었고 이 규칙이었다 — 지워진 것은 styleable 경로다.)
 * - 상태 블록 도우미(pressed · hovered · focused · checked · selected · disabled · triStateToggle*) · `animate(spec) { }` ·
 *   `StyleStateKey<T>(기본값)` · `rememberUpdatedStyleState(interactionSource) { it… }` 는 이름과 모양이 그대로다.
 *   Boolean 키는 `state(key) { }` 도우미가 생겼고, 그 밖의 타입은 `state(key, { … }) { key, state -> 판정 }`.
 * - 검증(Pixel 8 API 36 에뮬 debug, 스크린숏 픽셀): 2번 길게 누름 #6750A4 → #D32F2F → 놓으면 복귀 · 3번 6가지 조합 모두 거울 예측과
 *   같은 색(checked 만 켜고 기본 회색을 뒤에 두면 파랑 #1565C0 — styleable 시절이면 회색) · 4번 animate 상자는 0.74초에 중간색
 *   #407855(즉시 상자는 이미 #2E7D32) · 5번 urgent #C62828 + 왼쪽 테두리 #FFD54F · 6번 길게 누름 styleResolver 0회 / 조건부 체이닝 2회.
 * - 2번 카드 '포커스 주기'는 옛 판(1.14.0-alpha02 styleable)에서도 먹지 않았다(같은 조작으로 테두리 2dp 그대로 실측) — clickable 의
 *   포커스는 터치 모드에서 꺼져 있다. 이번에 요청자 바로 뒤에 focusable(interactionSource) 를 두어 고쳤다.
 *
 * ## API 표면 (1.11.1 기준 — 위 1.12.1 변경 이전의 형태, AAR javap + 실제 컴파일로 확인)
 * - 진입점: `Modifier.styleable(state: StyleState, style: Style)` /
 *   `styleable(state, vararg styles)`.
 *   `styleable(state)` 단독 오버로드는 **deprecated** (스타일이 없으면 효과가 없음).
 * - `Style { }` 은 `fun interface Style` 의 SAM 생성자이고, SAM 메서드가
 *   `StyleScope` 확장이라 **리시버 람다**로 쓴다 (`it.` 을 붙이면 컴파일 에러).
 * - `StyleScope` 는 `CompositionLocalAccessorScope` 와 `Density` 를 상속한다 →
 *   블록 안에서 `currentValueOf(SomeLocal)` 로 CompositionLocal 을 읽고 dp 변환도 된다.
 *   단, 컴포저블 함수는 호출할 수 없다 (컴포지션이 아니라 노드가 해석하는 람다).
 * - 선언 가능한 속성: contentPadding(내부 여백) / externalPadding(외부 여백) /
 *   border / size·min·max / alpha·scale·translation·rotation·transformOrigin·clip·zIndex /
 *   background·foreground·shape / dropShadow·innerShadow /
 *   텍스트 계열(textStyle·contentColor·fontSize·lineHeight·fontWeight·textAlign 등).
 * - 상태 변형 확장(top-level): `pressed` / `hovered` / `focused` / `checked` /
 *   `selected` / `disabled` / `triStateToggleOn·Off·Indeterminate`.
 * - 전이: `animate(style)` / `animate(spec, style)` / `animate(enterSpec, exitSpec, style)`.
 *   인자 1개짜리 spec 오버로드는 내부에서 `animate(spec, spec, style)` 로 위임한다.
 * - 커스텀 상태: `StyleStateKey<T>(defaultValue)` + `state(key, style) { key, state -> 판정 }`.
 * - 상태 소스: `rememberUpdatedStyleState(interactionSource) { block }`.
 *   블록은 `@Composable (MutableStyleState) -> Unit` 으로 **리시버가 아니라 `it`** 로 받는다.
 *
 * ## 동작상 알아 둘 점 (바이트코드 확인)
 * - `MutableStyleState` 의 초기 predefined 상태는 `Enabled` 비트만 켜져 있다
 *   (= `isEnabled` 기본 true, 나머지 false).
 * - 포인터 상태는 `styleable` 노드가 `StyleState` 의 InteractionSource 를 직접 수집해
 *   갱신한다. `rememberUpdatedStyleState` 자체는 코루틴을 띄우지 않는다.
 *   즉 같은 InteractionSource 를 `clickable`/`hoverable`/`focusable` 에 넘기면 연결된다.
 * - `MutableStyleState.processInteractions` 가 다루는 것은
 *   Press(Press/Release/Cancel) · Hover · Focus 계열이다.
 * - **상태 변형에는 CSS 같은 특이도(specificity)가 없다.** 조건이 참인 블록을
 *   선언된 순서대로 그 자리에서 적용하므로, 같은 속성을 여러 상태가 건드리면
 *   마지막에 선언한 값이 최종값이다.
 *
 * ## 참고 링크
 * - Compose Foundation 릴리즈 노트:
 *   https://developer.android.com/jetpack/androidx/releases/compose-foundation
 * - Jetpack Compose April '26 업데이트(1.11 실험 API 소개):
 *   https://android-developers.googleblog.com/2026/04/jetpack-compose-april-2026-updates.html
 * - Style API 소개 글:
 *   https://simtop.medium.com/compose-styling-is-changing-heres-what-google-s-new-style-api-gets-right-9cb52f5065ef
 *
 * ## 본 예제의 검증 범위
 * - 1.14.0-alpha03 판은 Pixel 8 API 36 에뮬에서 2 ~ 6번 카드를 실행해 확인했다(위 "1.14.0-alpha03 에서 바뀐 것"의 검증 줄).
 *   그 전 판(styleable)은 빌드 · 경고 · 단위테스트까지만 확인했었다.
 * - 텍스트 계열 속성(textStyle/contentColor 등)은 옛 판에서 Material3 `Text` 까지 전파되는지 런타임 미검증이라 쓰지 않았고,
 *   1.14.0-alpha03 의 foundation 에는 아예 없다(필요하면 `styleLocalOf` 로 정의해 그리는 쪽에서 직접 읽는다).
 *
 * ## 프로덕션 적용 시 주의
 * - 전부 `@OptIn(ExperimentalFoundationStyleApi::class)` 가 필요하다. 실제로 1.12 에서 DSL 형태가, 1.14.0-alpha03 에서 구조가
 *   바뀌었으므로(위 두 절) 버전을 올릴 때마다 다시 확인한다.
 * - 스타일 객체(지금은 `CommonStyle`)는 값 객체이므로 `remember` 로 유지한다. 매 컴포지션마다 새로 만들면
 *   해석기가 매번 스타일을 다시 해석한다.
 */
