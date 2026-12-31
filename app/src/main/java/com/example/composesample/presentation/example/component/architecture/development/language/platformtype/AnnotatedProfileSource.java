package com.example.composesample.presentation.example.component.architecture.development.language.platformtype;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * 같은 데이터에 androidx.annotation 주석을 단 판(#209) — Kotlin 은 String? / String 으로 본다(플랫폼 타입이 아니다).
 * 주석은 검사가 아니라 약속이다: displayName 은 @NonNull 이라고 적었지만 미가입이면 null 을 돌려준다.
 */
public final class AnnotatedProfileSource {

    private AnnotatedProfileSource() {
    }

    @Nullable
    public static String nickname(boolean registered) {
        return registered ? "kotlin" : null;
    }

    /** 거짓 주석 — @NonNull 인데 null 을 돌려줄 수 있다(javac 도 lint 도 막지 않는다). */
    @NonNull
    public static String displayName(boolean registered) {
        return registered ? "kotlin" : null;
    }
}
