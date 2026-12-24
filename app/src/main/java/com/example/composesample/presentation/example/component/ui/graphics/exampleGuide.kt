package com.example.composesample.presentation.example.component.ui.graphics

/**
 * Graphics 예제 참고 자료
 *
 * ## NewShadowApiExampleUI (dropShadow / innerShadow — Compose 1.9+)
 * - 공식 문서(Add shadows in Compose): https://developer.android.com/develop/ui/compose/graphics/draw/shadows
 * - API 레퍼런스(androidx.compose.ui.draw): https://developer.android.com/reference/kotlin/androidx/compose/ui/draw/package-summary
 *
 * ### 핵심 개념
 * - `Modifier.dropShadow(shape, Shadow)` / `Modifier.innerShadow(shape, Shadow)` — 프로젝트가 해석하는 ui 1.11.4 바이트코드에서 확인, opt-in 불필요
 * - `Shadow(radius, color 또는 brush, spread, offset: DpOffset, alpha, blendMode)` 하나로 모든 속성을 지정한다
 *   (값을 람다로 주는 블록 오버로드 `dropShadow(shape) { … }` / `innerShadow(shape) { … }` 도 있다 — DropShadowScope/InnerShadowScope)
 * - 순서가 곧 그리는 순서: dropShadow → background(도형 뒤에 깔림) / background → innerShadow(배경 위, 안쪽 가장자리)
 * - `Modifier.shadow(elevation)` 은 시스템 광원 기준 플랫폼 그림자라 spread·offset·blendMode 를 줄 수 없다 → 기본 비교 카드에서 대조
 * - 여러 번 체이닝 가능(먼저 쓴 그림자가 아래에 깔림) → 레이어드 그림자 / brush → 그라디언트 그림자 / 밝은 색 + 큰 radius·spread → 글로우
 * - 뉴모피즘: 배경색 기준 밝은(좌상)·어두운(우하) 그림자 한 쌍 — 바깥(dropShadow ×2)은 볼록, 안쪽(innerShadow ×2)은 오목
 * - 2026-09-15 재작성: 이전 버전은 제목과 달리 11개 카드 모두 `Modifier.shadow()`/`drawBehind` 로 구현돼 새 API 호출이 0건이었다
 *   → 새 API 로 바꾸고 중복 카드(글로우·컬러·방향·키보드 버튼)를 흡수해 7개 카드로 정리
  *
 * ## Dialog Background Blur (다이얼로그 배경 블러)
 * - 창 블러 문서(setBackgroundBlurRadius·FLAG_BLUR_BEHIND, RenderEffect 와의 차이): https://source.android.com/docs/core/display/window-blurs#app-developers
 * - API: https://developer.android.com/reference/android/view/Window#setBackgroundBlurRadius(int)
 * 핵심 개념:
 * - "블러"는 서로 다른 세 가지를 가리킨다 — ① `Modifier.blur`(그 컴포저블이 그린 내용, API 31+ 이며 하위에서는 조용히 무시)
 *   ② `Window.setBackgroundBlurRadius`(내 윈도우의 배경 영역, API 31+) ③ `LayoutParams.blurBehindRadius` +
 *   `FLAG_BLUR_BEHIND`(내 윈도우 **뒤의 다른 윈도우**, API 31+). 다이얼로그 뒤를 흐리게 하는 것은 ③이다
 * - Compose `Dialog` 의 윈도우는 `(LocalView.current.parent as? DialogWindowProvider)?.window` 로 얻는다
 *   (`DialogWindowProvider` 는 compose-ui 의 공개 인터페이스). null 체크 필수 — Compose 구현 구조에 기대는 캐스팅이다
 * - **지원 여부는 두 겹이다**: `SDK_INT >= 31` 만으로 부족하고 `WindowManager.isCrossWindowBlurEnabled()` 가 true 여야 한다.
 *   이 값은 런타임에 바뀌므로 `addCrossWindowBlurEnabledListener(Consumer<Boolean>)` 로 구독한다
 *   (배터리 세이버 · 개발자 옵션 · 저사양 기기에서 실제로 꺼진다)
 * - `blurBehindRadius` 만 넣고 `FLAG_BLUR_BEHIND` 를 켜지 않으면 적용되지 않는다. 0 으로 되돌릴 때는 플래그도 함께 내린다
 * - ~~`setBackgroundBlurRadius` 는 윈도우 배경이 반투명이어야 보인다~~ → **(2026-12-02 정정) 틀린 말이었다.** 플랫폼
 *   DecorView.updateBackgroundBlurRadius 는 `mCrossWindowBlurEnabled && mWindow.isTranslucent()` 만 보고, Compose 다이얼로그 테마
 *   (DialogWindowTheme · FloatingDialogWindowTheme)가 `windowIsTranslucent = true` 다. 창 배경이 #00000000 이어도 배경 블러가 걸린다
 *   (Pixel 8 API 36 에뮬 실측, #189). 9/14 에는 블러가 꺼진 A72 에서 확인 없이 적었다
 * - **실기기 실측(SM-A725F / Android 13, API 33)**: `crossWindowBlurEnabled = false` — API 31+ 기기인데도 시스템이 꺼 뒀다.
 *   `blurBehindRadius=40` · `dimAmount=0.4` · `FLAG_BLUR_BEHIND`/`FLAG_DIM_BEHIND` 가 모두 정상 set 되고 되읽기까지 성공하지만
 *   화면에는 블러가 나오지 않는다 → **"코드는 성공하고 그림만 없다"** 의 실례
 * - 하위(minSdk 24) 폴백: `rememberGraphicsLayer()` 로 배경을 기록(`layer.record { drawContent() }`)한 뒤
 *   `toImageBitmap()` 으로 꺼내 다운스케일 + 박스 블러 2패스를 돌린다. 비용은 픽셀 수에 비례하므로 **반지름보다 축소 배율이 지배적**이다
 * - ⚠️ **그려지지 않은 레이어는 캡처할 수 없다**: `GraphicsLayer` 의 크기는 draw 패스의 `record` 에서 정해지므로,
 *   한 번도 그려지지 않았으면 `size = 0x0` 이고 `toImageBitmap()` 이 `IllegalArgumentException("width & height must be > 0")`
 *   으로 터진다. 계측 테스트(잠금 화면 뒤라 draw 패스가 없는 상태)에서 이 예외를 그대로 확인했다 → 캡처 전에 size 확인 필요
 * - 캡처 폴백의 본질적 한계: **정지 화면**이다(뒤 콘텐츠가 움직여도 갱신되지 않고, 다른 앱의 창은 애초에 캡처 불가).
 *   크로스 윈도우 블러가 플랫폼 API 로 제공되는 이유가 여기에 있다
 * - ⚠️ **(2026-11-18 수정) 폴백의 '캡처 + 블러' 는 API 28 이상에서 앱을 끝냈다**(API 30 에뮬 debug · release 재현, 언제부터인지는 확인 안 함):
 *   ① API 28+ 의 `toImageBitmap()` 은 ui-graphics 1.12.1 `LayerSnapshotV28` = `Bitmap.createBitmap(Picture)` 라 **HARDWARE 비트맵**이고,
 *   `scale()` 사본도 HARDWARE 로 남아(플랫폼 createBitmap 이 끝에 `copy(HARDWARE)`) `getPixels` 가 IllegalStateException
 *   ② 축소 배율 1 이면 `scale()` 이 불변 원본을 그대로 돌려줘(같은 크기 · 불변이면 source 반환) `setPixels` 도 IllegalStateException.
 *   → ARGB_8888 사본을 만들고 결과는 새 가변 비트맵에 쓴다. 9/14 추가 때 계측 테스트는 '그려지지 않은 레이어' 실패 경로만 확인했다(위 항목)
 * - 비용(API 30 에뮬, 904×303 캡처, 반지름 6, 총 시간): release(JIT) 축소 8 7~21ms · 축소 1 16~36ms. 픽셀 루프는
 *   `Dispatchers.Default` 에서 돌리고, 계산 object(SoftwareBlur)는 HotSwan 에서 뺐다 — 재작성 아래 debug 는 축소 8 약 170ms ·
 *   축소 1 약 9초였고 제외 뒤 16~82ms · 20~29ms. 이 크기에선 캡처 · 사본 비용이 커서 축소 배율의 효과가 총 시간에 작게 보인다
 *
 * ### Compose 1.13 `DialogProperties` · `PopupProperties` 블러 (#189, 2026-12-02 — 7~9번 카드)
 * - 출처: Compose November '26 릴리스 블로그(2026-11-18) https://developer.android.com/blog/posts/jetpack-compose-november-2026-release
 *   · API: https://developer.android.com/reference/kotlin/androidx/compose/ui/window/DialogProperties
 *   · ui-android 1.13.0 sources AndroidDialog.android.kt(DialogProperties 190~193 · updateParameters 813~853 · DialogApi31Impl ·
 *   WindowBackgroundShapeDrawable) · AndroidPopup.android.kt(PopupProperties 173~174 · updateParameters · PopupApi31Impl · setScrimAlpha)
 *   · AndroidWindowInfo.android.kt(`WindowInfo.isCrossWindowBlurEnabled` · CrossWindowBlur) · 대조 1.12.1 sources(AndroidDialog 553)
 *   · AOSP android-16.0.0_r1 core/java/com/android/internal/policy/DecorView.java(updateBackgroundBlurCorners · updateBackgroundBlurRadius · getBackground)
 * - 네 인자: `blurBehindRadius: Dp`(뒤 화면 전체) · `backgroundBlurRadius: Dp`(창 영역 안) · `scrimAlpha: Float`(dim) ·
 *   `windowShape: Shape?`(창 배경 outline → 배경 블러 모서리). 기본값은 `Dp.Unspecified` · `Float.NaN` · null, opt-in 없음.
 *   **단위가 dp**(roundToPx) — 3번 카드의 손 코드는 px. 420dpi 에서 12dp = 32px, 16dp = 42px, 24dp = 63px
 * - 1.13 구현(updateParameters): API 31+ 면 Specified 인 값만 `FLAG_BLUR_BEHIND` + `attributes.blurBehindRadius`(0 이하면 플래그만 내림) ·
 *   `setBackgroundBlurRadius`, scrimAlpha 가 NaN 이 아니면 `setDimAmount`. **isCrossWindowBlurEnabled 는 보지 않고 대체도 없다**
 * - `LocalWindowInfo.current.isCrossWindowBlurEnabled`(1.13 확장 속성) — 처음 읽을 때 리스너를 달고 바로 현재 값을 넣는 상태라
 *   켜고 끄면 읽은 곳이 다시 그려진다. API 31 미만 · LazyWindowInfo 가 아닌 WindowInfo 는 늘 false
 * - **실측(Pixel 8 API 36 에뮬 debug, 1080×2400 · 420dpi — 창 값은 열린 창에서 앱이 되읽음 · dumpsys window 와 같음,
 *   화면은 screencap 의 FIND_EDGES 평균 '선명도')**:
 *   ① 기본(12 · 30dp · 0.3 · 둥근 24dp): blurBehindRadius 32 · fl=DIM_BEHIND BLUR_BEHIND · dim 0.30 · 창 = 카드 788×1083 ·
 *   블러 모서리 63px. 다이얼로그 밖 선명도 15.11 → 1.08
 *   ② **Unspecified 는 '안 건드림'**: 연 채로 blurBehindRadius 를 Unspecified 로 바꾸면 32px · 플래그가 남고 화면도 1.08 그대로.
 *   `0.dp` 는 플래그를 내려 12.26(dim 만). scrimAlpha 를 NaN 으로 돌려도 dim 0.30 이 남고 테마 기본 0.60 으로 안 돌아간다
 *   ③ **windowShape 는 왼쪽 위 x 반경 하나**(WindowBackgroundShapeDrawable: Rounded → setRoundRect(bounds, topLeft.x),
 *   Generic → API 30+ setPath) + DecorView 는 MODE_ROUND_RECT 일 때만 그 반경을 블러 모서리로 쓴다(경로면 0).
 *   '왼쪽 위만 0'(0 · 84 · 84 · 84px) → 블러 모서리 0 이라 나머지 세 모서리 밖이 네모로 흐려지고, CutCornerShape → 직사각형 블러라
 *   잘린 삼각형까지 흐려진다(뒤 블러 0.dp 로 두고 확대 캡처)
 *   ④ **블러 영역은 카드가 아니라 창**: usePlatformDefaultWidth = false 면 창 1080×1083 ↔ 카드 788×1083 — 화면 폭 띠가 흐려지고
 *   (띠 2.20 · 창 위 8.75) windowShape 모서리는 화면 가장자리에 생긴다. true(기본)면 창 = 카드
 *   ⑤ windowShape = null 이면 창 배경 #00000000(setBackgroundDrawableResource(transparent)) 인데도 배경 블러가 걸린다(띠 2.09)
 *   ⑥ **손으로 깐 창 배경은 덮인다**: 1.12.1 은 창 배경을 DialogWrapper init 에서 한 번만 투명으로 깔았지만 1.13 은 updateParameters
 *   (Dialog 호출부 SideEffect 마다)에서 `setWindowBackgroundShape` 를 부른다. 3번 카드가 내용의 DisposableEffect 에서 깐 흰 70 배경은
 *   화면에 없다 — 창 띠 픽셀 177 = 창 위 178(dim 0.3 만), 흰 70 이 남았다면 약 199. 3번 다이얼로그에 '창 배경' 되읽기 줄을 넣었다
 *   ⑦ **블러를 끄면**(`settings put global disable_window_blurs 1` — API 36 셸의 `wm disable-blur 1` 은 SecurityException
 *   "Package android does not belong to 2000"): isCrossWindowBlurEnabled false 가 카드에 바로 반영. 'scrim 0.1 고정' 다이얼로그도
 *   42px · FLAG_BLUR_BEHIND · dim 0.10 이 **그대로 들어가지만** 뒤가 선명(6.97 → 6.67), 밝기 228.7 → 206.3 뿐. '블러 여부로 고름'
 *   (`if (blurOn) 0.1f else 0.6f`)은 dim 0.60 · 밝기 91.5. 연 채로 다시 켜면 dim 0.10 으로 따라 바뀌고 블러가 나타난다(1.03)
 * - PopupProperties(blurBehindRadius · scrimAlpha): Popup 은 갱신마다 `params.flags` 를 properties 에서 새로 만들고 scrim 0 이하면
 *   FLAG_DIM_BEHIND 를 내린다 → **Dialog 와 반대로 Unspecified · NaN 이면 풀린다**. 실측(9번 카드 Popup, 12dp · 0.3 으로 열기):
 *   blurBehindRadius 32 · fl=DIM_BEHIND BLUR_BEHIND · 선명도 12.90 → 1.07 → 연 채로 Unspecified 면 fl 에서 BLUR_BEHIND 가 빠지고
 *   (반경 필드 32 는 남음) 10.58, NaN 이면 DIM_BEHIND 도 빠져 밝기 163.7 → 234.5(닫힌 화면과 같음)
 *
 * ## Mesh Gradient (MeshGradientPainter — Compose 1.12 신규, 1.13 렌더러 다시 재기 #196)
 * - 공식 문서(Mesh gradients): https://developer.android.com/develop/ui/compose/graphics/draw/mesh-gradient
 * - 릴리스 노트(compose-ui 1.12.0-alpha02 Modifier 도입 → alpha03 Painter 로 교체): https://developer.android.com/jetpack/androidx/releases/compose-ui
 * - 하드웨어 가속 지원표(drawVertices = API 29): https://developer.android.com/develop/ui/views/graphics/hardware-accel
 * - 1.13.1 렌더러 소스(ui-graphics-android-1.13.1-sources.jar — MeshGradientRenderer.android.kt · MeshGradientRendererV34Impl ·
 *   BaseShaderMeshGradientRenderer · MeshGradientTessellation): https://dl.google.com/android/maven2/androidx/compose/ui/ui-graphics-android/1.13.1/
 * - 창 없이 GPU 로 그리기(HardwareRenderer · RenderNode, API 29): https://developer.android.com/reference/android/graphics/HardwareRenderer
 *
 * ### 1.13 에서 렌더러가 둘로 갈렸다 (#196 — 1.13.1 소스 + Pixel_8_API_36 에뮬 debug · release 실측)
 * - `MeshGradientRenderer()` 는 API 34+ 면 `MeshGradientRendererV34Impl`(Mesh 셰이더), 아니면 `MeshGradientRendererImpl`(drawVertices).
 *   V34 렌더러는 `drawFallbackIfNeeded` 에서 `nativeCanvas.isHardwareAccelerated` 가 false 면 drawVertices 렌더러로 그린다
 *   → **화면(하드웨어 가속)과 Canvas(bitmap)(소프트웨어)가 API 34+ 에서 다른 렌더러**. 1.12.1 은 둘 다 drawVertices 였다
 * - Mesh 셰이더: 패치마다 Mesh 하나, uniform 으로 네 꼭짓점 위치 · 베지어 오프셋 · 4×4 OkLab 색을 넣고 정점 셰이더가 위치,
 *   프래그먼트 셰이더가 **픽셀마다 OkLab → 선형 sRGB** 를 계산. `drawMesh(mesh, BlendMode.DST, paint)` 라 Paint 색을 쓰지 않는다
 *   → 화면 경로는 '검정 메시' 문제와 무관. 반면 drawVertices 렌더러는 1.13.1 에도 기본 `android.graphics.Paint()` 그대로
 * - 그래서 예제의 측정(판정 · 색 보간 · 추론 규칙 검증)이 전부 소프트웨어 비트맵에 그리던 것은 **API 34+ 에서 화면과 다른 렌더러를 쟀다**.
 *   측정을 두 경로로 나눔: 화면 경로 = RenderNode 에 기록(RecordingCanvas, isHardwareAccelerated = true) → HardwareRenderer →
 *   ImageReader → wrapHardwareBuffer → ARGB_8888 사본(MeshGradientGpuOffscreen.kt), 비트맵 경로 = 기존 소프트웨어 캔버스.
 *   호환 모드 자동 적용은 화면 경로 판정으로만(측정 중이면 API 34+ 는 끔 — Mesh 는 Paint 로 검어질 수 없다)
 * - 렌더러 서명: 꼭짓점이 4개뿐인 24px 띠의 OkLab 기대값과 최대 차이 **화면 1 · 비트맵 28**(0~255). drawVertices 는 꼭짓점에서만
 *   OkLab 값을 구하고 사이를 직선으로 잇는다. 256px 1×1 가운데 픽셀은 화면 #8C53A3 · 비트맵 #8C53A2 · lerp #8C53A2(차 0~1)
 * - 추론 규칙(MeshGradientConfig.inferBezierControlPointsIfRequired)은 두 렌더러가 공유하는 설정 단계 — 1.12.1 바이트코드에서 옮긴 식과 같다.
 *   240×200 자동 vs 계산값 직접 지정: 기본 배치 · 가운데 이동 · 직접 지정 혼합 3조건 모두 **화면 경로 · 비트맵 경로 차이 0**
 * - 호환 모드는 API 34+ 에서도 '먹는다' — 그 캔버스가 소프트웨어라 V34 렌더러가 drawVertices 로 되돌아가기 때문. 즉 켜면 화면 렌더러가 바뀐다.
 *   두 미리보기 칸 가운데 색 차이 1 이내. 소프트웨어 캔버스에서 drawMesh 를 부르는 일은 없다(#179: 비트맵 캔버스 drawMesh 는 RuntimeException)
 * - **API 34+ 생성자가 `MeshSpecification.make`(AGSL 컴파일)** — V34 렌더러의 프로퍼티 초기화. Painter 생성 평균 release 0.25~0.68ms ·
 *   debug 0.52ms(에뮬). rows · columns · hasBicubicColor 는 생성자 인자라 바꾸면 다시 만든다 → 격자 카드의 흔들기는 State 로 넘겨
 *   블록에서 읽게 바꿈(슬라이더가 Painter 를 다시 만들지 않고 9점 모두 다시 그려짐 확인)
 * - 화면 경로 첫 측정(HardwareRenderer 생성 · Mesh 준비)은 release 140~221ms · debug 138~568ms 라 컴포지션 안에서 재면 그만큼 화면이 멈췄다
 *   (첫 빌드 221ms 실측) → produceState + Dispatchers.Default. 색 보간 표본 · 추론 검증 버튼도 백그라운드로. 진입 중 Choreographer 건너뜀 0
 * - 분할 수(TargetPx 8 · 4~64)는 두 렌더러가 같은 식. 바뀌면 정점 · 색 버퍼를, Mesh 렌더러는 패치마다 Mesh 객체까지 새로 만든다.
 *   애니메이션 3×3 은 초당 5~11번 바뀜(앱 거울 식 MeshGradientLab.subdivisions — 단위 테스트로 소스 식 대조)
 * - 애니메이션 메인 스레드 기록(release, 1초 창 중앙값): Mesh 2×2 약 90µs · 3×3 약 210µs · 5×5 약 160µs vs 호환(CPU 래스터) 5.7 · 8.3 · 7.9ms.
 *   초당 그리기는 Mesh 6~32회 < 호환 36~44회 — 이 에뮬 GPU 가 swangle(소프트웨어)라 픽셀마다 OkLab 셰이더가 병목(실기기는 아래 #199 절)
 *
 * ### 실기기 SM-A725F(Android 14 · API 34) 다시 재기 (#199 — release 실측, 크래시 재현은 debug)
 * - 판정: 화면 경로 #8B53A4 · 비트맵 경로(기본 Paint) #8B52A4 · 흰 Paint 캔버스 #8B52A4 · 플랫폼 drawVertices 검정 Paint · 흰 Paint 모두 #7E0081
 *   → **이 기기는 Android 14 업데이트 뒤 drawVertices 가 Paint 색을 곱하지 않는다**(#107 의 API 33 에서는 검정 #000000).
 *   예상했던 '화면 정상 · 비트맵 검정'은 일어나지 않았다 — 판정(화면) · 판정(비트맵) 모두 영향 없음, 호환 모드 자동 꺼짐.
 *   두 미리보기 칸 5×5 표본 검정 0 · 칸끼리 최대 차 4(중앙값 1). 렌더러 서명 화면 1 · 비트맵 28(에뮬과 같음),
 *   256px 1×1 가운데 화면 #8C53A3 · 비트맵 #8C53A2(에뮬과 같음)
 * - GPU 측정 22 · 43ms(백그라운드, 우회 전후 한 번씩) · Painter 생성 평균 1259 · 1388µs(MeshSpecification.make — 에뮬 0.25~0.68ms 의 2~5배).
 *   카드 2 는 덤프 순서대로 다시 읽어 흰 Paint 두 줄(#8B52A4 · #7E0081)을 따로 확인
 * - 애니메이션(release · 60Hz 화면 · 1초 창 4개): Mesh 2×2 266~337µs · 3×3 317~371µs · 5×5 415~665µs/회, 초당 58~60회,
 *   gfxinfo 끊김 0.2~0.3% · GPU 50번째 13ms. 호환(CPU 래스터) 13.6~14.1 · 15.5~16.3 · 16.8~17.3ms/회, 초당 51~60 · 54~55 · 51~53회,
 *   끊김 0.4 · 7.7 · 19.6% · GPU 7ms → 실기기 GPU 에서는 Mesh 셰이더가 병목이 아니다(에뮬과 반대). 같은 기기 API 33(1.12.1 drawVertices
 *   하드웨어 경로)은 약 7.2ms 였다(아래 절). 아래 우회(Painter 두 개 번갈아)를 넣은 뒤 다시 잰 값: Mesh 2×2 293~319 · 3×3 378~473 ·
 *   5×5 481~545µs/회, 초당 57~60회, 끊김 0.3 · 0.2 · 1.6%, GPU 50번째 13ms. 3×3 이 약 25% 늘어난 것은 분할이 바뀔 때 두 Painter 가 각각
 *   Mesh 를 다시 만들기 때문으로 본다(V34 렌더러가 Painter 마다 자기 직전 분할과 비교). 호환 모드는 소프트웨어 캔버스라 첫 Painter 만 써서
 *   13.3~13.9 · 15.0~15.9 · 16.9~17.2ms 로 전과 같다
 * - Compose 1.14.0-alpha02 는 drawVertices 렌더러의 Paint 를 흰색으로 바꿨다(b/531056914 — kModulate 에서 꼭짓점 색 유지).
 *   V34 렌더러(MeshGradientRendererV34Impl)는 1.13.1 과 같다 — 아래 Android 14 크래시도 그대로.
 *   이 앱은 #200(2026-12-24)부터 1.14.0-alpha02 를 쓴다 — 카드 문구를 맞추고, Pixel 8 API 36 에뮬(Paint 색 무시)에서 색 6줄 · 판정 ·
 *   서명 차이가 올리기 전과 같음을 확인(DOC-114-DRIFT-01). 곱하는 기기에서는 자동 판정이 켜지지 않는 것이 정상
 * - 1.14.0-alpha03(DEP-CURRENCY-61, 2026-12-24): ui-graphics 의 MeshGradient* 파일 10개가 alpha02 와 같다(소스 diff) — 위 두 줄 그대로
 *
 * ### ⚠️ Android 14 — 움직이는 메시 + ripple 이면 RenderThread 가 죽는다 (#199 — SM-A725F debug 재현 · 기기 libhwui 디스어셈블)
 * - android14 hwui 소스: https://android.googlesource.com/platform/frameworks/base/+/refs/heads/android14-release/libs/hwui/Mesh.h
 *   (같은 폴더의 Mesh.cpp · RecordingCanvas.cpp · pipeline/skia/SkiaDisplayList.h/.cpp · RenderNode.cpp ·
 *   renderthread/CanvasContext.cpp · jni/android_graphics_Mesh.cpp, 고친 판은 refs/heads/android15-release 의 같은 경로)
 * - 증상: 애니메이션 카드에서 재생 중 이미 선택된 3×3 칩을 0.25초마다 누르면 `Fatal signal 11 (SIGSEGV) … fault addr 0x0
 *   in tid … (RenderThread)`, `#00 libhwui.so (Mesh::updateSkMesh(GrDirectContext*) const+244)` ← SkiaDisplayList::prepareListAndChildren
 *   ← RenderNode::prepareTreeImpl(중첩) ← CanvasContext::prepareTree ← CanvasContext::prepareAndDraw ← RenderThread::frameCallback.
 *   자바 예외가 아니라 catch 로 막을 수 없다
 * - 기기의 libhwui.so(BuildId 537164459c…)를 디스어셈블: +244 는 `ldr x8, [x19, #0x60]` 다음의 `ldr x25, [x8]` — 0x60 은 Mesh 의
 *   mBuilder(MeshUniformBuilder*, 첫 필드가 fUniforms). mBuilder 가 null = **이미 해제된 Mesh 를 읽었다**(uniform 쓰기와의 경합이 아니다)
 * - 원인: 기록된 DrawMesh 는 `const Mesh&`, SkiaDisplayList::mMeshes 는 `const Mesh*` 원시 포인터라 표시 목록이 Mesh 를 붙잡지 않는다.
 *   자바 Mesh 의 네이티브 메모리는 GC 뒤 NativeAllocationRegistry 가 푼다. 1.13.1 V34 렌더러는 분할 수 · 크기 · 패치 수가 바뀌면
 *   패치마다의 Mesh 배열을 새로 만들고 옛 배열을 그냥 버린다(애니메이션 3×3 은 초당 5~11번).
 *   UI 스레드가 프레임 K 를 그리며 옛 Mesh 를 버림 → 동기화 전에 GC 가 해제 → 그 사이 RenderThread 혼자 도는 프레임
 *   (prepareAndDraw 는 TreeInfo::MODE_RT_ONLY — 새 표시 목록을 받지 않고 K-1 의 것을 다시 준비)이 해제된 Mesh 로 updateSkMesh.
 *   그 프레임을 만드는 것이 ripple 이다(Android 12+ RippleDrawable 은 RenderThread 애니메이션, Compose ripple 도 RippleHostView 로 그것을 씀)
 * - Android 15 는 기록 시점 사본(`Mesh::Snapshot` · `shared_ptr<const MeshBufferData>`)을 표시 목록이 들고 있어 무관.
 *   API 33 이하는 Compose 가 Mesh 를 쓰지 않는다(drawVertices)
 * - 재현(debug, 0.25초마다 탭): 재생 중 같은 칩은 3번 모두 죽음 — 53.0초(탭 81) · 35.5초(50) · 57.9초(86).
 *   무사: 정지 상태에서 같은 탭 120.6초(163번) · 재생만 121.5초 · 스크롤만 94.1초 · 2초마다 칩 바꾸기 91.7초 → 움직이는 메시와 ripple 이
 *   함께여야 한다. 고치기 전 release 는 같은 탭 180.7초(232번) 무사 — 같은 코드 경로지만 이 조건에서는 재현되지 않았다
 * - 우회(MeshGradientApi34Guard.kt, API 34 에서만): 같은 블록으로 Painter 를 두 개 만들어 하드웨어 캔버스에 그릴 때마다 번갈아 쓴다.
 *   프레임 K 에 그리는 Painter 가 버리는 Mesh 는 K-2 에 그린 것이고, K-1 표시 목록이 붙잡은 Mesh 는 다른 Painter 것이라 살아 있다.
 *   소프트웨어 캔버스 그리기는 첫 Painter 만 쓰고 순서를 넘기지 않는다(카드 2 는 한 프레임에 화면 · 비트맵을 같이 그려, 넘기면 화면은
 *   늘 같은 Painter 가 된다). 컴포지션을 떠난 Painter 는 onForgotten 뒤 Choreographer 두 프레임 동안 붙잡아 둔다
 * - 검증(SM-A725F): 고친 debug 재생 중 같은 칩 180.4초(탭 243) · 180.3초(238) 무사, 2초마다 칩 바꾸기 121.2초 무사,
 *   고친 release 180.3초(207) 무사. 비용: Painter 생성 2번(1번에 약 1.3ms — AGSL 컴파일) · 꼭짓점 · Mesh 메모리 2배 ·
 *   분할이 바뀌면 다시 만들기도 2번(3×3 그리기 약 25% 증가, 위 절)
 *
 * ### 핵심 개념 (1.12.1 aar javap + 실기기·에뮬레이터 실측)
 * - **공개 진입점은 `MeshGradientPainter(rows, columns, hasBicubicColor = false) { setVertex(...) }` 하나**다.
 *   `MeshGradientConfig`·`MeshGradientRenderer` 는 바이트코드에서는 public 으로 보이지만 Kotlin `internal` 이라
 *   앱에서 쓰면 "Cannot access … it is internal in file" 컴파일 오류가 난다. DrawScope 에서는 `with(painter) { draw(size) }` 로 그린다
 * - rows·columns 는 **패치 수**, 꼭짓점은 (rows+1)×(columns+1) 개. 위치는 0~1 정규화 좌표.
 *   `setVertex(row, column, position, color, leftControlPoint, topControlPoint, rightControlPoint, bottomControlPoint)` 의
 *   제어점 네 개는 꼭짓점 기준 **상대 오프셋**이고 기본값 `Offset.Unspecified`
 * - 제어점 추론 규칙(바이트코드): 가로 방향 = normalize(오른쪽 이웃 − 왼쪽 이웃) × 0.33,
 *   left = −방향 × |왼쪽 이웃 − P|, right = 방향 × |오른쪽 이웃 − P| (세로도 같음, 이웃이 없으면 자기 자신).
 *   같은 규칙으로 계산한 값을 직접 넣은 그림과 생략한 그림이 240×200 전 픽셀 **차이 0**(기본 배치·꼭짓점 이동·직접 지정 혼합 3조건)
 * - Painter 는 **onDraw 마다 블록을 다시 실행**한다(onDraw → configure(block) → renderer.draw). 블록에서 State 를 읽으면
 *   draw 단계에서만 다시 그려진다 — 애니메이션 중 캔버스 리컴포지션 누적 1회 유지(격자 변경 때만 +1) 실측
 * - configure 는 매번 위치 0·색 Transparent 로 초기화한다 → **꼭짓점을 빼먹으면 (0,0) 투명 점**이 되어 예외 없이 모양이 무너진다
 * - `rows/columns ≤ 0` 은 생성자에서, `setVertex` 의 범위 초과는 **그리는 시점**에 IllegalArgumentException
 *   ("row (2) must be in range 0..1") → 화면에 붙인 Painter 라면 draw 단계 크래시
 * - `intrinsicSize = Size.Unspecified` → 크기 modifier 없이 Image 에 넣으면 0×0px(실측)
 * - 색은 **OkLab** 에서 보간한다: 빨강→파랑 1×1 메시 가운데 픽셀 #8C53A2 = `lerp(Red, Blue, 0.5f)` 와 차이 0,
 *   `Brush.horizontalGradient`(sRGB) 는 #7F0080. hasBicubicColor 는 색 기저만 바꾸고(bilinear ↔ Catmull-Rom) 모양은 같다
 * - 렌더러는 패치를 화면에서 약 8px 간격으로 4~64등분(TargetPxPerSegment 8, Min 4, Max 64) → 격자를 늘려도 비용이 비례하지 않는다
 *   (release 호환 모드 3×3 약 25ms vs 5×5 약 26ms)
 *
 * ### ⚠️ 기기에 따라 메시 전체가 검게 나온다 (1.12.1 — 1.13 은 API 33 이하 화면과 모든 API 의 소프트웨어 캔버스만 해당)
 * - 렌더러는 **색을 지정하지 않은 `android.graphics.Paint()`(검정)** 로 `Canvas.drawVertices(TRIANGLES, …, colors, …)` 를 부른다.
 *   1.12.0 릴리스 노트는 "hardware-accelerated Canvas.drawMesh" 를 쓴다고 적었지만, 1.12.1 ui aar 에는 drawMesh 호출이 0건이고
 *   drawVertices(MeshGradientRendererImpl) 만 있다
 * - 플랫폼 drawVertices 를 직접 불러 대조: **Galaxy A72(SM-A725F, Android 13/API 33)** 는 검정 Paint → #000000,
 *   흰 Paint → #7E0081 (꼭짓점 색에 Paint 색을 곱함 — 같은 기기를 Android 14 로 올린 뒤에는 둘 다 #7E0081, #199).
 *   **Pixel 에뮬레이터 API 30·34·35** 는 Paint 색과 무관하게 #7E0081
 *   → 영향 받는 기기에서는 MeshGradientPainter 가 화면·소프트웨어 비트맵·GraphicsLayer 캡처 모두 #FF000000
 * - API 33 에뮬레이터 이미지가 없어 "API 33 공통"인지 "제조사 프레임워크"인지는 미확정. API 26 에뮬레이터는 부팅되지 않아 API 29 미만도 미확인
 * - 우회(예제의 호환 모드): `android.graphics.Canvas(bitmap)` 을 상속해 `drawVertices` 만 가로채 Paint 색을 흰색으로 바꾸고,
 *   그 소프트웨어 캔버스에 그린 뒤 `drawImage` 로 옮긴다. 흰색(1.0)을 곱하므로 영향 받는 기기에서도 색이 나오고, 그렇지 않은 기기에서는 결과가 같다
 * - 비용(A72, 3×3 bicubic, 폭 전체·높이 180dp): release 기본 약 7.2ms(60회/초) → 호환 약 25ms(36회/초),
 *   debug 기본 약 29ms → 호환 약 52ms. 정적 그림에는 충분하지만 애니메이션에는 무겁다
 * - 판정은 화면이 뜰 때 소프트웨어 캔버스에 1×1 메시를 그려 가운데 픽셀이 검정인지로 했다(1.12.1 실측상 화면 렌더·레이어 캡처와 결과가 같았다).
 *   1.13 부터는 화면 경로를 GPU 오프스크린으로 따로 재서 판정한다(위 1.13 절)
 * - 픽셀 비교 검증은 **빈 그림 거짓 통과**에 주의 — 두 그림이 모두 검정이면 차이 0 이 나온다. 예제는 흰 Paint 캔버스로 그리고 색 가짓수를 함께 확인한다
 *
 * ## Pixelate 모자이크 Modifier (PixelateExampleUI · PixelateModifier.kt)
 * - 원문(Joe Birch, Android Weekly #748): https://joebirch.co/android/pixelating-composables-in-compose-multiplatform/
 * - 라이브러리(Apache 2.0 · Maven 미배포 — Pixelate.kt 파일 복사형, 채택이 아니라 같은 그리기를 직접 구현): https://github.com/hitherejoe/Pixelate
 * - drawWithCache 요소·캐시 무효화 소스(DrawModifier.kt): https://github.com/androidx/androidx/blob/androidx-main/compose/ui/ui/src/commonMain/kotlin/androidx/compose/ui/draw/DrawModifier.kt
 * - Modifier.Node 로 사용자 정의 모디파이어 만들기: https://developer.android.com/develop/ui/compose/custom-modifiers
 * - Modifier.blur(API 31+): https://developer.android.com/reference/kotlin/androidx/compose/ui/draw/package-summary
 *
 * ### 핵심 개념 (원본과 같은 순서)
 * - 셀 한 변 = 내용 **높이** × blockRatio(기본 0.22), 4dp~14dp 로 자름 → 같은 글꼴 크기의 "$12" 와 "$134,502.88" 이 같은 블록.
 *   원문 예시 40×200 → 셀 8.8 · 23×5(단위 테스트 PixelateGridTest 로 대조)
 * - drawWithCache 에서 셀 1개 = 픽셀 1개인 coarse 비트맵과 2배 fine 비트맵을 만들고, 매 프레임
 *   ① 투명색 BlendMode.Src 로 coarse 지우기 → scale(pivot = Offset.Zero) 로 줄여 drawContent ② fine 에 FilterQuality.Low 보간
 *   ③ 원래 크기로 FilterQuality.None 확대 ④ saveLayer + 네 변 그라데이션 BlendMode.DstIn 으로 셀 한 변 폭 페더
 * - 그리기만 바꾸므로 레이아웃은 그대로 — 가리기/공개를 3번 오가도 onSizeChanged 는 처음 1회뿐(크기 변화 없음)
 *
 * ### 실측 (SM-A725F · Android 13 · debug·release 동일, 2026-10-15)
 * - blockRatio(28sp 가격, 464×112px): 0.08 → 셀 4dp(min), 그대로 읽힘 · 0.14 → 5.6dp, 숫자 식별 가능 · 0.18 → 7.2dp · 0.22 → 8.8dp 판독 불가
 *   (README 의 "0.14 숫자 식별 · 0.08 읽힘"과 같음 → MinimumSafeBlockRatio 0.18)
 * - Text 마다 걸면 줄마다 셀이 다르다(28sp 줄 7.2dp · 12sp 줄 min 4dp), 부모 Column 하나에 걸면 묶음 높이로 10.2dp 한 격자
 * - **함정 ① 지우기 생략**: 값을 3번 바꾼 뒤 평균 어둡기 지움 26.7~27.4 vs 생략 66.1~67.7 — 옛 값이 누적돼 비친다.
 *   단, 비트맵이 재사용될 때만 생긴다 → 예제는 remember 로 요소를 고정해 재현(아래 함정 ③ 때문에 그냥 부르면 매번 새 비트맵이라 안 보인다)
 * - **함정 ② saveLayer 없는 DstIn**: 노란 배경·카드까지 알파가 깎여 가장자리가 **투명이 아니라 검은 띠**로 보인다 — 별도 레이어가 없는
 *   노드는 창 버퍼에 바로 그려지기 때문(A72·API 30 에뮬레이터 동일)
 * - **함정 ③ 리컴포즈마다 비트맵 재할당**(원본에도 있음): ui 1.12.1 의 DrawWithCacheElement.equals 는 람다 동일성(!==),
 *   update 는 block 을 바꾸며 invalidateDrawCache. Modifier.pixelate() 는 부를 때마다 새 람다라 호출부가 리컴포즈될 때마다
 *   캐시 블록(비트맵 두 장)이 다시 돈다. onMeasureResultChanged 경로는 크기가 바뀔 때만이라 같은 크기 값 변경은 무관.
 *   매 프레임 값 바꾸기(release AOT, 60회/초): 그냥 부름 할당 매 프레임(멈춰도 0.5초 집계 리컴포즈마다 +1) · remember 와
 *   Modifier.Node(data class 요소) 는 글꼴 크기를 바꿀 때만 +1
 * - 그리기 시간(release AOT · 매 프레임): drawContent 만 0.12ms · pixelate 그냥 부름 0.55ms · remember 0.43ms · Node 0.40ms.
 *   debug 는 HotSwan 재작성 아래 pixelate 5.5ms·그대로 0.33ms → PixelateModifierKt·PixelateNode·PixelBuffers 제외 후 0.8~1.0ms·0.17ms
 *   (app/build.gradle, ComposeHotReloadGuide.md)
 * - 시맨틱: pixelate 만 걸면 uiautomator 덤프에 text="₩7,031,962" 노드가 그대로, clearAndSetSemantics { contentDescription } 이면
 *   텍스트 노드 없이 content-desc 만. 어느 쪽이든 보안 경계는 아니다(README Caveats — 컴포지션·메모리·디버거)
 * - Modifier.blur: API 30 에뮬레이터에서 4dp·12dp 모두 무시돼 값이 또렷이 보이고, A72(API 33)에서도 4dp 는 읽힌다(12dp 는 가려짐).
 *   pixelate 는 API 30 에뮬레이터에서도 같은 모자이크
 * - 비용 경고(README): 내용이 다시 그려질 때마다 오프스크린 두 장 + 확대 — 긴 목록의 모든 행에 걸지 않는다
 *
 * ## Gooey 텍스트 모핑 (GooeyTextMorphExampleUI · GooeyMorphLab.kt)
 * - 원문(Juan Silva, Android Weekly #753): https://dev.to/lightscout/how-morph-text-dissolves-one-word-into-the-next-47cl
 * - 원작(Victor Welander 'Gooey Text Morphing' — React · SVG 필터)을 Compose 로 옮긴 글. 라이브러리는 쓰지 않고 같은 그리기를 직접 구현
 * - ColorMatrix 계산식 · 0~255 범위(Android 문서): https://developer.android.com/reference/android/graphics/ColorMatrix
 * - 원문이 든 Compose Multiplatform 오프셋 척도 이슈: https://github.com/JetBrains/compose-multiplatform/issues/3461
 * - RenderEffect(API 31+): https://developer.android.com/reference/android/graphics/RenderEffect
 *
 * ### 핵심 개념 (원문 코드와 같은 순서 · ui 1.12.1 javap)
 * - 두 단어를 한 Box 에 겹치고 Text 마다 `graphicsLayer { alpha; renderEffect = BlurEffect(r, r, TileMode.Decal); clip = false }`,
 *   그 둘을 감싼 부모 하나에 `graphicsLayer { colorFilter = ColorFilter.colorMatrix(알파 행 0,0,0,gain,bias) }`.
 *   `GraphicsLayerScope.colorFilter` 는 인터페이스 기본 메서드지만 ReusableGraphicsLayerScope 가 덮어쓰고, 레이어 세 구현
 *   (GraphicsLayerOwnerLayer · RenderNodeLayer · ViewLayer) 모두 GraphicsLayer 로 넘긴다 — 색 필터가 있는 레이어는 오프스크린에 합성된다
 * - 진행 f 를 떠남 t1 = (1 − f) / (1 − p) · 옴 t2 = (f − p) / (1 − p) 로 나눈다(p = morphSequence / 2, 0.499 상한 — 앞 p 동안 옛 단어 그대로).
 *   알파 t^0.4, 블러 min(blurBase / t − blurBase, blurMax) — t 0.5 → 8dp · 0.25 → 24dp · 1/6 에서 상한 40dp(GooeyMorphLabTest)
 * - 프레임 루프는 `withFrameMillis` 의 dt 로 진행 → 쉼 → 다음 단어. 예제는 진행을 graphicsLayer 블록 안에서만 읽어 무대가 단어가 바뀔 때만
 *   리컴포즈된다(원문은 컴포지션에서 읽음) — API 35 에뮬 12초 +5(데모 페이지 값 주기 2.15초) · 멈춘 채 슬라이더 5번 +0
 * - 조절값: 코드 기본 1s · 0.25s · 8/40dp · 18 · −7 · 0.5 / 데모 페이지 1.36s · 0.79s · 12.19/20.76dp · 3.9 · −38.25 · 7.24(p 0.499)
 *
 * ### 원문 주장 실측 (PixelCopy 로 읽은 화면 픽셀 — Pixel Tablet API 35 에뮬 debug · release 같은 값, Pixel 4 API 30 에뮬 debug)
 * - **② 오프셋 열은 0~255 척도 — 맞다.** 검정 견본(입력 α · gain · bias) 128·1·0 / 128·1·−64 / 128·1·−0.25 / 10·18·−7 / 20·18·−7 의 출력이
 *   소프트웨어 캔버스와 화면 모두 128 · 64 · 128 · 173 · 255(API 30 · 35) = 0~255 예상, −1~1 로 읽었다면 128 · 0 · 64 · 0 · 0.
 *   그래서 18 · −7 은 입력 α ≤ 0.39 → 0 · ≥ 14.6(약 6%) → 255, 3.9 · −38.25 는 9.8 ~ 75.2(약 4~29%) 사이를 편다.
 *   −1~1 척도로 계산한 bias(−38.25 / 255 = −0.15)를 그대로 옮기면 문턱이 사라져 옅은 띠가 남는다 — f 0.40 옅은 픽셀 13,766 → 46,725(3.4배, debug)
 * - **③ 블러는 임계 레이어 경계에서 잘린다 — 맞다.** 안쪽 패딩 48dp(상한 40 + 8)는 f 0~1 21장 모두 레이어 경계 1px 테두리의 잉크 0,
 *   패딩 0 은 f 0.30~0.95 에서 255~450px(위아래가 평평하게 잘림). API 30 은 블러가 없어 둘 다 0
 * - **① '단어마다 따로 임계하면 끝내 붙지 않는다' — 부풀린 주장.** 따로 걸어도 굳은 모양이 맞닿으면 픽셀은 이어진다. 지름 40dp · 블러 12dp
 *   두 점을 0 → 80dp 로 훑으면 한 덩어리 최대 간격이 부모 28 vs 따로 26dp(18 · −7), 16 vs 14dp(3.9 · −38.25) — 부모가 더하는 것은 닿기 전
 *   2dp 의 다리와 6~14px 굵은 목뿐이고, 다리가 끊길 때 가운데 방울이 따로 남는다(18 · −7, 30dp 덩어리 3). 두 단어가 같은 자리에 겹치는
 *   이 모핑에서는 f 0.55 잉크 차 0.2%(18 · −7) · 8%(3.9 · −38.25). API 30 은 블러가 없어 맞닿은 0dp 에서만 이어지고 부모 = 따로
 *
 * ### 함께 본 것
 * - 코드 기본값 18 · −7 은 문턱이 낮아 떠나는 단어의 블러가 거의 끝까지 덩어리로 남아 오는 단어를 덮고, 덩어리 바깥에 블러의 8비트 알파
 *   1~14 단계가 그대로 계단 띠로 보인다(gain 18 이면 한 단계가 출력 18). 데모 페이지 값은 글자가 일찍 드러나고 띠가 얇다 — 원문 페이지가
 *   기본값과 다른 값을 쓰는 이유로 보인다
 * - API 31 미만은 BlurEffect 를 레이어가 무시한다 — 두 단어가 임계를 지나며 툭 바뀌는 크로스페이드(세 겹 카드 ②=①, ③=④)
 * - 측정 비용: 캡처 한 장(약 48만 픽셀)을 훑는 InkAnalysis 는 HotSwan 재작성 아래 debug 단위 테스트 829ms · 재작성 끔 2.1ms(2400×200) →
 *   app/build.gradle 에서 이 객체만 제외(ComposeHotReloadGuide.md). 제외 뒤 간격 41단계 훑기가 약 6초
 * - 측정은 에뮬레이터(swiftshader)뿐 — 실기기 GPU 블러의 띠 모양 · 수치는 확인하지 않았다
 *
 * ## Canvas.drawMesh 리본 (MeshRibbonExampleUI · MeshRibbonLab.kt · MeshRibbonApi34.kt · MeshRibbonDrawing.kt)
 * - 원문(Arda Kazancı, Android Weekly #753 — ADS 'Elevate your apps with the latest graphics features' 정리):
 *   https://ardakazanci.com/posts/new-graphics-features-in-jetpack-compose-and-android/
 * - Canvas.drawMesh(blendMode 의미 · 안티에일리어싱 없음): https://developer.android.com/reference/android/graphics/Canvas#drawMesh(android.graphics.Mesh,%20android.graphics.BlendMode,%20android.graphics.Paint)
 * - Mesh · MeshSpecification(API 34): https://developer.android.com/reference/android/graphics/Mesh
 *   https://developer.android.com/reference/android/graphics/MeshSpecification
 *
 * ### 핵심 개념 (원문 코드와 같은 구조 · android-35 sources)
 * - `MeshSpecification.make(attributes = [corner: float2 @0], stride 8, varyings = [stroke: float3], VERTEX, FRAGMENT)` —
 *   기본 sRGB · premultiplied, 속성 최대 8 · varying 최대 6(position 은 따로). 셰이더 문자열은 한 번만 파싱(지연 싱글턴)
 * - 정점 162개 = 진행 0~1 × 좌우 ±1 의 TRIANGLE_STRIP. 버퍼에는 corner 두 숫자만, 위치 · 굵기 · 파도 · 펄스는 정점 셰이더가
 *   uniform(uStart · uEnd · uHalfWidth · uTime)으로 계산. 프래그먼트는 가운데서 떨어진 거리로 가장자리를 smoothstep(안티에일리어싱이
 *   지원되지 않으므로 직접) · 진행 거리로 색을 섞는다(`layout(color)` uniform 은 setColorUniform)
 * - Mesh 는 drawWithCache(크기가 바뀔 때만)에서 만들고 프레임마다 `setFloatUniform("uTime")` + `nativeCanvas.drawMesh` 한 번.
 *   Compose Canvas 는 drawMesh 를 감싸지 않는다(1.12.1). API 34 타입은 @RequiresApi 객체 안에만, 컴포저블엔 앱 인터페이스(RibbonRenderer)
 * - `drawMesh(mesh, blendMode, paint)`: 메시 색 = dst, Paint 색 = src, null = MODULATE. 하드웨어 가속이 아닌 캔버스는 RuntimeException
 * - Mesh 생성자는 정점 버퍼를 CPU 쪽으로 복사한다(문서 'CPU backed buffer') → 모양을 바꾸려면 다시 만든다, 프레임마다는 uniform 만
 *
 * ### 실측 (Pixel Tablet API 35 에뮬 debug · release 같은 값, Pixel 4 API 30 에뮬은 대체 화면 — 실기기 A72 는 당시 API 33 이라 쓰지 않음,
 *   Android 14 로 올린 뒤는 아래 #199 절)
 * - API 35 swiftshader 에서 drawMesh 가 그려진다. 정점 셰이더와 같은 식의 CPU 거울(노란 점 · 모서리)이 메시 가장자리와 겹친다
 * - 그리기 호출: drawLine 반복 80회 vs drawMesh 1회. CPU 기록 시간(release, 1초 창 6개씩 세 번의 중앙값): 굵기 하나 35~57µs ·
 *   조각마다 굵기 36~63µs · drawMesh 6~8µs(약 5~10배). 창 하나는 GC · 에뮬 스케줄링으로 수백 µs~1.2ms 튀는 표본이 섞인다
 *   (API 30 release drawLine 35 · 94µs). GPU 래스터화 시간은 재지 않았다
 * - 원문 '굵기는 하나뿐'은 drawPath 기준 — drawLine 조각마다 strokeWidth 를 바꾸면 굵기는 달라지지만 Butt 끝이라 꺾이는 곳마다 틈 ·
 *   겹침이 생긴다(폭이 좁은 폰 화면에서는 빗살처럼 갈라진다)
 * - BlendMode(가운데 4px 평균): DST 검정 · 흰 Paint = #81608C(메시 색) · MODULATE 검정 #000000 · 흰 #81608C · SRC 검정 #000000 · 흰 #FFFFFF
 *   → 기본 Paint()(검정)에 null 을 넘기면 리본이 검다(#107 MeshGradient 의 drawVertices 와 같은 축). 원문의 DST 는 Paint 를 버린다
 * - 함정 ① 원문 스니펫은 uTime 만 넣는다 — 그려진 픽셀 0(나머지 uniform 까지 131,074): 방향 0 → normalize NaN, 색 0 = 투명
 * - 함정 ② uniform 이름 오타(`setFloatUniform("uTme")`): release 는 IllegalArgumentException 이지만 메시지의 이름이 깨져 나오고
 *   ('unable to find uniform named P瘱'), debug(디버깅 가능 → CheckJNI)는 `JNI DETECTED ERROR IN APPLICATION: input is not valid
 *   Modified UTF-8: illegal start byte 0x90 … string: 'unable to find uniform named…'` 로 **네이티브 abort — catch 로 못 막고 앱이 죽는다**.
 *   예외 메시지를 만드는 플랫폼 JNI 가 잘못된 문자열을 넘기는 것으로 보인다(API 35 에뮬만 확인). 예제는 그 버튼을 두지 않고 이름을 상수 하나로
 * - 함정 ③ 비트맵 캔버스: `RuntimeException: software rendering doesn't support meshes`(자바 쪽에서 던져 catch 가능)
 * - 함정 ④ 만든 뒤 버퍼를 고쳐도(굵기 0) 그려진 픽셀 131,074 그대로 → 다시 만들면 0
 * - 리본 칸 리컴포지션: 재생 6초 1 → 1(debug · release) — 시간은 그리기 단계에서만 읽는다
 * - HotSwan: 프레임마다 도는 CPU 계산(RibbonMath)과 drawLine 루프(MeshRibbonDrawingKt)가 debug 에서 16~19ms/프레임(화면 27fps) →
 *   둘만 제외(debug 단위 테스트 한 프레임 분량 2,080µs vs 재작성 끔 57µs). 제외 뒤 debug 272 · 418 · 29µs, 34fps
 *
 * ### Android 14 Mesh 수명 (#199) — 이 예제에도 같은 길이 있다
 * - 그린 Mesh 를 버리는 곳: 함정 ④ '메시 다시 만들기'(rebuild 가 mesh 필드를 바꿈) · '되돌리기'(key 로 리본을 새로 만듦) · 크기 변경
 *   (drawWithCache 가 렌더러를 새로 만듦). Android 14 hwui 표시 목록은 Mesh 를 원시 포인터로만 들어(Mesh Gradient 절의 ⚠️ Android 14),
 *   버린 Mesh 를 다음 동기화 전에 GC 가 풀고 그 사이 ripple 의 RenderThread 단독 프레임이 끼면 같은 SIGSEGV 가 날 수 있다
 * - SM-A725F(Android 14) debug 에서 '메시 다시 만들기' 를 0.25초마다 196번, 20번마다 '되돌리기' 9번(180.5초, 매번 ripple) — 무사.
 *   Mesh Gradient 는 애니메이션 중 초당 5~11번 패치 수만큼의 Mesh 를 버려 36~58초면 죽었지만, 이 예제는 탭 한 번에 하나라 창이 훨씬 좁다
 *   → 코드는 그대로 둔다. Mesh 를 자주 바꿔 끼우는 코드라면 Android 14 에서는 직전 프레임에 그린 Mesh 를 두 프레임 더 붙잡는다
 *   (MeshGradientApi34Guard.kt 의 MeshRetention 과 같은 방식)
 * - 움직이는 리본(카드 1 · 2)은 같은 Mesh 에 프레임마다 uniform 만 쓴다 — 버리는 Mesh 가 없어 위 길과는 무관. 소스상 UI 스레드의
 *   uniform 쓰기(JNI, 잠금 없음)와 RenderThread 단독 프레임의 읽기가 겹칠 수는 있으나 재현 시험은 하지 않았다
 *
 * ## ProgressiveBlurExampleUI (#149, Compose 1.13 Modifier.blur { } — 점진 블러)
 * - Compose November '26 릴리스 블로그(첫 항목): https://developer.android.com/blog/posts/jetpack-compose-november-2026-release
 * - ui 릴리스 노트(1.13.0-alpha03 도입 · beta01 매개변수 이름 radius → blurRadiusSpec): https://developer.android.com/jetpack/androidx/releases/compose-ui
 * - TJ Dahunsi "Material is the metaphor"(Android Weekly #749 — satin glass 헤더 · 공유 요소 함정):
 *   https://www.tunjid.com/articles/material-is-the-metaphor-pushing-the-limits-of-building-with-material-design-cross-platform-with-jetpack-compose-6acf75b3c23999c5f99f8d5b
 * ### 핵심 개념(ui 1.13.0 · ui-graphics 1.13.0 sources, opt-in 없음)
 * - `Modifier.blur { }` 의 BlurScope: size(DpSize) · blurRadiusSpec · edgeTreatment · alpha. 블록은 실행마다 reset(반경 0 · Rectangle · 1) 뒤 돈다.
 * - BlurRadiusSpec: uniform · vertical/horizontal/linear/radialGradient(두 반경 또는 BlurStop 2~16개) · shader(maxRadius){ 셰이더 알파 = 세기 }.
 *   shader 스펙은 같은지 비교할 수 없어(identity) 블록이 돌 때마다 새 효과 — 셰이더는 한 번 만들어 재사용(KDoc).
 * - API: uniform 은 RenderEffect.createBlurEffect(API 31+). 나머지는 RuntimeShader 패스(API 33+) — API 31~32 는 identity 효과(선명),
 *   31 미만은 Modifier 무시. 뒤를 흐리는 배경 블러가 아니다 — 자기 그림만 흐린다(헤더 밑 유리는 목록에 단다).
 * - BlurNode 는 placeWithLayer 의 레이어 블록으로 돈다: 블록 안 상태 읽기가 바뀌면 renderEffect 만 바꾸고 내용은 다시 기록하지 않는다.
 * - edgeTreatment: Rectangle(기본) = clip + Clamp, Unbounded = 자르지 않음 + Decal(칸 밖으로 번지고 가장자리가 비침), Shape = 그 모양으로 clip + Clamp.
 * - 공유 요소(sharedElement)는 전환 동안 SharedTransitionLayout 오버레이에 그려져 목록의 blur · 헤더 스크림 밖이다.
 *   renderInOverlayDuringTransition = false 면 제자리(목록 안)에 그려 blur 를 받지만 들어오는 목록의 fadeIn 도 함께 받아 초반엔 보이지 않는다.
 * ### 실측(Pixel Tablet API 35 에뮬 debug · release 같은 값, Pixel 4 API 30 에뮬)
 * - 일곱 스펙 r=12dp 블러 전 대비 선명도(PixelCopy): 균일 0.03 · 세로 0.32 · stop 3개 0.33 · 가로 0.31 · 대각선 0.31 · 방사형 0.08 · 셰이더 0.51 → API 30 은 모두 1.00.
 * - 가장자리(16dp): 칸 밖 24dp 띠 번짐 Rectangle 0 · Unbounded 29,872px · Shape 0, 안쪽 3px 띠 밝아짐 Unbounded +97.2 → API 30 은 모두 0.
 * - satin glass(420dp 스크롤 900ms): ① 컴포지션에서 읽기 리컴포지션 11/12 프레임(API 30 54/55) · ② 블록에서 읽기 0, 블러 블록 11(54).
 *   API 35 에뮬은 블러 때문에 13fps(swiftshader).
 * - 헤더 밑으로 돌아오는 5번 칸(블러 끔 · 스크림만 = 1): ① 오버레이 전환 85% 1.14 → 끝난 첫 프레임 0.04(한 번에 1.10), ② 오버레이 안 씀 0.04 내내,
 *   ③ 원문 해법 1.36 → 1.00 → +150ms 0.19 → +800ms 0.04. API 30 은 블러가 없어 ① · ③ 스크림 차(0.47~0.50)만 남는다.
 * - HotSwan: 픽셀 계산(BlurPixelMath)을 메인에서 돌리던 첫 판이 debug 에서 ANR 28건 → Dispatchers.Default + 제외(ComposeHotReloadGuide.md).
 *
 * ## Wide Color Gamut — Display P3 색과 창 colorMode (#181 · WideColorGamutExampleUI · WideColorGamutLab.kt · WideColorGamutApi29.kt)
 * - 원문(Arda Kazancı, Android Weekly #753 — 'Wide color gamut support in Compose 1.12' 절, #179 와 같은 글):
 *   https://ardakazanci.com/posts/new-graphics-features-in-jetpack-compose-and-android/
 * - 광색역 콘텐츠 가이드: https://developer.android.com/training/wide-color-gamut
 * - Window.setColorMode · isWideColorGamut: https://developer.android.com/reference/android/view/Window#isWideColorGamut()
 * - Configuration.isScreenWideColorGamut: https://developer.android.com/reference/android/content/res/Configuration#isScreenWideColorGamut()
 *
 * ### 원문 주장과 판정(소스 · SM-A725F Android 14 실측, debug · release 같은 값)
 * - '1.12 는 DisplayP3 · ExtendedSrgb · Bt2020Hlg 를 존중한다' → 맞다. ui-graphics 1.11.4 의 setNativeColor 는 `toArgb()`(sRGB 로 잘라 8비트),
 *   1.12.1 부터 API 29+ 는 `Paint.setColor(long)` · 그라데이션 color long(toSupportedColorLong — Oklab · XYZ · Lab 만 sRGB 로).
 *   오프스크린 P3 비트맵에 그린 원문 VividP3Red = (1.000, 0.051, 0.051), toArgb 경로면 (0.917, 0.200, 0.137). extSRGB 1.5 → F16 1.500,
 *   HLG(0.9, 0.2, 0.1) → extSRGB (1.747, −0.502, −0.192)(Compose 변환과 0.001 차). API 26~28 은 1.13 에서도 toArgb, HLG · PQ 는 API 34 미만이면 sRGB 로.
 * - '넓은 · 선형 공간에서 보간하면 가운데가 탁하지 않다' → Compose Brush 에는 보간 공간 설정이 없고, 섞는 공간은 색이 아니라 그리는 곳이 정한다:
 *   빨강→초록 가운데가 sRGB 비트맵에서 끝 색이 sRGB 든 선형 sRGB 든 (0.498, 0.498, 0)(휘도 0.20), 선형 F16 비트맵이면 (0.737, 0.737, 0)(0.47).
 *   Brush 로 바꾸려면 정지점을 Compose lerp(Oklab)로 미리 계산 — 9개면 (0.816, 0.659, 0)(0.41).
 * - '기본 모드 창은 sRGB 로 자른다' → 이 기기에서는 두 모드 모두 잘렸다(P3 빨강 칸 = sRGB 빨강 칸 = P3(0.917, 0.200, 0.137), 왼쪽 sRGB 대조군 같음).
 *   원인은 아래 화면 모드. 같은 기기를 '자연스러운 화면' 으로 바꾸면 WIDE 칸이 살아난다(아래 #198 절).
 * - '원문 코드로 켠다' → 켜지지 않는다. `Window.isWideColorGamut()` = `getColorMode() == WIDE && isScreenWideColorGamut()`(android-35 Window.java)라
 *   기본 모드 창에서 조건이 항상 false(실측: 조건 false → DEFAULT 그대로). onDispose 의 DEFAULT 는 들어올 때 값을 지운다 → 들어올 때 값으로 되돌림
 *   (나간 뒤 dumpsys window 의 창 속성에 colorMode 표시 없음 = DEFAULT 확인).
 * - 'RGB_565 는 띠, HARDWARE 를 쓰라' → 565 는 색 공간 태그(Display P3)는 남지만 512px 그라데이션의 빨강 단계 116 → 15 · 띠 폭 1.3 → 10.4px.
 *   HARDWARE · RGBA_F16 copy 는 원본과 같은 단계 · 끝 색. Coil · Glide 기본값은 확인하지 않았다.
 *
 * ### 원문에 없던 것
 * - **삼성 '선명한 화면'(persist.sys.sf.native_mode = 1)은 광색역을 끈다**: AOSP 14 `WindowManagerService.hasWideColorGamutSupport()` 가 native_mode 1 이면
 *   false → `DisplayContent` 가 Configuration 의 WIDE_COLOR_GAMUT 를 NO 로. 그래서 Display.isWideColorGamut = true(패널 P3) 인데
 *   Configuration = false, `ViewRootImpl.updateColorModeIfNeeded` 가 colorMode 요청을 DEFAULT 로 바꾼다 — window.colorMode 는 WIDE 로 읽히지만
 *   SurfaceFlinger 의 창 버퍼는 V0_SRGB 그대로, 디스플레이는 ColorMode NATIVE(DisplayColorSetting Unmanaged). 조건을 Display 로만 보면 안 되는 이유.
 * - **sRGB 색과 P3 색을 한 Brush 에 넣으면 API 29+ 에서 IllegalArgumentException('All colors must be in the same ColorSpace!')**: 1.12 부터 그라데이션이
 *   color long 이고 플랫폼 `Shader.detectColorSpace` 가 공간이 다르면 던진다. Color.White · Color.Transparent 도 sRGB. 넓은 쪽 공간으로 convert 해서 모은다.
 *   1.11 은 정수 색이라 이 예외가 없었다(올리면 생길 수 있는 회귀).
 * - RGB_565 copy 의 색 공간이 Display P3 로 남는다(API 34) — 잘림이 아니라 정밀도(5 · 6비트)가 문제.
 * - Compose Color.convert(Srgb) 는 0..1 로 자르고 8비트로 맞춘다(Color 생성자), ExtendedSrgb 로 옮기면 범위 밖 값이 남는다 — 'sRGB 밖' 판정에 쓴다.
 * - 측정 방법: 오프스크린은 `Bitmap.createBitmap(…, ColorSpace)` + Compose `Canvas(imageBitmap)` · `CanvasDrawScope` 로 그려 `getColor`(API 29),
 *   창은 PixelCopy 로 Display P3 비트맵에 읽기. 에뮬레이터는 광색역 화면이 아니고(12-01 Pixel_8_API_36 'supports wide color: 0'), 이번엔 Mac 스왑이 차서 띄우지 않았다.
 *
 * ### 색 관리 모드에서 다시 잼 (#198, 2026-12-11 — SM-A725F Android 14, debug, 사용자가 화면 모드를 바꿨다 되돌림)
 * - 삼성 화면 모드 값: '선명한 화면' = screen_mode_setting 4 · screen_mode_automatic_setting 1 → persist.sys.sf.native_mode 1 · SurfaceFlinger NATIVE ·
 *   구성 nowidecg. '자연스러운 화면' = 3 · 0 → native_mode 0 · SurfaceFlinger SRGB · 구성 widecg. 설정 앱(ScreenModePreferenceController.setScreenMode)이
 *   설정값을 쓰고 SemMdnieManager.setScreenMode · setDisplayColor 를 직접 부른다 — services.jar 쪽 옵저버(SemMdnieManagerService.setting_is_changed)는
 *   읽기 모드 · 화이트 밸런스만 다뤄, adb 로 설정값만 써서는 모드가 바뀌지 않을 것으로 보고 사용자에게 설정 앱에서 바꿔 달라고 했다(직접 시험하지 않음).
 * - '자연스러운 화면' 결과(2번 카드 · SurfaceFlinger 덤프 · screencap):
 *   ① Configuration true · Display true. WIDE 창 PixelCopy: P3 빨강 (1.000, 0.000, 0.000) · P3 초록 (0.000, 1.000, 0.000) · 원문 VividP3Red
 *      (1.000, 0.051, 0.051) — 살아남. sRGB 대조군은 두 모드 같음, DEFAULT 창은 '선명한 화면' 과 같은 값으로 잘림.
 *   ② WIDE 창 버퍼 = RGBA_8888_UBWC · dataspace DISPLAY_P3(0x088a0000), DEFAULT = RGBA_8888_UBWC · V0_SRGB. 합성은 둘 다 HWC(Device).
 *      창이 WIDE 인 동안 디스플레이 색 모드 SRGB → DISPLAY_P3. 8비트 P3 라 F16 버퍼는 쓰지 않았다 — 원문의 '대역폭 · 전력' 중 대역폭은 이 기기에서
 *      버퍼 크기 차이로 나타나지 않았고 전력은 재지 않았다.
 *   ③ screencap PNG: DEFAULT 는 sRGB 청크 + sRGB 값, WIDE 는 iCCP 'Display P3 Gamut with sRGB Transfer'(원색 rXYZ 0.5151, 0.2412) + P3 값
 *      (P3 빨강 칸 (1, 0, 0), sRGB 빨강 칸 (0.918, 0.200, 0.137)). ICC 를 보지 않는 비교 도구에는 같은 sRGB 칸이 두 캡처에서 다르게 읽힌다.
 *   ④ 빨강→초록 그라데이션 가운데(창): DEFAULT P3(0.500, 0.500, 0.149) = sRGB 에서 섞음, WIDE P3(0.687, 0.593, 0.219) = P3 에서 섞음
 *      (예상 0.502/0.502/0.149 · 0.688/0.593/0.219 — WideGamutLab.naiveMixIn). 4번 카드의 '섞는 공간은 그리는 곳' 이 창에서도 같다.
 *   원문 조건(window.isWideColorGamut)은 이 모드에서도 DEFAULT 창에서 false → 켜지지 않음, 고친 조건(Configuration)은 켠다.
 * - '선명한 화면'(모드를 바꾸기 전, 같은 날 같은 화면): 그라데이션 가운데 두 모드 P3(0.500, 0.500, 0.149), screencap 은 sRGB 청크.
 *   되돌린 뒤 다시 잰 것은 SurfaceFlinger 덤프까지(이후 기기 연결이 끊김): WIDE 요청에도 창 버퍼 V0_SRGB · 디스플레이 NATIVE(#181 과 같음).
 * - release 는 이번에 재지 않았다(창 합성 경로라 #181 처럼 같을 것으로 보지만 미확인).
 */
