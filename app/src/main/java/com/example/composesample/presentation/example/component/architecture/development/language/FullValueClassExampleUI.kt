package com.example.composesample.presentation.example.component.architecture.development.language

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.composesample.presentation.MainHeader
import com.example.composesample.util.boldMarkup
import com.example.composesample.valueclasslab.ValueClassLab

/**
 * Kotlin 2.5.0 full value class(실험, #195)
 * - `value class Point(val x: Double, val y: Double)` — 프로퍼티가 여럿인 value class. equals · hashCode · toString 만 생기고
 *   copy · componentN 은 없으며, 구조 분해는 이름으로 풀린다.
 * - 실제 코드는 `:valueclasslab` 모듈에만 있다 — `-Xfull-value-classes` 가 컴파일 결과 전체를 pre-release 로 표시하므로 app 에
 *   켜지 않고, 이 화면은 그 모듈의 자바 진입점 [ValueClassLab] 만 부른다(ARCHITECTURE.md ARCH-08).
 * - 화면의 결과는 전부 그 모듈 코드를 이 기기에서 실행 · 리플렉션한 값이다. 컴파일 오류 문구는 단독 2.5.0 컴파일러 측정값이다.
 * - 참고 자료(URL/핵심 개념)는 같은 폴더 exampleGuide.kt 의 "Kotlin 2.5.0 full value class" 절.
 */

/** 이 화면(app 모듈) 쪽 Kotlin 클래스 — 메타데이터의 pre-release 비트를 모듈 클래스와 견주는 데 쓴다 */
private class ValueClassScreenMarker

@Composable
fun FullValueClassExampleUI(onBackEvent: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        MainHeader(
            title = "Kotlin 2.5 full value class",
            onBackIconClicked = onBackEvent
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item { ConceptCard() }
            item { EqualityCard() }
            item { ConstructionCard() }
            item { DestructuringCard() }
            item { HierarchyCard() }
            item { RestrictionCard() }
            item { JvmShapeCard() }
            item { FlagModuleCard() }
            item { PitfallCard() }
        }
    }
}

// ==================== 1. 개념 ====================

@Composable
private fun ConceptCard() {
    ValueCard("1. 프로퍼티가 여럿인 value class") {
        Body(
            "지금까지 value class 는 `@JvmInline` 을 달고 프로퍼티 **하나**만 감쌀 수 있었다. Kotlin 2.5.0 은 실험 플래그 " +
                "`${ValueClassLab.FLAG}` 로 프로퍼티가 여럿인 **full value class** 를 연다 — 정체성(identity) 없이 값만으로 같고 다름이 정해지는 타입이다."
        )
        Code(
            "value class Point(val x: Double, val y: Double) {\n" +
                "    init { require(x.isFinite() && y.isFinite()) { \"유한한 값만: (\$x, \$y)\" } }\n" +
                "    val length: Double get() = sqrt(x * x + y * y)\n" +
                "    operator fun plus(other: Point) = Point(x + other.x, y + other.y)\n" +
                "    fun withX(newX: Double) = Point(newX, y)\n" +
                "}"
        )
        TableRow("", "full value class / data class / @JvmInline", header = true)
        TableRow("프로퍼티", "여럿 / 여럿 / **하나**")
        TableRow("생성 함수", "equals · hashCode · toString / + copy · componentN / equals · hashCode · toString")
        TableRow("=== · synchronized", "**컴파일 오류** / 된다 / 컴파일 오류")
        TableRow("구조 분해", "**이름으로** / 위치로(componentN) / 없음")
        TableRow("JVM(2.5.0)", "일반 final 클래스 / 일반 final 클래스 / 값으로 펼침(box-impl)")
        Spacer(modifier = Modifier.height(6.dp))
        Caption(
            "출처: Kotlin 2.5.0 what's new 'Full value classes'(Experimental) · KEEP-0454 · Kotlin 블로그 \"Value classes in Kotlin 2.5.0 and beyond\". " +
                "이 앱은 Kotlin 2.5.0 — 플래그를 `:valueclasslab` 모듈에만 켜 실제로 컴파일해 돌린다."
        )
    }
}

// ==================== 2. 같음 ====================

@Composable
private fun EqualityCard() {
    val rows = remember { ValueClassLab.equality() }
    val javaRows = remember { ValueClassLab.javaCallSite() }

    ValueCard("2. 같음은 data class 처럼 — 정체성은 쓰지 못한다") {
        SubTitle("Kotlin 에서(이 기기에서 실행)")
        Results(rows)
        SubTitle("자바에서 — 모듈 안 ValueClassLab.javaCallSite() 의 실제 코드")
        Results(javaRows)
        Spacer(modifier = Modifier.height(8.dp))
        Body(
            "equals · hashCode 는 data class 와 **같은 값**을 낸다 — Double 은 `compare` 로 견줘 `0.0` 과 `-0.0` 이 다르다. " +
                "Kotlin 은 `a === b` 를 \"identity equality … is prohibited\" 컴파일 오류로 막지만, 2.5.0 의 JVM 표현은 평범한 객체라 " +
                "자바의 `==` 는 서로 다른 인스턴스를 그대로 본다(false). 정체성에 기대지 말라는 약속은 Kotlin 컴파일러만 지킨다."
        )
    }
}

