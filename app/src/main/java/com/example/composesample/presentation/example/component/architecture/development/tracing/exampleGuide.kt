package com.example.composesample.presentation.example.component.architecture.development.tracing

/**
 * Perfetto 커스텀 트레이스 예제 참고 자료
 *
 * ## androidx.tracing (Trace)
 * - 공식 문서: https://developer.android.com/topic/performance/tracing/custom-events
 * - Perfetto: https://developer.android.com/topic/performance/tracing
 *
 * 핵심 개념:
 * - Trace.beginSection(label) / Trace.endSection() — 동기 구간을 표시. 반드시 "같은 스레드"에서
 *   페어링돼야 한다(스레드별 스택으로 관리됨). 코루틴이 멀티스레드 디스패처(Default/IO)에서
 *   suspend 후 재개될 때 다른 워커 스레드로 옮겨갈 수 있어, suspend 경계를 넘어 begin/end 를
 *   나눠 호출하면 페어링이 깨질 수 있다.
 * - Trace.beginAsyncSection(label, cookie) / Trace.endAsyncSection(label, cookie) — 스레드가 아니라
 *   (label, cookie) 조합으로 상관관계를 맺는다. 스레드가 바뀌어도 안전해 코루틴처럼 스레드를
 *   넘나드는 비동기 작업의 구간 표시에 적합하다.
 * - Trace.setCounter(name, value) — 시간에 따라 변하는 값(활성 코루틴 수 등)을 카운터 트랙으로 기록.
 * - Trace.isEnabled() — 현재 시스템 트레이싱이 켜져 있는지 확인. 트레이스 라벨 계산 비용이 크다면
 *   이 값으로 가드해 오버헤드를 줄일 수 있다.
 *
 * 편의 API:
 * - trace(label) { ... } 확장 함수는 try/finally 로 beginSection/endSection 을 자동 페어링해준다.
 *   1.x 에서는 tracing-ktx 에 있었지만 2.0 부터는 tracing-android 본체의 같은 TraceKt 로 옮겨져
 *   별도 의존성 없이 쓸 수 있다(tracing-ktx 2.0.3 은 빈 껍데기). 이 예제는 스레드 페어링 함정을 직접
 *   보여주는 것이 목적이라 쓰지 않았다 — 쓰더라도 동기 구간에 한정해야 한다.
 *
 * 2.0.3 상향 (2026-09-29):
 * - KMP 분리로 tracing → tracing-android 로 해석된다. Trace 정적 메서드 시그니처는 1.2.0 과 동일(바이너리 호환)
 * - 신규 setCounter(String, Long) 오버로드는 SDK 가드 없이 API 29+ 경로만 탄다 — minSdk 24 에서는 Int 버전을 쓸 것
 * - 상향 전후 atrace 실측 동일: 동기 B 8건, 비동기 S/F 8/8, 카운터 트랙 기록
 *
 * 실측 결과 (2026-08-17, 이 프로젝트 debugRuntimeClasspath/debugCompileClasspath 대조):
 * - androidx.tracing:tracing:1.2.0 은 이미 다른 라이브러리(profileinstaller 등)를 통해
 *   런타임 클래스패스에는 전이 해석돼 있었지만, 컴파일 클래스패스에는 없어 Trace 클래스를 코드에서
 *   직접 참조하려면 build.gradle 에 명시적 의존성 선언이 필요했다.
 *
 * ## tracing 2.0 — tracing-wire 로 앱이 직접 쓰는 트레이스 (#124, 2026-10-30)
 * - 릴리스 노트: https://developer.android.com/jetpack/androidx/releases/tracing
 * - Perfetto TrackEvent·flow: https://perfetto.dev/docs/instrumentation/track-events
 * - TracePacket 필드: https://perfetto.dev/docs/reference/trace-packet-proto
 * - 파일 열기: https://ui.perfetto.dev/
 *
 * 구성(CoroutineTraceLab.kt · CoroutineTracingViewModel.kt · CoroutineTracingCard.kt):
 * - TraceDriver(context, TraceSink(context, fileProvider = { file }), isCategoryEnabled = { true }) — 시스템 atrace 가 아니라
 *   앱 프로세스가 Perfetto 프로토 파일을 직접 쓴다. 파일 이름은 File.createPerfettoFile(prefix)(같은 초면 -1, -2 …).
 *   close() 가 큐를 비우고 파일을 닫는다. PerfettoTracer·TraceContext 생성자는 @RestrictTo 라 TraceDriver.tracer 로만 얻는다.
 * - tracer.traceCoroutine(category, name) { } — 내부 CoroutinePropagationElement(ThreadContextElement)가 코루틴이 멈출 때
 *   그 스레드에서 구간을 닫고, 재개된 스레드에서 같은 이름·flow id 로 다시 연다 → 트랙마다 BEGIN/END 가 맞고 조각들이 flow 로 이어진다.
 * - 토큰: 구조가 끊긴 작업(다른 스코프·콜백 스레드)은 tokenFromCoroutineContext()(@DelicateTracingApi) 나
 *   tokenForManualPropagation()(@ExperimentalContextPropagation) 을 양쪽 구간에 넘겨야 같은 flow id 를 쓴다. 토큰이 없으면 새 flow id.
 * - 같은 Tracer 의 동기 beginSection(…).close() 를 다른 스레드에서 부르면 ThreadTrack.assertThreadIdWhenNotOptimized 가
 *   IllegalArgumentException("Invariant violation…")을 던진다. tracing-android consumer 규칙(-assumenosideeffects)이 R8 축소
 *   빌드에서 이 검사를 지운다(이 프로젝트 release 는 축소를 꺼서 debug·release 모두 던졌다).
 * - 의존성만 넣어도 생기는 것: tracing-wire 매니페스트의 App Startup ConnectedProfilerTracingInitializer 가 프로세스 시작마다
 *   TraceSink(context) 로 no_backup/perfetto_traces 에 빈 파일을 만들고(지우지 않음 — 쌓인다) Tracer.setGlobalTracer 를 부른다.
 *   이 앱은 AndroidManifest 의 InitializationProvider 에서 그 meta-data 를 tools:node="remove" 로 뺐다(WorkManager 초기화와 같은 자리).
 *   exported 리시버 ConnectedProfilerTracingReceiver(android.permission.DUMP — 셸 전용)는 남는다.
 *
 * 실측 (2026-10-30, Pixel 4 API 30 에뮬, debug 3회·release 2회 같음):
 * - ① traceCoroutine 8개(Default, delay 2번): 구간마다 3조각이 스레드 2~3개 트랙에, flow id 1개 · 트랙마다 BEGIN=END · 스레드가 바뀐 코루틴 5~8/8
 * - ② 동기 beginSection 을 delay 너머로: close() 예외 수 = 스레드가 바뀐 수(5~8/8) · 파일에 BEGIN 8, END 가 모자란 트랙 3~4
 * - ③ 자식 코루틴·토큰 없음: 끊김(자식이 도는 동안 부모 이름 조각이 4개로 다시 열림) · 다른 스코프·토큰 없음: 끊김 ·
 *   tokenFromCoroutineContext(): 연결 · tokenForManualPropagation()(콜백 스레드): 연결
 * - 초기화 제거 전 새로 설치 후 세 번 실행 → 0바이트 파일 3개, 제거 후 → 0개 · Tracer.global 은 스텁
 * - 기기 안 파서(CoroutineTraceLab.parseTraceFile)와 꺼낸 파일을 읽은 독립 파이썬 파서의 패킷·조각·연결 수가 같았다(패킷 38).
 *   카테고리를 모두 켜면 TraceContext.flush 가 메타 구간 'flush' 하나를 남긴다.
 *
 * ## 리컴포지션 원인 트레이싱 — runtime-tracing 1.13 (#190, 2026-12-10)
 * - Compose November '26 릴리스 블로그(2026-11-18, 리컴포지션 트레이싱 절): https://developer.android.com/blog/posts/jetpack-compose-november-2026-release
 *   "For each read and write affecting composition, it records the state's string representation and stack trace …
 *    make sure to disable it when investigating your app's performance."
 * - 릴리스 노트: https://developer.android.com/jetpack/androidx/releases/compose-runtime
 * - 근거 소스: runtime-tracing 1.13.1 (ComposeTracingInitializer · RecompositionTracingReceiver · ComposeTracer),
 *   runtime 1.13.1 RecompositionTracer(@InternalComposeTracingApi — 앱은 직접 부르지 않는다), tracing-wire 2.0.5
 *   (ConnectedProfilerTracingInitializer · ConnectedProfilerTracingReceiver · TraceDriver)
 *
 * 구성(RecompositionTraceLab.kt · RecompositionTracingViewModel.kt · RecompositionTracingCard.kt · RecompositionCauseWriters.kt ·
 * RecompositionCostProbe.kt):
 * - 의존성: androidx.compose.runtime:runtime-tracing(BOM)을 debugImplementation 으로만(2026-12-10 사용자 승인). 매니페스트의
 *   RecompositionTracingReceiver 가 exported · 권한 없음이라 어느 앱이든 추적을 켤 수 있다. release 에는 클래스가 없어
 *   앱 코드는 이름(문자열)으로만 다루고, 카드는 '이 빌드에 없음' 을 보인다. 해석 diff: debug 컴파일 · 런타임에 runtime-tracing,
 *   debug 런타임의 wire-runtime 6.4.0 → 6.4.7(이 라이브러리의 CVE 제약). release 도 DEP-CURRENCY-52 의 app constraints 로 6.4.7 에 맞췄다.
 * - 두 스위치: ① 리컴포지션 추적(RecompositionTracingReceiver · START/STOP_RECOMPOSE_TRACING · 결과 1 성공/2 이미/3 실패)은
 *   RecompositionTracer 를 Recomposer · 스냅숏 쓰기 관찰자에 건다. ② in-process 추적(ConnectedProfilerTracingReceiver ·
 *   android.permission.DUMP — 셸만)은 전역 Tracer 의 범주를 켠다. 둘 다 리시버 컴포넌트 활성 여부로 저장된다.
 *   기록은 ②가 켜져 있어야 남는다 — RecompositionTracer 의 리스너는 범주가 꺼져 있으면 바로 돌아간다.
 * - 기록 내용: 'State read of {toString}' · 'State write of …'(추적 중인 스코프가 읽은 상태만) · 'Direct invalidation' 순간 이벤트에
 *   콜스택(TrackEvent 55 → frames{function_name, source_file, line_number}), 'Recompose group' 구간의 flow id 가 그 그룹을 연
 *   쓰기의 flow id 와 같다. 그룹 바로 안 구간 이름은 ComposeTracer 가 쓴 'fq 함수 이름 (파일:줄)'.
 * - 시작 초기화: ComposeTracingInitializer 의 dependencies() 가 ConnectedProfilerTracingInitializer 를 Class.forName 으로 직접 넣어,
 *   #124 에서 main 매니페스트로 뺀 초기화가 되살아난다(새로 설치 후 세 번 실행 → 0바이트 파일 3개). debug 매니페스트에서
 *   ComposeTracingInitializer meta-data 를 tools:node="remove" 로 빼고(→ 0개), 카드의 '준비' 가 AppInitializer.initializeComponent 로
 *   같은 초기화를 그때 돌린다. 켜 둔 상태(리시버 활성)면 카드를 열 때 자동으로. 대가: 카드를 열기 전 기록은 없다.
 * - 클래스는 앱 클래스 로더(Application.classLoader.loadClass)로 찾는다 — debug 에서 Class.forName(이름)이 같은 이름을
 *   한 줄에서는 찾고 다른 줄에서는 ClassNotFoundException 이었다(HotSwan 이 해석하는 ViewModel).
 *
 * 실측 (2026-12-10, Pixel 8 API 36 에뮬, debug):
 * - 원인 잇기: A 를 쓰면 다시 그린 그룹 = CauseReaderA · CauseReaderAB, B 를 쓰면 CauseReaderB · CauseReaderAB — 읽지 않은 리더는 없다.
 * - 쓴 줄: HotSwan 이 해석하는 함수의 쓰기는 스택 83프레임 중 인터프리터 17 · 앱 프레임 0. hotSwanCompiler.exclude 한
 *   ExcludedCauseWriter 는 bump(RecompositionCauseWriters.kt:20). debug 에서 원인 줄을 보려면 그 파일을 제외해야 한다.
 * - 읽기 비용(상태 51개 · 30프레임 중앙값, 조합마다 2~4번 번갈아): 둘 다 꺼짐 0.03~0.07ms · 리컴포지션 추적만 0.03~0.06ms ·
 *   범주만 0.03~0.10ms · 둘 다 2.86~4.46ms(나머지 세 조합의 수십 배).
 * - 파일: 범주만 켜면 읽기 · 쓰기 0, 함수 구간만(이벤트 평균 72바이트 · 비용 재기 한 번 +50KB). 둘 다 켜면 비용 재기 한 번에
 *   읽기 약 2,100개 · +5.8MB(읽기 하나 약 2.7KB — 스택), 카드를 1분쯤 쓰면 19MB. 앱 안 파싱 19MB 255ms. 옛 파일은 adb START 가
 *   지우기 전까지 남는다(열려 있는 파일은 남김).
 * - 켜 둔 상태는 install -r 뒤에도 남고 앱을 지우면 사라진다. 켜 둔 채 다시 시작하면 시작 때 파일이 생기지 않고 카드를 열 때 새 파일.
 * - 같은 파일(20.7MB)을 앱 안 파서와 독립 파이썬 파서(콜스택 · flow 디코드)로 읽어 이벤트 16,953 · 읽기 5,391 · 쓰기 80 ·
 *   그룹 282 · 직접 무효화 208 · 함수 구간 5,355 · 읽기 스택 중앙값 19 가 같았다.
 *
 * 결과를 실제로 보려면:
 * - Android Studio Profiler > System Trace 로 캡처하거나 `adb shell perfetto` 로 캡처한 뒤
 *   ui.perfetto.dev 에서 열면, beginSection/endSection 은 스레드 트랙 안의 중첩 슬라이스로,
 *   beginAsyncSection/endAsyncSection 은 스레드와 무관한 비동기 트랙으로, setCounter 는 카운터
 *   트랙으로 각각 표시된다. 이 예제는 캡처 없이도 "무엇이 기록되는지"를 화면에서 먼저
 *   확인할 수 있도록, 각 Trace 호출 시점의 스레드명/카운터 값을 그대로 로그로 보여준다.
 */

