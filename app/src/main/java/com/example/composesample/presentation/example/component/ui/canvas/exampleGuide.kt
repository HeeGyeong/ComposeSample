package com.example.composesample.presentation.example.component.ui.canvas

/**
 * Canvas 예제 참고 자료
 *
 * ## ComposeLoadersExampleUI (수학 곡선 기반 로딩 애니메이션)
 * - 출처: https://composeinternals.com/composeloaders
 *
 * ### 수학 곡선 종류
 * - Rose Curve:     r = cos(kθ)  — 극좌표 장미 곡선, k=홀수이면 k개 꽃잎
 * - Lissajous:      x = sin(at+δ), y = sin(bt)  — 위상 변화로 형태 변형
 * - Lemniscate:     (x²+y²)² = a²(x²-y²)  — 베르누이 무한대(∞) 곡선
 * - Spirograph:     Hypotrochoid, x = (R-r)cos(t)+d·cos((R-r)/r·t)
 * - Cardioid:       r = a(1 - cosθ)  — 하트 모양 곡선
 * - Butterfly:      r = e^(cosθ) - 2·cos(4θ) - sin⁵(θ/12), θ ∈ [0, 24π]  — Temple H. Fay 나비 곡선
 *
 * ### 애니메이션 패턴
 * - `rememberInfiniteTransition` + `animateFloat` (0→1, LinearEasing)
 * - 사전 계산된 곡선 점(List<Offset>)을 `remember`로 캐싱
 * - 헤드 인덱스 기준 꼬리(trail) 방식: 뒤로 갈수록 alpha/radius 감소
 * - `Canvas.drawCircle` 반복 호출로 점 기반 트레일 렌더링
 *
 * ### (2026-12-03 보강, #192) 3D 궤도 로더 — 깊이가 있는 로더
 * - 원문: sinasamaki 'Orbit Loader' — https://www.sinasamaki.com/orbit-loader/ (코드 전문 공개, Android Weekly #755)
 * - Compose Matrix 소스(ui-graphics-android 1.13.0 sources, Matrix.kt): https://dl.google.com/android/maven2/androidx/compose/ui/ui-graphics-android/1.13.0/
 * - 위 6종은 2D 곡선이라 그리는 순서가 상관없다. 3D 궤도는 점 32개를 `Matrix().rotateX(tilt)` 로 기울이고,
 *   `camera / (camera - z)` 로 원근을 직접 나누고, z 순으로 정렬해 먼 점부터 그린다(화가 알고리즘). 위아래 물결 · 깊이 음영(방사형 두 겹)을 더한다.
 * - 코드: 원문 로더 · 깊이 실험 · 할당 측정 칸 = `OrbitLoaderCards.kt`, 계산 = `OrbitLoaderLab.kt`(단위 테스트 `OrbitLoaderLabTest`),
 *   그리기 = `OrbitLoaderDrawing.kt`, 측정기 = `OrbitBenchMeter.kt`
 *
 * #### 소스로 확인한 것
 * - `Matrix.map(point: Offset)` 은 행 0 · 1 · 3 만 읽는다 — 입력 z 를 0 으로 두고 x · y 만 돌려준다(w 로 나눔). z 가 나오는 열 2 는 계산하지 않아
 *   원문은 `values` 로 `map3` 를 직접 쓴다. 기울기만 넣은 행렬은 w = 1 이라 두 함수의 x · y 가 같다(단위 테스트로 비트 단위 확인)
 * - 행렬은 `this[row, column] = values[row * 4 + column]` · 점은 행 벡터 — `rotateX` 뒤 원 위의 점 (x, y, 0) → (x, y·cos t, y·sin t),
 *   화면 아래쪽(y > 0)이 z > 0 = 가까운 쪽. 회전이 rotateX 하나뿐이면 z = y·sin(tilt) 로도 구해진다
 * - `Brush.radialGradient` 는 프레임마다 새로 만들면 처음 칠할 때 `ShaderBrush.applyTo` 가 TransformShader · 색 LongArray ·
 *   플랫폼 RadialGradient(네이티브 셰이더)까지 만든다(Brush.kt · AndroidShader.android.kt). 1.13 의 `ShaderBrush.transform` 을 바꿔도
 *   셰이더의 로컬 행렬을 바꾸는 것이라 네이티브 셰이더는 다시 만들어진다 → 재사용판은 중심을 원점에 고정한 브러시 + 캔버스 변환(translate · scale)
 * - 기울기 0 이면 depth = 0 → 가까움 (z + depth) / 2·depth = 0/0 = NaN. `coerceIn` 은 NaN 을 그대로 두고, sRGB `Color(…)` 는 알파를
 *   `fastCoerceIn` 후 정수로 바꿔 NaN → 0 — 크래시 없이 그림자 겹만 사라진다(단위 테스트로 고정)
 * - `sortedBy { it.z }` 의 비교자는 비교마다 `Float.valueOf` 를 두 번 부른다(release 컴파일 결과 javap)
 *
 * #### 실측(Pixel 8 API 36 에뮬 · 소프트웨어 GPU)
 * - 픽셀 검사(오프스크린 240×240, 점마다 단색 · 안티에일리어싱 없음, 120프레임, debug · release 같음): 겹친 픽셀 18,752 중
 *   z 순 0 · 화면 y 순 15,256(92/120 프레임) · 정렬 안 함 16,336(110/120). 물결을 끄면 화면 y 순 0 · 정렬 안 함 17,783(120/120)
 *   → '아래가 가깝다'는 짐작은 물결(±0.2·반지름)이 기운 궤도 높이(반지름·cos 80° ≈ 0.17)보다 커지면 깨진다
 * - 기울기 0° 는 그림자 겹이 사라지고, 1° 는 점 크기가 거의 같은데 위쪽 반이 거의 검다 — 가까움을 depth 로 나눠 늘 0~1 을 쓰기 때문(원문 식)
 * - 같은 그림 세 가지를 2초 창으로 번갈아(release 디버그 키 서명 · speed 컴파일, 3라운드 × 2회):
 *   로더 12개 — 로더 하나 그리기 원문 42~48µs · 배열 40~69µs · 브러시 재사용 18~23µs, UI 기록(DRAW_DURATION) 0.63~0.78 · 0.58~1.29 ·
 *   0.29~0.34ms, 할당 프레임당 약 348 · 284 · 2KB 이하, GC 2초에 4 · 2~3 · 0회 / 로더 1개 — 83~178 · 89~159 · 36~39µs, 약 30 · 26 · 2KB 이하.
 *   프레임 수는 세 가지가 같다(12개 85~90 · 1개 95~108 / 2초 — RenderThread 명령 8~10ms 가 정함)
 *   → 할당의 약 80% 가 브러시(로더 하나 · 한 프레임 24KB, 브러시 하나 약 370B), 점 객체는 약 5KB. 점 객체만 없애면 시간은 그대로
 * - debug 는 같은 측정이 로더 하나 140~680µs(5~14배) — HotSwan 재작성 아래에서는 Matrix 를 받는 코드가 'FALOAD on null' 로 실패해
 *   계산 · 그리기 클래스를 제외했다(ComposeHotReloadGuide)
 *
 * ## ParticleEmitterExampleUI (Canvas 기반 물리 파티클 시스템)
 * - 영감: https://github.com/PiotrPrus/ParticleEmitter (자체 구현은 외부 라이브러리 미사용)
 *
 * ### 핵심 개념
 * - 게임 루프: `LaunchedEffect(Unit) { while(true) { withFrameNanos { ... } } }`
 *   → frame 간 dt(초) 측정으로 프레임 레이트 변동에 무관한 일정한 체감 속도 보장
 * - 시간 기반 적분: v += g·dt, p += v·dt — 단순 Euler integration
 * - 중력: GRAVITY(폭죽 강함) / GRAVITY_LIGHT(별가루 약함)
 * - 공기 저항(drag): v *= (1 - DRAG·dt) — 별가루의 부드러운 감쇠
 * - 수명/페이드: life -= dt/maxLife, alpha = life — life ≤ 0이면 listIterator로 제거
 * - 입력: `pointerInput { detectTapGestures(onPress=...) }`로 탭 위치에서 emit
 *
 * ### Canvas vs Layout 트레이드오프
 * - Canvas: 모든 파티클 단일 DrawScope, drawCircle 반복 호출 — 측정/배치 비용 0
 *   → 수백~수천 파티클까지 부드럽게 동작 (선택)
 * - Layout(Box+offset Modifier): 파티클별 Composable — 100개만 넘어도 리컴포지션 비용 급증
 *   → 시각 효과에는 부적합. 디버그/접근성/개별 입력 처리에만 의미
 *
 * ## MonthPickerDialExampleUI (Airbnb ChromaDial — Month Picker)
 * - 출처: https://www.sinasamaki.com/made-in-compose-airbnb-month-picker-dial/
 *
 * ### 핵심 개념
 * - 폴라 좌표: `x = cx + r·cos(θ)`, `y = cy + r·sin(θ)`로 12개 월 라벨을 원주에 등간격 배치 (30° 단위)
 * - atan2(dy, dx): 중심→터치 벡터의 각도(-π~π)를 구해 드래그 방향 추적
 * - 각도 delta 누적: 이전 프레임과의 차이(±180° 경계 보정 포함)를 rotation에 더해 회전
 * - 스냅 애니메이션: 드래그 종료 시 `roundToInt() * 30f`로 가장 가까운 월로 `animateTo` + spring(MediumBouncy)
 * - 선택 동기화: `snapshotFlow { rotation.value }.collectLatest`로 회전 변화를 선택된 월 인덱스로 변환
 *
 * ### 제스처 패턴
 * - `detectDragGestures { onDragStart, onDrag, onDragEnd }`
 * - 원형 회전은 `Animatable<Float>` + `snapTo` (드래그 중) / `animateTo` (스냅)로 구현
 *
 * ## FreehandDrawingExampleUI (자유 곡선 드로잉 / 서명 캔버스)
 * - 영감: DrawBox Goes Multiplatform (Akshay Nandwana, https://ak1.io) — Android Weekly #733
 *   (원문은 CMP 드로잉 라이브러리 + MVI 재설계. 본 예제는 외부 라이브러리 없이 핵심 개념만 자체 구현)
 * - DrawBox 라이브러리: https://github.com/akshay2211/DrawBox
 *
 * - (2026-11-06 보강) 프레임 사이 중간점 — `PointerInputChange.historical`
 *   - MotionEvent 묶음(Batching): https://developer.android.com/reference/android/view/MotionEvent#batching
 *   - HistoricalChange: https://developer.android.com/reference/kotlin/androidx/compose/ui/input/pointer/HistoricalChange
 *   - PointerInputChange: https://developer.android.com/reference/kotlin/androidx/compose/ui/input/pointer/PointerInputChange
 *   - 제스처 기초(awaitEachGesture · awaitPointerEvent): https://developer.android.com/develop/ui/compose/touch-input/pointer-input/understand-gestures
 *
 * ### 핵심 개념
 * - 입력: `pointerInput { awaitEachGesture { awaitFirstDown() → awaitPointerEvent() 반복 } }`
 *   → 손가락이 닿은 곳에서 시작하고, 이벤트마다 `change.historical`(오래된 순) + `change.position` 을 점으로 누적,
 *     손 뗀 이벤트(`pressed == false`)의 위치까지 쌓은 뒤 확정. 순수 로직은 `FreehandInputLab.kt`(단위 테스트 `FreehandInputLabTest`)
 * - 렌더링: 점 리스트를 `Path.moveTo/lineTo` 로 잇고 `drawPath(style = Stroke(cap=Round, join=Round))`
 *   → 더 매끄럽게 하려면 인접 점의 중점으로 `quadraticBezierTo` 적용 가능
 * - 점이 1개뿐(탭)이면 `drawCircle` 로 점 표현
 *
 * ### 프레임 사이 중간점 (historical) — ui 1.12.1, opt-in 없음
 * - 시스템은 한 프레임 동안 쌓인 ACTION_MOVE 샘플을 MotionEvent 하나로 묶는다. Compose 는 마지막 샘플을 `position`,
 *   앞의 샘플을 `historical` 에 담고, historical 좌표도 HitPathTracker 에서 요소 로컬 좌표로 바꿔 준다(1.12.1 소스)
 * - position 만 쌓으면 프레임마다 점 하나 → 빠른 곡선이 다각형. 정 n각형과 원의 최대 거리 r(1 − cos(π/n))
 * - 원 재생: 240Hz 로 샘플링한 원 1바퀴(150ms, 샘플 37개)를 60Hz 프레임 9개로 묶어(`MotionEvent.addBatch`)
 *   창 루트 뷰에 `dispatchTouchEvent`. 반지름 288.75px(Pixel 4 API 30 에뮬) → position 만 10점 · 17.4px,
 *   historical 포함 37점 · 1.1px (debug 3회 · release 2회 동일)
 * - 합성 MotionEvent 함정: Compose 는 현재 위치를 `rawX/rawY`(screenToLocal)에서, historical 은 `getHistoricalX/Y` 에서 읽는다
 *   → 화면 좌표로 만든 뒤 `offsetLocation(-창 위치)` 로 창 좌표로 옮겨 루트 뷰에 넣어야 둘이 같은 좌표계가 된다
 * - 시스템 입력 경로 실측(UiAutomation.injectInputEvent 비동기, 240Hz, 반지름 250px, debug): 150ms 원 이벤트 9 · historical 35 ·
 *   주입 샘플 36개 전부 회수, position 만 33~34px vs 포함 0.97~0.98px. 프레임이 늦은 첫 실행은 한 이벤트에 18개(position 만 242px).
 *   600ms 원 이벤트 36 · historical 143, 1.5~2.1px vs 0.1px
 * - 입력 리샘플링(`ro.input.noresample` 미설정): position 중 150ms 원 9개 중 6~8개 · 600ms 원 36개 중 23~27개가 주입 샘플이 아닌 점 —
 *   모두 이웃한 두 샘플 사이 선분 위(보간). 실제 샘플은 historical 쪽에 있다
 * - `adb shell input swipe` 는 이동 이벤트가 300ms 에 5~14개로 듬성하고 historical 은 0~5 → 묶음 측정에는 쓰지 않는다
 *
 * ### detectDragGestures 로 그릴 때 빠지는 점 (이전 구현, API 30 에뮬 · adb tap/swipe)
 * - 획 시작: 단순 오버로드의 onDragStart 는 `slopTriggerChange.position`(foundation 1.12.1 소스) — 닿은 곳에서 35~53px(4회, 슬롭 기본값 8dp)
 * - 탭: 슬롭을 넘지 않아 onDragStart 가 불리지 않음 → 점이 남지 않음(3회) — 예전 문구 "점이 1개뿐이면 원" 은 탭에서 도달하지 않았다
 * - 획 끝: onDragEnd() 에 위치가 없어 손 뗀 위치가 쌓이지 않음 — 14~120px(adb swipe 의 듬성한 이동 이벤트 기준)
 *
 * ### 다음 위치 예측 — androidx.input:input-motionprediction 1.0.1 (2026-11-18 보강, #171 ②)
 * - 라이브러리: https://developer.android.com/jetpack/androidx/releases/input
 * - MotionEventPredictor: https://developer.android.com/reference/androidx/input/motionprediction/MotionEventPredictor
 * - 시스템 MotionPredictor(API 34): https://developer.android.com/reference/android/view/MotionPredictor
 * - 쓰는 법: `MotionEventPredictor.newInstance(view)` 하나를 두고 모든 MotionEvent(DOWN · MOVE · UP)를 `record` —
 *   Compose 에서는 `PointerEvent.motionEvent`(ui 1.12.1 공개, opt-in 없음, 디스패치 동안만 유효) / DOWN 은 awaitFirstDown 뒤 `currentEvent`.
 *   이벤트마다 `predict()` 한 MotionEvent(가장 먼 점 = 마지막 샘플, 앞은 history)를 획에 넣지 않고 그 프레임에만 덧그린 뒤 `recycle()`.
 *   예측 좌표는 기록한 이벤트와 같은 좌표계(getX)라 이 이벤트의 getX ↔ change.position 차이로 캔버스 좌표로 옮긴다
 * - 누가 예측하나(1.0.1 소스): API 34+ 는 이벤트의 (deviceId, source)로 `MotionPredictor.isPredictionAvailable` 이 true 일 때만
 *   시스템 예측기, 아니면 라이브러리 칼만 필터 — Pixel Tablet API 35 에뮬의 손가락(터치스크린)은 미지원 → 칼만. 34 미만은 늘 칼만
 * - 얼마나 앞을 보나: `min(32ms, 지금 − 마지막 이벤트 + 가장 빠른 프레임 시간)`. 칼만은 보고 주기 단위로 샘플을 만들되
 *   신뢰도 = 속도 계수 × (1 − 흔들림 계수)만큼만 — 흔들림(가속도 변화)이 상한 0.2 를 넘으면 0 → `predict()` 가 null
 * - 실측(재생 곡선 — 예측한 시각의 곡선 위 위치를 식으로 계산해 예측점 · '예측 없음(지금 점)'과의 거리, 3회씩 같은 값, debug = release):
 *   Pixel Tablet API 35 에뮬 — 원 150ms 이벤트 10 중 예측 0(흔들림) · 원 600ms 37 중 34 · 평균 32.8ms 앞 · 5.5px(최대 11.0) vs 71.7px ·
 *   직선 300ms 19 중 15 · 31.3ms · 3.0px(최대 12.4) vs 204.7px / Pixel 4 API 30 에뮬 — 원 600ms 34 · 32.6ms · 7.5px vs 98.1px ·
 *   직선 16 · 32.1ms · 1.4px vs 85.0px(폰이라 곡선 크기가 다름). 원 600ms 재생 중 캡처에서 주황 점선이 획 끝에서 원을 따라 앞으로 뻗는다
 * - `adb shell input swipe` 는 간격이 고르지 않아 55 이벤트 중 13 만 예측(나머지 null) — 실제 손 입력의 예측률은 기기에서 볼 것
 * - 원 150ms 재생의 historical 측정은 그대로: 반지름 210px(태블릿) position 만 10점 12.7px · 포함 37점 0.8px = r(1 − cos(π/n))
 *
 * ### MVI 단방향 상태 흐름 (DrawBox 아키텍처 차용)
 * - `DrawIntent`(StartStroke/Drag/EndStroke/Undo/Redo/Clear/SetColor/SetWidth) sealed interface
 * - 순수 `reduce(state, intent): DrawBoxState` 리듀서 — 부수효과 없이 다음 상태만 계산
 * - 상태 불변(immutable List) → Undo/Redo 는 strokes ↔ redoStack 리스트 이동만으로 안전하게 구현
 * - 새 스트로크 확정(EndStroke) 시 redoStack 무효화(표준 undo/redo 시맨틱)
 *
 * ### PNG 내보내기 (개념)
 * - `rememberGraphicsLayer()` + `drawWithContent { layer.record { drawContent() }; drawLayer(layer) }`
 * - 저장: `layer.toImageBitmap().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, out)`
 *
 * ## WaveformCanvasExampleUI (실시간 파형 렌더러 — ECG/PPG)
 * - Compose 단계별 상태 읽기: https://developer.android.com/develop/ui/compose/performance/bestpractices#defer-reads
 * - withFrameNanos: https://developer.android.com/reference/kotlin/androidx/compose/runtime/package-summary#withFrameNanos(kotlin.Function1)
 * - ECG 파형(PQRST 복합파) 개요: https://en.wikipedia.org/wiki/Electrocardiography#Theory
 * - PPG(광용적맥파) 개요: https://en.wikipedia.org/wiki/Photoplethysmogram
 *   (신호는 실제 센서 데이터가 아니라 가우시안 합으로 합성한 시뮬레이션. 외부 라이브러리 미사용)
 *
 * ### 고정 샘플레이트 ↔ 가변 프레임레이트 분리
 * - 센서는 250Hz 로 일정하게, 화면은 60/90/120Hz 로 제각각 → "프레임당 1샘플"로 밀면 기기마다 시간축이 달라짐
 * - `carry += dt * SAMPLE_RATE` → `count = carry.toInt()` → `carry -= count` (소수부 이월)
 *   60fps·250Hz 면 프레임당 4.16 샘플 → 4개 넣고 0.16 은 다음 프레임으로
 * - `dt` 가 비정상적으로 크면(백그라운드 복귀 등) 해당 프레임은 폐기, 밀린 샘플은 상한(MAX_SAMPLES_PER_FRAME)으로 절단
 *
 * ### 링 버퍼(FloatArray + head 순환)
 * - `samples[head] = v; head = (head + 1) % capacity` — 쓰기 O(1), 프레임당 할당 0
 * - 스냅샷 리스트(mutableStateListOf)를 쓰지 않는 이유: 초당 250회 스냅샷 쓰기가 발생하지만
 *   화면은 프레임당 1회만 갱신하면 되므로, 갱신 신호는 head 인덱스 상태 하나로 충분
 * - Path 도 `remember { Path() }` 로 재사용하고 매 드로우 `reset()`
 *
 * ### 드로우 단계 상태 읽기 (defer reads)
 * - `Canvas { }` 의 람다 안에서 상태를 읽으면 드로우 단계 구독이 되어 **리컴포지션 없이 재드로우만** 무효화
 * - 같은 상태를 컴포저블 본문에서 읽으면 프레임마다 컴포지션 전체가 재실행 → 예제에서 카운터로 실측 대조
 * - 화면에 띄우는 지표 텍스트는 0.5초 주기로만 갱신(매 프레임 갱신 시 텍스트 한 줄이 캔버스보다 비쌀 수 있음)
 * - 상태 소유자(WaveformController)를 LazyColumn 아이템이 아닌 최상위 컴포저블에 두어, 스크롤로 카드가 폐기돼도 신호 연속성 유지
 *
 * ### 다시 기록하는 범위 — graphicsLayer() 가 경계 (4번 카드, #182)
 * - 원문(Arda Kazancı, Android Weekly #753 — ADS 'Elevate your apps with the latest graphics features' 정리)의
 *   'Three graphics performance rules from Perfetto traces' 3번 "Wrap per-frame draw animations in Modifier.graphicsLayer()":
 *   https://ardakazanci.com/posts/new-graphics-features-in-jetpack-compose-and-android/
 *   세션: https://developer.android.com/events/dev-summit/talks/elevate-your-apps-with-the-latest-graphics-features-in-jetpack-compose-and-android
 *   (원문의 '~0.2 ms' 는 기기 · 측정 방법이 적혀 있지 않다 → 카드가 FrameMetrics DRAW_DURATION 으로 직접 잰다)
 * - 근거(ui 1.12.1 소스): DrawModifierNode.invalidateDraw → requireCoordinator(Nodes.Any).invalidateLayer() —
 *   레이어가 없으면 wrappedBy 로 올라가 처음 만나는 레이어를 invalidate, 끝까지 없으면 owner.invalidateRootLayer()
 *   (RootMeasurePolicy 가 루트 자식을 placeRelativeWithLayer 로 놓아 화면 콘텐츠 전체가 레이어 하나)
 * - 레이어를 만드는 것: graphicsLayer · clip(shape)(= graphicsLayer(shape, clip = true)) · 그림자 있는 Surface/Card ·
 *   verticalScroll 콘텐츠 · LazyColumn 아이템(LazyListMeasuredItem 이 항상 placeWithLayer) → 이 화면은 카드에서 멈춘다
 * - 다시 기록되는 레이어 안의 자식 레이어는 더럽지 않으면 기록을 재사용(GraphicsLayerOwnerLayer.updateDisplayList 는 isDirty 일 때만)
 * - graphicsLayer 는 LayoutModifierNode — 자기 '뒤' 노드들을 레이어에 담는다 → drawBehind 앞에 둬야 경계(뒤에 두면 레이어 없음과 같다)
 * - 실측(2초 창 × 변형 4 × 이웃 타일 1 · 400개, 판정 8/8 기대와 같음 — 레이어 없음 · 뒤: 레이어 없는 이웃이 프레임마다 다시 기록,
 *   graphicsLayer() 앞 · clip() 앞: 0회, 자기 레이어가 있는 이웃: 늘 0회):
 *   Pixel 4 API 30 에뮬 release 그리기 중앙값 타일 1개 0.235~0.297 → 0.051~0.052ms · 400개 0.375 → 0.063ms,
 *   debug 0.423 → 0.152ms · 0.536 → 0.151ms / Pixel Tablet API 35 에뮬(약 30fps) release 0.287 → 0.064ms · 0.421 → 0.061ms.
 *   타일 1개로도 차이가 큰 것은 같은 카드의 글 · 칩까지 다시 기록되기 때문
 * - 측정 설계: 이웃 횟수는 그리기 람다가 올리는 평범한 필드(상태 쓰기는 다시 무효화를 부른다), 결과는 네 창이 끝난 뒤 한 번에
 *   (창 사이에 표가 자라면 뒤 변형일수록 다시 기록할 내용이 늘어난다), 창 시작 · 끝은 메인 Handler 메시지(#177 과 같은 이유),
 *   창 동안 카드를 건드리면 그 창은 판정하지 않는다. 결과는 화면 최상위 상태(카드가 스크롤로 폐기돼도 남는다)
 *
 * ### 렌더 모드
 * - Sweep(환자 모니터): 버퍼 인덱스 = 화면 x 좌표. 커서 앞 GAP 구간만 비워 '지우개' 표현 → 이동 비용 0
 * - Scroll(오실로스코프): 나이(age) 순으로 이어 최신 샘플을 오른쪽 끝에 배치 → 시간 순서가 직관적
 * - 둘 다 같은 버퍼를 읽으며, 차이는 "인덱스로 읽느냐 / 나이로 읽느냐"뿐
 *
 * ### 신호 합성
 * - 한 박동 내 위치 phase(0~1)를 입력으로 받는 순수 함수 — 가우시안 `amp·exp(-½((p-c)/w)²)` 의 합
 * - ECG: P(0.18) · Q(0.30) · R(0.33 스파이크) · S(0.37) · T(0.56)
 * - PPG: 수축기 피크(0.26) + 중복맥(dicrotic notch) 봉우리(0.50)
 * - phase 를 `phase += (1/SAMPLE_RATE)/(60/bpm)` 로 누적 → BPM 을 바꿔도 파형 불연속 없음
 *   (`t % period` 방식은 주기가 바뀌는 순간 위상이 튄다)
 *
 * ## MotionBlurExampleUI (스피닝 휠 모션 블러)
 * - 출처: https://proandroiddev.com/motion-blur-for-a-spinning-wheel-in-jetpack-compose-368c1647224d
 *
 * ### 핵심 개념
 * - Ghost Frames 기법: 동일 휠을 여러 각도로 반투명 겹쳐 그려 모션 블러 흉내 (`withTransform { rotate(...) }` + alpha 감쇠) — API 레벨 제한 없음
 * - BlurMaskFilter: `Paint.asFrameworkPaint().maskFilter = BlurMaskFilter(radius, Blur.NORMAL/SOLID/INNER/OUTER)`로 Paint 레벨 블러
 * - RenderEffect(API 31+): `Modifier.graphicsLayer { renderEffect = BlurEffect(radiusX, radiusY=0f) }`로 GPU 가속 축 방향 블러
 * - 속도 연동: 각속도(angularVelocity)에 비례해 블러 반경·고스트 개수를 동적 조절 → 빠르게 회전할수록 강한 블러
 *
 * ## CanvasShapesExampleUI (Canvas 도형·애니메이션 기초)
 * - 출처: https://proandroiddev.com/compose-canvas-understanding-shapes-and-animations-for-beginners-255653149393
 *
 * ### 핵심 개념
 * - DrawScope 기본 도형: drawCircle/drawRect/drawRoundRect/drawLine/drawArc/drawPath, dp.toPx() 변환 필수
 * - Brush 그라디언트: linearGradient/radialGradient/sweepGradient
 * - Transform: rotate/scale/translate + withTransform 조합, BlendMode·alpha로 겹침 효과 제어
 * - 애니메이션 결합: rememberInfiniteTransition/animateFloatAsState, 복잡한 Path는 drawWithCache로 캐싱 최적화
 *
 * ## DialComponentExampleUI (Canvas 기반 다이얼/원형 슬라이더)
 * - 출처: https://www.sinasamaki.com/how-to-create-dials-in-jetpack-compose/
 *   (원본은 ChromaDial 라이브러리 소개, 본 예제는 외부 라이브러리 없이 Canvas로 직접 구현)
 *
 * ### 핵심 개념
 * - 각도 ↔ 좌표 변환: `x = cx + r·cos(θ)`, `y = cy + r·sin(θ)` (12시 방향 기준 θ = degree - 90)
 * - 터치 → 각도: `atan2(dy, dx)`로 계산 후 `(degrees + 90 + 360) % 360` 보정
 * - startDegrees/sweepDegrees로 범위 제한(예: 270도 부채꼴), sweepDegrees > 360이면 멀티턴 다이얼
 * - interval 스냅: 0=스무스, N이면 가장 가까운 N배수로 반올림 스냅
 *
 * ## RibbonModifierExampleUI (컴포저블을 감아 도는 리본 Modifier)
 * - 출처(텍스트판, 전체 코드 수록): https://www.sinasamaki.com/wrapping-a-fancy-ribbon-around-any-jetpack-composable/
 * - 출처(영상, Android Weekly #747): https://youtu.be/CTA2QgIjrW0
 * - PathMeasure: https://developer.android.com/reference/kotlin/androidx/compose/ui/graphics/PathMeasure
 * - PathEffect(dashPathEffect / chainPathEffect): https://developer.android.com/reference/kotlin/androidx/compose/ui/graphics/PathEffect
 * - AOSP DashPathEffect 네이티브 생성자(count & ~1): https://android.googlesource.com/platform/frameworks/base/+/refs/heads/main/libs/hwui/jni/PathEffect.cpp
 *   (외부 라이브러리 없음. 경로 계산·Modifier 는 RibbonPath.kt, 순수 계산은 단위 테스트 RibbonPathTest)
 *
 * ### 경로와 구간
 * - 원의 중심을 내용의 왼쪽 끝 가운데 → 오른쪽 끝 가운데로 등속 이동하며 둘레의 점 1001개를 lineTo — 중심 이동 + 회전 = 트로코이드
 * - 반지름 = 높이/2 + 선 굵기: 앞뒤가 바뀌는 원의 꼭대기·바닥이 내용 밖에 있어 이음매가 안 보인다(높이 × 0.3 이면 버튼 면 위에서 끊긴다)
 * - `PathMeasure.getTangent(거리).y` 부호가 바뀌는 곳마다 구간 길이를 모은다 — 원문은 500 등분, 경계는 표본 간격 단위(40 등분이면 최장 220 / 최단 147px 로 흔들림)
 * - 반 바퀴끼리는 대칭이라 길이가 같다(속도² = v² + r² − 2vr·sinθ 를 반 바퀴씩 적분하면 같음). 4분의 1 바퀴는 원이 진행 방향을 거스르는 쪽이 짧다
 * - 원문 각도 범위 [startAngle, 360·(loops − 0.5) − startAngle] 는 기본값(7, −90°)에서 −90° ~ 2430° = 7바퀴. 시작 각을 바꾸면 바퀴 수도 바뀌어 예제는 시작 각 + 바퀴 수로 나눴다
 * - Compose `Path` 의 moveTo·lineTo 는 (x, y) 만 받는다 — 원문 전체 코드의 moveTo(Offset) 는 확장 함수가 따로 필요하다
 *
 * ### 깊이 — 같은 경로를 두 번
 * - `drawWithCache { onDrawWithContent { 뒤 · drawContent() · 앞 } }` — ribbon 이 background 보다 바깥(앞)이어야 배경이 drawContent() 에 들어간다
 *   (background → ribbon 순서면 뒤 구간이 배경 위, 글자 아래에 보인다)
 * - 뒤 = `dashPathEffect(구간 배열)`(짝수 칸), 앞 = `dashPathEffect(구간 배열, phase = 첫 구간)` — phase 는 패턴 전체를 미는 것이라
 *   "홀수 칸만"이 되려면 모든 구간 길이가 첫 구간과 같아야 한다. 기본 시작 각(−90°, 바닥)은 첫 구간도 반 바퀴라 맞는다
 * - 시작 각을 옮기면 첫 구간이 짧아져 앞 그리기가 어긋난다 — 전체 길이 대비 앞 어긋남 −90° 0.8%(표본 오차) · −45° 25% · 0° 49% · 45° 72%(Pixel 4 API 30 에뮬레이터, 화면 값)
 * - 구간이 홀수 개면 Android 네이티브가 마지막 칸을 버리고(`count & ~1`) 패턴을 처음부터 되풀이 → 뒤 그리기 꼬리도 어긋난다(45° 에서 4%)
 * - 구간 길이가 다를 수 있으면 `PathMeasure.getSegment(start, end, dst, startWithMoveTo = true)` 로 짝수·홀수 구간을 각각 다른 Path 에 담는다 — 어긋남 0
 * - intervals 가 2개 미만이면 `DashPathEffect` 생성자가 `ArrayIndexOutOfBoundsException`(반 바퀴 미만 = 구간 1개) — 원문 loops: Int ≥ 1 이면 안 걸리지만 0 이면 걸린다
 *
 * ### 진행률 — chainPathEffect
 * - `chainPathEffect(outer, inner)` = outer(inner(path)), inner 가 먼저. 원문은 inner = `[길이 × p, 길이]` 진행률 대시, outer = 깊이 대시
 * - 뒤집으면 깊이 대시가 구간마다 따로 된 윤곽선을 만들고 진행률 대시가 윤곽선마다 처음부터 다시 잰다 → 6% 에서 모든 구간이 동시에 조금씩, 구간 하나(5바퀴면 10%)를 넘으면 리본 전체
 * - 진행률이 0 이면 그리지 않는다(원문 `if (progress > 0f)`)
 *
 * ### drawWithCache 캐시와 진행률 전달
 * - `DrawWithCacheElement.equals` 는 블록 람다를 참조(===)로 비교하고, 바뀌면 `update` → block setter → `invalidateDrawCache()`
 * - 원문 `ribbon(progress: Float)` 에 애니메이션 값을 넘기면 프레임마다 리컴포즈 → Modifier 재생성 → 캐시를 버리고 경로·접선을 다시 계산
 *   (1.6초 재생, Pixel 4 API 30 에뮬레이터: release 리컴포지션 = 캐시 생성 = 그리기 88~95회 · debug 16~24회, 소프트웨어 렌더링 + HotSwan)
 * - `progress: () -> Float` 를 onDrawWithContent 안에서 읽으면 리컴포지션 0 · 캐시 생성 0, 다시 그리기만(debug·release 동일)
 * - 크기가 바뀌면(onMeasureResultChanged) 캐시는 어차피 다시 만든다. 호출부가 다른 이유로 리컴포즈돼도 다시 만들어진다 — 파라미터 비교까지 하려면 Modifier.Node 로 직접 구현
 */
