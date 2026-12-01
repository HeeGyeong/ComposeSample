package com.example.composesample.presentation.example.component.ui.shader

/**
 * AGSL Shader Live Tuning 예제 참고 자료
 *
 * ## 개요
 * AGSL(Android Graphics Shading Language, SkSL 기반)로 작성한 `RuntimeShader` 를
 * Compose 의 `graphicsLayer { renderEffect = ... }` 에 연결해 실시간으로 튜닝한다.
 *
 * - 출처: https://hotswan.dev/blog/compose-agsl-shader-tuning
 * - 공식 문서: https://developer.android.com/develop/ui/views/graphics/agsl
 * - RuntimeShader: https://developer.android.com/reference/android/graphics/RuntimeShader
 *
 * ## 핵심 API (모두 API 33+ / Android 13 TIRAMISU)
 * - `android.graphics.RuntimeShader(source)` — AGSL 소스를 컴파일. 잘못된 소스는 생성자에서 예외
 * - `RuntimeShader.setFloatUniform(name, ...)` — uniform float/float2 값 주입.
 *   소스에 없는 uniform 이름을 set 하면 IllegalArgumentException — 이라고 문서에 있지만, 플랫폼이 그 메시지를 만들다 깨진 문자열을
 *   JNI(NewStringUTF)에 넘겨 **디버깅 가능 앱은 CheckJNI 네이티브 abort**(catch 불가). release 는 이름이 깨진 IAE.
 *   `createRuntimeShaderEffect(shader, 없는 이름)`도 같다. 타입만 다르면(float2 에 값 하나) abort 없이 IAE, 선언만 하고 안 쓴 uniform 은
 *   예외 없음, 주석 안 선언은 없는 이름(Pixel Tablet API 35 에뮬 debug 계측 프로브, 2026-11-18)
 * - `RenderEffect.createRuntimeShaderEffect(shader, "contents")` — 셰이더를 RenderEffect 로 래핑.
 *   두 번째 인자는 하위 콘텐츠를 받을 `uniform shader` 의 이름
 * - `android.graphics.RenderEffect.asComposeRenderEffect()` — Compose 의 renderEffect 로 변환
 *
 * ## 패턴 메모
 * - 셰이더 소스 라이브 편집: `remember(shaderSource) { runCatching { RuntimeShader(src) } }`
 *   → 소스 텍스트가 바뀔 때만 재컴파일, 컴파일 에러는 exceptionOrNull().message 로 표시
 * - uniform 실시간 반영: `graphicsLayer { }` 람다에서 상태(time/슬라이더)를 읽고 매 프레임 set →
 *   상태 변화 시 draw 람다가 다시 실행됨. size(graphicsLayer scope) 로 resolution 전달
 * - 애니메이션 시간: `withFrameNanos` 누적 dt(초) × speed 배속
 * - 방어 코드: 편집한 소스의 선언을 읽어(AgslSourceNames.kt — 주석 제외) 이 화면이 넘기는 이름(resolution · time · noiseScale ·
 *   colorShift · contents)이 하나라도 없으면 셰이더를 넘기지 않고 경고를 띄운다. 타입 불일치는 graphicsLayer 안 runCatching 이
 *   받아 renderEffect = null (원본 콘텐츠 표시). 2026-11-18 전에는 runCatching 만 있어, 이름을 일관되게 바꾸면(noiseScale → scale,
 *   컴파일 성공) debug 앱이 `RuntimeShader.nativeUpdateUniforms` 에서 abort 로 죽었다(AGSL-NAME-ABORT-01)
 *
 * ## 제약 / 분기
 * - minSdk 24 환경이므로 `Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU` 분기 후
 *   미지원 단말은 placeholder UI 표시. 실제 셰이더 코드는 `@RequiresApi(33)` 로 격리
 *
 * ## 기존 예제와의 차별점
 * - GraphicsLayerExample: BlendMode / ColorFilter 위주
 * - 본 예제: AGSL(SkSL) 셰이더 코드 작성 + uniform 전달 + 라이브 재컴파일이 핵심
 */

