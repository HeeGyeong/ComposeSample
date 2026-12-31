package com.example.composesample.presentation.example.component.architecture.development.language.platformtype

/**
 * 플랫폼 타입 예제(#209) 실행부 — Android API 를 쓰지 않는 순수 Kotlin 이다.
 * (같은 소스를 단독 컴파일러 · R8 로 따로 돌려 release + R8 결과를 재기 위해 — exampleGuide.kt 참고)
 *
 * 각 시나리오는 Java 가 돌려준 같은 null 을 다른 방법으로 받는다. Kotlin 2.5.0 이 넣는 검사는 바이트코드로 확인한 것이다:
 * 검사는 Kotlin 이 non-null 을 **요구하는 자리**(타입을 적은 변수 · non-null 파라미터에 넘기는 인자 · Kotlin 메서드와 람다의 입구)에만 생긴다.
 */
internal const val PLATFORM_LAB_PACKAGE = "com.example.composesample.presentation.example.component.architecture.development.language.platformtype"

internal enum class CaseGroup { PLAIN_JAVA, ANNOTATED_JAVA }

internal enum class PlatformCase(
    val group: CaseGroup,
    val label: String,
    val code: String,
    /** null 이 Kotlin 으로 들어온 함수 */
    val enteredIn: String,
    /** Kotlin 2.5.0 이 그 자리에 넣은 검사(바이트코드) */
    val insertedCheck: String,
) {
    DECLARED_TYPE(
        CaseGroup.PLAIN_JAVA,
        "① 받는 곳에 String 을 적음",
        "val nickname: String = JavaProfileSource.nickname(registered)",
        "ProfileRepository.declaredNickname",
        "checkNotNullExpressionValue(값, \"nickname(...)\") — 받는 줄"
    ),
    INFERRED_USE_LATER(
        CaseGroup.PLAIN_JAVA,
        "② 추론(String!)으로 받아 나중에 사용",
        "fun inferredNickname(registered: Boolean) = JavaProfileSource.nickname(registered)  // 반환 타입도 String!\n" +
            "val nickname = ProfileRepository.inferredNickname(registered)\nreturn title.length + nickname.length",
        "ProfileRepository.inferredNickname",
        "없음 — nickname.length 를 부르는 줄에서 VM 이 던진다"
    ),
    PASS_VARIABLE(
        CaseGroup.PLAIN_JAVA,
        "③ String! 변수를 Kotlin 함수의 String 파라미터로",
        "val nickname = ProfileRepository.inferredNickname(registered)\nreturn badge(nickname)  // fun badge(nickname: String)",
        "ProfileRepository.inferredNickname",
        "checkNotNull(값) — 부르는 쪽, 메시지 없음(badge 입구의 checkNotNullParameter 까지 가지 않는다)"
    ),
    PASS_EXPRESSION(
        CaseGroup.PLAIN_JAVA,
        "④ 호출식을 바로 String 파라미터로",
        "ProfileCard(JavaProfileSource.nickname(registered))  // class ProfileCard(val nickname: String)",
        "ProfileRenderer.cardFromExpression",
        "checkNotNullExpressionValue(값, \"nickname(...)\") — 인자 자리"
    ),
    LIST_ELEMENT(
        CaseGroup.PLAIN_JAVA,
        "⑤ List<String> 으로 받은 목록의 null 원소",
        "fun tags(registered: Boolean): List<String> = JavaProfileSource.tags(registered)  // 목록만 검사\n" +
            "ProfileRepository.tags(registered).joinToString(\" · \") { it.uppercase() }",
        "ProfileRepository.tags",
        "목록에만 checkNotNullExpressionValue(값, \"tags(...)\") · 원소는 람다 입구의 checkNotNullParameter"
    ),
    JAVA_CALLS_KOTLIN(
        CaseGroup.PLAIN_JAVA,
        "⑥ Java 가 Kotlin 메서드에 null 을 넘김",
        "JavaProfileSource.notifyListener(KotlinNicknameListener(), registered)\n" +
            "// Java: listener.onNickname(nickname(registered))",
        "JavaProfileSource.notifyListener",
        "Kotlin 메서드 입구의 checkNotNullParameter(nickname, \"nickname\")"
    ),
    ANNOTATED_NULLABLE(
        CaseGroup.ANNOTATED_JAVA,
        "⑦ @Nullable → String? — 처리를 컴파일러가 강제",
        "AnnotatedProfileSource.nickname(registered) ?: \"손님\"",
        "ProfileRenderer.annotatedNickname",
        "없음 — String? 라 ?: 없이 쓰면 컴파일 오류"
    ),
    LYING_NON_NULL(
        CaseGroup.ANNOTATED_JAVA,
        "⑧ 거짓 @NonNull 을 추론으로 받음",
        "val name = AnnotatedProfileSource.displayName(registered)  // 타입을 적지 않았다\nreturn name.length",
        "ProfileRenderer.lyingDisplayNameLength",
        "checkNotNullExpressionValue(값, \"displayName(...)\") — 추론으로 받아도 받는 줄"
    ),
    LYING_NON_NULL_ELVIS(
        CaseGroup.ANNOTATED_JAVA,
        "⑨ 거짓 @NonNull 에 ?: 폴백",
        "AnnotatedProfileSource.displayName(registered) ?: \"손님\"\n" +
            "// warning: elvis operator (?:) always returns the left operand of non-nullable type 'String'.",
        "ProfileRenderer.lyingDisplayNameOrGuest",
        "없음 — ?: 가 값을 바로 비교한다(경고와 달리 폴백 코드가 남는다)"
    ),
}

