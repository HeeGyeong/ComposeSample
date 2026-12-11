package com.example.composesample.presentation.example.component.architecture.development.language

/**
 * Kotlin 언어 기능 예제 참고 자료
 *
 * ## Sealed Class vs Sealed Interface
 * - 공식 문서: https://kotlinlang.org/docs/sealed-classes.html
 * - 출처: https://proandroiddev.com/kotlin-sealed-classes-and-interface-9a90f80d4983
 * 핵심 개념:
 * - sealed class: 단일 파일·패키지 내 하위 클래스 제한. 생성자 인자 가능
 * - sealed interface: 다중 상속 가능. data class/object가 여러 sealed interface 구현 가능
 * - when 표현식과 함께 사용 시 else 분기 불필요 → 컴파일러가 완전성 보장
 *
 * 활용 패턴:
 * - UI 상태 모델링: sealed class UiState { Loading, Success(data), Error(msg) }
 * - 이벤트 처리: sealed interface UiEvent { data class Click(id: Int), object Refresh }
 * - 다중 상태 조합: sealed interface 다중 구현으로 복합 상태 표현
 * - ApiResult<T> 제네릭 래퍼로 Success/Error/Loading/Empty 상태를 재사용 가능하게 표현 (timestamp·code 등 부가 정보 포함)
 * - Enum 대비 장점: 각 하위 타입이 서로 다른 데이터를 보유 가능 + 제네릭 타입 파라미터 지원
 *
 * Kotlin 1.9+ 변경:
 * - sealed class 하위 클래스가 같은 패키지 전체로 확장 (파일 제한 완화)
 *
 * ## Name-Based Destructuring (Kotlin 2.3.20)
 * - Kotlin KEEP: https://youtrack.jetbrains.com/issue/KT-19627
 * - What's New: https://kotlinlang.org/docs/whatsnew2320.html
 * 핵심 개념:
 * - 위치 기반 구조 분해(componentN)는 프로퍼티 순서 변경 시 조용한 버그 유발
 * - 이름 기반: val (local = propertyName) 형태로 프로퍼티 이름을 명시적으로 매칭
 * - 컴파일러 플래그: -Xname-based-destructuring={only-syntax|name-mismatch|complete}
 * - only-syntax: 명시적 형태만 허용 (기존 코드 영향 없음, 점진적 마이그레이션에 적합)
 * - name-mismatch: 변수명과 프로퍼티명 불일치 시 경고 발생
 * - complete: 이름 기반이 기본, 위치 기반은 [] 구문으로 전환
 * - 2.3.20 ~ 2.4.x 는 Experimental(플래그 필요). **Kotlin 2.5.0 에서 only-syntax 가 기본** — 단독 2.5.0 컴파일러 측정(2026-12-11):
 *   플래그 없이 명시적 형태 `(val mail = email, …) = user` 와 `val [a, b] = user` 가 컴파일되고, only-syntax 를 주면
 *   "the argument '-Xname-based-destructuring=only-syntax' is redundant for the current language version 2.5" 경고.
 *   complete 는 여전히 플래그가 필요하고, 그때 `val (a, b) = pair` 는 "unresolved reference 'a' for name-based destructuring …
 *   use the 'val [...] = ...' syntax" 오류
 *
 * ## Kotlin 2.4 Language Features (Collection Literals / Context Parameters)
 * - What's New 2.4: https://kotlinlang.org/docs/whatsnew24.html
 * - Collection literals KEEP: https://github.com/Kotlin/KEEP/issues/112
 * - Context parameters KEEP: https://github.com/Kotlin/KEEP/blob/main/proposals/KEEP-0367-context-parameters.md
 * 핵심 개념:
 * - 컬렉션 리터럴: [1, 2, 3] 대괄호 문법으로 컬렉션 생성. 기대 타입에 따라 List/Set/Map 추론
 * - 커스텀 타입은 companion 의 operator fun of(vararg ...) 로 리터럴 생성을 지원할 수 있음
 * - 컨텍스트 파라미터: context(name: Type) 선언으로 의존성을 암시적 주입(인자 전달 보일러플레이트 제거)
 * - context parameters 는 deprecated 된 context receivers 의 후속 — 컨텍스트에 변수명을 부여해 모호성 해소
 * - 컴파일러 플래그(Experimental): -Xcollection-literals / -Xcontext-parameters
 * - 두 기능 모두 Experimental → 전역 적용 금지, 예제(모듈/파일) 단위 opt-in 권장
 *
 * ## Kotlin companion 블록 · 확장 — 실험 (KotlinCompanionBlocksExampleUI, #126 · 2026-12-02)
 * - Kotlin 블로그 "The Companions to Come"(2026-09-30): https://blog.jetbrains.com/kotlin/2026/09/the-companions-to-come/
 * - Kotlin 2.5.0 프리뷰 what's new(companion extensions and blocks 절, Beta2 부터): https://kotlinlang.org/docs/whatsnew-eap.html
 * - AW #749 Nav Singh "The Evolution of Statics"(ProAndroidDev, RSS 본문): https://medium.com/proandroiddev/the-evolution-of-statics-say-goodbye-to-kotlin-companion-objects-dbe625b92896
 * 구조(사용자 승인 2026-12-02 — 제약이던 컴파일러 플래그):
 * - Kotlin 2.4.21 에는 결합 플래그 `-Xcompanion-blocks-and-extensions` 하나뿐 — 블록만 켜는 `-Xcompanion-blocks` 는 "flag is not supported by this version of the compiler"(실측). 블로그(9/30)는 2.5.0-Beta1 부터
 *   `-Xcompanion-blocks`(블록만)와 결합 플래그 둘을 두고 **pre-release 바이너리는 결합 플래그만 만든다**고 적었다(2.5.0-RC2 what's new 의 opt-in 안내는 결합 플래그만).
 *   이 플래그로 컴파일한 결과는 **블록을 안 쓴 클래스까지 전부 pre-release** 로 표시된다(Kotlin 메타데이터 xi 48 → 50, 2 비트).
 *   플래그 없는 컴파일러는 그 클래스를 참조하면 "class '…Vector' was compiled by a pre-release version of Kotlin and cannot be loaded"
 *   + "pre-release declarations were found in dependencies … or use '-Xskip-prerelease-check'" 오류. 클래스패스에 있기만 하면 괜찮다
 * - 그래서 코드는 새 순수 Kotlin/JVM 모듈 `:companionlab`(플래그는 여기만)에 두고, app 은 그 모듈의 **자바 클래스 CompanionLab** 만 부른다 —
 *   자바 클래스에는 Kotlin 메타데이터가 없어 app 컴파일러가 pre-release 클래스를 읽을 일이 없고, 주고받는 것도 String · List · Class 뿐
 *   (ARCHITECTURE.md ARCH-06). 단독 2.4.21 컴파일러로 먼저 확인: 플래그 없는 소비자가 자바 진입점만 부르면 컴파일 · 실행되고 그 소비자의 xi 는 48
 * - **다른 예제 영향 확인**(모듈 + 의존성만 붙이고 app 소스는 그대로 둔 단계): app 의 Kotlin · Java 클래스(debug · release · 단위 테스트) ·
 *   KSP 생성 소스 9,095개 해시 동일(app Kotlin 컴파일 세 개는 --rerun 으로 강제 재실행), HotSwan SKIPPED 104 목록 동일, 소스 경고 4 그대로,
 *   해석 그래프 8구성 중 app 6구성에 `project ':companionlab'` + 이미 쓰던 kotlin-stdlib 2.4.21 만 추가(data · domain · androidTest 런타임 그대로).
 *   화면을 붙인 뒤 app 클래스도 xi 48(pre-release 아님). 게이트: 단위 471(기존 465 테스트별 결과 동일 + CompanionLabTest 6) · lint 25+Hint 1 그대로 ·
 *   SKIPPED 104 그대로. Pixel 8 API 36 에뮬 debug(HotSwan) · release(서명) 화면 결과 동일, 메타데이터 xi 도 기기에서 모듈 50 · 화면 48, FATAL 0
 * - Kotlin 2.5.0 정식(2026-12-02) 단독 컴파일러로 확인(2026-12-03 — 프로젝트는 HotSwan · Koin 컴파일러 플러그인이 2.5.0 에서 깨져 2.4.21 유지,
 *   KnownLimitations 'Kotlin 2.5.0 — deferred'): 블록만 켜는 `-Xcompanion-blocks` 산출물은 pre-release 가 아니다(xi 48), 결합 플래그는 여전히 xi 50.
 *   다만 플래그 없는 소비자는 블록 멤버를 부르면 "the feature "companion blocks" is experimental" 오류(2.4.21 의 pre-release 오류 대신) —
 *   블록을 app 으로 옮기면 app 에도 `-Xcompanion-blocks` 가 필요하다(pre-release 표시는 없음). companion 확장은 결합 플래그라 모듈에 남는다.
 *   같은 이름 companion 확장 둘의 platform declaration clash 도 2.5.0 에서 그대로
 * - 프로젝트를 Kotlin 2.5.0 으로 올림(2026-12-11, DEP-CURRENCY-42): 모듈 · 결합 플래그는 그대로(companion 확장은 여전히 결합 플래그뿐).
 *   단독 2.5.0 으로 다시 확인 — 아래 제약(블록은 값 아님 · 블록 안 init · 한 클래스에 둘 다 · const 와 private var 의 static 모양)이 같은 문구 · 같은
 *   모양이고, 결합 플래그 산출물을 플래그 없는 소비자가 부르면 pre-release 오류와 "companion blocks is experimental" 오류가 함께 난다
 * JVM 모양(단독 컴파일 javap · 기기 리플렉션 같음):
 * - 블록 `companion { const val MAX_COMPONENT; val ZERO; private var created; fun of() }` → Vector 의 `public static final int MAX_COMPONENT` ·
 *   `private static ZERO` + `public static getZERO()` · `private static created` · `public static of(int, int)`. **중첩 클래스 없음**(`Vector$Companion` 없음)
 * - companion object → `LegacyVector$Companion` 클래스 + `public static Companion` 필드 + 바깥의 합성 `access$getZERO$cp()` · @JvmStatic 브리지
 * - companion 확장 `companion fun Vector.unitX()` · `companion val Vector.UNIT_Y` · `companion fun StringBuilder.ofLines(vararg)` →
 *   파일 파사드 `CompanionExtensionsKt` 의 `unitX()` · `getUNIT_Y()` · `ofLines(String[])` — **수신 매개변수 없음**(일반 확장은 수신이 첫 매개변수).
 *   자바는 `CompanionExtensionsKt.unitX()` 로만 부른다(`Vector.unitX` 는 자바에 없음)
 * 단독 2.4.21 컴파일러로 확인한 제약:
 * - 블록은 값이 아니다: `parseAll(Vector, …)` → "classifier 'class Vector : Any' does not have a companion object, so it cannot be used as an expression".
 *   인터페이스를 구현해 값으로 넘기는 경우는 companion object 를 남긴다
 * - 블록 안 `init { }` → "illegal initializer inside companion block". 한 클래스에 companion object 와 블록을 함께 두는 것은 된다
 * - 같은 파일, 수신만 다른 같은 이름 · 매개변수 · 반환의 companion 확장 → "platform declaration clash"(수신이 매개변수에 없음).
 *   반환이 다르면 컴파일은 되지만 자바 호출이 모호(10-19 실측). @JvmName 이나 파일 분리
 *
 * ## 민감 값·불법 상태를 타입으로 막기 (SensitiveTypesExampleUI)
 * - 본 예제 출처: https://blog.jetbrains.com/kotlin/2026/10/kotlinconf-recap-lessons-from-verifone-s-architect-on-kotlin-in-mission-critical-payments/
 *   (Yuri Geronimus, KotlinConf 2026 "Kotlin as a Safety Net" 정리 — 패턴 2·4·6·9 를 옮겼다)
 * - 공식 문서(inline value class): https://kotlinlang.org/docs/inline-classes.html
 * - 공식 문서(copy 가시성 변경, 2.0.20): https://kotlinlang.org/docs/whatsnew2020.html#data-class-copy-function-to-have-the-same-visibility-as-constructor
 * - copy 가시성 변경 이슈: https://youtrack.jetbrains.com/issue/KT-11914
 * 핵심 개념(Kotlin 2.4.21 + Gson 2.14.0 단독 컴파일·단위 테스트·Galaxy A72 debug·release 실측):
 * - 가림 value class: private 생성자 + toString 재정의 + 이름 있는 출구(toNetwork). 문자열 템플릿·data class toString·
 *   Pan?·List<Pan>·예외 메시지(스택 트레이스 포함 logcat)가 전부 PAN[****1111] — 박싱돼도 박스의 toString 이 재정의를 부른다
 * - 거부 결과에 입력을 그대로 실으면 거기서 샌다 → 원문의 RawStan 처럼 입력도 타입(RawPan)으로 감싼다
 * - Gson 직렬화는 toString 을 거치지 않는다: toJson(request) = 원문, toJson(pan) = {"value":원문}
 * - **Pan 전용 TypeAdapter 를 등록해도 data class 필드에는 안 걸린다** — value class 필드는 JVM 에서 String 필드로 지워져
 *   Gson 이 String 어댑터를 고른다(직렬화·역직렬화 모두). 단독 Pan 에만 걸린다
 * - Gson 역직렬화는 private 생성자·검증 팩토리를 건너뛴다(인자 없는 생성자가 없으면 Unsafe) → 응답은 nullable DTO 로 받고
 *   매퍼가 팩토리로 도메인 타입을 만든다(CLAUDE.md 데이터 클래스 규칙, Gson 누락 필드 예제)
 * - JSON 필드 순서는 ART(기기)와 JVM 이 다르다 — getDeclaredFields 순서는 명세가 정하지 않는다
 * - data class 의 private 생성자: copy() 는 2.4 까지 public(바이트코드 public final). 표시 없으면 선언 경고,
 *   @ExposedCopyVisibility 는 선언 경고만 없애고 바깥 copy() 호출 경고는 남는다 — 2.4.21 은 둘 다 "language version 2.5 부터 오류"라고
 *   예고했지만 2.5.0 은 여전히 경고 · copy 는 public 이고 문구만 "This will become an error in a future release" 로 바뀌었다(12-11 단독 2.5.0 측정).
 *   @ConsistentCopyVisibility 면 copy 도 private(리플렉션 invoke 는 IllegalAccessException)
 * - 타임아웃을 결과(TimedOut)로: 예외로 잡고 새 요청으로 재시도하면 매입사 승인 2건, 결과로 받아 같은 STAN 으로 조회하면 1건
 *
 * 본 예제의 단순화 포인트
 *  - 카드번호는 결제 테스트 번호(4111…)만 쓴다. 실제 시스템의 PCI 범위·암호화·키 관리는 다루지 않는다(원문도 "실제로는 훨씬 깊이 숨긴다").
 *  - copy() 우회는 소스 호출 대신 리플렉션으로 보인다 — 소스 호출은 경고(2.4.21 · 2.5.0 모두, 오류 전환은 2.5.0 이 "이후 릴리스"로 미룸)라 빌드 경고 0 을 지키기 위해서다.
 *    리플렉션 코드(CopyVisibilityProbe)는 HotSwan 인터프리터가 caller-sensitive 리플렉션을 못 해 debug 핫 리로드에서 뺐다.
 *  - 원문의 다른 패턴은 기존 예제로: ID value class → InlineValueClassExample · sealed 결과·else 삭제 → SealedDomainErrorExample ·
 *    coroutineScope/supervisorScope → StructuredConcurrencyGuardrailExample · 경계 requireNotNull → GsonMissingFieldExample
 *
 * ## Kotlin 2.5.0 full value class (FullValueClassExampleUI · :valueclasslab 모듈, #195)
 * - 공식 what's new 2.5.0 'Full value classes'(Experimental): https://kotlinlang.org/docs/whatsnew25.html#full-value-classes
 * - Kotlin 블로그 "Value classes in Kotlin 2.5.0 and beyond": https://blog.jetbrains.com/kotlin/2026/11/value-classes-in-kotlin-2-5-0-and-beyond/
 * - KEEP-0454(multi-field value classes): https://github.com/Kotlin/KEEP/blob/main/proposals/KEEP-0454-better-immutability-value-classes-MFVC.md#multi-field-value-classes
 * - copy 대체 'copy vars': https://youtrack.jetbrains.com/issue/KT-44653
 * - 이름 기반 구조 분해 문서: https://kotlinlang.org/docs/destructuring-declarations.html#name-based-destructuring
 * 핵심 개념(what's new 원문):
 * - `-Xfull-value-classes` 로 켠다. 프로퍼티가 여럿인 value class 에 equals() · hashCode() · toString() 만 만든다
 * - "No componentN() functions are generated" — 구조 분해는 이름 기반(opt-in 불필요). "No copy() function is generated" — 이후 copy vars
 * - abstract(sealed) value class 가 되고 부모 init 이 모든 하위 생성에서 돈다. 프로퍼티 없는 값은 value object
 * 단독 2.5.0 컴파일러 · 이 앱 측정(2026-12-11):
 * - JVM 표현: Point 는 public 생성자 · 게터 · equals/hashCode/toString 만 가진 일반 final 클래스(합성 멤버 0). @JvmInline 처럼 펼치지 않아
 *   `fun takePoint(p: Point)` 는 이름 그대로 `takePoint(Point)`, @JvmInline Meters 만 `takeMeters-PdJU1bk(double)`. 프로퍼티 하나여도
 *   @JvmInline 이 없으면(Celsius) full value class 로 박싱 — 플래그 없이는 "value classes without '@JvmInline' annotation are not yet supported"
 * - equals · hashCode 는 data class 와 같은 값(같은 hashCode, Point(0.0, 0.0) != Point(-0.0, 0.0) — data class 도 같음). toString `Point(x=1.0, y=2.0)`
 * - 같은 값 둘은 서로 다른 인스턴스 — Kotlin 은 `===` · `synchronized` 를 컴파일 오류로 막지만(@JvmInline 도 같음) 자바의 `==` 는 false 를 본다
 * - **괄호 구조 분해가 이름으로 풀린다**: `val (y, x) = Point(3.0, 1.0)` → y=1.0, x=3.0, 같은 줄을 data class 에 쓰면 y=3.0, x=1.0(위치). 경고 없음.
 *   what's new 의 "val (x, y) keeps its position-based behavior" 는 componentN 이 있는 타입 이야기 — 이름이 없으면 "unresolved reference 'a'
 *   on receiver of type 'Point'", `val [a, b]` 는 "requires operator function 'component1()'"
 * - 컴파일 오류(원문): identity equality … is prohibited · synchronizing on 'Point' is forbidden · unresolved reference 'copy' · value class
 *   cannot have properties with backing fields · value class cannot have delegated properties(by lazy) · final value class primary constructor
 *   must only have final read-only ('val') property parameters(var · val 없는 매개변수) · value class cannot be open · final value class must
 *   have at least one primary constructor parameter · sealed value class primary constructor cannot have property parameters
 * - 통과: init/require · 계산 프로퍼티 · 멤버 함수 · 인터페이스 구현 · 제네릭 · **인터페이스 위임**(`: CharSequence by s` — 프로퍼티 위임과 다름)
 * - pre-release: 플래그로 컴파일한 클래스는 value class 를 안 쓴 data class 까지 Kotlin 메타데이터 xi 50(2.5.0 의 일반 클래스 48). 플래그 없는
 *   소비자가 직접 부르면 "was compiled by a pre-release version of Kotlin" + "the feature "full value classes" is experimental" → #126 처럼
 *   `:valueclasslab` 모듈에만 켜고 app 은 자바 진입점 ValueClassLab(JDK 타입만)을 부른다(ARCHITECTURE.md ARCH-08)
 * - `-Xvalhalla-value-classes`(JVM 값 객체로 내림)는 "require JVM target 28 or later and the '-Xjvm-enable-preview' flag" — 바이트코드 17 인
 *   Android 앱에는 해당 없음
 */