/**
 * RuntimeColorFilter 카드 참고 자료 (#180, 2026-12-01 — AgslShaderTuningExampleUI 아래 ①~⑤,
 * RuntimeColorFilterCards.kt · RuntimeColorFilterApi36.kt · RuntimeColorFilterLab.kt)
 *
 * ## 출처
 * - 원문: Arda Kazancı, "Jetpack Compose 1.13 and Android Graphics: MeshGradientPainter, MorphPolygonShape, Progressive Blur, and
 *   RuntimeColorFilter"(Android Weekly #753 — ADS 'Elevate your apps with the latest graphics features' 정리. #179 drawMesh 리본과 같은 글)
 *   https://ardakazanci.com/posts/new-graphics-features-in-jetpack-compose-and-android/
 * - RuntimeColorFilter(API 36): https://developer.android.com/reference/android/graphics/RuntimeColorFilter
 * - 플랫폼 소스(android-16.0.0_r1): https://android.googlesource.com/platform/frameworks/base/+/refs/tags/android-16.0.0_r1/
 *   graphics/java/android/graphics/Paint.java — setColorFilter(같은 객체면 캐시 mNativeColorFilter 를 그대로 둔다) · getNativeInstance(필터의
 *   네이티브 핸들이 바뀌었을 때만 nSetColorFilter) / libs/hwui/jni/Paint.cpp setColorFilter(그 순간의 colorFilter->getInstance() 를 SkPaint 에) /
 *   libs/hwui/ColorFilter.h RuntimeColorFilter::updateUniforms(빌더 값을 바꾸고 discardInstance — 필터 쪽 사본만 버림, 핸들은 그대로)
 * - Compose 소스(1.13.0): ui-graphics AndroidColorFilter.android.kt(asComposeColorFilter — RuntimeColorFilter 는 equals 없는 불투명 래퍼) ·
 *   CanvasDrawScope.configurePaint(`if (this.colorFilter != colorFilter) this.colorFilter = colorFilter`) · ui LayoutNodeDrawScope(Owner 하나에
 *   CanvasDrawScope 하나 — "a single ComponentDrawScope is shared across composables") · Clip.kt(clipToBounds = graphicsLayer(clip = true)) ·
 *   foundation Image.kt(Layout 에 clipToBounds — Image 는 늘 자기 레이어)
 *
 * ## 실측 (Pixel 8 API 36 에뮬레이터 debug · release(디버그 키 서명 · speed 컴파일) — 판정은 둘이 같음)
 * - ① 기본: 원문의 그레이딩 셰이더를 Image(colorFilter = filter.asComposeColorFilter())로. 소프트웨어 Canvas 에 같은 필터로 그린 그림 =
 *   CPU 식(96,000 픽셀 중 차이 0). 화면(GPU) 칸은 회색 여덟 칸 가운데 색 8개가 CPU 그림과 같고, 다른 곳은 칸 경계뿐이다
 *   (Image 는 줄인 뒤 필터를 걸고, CPU 그림은 필터를 건 뒤 줄인다 — 비선형이라 경계만 다름)
 * - ② inColor 는 프리멀티플라이드: 'rgb 를 불투명으로' 필터에 흰색 a = 255 · 128 · 64 → 255 · 128 · 64. 회색 #D0D0D0 a = 1 · 0.5 · 0.25 를 검은
 *   바탕에 — ×a 판 (109,164,216) · (101,11,71) · (27,4,27), 안 곱한 판 (109,164,216) · (201,23,142) · (108,16,107), CPU 식과 같은 값(PixelCopy).
 *   원문 셰이더는 밝기도 프리멀티플라이드 rgb 로 재서 같은 회색도 반투명할수록 어둡게 재진다 — 색상이 청록 → 분홍 → 남색으로 바뀐다
 * - ③ 하위 트리: drawWithContent 안 saveLayer(Paint 색 필터) — 글자 · 이모지 · 그라데이션 · 버튼이 한꺼번에(레이어 한 장 비용)
 * - ④ 원문의 Skia 함정은 참이다. 소프트웨어 Canvas: 값만 1 로 · 같은 객체 다시 넣기 → (128,128,128) 옛 값, null 뒤 다시 · 새 Paint →
 *   (241,26,158), 다시 0 으로 → null 뒤 넣었던 Paint 는 분홍 그대로. 화면(0.5 로 처음 그린 뒤 0 → 1, debug 3회 · release 2회 같음):
 *   A android Paint 같은 필터 다시 넣기 — 그리기 2 · #B94D8F(0.5)에 멈춤 / B null 뒤 다시 — 바뀜 / C Image(값마다 새 래퍼, 옆 칸과 함께) — 바뀜 /
 *   D Image(래퍼 하나) — 그리기 0 · 멈춤 / E graphicsLayer renderEffect(값마다 새 효과) — 그리기 0(레이어 속성만) · 바뀜 /
 *   F C 와 같은 Image 를 혼자 — 그리기 2 · 회색에 멈춤 / G 혼자 + 필터 둘 번갈아 — 바뀜.
 *   F 의 이유(소스): Image 는 자기 레이어만 다시 기록되고, 그 그리기는 창 하나가 함께 쓰는 fillPaint 를 지난다. 래퍼가 새것이라 configurePaint 가
 *   android Paint.setColorFilter(같은 필터)를 부르지만 Paint 는 같은 객체면 캐시를 비우지 않는다 — A 와 같은 함정. C 가 바뀐 것은 같은 프레임에
 *   다른 그리기(슬라이더 등)가 fillPaint 의 필터를 바꿔 놓아서다 — 화면 구성에 기대는 동작이라 처방으로 쓰지 않는다.
 *   RuntimeShader 는 이 함정이 없다(형제 확인, 같은 소스): RuntimeShader.setFloatUniform 은 Java 쪽 Shader.discardNativeInstance 로 핸들을
 *   버려, 다음 그리기에서 Paint.getNativeInstance 가 '핸들이 바뀜' 을 보고 새로 넣는다. RuntimeColorFilter 는 네이티브 쪽 사본만 버리고 Java 핸들은
 *   그대로라 Paint 가 바뀐 줄 모른다 — 같은 객체에 유니폼을 바꿔 쓰는 스크래치 아트(ShaderBrush)는 그래서 괜찮다.
 *   처음 짠 판에는 'C 에 graphicsLayer() 하나 더' 칸이 있었다 — 그것도 바뀌어 원인을 찾다 Image 가 이미 자기 레이어라는 것(clipToBounds)을 확인했고,
 *   그 칸을 '혼자 다시 그려지게(F)' 로 바꿨다. 그리기 횟수도 처음엔 Image 바깥(부모 레이어)에서 세서 D 가 '그리기 2' 로 보였다 → painter 안에서 센다
 * - ⑤ 파싱: release 3회 — 같은 문자열 17~31µs · 매번 다른 문자열 17~32µs(문자열 기준 캐시 없음) · 만들어 둔 필터의 setFloatUniform 0.46~0.83µs
 *   → 29~36배. RuntimeShader(같은 그레이딩) 20~34µs. 프로세스 첫 생성 215µs(debug 97~258µs — 어느 카드가 먼저 만드냐에 따라).
 *   원문의 '인스턴스마다 수백 µs' 는 이 에뮬(호스트 CPU)에서 수십 µs, 비율은 원문의 약 40배와 비슷하다
 * - API 33~35: RuntimeColorFilter 카드 대신 안내 카드 한 장(Pixel Tablet API 35 debug · release, 크래시 0)
 * - HotSwan: RuntimeColorFilterApi36 · ColorGradeMath · RuntimeColorFilterLabKt 제외(CPU 거울 루프 12,666ms → 20.6ms 등 — ComposeHotReloadGuide.md)
 * - 테스트: RuntimeColorFilterLabTest 9(JVM — 기대 색은 위 기기 값) · RuntimeColorFilterProbeTest 3(API 36 계측 — 입력 프리멀티플라이드 ·
 *   같은 Paint 캐시 · 소프트웨어 = CPU 식. 플랫폼이 캐시를 고치면 두 번째가 깨진다)
 */

