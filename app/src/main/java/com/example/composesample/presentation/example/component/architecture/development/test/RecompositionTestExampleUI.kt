package com.example.composesample.presentation.example.component.architecture.development.test

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.CardDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.composesample.presentation.MainHeader

/**
 * Recomposition 추적을 위한 카운터 클래스
 *
 * 핵심: Compose State가 아닌 일반 클래스를 사용하여
 * SideEffect에서 카운트를 증가시켜도 recomposition이 발생하지 않음
 */
class RecompositionCounter {
    var count = 0
        private set

    fun increment() {
        count++
    }

    fun reset() {
        count = 0
    }
}

/**
 * Catching Excessive Recompositions in Jetpack Compose with Tests
 *
 * 이 예제에서 배울 수 있는 것:
 * 1. SideEffect를 사용한 Recomposition 추적 방법
 * 2. Compose State vs 일반 객체의 차이
 * 3. 확실히 불안정한 타입(var)은 인스턴스(===), @Stable/@Immutable 타입은 equals 로 비교된다(Strong Skipping)
 * 4. remember 가 아끼는 것은 리컴포지션이 아니라 계산
 * 5. derivedStateOf 는 remember { } 안에서 상태를 읽게 둔다(키로 다시 만들지 않는다)
 * 6. 람다는 캡처한 값이 바뀔 때만 새 인스턴스다
 *
 * 세는 규칙(2026-12-04 다시 씀 — 그 전에는 세는 자리와 읽는 자리가 달라 숫자가 설명과 맞지 않았다):
 * - 트리거 상태는 카드 함수 본문에서 읽는다 → 그 함수 스코프가 다시 돈다(부모 리컴포지션)
 * - 화면에 보이는 횟수(…Display)는 Card { } 람다 안에서만 읽는다 → Refresh 는 그 람다만 다시 돌리고,
 *   세는 대상인 자식은 받은 값이 그대로라 건너뛴다(Refresh 가 숫자를 올리지 않는다)
 * - 세는 대상 자식은 표시용 값을 받지 않는다(받으면 Refresh 때마다 다시 그려진다)
 */
@Composable
fun RecompositionTestExampleUI(
    onBackEvent: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF5F5F5))
    ) {
        MainHeader(
            title = "Recomposition Test",
            onBackIconClicked = onBackEvent
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item { RecompositionCounterDemoCard() }
            item { ParentChildRecompositionCard() }
            item { UnstableTypesDemoCard() }
            item { StableAnnotationDemoCard() }
            item { RememberOptimizationCard() }
            item { DerivedStateOfCard() }
            item { LambdaStabilityCard() }
        }
    }
}

/**
 * 기본적인 Recomposition 카운터 데모
 *
 * 버튼을 클릭할 때마다:
 * 1. displayCount state가 변경됨
 * 2. 이 Composable이 recomposition됨
 * 3. SideEffect가 실행되어 counter.increment() 호출
 * 4. "Refresh Count" 버튼으로 현재 카운트를 UI에 반영
 */
@Composable
private fun RecompositionCounterDemoCard() {
    // 일반 객체 - SideEffect에서 안전하게 수정 가능
    val counter = remember { RecompositionCounter() }

    // UI 표시용 state - 버튼 클릭 시에만 갱신
    var displayCount by remember { mutableIntStateOf(0) }
    var clickCount by remember { mutableIntStateOf(0) }
    // 함수 본문에서 읽는다 — Card { } 안(별도 스코프)에서만 읽으면 그 람다만 다시 돌고,
    // 아래 SideEffect 가 있는 이 함수 스코프는 다시 돌지 않아 카운터가 오르지 않는다
    val clicks = clickCount

    // 이 SideEffect는 Composable이 recomposition될 때마다 실행됨
    // counter는 일반 객체이므로 increment()가 recomposition을 유발하지 않음
    SideEffect {
        counter.increment()
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFE3F2FD)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "📊 기본 Recomposition 카운터",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1976D2)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "State 변경 → Recomposition → SideEffect 실행",
                fontSize = 12.sp,
                color = Color.Gray
            )

            Spacer(modifier = Modifier.height(16.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                color = Color(0xFF1976D2).copy(alpha = 0.1f)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Click Count: $clicks",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1976D2)
                        )
                        CounterBadge(
                            count = displayCount,
                            color = Color(0xFF1976D2),
                            label = "Recomposition"
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "실제 카운터 값: ${counter.count}",
                        fontSize = 12.sp,
                        color = Color(0xFF666666)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { clickCount++ },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1976D2)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Click +1", color = Color.White, fontSize = 12.sp)
                }

                Button(
                    onClick = { displayCount = counter.count },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Refresh Count", color = Color.White, fontSize = 11.sp)
                }

                Button(
                    onClick = {
                        counter.reset()
                        displayCount = 0
                        clickCount = 0
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF9E9E9E)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Reset", color = Color.White, fontSize = 12.sp)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "💡 Click 버튼 → Recomposition 발생 → Refresh로 확인",
                fontSize = 11.sp,
                color = Color(0xFF1976D2),
                fontWeight = FontWeight.Medium
            )
        }
    }
}

