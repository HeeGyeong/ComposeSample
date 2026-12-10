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
import com.example.composesample.companionlab.CompanionLab
import com.example.composesample.presentation.MainHeader
import com.example.composesample.util.boldMarkup

/**
 * Kotlin companion 블록 · companion 확장(실험, #126)
 * - `companion { }` 블록은 JVM 에서 클래스 자체의 static 멤버가 되고(`$Companion` 클래스 · 인스턴스 없음),
 *   `companion fun Type.f()` 확장은 소유하지 않은 타입(자바 클래스 포함)에 `Type.f()` 형태의 멤버를 붙인다.
 * - 실제 코드는 `:companionlab` 모듈에만 있다 — 결합 플래그 `-Xcompanion-blocks-and-extensions`(2.4.21 · 2.5.0 모두)가
 *   컴파일 결과 전체를 pre-release 로 표시하므로 app 에 켜지 않고, 이 화면은 그 모듈의 자바 진입점 [CompanionLab] 만 부른다.
 * - 화면의 결과는 전부 그 모듈 코드를 이 기기에서 실행 · 리플렉션한 값이다.
 * - 참고 자료(URL/핵심 개념)는 같은 폴더 exampleGuide.kt 의 "Kotlin companion 블록 · 확장" 절.
 */

/** 이 화면(app 모듈) 쪽 Kotlin 클래스 — 메타데이터의 pre-release 비트를 모듈 클래스와 견주는 데 쓴다 */
private class ScreenMarker

@Composable
fun KotlinCompanionBlocksExampleUI(onBackEvent: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        MainHeader(
            title = "Kotlin companion 블록 · 확장",
            onBackIconClicked = onBackEvent
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item { ConceptCard() }
            item { BlockCard() }
            item { JavaCallCard() }
            item { ExtensionCard() }
            item { ObjectStillNeededCard() }
            item { FlagModuleCard() }
            item { PitfallCard() }
        }
    }
}

// ==================== 1. 개념 ====================

@Composable
private fun ConceptCard() {
    CompanionCard("1. companion 이 세 가지가 됐다") {
        Body(
            "Kotlin 2.5.0 에서 실험 기능으로 들어오는 두 문법을 기존 companion object 와 나란히 둔다. " +
                "셋 다 Kotlin 에서는 `Vector.of()` 처럼 부르지만 **JVM 에 생기는 것이 다르다.**"
        )
        Spacer(modifier = Modifier.height(10.dp))
        TableRow("문법", "JVM 에서 / 자바에서", header = true)
        TableRow("companion object { }", "`Vector\$Companion` 클래스 + `Companion` 필드 / `Vector.Companion.of()`")
        TableRow("companion { }", "**클래스 자체의 static** / `Vector.of()`")
        TableRow("companion fun T.f()", "**파일 파사드의 static, 수신 매개변수 없음** / `FileKt.f()`")
        Spacer(modifier = Modifier.height(8.dp))
        Caption(
            "출처: Kotlin 블로그 \"The Companions to Come\"(2026-09-30) · Kotlin 2.5.0-Beta2 what's new. " +
                "이 앱은 Kotlin 2.5.0 — 2.4.20 부터 들어 있는 결합 플래그로 실제로 컴파일해 돌린다(#126 은 2.4.21 에서 만들었다)."
        )
    }
}

// ==================== 2. 블록 ====================

@Composable
private fun BlockCard() {
    val kotlinCalls = remember { CompanionLab.kotlinCallSite() }
    val blockShape = remember { CompanionLab.blockShape() }
    val objectShape = remember { CompanionLab.objectShape() }

    CompanionCard("2. companion { } — 블록 멤버는 클래스의 static") {
        Code(
            "class Vector(val x: Int, val y: Int) {\n" +
                "    companion {\n" +
                "        const val MAX_COMPONENT = 100\n" +
                "        val ZERO: Vector = Vector(0, 0)\n" +
                "        private var created = 0\n" +
                "        fun of(x: Int, y: Int): Vector { created++; return Vector(x, y) }\n" +
                "        fun createdCount(): Int = created\n" +
                "    }\n" +
                "    fun scaled(k: Int) = of(x * k, y * k)  // 한정 없이 부름\n" +
                "}"
        )
        SubTitle("Kotlin 에서 부른 결과(이 기기에서 실행)")
        Results(kotlinCalls)
        SubTitle("JVM 모양 — 리플렉션으로 읽음")
        Results(blockShape)
        Spacer(modifier = Modifier.height(6.dp))
        Caption("같은 멤버를 companion object 로 쓴 LegacyVector:")
        Results(objectShape)
        Spacer(modifier = Modifier.height(8.dp))
        Body(
            "블록 쪽은 **중첩 클래스가 없고** `of` · `getZERO` 가 Vector 의 static 이다. companion object 쪽은 " +
                "`Companion` 클래스와 static 필드가 생기고, 바깥 클래스에 private 필드를 읽는 합성 접근자 `access\$getZERO\$cp` 가 더 붙는다."
        )
    }
}

