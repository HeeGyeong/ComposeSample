package com.example.composesample.companionlab;

import java.util.ArrayList;
import java.util.List;

/**
 * app 이 부르는 유일한 진입점(#126).
 *
 * 이 모듈은 -Xcompanion-blocks-and-extensions 로 컴파일돼 Kotlin 클래스가 전부 pre-release 로 표시된다.
 * 플래그 없는 app 의 Kotlin 컴파일러는 그 클래스를 직접 참조하면 읽지 못하므로, 자바로 쓴 이 클래스(Kotlin 메타데이터 없음)가
 * JDK 타입(String · List · Class)만 주고받는다. app 의 Kotlin 은 이 클래스의 자바 시그니처만 본다.
 *
 * 동시에 이 파일의 javaCallSite() 가 "자바에서 부르면 어떻게 보이나" 의 실제 코드다 — 같은 모듈 안이라 javac 가 Kotlin 클래스를 본다.
 */
public final class CompanionLab {

    /** 이 모듈에만 켠 실험 플래그 */
    public static final String FLAG = "-Xcompanion-blocks-and-extensions";

    private CompanionLab() {
    }

    public static List<String> kotlinCallSite() {
        return KotlinCallSiteKt.kotlinCallSite();
    }

    public static List<String> javaCallSite() {
        List<String> out = new ArrayList<>();
        // companion 블록 — 블록 멤버는 Vector 자체의 static 이라 클래스 이름으로 바로 부른다
        out.add("Vector.of(3, 4) → " + Vector.of(3, 4));
        out.add("Vector.getZERO() → " + Vector.getZERO());
        out.add("Vector.MAX_COMPONENT → " + Vector.MAX_COMPONENT);
        // companion object — Companion 인스턴스를 거친다(@JvmStatic 을 단 멤버만 클래스 이름으로)
        out.add("LegacyVector.Companion.of(1, 2) → " + LegacyVector.Companion.of(1, 2));
        out.add("LegacyVector.Companion.getZERO() → " + LegacyVector.Companion.getZERO());
        out.add("LegacyVector.ofStatic(1, 2) → " + LegacyVector.ofStatic(1, 2) + "   // @JvmStatic");
        // companion 확장 — 수신 클래스(Vector · StringBuilder)가 아니라 파일 파사드의 static
        out.add("CompanionExtensionsKt.unitX() → " + CompanionExtensionsKt.unitX());
        out.add("CompanionExtensionsKt.getUNIT_Y() → " + CompanionExtensionsKt.getUNIT_Y());
        out.add("CompanionExtensionsKt.ofLines(\"a\", \"b\") → "
                + CompanionExtensionsKt.ofLines("a", "b").toString().trim().replace("\n", "⏎"));
        return out;
    }

    /** companion 블록 클래스의 JVM 모양 */
    public static List<String> blockShape() {
        return KotlinCallSiteKt.shapeOf(Vector.class);
    }

    /** companion object 클래스의 JVM 모양 — 바깥 클래스와 Companion 클래스 둘 */
    public static List<String> objectShape() {
        List<String> out = new ArrayList<>(KotlinCallSiteKt.shapeOf(LegacyVector.class));
        out.addAll(KotlinCallSiteKt.shapeOf(LegacyVector.Companion.class));
        return out;
    }

    /** companion 확장이 사는 파일 파사드의 JVM 모양 */
    public static List<String> extensionShape() {
        return KotlinCallSiteKt.shapeOf(CompanionExtensionsKt.class);
    }

    public static List<String> valueUse() {
        return KotlinCallSiteKt.valueUse();
    }

    /** Kotlin 메타데이터 extraInt — app 이 자기 클래스를 넘겨 이 모듈 클래스와 견준다 */
    public static int metadataExtraInt(Class<?> cls) {
        return KotlinCallSiteKt.metadataExtraInt(cls);
    }

    /** 이 모듈의 대표 클래스(companion 블록을 가진 Vector) */
    public static Class<?> blockClass() {
        return Vector.class;
    }
}