// ==================== 카드 공통 틀 ====================

@Composable
private fun DemoCard(
    title: String,
    description: String,
    accent: Color,
    container: Color,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = container),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = title, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = accent)
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = description, fontSize = 12.sp, color = Color.Gray, lineHeight = 17.sp)
            Spacer(modifier = Modifier.height(16.dp))
            content()
        }
    }
}

@Composable
private fun DemoPanel(accent: Color, content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color = accent.copy(alpha = 0.1f)
    ) {
        Column(modifier = Modifier.padding(12.dp)) { content() }
    }
}

/** 첫 버튼(들)은 카드마다 다르고 Refresh · Reset 은 같다 */
@Composable
private fun DemoButtons(
    accent: Color,
    actions: List<Pair<String, () -> Unit>>,
    onRefresh: () -> Unit,
    onReset: () -> Unit
) {
    Spacer(modifier = Modifier.height(12.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        actions.forEach { (label, action) ->
            Button(
                onClick = action,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = accent),
                contentPadding = PaddingValues(horizontal = 4.dp)
            ) { Text(label, color = Color.White, fontSize = 11.sp) }
        }
        Button(
            onClick = onRefresh,
            modifier = Modifier.weight(1f),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50)),
            contentPadding = PaddingValues(horizontal = 4.dp)
        ) { Text("Refresh", color = Color.White, fontSize = 11.sp) }
        Button(
            onClick = onReset,
            modifier = Modifier.weight(1f),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF757575)),
            contentPadding = PaddingValues(horizontal = 4.dp)
        ) { Text("Reset", color = Color.White, fontSize = 11.sp) }
    }
}

@Composable
private fun DemoTip(text: String) {
    Spacer(modifier = Modifier.height(8.dp))
    Text(text = text, fontSize = 11.sp, color = Color(0xFF616161), lineHeight = 16.sp)
}

@Composable
private fun CounterBadge(count: Int, color: Color, label: String = "Recomposition") {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = color
    ) {
        Text(
            text = "$label: $count",
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            fontSize = 10.sp,
            color = Color.White,
            fontWeight = FontWeight.Bold
        )
    }
}

/**
 * 세는 대상들이 함께 쓰는 줄 — **여기서는 세지 않는다.** 세는 SideEffect 는 대상 컴포저블 본문에 둔다:
 * 이 줄은 글자(label · detail)만 받으므로, 대상이 다시 돌아도 글자가 같으면 이 줄은 건너뛴다
 * (여기서 세면 '불안정 타입이라 다시 돈 자식'을 세지 못한다 — 실측으로 확인).
 */
@Composable
private fun InfoRow(label: String, detail: String, color: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(text = label, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = color)
            Text(text = detail, fontSize = 11.sp, color = Color.Gray)
        }
    }
}

// ==================== 2. 부모-자식 ====================

/**
 * 부모-자식 Recomposition 전파 데모
 *
 * - 부모가 다시 그려져도 자식은 **받은 값이 바뀐 경우에만** 다시 그려진다(그대로면 건너뛴다)
 * - 그래서 자식을 둘 둔다: 부모 상태를 받는 자식 / 아무것도 받지 않는 자식
 */
