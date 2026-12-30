package com.example.composesample.presentation.example.component.architecture.lifecycle.savedstate

import android.os.Process
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.compose.LocalSavedStateRegistryOwner
import com.example.composesample.presentation.MainHeader
import com.example.composesample.util.boldMarkup
import org.koin.androidx.compose.koinViewModel

/**
 * SavedState 저장 층 예제(#208) — SavedStateRegistry · SavedStateHandle · Compose SaveableStateRegistry 가
 * savedstate 1.6.0 의 SavedStateContainer 한 층을 함께 쓰게 된 것을, 그 층에서 생기는 함정 위주로 잰다.
 * - 1번: encodeToSavedState 의 기본값 생략(encodeDefaults = false) · enum 순번 저장 → 다음 버전 클래스로 복원하면 값이 바뀐다
 * - 2번: SavedStateHandle.saved { } 를 세 owner 에 — 프로세스 종료(am kill) 뒤 무엇이 돌아오나
 * - 3번: 실제 레지스트리를 asContainer() 로 열어 본 키 목록
 * - 4번: SavedStateContainer 규칙 6가지(측정 함수는 SavedStateLayerLab.kt — 계측 테스트 SavedStateLayerLabTest 와 공유)
 * - rememberSerializable(Compose 쪽 API)은 기존 RememberPatterns 예제 2번 섹션이 다루므로 여기서는 저장 층만 본다
 * - 참고 자료(URL/핵심 개념)는 같은 폴더의 exampleGuide.kt
 */
@Composable
fun SavedStateLayerExampleUI(onBackEvent: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        MainHeader(
            title = "SavedState 저장 층",
            onBackIconClicked = onBackEvent
        )
        // LazyColumn 은 화면 밖으로 멀리 나간 카드의 remember 결과를 버린다 → 카드 수가 적어 Column 으로 모두 붙잡아 둔다
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            OverviewCard()
            EncodeDefaultsCard()
            OwnersCard()
            RegistryKeysCard()
            ContainerRulesCard()
            ChecklistCard()
        }
    }
}

// ==================== 0. 개요 ====================

@Composable
private fun OverviewCard() {
    SectionCard(title = "세 저장 API 가 한 층을 쓴다") {
        BodyText(
            "savedstate 1.6.0 은 **SavedStateContainer** 를 들여와 SavedStateRegistry(액티비티 · 프래그먼트) · " +
                "SavedStateHandle(ViewModel) · SaveableStateRegistry(Compose) 가 같은 저장 층을 쓰게 했다. " +
                "이 화면은 그 층에서 값이 **어떻게 실리고 언제 사라지는지**를 잰다."
        )
        Spacer(modifier = Modifier.height(8.dp))
        TableRow("카드", "보는 것", isHeader = true)
        TableRow("1. 직렬화", "encodeToSavedState 가 Bundle 에 넣는 키 — 기본값 생략 · enum 순번, 다음 버전으로 복원")
        TableRow("2. saved { }", "같은 ViewModel 을 세 owner 에 — 프로세스 종료 뒤 복원")
        TableRow("3. 레지스트리 키", "액티비티 · 이 예제의 레지스트리를 asContainer() 로 열어 본 키")
        TableRow("4. 컨테이너", "늦은 등록 · 미소비 보관 · restoreState(null) · 같은 키 · remove · Compose 브리지")
        Spacer(modifier = Modifier.height(6.dp))
        CaptionText(
            "SavedStateHandle.asContainer() · getOrCreateSavedStateHandle() 은 lifecycle 2.12.0(rc01) API 라 넣지 않았다 — " +
                "앱은 lifecycle 2.11.1 이다."
        )
    }
}

// ==================== 1. encodeToSavedState ====================

