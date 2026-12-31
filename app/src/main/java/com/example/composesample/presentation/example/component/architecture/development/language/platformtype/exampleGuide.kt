package com.example.composesample.presentation.example.component.architecture.development.language.platformtype

/**
 * Java 플랫폼 타입 예제 참고 자료 (#209, 2026-12-31)
 *
 * ### 출처
 * - Rohan Maity, "Beware of Platform Types in Kotlin" (Android Weekly #759): https://proandroiddev.com/beware-of-platform-types-in-kotlin-47b96f9e3419
 *   — 본문은 403 이라 읽지 않았다(우회하지 않음). AW 요약 '모듈을 건너 예상 못 한 null 이 null 안전을 우회' 만 쓰고 내용은 모두 실측
 * - Android Weekly #759: https://androidweekly.net/issues/issue-759
 * - Kotlin 문서 Java interop — Null-safety and platform types: https://kotlinlang.org/docs/java-interop.html#null-safety-and-platform-types
 * - Kotlin 문서 Java interop — Nullability annotations: https://kotlinlang.org/docs/java-interop.html#nullability-annotations
 * - 버전: Kotlin 2.5.0(앱과 같은 kotlin-compiler-embeddable 을 Gradle 캐시에서 단독 실행) · androidx.annotation 1.10.0 · JSpecify 1.0.0 ·
 *   R8 9.5.29(AGP 9.5.3 builder jar 안) · kotlin-stdlib 2.5.0
 *
 * ### 바이트코드로 확인한 Kotlin 2.5.0 의 검사(javap)
 * - val x: String = javaCall()        → Intrinsics.checkNotNullExpressionValue(값, "javaCall(...)") — 받는 줄
 * - val x = javaCall(); x.length       → 검사 없음. String.length 의 invokevirtual 에서 VM 이 NPE
 * - fun f() = javaCall()               → 반환 타입이 String! 그대로(컴파일러 경고 없음)
 * - kotlinFun(x)  (x 가 String! 변수)   → 부르는 쪽 Intrinsics.checkNotNull(x) — 메시지 없음. 받는 함수 입구의 checkNotNullParameter 까지 가지 않는다
 *   (private 함수에 넘겨도 같다 — private 함수에는 checkNotNullParameter 자체가 없다)
 * - kotlinFun(javaCall()) · 생성자 인자 → 인자 자리에 checkNotNullExpressionValue(값, "javaCall(...)")
 * - val list: List<String> = javaList() → 목록에만 checkNotNullExpressionValue. 원소는 검사 없음
 * - K2 람다 { s: String -> } (invokedynamic) · public/internal Kotlin 메서드 → 입구에 checkNotNullParameter
 *   → 'Parameter specified as non-null is null: method …, parameter …' 는 Java 가 Kotlin 을 부를 때 · 람다 입구에서만 실제로 본다
 * - @NonNull(androidx) · JSpecify @NullMarked 반환값 → 타입을 적지 않아도 받는 줄에 checkNotNullExpressionValue
 * - @NonNull 반환값 ?: 폴백 → 'elvis … always returns the left operand' 경고가 나지만 바이트코드에 ifnonnull + 폴백이 남는다
 *
 * ### 컴파일러 진단(단독 컴파일러 2.5.0 — 문구 그대로)
 * - @Nullable(androidx) 를 String 에 담기: error: initializer type mismatch: expected 'String', actual 'String?'.
 * - @Nullable(androidx) 에 바로 .length: error: unsafe call on receiver of nullable type 'String?'. Consider using a safe call '?.' or non-null asserted call '!!.'.
 * - JSpecify @NullMarked + @Nullable: 위 두 오류와 같다(경고가 아니라 오류)
 * - @NonNull(androidx · JSpecify) ?: : warning: elvis operator (?:) always returns the left operand of non-nullable type 'String'.
 * - @NonNull(androidx) ?.length: warning: unnecessary safe call on a receiver of non-null type 'String'.
 * - 주석 없음: .length · ?: 모두 진단 없음
 * - 앱의 ⑨ 는 이 경고를 일부러 내는 코드라 @Suppress("USELESS_ELVIS") 로 막았다(컴파일 경고 기준선 유지)
 *
 * ### 실측(Pixel_8_API_36 에뮬)
 * - 앱 debug · release(R8 꺼짐) 화면 = JVM 단위 테스트 PlatformTypeLabTest 와 같은 줄. ② 의 메시지만 VM 마다 다르다:
 *   ART "Attempt to invoke virtual method 'int java.lang.String.length()' on a null object reference" /
 *   JVM 'Cannot invoke "String.length()" because "nickname" is null'
 * - R8 을 켰을 때(이 앱은 꺼져 있어 따로 잼): PlatformTypeLab.kt + Java 둘 + kotlin-stdlib 를 proguard-android-optimize.txt + 앱 proguard-rules.pro +
 *   진입점 keep 으로 줄이고(dex 6.0KB) 에뮬에서 dalvikvm 실행 — 줄인 dex 에 Intrinsics 호출 0, 검사 자리는 모두 Object.getClass() 로 바뀌어
 *   ①③④⑤⑥⑧ 의 메시지가 "Attempt to invoke virtual method 'java.lang.Class java.lang.Object.getClass()' on a null object reference" 로 같아진다.
 *   ② 는 원래 VM 메시지, ⑦⑨ 는 '손님'. 프레임은 c.b:30 처럼 바뀌고 시나리오가 한 메서드로 인라인되지만, R8 retrace + mapping.txt 로
 *   ProfileRepository.declaredNickname(PlatformTypeLab.kt:116) 과 인라인된 호출 사슬까지 돌아온다 — 메시지 속 식 · 파라미터 이름은 돌아오지 않는다
 * - 입력을 상수 false 로 박았던 첫 판은 R8 이 모든 시나리오를 main 하나로 인라인하고 검사 자리를 const/4 0 → throw(= throw null)로 접어
 *   메시지가 아예 null 이었다 → 입력을 호출하는 쪽에서 받도록 고쳤다(화면의 미가입 · 가입 칩)
 * - 가입 사용자 입력이면 아홉 시나리오 모두 값이 나온다(R8 판 포함)
 *
 * ### HotSwan(debug)
 * - 재작성되면 시나리오 메서드가 '이름$hotswanCompiled' 로 복제되고 람다가 tagLine_hotswanCompiled$lambda$0 으로 바뀌어 debug 화면의 '터진 곳' 이
 *   ①~⑤ 모두 '(이 패키지 밖)' 이었다 → 시나리오를 실행하는 Kotlin 클래스 5개를 app/build.gradle 에서 exclude(ComposeHotReloadGuide.md).
 *   제외 뒤 debug = release 글자까지 같음. Java 두 클래스는 원래 재작성되지 않는다
 *
 * ### app 모듈의 첫 .java 소스
 * - 지금까지 Java 소스는 :companionlab · :valueclasslab 의 진입점뿐이었다. 이 예제의 두 Java 파일이 app 의 첫 .java 다
 *   (AGP 9 내장 Kotlin 이 Kotlin 을 먼저 컴파일하고 javac 가 그 결과를 보고 컴파일 — Java 가 Kotlin 의 NicknameListener 를 호출)
 */
