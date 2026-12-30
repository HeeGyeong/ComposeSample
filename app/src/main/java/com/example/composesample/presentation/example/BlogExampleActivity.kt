package com.example.composesample.presentation.example

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.CardDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.ComposeUiFlags
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.composesample.presentation.MainHeader
import com.example.composesample.presentation.getTextStyle
import com.example.composesample.presentation.openWebPage
import com.example.composesample.util.ConstValue.ExampleType
import com.example.composesample.util.ConstValue.IntentType
import com.example.composesample.util.ConstValue.ShortCutKey
import com.example.composesample.util.ConstValue.ShortCutTypeDynamic
import com.example.composesample.util.ConstValue.ShortCutTypePin
import com.example.composesample.util.ConstValue.ShortCutTypeXML
import com.example.composesample.util.component.Toast
import com.example.composesample.util.noRippleClickable
import com.example.composesample.presentation.example.model.ExampleMoveType
import com.example.composesample.presentation.example.model.ExampleObject
import org.koin.androidx.compose.koinViewModel

class BlogExampleActivity : ComponentActivity() {
    @SuppressLint("ContextCastToActivity")
    @OptIn(ExperimentalComposeUiApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // MediaQuery 예제 전제 조건: 이 플래그가 true 여야 플랫폼이 LocalUiMediaScope 를 제공한다.
        // 컴포지션 루트가 만들어질 때 한 번만 읽히므로 setContent 이전에 켜야 한다.
        ComposeUiFlags.isMediaQueryIntegrationEnabled = true

        setContent {
            val context = LocalContext.current as BlogExampleActivity
            val type = intent.getStringExtra(IntentType) ?: ExampleType
            val blogExampleViewModel: BlogExampleViewModel = koinViewModel()

            LaunchedEffect(Unit) {
                blogExampleViewModel.initExampleObject()
            }

            val enterShortcutCase = when {
                context.intent.getStringExtra(ShortCutKey) == ShortCutTypeXML -> 1
                context.intent.getStringExtra(ShortCutKey) == ShortCutTypeDynamic -> 2
                context.intent.getStringExtra(ShortCutKey) == ShortCutTypePin -> 3
                else -> 0
            }

            LaunchedEffect(enterShortcutCase) {
                when (enterShortcutCase) {
                    1 -> {
                        blogExampleViewModel.sendToastMessage("Enter Shortcut case : XML")
                    }

                    2 -> {
                        blogExampleViewModel.sendToastMessage("Enter Shortcut case : Dynamic")
                    }

                    3 -> {
                        blogExampleViewModel.sendToastMessage("Enter Shortcut case : Pin")
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(color = Color.Yellow)
                    .padding(WindowInsets.systemBars.asPaddingValues())
                    .background(color = Color.White)
            ) {
                BlogExampleScreen(
                    blogExampleViewModel = blogExampleViewModel
                )

                Toast(stream = blogExampleViewModel.toast)
            }
        }
    }
}

@Composable
fun BlogExampleScreen(
    blogExampleViewModel: BlogExampleViewModel
) {
    val context = LocalContext.current
    // 열려 있는 예제는 저장 가능한 상태로 둔다 — remember 만 쓰면 configChanges 에 없는 구성 변경(다크 모드·언어·글꼴 크기 등)으로
    // 액티비티가 재생성될 때 열린 예제가 닫히고 목록으로 돌아간다(실측)
    val exampleType = rememberSaveable { mutableStateOf("") }
    val exampleMoveType = rememberSaveable { mutableStateOf(ExampleMoveType.UI) }
    val exampleObjectList = blogExampleViewModel.exampleObjectList.collectAsStateWithLifecycle().value
    val searchText by blogExampleViewModel.searchText.collectAsStateWithLifecycle()
    val searchExampleList = blogExampleViewModel.searchExampleList.collectAsStateWithLifecycle(initialValue = listOf()).value
    val subCategoryList = blogExampleViewModel.subCategoryList.collectAsStateWithLifecycle().value

    LaunchedEffect(Unit) {
        blogExampleViewModel.reverseExampleList()
    }

    // 예제를 열면 목록의 검색창 포커스를 지운다 — 목록은 예제 화면 아래에 계속 컴포즈되어 있어, 포커스를 쥔 채 두면
    // 가려진 커서가 0.5초마다 깜빡이며 예제가 열려 있는 내내 프레임을 만든다(#177 실측: 5초에 그린 프레임 10 · 프레임 콜백 20)
    val focusManager = LocalFocusManager.current
    LaunchedEffect(exampleType.value) {
        if (exampleType.value.isNotEmpty()) focusManager.clearFocus()
    }

    // 시스템 뒤로 가기를 화면의 ← 와 같게 — 열린 예제를 닫고, 하위 목록이면 상위 목록으로 돌아간다(그 밖엔 액티비티 종료 그대로).
    // 예제보다 먼저 컴포즈해 디스패처에 가장 먼저 등록한다 — 같은 우선순위에서는 나중에 등록된 핸들러가 먼저 받으므로(LIFO,
    // navigationevent 1.2.0) 예제 안의 BackHandler · NavDisplay · 적응형 스캐폴드가 켜져 있으면 그쪽이 먼저 받고, 모두 꺼졌을 때만 여기로 온다.
    // 액티비티형 예제(BottomNavigation)는 실행 뒤 moveType 이 EMPTY 로 바뀌고 exampleType 이 남는다 → 열린 예제로 보지 않는다
    // (보면 돌아온 목록에서 첫 뒤로 가기가 아무것도 안 바꾸고 상태만 지운다)
    val exampleOpen = exampleMoveType.value == ExampleMoveType.UI && exampleType.value.isNotEmpty()
    BackHandler(enabled = exampleOpen || subCategoryList.isNotEmpty()) {
        if (exampleOpen) exampleType.value = "" else blogExampleViewModel.setSubCategoryList("")
    }

    // 열린 예제마다 ViewModel 저장소를 따로 준다(lifecycle 2.11 ViewModelStoreProvider — PerItemViewModel 예제와 같은 API).
    // 전에는 예제의 koinViewModel() · viewModel() 이 전부 이 액티비티 저장소에 들어가, 예제를 닫아도 onCleared 가 오지 않고
    // 액티비티가 끝날 때까지 루프 · 바인딩 · 리스너가 남았다(멀티프로세스 예제를 닫고 15초 뒤에도 :remote 프로세스가 살아 있었다 — 실측).
    // - Provider 는 상태를 액티비티 저장소 안에 두므로 구성 변경(다크 모드 · 언어)으로 재생성돼도 같은 ViewModel 이 돌아온다
    // - owner 가 컴포지션을 떠나도 저장소는 비워지지 않는다 → 예제가 닫힐 때 clearKey 로 직접 비운다.
    //   재생성 중(isChangingConfigurations)에는 비우지 않는다 — 곧 같은 예제가 다시 컴포즈된다
    val exampleViewModelStores = rememberViewModelStoreProvider()
    // 열린 예제마다 저장 상태 칸도 따로 준다(#208) — SaveableStateProvider(key) 가 키마다 자식 SavedStateRegistryOwner 를 주므로
    // 예제 owner 가 그 레지스트리에 자기 SavedStateHandlesProvider 를 단다(Nav3 엔트리와 같은 방식).
    // 전에는 예제 owner 가 액티비티 레지스트리를 같이 썼다 — 거기엔 액티비티의 provider 가 이미 있어 예제 owner 는 자기 것을 달지 않고,
    // 액티비티 provider 는 액티비티 저장소의 핸들만 저장한다 → 예제 ViewModel 의 SavedStateHandle 이 프로세스 종료 뒤 빈 값으로 돌아왔다
    // (SavedState 저장 층 예제 2번 카드, Pixel_8_API_36 실측)
    val exampleSavedStates = rememberSaveableStateHolder()
    val hostActivity = LocalActivity.current
    val openExampleKey = if (exampleOpen) exampleType.value else ""
    DisposableEffect(openExampleKey) {
        onDispose {
            if (openExampleKey.isNotEmpty() && hostActivity?.isChangingConfigurations != true) {
                exampleViewModelStores.clearKey(openExampleKey)
                // 닫은 예제의 rememberSaveable · SavedStateHandle 저장분도 버린다 — 다시 열면 처음 상태(전과 같은 동작)
                exampleSavedStates.removeState(openExampleKey)
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        ExampleListContent(
            searchText = searchText,
            subCategoryList = subCategoryList,
            exampleObjectList = exampleObjectList,
            searchExampleList = searchExampleList,
            blogExampleViewModel = blogExampleViewModel,
            exampleType = exampleType,
            exampleMoveType = exampleMoveType,
            context = context
        )

        ExampleCaseUI(
            exampleType = exampleType,
            exampleMoveType = exampleMoveType,
            viewModelStores = exampleViewModelStores,
            savedStates = exampleSavedStates,
        ) {
            exampleType.value = ""
        }
    }
}

@Composable
fun ExampleListContent(
    searchText: String,
    subCategoryList: List<ExampleObject>,
    exampleObjectList: List<ExampleObject>,
    searchExampleList: List<ExampleObject>,
    blogExampleViewModel: BlogExampleViewModel,
    exampleType: MutableState<String>,
    exampleMoveType: MutableState<ExampleMoveType>,
    context: Context
) {
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        stickyHeader {
            ExampleHeader(
                searchText = searchText,
                onSearchTextChange = blogExampleViewModel::onSearchTextChange,
                onSortClick = blogExampleViewModel::reverseExampleList,
                onBackClick = {
                    if (subCategoryList.isNotEmpty()) {
                        blogExampleViewModel.setSubCategoryList("")
                    } else {
                        (context as? Activity)?.finish()
                    }
                }
            )
        }

        when {
            subCategoryList.isNotEmpty() -> {
                items(subCategoryList) { exampleObject ->
                    ExampleCardSection(
                        context = context,
                        type = exampleObject.exampleType,
                        subCategory = exampleObject.subCategory,
                        exampleLastUpdate = exampleObject.lastUpdate,
                        exampleTitle = exampleObject.title,
                        exampleDescription = exampleObject.description,
                        exampleBlogUrl = exampleObject.blogUrl,
                        onButtonClick = {
                            exampleType.value = exampleObject.exampleType
                            exampleMoveType.value = exampleObject.moveType
                            blogExampleViewModel.setSubCategoryList(exampleObject.subCategory)
                        },
                        noBlogUrlEvent = {
                            blogExampleViewModel.sendToastMessage("블로그 글이 존재하지 않는 예제입니다.\n코드로 확인해주세요!")
                        }
                    )
                }
            }

            searchText.isEmpty() -> {
                items(exampleObjectList) { exampleObject ->
                    ExampleCardSection(
                        context = context,
                        type = exampleObject.exampleType,
                        subCategory = exampleObject.subCategory,
                        exampleLastUpdate = exampleObject.lastUpdate,
                        exampleTitle = exampleObject.title,
                        exampleDescription = exampleObject.description,
                        exampleBlogUrl = exampleObject.blogUrl,
                        onButtonClick = {
                            if (exampleObject.subCategory.isNotEmpty()) {
                                blogExampleViewModel.setSubCategoryList(exampleObject.subCategory)
                            } else {
                                exampleType.value = exampleObject.exampleType
                                exampleMoveType.value = exampleObject.moveType
                            }
                        },
                        noBlogUrlEvent = {
                            blogExampleViewModel.sendToastMessage("블로그 글이 존재하지 않는 예제입니다.\n코드로 확인해주세요!")
                        }
                    )
                }
            }

            searchExampleList.isNotEmpty() -> {
                items(searchExampleList) { exampleObject ->
                    ExampleCardSection(
                        context = context,
                        type = exampleObject.exampleType,
                        subCategory = exampleObject.subCategory,
                        exampleLastUpdate = exampleObject.lastUpdate,
                        exampleTitle = exampleObject.title,
                        exampleDescription = exampleObject.description,
                        exampleBlogUrl = exampleObject.blogUrl,
                        onButtonClick = {
                            if (exampleObject.subCategory.isNotEmpty()) {
                                blogExampleViewModel.setSubCategoryList(exampleObject.subCategory)
                            } else {
                                exampleType.value = exampleObject.exampleType
                                exampleMoveType.value = exampleObject.moveType
                            }
                        },
                        noBlogUrlEvent = {
                            blogExampleViewModel.sendToastMessage("블로그 글이 존재하지 않는 예제입니다.\n코드로 확인해주세요!")
                        }
                    )
                }
            }

            else -> {
                item { NoSearchResultsMessage() }
            }
        }
    }
}

@Composable
private fun ExampleHeader(
    searchText: String,
    onSearchTextChange: (String) -> Unit,
    onSortClick: () -> Unit,
    onBackClick: () -> Unit
) {
    Column(
        modifier = Modifier.background(color = Color.LightGray)
    ) {
        MainHeader(
            title = "Compose Function Sample",
            onBackIconClicked = onBackClick
        )

        SearchAndSortSection(
            searchText = searchText,
            onSearchTextChange = onSearchTextChange,
            onSortClick = onSortClick
        )
    }
}

@Composable
private fun SearchAndSortSection(
    searchText: String,
    onSearchTextChange: (String) -> Unit,
    onSortClick: () -> Unit
) {
    Column(modifier = Modifier.background(color = Color.LightGray)) {
        Spacer(modifier = Modifier.height(10.dp))
        Row(modifier = Modifier.padding(horizontal = 20.dp)) {
            SearchTextField(
                searchText = searchText,
                onSearchTextChange = onSearchTextChange,
                modifier = Modifier.weight(0.7f)
            )

            Spacer(modifier = Modifier.width(20.dp))

            SortButton(
                onClick = onSortClick,
                modifier = Modifier.weight(0.2f)
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
    }
}

@Composable
private fun SearchTextField(
    searchText: String,
    onSearchTextChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    // 검색어의 원본은 ViewModel(StateFlow). 칸은 처음 값만 받아 TextFieldState 로 들고, 입력은 snapshotFlow 로 올린다
    // (값 기반 OutlinedTextField 는 material3 1.6.0-alpha02 부터 deprecated — DEPRECATION-114-01). 처음 내보내는 값은 같은 문자열이라
    // StateFlow 가 걸러 낸다
    val state = rememberTextFieldState(searchText)
    val latestOnSearchTextChange by rememberUpdatedState(onSearchTextChange)
    LaunchedEffect(state) {
        snapshotFlow { state.text.toString() }.collect { latestOnSearchTextChange(it) }
    }
    OutlinedTextField(
        state = state,
        modifier = modifier.height(52.dp),
        placeholder = {
            Text(text = "제목 · 설명으로 검색", color = Color.Black)
        },
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent,
            cursorColor = Color.Red,
            focusedPlaceholderColor = Color.LightGray,
            unfocusedPlaceholderColor = Color.LightGray,
            focusedBorderColor = Color.Black,
            unfocusedBorderColor = Color.Gray,
            errorBorderColor = Color.Red,
            focusedTextColor = Color.Black,
            unfocusedTextColor = Color.Black,
        ),
        lineLimits = TextFieldLineLimits.SingleLine,
    )
}

@Composable
private fun SortButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .height(52.dp)
            .noRippleClickable {
                onClick.invoke()
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.End
    ) {
        Text(
            text = "정렬 기준\n반대로 변경",
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun NoSearchResultsMessage() {
    Column(modifier = Modifier.fillMaxWidth()) {
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            modifier = Modifier.fillMaxWidth(),
            text = "검색 결과와 일치하는 게시글이 없습니다.",
            textAlign = TextAlign.Center,
            fontSize = 20.sp
        )
    }
}

@Composable
fun ExampleCardSection(
    context: Context,
    type: String,
    subCategory: String,
    exampleLastUpdate: String,
    exampleTitle: String,
    exampleDescription: String,
    exampleBlogUrl: String,
    onButtonClick: () -> Unit,
    noBlogUrlEvent: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.DarkGray),
    ) {
        Column(
            modifier = Modifier.padding(20.dp)
        ) {
            if (exampleLastUpdate.isNotEmpty()) {
                Text(
                    modifier = Modifier.fillMaxWidth(),
                    text = "Last update : $exampleLastUpdate",
                    color = Color.LightGray,
                    style = getTextStyle(12)
                )

                Spacer(modifier = Modifier.height(2.dp))
            }

            Text(
                modifier = Modifier.fillMaxWidth(),
                text = exampleTitle,
                color = Color.White,
                style = getTextStyle(18)
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                modifier = Modifier.fillMaxWidth(),
                text = exampleDescription,
                style = getTextStyle(14),
                color = Color.White,
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 좌우 여백은 바깥 Column 의 padding(20.dp) 하나만 — 제목·설명과 버튼의 좌우 끝을 맞춘다
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight()
            ) {
                Card(
                    modifier = Modifier
                        .then(
                            if (exampleBlogUrl.isEmpty()) {
                                Modifier.fillMaxWidth()
                            } else {
                                Modifier.weight(1f)
                            }
                        )
                        .noRippleClickable {
                            onButtonClick.invoke()
                        },
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                ) {
                    // 글자를 버튼 폭 전체에 펼쳐 가운데 정렬한다 — 내용 폭만 차지하는 Column 안에서
                    // align(CenterHorizontally) 를 쓰면 버튼 왼쪽에 붙어 보인다
                    Text(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        text = if (subCategory.isEmpty()) {
                            "Sample UI"
                        } else {
                            "Sample List"
                        },
                        color = Color.Black,
                        textAlign = TextAlign.Center,
                        style = getTextStyle(18)
                    )
                }

                if (exampleBlogUrl.isNotEmpty()) {
                    Spacer(modifier = Modifier.width(20.dp))

                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .noRippleClickable {
                                openWebPage(
                                    context = context,
                                    url = exampleBlogUrl
                                )
                            },
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                    ) {
                        Text(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            text = "Explain Blog",
                            color = Color.Black,
                            textAlign = TextAlign.Center,
                            style = getTextStyle(18)
                        )
                    }
                }
            }
        }
    }
}