/** 시나리오 실행 결과 — 예외 없이 끝나면 [value], NPE 면 나머지 칸 */
internal data class CaseRun(
    val case: PlatformCase,
    val value: String?,
    val exception: String?,
    val message: String?,
    /** 예외 스택에서 이 패키지의 첫 프레임(클래스.메서드) — 실제로 터진 곳 */
    val failedIn: String?,
)

/** Java → Kotlin 방향(⑥)에 쓰는 리스너. Java 가 부르므로 구현 메서드 입구에 검사가 생긴다. */
internal interface NicknameListener {
    fun onNickname(nickname: String): Int
}

internal class KotlinNicknameListener : NicknameListener {
    override fun onNickname(nickname: String): Int = nickname.length
}

internal class ProfileCard(val nickname: String)

/** 저장소 층 — Java 값이 Kotlin 으로 들어오는 곳 */
internal object ProfileRepository {
    fun declaredNickname(registered: Boolean): String {
        val nickname: String = JavaProfileSource.nickname(registered)
        return nickname
    }

    // 반환 타입을 적지 않아 String! 이 그대로 밖으로 나간다(컴파일러 경고 없음)
    fun inferredNickname(registered: Boolean) = JavaProfileSource.nickname(registered)

    fun tags(registered: Boolean): List<String> = JavaProfileSource.tags(registered)
}

/** 화면 문구 층 — null 이 실제로 쓰이는 곳 */
internal object ProfileRenderer {
    fun headerLength(registered: Boolean): Int {
        val nickname = ProfileRepository.inferredNickname(registered)
        val title = "안녕하세요"
        return title.length + nickname.length
    }

    fun badge(nickname: String): String = "[$nickname]"

    fun badgeFromVariable(registered: Boolean): String {
        val nickname = ProfileRepository.inferredNickname(registered)
        return badge(nickname)
    }

    fun cardFromExpression(registered: Boolean): ProfileCard = ProfileCard(JavaProfileSource.nickname(registered))

    fun tagLine(registered: Boolean): String = ProfileRepository.tags(registered).joinToString(" · ") { it.uppercase() }

    fun annotatedNickname(registered: Boolean): String = AnnotatedProfileSource.nickname(registered) ?: "손님"

    fun lyingDisplayNameLength(registered: Boolean): Int {
        val name = AnnotatedProfileSource.displayName(registered)
        return name.length
    }

    // 컴파일러는 '항상 왼쪽' 이라고 경고하지만 바이트코드에 null 비교와 폴백이 남는다 — 화면의 ⑨ 결과가 그 실측
    @Suppress("USELESS_ELVIS")
    fun lyingDisplayNameOrGuest(registered: Boolean): String = AnnotatedProfileSource.displayName(registered) ?: "손님"
}

/**
 * 시나리오 하나를 실행한다(NPE 를 잡지 않는다). registered 는 호출하는 쪽이 넘긴다 —
 * 상수 false 를 박아 두면 R8 이 '언제나 null' 을 알아채 검사 자리를 throw null 로 접어 버려서, 실제 앱의 R8 결과를 잴 수 없었다.
 */
internal fun runScenario(case: PlatformCase, registered: Boolean): String = when (case) {
    PlatformCase.DECLARED_TYPE -> ProfileRepository.declaredNickname(registered)
    PlatformCase.INFERRED_USE_LATER -> ProfileRenderer.headerLength(registered).toString()
    PlatformCase.PASS_VARIABLE -> ProfileRenderer.badgeFromVariable(registered)
    PlatformCase.PASS_EXPRESSION -> ProfileRenderer.cardFromExpression(registered).nickname
    PlatformCase.LIST_ELEMENT -> ProfileRenderer.tagLine(registered)
    PlatformCase.JAVA_CALLS_KOTLIN -> JavaProfileSource.notifyListener(KotlinNicknameListener(), registered).toString()
    PlatformCase.ANNOTATED_NULLABLE -> ProfileRenderer.annotatedNickname(registered)
    PlatformCase.LYING_NON_NULL -> ProfileRenderer.lyingDisplayNameLength(registered).toString()
    PlatformCase.LYING_NON_NULL_ELVIS -> ProfileRenderer.lyingDisplayNameOrGuest(registered)
}

internal fun runCase(case: PlatformCase, registered: Boolean): CaseRun = try {
    CaseRun(case, runScenario(case, registered), exception = null, message = null, failedIn = null)
} catch (e: NullPointerException) {
    // 이 예제가 재는 것은 NPE 뿐 — 다른 예외는 버그이므로 그대로 올려 보낸다
    CaseRun(
        case = case,
        value = null,
        exception = e.javaClass.simpleName,
        message = e.message,
        failedIn = e.stackTrace.firstOrNull { it.className.startsWith(PLATFORM_LAB_PACKAGE) }?.let { frame ->
            "${frame.className.removePrefix("$PLATFORM_LAB_PACKAGE.")}.${frame.methodName}"
        }
    )
}

internal fun runGroup(group: CaseGroup, registered: Boolean): List<CaseRun> =
    PlatformCase.entries.filter { it.group == group }.map { runCase(it, registered) }

/** 화면용 — 메시지 속 긴 패키지 이름을 줄인다 */
internal fun String.withoutLabPackage(): String = replace("$PLATFORM_LAB_PACKAGE.", "")