@Composable
private fun ParentChildRecompositionCard() {
    val parentCounter = remember { RecompositionCounter() }
    val receivingCounter = remember { RecompositionCounter() }
    val idleCounter = remember { RecompositionCounter() }

    var parentDisplay by remember { mutableIntStateOf(0) }
    var receivingDisplay by remember { mutableIntStateOf(0) }
    var idleDisplay by remember { mutableIntStateOf(0) }
    var parentState by remember { mutableIntStateOf(0) }

    // 함수 본문에서 읽는다 → Parent +1 이 이 함수 스코프(부모)를 다시 돌린다
    val parentValue = parentState
    SideEffect { parentCounter.increment() }

    val accent = Color(0xFFC2185B)
    DemoCard(
        title = "👨‍👧 부모-자식 Recomposition 전파",
        description = "부모가 다시 그려질 때, 자식은 받은 값이 바뀐 경우에만 다시 그려집니다. 값이 그대로인 자식은 건너뜁니다.",
        accent = accent,
        container = Color(0xFFFCE4EC)
    ) {
        DemoPanel(accent) {
            Text(text = "Parent (State: $parentValue)", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = accent)
            Spacer(modifier = Modifier.height(6.dp))
            ReceivingChild(value = parentValue, counter = receivingCounter)
            IdleChild(counter = idleCounter)
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CounterBadge(count = parentDisplay, color = accent, label = "Parent")
                CounterBadge(count = receivingDisplay, color = Color(0xFFFF9800), label = "값 받는 자식")
                CounterBadge(count = idleDisplay, color = Color(0xFF607D8B), label = "안 받는 자식")
            }
        }
        DemoButtons(
            accent = accent,
            actions = listOf("Parent +1" to { parentState++ }),
            onRefresh = {
                parentDisplay = parentCounter.count
                receivingDisplay = receivingCounter.count
                idleDisplay = idleCounter.count
            },
            onReset = {
                parentCounter.reset(); receivingCounter.reset(); idleCounter.reset()
                parentDisplay = 0; receivingDisplay = 0; idleDisplay = 0
                parentState = 0
            }
        )
        DemoTip("💡 Parent +1 을 몇 번 누른 뒤 Refresh → Parent 와 '값 받는 자식'만 늘고 '안 받는 자식'은 그대로")
    }
}

@Composable
private fun ReceivingChild(value: Int, counter: RecompositionCounter) {
    SideEffect { counter.increment() }
    InfoRow(label = "값을 받는 자식", detail = "받은 값: $value", color = Color(0xFFFF9800))
}

@Composable
private fun IdleChild(counter: RecompositionCounter) {
    SideEffect { counter.increment() }
    InfoRow(label = "값을 받지 않는 자식", detail = "부모 상태와 무관", color = Color(0xFF607D8B))
}

// ==================== 3 · 4. 타입 안정성 ====================

// 불안정 타입 — var 프로퍼티가 있어 컴파일러가 '확실히 불안정'으로 판정한다(파라미터 비교가 === 로 고정).
// List 필드만으로는 판정이 '불확실'이라 이 빌드에서는 equals 로 비교돼 건너뛰었다(release 실측 — performance/exampleGuide.kt)
data class UnstableUser(
    val name: String,
    val items: List<String>,
    var visits: Int = 0
)

// 안정 타입
@Stable
data class StableUser(
    val name: String,
    val itemCount: Int // primitive는 안정적
)

@Immutable
data class ImmutableConfig(
    val theme: String,
    val language: String
)

/**
 * 불안정한 타입 데모
 *
 * Strong Skipping(Kotlin 2.x 기본)에서 **확실히 불안정한** 타입(var 프로퍼티 등)의 파라미터는 인스턴스가 같은지(===)로
 * 비교된다. 내용이 같아도 부모가 매번 새 인스턴스를 만들어 넘기면 자식은 매번 다시 그려진다.
 * List 필드만 있는 data class 는 이 빌드에서 equals 로 비교돼 이 문제가 나타나지 않았다(실측) — 그래서 var 를 둔다.
 */
