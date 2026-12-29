package com.example.composesample.presentation.example.component.architecture.lifecycle

/**
 * AutoCloseable Example 참고 자료
 *
 * - Kotlin AutoCloseable 문서: https://kotlinlang.org/api/latest/jvm/stdlib/kotlin/-auto-closeable/
 * - Compose DisposableEffect: https://developer.android.com/develop/ui/compose/side-effects#disposableeffect
 *
 * 핵심 개념:
 * - AutoCloseable: close() 메서드를 가진 Java/Kotlin 인터페이스 (use {} 블록에서 자동 닫힘)
 * - Closeable: AutoCloseable의 하위 타입 (IOException 허용)
 * - Compose에서 AutoCloseable 리소스는 DisposableEffect로 수명주기에 바인딩
 *
 * Compose 패턴:
 * - remember { resource } + DisposableEffect { onDispose { resource.close() } }
 * - ViewModel onCleared()에서 close() 호출 (ViewModel 생명주기와 연동 시)
 * - 코루틴과 함께 사용 시: use { } 블록 또는 try-finally 권장
 *
 * 주의사항:
 * - recomposition 때 리소스가 재생성되지 않도록 remember 필수
 * - rememberCoroutineScope로 생성한 코루틴은 컴포지션 이탈 시 자동 취소됨
 *
 * ## AutoCloseableExampleUI 참고 자료 (AutoCloseableGuide.kt에서 이관)
 * - 출처: https://www.paleblueapps.com/rockandnull/automatic-resource-cleanup-android-viewmodel-autocloseable/
 *
 * 핵심 개념:
 * - Service 인터페이스에 AutoCloseable을 상속시키고, ViewModel 생성자에 vararg로 전달하면
 *   프레임워크가 ViewModel 소멸 시 **전달한 순서대로** close()를 자동 호출
 *   (2026-12-29 정정: 이전 문구 '역순' 은 틀림 — lifecycle-viewmodel 2.11.1 은 LinkedHashSet 을 넣은 순서로 돈다.
 *   이 예제를 뒤로가기로 닫으면 Items → Customers → Network 순으로 close 로그가 찍힌다, Pixel_8_API_36 에뮬)
 * - onCleared() 오버라이드와 서비스별 cleanup() 호출 보일러플레이트를 제거 (BaseViewModel 상속 대신 조합 사용)
 * - close()는 멱등성을 보장해야 하며, 한 서비스의 close() 실패가 다른 서비스 정리에 영향을 주지 않아야 함
 *
 * ### 키 자원 · 실제 clear() · viewModelScope 주입 (#207, 2026-12-29 — 맨 아래 카드 ClearRulesCard)
 * - 출처: Marcello Galhardo, "Extending ViewModels" · "Overriding viewModelScope" (Android Weekly #759)
 *   https://marcellogalhardo.dev/posts/extending-viewmodels/
 *   https://marcellogalhardo.dev/posts/overriding-viewmodel-scope/
 * - lifecycle 릴리스 노트(2.8.0 — ViewModel(CoroutineScope) · addCloseable(key) 추가): https://developer.android.com/jetpack/androidx/releases/lifecycle#2.8.0
 * - 측정 경로: ViewModel.clear() 는 internal → 시나리오마다 새 ViewModelStore + ViewModelProvider.create(store, viewModelFactory { }) 로 만들고
 *   ViewModelStore.clear() 를 부른다(AutoCloseableLab.kt). 기존 '수동 제어 패널' 버튼은 서비스 close() 를 직접 부르는 흉내라 문구를 바로잡았다
 * - 2.11.1 바이트코드(ViewModelImpl.clear): isCleared = true → 키 자원(LinkedHashMap) 넣은 순서대로 close → 생성자 · 키 없는 자원(LinkedHashSet)
 *   넣은 순서대로 close → 집합만 비움(키 맵은 그대로) → ViewModel.clear 가 onCleared() 호출.
 *   addCloseable(key) 는 isCleared 면 바로 close, 아니면 맵에 넣고 이전 값을 close. viewModelScope 게터는 전역 잠금 안에서
 *   getCloseable(JOB_KEY) ?: createViewModelScope()(SupervisorJob + Dispatchers.Main.immediate) 를 키 자원으로 넣는다
 * - 실측(JVM 단위 테스트 AutoCloseableLabTest 와 Pixel_8_API_36 에뮬 debug 가 일곱 가지 모두 글자까지 같음):
 *   ① 확장 속성 `getCloseable(KEY) ?: X().also { addCloseable(KEY, it) }` — 두 번 읽어도 같은 인스턴스, clear 때 1번 닫힘
 *   ② 같은 키로 다시 넣으면 이전 자원이 그 자리에서 닫히고 getCloseable 은 새 것을 준다
 *   ③ 잠금 없는 확장 속성을 두 스레드가 처음 읽으면(순서를 손으로 끼워 재현) 둘 다 만들고, 먼저 넣은 쪽이 쥔 인스턴스가 닫힌다
 *      — 여러 스레드에서 읽는 확장 속성은 viewModelScope 처럼 잠금으로 감싼다(글의 권고)
 *   ④ 순서(기본 scope): k1 → viewModelScope 취소 → k2 → c1 → c2 → 키 없는 loose → onCleared()(그때 scope.isActive=false)
 *      — 기본 viewModelScope 는 '처음 읽은 순간' 의 자리에서 취소된다
 *   ⑤ 순서(생성자 주입 scope): 주입 scope 취소 → k1 → k2 → c1 → c2 → onCleared() — 주입한 scope 는 생성 때 키 자원 맨 앞에 들어간다
 *   ⑥ clear 뒤 addCloseable(key) · addCloseable() 는 바로 닫히고 getCloseable("late") 는 null, 그런데 clear 전에 넣은
 *      getCloseable("db") 는 닫힌 인스턴스를 그대로 돌려준다(키 맵을 비우지 않음) — clear 뒤 불린 확장 속성은 새로 만들지 않고 닫힌 것을 쓴다
 *   ⑦ 같은 scope(SupervisorJob + Dispatchers.Default)를 두 ViewModel 에 주입 → vm1 만 clear 해도 vm2.viewModelScope.isActive=false,
 *      vm2 에서 새로 띄운 async 는 시작도 못 하고 취소. applicationScope 같은 공유 scope 를 넘기면 안 된다(글의 예처럼 ViewModel 전용 scope 를 만들어 넘긴다)
 * - 주입 scope 는 Dispatchers.setMain 없이 JVM 테스트에서 돈다(⑤ · ⑦). 기본 viewModelScope 를 쓰는 ④ 만 테스트에서 setMain 을 건다
 * - JVM 테스트는 -ea 라 코루틴 디버그 모드가 켜져 스레드 이름에 ' @coroutine#N' 이 붙는다 — threadFamily 가 뗀다(기기는 안 붙음)
 * - 글의 viewModelScenario 는 lifecycle-viewmodel-testing 이 없어 쓰지 않았다(ViewModelStore 로 같은 일을 함)
 */