// ==================== 3. 자바에서 ====================

@Composable
private fun JavaCallCard() {
    val javaCalls = remember { CompanionLab.javaCallSite() }

    CompanionCard("3. 자바에서 부르면") {
        Body("아래는 모듈 안 자바 클래스 `CompanionLab.javaCallSite()` 의 실제 코드다(같은 모듈이라 javac 가 Kotlin 클래스를 본다).")
        Code(
            "Vector.of(3, 4);                     // 블록 — 클래스 이름으로 바로\n" +
                "Vector.getZERO();\n" +
                "LegacyVector.Companion.of(1, 2);     // companion object — Companion 을 거침\n" +
                "LegacyVector.ofStatic(1, 2);         // @JvmStatic 을 단 멤버만 바로\n" +
                "CompanionExtensionsKt.unitX();       // companion 확장 — 파일 파사드\n" +
                "CompanionExtensionsKt.getUNIT_Y();"
        )
        SubTitle("실행 결과")
        Results(javaCalls)
        Spacer(modifier = Modifier.height(8.dp))
        Body(
            "블록은 `@JvmStatic` 없이도 자바에서 `Vector.of()` 다. 반대로 companion **확장**은 Kotlin 에서 `Vector.unitX()` 로 " +
                "보여도 자바에는 `Vector.unitX` 가 **없다**(cannot find symbol) — 파일 파사드 이름으로 불러야 한다."
        )
    }
}

// ==================== 4. 확장 ====================

@Composable
private fun ExtensionCard() {
    val extensionShape = remember { CompanionLab.extensionShape() }

    CompanionCard("4. companion fun T.f() — 남의 타입에 타입 수준 멤버") {
        Code(
            "companion fun Vector.unitX(): Vector = Vector(1, 0)\n" +
                "companion val Vector.UNIT_Y: Vector get() = Vector(0, 1)\n" +
                "companion fun StringBuilder.ofLines(vararg lines: String): StringBuilder\n\n" +
                "Vector.unitX()                      // 인스턴스 없이 타입에\n" +
                "StringBuilder.ofLines(\"a\", \"b\")      // 자바 클래스에도"
        )
        SubTitle("JVM 모양 — 파일 파사드 CompanionExtensionsKt")
        Results(extensionShape)
        Spacer(modifier = Modifier.height(8.dp))
        Body(
            "세 확장 모두 **수신 매개변수가 없다** — `unitX()` 는 인자 0개, `ofLines(String[])` 는 가변 인자 하나뿐이다. " +
                "일반 확장 `fun Vector.f()` 는 수신이 첫 매개변수(`f(Vector)`)인 것과 다르다. 확장 프로퍼티는 백킹 필드가 없어 게터만 있다."
        )
    }
}

// ==================== 5. companion object 가 남는 곳 ====================

@Composable
private fun ObjectStillNeededCard() {
    val values = remember { CompanionLab.valueUse() }

    CompanionCard("5. 그래도 companion object 가 필요한 곳") {
        Body("companion object 는 **값**이라 인터페이스를 구현해 그대로 넘길 수 있다. 블록은 값이 아니다.")
        Code(
            "class LegacyVector(…) {\n" +
                "    companion object : VectorParser<LegacyVector> { override fun parse(text: String) = … }\n" +
                "}\n" +
                "parseAll(LegacyVector, listOf(\"1,2\", \"3, 4\"))   // ✅\n" +
                "parseAll(Vector, …)                             // ❌ 컴파일 오류"
        )
        Results(values)
        Spacer(modifier = Modifier.height(8.dp))
        TableRow("확인한 것(2.4.21 · 2.5.0 같음)", "결과", header = true)
        TableRow("블록을 값으로", "classifier 'class Vector : Any' does not have a companion object, so it cannot be used as an expression")
        TableRow("블록 안 init { }", "illegal initializer inside companion block — 초기화는 프로퍼티 초기식으로만")
        TableRow("한 클래스에 둘 다", "된다 — companion object 는 `\$Companion` 클래스로, 블록 멤버는 바깥 클래스 static 으로")
        TableRow("const · private var", "`public static final int MAX_COMPONENT` · `private static int created`")
    }
}

// ==================== 6. 플래그와 모듈 ====================