@Composable
private fun UnstableTypesDemoCard() {
    val counter = remember { RecompositionCounter() }
    var displayCount by remember { mutableIntStateOf(0) }
    var trigger by remember { mutableIntStateOf(0) }

    // 함수 본문에서 읽는다 → Trigger 가 부모(이 함수)를 다시 돌린다
    val triggered = trigger

    // remember 없이 — 부모가 돌 때마다 내용이 같은 새 인스턴스
    val unstableUser = UnstableUser(name = "John", items = listOf("A", "B", "C"))

    val accent = Color(0xFFC62828)
    DemoCard(
        title = "⚠️ 불안정한 타입 문제",
        description = "var 프로퍼티가 있는 클래스는 확실히 불안정한 타입입니다. 내용이 아니라 인스턴스가 같은지로 비교돼, 매번 새로 만들면 자식이 매번 다시 그려집니다. (List 필드만 있는 data class 는 이 빌드에서 equals 로 비교돼 건너뛰었습니다 — 실측)",
        accent = accent,
        container = Color(0xFFFFEBEE)
    ) {
        CodeBlock(
            code = """
data class UnstableUser(
    val name: String,
    val items: List<String>,
    var visits: Int = 0 // ❌ var → 불안정 확정
)

// 부모가 다시 그려질 때마다 새 인스턴스(내용은 같다)
val user = UnstableUser("John", listOf("A", "B", "C"))
UnstableUserDisplay(user)   // === 비교 → 매번 다름
            """.trimIndent(),
            backgroundColor = accent.copy(alpha = 0.1f)
        )
        Spacer(modifier = Modifier.height(12.dp))
        DemoPanel(accent) {
            UnstableUserDisplay(user = unstableUser, counter = counter)
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                CounterBadge(count = displayCount, color = accent, label = "UnstableUserDisplay")
                Text(text = "Trigger: $triggered", fontSize = 11.sp, color = Color.Gray)
            }
        }
        DemoButtons(
            accent = accent,
            actions = listOf("Trigger" to { trigger++ }),
            onRefresh = { displayCount = counter.count },
            onReset = { counter.reset(); displayCount = 0; trigger = 0 }
        )
        DemoTip("💡 Trigger 를 누른 횟수만큼 늘어난다 — 내용이 같은데도 건너뛰지 못한다")
    }
}

@Composable
private fun UnstableUserDisplay(user: UnstableUser, counter: RecompositionCounter) {
    SideEffect { counter.increment() }
    InfoRow(
        label = "UnstableUserDisplay",
        detail = "User: ${user.name}, Items: ${user.items.size}",
        color = Color(0xFFC62828)
    )
}

/**
 * @Stable / @Immutable 어노테이션 데모
 *
 * 안정 타입 파라미터는 **equals** 로 비교된다. 위 카드와 똑같이 매번 새 인스턴스를 만들어 넘기지만
 * 내용이 같아 자식을 건너뛴다.
 */
@Composable
private fun StableAnnotationDemoCard() {
    val stableCounter = remember { RecompositionCounter() }
    val immutableCounter = remember { RecompositionCounter() }

    var stableDisplayCount by remember { mutableIntStateOf(0) }
    var immutableDisplayCount by remember { mutableIntStateOf(0) }
    var trigger by remember { mutableIntStateOf(0) }

    val triggered = trigger

    // 위 카드와 같은 조건 — remember 없이 매번 새 인스턴스(내용은 같다)
    val stableUser = StableUser(name = "Jane", itemCount = 5)
    val immutableConfig = ImmutableConfig(theme = "Dark", language = "KO")

    val accent = Color(0xFF2E7D32)
    DemoCard(
        title = "✅ @Stable / @Immutable",
        description = "안정 타입은 equals 로 비교됩니다. 위 카드처럼 매번 새 인스턴스를 넘겨도 내용이 같으면 자식을 건너뜁니다.",
        accent = accent,
        container = Color(0xFFE8F5E9)
    ) {
        CodeBlock(
            code = """
@Stable
data class StableUser(
    val name: String,
    val itemCount: Int // primitive ✅
)

@Immutable
data class ImmutableConfig(
    val theme: String,
    val language: String
)

// 매번 새 인스턴스지만 equals 가 같다 → 건너뜀
StableUserDisplay(StableUser("Jane", 5))
            """.trimIndent(),
            backgroundColor = accent.copy(alpha = 0.1f)
        )
        Spacer(modifier = Modifier.height(12.dp))
        DemoPanel(accent) {
            StableUserDisplay(user = stableUser, counter = stableCounter)
            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
            ImmutableConfigDisplay(config = immutableConfig, counter = immutableCounter)
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                CounterBadge(count = stableDisplayCount, color = accent, label = "Stable")
                CounterBadge(count = immutableDisplayCount, color = Color(0xFF1976D2), label = "Immutable")
                Text(text = "Trigger: $triggered", fontSize = 11.sp, color = Color.Gray)
            }
        }
        DemoButtons(
            accent = accent,
            actions = listOf("Trigger" to { trigger++ }),
            onRefresh = {
                stableDisplayCount = stableCounter.count
                immutableDisplayCount = immutableCounter.count
            },
            onReset = {
                stableCounter.reset(); immutableCounter.reset()
                stableDisplayCount = 0; immutableDisplayCount = 0
                trigger = 0
            }
        )
        DemoTip("💡 Trigger 를 여러 번 눌러도 처음 그린 1회에서 늘지 않는다 — 위 카드와 다른 점은 타입의 안정성뿐")
    }
}