// ==================== 3. 생성 검사 · copy 대신 ====================

@Composable
private fun ConstructionCard() {
    val rows = remember { ValueClassLab.construction() }

    ValueCard("3. init 검사 · 계산 프로퍼티 · copy 대신") {
        Results(rows)
        Spacer(modifier = Modifier.height(8.dp))
        Body(
            "`init { require(…) }` 은 그대로 된다 — 자바에서 `new Point(NaN, 0.0)` 으로 만들어도 같은 예외다(2번 카드). 본문에 값을 " +
                "**저장하는** 프로퍼티는 안 되지만 게터만 있는 계산 프로퍼티는 된다. `copy` 가 없어 값을 바꾼 새 인스턴스는 직접 만든다 — " +
                "what's new 는 이후 릴리스의 'copy vars'(KT-44653)를 예고한다."
        )
    }
}

// ==================== 4. 구조 분해 ====================

@Composable
private fun DestructuringCard() {
    val rows = remember { ValueClassLab.destructuring() }

    ValueCard("4. 구조 분해 — 같은 val (y, x) 가 다르게 풀린다") {
        Code(
            "val (y, x) = Point(3.0, 1.0)       // full value class\n" +
                "val (y, x) = PointData(3.0, 1.0)   // data class — 이름을 뒤집어 적었다"
        )
        Results(rows)
        Spacer(modifier = Modifier.height(8.dp))
        Body(
            "full value class 에는 componentN 이 없어 괄호 구조 분해가 **프로퍼티 이름**으로 풀린다 — 변수 이름을 뒤집어도 y 에는 y 가 " +
                "들어간다. data class 는 여전히 **위치**(component1 · component2)라 같은 줄이 x 를 y 에 넣는다. 2.5.0 기본값(only-syntax)에서 " +
                "둘 다 경고 없이 컴파일됐다. 이름이 프로퍼티에 없으면(`val (a, b) = p`) \"unresolved reference 'a' on receiver of type 'Point'\", " +
                "위치 구문 `val [a, b] = p` 는 \"requires operator function 'component1()'\" 오류다."
        )
        Caption(
            "what's new 2.5.0 은 \"val (x, y) 는 위치 기반 동작을 유지한다\"고 적었지만, 그것은 componentN 이 있는 타입 이야기다 — " +
                "full value class 에서는 위처럼 이름으로 풀렸다(단독 2.5.0 컴파일러와 이 기기 결과가 같음)."
        )
    }
}

// ==================== 5. sealed value class · value object ====================

@Composable
private fun HierarchyCard() {
    val rows = remember { ValueClassLab.hierarchy() }

    ValueCard("5. sealed value class · value object") {
        Code(
            "sealed value class OrderedInterval<T : Comparable<T>> protected constructor(start: T, end: T) {\n" +
                "    init { require(start <= end) }\n" +
                "}\n" +
                "value class IntInterval(val start: Int, val end: Int) : OrderedInterval<Int>(start, end)\n\n" +
                "sealed interface LookupResult\n" +
                "value class Found(val name: String) : LookupResult\n" +
                "value object NotFound : LookupResult      // 프로퍼티 없는 값"
        )
        Results(rows)
        Spacer(modifier = Modifier.height(8.dp))
        Body(
            "full value class 는 **abstract(sealed)** 일 수 있고, 인터페이스와 달리 부모의 `init` 이 모든 하위 값을 만들 때 돈다. " +
                "부모 주 생성자에는 `val` 을 둘 수 없다(\"sealed value class primary constructor cannot have property parameters\"). " +
                "프로퍼티가 없는 값은 `value object` 로 쓴다 — JVM 에서는 `INSTANCE` 하나를 가진 클래스이고 hashCode 는 0 이다."
        )
    }
}

// ==================== 6. 컴파일러가 막는 것 ====================

