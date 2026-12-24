package com.example.composesample.presentation.example.component.architecture.development.performance

/**
 * 성능 최적화 예제 참고 자료
 *
 * ## Inline Value Class (인라인 값 클래스)
 * - 공식 문서: https://kotlinlang.org/docs/inline-classes.html
 * - 출처: https://carrion.dev/en/posts/kotlin-inline-functions-value-classes/
 * 핵심 개념:
 * - @JvmInline value class: 래퍼 클래스의 타입 안전성 + 원시 타입의 런타임 성능
 * - 컴파일 시 래퍼 제거 → 힙 할당 없음. 박싱 비용 0
 * - 제한: 단일 val 프로퍼티만 허용, 상속 불가, init 블록 가능
 * - inline 함수와 조합: 함수 호출 오버헤드 제거 + reified 타입 파라미터로 타입 소거 문제 해결 (Zero-Cost Abstractions)
 * - noinline/crossinline: 람다를 인라인 대상에서 제외하거나 non-local return을 금지할 때 사용
 *
 * 활용 패턴:
 * - 도메인 구분: value class UserId(val id: String) vs value class OrderId(val id: String)
 *   → 동일한 String이지만 타입 시스템에서 혼용 방지
 * - 단위 표현: value class Meters(val value: Double), value class Kilograms(val value: Double)
 *
 * 주의사항:
 * - Any/인터페이스/제네릭(List<T> 등) 타입으로 다룰 시 박싱 발생 (성능 이점 사라짐)
 * - 단, String처럼 참조 타입을 감싼 value class는 nullable(?)만으로는 박싱되지 않음
 *   (언더라잉 타입의 null 표현을 그대로 재사용 — InlineValueClassExampleUI.kt 리플렉션 실측으로 확인)
 *
 * ---
 *
 * ## Stability Annotations (@Stable / @Immutable)
 * - 공식 문서: https://developer.android.com/develop/ui/compose/performance/stability
 * - Compose Compiler Metrics로 안정성 보고서 확인 가능
 *
 * 핵심 개념:
 * - @Immutable: 생성 후 모든 public 프로퍼티가 절대 변경되지 않음을 보장 (가장 강함)
 * - @Stable: equals()가 안정적이고 State 변화 시 Compose에 알림 보장 (var 허용)
 * - List<T>는 MutableList 구현 가능 → 컴파일러가 불안정으로 판단
 * - kotlinx.collections.immutable의 ImmutableList 사용 시 어노테이션 없이도 안정 판단
 *
 * Strong Skipping Mode (Kotlin 2.0.20 컴파일러부터 기본 활성화 — 이 프로젝트는 Kotlin 2.4.20):
 * - 불안정한 파라미터를 가진 컴포저블도 skippable 로 컴파일된다 ("불안정 = 항상 리컴포지션"이 아니다)
 * - 단, 비교 전략이 다르다 — 안정 파라미터는 equals(구조 비교), **확실히 불안정한** 파라미터는 ===(인스턴스 동일성)
 *   → 내용이 같아도 .copy() 등으로 새 인스턴스를 만들면 리컴포지션된다
 * - '불안정'은 둘로 갈린다(2026-12-04 실측 — Kotlin 2.4.21 · Pixel 8 API 36 에뮬 release, 바이트코드 대조):
 *   · 확실히 불안정: var 프로퍼티가 있는 클래스 → 받는 쪽이 changedInstance(===)만 부른다 → 새 인스턴스면 리컴포지션
 *   · 판정 불확실: List 같은 인터페이스 타입, 그런 필드만 있는 data class → 받는 쪽이
 *     `if ($changed and 8 == 0) changed(x) else changedInstance(x)` 로 갈리고 **호출부가 그 비트를 넘기지 않아(0)**
 *     equals 로 비교됐다 → 내용이 같은 새 인스턴스(매번 새 listOf(...) 포함)는 건너뛴다
 *   그 전까지 이 예제 · RecompositionTest · Rebound 는 'List 를 품으면 === 비교'라고 적고 있었지만, 세 화면 모두
 *   새 인스턴스 쪽 카운터가 오르지 않았다(카운터 자체가 틀려 드러나지 않았다). 세 예제의 '불안정' 쪽을 var 를 가진
 *   클래스로 바꿔 설명과 동작을 맞췄다
 * - 람다는 자동으로 remember 로 감싸진다 (자동 람다 메모이제이션)
 * - 별도 설정이 필요 없다. 끄려면 build.gradle 에
 *   composeCompiler { featureFlags.add(ComposeFeatureFlag.StrongSkipping.disabled()) }
 *   (구 gradle.properties 키 composeCompiler.enableStrongSkippingMode 는 폐기됨)
 *
 * 안정성 판정을 눈으로 확인하는 방법 (Compose Compiler Metrics):
 * - build.gradle 에 composeCompiler { reportsDestination = ...; metricsDestination = ... } 추가 후 빌드
 * - composables.txt: 함수별 restartable/skippable 여부와 파라미터별 stable 표시
 * - classes.txt: 클래스별 stable/runtime 판정과 <runtime stability> 근거
 *
 * ---
 *
 * ## Compose 단계 읽기 · 역방향 쓰기 (PhaseReadsExampleUI, #202)
 * - 원문: https://developer.android.com/blog/posts/jetpack-compose-performance-skill-ai-agent
 *   (Android 블로그 2026-12-15 "Catching Jetpack Compose performance gotchas with your AI coding agent")
 * - 스킬: https://github.com/android/skills/tree/main/jetpack-compose/jetpack-compose-performance
 * - 공식 문서:
 *   - https://developer.android.com/develop/ui/compose/phases
 *   - https://developer.android.com/develop/ui/compose/performance/backwards-write
 *   - https://developer.android.com/develop/ui/compose/performance/modifier-phases
 *   - https://developer.android.com/develop/ui/compose/performance/bestpractices#defer-reads
 *   - https://developer.android.com/develop/ui/compose/performance/stability/strongskipping
 *
 * 핵심 개념:
 * - 상태를 읽은 단계가 그 상태가 바뀔 때 다시 도는 단계를 정한다 — 컴포지션 읽기는 컴포지션 · 레이아웃 · 그리기 모두,
 *   Modifier.layout 람다 안은 레이아웃 · 그리기, drawBehind · graphicsLayer 블록 안은 그리기(레이어 속성)만
 * - 역방향 쓰기: 앞 단계가 이미 읽은 상태를 뒤 단계(측정 중 onTextLayout · 위치 콜백)에서 쓰면, 이번 프레임은 옛 값으로 그리고 다음 프레임에 다시 돈다
 * - 원문 다섯 사례(Androidify #220 · #226 · #227, Google Photos, Google Health)를 같은 코드로 무대에 놓고 단계마다 센다
 *
 * 실측으로 원문에 보탠 것 (Pixel 8 API 36 에뮬, debug · release AOT):
 * - ① onTextLayout 쓰기는 '자리 → 글자 크기' 되먹임이다. 긴 글(줄 수가 글자 크기를 정함)은 한두 번 더 돌고 멈추지만(원문의 상황),
 *   짧은 글(봇 자리가 글자 크기를 정함)은 40 ↔ 8sp 를 오가며 바꾸기를 멈춰도 프레임마다 다시 배치된다
 * - ⑤ onPlaced 도 부모가 다시 배치할 때마다 불린다(MeasurePassDelegate "on each placement"). 스크롤 내용의 직접 자식이면 스크롤 프레임마다 —
 *   줄어드는 것은 콜백 수가 아니라 상태 쓰기와 그 뒤의 컴포지션 · 어긋난 프레임이다
 * - 무한 전환은 애니메이션이 하나도 없으면 첫 프레임 뒤 루프를 떠난다(InfiniteTransition.run) → 쉬는 5초 프레임 콜백 300 → 0
 * - 계측 함정: 한 카드의 높이가 바뀌면 LazyColumn 이웃 카드가 화면에 들어오며 처음 컴포즈된다 — 공유 카운터로 세면 '후' 에도 컴포지션이 찍혀
 *   지금 재는 무대에서 온 것만 센다. 코루틴 재개(AndroidUiDispatcher)도 프레임 콜백을 하나 걸므로 쉬는 창은 0.1초 늦게 연다
 */