@Composable
private fun StableUserDisplay(user: StableUser, counter: RecompositionCounter) {
    SideEffect { counter.increment() }
    InfoRow(
        label = "@Stable User",
        detail = "${user.name}, Items: ${user.itemCount}",
        color = Color(0xFF2E7D32)
    )
}

@Composable
private fun ImmutableConfigDisplay(config: ImmutableConfig, counter: RecompositionCounter) {
    SideEffect { counter.increment() }
    InfoRow(
        label = "@Immutable Config",
        detail = "Theme: ${config.theme}, Lang: ${config.language}",
        color = Color(0xFF1976D2)
    )
}

// ==================== 5. remember ====================

/**
 * remember 최적화 데모
 *
 * remember 가 아끼는 것은 리컴포지션이 아니라 **계산**이다. 두 칸은 같은 함수 안에서 같은 횟수로 다시 그려지고,
 * 다른 것은 정렬이 실제로 실행된 횟수다.
 */
@Composable
private fun RememberOptimizationCard() {
    // 정렬이 실제로 실행된 횟수 — 리컴포지션 횟수가 아니다
    val withoutRememberRuns = remember { RecompositionCounter() }
    val withRememberRuns = remember { RecompositionCounter() }

    var withoutRememberDisplay by remember { mutableIntStateOf(0) }
    var withRememberDisplay by remember { mutableIntStateOf(0) }
    var trigger by remember { mutableIntStateOf(0) }

    val triggered = trigger
    val items = listOf("Apple", "Banana", "Cherry", "Date", "Elderberry")

    // remember 없이 — 이 함수가 돌 때마다 다시 정렬
    val sortedWithout = items.sortedDescending().also { withoutRememberRuns.increment() }

    // remember — 키(items)가 equals 로 같으면 저장해 둔 결과를 돌려준다(새 리스트 인스턴스여도 내용이 같다)
    val sortedWith = remember(items) {
        withRememberRuns.increment()
        items.sortedDescending()
    }

    val accent = Color(0xFF00796B)
    DemoCard(
        title = "💾 remember로 최적화",
        description = "remember 는 리컴포지션을 줄이는 것이 아니라, 다시 그려질 때 계산을 다시 하지 않게 합니다. 두 칸은 똑같이 다시 그려지고 정렬 실행 횟수만 다릅니다.",
        accent = accent,
        container = Color(0xFFE0F2F1)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(8.dp),
                color = Color(0xFFC62828).copy(alpha = 0.1f)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(text = "❌ Without remember", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFFC62828))
                    Text(text = "items.sortedDescending()", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = Color.Gray)
                    Text(text = "첫 항목: ${sortedWithout.first()}", fontSize = 10.sp, color = Color.Gray)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = "정렬 실행: ${withoutRememberDisplay}회", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }
            }
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(8.dp),
                color = Color(0xFF2E7D32).copy(alpha = 0.1f)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(text = "✅ With remember", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2E7D32))
                    Text(text = "remember(items) { … }", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = Color.Gray)
                    Text(text = "첫 항목: ${sortedWith.first()}", fontSize = 10.sp, color = Color.Gray)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = "정렬 실행: ${withRememberDisplay}회", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
        DemoButtons(
            accent = accent,
            actions = listOf("Trigger ($triggered)" to { trigger++ }),
            onRefresh = {
                withoutRememberDisplay = withoutRememberRuns.count
                withRememberDisplay = withRememberRuns.count
            },
            onReset = {
                withoutRememberRuns.reset(); withRememberRuns.reset()
                withoutRememberDisplay = 0; withRememberDisplay = 0
                trigger = 0
            }
        )
        DemoTip("💡 Trigger 를 누른 만큼 왼쪽만 늘어난다. Reset 뒤에는 오른쪽이 0 으로 남는다 — 저장된 결과를 그대로 쓰기 때문")
    }
}