/**
 * 스크래치 아트 예제 참고 자료 (ScratchFoilExampleUI · ScratchFoilLab.kt)
 *
 * ## 개요
 * 매 프레임 바뀌는 셰이더 배경 위에서 '긁기'를 하려면 획이 색을 들 수 없다 → 배경을 통째로 그리고,
 * 그 위 검은 판을 오프스크린 레이어에 그려 획마다 `BlendMode.Clear` 로 구멍을 낸다.
 * 배경은 `ShaderBrush` 하위 클래스가 AGSL `RuntimeShader` 를 돌려주고, 기울기는 uniform 하나로 넘긴다.
 *
 * - 출처: Manuel Mato, "How a holographic foil effect works in Jetpack Compose"(ProAndroidDev, Android Weekly #751)
 *   https://proandroiddev.com/how-a-holographic-foil-effect-works-in-jetpack-compose-9535d621c055
 *   (셰이더 전문은 gist 임베드라 확보하지 못했다 — 본문 코드 조각과 설명으로 대조)
 * - ShaderBrush: https://developer.android.com/reference/kotlin/androidx/compose/ui/graphics/ShaderBrush
 * - BlendMode: https://developer.android.com/reference/kotlin/androidx/compose/ui/graphics/BlendMode
 * - CompositingStrategy: https://developer.android.com/reference/kotlin/androidx/compose/ui/graphics/CompositingStrategy
 * - 움직임 센서(TYPE_GAME_ROTATION_VECTOR): https://developer.android.com/develop/sensors-and-location/sensors/sensors_motion
 * - Compose 단계(그리기 단계에서 상태 읽기): https://developer.android.com/develop/ui/compose/phases
 *
 * ## 원문과의 대조
 * - 원문 셰이더(약 100줄)는 네 겹(fbm 도메인 워핑 굴곡 · 박막 간섭 색 · 빛 띠 · 글리터)이다. 이 예제는 박막 간섭 색
 *   (두께 0.45~1.95, RGB = 650·530·450nm 비율의 cos)과 빛 띠(screen 합성)만 짧게 옮겼다 — 셰이더 수학은 범위 밖.
 * - 원문의 "캔버스 크기가 같은 동안 같은 셰이더를 쓰는 ShaderBrush" 는 **ShaderBrush 의 기본 동작**이다.
 *   ui-graphics 1.12.1 `ShaderBrush.applyTo` 가 `createdSize != size` 일 때만 `createShader(size)` 를 부른다.
 *   하위 클래스가 할 일은 RuntimeShader 를 필드로 들고 createShader 에서 해상도만 넣어 같은 객체를 돌려주는 것.
 * - 원문 필터 두 줄(`smoothed += (target - smoothed) * alpha` · 보이지 않는 변화면 null)에 더해, 기울기를 위쪽 벡터의
 *   x · y 성분이 아니라 **중립 자세에 수직인 두 축**으로 잰다. 세워 든 기기(위쪽 = 화면 y)를 앞뒤로 θ 기울이면
 *   y 성분은 1 - cosθ(10° 에 0.015)만 바뀌어 거의 반응하지 않는다(단위 테스트로 고정).
 * - API 33 미만: 원문은 움직이는 그라데이션 흉내를 '파스텔이고 기울기에 거의 반응 안 함'으로 뺐다 → 정적 그라데이션.
 *
 * ## 측정 (Pixel Tablet API 35 에뮬레이터 debug 3회 · release 1회(디버그 키 서명) — 결과 PROBE 고유 12줄 동일)
 * - 보드: 긁기 · 기울기 모두 리컴포지션 1(첫 컴포지션)에서 늘지 않음, createShader 1. 누운 자세에서 센서 이벤트
 *   918 개를 받는 동안 내보냄 0 → 그리기도 그대로. 가속도 (4.9, 0, 8.5) 로 30° 기울이면 기울기 (1.0, 0.0)(= 2 × sin30°)
 * - 레이어 비교(같은 배경 · 판 · 획, 세로선 위 픽셀): saveLayer (230,180,246) · Offscreen (229,177,244) = 배경 색,
 *   **레이어 없음 (0,0,0) 검정** — 상자에 clip(graphicsLayer)이 있어도 막지 못한다(graphicsLayer 는 그리기 목록이지
 *   오프스크린 버퍼가 아니다). ui/graphics 의 Pixelate 함정 ②(레이어 없는 DstIn → 검은 띠)와 같은 원리
 * - ShaderBrush 수명: remember 한 브러시는 리컴포즈 10회에 createShader 0 · 컴파일 0 · 그리기 0, 크기 바꾸기에
 *   createShader 1 · 컴파일 0. 매번 새 브러시는 리컴포즈 10회에 createShader 10 · **셰이더 컴파일 10** · 그리기 10
 * - 그리기는 레이어 단위: '리컴포즈 n' 글자를 미리보기 상자(clip) **안**에 두었을 때는 remember 한 브러시도
 *   그리기 10 이었다(createShader 0). 같은 레이어 안의 글자가 바뀌면 drawBehind 도 다시 돈다 → 글자를 밖으로 뺐다
 * - 기울기 읽는 위치(8자 궤적 120 프레임): drawBehind 안 → 리컴포지션 0 · 그리기 120, 컴포지션 → 120 · 120
 * - 필터 고정 입력(시드 167, 200 개 · 잡음 ±0.003): 탁자 — 필터 없음 200 · 저역 통과만 200 · 저역 통과 + 문턱 1
 *   (첫 값=중립에도 잡음이 있어 한 번 넘는다). 20° 기울인 뒤 멈춤 — 200 · 200 · 101, 멈춘 동안 100 · 100 · 7
 * - 수명: 화면이 보이는 동안 sensorservice 활성 연결 1(TiltSensorHub), 홈으로 나가면 0(LifecycleResumeEffect 의
 *   onPauseOrDispose). 시스템 애니메이션 꺼짐(animator_duration_scale 0)이면 연결 0 · 받음 0 · 8자 재생 안 함
 * - 측정 중 발견한 화면 버그: 8자 재생 중 모드 칩을 누르면 두 방식의 횟수가 섞였다(에뮬레이터 소프트웨어 렌더링은
 *   120 프레임에 4초 이상) → 측정 중 칩 비활성 + 시작할 때의 모드를 결과에 기록
 * - Pixel 4 API 30 에뮬레이터(정적 그라데이션 폴백): 카드 3 · 4 · 5 의 횟수가 위와 같다(셰이더 컴파일만 0 → '—').
 *   레이어 비교도 같다 — saveLayer · Offscreen (140,84,185) 그라데이션, 레이어 없음 (0,0,0)
 * - 화면 회전: 자동 회전이 켜진 API 30 에서 기울이다 가로로 돌면 보드 크기가 바뀌어 createShader 1 → 3(가로 · 다시 세로)
 *   — ShaderBrush 의 크기별 캐시대로다. BlogExampleActivity 는 회전을 직접 처리해(configChanges) 다시 만들어지지 않고
 *   onResume 도 없다 → 처음엔 화면 회전 값을 onResume 에서만 읽어 가로에서 축이 틀렸다. 지금은 구성(orientation)이
 *   바뀌면 다시 읽고 그 자세를 새 중립으로 잡는다
 * - 축 대응: 처음 작성한 ROTATION_90/270 대응이 서로 뒤바뀌어 있었다(단위 테스트도 같은 틀린 값을 고정하고 있었다).
 *   Display.getRotation 문서(기기를 반시계로 90° → ROTATION_90)대로 '세워 든 기기의 위쪽 = 화면 위쪽' 으로 테스트를
 *   다시 썼고, 기기에서도 가속도 (+g, 0, 0)(오른쪽 변이 위)에 ROTATION_90 이 되는 것을 확인했다. 가로 상태의 기울기
 *   방향까지는 에뮬레이터에서 확인하지 못했다(가속도만 바꾸면 회전 벡터 융합이 몇 초 늦게 따라오고, 가로에서는 보드 카드가
 *   화면 밖이라 LazyColumn 이 해제한다)
 *
 * ## 관련 예제
 * - 자유 곡선 그리기(획 · undo): ui/canvas FreehandDrawingExampleUI
 * - 센서 융합 · 화면 회전에 따른 축 재배치: system/platform/sensor SensorFusionCompassExampleUI
 * - 레이어 없는 BlendMode 의 검은 띠: ui/graphics PixelateExampleUI
 */