@Composable
private fun EncodeDefaultsCard() {
    var sort by remember { mutableStateOf(SortOrder.NEWEST) }
    var onlyFavorites by remember { mutableStateOf(true) }
    val chosen = SearchFilterV1(query = "kotlin", sort = sort, onlyFavorites = onlyFavorites)
    val rows = remember(chosen) { encodeRows(chosen) }

    SectionCard(title = "1. encodeToSavedState — 기본값과 같은 필드는 저장되지 않는다") {
        BodyText(
            "v1 의 SearchFilter 는 정렬 기본값이 **최신순**이다. 사용자가 최신순을 골라도 기본값과 같으니 " +
                "기본 설정(encodeDefaults = false)은 Bundle 에 sort 를 넣지 않는다. 다음 버전에서 기본값을 인기순으로 바꾸면 " +
                "복원 때 비어 있는 sort 가 **새 기본값**으로 채워진다."
        )
        CodeBlock(
            "// v1\n@Serializable data class SearchFilterV1(val query: String = \"\", val sort: SortOrder = NEWEST, val onlyFavorites: Boolean = false)\n" +
                "// 다음 버전 ① 기본값만 바꿈\n@Serializable data class SearchFilterV2(…, val sort: SortOrder = POPULAR, …)\n" +
                "// 다음 버전 ② enum 맨 앞에 RELEVANCE 를 끼움\nenum class SortOrderInserted { RELEVANCE, NEWEST, POPULAR, PRICE }"
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(text = "사용자가 고른 값 (query = \"kotlin\")", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF37474F))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            SortOrder.entries.forEach { order ->
                FilterChip(selected = sort == order, onClick = { sort = order }, label = { Text(order.label, fontSize = 11.sp) })
            }
            FilterChip(
                selected = onlyFavorites,
                onClick = { onlyFavorites = !onlyFavorites },
                label = { Text("즐겨찾기만", fontSize = 11.sp) }
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        rows.forEach { row ->
            Text(text = row.mode.label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF283593))
            ResultRow("저장된 키", row.stored)
            ResultRow("Parcel 크기", "${row.bytes} bytes")
            ResultRow("v1 로 복원", filterText(row.restoredV1.sort.label, row.restoredV1.onlyFavorites))
            val v2Changed = row.restoredV2.sort.name != chosen.sort.name
            ResultRow("① 기본값 바뀜", filterText(row.restoredV2.sort.label, row.restoredV2.onlyFavorites), alert = v2Changed)
            val insertedChanged = row.restoredInserted.sort.name != chosen.sort.name
            ResultRow("② enum 끼움", filterText(row.restoredInserted.sort.label, row.restoredInserted.onlyFavorites), alert = insertedChanged)
            Spacer(modifier = Modifier.height(6.dp))
        }
        CaptionText(
            "빨간 줄은 사용자가 고른 정렬과 다르게 돌아온 것. ① 은 encodeDefaults = true 로 막힌다. " +
                "② 는 막히지 않는다 — enum 은 이름이 아니라 **순번(Int)** 으로 들어가서, 끼운 항목만큼 밀린 값이 나온다. " +
                "저장되는 enum 은 맨 뒤에만 추가하거나 문자열로 저장한다."
        )
    }
}

private fun filterText(sortLabel: String, onlyFavorites: Boolean) = "sort=$sortLabel · onlyFavorites=$onlyFavorites"

// ==================== 2. saved { } 를 세 owner 에 ====================

private const val SHARED_OWNER_KEY = "nested-shared"
private const val SCOPED_OWNER_KEY = "nested-scoped"

