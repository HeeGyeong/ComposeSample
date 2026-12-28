package com.example.composesample.presentation.example.component.architecture.pattern.appstate

/**
 * AppState 예제 참고 자료 (#163)
 *
 * ## AppStateExampleUI · AppStateLab (androidx.appstate statestore · statestore-datastore · transform 1.0.0-alpha05)
 * - 공식 문서(AppState): https://developer.android.com/topic/libraries/architecture/appstate
 * - 릴리스 노트(묶음 · statestore · transform): https://developer.android.com/jetpack/androidx/releases/appstate
 *   https://developer.android.com/jetpack/androidx/releases/appstate-statestore
 *   https://developer.android.com/jetpack/androidx/releases/appstate-transform
 * - 착수 시나리오(구독 만료 시 재생 정책 — Flow flatMapLatest 판 vs transform when 분기 판, StateStore 는 자동 싱글턴이 아님 · 다른 프로세스와 공유 불가 ·
 *   동기 매핑뿐이면 derivedStateOf 로 충분): https://ardakazanci.com/posts/jetpack-appstate-explained/ (Arda Kazancı, Android Weekly #751)
 * 핵심 개념(실측: Pixel 8 API 36 에뮬레이터 debug + JVM 단위 테스트 AppStateLabTest — 두 곳 결과 같음):
 * - 버전: 2026-11-27 alpha02 로 시작(alpha03 의 transform 이 앱 전체 Compose runtime 을 1.14.0-alpha01 로 끌어올려서 — 사용자 결정).
 *   앱이 Compose 1.14.0-alpha03(DEP-CURRENCY-61)이 된 뒤 2026-12-28 alpha05(12-16)로 올림(DEP-CURRENCY-60). alpha05 transform 의
 *   runtime-saveable 1.14.0-alpha03 · savedstate 1.6.0-alpha05 는 지금 앱과 같거나 낮아 해석이 더 오르지 않았다 — release 그래프 차이는 appstate 6좌표
 *   alpha02 → alpha05 와 kotlin-reflect 2.3.20 제거뿐(372 → 371). 단위 테스트 그래프의 kotlin-reflect 는 MockK 의 2.2.21 로 돌아감.
 *   릴리스 노트: alpha03(11-18) PersistToDataStore<T> 가 이름 · KSerializer 를 줌(리플렉션 제거) · SavedStateContainer · RunnableTransformScope.run /
 *   alpha04(12-02) StateStoreKey 의 autoClearKey · shouldClearState 와 setState 자동 정리 삭제 / alpha05(12-16) getState · setState · updateState →
 *   contains · get · getOrPut · put · set · update(Map 모양), 초기값 없는 launchTransform, RunnableTransformScope(CoroutineDispatcher).
 *   소스로 확인: transform 본체의 TransformScope() 팩토리가 없어졌다(RunnableTransformScope()) — transform-testing 의 TransformTestScope.TransformScope() 는 남음
 * - 키: StateStoreKey 는 @Serializable open class 이고 equals 를 고치지 않는다 → 저장소(SnapshotStateMap) 키는 인스턴스 동일성. object 키는 다시 읽으면 3,
 *   같은 class 의 새 인스턴스로 읽으면 기본값 0 · keys 3개. contains(in)는 키를 넣지 않는다(새 인스턴스 in → false), get 은 없는 키를 기본값으로 넣는다
 * - 항목은 지울 수 없다(alpha05 KDoc: 지우면 읽던 State 가 끊기므로 기본값을 다시 쓸 것). 다른 키에 따라 비우기(옛 autoClearKey)는 listener +
 *   LaunchedEffect(userId) 로 직접 — 조건이 결과를 가른다: ① 매번 비우면 listener 첫 컴포지션에도 돌아 복원된 장바구니와 손님 장바구니를 지운다
 *   ② 문서 예(userId == null)는 alice → bob 처럼 null 을 거치지 않는 전환에서 안 비워져 장바구니가 다음 사용자에게 간다
 *   ③ 이전 사용자를 remember 해 '로그인했던 사람이 떠날 때만' 비우면 의도대로(라이브 카드가 이 방식). Recomposer 는 listener 하나에 하나(키 수와 무관)
 *   — alpha02 자동 정리는 첫 setState 때만 감시를 걸고(먼저 getState 하면 감시 없음) 정리 안 된 키마다 Recomposer 가 남았다
 * - transform: 헤드리스 컴포지션(UnitApplier + HeadlessTransformClock — 요청하면 바로 프레임) · 기본 dispatcher Dispatchers.Default.
 *   when 분기 안 collectAsState 는 그 분기에 있을 때만 수집 — Free 로 바뀌면 수집자 1 → 0(Flow flatMapLatest 판과 같은 값 · 같은 수집자 수).
 *   읽지 않는 값(Free 인 채 화질)이 바뀌면 다시 돌지 않는다. 도착 시간은 두 판 모두 0~41ms 로 흔들려(alpha02 3회 · alpha05 에뮬 5~17ms) 우열 없음
 * - syncToDataStore(path, scope): ① 복원은 그 키가 저장소에 들어온 뒤(누가 store[key]) 키마다 한 번 — 처음엔 기본값, 5ms 뒤 복원값
 *   ② value != null 일 때만 써서 로그아웃(null)이 파일에 안 남아 다음 실행에 되살아남 ③ 기본값으로 되돌린 값은 쓰인다(마지막으로 읽거나 쓴 값과 다르면 씀 —
 *   빈 장바구니 6ms 뒤 파일 []; 저장된 적 없는 키의 기본값은 안 씀) ④ 켜자마자 쓴 값('light')을 복원이 덮음('dark') — 복원은 조건 없이 set, 복원 전엔 쓰기 막음
 *   (alpha02 는 순서 경쟁이라 JVM 에서 한 번 'light' 가 남았다) ⑤ 저장 이름 = PersistToDataStore.name(alpha02 는 qualifiedName — 이름 · 패키지 · R8 에 약했다)
 *   ⑥ 같은 파일에 DataStore 를 둘 열 수 없어 실행마다 scope 를 닫고 기다린다. 파일은 {"<name>": "<값 JSON 문자열>"} 하나(값이 한 번 더 이스케이프)
 * - alpha02 는 값 타입을 kotlin-reflect allSupertypes 로 찾았다 — 새 프로세스 첫 호출 91.6ms(에뮬). alpha05 는 키의 KSerializer 라 kotlin-reflect 가 빠졌다.
 *   lint GradleDependency(새 appstate 있음) 무시 줄은 alpha05 가 최신이라 lint.xml 에서 지웠다
 * - 테스트: transform-testing 의 transformTest { TransformScope() · launchTransform · backgroundScope.launch(testDispatcher) { run() } · advance() }.
 *   JVM 에서는 android.os.Trace 를 mockkStatic 으로 막아야 한다 — 안 막으면 컴포지션이 'not mocked' 로 죽고 예외는 라이브러리 scope 의 stderr 로만 나가
 *   '값 그대로' 로 보인다(transformTest 도 '' 그대로). GlobalSnapshotManager(전역 apply 알림)는 프로세스에 한 번, 처음 run() 한 scope 의 dispatcher 로
 *   시작한다 — transformTest 가 같은 JVM 에서 먼저 돌면 test dispatcher 에 묶여 뒤 테스트의 transform · listener 가 전역 쓰기를 못 본다(2026-12-28 테스트
 *   이름 변경으로 JUnit 순서가 바뀌자 세 테스트가 실패 — alpha02 도 같은 코드). 멈추는 API 가 없어 Default 로 시작해 두면 같은 JVM 의 뒤 클래스까지 알림이 돌아
 *   sendApplyNotifications 를 손으로 부르는 하네스(HiddenSpinnerFrameLabTest 60 → 57 · 59 — 같은 순서로 다시 돌려 재현, 전용 스레드 판은 2회 통과)와 겹친다 → AppStateLabTest 는 전용 단일 스레드로 먼저 시작하고 @AfterClass 에서 닫는다
 * - #86 Molecule(architecture/pattern/molecule)과 같은 축 — UI 밖 컴포지션으로 상태를 만든다. Molecule 은 StateFlow 를 내고, transform 은 State 를 낸다
 */