/**
 * ProfilingManager 예제 참고 자료 (#172, 2026-11-12)
 *
 * - 개요: https://developer.android.com/topic/performance/tracing/profiling-manager/overview
 * - 요청 방법: https://developer.android.com/topic/performance/tracing/profiling-manager/how-to-capture
 * - 트리거(API 36): https://developer.android.com/topic/performance/tracing/profiling-manager/trigger-based-capture
 * - 한도와 수집 동작: https://developer.android.com/topic/performance/tracing/profiling-manager/will-my-profile-always-be-collected
 * - 로컬 디버그 명령: https://developer.android.com/topic/performance/tracing/profiling-manager/debug-mode
 * - API: https://developer.android.com/reference/android/os/ProfilingManager
 * - androidx.core 빌더: https://developer.android.com/reference/androidx/core/os/package-summary
 * - Perfetto TracePacket 필드: https://perfetto.dev/docs/reference/trace-packet-proto
 * - 출처(Android Weekly #752): Sentry, "Android profiling now uses Perfetto via ProfilingManager"
 *   https://blog.sentry.io/android-profilingmanager-perfetto/
 *
 * 구성(ProfilingLab.kt · ProfilingManagerViewModel.kt · ProfilingManagerExampleUI.kt):
 * - 부하는 큰 JSON 을 Gson 으로 파싱하는 것. ProfilingManager 카드는 원문 사례처럼 일부러 메인 스레드에서(사용자 20,000명 × 8번),
 *   레거시 카드(Debug.startMethodTracingSampling / Debug.startMethodTracing)는 줄인 부하(2,000명 × 4번)를 백그라운드 스레드에서 —
 *   추적은 프로세스 전체에 걸리고, 전수 추적은 오래된 기기에서 메인 스레드를 몇 분씩 막을 수 있어서다(아래 API 30 실측).
 * - 요청은 androidx.core 1.15+ 의 StackSamplingRequestBuilder + requestProfiling(context, request, executor, listener)
 *   (이 앱은 core 1.20.0 — 새 의존성 없음). Kotlin 에서는 androidx.core.os.Profiling 이 @JvmName 파사드라
 *   최상위 함수 requestProfiling · registerForAllProfilingResults 로 부른다.
 * - API 35 타입(ProfilingResult · 빌더)은 @RequiresApi(35) 객체(ProfilingApi35) 안에서만 다루고, 밖으로는 앱 데이터 클래스
 *   (ProfilingOutcome)만 내보낸다 — 버전 분기 밖에서 API 35 타입 상태를 읽으면 그 미만 기기 release 에서 클래스 해석 오류가 날 수 있다.
 * - 결과 파일(.perfetto-stack-sample)은 앱 안에서 다시 읽는다(ProfilingLab.parseStackSampleFile — CoroutineTraceLab 의 ProtoReader 재사용):
 *   TracePacket.trusted_packet_sequence_id=10 · interned_data=12 · sequence_flags=13 · perf_sample=66,
 *   InternedData.function_names=5 · frames=6 · callstacks=7, PerfSample.pid=2 · tid=3 · callstack_iid=4. 콜스택은 바깥 → 안쪽.
 *
 * 실측 (2026-11-12, Pixel Tablet API 35 에뮬 debug · release(디버그 키 서명, AOT speed) / Pixel 4 API 30 에뮬 debug · release):
 * - 결과는 실제로 온다: 시스템의 perfetto_cmd 가 4초 세션을 열고 traced_perf(별도 프로세스)가 linux.perf 로 기록 →
 *   /data/misc/perfetto-traces/profiling/ 에 쓴 뒤 앱 files/profiling/profile_<태그>_<시각>.perfetto-stack-sample 로 넘겨준다.
 *   요청 → 콜백 6.0초(4초 + 후처리 약 2초), 2초 요청은 4.0초.
 * - 앱 프로세스 스레드(/proc/self/task/<tid>/comm): API 35 는 startMethodTracingSampling 에 'Sampling Profil'·'Trace writer po' 2개,
 *   startMethodTracing 에 'Trace writer po' 1개가 늘고, ProfilingManager 기록 중에는 0개(debug · release 매번 같음).
 *   API 30 은 샘플링에 'Sampling Profil' 1개 · 전수 0개(Trace writer 풀이 없다). 시작 직후 바로 읽으면 이름이 붙기 전이라
 *   프로세스 이름(e.composesample)으로 보였다 → 100ms 기다린 뒤 읽는다. 콜백 실행기는 메인 실행기로 — 새 실행기는 콜백 때
 *   스레드를 만들어 비교가 흐려진다.
 * - 파일: 레거시 샘플링 13~47KB · 전수 2.6~4.4MB(API 35, 앱이 씀), API 30 전수는 16MB 버퍼를 채운다(화면에 '버퍼 가득' 표시) /
 *   ProfilingManager 4초 34~75KB.
 * - Java 프레임 이름이 debug · release(비 debuggable, AOT speed) 모두 들어 있다: 메인 스레드 샘플 중 Gson 프레임 포함
 *   94 중 90 · 81 중 80(debug), 58 중 56 · 56 중 55 · 33 중 31 · 60 중 57(release). 맨 안쪽 Java 프레임 1위는 java.lang.StringFactory.newStringFromChars(JsonReader 문자열),
 *   그다음 JsonReader.nextQuotedValue · nextNonWhitespace 등. 다른 스레드 샘플은 HeapTaskDaemon(GC) · RenderThread.
 *   기기 안 파서와 꺼낸 파일을 읽은 독립 파이썬 파서가 패킷 328 · 샘플 314 · 메인 94 · Gson 90 · 순위까지 같았다.
 * - 부하 시간은 흔들린다 — 화면은 참고로만 두고 결정적인 값(스레드 · 파일 · 프레임 수)을 보인다. 레거시 카드(2,000명 × 4번):
 *   API 35 release 추적 없이 67~110ms · 샘플링 87~209 · 전수 1,058~1,280(12~18배), API 35 debug 는 전수도 44~118(차이 거의 없음),
 *   API 30 debug 추적 없이 40~334 · 전수 1,815~2,169, API 30 release(JIT) 전수 1,343~3,985.
 *   처음 설계(20,000명 × 8번 · 메인 스레드)로는 API 30 debug 전수 추적이 143초(추적 없이 2.2초)에 64MB 버퍼를 채웠다 → 지금 설계로 바꿨다.
 *   ProfilingManager 카드(메인 스레드, 20,000명 × 8번) 부하는 API 35 release 373~1,026ms.
 * - 거절: 기록 중 같은 앱의 두 번째 요청 → 3 ERROR_FAILED_PROFILING_IN_PROGRESS(15~28ms, 파일 없음).
 *   한도를 켠 상태에서 이 세션의 반복 요청 뒤 → 2 ERROR_FAILED_RATE_LIMIT_PROCESS(3~28ms). errorMessage 는 둘 다 null.
 * - 전역 수신기(registerForAllProfilingResults)는 requestProfiling 콜백과 별개로 같은 결과(성공 · 실패 모두)를 다시 받는다.
 * - ⚠️ 로컬 디버그: 공식 원복 명령 `device_config delete profiling_testing rate_limiter.disabled` 만으로는 한도가 다시 켜지지 않았다
 *   (put true → delete 뒤에도 계속 성공, put false → delete 하자 바로 2). 원복은 false 를 한 번 넣고 지운다.
 * - ProfilingResult.getTriggerType() 은 API 36 — API 35 에서 부르면 NoSuchMethodError(임시 프로브 실측).
 * - API 30: ② · ③ 버튼은 'API 35 이상에서만'으로 꺼지고 전역 수신기는 등록하지 않는다. release 로 진입 · 레거시 실행 · 나가기 · 재진입 크래시 0
 *   (이 API 30 에뮬 이미지는 dex2oat32 가 없어 AOT 컴파일이 안 된다 — release 는 JIT 상태로 확인).
 * - API 36 ProfilingTrigger 는 TRIGGER_TYPE_APP_FULLY_DRAWN · ANR 두 가지, android-37 SDK 에는 COLD_START · OOM · KILL_* 등이 더 있다(javap).
 *   ⑥ 카드는 처음에 기기가 없어 코드 형태만 뒀다 → #193 에서 API 36 에뮬로 실제 실행(아래 절).
 *
 * ## API 36 시스템 트리거를 실제로 받기 (#193, 2026-12-04 · ⑥ 카드, ProfilingTriggerLab.kt · ProfilingTriggerProbe.kt)
 * - 트리거: https://developer.android.com/topic/performance/tracing/profiling-manager/trigger-based-capture
 * - 로컬 디버그(시험 모드 device_config · cmd profiling_service): https://developer.android.com/topic/performance/tracing/profiling-manager/debug-mode
 * - 한도: https://developer.android.com/topic/performance/tracing/profiling-manager/will-my-profile-always-be-collected
 * - AOSP Profiling 모듈(android16-release): https://android.googlesource.com/platform/packages/modules/Profiling/+/refs/heads/android16-release/service/java/com/android/os/profiling/
 *   ProfilingService.java(startSystemTriggeredTrace · processTriggerInternal · addTrigger · removeProfilingTriggers) · Configs.java(generateSystemTriggeredTraceConfig)
 * - 트리거를 보내는 곳(frameworks/base android16-release): services/core/java/com/android/server/am/ActivityManagerService.java
 *   (onReportFullyDrawn — ApplicationStartInfo 가 START_TYPE_COLD 일 때만 APP_FULLY_DRAWN) · services/core/java/com/android/server/am/AnrHelper.java
 *   (appNotResponding 을 끝낸 뒤 ANR) · 계기: Android Weekly #755 Santiago Mattiauda 'Diagnostics and Telemetry'
 *
 * 소스로 확인한 동작(실측 전에 읽음 — 아래 실측과 모두 일치):
 * - 트리거는 사건 순간 상시 돌던 시스템 트레이스(perfetto 링 버퍼 32MB)를 --clone-by-name 으로 복제해 앱 몫만 남겨(trace_redactor) 넘긴다.
 *   그 트레이스는 트리거를 등록한 앱이 있을 때 18~30시간마다 무작위로 30분 돈다(DEFAULT_SYSTEM_TRIGGERED_TRACE_MIN/MAX_PERIOD_SECONDS ·
 *   30분 기본 길이) — 그 밖의 사건은 앱에 아무것도 알리지 않고 버린다. 시험 모드(device_config profiling_testing
 *   system_triggered_profiling.testing_package_name)는 하루짜리 트레이스를 곧바로 시작하고 그 패키지의 시스템 한도를 건너뛴다.
 * - 시험 모드는 켜는 순간 한 번 트레이스를 시작하려 하는데, 등록한 앱이 없으면 시작하지 않는다. addProfilingTriggers 는 트레이스를
 *   시작하지 않는다 → 등록 뒤에 켜야 한다.
 * - 쿨다운(setRateLimitingPeriodHours)은 트리거마다 마지막 수집 시각과 비교한다. 같은 종류를 다시 등록하면 마지막 시각 0 인 새 기록으로 바뀐다.
 * - IProfilingService 의 트리거 메서드는 모두 oneway — 시스템 쪽 실패는 앱에 돌아오지 않는다. 결과는 요청 콜백이 없어 전역 수신기로만,
 *   받는 쪽이 없으면 보관했다가 다음 registerForAllProfilingResults 때 넘긴다.
 * - 같은 프로세스에서 전역 수신기를 해제한 뒤 결과가 오면, 시스템은 파일을 넘기지만 앱 쪽 ProfilingManager 가 'No callbacks' 로 버린다
 *   (프레임워크 ProfilingManager.sendResult) — 이 예제는 화면이 열려 있는 동안만 수신기를 두므로, 트리거를 운영에 쓸 때는 공식 가이드처럼
 *   앱 시작 뒤 한 번 등록해 둔다. 이 경로는 재현 순서를 만들기 어려워 실측하지 않았다.
 *
 * 구성:
 * - 등록 · 제거(ProfilingApi36 — API 36 타입은 이 객체 안에서만), 사건 만들기 세 가지:
 *   ① 이 화면의 reportFullyDrawn(WARM 실행) ② '다음 콜드 스타트에서 보고' 예약 → '앱 프로세스 끝내기' → 런처에서 다시 실행하면
 *   MainActivity.onCreate 의 ProfilingTriggerProbe.reportIfArmed 가 첫 프레임 뒤 한 번 보고(예약이 없으면 아무 일도 하지 않음 — 프로세스
 *   시작 10초 안의 첫 생성만) ③ ANR — 클릭에서 메인 스레드를 15초 막는다. 막는 구간은 Trace.beginSection("cs193_main_block").
 * - 결과는 ④ 의 전역 수신기로 받아, 받은 시각을 flowOn(Default) 위쪽 map 에서 찍는다(메인이 막혀 있어도 넘겨받은 순간). 사건 시각은
 *   SharedPreferences 에 elapsedRealtime 으로 남겨 다음 프로세스에서 받아도 비교한다.
 * - 파일 읽기(parseTriggerTrace): Trace.packet=1 → TracePacket.ftrace_events=1 → FtraceEventBundle.event=2 → FtraceEvent.timestamp=1 ·
 *   print=3 → PrintFtraceEvent.buf=2. 앱 Trace 구간은 "B|<프로세스 id>|이름" 으로 들어온다(FtraceEvent.pid 는 스레드 id 라 프로세스는 문자열로 가른다).
 *   18MB 안팎이라 위치만 옮기는 커서(TraceCursor)로 읽는다. 기기 파일을 독립 파이썬 파서로 읽어 패킷 15,921 · ftrace 685,717 · print 168,198 ·
 *   구간 131.6초 · 프로세스별 구간 수까지 같았다. ⚠️ 첫 커서는 lengthEnd 를 `pos + varint()` 로 써서 길이를 읽기 전 위치에 더했다
 *   (wire type 3 오류) — 단위 테스트가 이것을 잡는지 버그를 되살려 확인했다(6 중 2 실패).
 * - HotSwan: 이 파서는 재작성 아래 기기 debug 에서 266초 → 파일 · 커서를 빼서 0.3~1.3초(app/build.gradle · ComposeHotReloadGuide.md).
 * - ApplicationStartInfo(API 35)로 이 앱의 최근 시작 기록(유형 · 이유 · 첫 프레임 · FULLY_DRAWN)을 같이 보인다 — 시스템이 APP_FULLY_DRAWN 을
 *   판단할 때 읽는 기록이다.
 *
 * 실측 (2026-12-04, Pixel_8_API_36 에뮬 — Profiling 모듈 versionCode 360527520, debug · release(디버그 키 서명, compile -m speed) 같은 결과):
 * - 이 이미지에는 문서의 `cmd profiling_service`(add-trigger · trigger 등)가 없다('No shell command implementation') · dumpsys 도 비어 있다
 *   → 시험 모드 device_config 와 logcat(perfetto FlushAndCloneSession · 'Wrote … profile_trigger_<종류>_<시각>') · ps 로 본다.
 * - 시험 모드 없이: 등록해도 perfetto 없음 → ANR 이 나도 결과 0, 앱에 알림 없음.
 * - 시험 모드: 등록 뒤 켜자 system_triggered_session perfetto 가 바로 떴다. 켠 뒤 등록하면 뜨지 않고 ANR 도 버려졌다(껐다 켜면 뜸).
 *   등록을 모두 지워도 이미 뜬 트레이스는 계속 돈다.
 * - ANR: 클릭이 터치 이벤트 처리 도중에 불려 그 이벤트 자체가 'Waited 5001ms for MotionEvent' 로 ANR — 화면을 더 누를 필요 없다
 *   (adb input tap 은 이벤트 처리가 끝날 때까지 돌아오지 않았다). 'Completed ANR … in 643~2,629ms' 뒤 복제, 막기 시작부터 결과까지
 *   8.6~17.3초. 호스트 과부하(부하 평균 80~108) 때 ANR 처리만 50.6초가 걸렸고, 그 뒤 대화상자가 '기다리기'를 눌러도 새 창으로 다시 떠서
 *   '앱 닫기'로 정리했다. 15초 멈춤에서 대화상자는 약 7초 떠 있다가 앱이 회복되자 스스로 닫혔다.
 * - 파일: 복제 원본 33.7~36.6MB(32MB 링 버퍼가 가득) → 앱 몫 16.8~20MB · .perfetto-trace. 담긴 구간 83~197초(시스템이 바쁠수록 짧다).
 *   앱 구간은 이 앱 것만(다른 앱 0) — 단 방금 끝낸 이 앱의 이전 프로세스 구간(39,018)도 남았다(앱 단위로 거른다). cs193_main_block 은
 *   매번 들어 있었고 시작 6.0~7.8초 뒤에 스냅숏이 끝났다.
 * - APP_FULLY_DRAWN: 이 화면(WARM)의 reportFullyDrawn 은 시스템이 'Fully drawn … BlogExampleActivity: +4m3s68ms' 를 남겨도 결과 없음,
 *   두 번째 호출은 로그도 없다(Activity 가 한 번만 보냄). 콜드 스타트(LaunchState COLD)의 보고는 'Fully drawn MainActivity +2s223ms' 직후
 *   복제(스냅숏 끝이 보고 0.4~1.0초 뒤 · bindApplication 포함) → MainActivity 에는 수신기가 없어 보관 → 이 화면을 열자 0.1초 만에 도착.
 *   ⚠️ 설치 직후엔 Glance 위젯의 MY_PACKAGE_REPLACED 수신기가 프로세스를 먼저 띄워(시작 기록 COLD · 브로드캐스트) 그 뒤 실행은 WARM 이다.
 * - 쿨다운 1시간: 첫 ANR 결과 · 54초 뒤 두 번째 ANR 은 버려짐 · 다시 등록하자 다음 ANR 결과(초기화). 쿨다운 0 은 연달아 받았다(시험 모드).
 * - APP_FULLY_DRAWN 만 제거: 콜드 스타트 보고('Fully drawn … +7s494ms')에도 복제 없음, ANR 은 결과. 모두 제거: ANR 도 복제 없음.
 * - 등록 없이 removeProfilingTriggersByType: 앱은 아무 일 없고 system_server 에 'Caught a RuntimeException from the binder stub
 *   implementation … NullPointerException … SparseArray.indexOfKey … ProfilingService.removeProfilingTriggers(ProfilingService.java:1196)'.
 *   clearProfilingTriggers 는 오류 없음.
 * - 앱이 죽어도: ANR 완료 직후 프로세스를 죽이자 복제는 그 뒤에 일어났고, 다음 프로세스에서 이 화면을 열자 0.5초 만에 왔다(이전 pid 의 구간 · 마커 그대로).
 * - 앱을 다시 설치(업데이트)해도 등록은 남았다 — 재등록 없이 ANR 결과.
 *
 * ## Java 힙 덤프 — 떠난 화면이 남긴 객체 세기 (#174, 2026-11-13 · ⑤ 카드, HeapDumpLab.kt)
 * - 요청 방법(JavaHeapDumpRequestBuilder · 결과 .perfetto-java-heap-dump):
 *   https://developer.android.com/topic/performance/tracing/profiling-manager/how-to-capture
 * - hprof 와의 차이(복제 프로세스에서 덤프 · 값 없는 참조 그래프):
 *   https://developer.android.com/topic/performance/tracing/profiling-manager/retrieve-and-analyze
 * - 공식 OOM 사례(정적 레지스트리에 남은 리스너): https://developer.android.com/topic/performance/tracing/profiling-manager/debugging-oom-example
 * - 한도: https://developer.android.com/topic/performance/tracing/profiling-manager/will-my-profile-always-be-collected
 * - 필드 정의(Perfetto): https://android.googlesource.com/platform/external/perfetto/+/refs/heads/main/protos/perfetto/trace/profiling/heap_graph.proto
 *
 * 구성: 작은 화면이 들어올 때 앱 전체 레지스트리(ScreenListenerRegistry, 정적 목록)에 LeakedScreenListener 를 등록하고,
 * '떠날 때 해제 안 함'이면 onDispose 에서 빼지 않는다. 화면을 5번 열고 닫은 뒤 힙 덤프를 받아 클래스 이름으로 인스턴스를 센다.
 * 앱 안 Debug.dumpHprofData 는 대조용 — cacheDir 에 쓰고 크기만 재고 바로 지운다(남은 공간 2GB 미만이면 실행하지 않음).
 *
 * 파일 읽기(parseJavaHeapDump — 기기 파일을 독립 파이썬 파서로 읽어 같은 수인지 대조, 3개 파일 모두 일치):
 * - TracePacket.heap_graph=56 → HeapGraph.pid=1 · objects=2 · field_names=4 · continued=5 · index=6 · roots=7 · location_names=8 · types=9.
 *   HeapGraphType.id=1 · class_name=3 · kind=7 · classloader_id=8 · HeapGraphObject.id=1 | id_delta=7 · type_id=2 ·
 *   reference_object_id=5(packed). 덤프 하나가 힙 그래프 패킷 43~292개로 나뉘어 온다.
 * - ⚠️ id_delta 의 기준은 패킷을 넘어 이어진다(첫 객체도 거의 id_delta) · 참조 id 에는 6번 필드(이름은 reference_field_id_base)를
 *   더해야 한다(proto 주석 "should be named reference_object_id_base"). 이 둘을 빼먹은 첫 파서는 참조가 대부분 허공을 가리켰다.
 * - ⚠️ 같은 클래스 이름이 타입 id 둘로 나오기도 한다(덤프에 따라 0~3,290개 이름) — 한쪽은 인스턴스 0. 그래서 이름으로 모아 센다.
 * - 필드마다 바이트를 복사하는 ProtoReader 대신 위치만 옮긴다(17~117MB · 객체 30만~557만 개).
 *   HotSwan 재작성 아래에서 이 파서는 debug 단위 테스트 10.3~38.6초(재작성 없이 47~72ms)라 파서 클래스 3개를 HotSwan 에서 뺐다
 *   (app/build.gradle · ComposeHotReloadGuide.md). 뺀 뒤 기기 debug 325~445ms · release AOT 58~80ms.
 *
 * 실측(Pixel Tablet API 35 에뮬 debug · release AOT — 같은 결과 / 앱 안 hprof 는 Pixel 4 API 30 에뮬 debug · release 도):
 * - 기록 방식: logcat 에 perfetto_hprof 'forking for <앱 pid>' 뒤 다른 pid 가 'dumping heap … finished'(0.3~2.4초) —
 *   공식 문서의 '복제(copy-on-write) 프로세스에서 덤프'와 같다. 요청 → 콜백 3.0~3.2초.
 * - 누수 5 → 덤프 5 · 해제 0 → 0 · **해제했어도 GC 요청 없이 찍으면 5** — 덤프에는 아직 수거되지 않은 객체도 들어간다
 *   (계측 프로브: 버린 표식 50개가 GC 없이 50 · Runtime.gc() 뒤 0). 그래서 카드는 덤프 전에 GC 를 요청한다(보장은 아님).
 * - ⚠️ 루트에서 참조만 따라가는 도달성으로는 정적 필드가 붙잡은 누수가 '닿지 않음'으로 나왔다 — 앱 클래스의 Class 객체 170개 중
 *   루트 0(부트 · zygote 클래스 27,435개는 STICKY_CLASS 루트), 그 Class 객체를 가리키는 참조도 0(클래스 로더의 클래스 표는 네이티브).
 *   그래서 이 예제는 도달성을 계산하지 않고 GC 뒤 인스턴스 수로 센다.
 * - 덤프 중 메인 스레드의 가장 긴 멈춤 29~48ms 는 요청 전 평소 값(16~60ms)과 구분되지 않았다. 앱 안 hprof 는 백그라운드
 *   스레드에서 불러도 덤프 내내 메인 스레드가 멈췄다 — API 30 release 650ms · 50MB, API 30 debug 1.8초 · 305~330MB(2회),
 *   API 35 debug(계측 프로브) 2.0~2.9초 · 238~557MB.
 * - 파일 크기: release 20~27MB(객체 36만~75만) · debug 105~117MB(객체 490만~557만 — 상위가 HotSwan 의 org.objectweb.asm.tree.* 객체,
 *   VarInsnNode 718,500 등). 원시 값 · 문자열 내용 · 배열 내용이 빠지는 것은 공식 문서 설명이고 이 예제에서 따로 재지 않았다.
 * - 한도: 힙 덤프 한 번 뒤 10분쯤 지난 요청이 3ms 만에 2(RATE_LIMIT_PROCESS)로 거절됐다. 측정은 ③ 카드의 device_config 로 한도를 끄고
 *   했고, 끝난 뒤 false → delete 로 되돌려 같은 요청이 37ms 만에 2 로 거절되는 것으로 원복을 확인했다. 한도 이력은 시스템이 보관하고
 *   (dumpsys profiling 서비스 없음 · device_config 에 비용 값 없음) Play 이미지라 초기화할 수 없어, '힙 덤프가 한도에 더 빨리 걸리는가'는
 *   재현 가능한 측정이 안 돼 다루지 않는다.
 *
 * ## 앱이 정한 구간의 시스템 트레이스 · 힙 임계값 감시 덤프 (#201, 2026-12-15 · ⑦ ⑧ 카드, ProfilingWatchLab.kt · ProfilingWatchCards.kt)
 * - 계기: Android 블로그 12-07 'How Porter cut user-perceived ANRs by 56% and memory use by 35% with ProfilingManager'
 *   https://developer.android.com/blog/posts/porter-cut-anrs-memory-use-profiling-manager (Android Weekly #757) — 원문의 업로드
 *   파이프라인 · ANR / APP_FULLY_DRAWN 트리거(⑥) · 종료 기록 잇기는 다루지 않고, 남은 두 가지(화면 구간 트레이스 · 힙 임계값 덤프)만.
 * - 요청 방법(SystemTraceRequestBuilder · JavaHeapDumpRequestBuilder · CancellationSignal):
 *   https://developer.android.com/topic/performance/tracing/profiling-manager/how-to-capture
 * - 시스템 트레이스 설정(AOSP Profiling 모듈 android16-release, 위 절과 같은 경로의 Configs.java · ProfilingService.java · RateLimiter.java):
 *   길이 기본 5분 · 1초~10분, 크기 기본 32MB · 64KB~32MB 로 잘라 맞추고(거절 아님) 4의 배수로 올린다 · 채움 정책 기본 RING_BUFFER.
 *   버퍼는 둘 — 첫 버퍼 4MB DISCARD(process_stats · packages_list) · 둘째 버퍼가 요청한 크기 · 정책(ftrace · frametimeline).
 *   atrace_apps 에 요청한 앱을 넣고 카테고리 am · dalvik · bionic · binder_driver · view · input · gfx.
 *   취소는 requestCancel → stopProfiling → perfetto 프로세스 destroyForcibly(기기 로그 'SIGINT/SIGTERM received: disabling tracing').
 *   한도는 앱마다 1시간 10 · 하루 20 · 일주일 30, 요청 한 번 비용 10(시스템 트리거 5) — 종류를 가리지 않는다.
 * - 실패 결과의 경로(Profiling 모듈 framework/java/android/os/ProfilingManager.java sendResult — getAppFileDir() + resultFile 을 그냥 붙인다,
 *   주석 TODO b/337017299): 파일이 없는 실패에도 resultFilePath 가 '/data/user/0/<패키지>/filesnull' 로 온다. 그래서 ViewModel 은
 *   오류 코드가 0 일 때만 경로를 쓰고(파일 읽기 · 크기) 원래 값은 rawFilePath 로 따로 보인다 — 전에는 ②⑤⑥ 의 실패 결과가 그 경로를 읽다
 *   FileNotFoundException 으로 잡혔다.
 * - 결과 5(FAILED_POST_PROCESSING)의 원인: 앱 몫만 남기는 후처리(perfetto src/trace_redaction/verify_integrity.cc —
 *   https://android.googlesource.com/platform/external/perfetto/+/refs/heads/main/src/trace_redaction/verify_integrity.cc)가 버퍼 통계의
 *   patches_failed · abi_violations · trace_writer_packet_loss 같은 손실을 보면 트레이스 전체를 거절한다. 작은 DISCARD 버퍼가 차면 patch 실패가 남는다.
 *
 * 구성:
 * - ⑦: 작은 구간 화면이 컴포지션에 들어올 때(DisposableEffect) 요청하고, 떠날 때(닫기 · 6초 · 예제 나가기 · 화면 회전) leaveInterval.
 *   끝내기 두 가지(떠날 때 CancellationSignal.cancel · 상한 60초 / 취소 없이 setDurationMs(3초)) × 버퍼 세 가지(기본값 · 256KB RING · 256KB DISCARD).
 *   구간 화면은 Dispatchers.Default 에서 100ms 마다 androidx.tracing trace({ "cs201_tick#n" }) { Gson 파싱 } 을 남기고, 그 순간의
 *   Trace.isEnabled() 와 elapsedRealtimeNanos 를 적는다 — 결과 파일의 ftrace 시각과 같은 BOOTTIME 축이라 바로 뺀다.
 *   파일은 ⑥ 의 커서를 나눠 쓴 scanTraceSlices 로 훑어(parseTriggerTrace 도 같은 함수로 바꿈 — 기존 테스트 6개 그대로 통과)
 *   틱 번호 · 첫 · 마지막 틱 시각 · 프레임 · 이름 상위 5개(숫자는 N 으로 묶음)를 세고, accountTicks 가 '앱이 쓰지 않은 틱 / 썼는데 빠진 틱(앞 · 뒤 · 가운데)'을 가른다.
 * - ⑧: 표식(HeapBallast — 1MB 배열)을 32개씩 정적 목록에 붙잡아 사용률을 올린다. 감시는 Dispatchers.Default 에서 1초마다
 *   (total − free) / max 를 읽고 decideHeapWatch(순수 함수 · 단위 테스트)로 Below / Rising / CoolingDown / Request 를 정한다 — 3번 연속,
 *   요청 뒤 연속 횟수 0, 쿨다운 중에는 연속 횟수를 기준값에서 멈춰 끝나는 대로 요청. 마지막 요청 시각은 감시를 멈췄다 켜도 이어받는다
 *   (운영에서는 프로세스가 바뀌어도 남게 저장해야 한다). 덤프를 받으면 ⑤ 의 파서로 표식 수를 세고, 읽은 직후와 GC 요청 뒤의 사용률을 남긴다.
 *
 * 실측(2026-12-15, Pixel_8_API_36 에뮬 — debug 와 release(디버그 키 서명 · compile -m speed) 같은 모양, 한도는 ③ 의 device_config 로 끄고 잰 뒤
 * false → delete 로 되돌려 ③ 두 요청이 2ms 만에 2 로 거절되는 것으로 원복 확인):
 * - ⑦ 떠날 때 취소 · 기본값(6초): 결과 0, 1.7~2.0MB, 떠난 뒤 2.2~2.3초에 결과(요청 → 결과 8.3~8.4초). 로그는 세션 설정 0.31~0.36초 뒤
 *   ftrace 켜짐 · 앱의 Trace.isEnabled() 는 요청 0.3~0.5초 뒤 true · 파일의 첫 사건도 요청 0.3~0.5초 뒤, 마지막 사건은 떠난 뒤 0.0초 —
 *   취소해도 그때까지 쓴 것은 남는다. 담긴 구간 5.6~5.7초 · 이 앱 구간 시작 8,945~11,811(프레임 111~114) · 다른 프로세스 구간 0.
 *   틱 59~60개 중 켜짐 55~56 · 파일 55~56 · 빠짐은 대개 0, 5번 중 2번 앞쪽 1(Trace.isEnabled() 가 true 가 된
 *   직후의 틱이 아직 기록 시작 전 — 결과의 '파일의 첫 틱' 줄로 본다). 이름 상위는 RenderThread 의 CircularRRectOp · AtlasTextOp · Clear 등(gfx 카테고리).
 *   후처리 전 원본 3.19MB(5.7초 — 약 0.56MB/초). 4.6초에 일찍 닫아도 같은 모양(debug: 떠난 뒤 2.3초 · 틱 42 · 앞쪽 빠짐 1).
 * - ⑦ 취소 없이 setDurationMs(3초): 결과 요청 7.0초 뒤(떠난 1.0초 뒤 — 떠나는 것과 무관), 1.0MB, 담긴 구간 2.7초. 시스템이 3초에 멈춘 뒤에도
 *   Trace.isEnabled() 는 0.2~0.3초 더 true(꺼짐 확인 요청 3.2~3.3초 뒤) → 그 틱 2개는 썼는데 파일에 없다(뒤쪽 빠짐 2, debug 는 앞쪽 1 도).
 * - ⑦ 256KB RING_BUFFER: 결과 0, 0.1MB, 담긴 구간 0.3~0.4초(마지막 틱 2~3개만 · 앞쪽 빠짐 53). 로그 'total buffer size:4352 KB'(4096 + 256).
 * - ⑦ 256KB DISCARD: 취소 · 취소 없이 모두 결과 5 · 파일 없음, 로그 'VerifyIntegrity: detected BufferStats patch fails.' — 작은 버퍼는 RING_BUFFER 로.
 * - ⑧ 한도 켠 채(debug, maxMemory 512MB — debug 매니페스트만 largeHeap): 표식 32MB 로 49~50% → 3번 연속 → 덤프 성공(3,141ms · 119.8MB ·
 *   표식 32 그대로). 30초 쿨다운 뒤 두 번째 요청은 32ms 만에 2 · 파일 없음 → 연속으로 넘을 때 먼저 막는 쪽은 시스템 한도.
 * - ⑧ 한도 끄고(release, maxMemory 192MB): 표식 96MB 로 53% → 덤프 3,036~3,042ms · 20.8~21.3MB · 표식 96 그대로 · 파일 읽기 61~68ms.
 *   덤프 파일을 읽은 직후 사용률 72% → GC 요청 뒤 53%(debug 는 120MB 덤프라 50% → 77% 로 튀었다 — 처음엔 GC 없이 다음 읽기가 77% 로
 *   다시 연속 조건에 들어가 읽은 뒤 GC 를 넣었다). 쿨다운 30초는 24초 남음 → 요청 안 함 → 30초 뒤 다시 요청을 되풀이.
 *   쿨다운 1시간은 감시를 다시 켜도 '앱 쿨다운 58분 남음 → 요청 안 함'(첫 코드는 감시를 켤 때마다 상태를 새로 만들어 다시 켜면
 *   쿨다운이 풀리는 구조였다 — 측정 도중 코드에서 찾아 고친 뒤 잰 값).
 * - debug 사용률은 HotSwan 객체 때문에 높다(⑤ 절 — debug 덤프 105~117MB) — release 가 기준이다.
 * - 측정 주의: 감시를 켠 채로 두면 한도를 끈 상태에서 덤프가 계속 쌓인다(debug 120MB × 6 으로 에뮬 저장 공간 부족 → 설치 실패).
 */