// ==================== 6. derivedStateOf ====================

/**
 * derivedStateOf 데모
 *
 * - 읽은 상태(items · query)가 바뀔 때만 다시 계산한다. 관계없는 상태로 컴포저블이 다시 그려져도 계산은 그대로다
 * - `remember { derivedStateOf { … } }` 로 만들고 **상태를 블록 안에서 읽는다**.
 *   `remember(query, items) { derivedStateOf { … } }` 처럼 키로 다시 만들면 매번 새 객체라 derivedStateOf 를 쓸 이유가 없다
 */
@Composable
private fun DerivedStateOfCard() {
    var items by remember { mutableStateOf(listOf("A", "B", "C")) }
    var query by remember { mutableStateOf("") }
    var unrelated by remember { mutableIntStateOf(0) }

    val derivedRuns = remember { RecompositionCounter() }
    val composableCounter = remember { RecompositionCounter() }

    var derivedDisplay by remember { mutableIntStateOf(0) }
    var composableDisplay by remember { mutableIntStateOf(0) }

    // items · query 를 블록 안에서 읽는다 — 둘 중 하나가 바뀔 때만 다시 계산
    val filteredDerived by remember {
        derivedStateOf {
            derivedRuns.increment()
            items.filter { it.contains(query, ignoreCase = true) }
        }
    }

    // 함수 본문에서 읽는다 → 이 컴포저블이 다시 그려진다(파생 계산과는 무관한 상태)
    val unrelatedValue = unrelated
    SideEffect { composableCounter.increment() }

    val accent = Color(0xFF7B1FA2)
    DemoCard(
        title = "🎯 derivedStateOf",
        description = "읽은 상태가 바뀔 때만 다시 계산합니다. 관계없는 상태로 컴포저블이 다시 그려져도 계산은 다시 하지 않습니다.",
        accent = accent,
        container = Color(0xFFF3E5F5)
    ) {
        CodeBlock(
            code = """
// 상태는 블록 안에서 읽는다 — 키로 다시 만들지 않는다
val filtered by remember {
    derivedStateOf {
        items.filter { it.contains(query) }
    }
}
            """.trimIndent(),
            backgroundColor = accent.copy(alpha = 0.1f)
        )
        Spacer(modifier = Modifier.height(12.dp))
        DemoPanel(accent) {
            Text(text = "Items: ${items.joinToString()}", fontSize = 12.sp)
            Text(text = "Query: \"$query\"", fontSize = 12.sp)
            Text(text = "Filtered: ${filteredDerived.joinToString()}", fontSize = 12.sp, fontWeight = FontWeight.Medium)
            Text(text = "관계없는 상태: $unrelatedValue", fontSize = 12.sp, color = Color.Gray)
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CounterBadge(count = derivedDisplay, color = accent, label = "파생 계산")
                CounterBadge(count = composableDisplay, color = Color(0xFF607D8B), label = "Composable")
            }
        }
        DemoButtons(
            accent = accent,
            actions = listOf(
                "Query" to { query = if (query.isEmpty()) "A" else "" },
                "Add" to { items = items + ('A' + items.size).toString() },
                "Other" to { unrelated++ }
            ),
            onRefresh = {
                derivedDisplay = derivedRuns.count
                composableDisplay = composableCounter.count
            },
            onReset = {
                items = listOf("A", "B", "C")
                query = ""
                unrelated = 0
                derivedRuns.reset(); composableCounter.reset()
                derivedDisplay = 0; composableDisplay = 0
            }
        )
        DemoTip("💡 Other 를 여러 번 누르고 Refresh → Composable 만 늘고 파생 계산은 그대로. Query · Add 는 파생 계산을 늘린다")
    }
}