@Composable
private fun OwnersCard() {
    // 버튼이 만든 새 값 — 세 행이 각자 LaunchedEffect 로 자기 ViewModel 에 넣는다(프로세스가 새로 뜨면 null 이라 덮어쓰지 않는다)
    var request by remember { mutableStateOf<SearchFilterV1?>(null) }
    var clicks by remember { mutableIntStateOf(0) }
    val nestedStores = rememberViewModelStoreProvider()
    val holder = rememberSaveableStateHolder()

    SectionCard(title = "2. SavedStateHandle.saved { } — 프로세스 종료 뒤 무엇이 돌아오나") {
        BodyText(
            "같은 ViewModel(필터 하나를 saved { } 로 쥠)을 세 owner 에 만든다. 버튼을 누르면 세 곳에 **지금 pid 가 박힌 값**을 넣는다. " +
                "프로세스를 죽였다 살린 뒤 예전 pid 가 보이면 저장 · 복원된 것이다."
        )
        CodeBlock(
            "class SavedStateLayerViewModel(handle: SavedStateHandle) : ViewModel() {\n" +
                "    private var filter by handle.saved(key = \"filter\") { SearchFilterV1() }\n}"
        )
        Spacer(modifier = Modifier.height(6.dp))
        ResultRow("지금 pid", "${Process.myPid()}")
        DemoButton(text = "세 곳 모두 바꾸기", color = Color(0xFF3949AB)) {
            clicks++
            request = SearchFilterV1(query = "pid ${Process.myPid()} · #$clicks", sort = SortOrder.PRICE, onlyFavorites = true)
        }
        Spacer(modifier = Modifier.height(8.dp))

        // A — 호스트가 이 예제에 준 owner(앱의 평소 경로: koinViewModel)
        val hostVm: SavedStateLayerViewModel = koinViewModel()
        OwnerRow(
            title = "A. 이 예제의 ViewModel — koinViewModel()",
            owner = "호스트가 예제마다 주는 owner — 예제 키의 SaveableStateProvider 안에서 만든다",
            registryOwner = LocalSavedStateRegistryOwner.current,
            vm = hostVm,
            request = request
        )

        // B — 예제 안에서 owner 를 하나 더: 부모와 같은 SavedStateRegistry 를 그대로 받는다
        val sharedOwner = rememberViewModelStoreOwner(SHARED_OWNER_KEY, nestedStores)
        val sharedVm: SavedStateLayerViewModel = viewModel(viewModelStoreOwner = sharedOwner) {
            SavedStateLayerViewModel(createSavedStateHandle())
        }
        OwnerRow(
            title = "B. rememberViewModelStoreOwner(key, provider)",
            owner = "부모의 SavedStateRegistryOwner 를 그대로 받음",
            registryOwner = LocalSavedStateRegistryOwner.current,
            vm = sharedVm,
            request = request
        )

        // C — SaveableStateProvider 가 키마다 자식 SavedStateRegistryOwner 를 준다(Nav3 엔트리와 같은 방식)
        holder.SaveableStateProvider(SCOPED_OWNER_KEY) {
            val scopedOwner = rememberViewModelStoreOwner(SCOPED_OWNER_KEY, nestedStores)
            val scopedVm: SavedStateLayerViewModel = viewModel(viewModelStoreOwner = scopedOwner) {
                SavedStateLayerViewModel(createSavedStateHandle())
            }
            OwnerRow(
                title = "C. SaveableStateProvider(key) { rememberViewModelStoreOwner(…) }",
                owner = "자식 SavedStateRegistryOwner 를 받음",
                registryOwner = LocalSavedStateRegistryOwner.current,
                vm = scopedVm,
                request = request
            )
        }

        Spacer(modifier = Modifier.height(4.dp))
        TableRow("am kill 뒤", "A · B · C", isHeader = true)
        TableRow("호스트 고치기 전", "A 빈 값 · B 빈 값 · C 복원 — A · B 의 레지스트리가 BlogExampleActivity")
        TableRow("고친 뒤(#208)", "A 복원 · B 빈 값 · C 복원")
        TableRow("다크 모드 재생성", "셋 다 같은 ViewModel 이 남아 값 유지 — B 의 함정은 프로세스 종료에서만 보인다")
        Spacer(modifier = Modifier.height(4.dp))
        CaptionText(
            "왜 B 가 비나: ViewModelStoreOwner 는 만들어질 때 받은 레지스트리에 SavedStateHandlesProvider 가 **이미 있으면 자기 것을 달지 않는다**. " +
                "그 provider 는 자기를 단 owner 의 핸들만 저장하므로, 레지스트리를 같이 쓰는 두 번째 owner 의 SavedStateHandle 은 아무도 저장하지 않는다. " +
                "이 앱의 호스트가 바로 그랬다(예제 owner 가 액티비티 레지스트리를 같이 씀) — 예제를 SaveableStateProvider(키) 안에 넣어 고쳤다."
        )
        Spacer(modifier = Modifier.height(4.dp))
        CaptionText(
            "재는 법: 버튼 → HOME → 3초 뒤 adb shell am kill com.example.composesample → 최근 앱에서 다시 연다. " +
                "회전은 이 액티비티가 configChanges 로 받아 재생성되지 않는다. handle 키의 type 은 액티비티 인텐트 엑스트라가 기본 인자로 들어온 것."
        )
    }
}

