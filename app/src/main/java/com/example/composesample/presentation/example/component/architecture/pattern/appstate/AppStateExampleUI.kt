package com.example.composesample.presentation.example.component.architecture.pattern.appstate

import androidx.appstate.statestore.StateStore
import androidx.appstate.transform.listener
import androidx.appstate.transform.transform
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

/*
 * AppState(#163) — androidx.appstate 1.0.0-alpha05(DEP-CURRENCY-60 에서 alpha02 → alpha05). Compose runtime 을 UI 밖 상태 계층으로 쓰는 StateStore · transform 과
 * DataStore 동기화를 시나리오 함수(AppStateLab.kt)로 재고, 위쪽 라이브 카드에서는 화면 둘이 한 StateStore 를 나눠 쓰는 모양을 보인다.
 */

private val Accent = Color(0xFF00695C)
private val Body = Color(0xFF37474F)
private val Muted = Color(0xFF607D8B)
private val Warn = Color(0xFFC62828)

@Composable
fun AppStateExampleUI(onBackEvent: () -> Unit) {
    // 앱 계층 상태 — 실제 앱이면 Application · DI 싱글턴이 쥔다(StateStore 는 자동 싱글턴이 아니다)
    val store = remember { StateStore() }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF3F5F4)),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { Header(onBackEvent) }
        item { VersionCard() }
        item { LiveStoreCard(store) }
        item { KeyIdentityCard() }
        item { ResetCard() }
        item { TierBranchCard() }
        item { PersistenceCard() }
        item { TestingCard() }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun Header(onBackEvent: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBackEvent) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Accent)
        }
        Column {
            Text("AppState — StateStore · Transform", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Body)
            Text("androidx.appstate 1.0.0-alpha05 · UI 밖에서 도는 Compose runtime", fontSize = 12.sp, color = Muted)
        }
    }
}

/** 잰 기기 — 카드의 '잰 것' 문구 */
private const val MEASURED_ON = "Pixel 8 API 36 에뮬 debug · JVM 단위 테스트 같은 결과"

/** ② 카드 '잰 것' */
private val RESET_FACTS = arrayOf(
    "alpha04 에서 autoClearKey 가 빠졌다 — 문서는 listener 안 LaunchedEffect(userId) 에서 기본값을 다시 쓰라고 한다. 같은 모양이라도 조건에 따라 결과가 갈렸다.",
    "EveryChange: LaunchedEffect 는 listener 가 처음 컴포즈될 때도 한 번 돈다 → 다시 켠 앱의 복원된 장바구니를 바로 비웠고([]), 손님이 담은 [귤] 도 carol 로그인에서 사라졌다.",
    "LogoutOnly(문서 예 userId == null): alice → bob 처럼 null 을 거치지 않는 전환에선 안 비워져 alice 의 [복원된 상품, 사과] 가 bob 에게 갔다. 손님 장바구니는 로그인 뒤에도 남는다.",
    "UserLeft(이전 사용자를 remember 해 '로그인했던 사람이 떠날 때만'): 복원은 그대로 · bob 은 빈 장바구니 · 손님 [귤] 은 carol 로 넘어감. 위 라이브 카드가 이 함수를 쓴다.",
    "비워도 CartKey 는 keys 에 남는다(StateStore 는 항목을 빼지 않는다 — 읽던 State 가 끊기지 않게). Recomposer 는 키 수와 상관없이 listener 하나에 하나(alpha02 의 자동 정리는 정리 안 된 키마다 하나가 남았다), scope 를 닫으면 0."
)

