package com.example.composesample.presentation.example.component.ui.text

/**
 * Text 예제 참고 자료
 *
 * ## TextFieldMaxLengthExampleUI (Max Length 숨겨진 버그)
 * - 출처: https://hackernoon.com/a-hidden-problem-in-jetpack-compose-textfield-max-length
 *
 * ### 문제의 본질
 * - 새로운 BasicTextField(TextFieldState API)에서 `InputTransformation.maxLength(N)`은
 *   IME/키보드 입력 파이프라인에만 훅(hook)되어 있어, 코드에서 `state.edit { ... }`로
 *   직접 상태를 변경하면 길이 제한이 적용되지 않음
 * - 결과적으로 API 응답을 state에 주입하거나, 뷰모델에서 상태를 세팅할 때
 *   길이 제한 불변식이 깨짐
 *
 * ### 1.13: maxLength → maxLengthReject / maxLengthTrim (DEPRECATION-113-01)
 * - `maxLength(N)` 은 deprecated(ReplaceWith `maxLengthReject(N)`) — foundation 1.13.0 소스에서 둘 다 같은
 *   `MaxLengthFilterReject`(넘치면 `revertAllChanges()` — 그 입력 전체를 되돌림)라 동작은 같다
 * - 새 `maxLengthTrim(N)` 은 `MaxLengthFilterTrim` — 바뀐 구간을 뒤에서부터 넘친 만큼만 지운다. 8자에 "12345" 를 붙여 넣으면
 *   Reject 는 8자 그대로, Trim 은 "12" 만 들어가 10자. 한 글자씩 칠 때는 둘 다 10자에서 멈춘다
 * - 둘 다 InputTransformation 이라 `state.edit {}` 우회는 그대로 — 화면의 '1.13: maxLengthReject vs maxLengthTrim' 카드,
 *   계측 테스트 `TextFieldMaxLengthClaimsTest` 가 이 세 가지를 확인한다
 * - 출처: foundation 1.13.0 릴리스 · sources jar(InputTransformation.kt)
 *
 * ### 올바른 해결 패턴
 * ```
 * LaunchedEffect(state) {
 *     snapshotFlow { state.text.toString() }
 *         .collectLatest { current ->
 *             if (current.length > MAX) {
 *                 state.edit { replace(MAX, length, "") }
 *             }
 *         }
 * }
 * ```
 * - `snapshotFlow { state.text }` — 상태 변경 경로와 무관하게 관찰 가능
 * - `collectLatest` — 연속 변경 시 이전 재진입 작업을 취소
 * - 불변식(invariant) 강제는 UI 변환이 아닌 상태 관찰 레이어가 담당
 *
 * ## DocumentEditingTextFieldExampleUI (문서 편집 수준 패턴)
 * - 출처: https://medium.com/proandroiddev/when-text-input-becomes-document-editing-in-jetpack-compose-fa90be6ff013
 *
 * 핵심 개념:
 * - `state.undoState.undo() / redo()`: TextFieldState에 내장된 편집 이력. 키보드 입력 + edit{} 변경이 동일 히스토리에 누적
 * - `state.selection: TextRange`: collapsed=커서 단일 위치, !collapsed=범위 선택. edit{} 안에서 selection 직접 대입으로 제어
 * - `edit { replace(start, end, str) }`: mutating buffer 조작. substring은 외부에서 미리 추출(buffer 내 인덱싱은 시점 의존적)
 * - AnnotatedString 미리보기: 입력은 평문 유지, snapshotFlow로 관찰하여 별도 영역에 마크다운 토큰을 SpanStyle로 렌더링
 * - 멀티 커서 시뮬레이션: 오프셋을 sortedDescending 순으로 삽입해야 인덱스 시프트로 깨지지 않음
 *
 * ### 서식 편집(Formatted Text) — 5~9번 카드(#164 보강, foundation 1.12.1)
 * - 참고: Arda Kazancı, Building Reliable Text Editing in Compose(Android Weekly #753):
 *   https://ardakazanci.com/posts/building-reliable-text-editing-in-compose/
 * - API: https://developer.android.com/reference/kotlin/androidx/compose/foundation/text/input/TextFieldBuffer
 * - 릴리스 노트: https://developer.android.com/jetpack/androidx/releases/compose-foundation
 *   (1.11.0-alpha01: addStyle 이 OutputTransformation 전용으로 TextFieldBuffer 에 · 1.12.0-beta01: TrackedRange 수정 항목 ·
 *   1.13.0-alpha01: "TextFieldState now saves and restores text style information")
 * - 1.13 이 아니라 지금 쓰는 1.12.1 에 있다: addStyle(SpanStyle|ParagraphStyle, …) · getSpanStyles · removeStyle ·
 *   ExpandPolicy · TextFieldTextStyles 가 aar 에 있고 opt-in 이 없다(javap + 컴파일로 확인). 원문 코드의 `span.range`·`span.start`
 *   는 1.12.1 에 없다 — TrackedRange 의 범위는 버퍼 안 확장 프로퍼티 `textRange`(그 밖에 expandPolicy · spanStyle · isValid).
 *
 * 핵심 개념(실측: JVM 단위 테스트 · Pixel 4 API 30 에뮬 debug · release 같은 결과):
 * - 쓰기는 `state.edit { addStyle(style, TextRange, ExpandPolicy) }`, 읽기는 `state.textStyles`(읽기 전용).
 *   `state.text` 는 서식 없는 String. 정책 없는 addStyle(style, start, end) 는 AtEnd. 길이 0 범위는 예외 없이 무시된다.
 * - 조회 결과는 붙인 순서다(위치 순 아님) — 뒤에서부터 붙이면 뒤가 먼저 나온다. 화면 표시는 위치 순으로 정렬했다.
 * - `ComposeFoundationFlags.isBasicTextFieldStyledTextEnabled` 기본 true(1.12.1) — 끄면 addStyle 은 OutputTransformation 안에서만.
 *   전역 플래그라 예제에서는 바꾸지 않는다.
 * - ExpandPolicy: 안쪽 입력은 늘 포함, 경계 입력만 갈린다(InsideOnly 둘 다 제외 · AtStart 앞 · AtEnd 뒤 · AtBoth 둘 다).
 *   키 입력도 같다 — 끝 경계에 친 'Z' 가 AtEnd 밑줄은 [0,7)→[0,8) 로 늘리고 InsideOnly 굵게는 그대로 뒀다.
 * - 범위 길이가 0 이 되면 서식이 사라진다 — 같은 자리에 다시 쳐도 서식 없음.
 * - undo/redo 는 살아 있는 서식의 범위만 함께 되돌린다(일부 삭제 → undo 로 [0,5) 복원, 끝 경계 입력 undo/redo).
 *   사라진 서식은 다시 만들지 못한다: 붙이기를 undo 한 뒤 redo · 전부 지운 글자를 undo(글자만 돌아옴) · 글자와 서식을
 *   한 edit 에서 넣은 것을 redo(글자만). 툴바의 Undo → Redo 로도 그대로 보인다.
 * - InputTransformation 안 addStyle 은 상태에 남는다(입력 중 별표 두 개 쌍 → 별표 삭제 + 굵게 InsideOnly, 정규식은 한 번만 컴파일).
 *   OutputTransformation 안 addStyle 은 그리기만 — 노랗게 칠해져도 textStyles 는 비어 있다.
 * - 저장: 1.12.1 `TextFieldState.Saver` 는 [텍스트, 선택, undo 이력] 만 저장한다(항목 4). 다크 모드 재생성 · am kill 뒤 복원
 *   모두 서식만 사라지고 선택은 남는다. undo 이력도 남아 canUndo=true 지만 되돌려도 보이는 변화는 없다.
 *   서식까지 지키려면 범위를 저장하는 Saver(FormattedTextStateSaver: 종류 · 시작 · 끝) — ExpandPolicy 는 textStyles 로 못 읽어
 *   AtEnd 로 되살리고, 복원하며 붙인 서식이 undo 대상이 되지 않게 이력을 비운다.
 * - FormattedTextLabTest 의 undo · Saver 테스트는 1.12.1 동작을 고정한다 — 1.13 상향 때 실패하면 7 · 9번 카드 문구를 다시 잰다.
 * - **Compose 1.13.0 상향(2026-11-20, BOM 2026.11.01 — DEP-CURRENCY-35)**: 예고대로 Saver 테스트 하나만 실패했다 —
 *   기본 TextFieldState.Saver 가 [텍스트, 선택 시작, 선택 끝, undo, 서식(TextStyleBuffer)] 5항목을 저장해 서식이 남는다.
 *   JVM 프로브: InsideOnly 굵게 · AtEnd 빨강을 붙여 저장 → 복원하면 둘 다 남고, 경계에 친 글자는 정책대로(InsideOnly 그대로 ·
 *   AtEnd 늘어남) — ExpandPolicy 까지 되살린다(직접 만든 Saver 는 AtEnd 로만). 같은 프로브에서 복원 뒤 친 글자를 undo 하면
 *   글자는 돌아오고 서식은 둘 다 사라졌다(복원 전 상태에서의 undo 는 살아 있는 서식을 지킨다 — 7번 카드). 9번 카드 제목 · 설명 ·
 *   요약을 1.13 동작으로 고치고 테스트를 1.13 기대값 + ExpandPolicy 테스트로 바꿨다. undo 시나리오(7번 카드) 테스트는 그대로 통과
 *
 * ## SyntaxHighlightingExampleUI (간소화 데모)
 * - 출처: https://hossain.dev/posts/syntax-highlighting-on-android-bringing-shiki-engine-to-compose/
 *
 * 핵심 개념:
 * - 우선순위 정규식 토크나이저: 패턴을 순서대로 매칭하고, 이미 매칭된 영역(BooleanArray)은 후순위 패턴이 침범하지 못하도록 함
 *   → 주석/문자열 안 키워드가 잘못 강조되는 문제 회피
 * - AnnotatedString.Builder + addStyle(SpanStyle(color)) 로 토큰별 색상 적용
 * - 라이브 편집은 입력 평문 + 별도 미리보기 영역으로 분리, snapshotFlow { state.text }로 갱신
 * - 한계: 컨텍스트 무지(중첩 보간/타입 인자 등 정확 분석 불가). 본격 엔진은 Shiki(TextMate Grammar) / TreeSitter
 *
 * ## RichContentTextInputExampleUI (리치 콘텐츠 수신)
 * - 공식 문서(Modifier.contentReceiver): https://developer.android.com/develop/ui/compose/touch-input/copy-and-paste#paste_a_rich_content
 * 핵심 개념:
 * - `contentReceiver` modifier: TextField에 이미지/파일 붙여넣기 처리
 * - 세 가지 출처: 키보드(IME), 클립보드, 드래그&드롭
 * - `TransferableContent.consume { predicate }`: true 반환 아이템만 소비, false는 기본 텍스트 처리로 위임
 * - API 33+ 필요
 *
 * ## LocalContextStringsExampleUI (LocalContext 안티패턴)
 * - 출처: https://proandroiddev.com/jetpack-compose-why-you-shouldnt-use-localcontext-for-strings-4d4c372b14ab
 * - 핵심: Compose에서 문자열 리소스는 `stringResource()` 또는 UiText sealed class 패턴 사용
 * - LocalContext를 직접 사용하면 프리뷰/테스트 환경에서 문제 발생 가능(Preview 미동작·locale 변경 미반영)
 * - ViewModel에서는 UiText sealed class(DynamicString/StringResource)로 감싸고, UI 레이어에서만 stringResource() 호출
 *
 * ## CustomTextRenderingExampleUI (TextMeasurer 기반 커스텀 텍스트 효과)
 * - 출처: https://segunfamisa.com/posts/exploring-custom-text-rendering-in-compose
 *
 * ### 핵심 개념
 * - TextMeasurer.measure() + Canvas.drawText()로 저수준 텍스트 렌더링 (FadedText/WarpedText/TypewriterText 등)
 * - TextLayoutResult: lineCount/getBoundingBox/getLineLeft·Right·Top·Bottom으로 라인·문자 단위 제어
 * - withTransform { translate/rotate/scale }으로 문자별 웨이브·흔들림 효과 적용
 * - TextLayoutResult는 remember로 캐싱 필수, 컨테이너 제약은 BoxWithConstraints로 전달
 *
 * ## AutoSizingTextExampleUI (BasicText autoSize)
 *
 * ### 핵심 개념
 * - Compose BOM 2025.04.01+의 `BasicText(autoSize = TextAutoSize.StepBased(...))`로 컨테이너에 맞춰 폰트 크기 자동 조절
 * - maxFontSize/minFontSize로 범위 제한, minFontSize 도달 후에도 넘치면 TextOverflow.Ellipsis로 처리
 * - softWrap/maxLines와 조합 가능, onTextLayout 콜백으로 실측 크기·라인 수 확인
 * - 반드시 명확한 크기 제약이 있는 컨테이너에서만 동작(width/height 무제한이면 미작동)
 *
 * ## TextStyleExampleUI
 * - 폰트 크기 · 글자 간격 · 줄 높이 기본 비교는 각 예제 파일 내 주석 참고
 *
 * ### 줄마다 다른 줄 높이 — LineHeightStyle.Mode (Compose 1.13, #186)
 * - 출처: Compose November '26 블로그(2026-11-18) https://developer.android.com/blog/posts/jetpack-compose-november-2026-release
 * - API: https://developer.android.com/reference/kotlin/androidx/compose/ui/text/style/LineHeightStyle.Mode
 * - ui-text 1.13.0 sources: lineHeight 를 주면 문단 전체에 LineHeightStyleSpan 하나. Fixed · Minimum · Tight 는 첫 줄
 *   fontMetrics 로 한 번 계산(calculateTargetMetrics)해 모든 줄에 같은 ascent · descent 를 쓰고, PerLine(chooseHeightPerLine)은
 *   줄마다 '자연 높이 ≥ 요청'이면 그대로, 작으면 요청 높이로. opt-in 없음. lineHeight 가 없으면 어떤 모드도 적용 안 됨.
 *   폴백 글꼴 줄 간격은 AndroidParagraph fallbackLineSpacing = true → StaticLayout.Builder.setUseLineSpacingFromFallbacks(API 28+).
 * - 측정 방법(LineHeightModeLab): 14sp · lineHeight 21sp · 큰 글씨 30sp 굵게 · 폭 260dp · Trim.None. 같은 문단을 모드마다
 *   배치하고 줄마다 나머지 글자를 투명 span 으로 가린 배치를 오프스크린(ImageBitmap)에 그려 그 줄의 잉크 행 → 상자 밖 잉크 ·
 *   이웃 줄 잉크 간격 · 겹친 픽셀. 색 span 은 MetricAffectingSpan 이 아니라 줄 상자가 같다(매번 확인). 오프스크린 잉크는
 *   화면 BasicText 캡처와 2px 안에서 같았다(계측 테스트). 픽셀 루프 LineInkMath 는 HotSwan 제외 — 재작성 아래 한 줄
 *   11,493µs(재작성 끔 218µs, 제외 뒤 79µs, debug 단위 테스트).
 * - 실측(Pixel Tablet API 35 에뮬, 밀도 2.0 — 요청 21dp):
 *   ① 큰 글씨가 둘째 줄(\n): Fixed · Minimum · Tight 모든 줄 21dp, 큰 줄 잉크가 상자 위로 5.5dp · 윗줄 잉크와 간격 -2.5dp ·
 *      겹친 픽셀 56. PerLine 21 · 35.5 · 21 · 21 — 상자 밖 0. 큰 글씨가 첫 줄: Minimum 은 모든 줄 35.5dp(전체 142dp vs PerLine
 *      98.5dp), Fixed 는 첫 줄 비율로 기준선을 정해 24.5 · 21 · 21 · 32dp · 작은 줄 아래 글자도 2dp 밖(상자 밖 최대 9dp)
 *   ② 키 큰 문자(\n): 자연 높이 미얀마어 30.5 · 티베트어 39.5dp, 크메르어 · 태국어 · 한국어 20dp. PerLine 은 그 두 줄만 늘린다
 *      — 미얀마어 줄 상자 30.5dp 인데 잉크 15.5dp(글꼴 메트릭을 따른다). Fixed 는 티베트어 잉크만 2dp 밖
 *   ③ 자동 줄바꿈(한 문단): PerLine 에서 큰 줄 다음 줄들이 큰 줄 높이를 물려받는다 — 둘째 줄 큰 글씨 21 · 35.5 · 35.5 · 35.5
 *      (기대 21 · 35.5 · 21 · 21), 첫 줄 큰 글씨는 모든 줄 35.5 로 Minimum 과 같다, 티베트어 다음 줄들 39.5
 *   API 28 에뮬(Pixel 3, AVD 이름 Pixel_3_API_26): ① · ③ 같은 결론(Fixed 간격 -6px · 겹침 102), ② 는 티베트어만 늘고 미얀마어는
 *   그대로(56px = 한국어 줄)
 * - 원인(SDK android-35 StaticLayout.generate): 줄을 out() 한 뒤 그 줄이 스타일 구간(MetricAffectingSpan 경계) 안에서 끝나면
 *   `fmAscent = min(defaultAscent, fm.ascent)` 로 다음 줄 시작 메트릭을 fm 에서 이어받는다. LineHeightSpan 이 있으면 out() 이
 *   fm 을 그 줄의 above/below 로 채워 chooseHeight 에 넘기므로 큰 줄의 메트릭이 넘어가고, PerLine 은 넘어온 높이 ≥ 요청이면
 *   그대로 둔다. Compose 의 chooseHeightPerLine 주석도 이 재사용을 경고한다. lineHeight 가 없으면 span 이 없어 자연 배치는
 *   물려받지 않고, \n 은 문단을 새로 시작해 초기화.
 * - 원인 확인(대조군): 글자마다 같은 크기 fontSize span 을 씌우면 줄이 늘 구간 끝에서 끝나 물려받은 줄 0(세 예문 모두,
 *   API 28 · 35). 그러나 쓰면 안 된다 — span 없음 · 글자마다를 번갈아 잰 배치 1회 중앙값(debug)이 큰 글씨 예문 2.3배(API 28 폰
 *   1,211 → 2,731µs) · 3.3배(API 35 태블릿 467 → 1,537µs), 키 큰 문자 예문 5.6배(API 35 263 → 1,464µs) 느려지고, 티베트어 · 미얀마어
 *   결합 기호가 구간마다 따로 셰이핑되어 점선 원(◌)으로 그려지며 줄바꿈 위치도 바뀌었다. 줄 높이가 달라야 하는 줄은 \n 으로
 *   문단을 나눈다.
 * - 다루지 않음: FontVariation.Settings.merge(같은 1.13) — 앱에 가변 폰트 파일이 없다(res/font 0)
  *
 * ## Text Selection Control (읽기 전용 텍스트 선택 + 컨텍스트 메뉴)
 * - 공식 문서: https://developer.android.com/develop/ui/compose/text/user-interactions
 * - API: https://developer.android.com/reference/kotlin/androidx/compose/foundation/text/selection/package-summary
 * 핵심 개념:
 * - `Text` 는 기본적으로 선택 불가 → `SelectionContainer` 로 감싸야 선택이 열린다. 컨테이너 하나가
 *   그 안의 모든 선택 가능 텍스트를 **하나의 선택 영역**으로 묶는다
 * - `DisableSelection { }` 은 같은 컨테이너 안에서 일부만 선택에서 제외한다(숨기는 것이 아니라 선택만 막는다)
 * - **선택 내용을 읽는 공개 경로가 없었다(1.11.x — 1.12 의 SelectionState 로 해소)**: `SelectionContainer(modifier, selection, onSelectionChange, children)`
 *   오버로드와 `Selection`/`Selection.AnchorInfo` 가 바이트코드에는 public 으로 보이지만 Kotlin `internal` 이라
 *   앱 모듈에서 컴파일되지 않는다(`Cannot access 'data class Selection': it is internal in file.`).
 *   → **교훈: Kotlin internal 은 JVM public 으로 컴파일되므로 javap 결과만 보고 사용 가능하다고 판단하면 안 된다**
 * - `TextToolbar` / `LocalTextToolbar`: 인터페이스는 `showMenu(rect, onCopyRequested, onPasteRequested,
 *   onCutRequested, onSelectAllRequested)`(+ onAutofillRequested 오버로드) · `hide()` · `status`(Shown/Hidden)
 * - **⚠️ 1.11 부터 LocalTextToolbar 교체는 기본값에서 동작하지 않는다**: foundation 이 선택 컨텍스트 메뉴를
 *   `androidx.compose.foundation.text.contextmenu` 로 옮겼고 `ComposeFoundationFlags.isNewContextMenuEnabled`
 *   기본값이 **true**(바이트코드 정적 초기화에서 확인). true 인 동안 `SelectionManager` 는 `TextToolbar.showMenu` 를
 *   호출하지 않는다. 플래그를 false 로 두면 예전 경로로 돌아간다(전역 가변 상태이므로 원복 필요)
 * - 실기기 계측(SM-A725F/Android 13, Compose UI 테스트에서 longClick 으로 선택):
 *   ① 기본값(true) → showMenu **0회**, status=Hidden
 *   ② 런타임에 false 로 바꾸고 `key()` 로 서브트리를 재생성 → showMenu **2회**, status=Shown
 *   ③ 넘어오는 액션은 **copy, selectAll 뿐**(읽기 전용 선택이라 cut/paste 는 null)
 * - (1.11 까지) 선택된 문자열을 얻는 우회: 커스텀 툴바가 받은 `onCopyRequested` 를 실행한 뒤 `LocalClipboard` 로
 *   `getClipEntry()?.clipData` 를 되읽는다. 단 Android 12+ 는 클립보드 읽기 시 사용자에게 토스트를 띄운다
 * - **Compose 1.12 의 `SelectionState`(3번 카드, foundation 1.12.1 sources jar 기준)**: `rememberSelectionState()`(rememberSaveable +
 *   `SelectionState.Saver`) → `SelectionContainer(state = state) { }`. `selectedTexts: List<AnnotatedString>`(스냅샷 상태, Text 하나당
 *   한 조각) · `selectAll()` · `clear()` · `extendSelectionByWord()` · `select(TextRange)`(컨테이너 전체 기준) ·
 *   `getSelectableTexts()`(함수 — 레이아웃 필요, 컴포지션 중 호출 금지, DisableSelection 제외). 같은 상태를 두 컨테이너에
 *   넘기면 error(). `Selection` 자체는 1.12.1 에서도 internal. 기본 `SelectionContainer(modifier, content)` 도 내부에서
 *   rememberSelectionState() 를 쓴다(1.11.4 는 `remember { mutableStateOf<Selection?>(null) }`).
 * - 실측(SM-A725F/Android 13, 1.12.1): 전체 선택 2조각·160자(83+77, DisableSelection 2줄 제외) · getSelectableTexts 2개·160자 ·
 *   select(0,12) "Compose 에서 화" → 단어 확장 14자 "…화면에" → 18자 "…보이는" · clear 0조각. 코드로 바꾼 선택도 하이라이트·핸들·
 *   복사/모두 선택 메뉴가 뜬다. 1~4번 카드의 1.11.4 실측(그냥 Text 무반응·컨테이너는 단어 선택+메뉴, 플래그 true showMenu 0회 /
 *   false 2회·copy·selectAll)은 1.12.1 에서 그대로였다.
 * - **재생성(다크 모드 전환) 복원 — Lazy 항목 안에서는 깨진다**(debug·release 동일):
 *   ① Column(리스트 밖) — 1조각·하이라이트·핸들 복원, 단어 확장 12→14 정상(이 화면이 Column 인 이유)
 *   ② LazyColumn 항목 안에서 상태 생성 — 0조각. Saver 를 로그로 감싸 보니 onStop 직후 1조각 저장 → onDestroy 해체 중 선택이
 *      풀린 0조각이 다시 저장 → 복원 0조각. SaveableStateHolderImpl.saveAll() 이 내부 savedStates 맵 객체를 그대로 돌려주고
 *      항목 onDispose 가 같은 맵에 다시 쓰는데, 구성 변경 재생성은 Bundle 을 직렬화하지 않고 넘기므로 나중 값이 이긴다(소스 판독)
 *   ③ 상태를 LazyColumn 밖에서 만들어 넘김 — selectedTexts 만 1조각, 하이라이트 없음·단어 확장 무반응(레지스트라는 incrementId 만
 *      저장하고 subselections 는 조작 때만 갱신) ④ 재생성 없이 Lazy 항목을 화면 밖으로 보냈다 오면 유지(포커스 항목 고정)
 *   ⑤ 창 포커스만 잃는 것(알림 패널 내렸다 접기)으로는 선택이 풀리지 않는다
 *
 * ## VerticalTextExampleUI (#204 세로 쓰기 — androidx.text 1.0.0)
 * - 릴리스: https://developer.android.com/jetpack/androidx/releases/text (text-vertical · text-vertical-compose 1.0.0, 2026-12-16)
 * - API: https://developer.android.com/reference/kotlin/androidx/text/vertical/compose/package-summary ·
 *   https://developer.android.com/reference/kotlin/androidx/text/vertical/package-summary
 * - 글자 방향 규칙: https://www.unicode.org/reports/tr50/ (Vertical_Orientation) · https://www.w3.org/TR/css-writing-modes-3/ (text-orientation)
 * - 의존성: 두 aar 모두 minCompileSdk 37 · minCompileMinorSdk 0 · minAGP 9.1.0 · minSdk 24. 전이(compose ui/runtime 1.12.1 ·
 *   lifecycle-runtime 2.10.0 · annotation 1.6.0 · stdlib 2.2.20)는 모두 프로젝트보다 낮다 — debug/release 런타임 · 컴파일 ·
 *   단위 테스트 · androidTest 7구성 해석을 넣기 전후로 대조해 새 좌표 2개(text-vertical · text-vertical-compose 1.0.0)만 붙었다.
 * - 아래 규칙은 1.0.0 sources jar 판독이고, 화면의 기대값은 이 규칙을 플랫폼 Paint 로 다시 계산한 것(VerticalTextLab.VerticalMetrics).
 *   ① 열 수는 받은 높이(constraints.maxHeight)로만 정해지고 폭은 열 폭의 합을 따른다. 폭 제약은 열 수를 바꾸지 않는다 →
 *      좁으면 폭만 깎여 오른쪽 기준으로 그리고 왼쪽(글의 끝) 열은 clipToBounds 로 잘린다. 말줄임은 어떤 TextOverflow 에도 없다.
 *   ② 글자 하나는 열 가운데 기준 ±0.5em. 권점은 +scale(0.5)em, 루비는 +루비 열 폭(textScale 0.5 → 0.5em), 가로짜기는
 *      measureText 가 1em 을 넘으면 열을 1.1em 으로, 1.1em 도 넘으면 1.1em 에 scaleX 로 눌러 담는다(두 자리 숫자도 보통 1em 을 넘는다).
 *   ③ 눕힌 덩어리(RotateLayoutRun)는 권점 폭을 더하지 않고 그리지도 않는다('TODO: Draw Emphasis for rotated text').
 *      밑줄 · 취소선도 눕힌 글자에는 없다(b/571931500). 우회: withEmphasis { upright("Text") }.
 *   ④ Mixed 판정: API 29+ UCharacter VERTICAL_ORIENTATION(R 만 눕힘), 그 아래는 블록 목록(CJK 한자 · 가나 · CJK 기호 · 전각 · 일반 문장부호)
 *      — 한글 블록이 없어 API 24~28 에서는 한글이 눕는다. 이 프로젝트에 API 29 미만 AVD 가 없어 화면에서는 Sideways span 재현으로 보인다.
 *   ⑤ 세운 글자 높이: API 36+ 는 Paint.VERTICAL_TEXT_FLAG 로 글꼴 세로 advance, 그 아래는 '폭 0 아닌 글자 수 × 1em'.
 *      그리기도 36+ 는 플랫폼 세로 그리기, 그 아래는 "vert" 기능을 켜고 글자 묶음마다 1em 씩 내려 그린다.
 *      가로짜기 칸 높이는 API 34+ 가 그 글자의 글꼴 메트릭(getFontMetricsInt(text, …)), 그 아래는 Paint 기본 메트릭.
 *   ⑥ VerticalText 캐시는 직전 입력(text · 높이 · 방향 · 스타일 · 글꼴 · 밀도)을 equals 로 비교한다. Spanned 의 equals 는 span 을
 *      equals 로 비교하는데 RubySpan · EmphasisSpan · withStyle 의 스타일 span 은 equals 가 없다 → remember 없이 만든 buildVerticalText 는
 *      다시 그릴 때마다 새 배치. 기본 MeasurePolicy 라 고유 크기 질의가 측정 람다를 높이 무한으로 돌려 같은 캐시를 밀어낸다(TODO b/571750156).
 *      그 앞에 호출 단계가 한 번 더 거른다(바이트코드 판독): VerticalText 는 호출 쪽 $changed 에 text 의 불안정 비트가 없으면
 *      Composer.changed(= equals)로 비교한다. 이 앱의 호출 지점은 CharSequence · SpannableString 어느 타입 식으로 넘겨도 비트가 없었다
 *      ($changed 384) → SpannableString(remembered) 처럼 새 문자열이어도 span 객체가 같으면 호출째 건너뛴다(측정 0).
 *   ⑦ AnnotatedString 은 color · fontSize · fontWeight(W600 이상 굵게, 아니면 보통) · fontStyle · background · letterSpacing 만 옮기고
 *      나머지 SpanStyle · 문단 스타일은 버린다.
 *   ⑧ 1.0.0 의 @RestrictTo(LIBRARY_GROUP — 1.1.0-alpha01 에서 풀 예정): HorizontalText · FirstLineBottom · TextStyle.toVerticalTextStyle() ·
 *      VerticalTextLayout.columnWidth · contentHeight · getLineWidth/Height/Start/End · 범위 draw. VerticalText 에는 onTextLayout 이 없어
 *      열 수 · 넘침은 공개 생성자 VerticalTextLayout(text, start, end, paint, height, orientation).lineCount 로 직접 계산한다.
 * - 실측(26-12-24, 기대값 31칸 — 문단 열 3 · 방향 3 · 장식 14 · 제약 7 · 다시 그리기 4):
 *   Pixel_8_API_36 debug(HotSwan) · release(디버그 키 서명 + speed AOT) 31/31 일치, 두 빌드 값 같음.
 *   Pixel_Tablet_API_35 debug 31/31 · release 31/31(저장 공간 부족으로 speed 컴파일 실패 → run-from-apk 실행).
 *   · 18sp 1em = 47.25px(API 36, 420dpi) / 36px(API 35 태블릿, 320dpi).
 *   · Upright 'Text 12?' 의 라틴: API 36 은 글꼴 세로 advance 로 글자당 ≈ 1.17em(열 높이 12.49em), API 35 는 백포트라 1em(11.00em).
 *   · 가로짜기: '12월' 의 '12' 는 1.101em → 열 1.1em · scaleX 0.9995(1.1em 을 겨우 넘어 거의 안 눌림), '2026' 은 2.201em → 0.4998.
 *   · 다시 그리기 30회: 기억한 Spanned 0/0, 매번 새로 만든 Spanned 측정 30 · 새 배치 30, 새 문자열 · 같은 span 0/0,
 *     고유 높이 질의 60/60(실측 30 + 질의 30 이 같은 캐시를 서로 밀어냄) — 두 API · 두 빌드 같음.
 *   · 폭 3em 상자에 문단: Clip · Visible · maxColumns 3 모두 폭 3em(제약에 맞춰 깎임). Visible 은 왼쪽 밖으로 그리고, maxColumns 는 3열만 남는다.
*/