@Composable
private fun RestrictionCard() {
    ValueCard("6. 컴파일러가 막는 것 — 단독 2.5.0 컴파일러 측정") {
        TableRow("코드", "결과", header = true)
        TableRow("a === b", "identity equality for arguments of types 'Point' and 'Point' is prohibited")
        TableRow("synchronized(p) { }", "synchronizing on 'Point' is forbidden")
        TableRow("p.copy(x = 1.0)", "unresolved reference 'copy'")
        TableRow("본문 val d = x * 2", "value class cannot have properties with backing fields")
        TableRow("val z by lazy { x }", "value class cannot have delegated properties")
        TableRow("var x · 그냥 x", "primary constructor must only have final read-only ('val') property parameters")
        TableRow("open value class", "value class cannot be open")
        TableRow("value class Empty()", "must have at least one primary constructor parameter — 프로퍼티 없는 값은 value object")
        TableRow("sealed 부모의 val", "sealed value class primary constructor cannot have property parameters")
        Spacer(modifier = Modifier.height(6.dp))
        TableRow("된다", "", header = true)
        TableRow("init · require", "생성마다 돈다(자바 생성 포함)")
        TableRow("계산 프로퍼티 · 함수", "`val length get() = …` · `operator fun plus`")
        TableRow("인터페이스 · 제네릭", "`value class Size(…) : HasArea` · `value class Pair2<T>(val a: T, val b: T)`")
        TableRow("인터페이스 위임", "`value class D(val s: String, val t: String) : CharSequence by s` — 프로퍼티 위임과 달리 통과")
        Spacer(modifier = Modifier.height(6.dp))
        Caption(
            "플래그 없이 같은 선언을 컴파일하면 \"the feature \\\"full value classes\\\" is experimental\" 오류, `@JvmInline` 없는 한 프로퍼티 " +
                "value class 는 \"value classes without '@JvmInline' annotation are not yet supported\" 오류다."
        )
    }
}

// ==================== 7. JVM 모양 ====================

@Composable
private fun JvmShapeCard() {
    val shapes = remember { ValueClassLab.shapes() }
    val parameters = remember { ValueClassLab.parameterShapes() }

    ValueCard("7. JVM 모양 — 펼쳐지지 않는 일반 클래스") {
        SubTitle("선언된 생성자 · 메서드 — 리플렉션으로 읽음(* 는 합성 생성자, 합성 메서드는 따로)")
        Results(shapes)
        SubTitle("같은 모양의 함수 셋 — fun takePoint(p: Point) · takeMeters(m: Meters) · takeCelsius(c: Celsius)")
        Results(parameters)
        Spacer(modifier = Modifier.height(8.dp))
        Body(
            "full value class(Point · 한 프로퍼티 Celsius)는 public 생성자 · 게터 · 세 함수를 가진 **평범한 final 클래스**다 — " +
                "`box-impl` 도 이름 바꾸기(mangling)도 없어 자바에서 그대로 부르고, 값마다 객체가 생긴다. `@JvmInline` Meters 만 " +
                "`double` 로 펼쳐지고 그 대가로 함수 이름이 `takeMeters-…` 로 바뀐다. 즉 2.5.0 의 full value class 는 data class 와 같은 " +
                "할당 비용에 **언어 규칙**(정체성 금지 · 이름 구조 분해)만 더한 단계다."
        )
        Caption(
            "JVM 의 값 객체(Valhalla)로 내리는 `-Xvalhalla-value-classes` 는 2.5.0 컴파일러에서 \"require JVM target 28 or later and the " +
                "'-Xjvm-enable-preview' flag\" 오류다 — 바이트코드 17 인 Android 앱에서는 켤 수 없다."
        )
    }
}

// ==================== 8. 플래그와 모듈 ====================

@Composable
private fun FlagModuleCard() {
    val valueXi = remember { ValueClassLab.metadataExtraInt(ValueClassLab.valueClass()) }
    val dataXi = remember { ValueClassLab.metadataExtraInt(ValueClassLab.dataClass()) }
    val screenXi = remember { ValueClassLab.metadataExtraInt(ValueClassScreenMarker::class.java) }

    ValueCard("8. 왜 모듈을 따로 뒀나 — pre-release 표시") {
        Body(
            "`${ValueClassLab.FLAG}` 로 컴파일한 결과는 value class 를 안 쓴 클래스까지 **전부 pre-release 로 표시**된다 — 같은 모듈의 " +
                "data class PointData 도 켜져 있다."
        )
        Spacer(modifier = Modifier.height(8.dp))
        TableRow("Kotlin 메타데이터 xi", "pre-release 비트(2)", header = true)
        TableRow("모듈의 Point", "$valueXi → " + preRelease(valueXi))
        TableRow("모듈의 PointData", "$dataXi → " + preRelease(dataXi))
        TableRow("이 화면(app)", "$screenXi → " + preRelease(screenXi))
        Spacer(modifier = Modifier.height(8.dp))
        Code(
            "// 플래그 없는 app 에서 Point 를 직접 부르면\n" +
                "error: class '…Point' was compiled by a pre-release version of Kotlin\n" +
                "       and cannot be loaded by this version of the compiler.\n" +
                "error: the feature \"full value classes\" is experimental and should be enabled explicitly."
        )
        Body(
            "그래서 플래그는 `:valueclasslab` 모듈에만 켜고, app 은 그 모듈의 **자바 클래스 ValueClassLab**(Kotlin 메타데이터가 없음)만 " +
                "부른다. 주고받는 것도 String · List · Class 같은 JDK 타입뿐이다 — #126 companion 블록 예제의 `:companionlab` 과 같은 방식이다."
        )
    }
}