/** ④ 카드 '잰 것' */
private val PERSIST_FACTS = arrayOf(
    "로그아웃(프로필 null)은 여전히 파일에 안 쓰인다 — value != null 일 때만 쓴다(alpha02 와 같음). 2회차에 '민지' 가 되살아났다.",
    "기본값으로 되돌린 장바구니(빈 목록)는 6ms 뒤 파일에 쓰였고 2회차에도 [] — 쓰기 조건이 '마지막으로 읽거나 쓴 값과 다름' 이라서다. 저장된 적 없는 키의 기본값은 쓰지 않는다(lastSynced 가 기본값에서 시작 — 소스).",
    "복원은 키가 저장소에 들어온 뒤(누가 store[key] 로 읽은 뒤) 키마다 한 번 — 처음엔 기본값 'system', 5ms 뒤 'dark'. 아무도 읽지 않은 키는 복원되지 않는다.",
    "3회차: 켜자마자 쓴 'light' 를 복원이 'dark' 로 덮었다 — 키의 복원(LaunchedEffect(Unit))이 파일 값을 조건 없이 set 하고, 복원 전엔 쓰기를 막는다. alpha02 에선 JVM 에서 한 번 'light' 가 남아(순서 경쟁) 단언이 흔들렸다.",
    "저장 이름은 PersistToDataStore.name — 키 class 이름 · 패키지 · R8 과 상관없어졌다(alpha02 는 qualifiedName). 파일은 {name: 값 JSON 문자열} 맵 하나라 값이 한 번 더 이스케이프된다.",
    "값 타입은 키가 준 KSerializer 로 다룬다 — kotlin-reflect 가 release 해석 그래프에서 빠졌다(372 → 371좌표). alpha02 는 allSupertypes 로 찾아 새 프로세스 첫 호출 91.6ms 가 들었다."
)

@Composable
private fun VersionCard() {
    LabCard(title = "alpha02 → alpha05 에서 바뀐 것") {
        Note(
            "alpha03(11-18): PersistToDataStore<T> 가 저장 이름(name)과 KSerializer 를 키에서 직접 받는다 — alpha02 의 qualifiedName + kotlin-reflect 가 빠졌다. " +
                "transform 람다 안 rememberSaveable 용 SavedStateContainer, 직접 돌리는 RunnableTransformScope.run 이 생겼다."
        )
        Note(
            "alpha04(12-02): StateStoreKey 의 autoClearKey · shouldClearState 와 setState 의 자동 정리가 지워졌다. " +
                "다른 키에 따라 비우는 일은 listener 로 트리거 키를 지켜보다 기본값을 다시 쓰는 것으로 직접 한다(② 카드)."
        )
        Note(
            "alpha05(12-16): getState · setState · updateState 가 Map 모양의 get(store[key]) · set(store[key] = v) · put(이전 값 반환) · getOrPut · update · contains(in) 로 바뀌었다. " +
                "StateStore 는 항목을 빼지 않는다(읽던 State 가 끊기지 않게) — 지우는 대신 기본값을 쓴다. 초기값 없는 launchTransform 오버로드 · RunnableTransformScope(dispatcher) 생성자가 생겼다."
        )
        Note(
            "왜 지금: alpha03 이 끌어올리던 Compose 1.14 알파를 앱 전체가 이미 쓴다(1.14.0-alpha03, DEP-CURRENCY-61). alpha05 의 transform 이 요구하는 runtime-saveable 1.14.0-alpha03 과 같아 해석이 더 오르지 않는다."
        )
    }
}

// ==================== 라이브 — 화면 둘이 한 StateStore 를 나눠 쓴다 ====================

