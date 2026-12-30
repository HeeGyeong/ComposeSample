package com.example.composesample.presentation.example.component.architecture.lifecycle.savedstate

/**
 * SavedState 저장 층 예제 참고 자료 (#208, 2026-12-30)
 *
 * ### 출처
 * - Marcello Galhardo, "SavedState Serialization" (Android Weekly #759): https://marcellogalhardo.dev/posts/savedstate-serialization/
 * - Marcello Galhardo, "SavedState Container" (Android Weekly #759): https://marcellogalhardo.dev/posts/savedstate-container/
 * - savedstate 릴리스 노트: https://developer.android.com/jetpack/androidx/releases/savedstate
 * - 버전: savedstate 1.6.0-rc01(2026-12-30 Google Maven 최신 — Material3 1.6.0-alpha03 이 이미 끌어온 버전에 직접 선언만 붙임) ·
 *   runtime-saveable 1.14.0-alpha03 · lifecycle 2.11.1. 글의 SavedStateHandle.asContainer() · getOrCreateContainer() ·
 *   getOrCreateSavedStateHandle() 은 lifecycle 2.12.0(rc01) API 라 쓰지 않았다
 * - rememberSerializable 은 RememberPatterns 예제(#123) 2번 섹션 — 이 예제는 저장 층만 본다
 *
 * ### 바이트코드에서 읽은 규칙(savedstate 1.6.0-rc01)
 * - encodeToSavedState 의 기본 설정은 SavedStateConfiguration.DEFAULT(encodeDefaults = false). SavedStateEncoder.encodeEnum 은 putInt(순번)
 * - SavedStateContainer: values · unconsumed 두 MutableScatterMap 을 잠금으로 감싼다.
 *   put = values 에 넣고, unconsumed 에 그 키가 있으면 꺼내 restoreState(이전 값을 돌려줌, 이전 값의 상태는 버려짐).
 *   restoreState(state) = state 의 SavedState 항목을 unconsumed 에 넣은 뒤 **등록된 모든 값**에 restoreState(unconsumed.remove(key)) —
 *   키가 없으면 null 이 간다. state 가 null 이어도 두 번째 단계는 돈다.
 *   saveState = unconsumed 를 먼저 담고 등록된 값의 saveState 로 덮는다(등록 안 된 키는 다음 저장에도 실려 감).
 *   remove = unconsumed 와 values 에서 모두 지운다. keys() 는 values 의 키만.
 * - SavedStateRegistry 는 내부에서 컨테이너를 쓴다: registerSavedStateProvider 는 ProviderSavedStateValue 로 감싸 register(같은 키 · 다른
 *   provider 면 IllegalArgumentException), getSavedStateProvider 는 container.get(key)?.value as SavedStateProvider.
 *   SavedStateRegistry(container) 생성자는 **Kotlin internal**(바이트코드로는 public 으로 보여 후보 메모가 '실재' 로 적었다 — 컴파일로 정정).
 *   독립 레지스트리는 SavedStateRegistryController.create(owner) + performAttach() + performRestore(null) 로 만든다
 * - SavedStateHandle.saved(key) { } 위임은 처음 읽거나 쓸 때 handle.setSavedStateProvider(key, 위임) 을 걸고, 인코딩은 저장 순간에 한다
 * - SaveableStateHolder.SaveableStateProvider(key) 는 LocalSaveableStateRegistry 와 함께 LocalSavedStateRegistryOwner 도
 *   키마다 SaveableStateRegistryWrapper(SavedStateRegistryOwner 구현, 수명주기는 createUnsafe 의 INITIALIZED 그대로)로 준다
 * - lifecycle 2.11.1 ViewModelStoreOwnerFactory(rememberViewModelStoreOwner 가 쓰는 owner): 받은 레지스트리에
 *   "androidx.lifecycle.internal.SavedStateHandlesProvider" 가 **없을 때만** enableSavedStateHandles(this). CreationExtras 의
 *   SAVED_STATE_REGISTRY_OWNER_KEY · VIEW_MODEL_STORE_OWNER_KEY 는 자기 자신. SavedStateHandlesProvider.saveState 는 자기를 단 owner 의
 *   SavedStateHandlesVM 핸들만 담는다 → 레지스트리를 같이 쓰는 두 번째 owner 의 SavedStateHandle 은 저장되지 않는다
 *
 * ### 실측(Pixel_8_API_36 에뮬 debug — 1 · 4번은 계측 테스트 SavedStateLayerLabTest 8개와 화면이 같음)
 * - 1번(query "kotlin" · 즐겨찾기만 · 최신순): 기본 설정 = onlyFavorites=true, query="kotlin"(96 bytes),
 *   encodeDefaults = true = …, sort=0(120 bytes). 기본값을 인기순으로 바꾼 다음 버전으로 읽으면 기본 설정은 인기순(사용자 선택 잃음),
 *   encodeDefaults = true 는 최신순. enum 맨 앞에 관련도순을 끼운 다음 버전으로 읽으면 sort=0 이 관련도순이 된다(encodeDefaults 로도 못 막음),
 *   가격순(sort=2)은 두 설정 모두 인기순으로 밀린다
 * - 2번 — 같은 ViewModel(saved(key = "filter") { }) 을 세 owner 에, 값에 pid 를 박고 HOME → am kill → 최근 앱:
 *   | 경우 | A 예제 ViewModel(koinViewModel) | B 예제 안 rememberViewModelStoreOwner | C SaveableStateProvider 안 owner |
 *   | 호스트 고치기 전 | 빈 값(레지스트리 BlogExampleActivity) | 빈 값 | 이전 pid 값 복원 |
 *   | 고친 뒤 | 이전 pid 값 복원 | 빈 값(예제 레지스트리를 같이 씀) | 복원 |
 *   값을 바꾸지 않아도 C 만 '복원된 값 있음'(기본값이 저장됐다 돌아옴). 다크 모드 재생성(같은 pid)은 셋 다 같은 ViewModel 이 남아 값 유지.
 *   예제를 닫았다 다시 열면 셋 다 처음 상태(호스트의 removeState). handle 키의 type 은 BlogExampleActivity 인텐트 엑스트라(기본 인자)
 * - 3번: 액티비티 레지스트리 키 = SaveableStateRegistry:-1 · android:support:activity-result · androidx.lifecycle.internal.SavedStateHandlesProvider.
 *   고치기 전 예제의 LocalSavedStateRegistryOwner 는 액티비티 자신(같은 레지스트리 true), 고친 뒤 SaveableStateRegistryWrapper(false)이고
 *   키는 예제 owner 가 단 SavedStateHandlesProvider 하나 — rememberSaveable 값은 레지스트리 키가 아니라 Compose 쪽 저장분에 실린다
 * - 4번: ① 복원 직후 keys()=[] · contains=false, getOrPut 이 7 을 받음 ② 등록 안 한 title 이 다음 저장 · 복원까지 살아남음
 *   ③ 등록된 counter=5 가 키 없는 restoreState · restoreState(null) 에서 0(글의 IntSavedStateValue 그대로) — 등록 안 된 other 는 남음
 *   ④ 같은 키 put 은 이전 값(9)을 돌려주고 새 값은 복원되지 않아 저장분이 0, 레지스트리 같은 키 등록은 IllegalArgumentException,
 *   asContainer().put 으로 덮은 뒤 getSavedStateProvider 는 ClassCastException(Int → SavedStateProvider)
 *   ⑤ 등록 전 remove 는 null 을 돌려주고 복원 상태도 지움 ⑥ SaveableStateRegistry(child) 는 자식 컨테이너에 값 하나
 *   (androidx.compose.runtime.saveable.SaveableStateValue={count=[3], name=[kotlin]})를 두고, 새 부모로 복원해 consumeRestored 가 3 · kotlin
 *
 * ### 이 예제가 찾은 앱 버그(ARCHITECTURE.md ARCH-07 보강)
 * - 호스트(BlogExampleScreen · ExampleCaseUI)가 예제 owner 를 rememberViewModelStoreOwner(exampleType, provider) 로만 만들어
 *   액티비티 레지스트리를 같이 썼다 → 2026-12-04(ARCH-07)부터 예제 ViewModel 의 SavedStateHandle 이 프로세스 종료 뒤 비어 돌아왔다
 *   (그때까지 예제 ViewModel 이 SavedStateHandle 을 쓰는 곳은 Nav3 엔트리뿐 — 거기는 엔트리마다 SaveableStateProvider 가 있어 영향 없음).
 *   rememberSaveableStateHolder() 의 SaveableStateProvider(exampleType) 안에서 owner 를 만들고, 닫을 때 clearKey 와 함께 removeState 로 고쳤다
 */