// ==================== 7. 람다 ====================

/**
 * 람다 안정화 데모
 *
 * Strong Skipping 에서 컴포저블 안의 람다는 **캡처한 값 기준으로 자동 기억**된다(직접 remember 로 감쌀 필요가 없다).
 * 그래서 차이를 만드는 것은 '무엇을 캡처했나'다 — 바뀌는 값을 캡처하면 그때마다 새 람다, 상태 객체를 캡처하면 같은 람다.
 */
@Composable
private fun LambdaStabilityCard() {
    val valueCaptureCounter = remember { RecompositionCounter() }
    val holderCaptureCounter = remember { RecompositionCounter() }

    var valueCaptureDisplay by remember { mutableIntStateOf(0) }
    var holderCaptureDisplay by remember { mutableIntStateOf(0) }
    var trigger by remember { mutableIntStateOf(0) }
    val sink = remember { mutableIntStateOf(0) }

    val triggered = trigger

    val accent = Color(0xFF5D4037)
    DemoCard(
        title = "🔗 람다 안정화",
        description = "람다는 캡처한 값을 기준으로 자동 기억됩니다. 바뀌는 값을 캡처한 람다는 그때마다 새 인스턴스라 받는 쪽이 다시 그려지고, 상태 객체를 캡처한 람다는 그대로입니다.",
        accent = accent,
        container = Color(0xFFEFEBE9)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(8.dp),
                color = Color(0xFFC62828).copy(alpha = 0.1f)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(text = "❌ 값을 캡처", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFFC62828))
                    // triggered(Int 값)를 캡처 — Trigger 마다 캡처 값이 달라 새 람다
                    LambdaReceiver(
                        snippet = "{ sink.value = triggered }",
                        onClick = { sink.intValue = triggered },
                        counter = valueCaptureCounter
                    )
                    Text(text = "Recompose: $valueCaptureDisplay", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }
            }
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(8.dp),
                color = Color(0xFF2E7D32).copy(alpha = 0.1f)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(text = "✅ 상태 객체를 캡처", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2E7D32))
                    // sink(상태 객체)만 캡처 — 객체는 그대로라 같은 람다
                    LambdaReceiver(
                        snippet = "{ sink.value++ }",
                        onClick = { sink.intValue++ },
                        counter = holderCaptureCounter
                    )
                    Text(text = "Recompose: $holderCaptureDisplay", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
        DemoButtons(
            accent = accent,
            actions = listOf("Trigger ($triggered)" to { trigger++ }),
            onRefresh = {
                valueCaptureDisplay = valueCaptureCounter.count
                holderCaptureDisplay = holderCaptureCounter.count
            },
            onReset = {
                valueCaptureCounter.reset(); holderCaptureCounter.reset()
                valueCaptureDisplay = 0; holderCaptureDisplay = 0
                trigger = 0
            }
        )
        DemoTip("💡 Trigger 후 Refresh → 왼쪽만 늘어난다. 값을 읽어야 한다면 값 대신 상태 객체를 캡처하거나 rememberUpdatedState 를 쓴다")
    }
}

@Composable
private fun LambdaReceiver(snippet: String, onClick: () -> Unit, counter: RecompositionCounter) {
    SideEffect { counter.increment() }
    // onClick 을 실제로 쓴다 — 본문에서 쓰지 않는 파라미터는 컴파일러가 비교에서 빼, 람다가 바뀌어도 건너뛴다(실측)
    Text(
        text = "onClick = $snippet",
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        fontSize = 10.sp,
        fontFamily = FontFamily.Monospace,
        color = Color.Gray
    )
}

@Composable
private fun CodeBlock(
    code: String,
    backgroundColor: Color
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color = backgroundColor
    ) {
        Text(
            text = code,
            modifier = Modifier.padding(12.dp),
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace,
            color = if (backgroundColor == Color(0xFF263238)) Color(0xFFB0BEC5) else Color(
                0xFF333333
            ),
            lineHeight = 14.sp
        )
    }
}