@Composable
private fun LiveStoreCard(store: StateStore) {
    // transform(컴포저블 오버로드) — 이 화면의 코루틴 scope 에 묶인 헤드리스 컴포지션이 등급을 읽어 정책을 만든다
    val policy by transform(initialValue = "준비 전") {
        when (val tier = store[TierKey].value) {
            Tier.Free -> "광고 + 저화질 (${tier.name})"
            Tier.Premium -> "광고 없음 · 고화질 (${tier.name})"
        }
    }
    // 사용자가 바뀌면 장바구니 비우기 — alpha04 에서 autoClearKey 가 빠져 listener 를 직접 띄운다(② 의 UserLeft 와 같은 함수)
    LaunchedEffect(store) {
        listener { CartResetOnUserChange(store, ResetPolicy.UserLeft) }
    }
    LabCard(title = "라이브 — 두 화면이 한 StateStore 를 읽는다") {
        Note("위 줄은 '설정 화면', 아래 줄은 '플레이어 화면' 이라고 생각한다. 둘은 서로를 모르고 같은 store 와 키만 안다.")
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(onClick = { store[TierKey] = Tier.Free }) { Text("Free", fontSize = 12.sp) }
            OutlinedButton(onClick = { store[TierKey] = Tier.Premium }) { Text("Premium", fontSize = 12.sp) }
            OutlinedButton(onClick = { store.update(VisitCountKey) { it + 1 } }) { Text("방문 +1", fontSize = 12.sp) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(onClick = { store[UserIdKey] = "alice" }) { Text("alice", fontSize = 12.sp) }
            OutlinedButton(onClick = { store[UserIdKey] = "bob" }) { Text("bob", fontSize = 12.sp) }
            OutlinedButton(onClick = { store.update(CartKey) { it + "상품${it.size + 1}" } }) { Text("장바구니 +1", fontSize = 12.sp) }
        }
        Mono(
            "플레이어: ${policy}\n" +
                "방문 ${store[VisitCountKey].value} · 사용자 ${store[UserIdKey].value ?: "손님"}\n" +
                "장바구니 ${store[CartKey].value}\n" +
                "store.keys ${store.keys.map { it::class.simpleName }}"
        )
        Note(
            "장바구니는 이 화면이 띄운 listener 가 비운다 — 로그인했던 사람이 바뀌면 빈 목록으로(손님 → 로그인은 그대로). " +
                "비워도 CartKey 는 store.keys 에 남는다(StateStore 는 항목을 빼지 않는다)."
        )
    }
}

// ==================== ① 키 동일성 ====================

@Composable
private fun KeyIdentityCard() {
    var result by remember { mutableStateOf<KeyIdentityResult?>(null) }
    LabCard(title = "① 키는 object 로 — StateStoreKey 는 data class 가 아니다") {
        Code(
            "// 한 개\n" +
                "object VisitCountKey : StateStoreKey<Int>(0)\n" +
                "// 인스턴스마다 다른 키\n" +
                "class VisitCountClassKey : StateStoreKey<Int>(0)\n\n" +
                "store[VisitCountKey] = 3\n" +
                "store[VisitCountClassKey()] = 3\n" +
                "VisitCountClassKey() in store   // ?\n" +
                "store[VisitCountClassKey()].value // ?"
        )
        RunButton("실행", tag = "runKeyIdentity") { result = runKeyIdentity() }
        result?.let {
            Mono("object 키 다시 읽기 ${it.objectRead} · 새 인스턴스 in ${it.freshInStore} · 새 인스턴스로 읽기 ${it.classRead} · store.keys ${it.keyCount}개")
        }
        Facts(
            "object 키 3 · class 키 새 인스턴스 0 · keys 3 — StateStore 는 키를 SnapshotStateMap 의 키로 쓰고, StateStoreKey 는 equals 를 고치지 않은 open class 다. " +
                "같은 칸을 원하면 object(또는 data object)로, class 키라면 그 인스턴스 하나를 들고 다녀야 한다."
        )
    }
}

// ==================== ② 사용자가 바뀌면 비우기 ====================