@Composable
private fun FlagModuleCard() {
    val moduleXi = remember { CompanionLab.metadataExtraInt(CompanionLab.blockClass()) }
    val screenXi = remember { CompanionLab.metadataExtraInt(ScreenMarker::class.java) }

    CompanionCard("6. 왜 모듈을 따로 뒀나 — pre-release 표시") {
        Body(
            "companion 확장을 켜는 플래그는 2.5.0 에도 결합 플래그 `${CompanionLab.FLAG}` 하나뿐이다. 이 플래그로 컴파일한 결과는 블록을 안 쓴 클래스까지 " +
                "**전부 pre-release 로 표시**되고, 플래그 없는 컴파일러는 그 클래스를 직접 참조하면 읽지 못한다."
        )
        Spacer(modifier = Modifier.height(8.dp))
        TableRow("Kotlin 메타데이터 xi", "pre-release 비트(2)", header = true)
        TableRow("모듈의 Vector", "$moduleXi → " + if (moduleXi >= 0 && moduleXi and 2 != 0) "켜짐" else "꺼짐")
        TableRow("이 화면(app)", "$screenXi → " + if (screenXi >= 0 && screenXi and 2 != 0) "켜짐" else "꺼짐")
        Spacer(modifier = Modifier.height(8.dp))
        Code(
            "// 플래그 없는 app 에서 Vector 를 직접 부르면\n" +
                "error: class '…Vector' was compiled by a pre-release version of Kotlin\n" +
                "       and cannot be loaded by this version of the compiler.\n" +
                "// 2.5.0 은 여기에 하나를 더 붙인다\n" +
                "error: the feature \"companion blocks\" is experimental and should be enabled explicitly."
        )
        Body(
            "그래서 플래그는 `:companionlab` 모듈에만 켜고, app 은 그 모듈의 **자바 클래스 CompanionLab**(Kotlin 메타데이터가 없음)만 " +
                "부른다. 주고받는 것도 String · List 같은 JDK 타입뿐이다. 모듈을 붙이기 전후로 app 의 클래스 · KSP 산출물 해시가 같았다 — " +
                "다른 예제는 이 플래그를 보지 않는다."
        )
        Spacer(modifier = Modifier.height(6.dp))
        Caption(
            "2.4.21 은 블록만 켜는 `-Xcompanion-blocks` 를 \"flag is not supported by this version of the compiler\" 로 받지 않았다. " +
                "2.5.0 은 받고 그 결과는 pre-release 가 아니다(xi 48) — 그래도 플래그 없는 쪽은 블록 멤버를 부르지 못해(experimental 오류) " +
                "블록을 app 으로 옮기려면 app 에도 그 플래그가 필요하다. companion 확장은 결합 플래그뿐이라 모듈을 그대로 둔다."
        )
    }
}

// ==================== 7. 함정 ====================

@Composable
private fun PitfallCard() {
    CompanionCard("7. 걸리는 것들") {
        Pitfall(
            "같은 파일의 같은 이름 확장은 JVM 에서 겹친다",
            "수신 타입만 다른 `companion fun A.parse(s: String): String` 과 `companion fun B.parse(s: String): String` 은 수신이 " +
                "매개변수에 없어 둘 다 `parse(String)` — \"platform declaration clash\" 컴파일 오류다. 일반 확장은 수신이 첫 매개변수라 " +
                "안 겹친다. `@JvmName` 이나 파일을 나눠 푼다. 반환 타입이 다르면 컴파일은 되지만 자바에서는 모호한 호출이 된다."
        )
        Pitfall(
            "자바에서 companion 확장은 클래스에 없다",
            "Kotlin 의 `Vector.unitX()` 가 자바에서는 `CompanionExtensionsKt.unitX()` 다. 자바 쪽 API 로 내놓을 것이면 블록 멤버로 두거나 " +
                "`@file:JvmName` 으로 파사드 이름을 정한다."
        )
        Pitfall(
            "플래그 하나가 모듈 전체를 pre-release 로 만든다",
            "블록을 한 줄도 안 쓴 클래스까지 표시된다. 라이브러리로 배포하는 모듈이면 쓰는 쪽이 모두 같은 플래그나 " +
                "`-Xskip-prerelease-check` 를 켜야 한다 — 그 경우 쓰는 쪽 결과도 pre-release 가 된다."
        )
        Pitfall(
            "블록 안에서 초기화 블록을 못 쓴다",
            "companion object 에서 쓰던 `init { }` 을 그대로 옮기면 컴파일 오류다. 순서가 필요한 초기화는 프로퍼티 초기식이나 " +
                "지연 초기화(`by lazy`)로 바꾼다."
        )
    }
}

// ==================== 공통 요소 ====================

@Composable
private fun CompanionCard(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFF6A1B9A))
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
            .background(Color(0xFFF3E5F5), RoundedCornerShape(6.dp))
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        lines.forEach { line ->
            Text(text = line, fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = Color(0xFF4A148C), lineHeight = 14.sp)
        }
    }
}

@Composable
private fun TableRow(first: String, second: String, header: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (header) Color(0xFFEDE7F6) else Color.Transparent)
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