private fun preRelease(xi: Int): String = if (xi >= 0 && xi and 2 != 0) "켜짐" else "꺼짐"

// ==================== 9. 함정 ====================

@Composable
private fun PitfallCard() {
    ValueCard("9. 걸리는 것들") {
        Pitfall(
            "data class 를 바꾸면 구조 분해의 뜻이 바뀐다",
            "`val (a, b) = point` 처럼 위치로 받던 코드는 value class 로 바꾸는 순간 이름으로 풀린다 — 이름이 다르면 컴파일 오류, " +
                "이름을 뒤집어 적었으면 **값이 조용히 바뀐다**(4번 카드). 옮기기 전에 구조 분해 자리를 이름으로 고쳐 둔다."
        )
        Pitfall(
            "아직 성능 이득이 아니다",
            "2.5.0 의 JVM 표현은 일반 클래스라 data class 와 같은 할당이 생긴다. 지금 얻는 것은 정체성 금지 · 이름 구조 분해 같은 " +
                "언어 규칙이다. 할당을 없애려면 여전히 프로퍼티 하나짜리 `@JvmInline` 이다."
        )
        Pitfall(
            "copy 가 없다",
            "`copy(x = …)` 대신 `withX(…)` 같은 함수를 직접 둔다. 프로퍼티가 많으면 손이 많이 간다 — 이후 릴리스의 copy vars 를 기다린다."
        )
        Pitfall(
            "플래그 하나가 모듈 전체를 pre-release 로 만든다",
            "value class 를 한 줄도 안 쓴 클래스까지 표시된다. 라이브러리로 배포하면 쓰는 쪽도 플래그나 `-Xskip-prerelease-check` 가 필요하다."
        )
        Pitfall(
            "자바는 규칙 밖이다",
            "Kotlin 이 막는 `===` · `synchronized` 를 자바는 그대로 할 수 있다. 자바와 섞는 모듈이면 정체성에 기대는 코드가 남지 않았는지 본다."
        )
    }
}

// ==================== 공통 요소 ====================

@Composable
private fun ValueCard(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFF00695C))
            Spacer(modifier = Modifier.height(8.dp))
            content()
        }
    }
}

@Composable
private fun Body(text: String) {
    Text(text = text.boldMarkup(), fontSize = 13.sp, color = Color(0xFF424242), lineHeight = 19.sp)
}

@Composable
private fun Caption(text: String) {
    Text(text = text.boldMarkup(), fontSize = 11.sp, color = Color(0xFF757575), lineHeight = 16.sp)
}

@Composable
private fun SubTitle(text: String) {
    Spacer(modifier = Modifier.height(8.dp))
    Text(text = text, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF37474F))
    Spacer(modifier = Modifier.height(4.dp))
}

@Composable
private fun Code(text: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .background(Color(0xFF263238), RoundedCornerShape(6.dp))
            .horizontalScroll(rememberScrollState())
            .padding(10.dp)
    ) {
        Text(text = text, fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = Color(0xFFECEFF1), lineHeight = 15.sp)
    }
}

@Composable
private fun Results(lines: List<String>) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFFE0F2F1), RoundedCornerShape(6.dp))
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        lines.forEach { line ->
            Text(text = line, fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = Color(0xFF004D40), lineHeight = 14.sp)
        }
    }
}

@Composable
private fun TableRow(first: String, second: String, header: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (header) Color(0xFFE0F2F1) else Color.Transparent)
            .padding(vertical = 4.dp, horizontal = 6.dp)
    ) {
        Text(
            text = first.boldMarkup(),
            modifier = Modifier.width(118.dp),
            fontSize = 11.sp,
            fontWeight = if (header) FontWeight.Bold else FontWeight.Normal,
            fontFamily = if (header) FontFamily.Default else FontFamily.Monospace,
            color = Color(0xFF37474F),
            lineHeight = 15.sp
        )
        Text(
            text = second.boldMarkup(),
            modifier = Modifier.weight(1f),
            fontSize = 11.sp,
            fontWeight = if (header) FontWeight.Bold else FontWeight.Normal,
            color = Color(0xFF616161),
            lineHeight = 15.sp
        )
    }
}

@Composable
private fun Pitfall(title: String, description: String) {
    Column(modifier = Modifier.padding(bottom = 10.dp)) {
        Text(text = title, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF37474F))
        Spacer(modifier = Modifier.height(2.dp))
        Caption(description)
    }
}