@Composable
private fun ResetCard() {
    val scope = rememberCoroutineScope()
    var results by remember { mutableStateOf<List<ResetResult>>(emptyList()) }
    var running by remember { mutableStateOf(false) }
    LabCard(title = "② 사용자가 바뀌면 장바구니 비우기 — autoClearKey 대신 listener") {
        Code(
            "scope.launch {\n" +
                "  listener {\n" +
                "    val userId by store[UserIdKey]\n" +
                "    LaunchedEffect(userId) {\n" +
                "      if (/* 조건 */) store[CartKey] = CartKey.defaultValue\n" +
                "    } } }\n" +
                "// 조건: 매번 · userId == null(문서 예) · 이전 사용자 != null && != userId"
        )
        RunButton(if (running) "실행 중…" else "세 조건 실행", tag = "runReset", enabled = !running) {
            running = true
            scope.launch {
                results = ResetPolicy.entries.map { runReset(it) }
                running = false
            }
        }
        results.forEach { r ->
            Mono(
                "${r.policy.name}: ${r.policy.label}\n" +
                    r.steps.joinToString("\n") { "  ${it.action} → ${it.cart}" } +
                    "\n  keys 에 남음 ${r.cartStillInKeys} · Recomposer +${r.recomposersWhileListening} → 닫은 뒤 +${r.recomposersAfter}",
                color = if (r.policy == ResetPolicy.UserLeft) Body else Warn
            )
        }
        Facts(*RESET_FACTS)
    }
}

// ==================== ③ transform 분기 ====================

@Composable
private fun TierBranchCard() {
    val scope = rememberCoroutineScope()
    var result by remember { mutableStateOf<TierBranchResult?>(null) }
    var running by remember { mutableStateOf(false) }
    LabCard(title = "③ transform — 떠난 분기는 수집도 멈춘다 (Flow 판과 나란히)") {
        Code(
            "// 헤드리스 컴포지션\n" +
                "transform(\"준비 전\", scope) {\n" +
                "  when (store[TierKey].value) {\n" +
                "    Free -> \"광고 + 저화질\"\n" +
                "    Premium -> {\n" +
                "      // 이 분기에 있을 때만 수집\n" +
                "      val q by quality.collectAsState()\n" +
                "      \"광고 없음 · \$q\" } } }\n\n" +
                "snapshotFlow { store[TierKey].value }\n" +
                "  .flatMapLatest { if (it == Premium) quality.map { … } else flowOf(…) }\n" +
                "  .stateIn(scope, Eagerly, \"준비 전\")"
        )
        RunButton(if (running) "실행 중…" else "실행", tag = "runTierBranch", enabled = !running) {
            running = true
            scope.launch {
                result = runTierBranch()
                running = false
            }
        }
        result?.let { r ->
            r.steps.forEach { s ->
                Mono(
                    "${s.action}\n  transform '${s.transformValue}' 수집 ${s.transformCollectors} · 다시 돎 ${s.transformRuns} · ${s.transformMillis ?: "-"}ms\n" +
                        "  Flow      '${s.flowValue}' 수집 ${s.flowCollectors} · ${s.flowMillis ?: "-"}ms"
                )
            }
            Note("transform 블록이 돈 스레드: ${r.transformThread}")
        }
        Facts(
            "값과 수집자 수는 두 판이 같다(0 → 1 → 1 → 0 → 0). Free 로 가면 Premium 분기가 컴포지션을 떠나며 collectAsState 의 수집이 취소된다 — Flow 판의 flatMapLatest 와 같은 효과를 when 분기로 쓴다.",
            "Free 인 채 화질이 바뀌어도 transform 블록은 다시 돌지 않는다(읽지 않는 값). 블록은 기본 dispatcher 인 Dispatchers.Default 워커에서 돈다.",
            "도착 시간은 세 번 재서 둘 다 0~41ms 로 흔들렸다(5ms 간격 확인) — 어느 쪽이 빠르다고 말할 수 없다."
        )
    }
}

// ==================== ④ DataStore 동기화 ====================