@Composable
private fun OwnerRow(
    title: String,
    owner: String,
    registryOwner: SavedStateRegistryOwner,
    vm: SavedStateLayerViewModel,
    request: SearchFilterV1?
) {
    LaunchedEffect(request) { request?.let(vm::update) }
    val current by vm.current.collectAsState()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .background(Color(0xFFF3F4FB), RoundedCornerShape(8.dp))
            .padding(8.dp)
    ) {
        Text(text = title, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF283593))
        ResultRow("owner", owner)
        ResultRow("레지스트리", registryOwner.javaClass.simpleName)
        ResultRow("값", "query=\"${current.query}\" · ${filterText(current.sort.label, current.onlyFavorites)}")
        ResultRow("만들 때", "pid ${vm.createdInPid} · 복원된 값 ${if (vm.restoredAtCreation) "있음" else "없음"}")
        ResultRow("handle 키", vm.handleKeys().joinToString().ifEmpty { "(없음)" })
    }
}

// ==================== 3. 레지스트리 키 ====================

@Composable
private fun RegistryKeysCard() {
    val activity = LocalActivity.current as? SavedStateRegistryOwner
    val exampleOwner = LocalSavedStateRegistryOwner.current
    var snapshot by remember { mutableStateOf<RegistrySnapshot?>(null) }
    LaunchedEffect(Unit) { snapshot = readRegistries(activity, exampleOwner) }

    SectionCard(title = "3. 실제 레지스트리를 asContainer() 로 열어 보기") {
        BodyText(
            "SavedStateRegistry.asContainer() 는 레지스트리 밑의 컨테이너를 준다. keys() 는 **등록된 값**만 돌려준다 — " +
                "복원만 되고 아직 아무도 꺼내지 않은 상태는 목록에 없다. 이 예제의 레지스트리에는 예제 owner 가 단 " +
                "SavedStateHandlesProvider(빨간 줄) 하나만 보인다 — rememberSaveable 값은 레지스트리 키가 아니라 같은 칸의 Compose 쪽 저장분에 실린다."
        )
        DemoButton(text = "다시 읽기", color = Color(0xFF00897B)) { snapshot = readRegistries(activity, exampleOwner) }
        snapshot?.let { s ->
            Spacer(modifier = Modifier.height(6.dp))
            ResultRow("같은 레지스트리", "${s.same}")
            Text(text = "액티비티 (${s.activityName})", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF37474F))
            s.activityKeys.forEach { KeyLine(it) }
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = "이 예제의 LocalSavedStateRegistryOwner (${s.exampleName})", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF37474F))
            s.exampleKeys.forEach { KeyLine(it) }
        }
    }
}

private data class RegistrySnapshot(
    val activityName: String,
    val activityKeys: List<String>,
    val exampleName: String,
    val exampleKeys: List<String>,
    val same: Boolean
)

private fun readRegistries(activity: SavedStateRegistryOwner?, example: SavedStateRegistryOwner) = RegistrySnapshot(
    activityName = activity?.javaClass?.simpleName ?: "없음",
    activityKeys = activity?.savedStateRegistry?.asContainer()?.keys()?.sorted().orEmpty(),
    exampleName = example.javaClass.simpleName,
    exampleKeys = example.savedStateRegistry.asContainer().keys().sorted(),
    same = activity?.savedStateRegistry === example.savedStateRegistry
)

@Composable
private fun KeyLine(key: String) {
    Text(
        text = "· $key",
        fontSize = 10.sp,
        fontFamily = FontFamily.Monospace,
        color = if (key == HANDLES_PROVIDER_KEY) Color(0xFFC62828) else Color(0xFF616161),
        lineHeight = 14.sp
    )
}

private const val HANDLES_PROVIDER_KEY = "androidx.lifecycle.internal.SavedStateHandlesProvider"

// ==================== 4. SavedStateContainer 규칙 ====================

