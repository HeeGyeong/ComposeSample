package com.example.composesample.valueclasslab;

import java.util.ArrayList;
import java.util.List;

/**
 * app 이 부르는 유일한 진입점(#195).
 *
 * 이 모듈은 -Xfull-value-classes 로 컴파일돼 Kotlin 클래스가 전부 pre-release 로 표시된다.
 * 플래그 없는 app 의 Kotlin 컴파일러는 그 클래스를 직접 참조하면 읽지 못하므로, 자바로 쓴 이 클래스(Kotlin 메타데이터 없음)가
 * JDK 타입(String · List · Class)만 주고받는다 — :companionlab 의 CompanionLab 과 같은 방식(ARCHITECTURE.md ARCH-06 · ARCH-08).
 *
 * 동시에 이 파일의 javaCallSite() 가 "자바에서 full value class 를 쓰면 어떻게 보이나" 의 실제 코드다.
 */
public final class ValueClassLab {

    /** 이 모듈에만 켠 실험 플래그 */
    public static final String FLAG = "-Xfull-value-classes";

    private ValueClassLab() {
    }

    public static List<String> equality() {
        return ValueClassCallsKt.equalityRows();
    }

    public static List<String> construction() {
        return ValueClassCallsKt.constructionRows();
    }

    public static List<String> destructuring() {
        return ValueClassCallsKt.destructuringRows();
    }

    public static List<String> hierarchy() {
        List<String> out = new ArrayList<>(ValueClassCallsKt.hierarchyRows());
        out.addAll(ValueClassCallsKt.shapeOf(NotFound.class));
        return out;
    }

    public static List<String> javaCallSite() {
        List<String> out = new ArrayList<>();
        Point a = new Point(1.0, 2.0);
        Point b = new Point(1.0, 2.0);
        out.add("new Point(1.0, 2.0).getX() → " + a.getX());
        out.add("a.equals(b) → " + a.equals(b));
        // 자바의 == 는 참조 비교 — Kotlin 은 같은 비교(===)를 컴파일 오류로 막지만 자바에서는 막을 수 없다
        out.add("a == b → " + (a == b) + "   // 참조 비교: 인스턴스가 따로 있다");
        try {
            new Point(Double.NaN, 0.0);
            out.add("new Point(Double.NaN, 0.0) → 통과");
        } catch (IllegalArgumentException e) {
            out.add("new Point(Double.NaN, 0.0) → IllegalArgumentException: " + e.getMessage());
        }
        out.add("ValueClassCallsKt.takePoint(a) → " + ValueClassCallsKt.takePoint(a) + "   // 이름 그대로");
        return out;
    }

    /** full value class · data class · @JvmInline · 한 프로퍼티 full value class 의 JVM 모양 */
    public static List<String> shapes() {
        List<String> out = new ArrayList<>();
        out.addAll(ValueClassCallsKt.shapeOf(Point.class));
        out.addAll(ValueClassCallsKt.shapeOf(PointData.class));
        out.addAll(ValueClassCallsKt.shapeOf(Meters.class));
        out.addAll(ValueClassCallsKt.shapeOf(Celsius.class));
        return out;
    }

    /** takePoint · takeMeters · takeCelsius 의 JVM 이름 · 매개변수 타입 */
    public static List<String> parameterShapes() {
        return ValueClassCallsKt.signaturesOf(ValueClassCallsKt.class, "take");
    }

    /** Kotlin 메타데이터 extraInt — app 이 자기 클래스를 넘겨 이 모듈 클래스와 견준다 */
    public static int metadataExtraInt(Class<?> cls) {
        return ValueClassCallsKt.metadataExtraInt(cls);
    }

    /** 이 모듈의 full value class */
    public static Class<?> valueClass() {
        return Point.class;
    }

    /** 같은 모듈의 data class — value class 를 쓰지 않았지만 같은 컴파일 단위 */
    public static Class<?> dataClass() {
        return PointData.class;
    }
}