@Composable
private fun PersistenceCard() {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var result by remember { mutableStateOf<PersistResult?>(null) }
    var running by remember { mutableStateOf(false) }
    LabCard(title = "④ syncToDataStore — 같은 파일로 앱을 세 번 켠다") {
        Code(
            "object ThemeKey : StateStoreKey<String>(\"system\"),\n" +
                "    PersistToDataStore<String> {\n" +
                "  override val name = \"theme\"\n" +
                "  override val serializer = String.serializer() }\n" +
                "// ProfileKey: Profile.serializer().nullable\n" +
                "// SavedCartKey: ListSerializer(String.serializer())\n\n" +
                "scope.launch { store.syncToDataStore(file.absolutePath, scope) }"
        )
        RunButton(if (running) "실행 중… (약 5초)" else "실행", tag = "runPersistence", enabled = !running) {
            running = true
            scope.launch {
                result = runPersistence(context.filesDir)
                running = false
            }
        }
        result?.let { r ->
            r.steps.forEach { Mono("${it.label}\n  ${it.detail}") }
            Note("파일 안 이름(PersistToDataStore.name): ${r.keyNames.joinToString()} — 값은 각자 JSON 문자열로 한 번 더 감싸 들어간다")
            Mono(r.fileAfterFirstRun)
        }
        Facts(*PERSIST_FACTS)
    }
}

// ==================== ⑤ 테스트 ====================

@Composable
private fun TestingCard() {
    LabCard(title = "⑤ transform-testing — 프레임을 손으로 민다") {
        Code(
            "@Test fun policy() = transformTest {\n" +
                "  val scope = TransformScope()\n" +
                "  val policy = scope.launchTransform(\"\") { … }\n" +
                "  backgroundScope.launch(testDispatcher) { scope.run() }\n" +
                "  advance()  // 대기 중인 재구성 한 번\n" +
                "  store[TierKey] = Premium\n" +
                "  advance()\n" +
                "  assertEquals(\"광고 없음 · HD\", policy.value) }"
        )
        Note("AppStateLabTest 가 이 모양 그대로 돈다(JVM 단위 테스트 — 기기 불필요).")
        Facts(
            "JVM 단위 테스트에서는 android.os.Trace 를 목으로 막아야 한다 — 안 막으면 transform · listener · transformTest 의 컴포지션이 'Method beginSection in android.os.Trace not mocked' 로 죽는다. " +
                "예외는 라이브러리 scope 안에서 stderr 로만 나가 테스트에는 '값이 그대로' 로만 보였다.",
            "같은 JVM 에서 transformTest 가 먼저 돌면 그 뒤 transform · listener 가 전역 쓰기를 못 본다 — GlobalSnapshotManager 가 프로세스에 한 번, 처음 run() 한 " +
                "dispatcher(여기선 테스트 dispatcher)로 시작해서다. 테스트 이름을 바꾸자 JUnit 순서가 바뀌어 세 테스트가 '값이 그대로' 로 실패했다. Default 로 먼저 시작해 두면 이번엔 같은 JVM 에서 스냅샷 알림을 손으로 미는 다른 테스트와 겹쳐 흔들렸다 → AppStateLabTest 는 자기 스레드로 시작하고 클래스가 끝나면 닫는다."
        )
    }
}

// ==================== 공용 ====================

@Composable
private fun LabCard(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Accent)
            content()
        }
    }
}

@Composable
private fun Facts(vararg facts: String) {
    Text("잰 것 ($MEASURED_ON)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Body)
    facts.forEach { Note("• $it") }
}

@Composable
private fun RunButton(label: String, tag: String, enabled: Boolean = true, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, enabled = enabled, modifier = Modifier.testTag(tag)) {
        Text(label, fontSize = 12.sp)
    }
}

@Composable
private fun Code(code: String) {
    Text(
        code,
        fontSize = 10.sp,
        fontFamily = FontFamily.Monospace,
        color = Color(0xFF263238),
        lineHeight = 14.sp,
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFFECEFF1), RoundedCornerShape(8.dp))
            .padding(8.dp)
    )
}

@Composable
private fun Mono(text: String, color: Color = Body) {
    Text(text, fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = color, lineHeight = 15.sp)
}

@Composable
private fun Note(text: String) {
    Row {
        Spacer(Modifier.width(2.dp))
        Text(text, fontSize = 11.sp, color = Muted, lineHeight = 16.sp)
    }
}