/**
 * ComposeLifecycleOwner Example 참고 자료
 *
 * - lifecycle 2.10.0 릴리스 노트: https://developer.android.com/jetpack/androidx/releases/lifecycle#2.10.0
 * - Compose 에서 Lifecycle 다루기: https://developer.android.com/topic/libraries/architecture/compose
 *
 * 핵심 개념:
 * - `rememberLifecycleOwner(maxLifecycle = RESUMED, parent = LocalLifecycleOwner.current)` 가 하위 트리 전용
 *   LifecycleOwner 를 만든다. 반환값을 `CompositionLocalProvider(LocalLifecycleOwner provides owner)` 로 내려야
 *   안쪽의 LifecycleStartEffect/LifecycleResumeEffect/repeatOnLifecycle/collectAsStateWithLifecycle 이 따른다
 * - 실제 상태 = min(부모 상태, maxLifecycle). 상한을 부모보다 높게 줘도 부모를 넘지 않는다
 * - 컴포지션을 떠나면 부모 관찰을 해제하고 ON_DESTROY 를 받아 DESTROYED 로 끝난다
 * - 구현 클래스 `ComposeLifecycleOwner` 는 internal 이라 공개 API 는 이 함수 하나다(2.10.0 aar javap 확인)
 *
 * 예제 구성:
 * - HorizontalPager(beyondViewportPageCount = 1) 의 각 페이지에 settledPage 면 RESUMED, 아니면 STARTED 상한을 건다.
 *   페이지 작업(틱)은 repeatOnLifecycle(RESUMED) 안에서 돌아, 상한 유무에 따라 이웃 페이지 틱이 오르는지로 차이를 센다
 * - 상한 선택(CREATED/STARTED/RESUMED)·자식 표시/숨기기로 자식 owner 이벤트를 로그로 남긴다.
 *   옵저버를 onDispose 에서 떼지 않는 이유: 이탈 시 오는 ON_PAUSE/ON_STOP/ON_DESTROY 까지 받기 위해서
 *
 * 실기기 실측(SM-A725F / Android 13, 틱 200ms · 2초):
 * - 상한 적용 · 페이지 0: P0 10 / P1 0 / P2 0 — 이웃 페이지는 STARTED 라 틱이 멈춘다
 * - 상한 없음 · 페이지 0: P0 10 / P1 10 / P2 10 — 컴포즈된 페이지(보이는 이웃 + 미리 컴포즈) 전부 RESUMED
 * - 상한 적용 · 페이지 1: P0 0 / P1 10 / P2 0
 * - 백그라운드 왕복: 전 페이지 StartEffect ■ → 복귀 시 StartEffect ▶ 는 전부, ResumeEffect ▶ 는 현재 페이지만
 * - 자식 상한 RESUMED→STARTED→CREATED→RESUMED: ON_PAUSE → ON_STOP → ON_START·ON_RESUME,
 *   숨기기: ON_PAUSE → ON_STOP → ON_DESTROY (onDispose 에서 옵저버를 떼지 않아야 받는다)
 * - LazyColumn 아이템이 스크롤로 컴포지션을 떠나도 같은 DESTROYED 경로를 탄다
 *
 * 주의사항:
 * - 상한 변경은 LaunchedEffect 로 반영되므로 같은 프레임이 아니라 다음 프레임에 적용된다
 * - 상한으로 INITIALIZED/DESTROYED 를 주는 경우는 다루지 않는다(예제의 선택지에서 제외)
 */