@Composable
private fun ContainerRulesCard() {
    var runs by remember { mutableStateOf<List<ContainerRun>>(emptyList()) }

    SectionCard(title = "4. SavedStateContainer — 규칙 6가지") {
        BodyText(
            "출발점은 모두 같다: counter = 7 · title = \"초안\" 을 넣은 컨테이너를 saveState() 한 스냅숏. " +
                "값 클래스는 글의 IntSavedStateValue 그대로다(restoreState 에 null 이 오면 0)."
        )
        ContainerScenario.entries.forEach { scenario ->
            Text(text = scenario.label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF37474F))
            CodeBlock(scenario.code)
        }
        DemoButton(text = "6가지 실행", color = Color(0xFF3949AB)) {
            runs = ContainerScenario.entries.map(::runContainerScenario)
        }
        CaptionText(
            "④ 의 마지막 줄: 레지스트리는 컨테이너 값의 value 를 provider 로 캐스팅한다 — registerSavedStateProvider 로 단 키를 " +
                "asContainer().put 으로 다른 값으로 바꾸면, 그 키를 찾는 쪽(getSavedStateProvider)이 ClassCastException 으로 죽는다."
        )
        runs.forEach { run ->
            Spacer(modifier = Modifier.height(6.dp))
            Text(text = run.scenario.label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF283593))
            run.lines.forEach { line ->
                Text(text = line, fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = Color(0xFF424242), lineHeight = 16.sp)
            }
        }
    }
}

// ==================== 5. 정리 ====================

@Composable
private fun ChecklistCard() {
    SectionCard(title = "정리") {
        PitfallRow("저장 형식이 바뀔 수 있는 값", "기본값을 바꿀 수 있으면 encodeDefaults = true. 저장되는 enum 은 맨 뒤에만 추가한다.")
        PitfallRow("ViewModelStoreOwner 를 직접 만들 때", "부모 레지스트리를 그대로 넘기면 SavedStateHandle 이 저장되지 않는다 — SaveableStateProvider(key) 안에서 만든다.")
        PitfallRow("컨테이너를 직접 쓸 때", "restoreState 는 등록된 모든 값에 불린다(키 없으면 null). 같은 키 put 은 조용히 교체되고, 등록 전 remove 는 복원 상태까지 버린다.")
        PitfallRow("레지스트리와 컨테이너를 섞을 때", "registerSavedStateProvider 로 단 키를 asContainer() 로 덮지 않는다 — 조회가 ClassCastException.")
    }
}

// ==================== 공통 ====================

@Composable
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFAFAFA)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFF212121))
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun BodyText(text: String) {
    Text(text = text.boldMarkup(), fontSize = 13.sp, color = Color(0xFF424242), lineHeight = 19.sp)
}

@Composable
private fun CaptionText(text: String) {
    Text(text = text.boldMarkup(), fontSize = 11.sp, color = Color(0xFF757575), lineHeight = 16.sp)
}

/** 코드는 줄이 길어 접히면 읽기 어렵다 → 가로 스크롤로 원문 모양을 유지한다. */
@Composable
private fun CodeBlock(text: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .background(Color(0xFF263238), RoundedCornerShape(6.dp))
            .horizontalScroll(rememberScrollState())
            .padding(10.dp)
    ) {
        Text(text = text, fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = Color(0xFFECEFF1), lineHeight = 15.sp)
    }
}

@Composable
private fun TableRow(first: String, second: String, isHeader: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isHeader) Color(0xFFEEEEEE) else Color.Transparent)
            .padding(vertical = 5.dp, horizontal = 6.dp)
    ) {
        Text(
            text = first,
            modifier = Modifier.width(96.dp),
            fontSize = 11.sp,
            fontWeight = if (isHeader) FontWeight.Bold else FontWeight.Normal,
            color = Color(0xFF424242)
        )
        Text(
            text = second,
            modifier = Modifier.weight(1f),
            fontSize = 11.sp,
            fontWeight = if (isHeader) FontWeight.Bold else FontWeight.Normal,
            color = Color(0xFF616161),
            lineHeight = 16.sp
        )
    }
}

@Composable
private fun ResultRow(label: String, value: String, alert: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
    ) {
        Text(
            text = label,
            modifier = Modifier.width(84.dp),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF37474F)
        )
        Text(
            text = value,
            modifier = Modifier.weight(1f),
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace,
            color = if (alert) Color(0xFFC62828) else Color(0xFF616161),
            lineHeight = 16.sp
        )
    }
}

@Composable
private fun PitfallRow(title: String, description: String) {
    Column(modifier = Modifier.padding(bottom = 10.dp)) {
        Text(text = title, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF37474F))
        Spacer(modifier = Modifier.height(2.dp))
        CaptionText(description)
    }
}

@Composable
private fun DemoButton(text: String, color: Color, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = color),
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(text = text, fontSize = 12.sp, color = Color.White)
    }
}
