package com.example.composesample.presentation.example.component.architecture.development.language.platformtype;

import java.util.Arrays;
import java.util.List;

/**
 * 플랫폼 타입 예제(#209)의 '오래된 Java 코드' — nullability 주석이 하나도 없다.
 * Kotlin 은 반환 타입을 String! · (Mutable)List<String!>! (플랫폼 타입)로 보고, null 여부를 묻지 않는다.
 */
public final class JavaProfileSource {

    private JavaProfileSource() {
    }

    /** 가입하지 않은 사용자는 별명이 없다 → null. 시그니처에는 그 말이 없다. */
    public static String nickname(boolean registered) {
        return registered ? "kotlin" : null;
    }

    /** 태그 목록 — 미가입 사용자는 지워진 태그 자리가 null 로 남아 있다. */
    public static List<String> tags(boolean registered) {
        return registered ? Arrays.asList("android", "kotlin", "compose") : Arrays.asList("android", null, "compose");
    }

    /** Java 가 Kotlin 리스너를 부른다 — 별명이 없으면 null 을 그대로 넘긴다. */
    public static int notifyListener(NicknameListener listener, boolean registered) {
        return listener.onNickname(nickname(registered));
    }
}
