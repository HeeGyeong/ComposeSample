package com.example.composesample.presentation.example

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.AnimationConstants
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.key
import androidx.compose.runtime.saveable.SaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.ViewModelStoreProvider
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreOwner
import com.example.composesample.presentation.example.component.navigation.BottomNavigationActivity
import com.example.composesample.presentation.example.model.ExampleMoveType
import com.example.composesample.util.ConstValue.BottomNavigationExample

/**
 * 예제 라우터.
 *
 * UTIL-01 리팩터: 146분기 when 모놀리식을 [exampleUiRegistry] (ExampleUiRegistry.kt) 로 분리.
 * 이 함수는 이동 타입(UI / ACTIVITY / EMPTY) 분기와 레지스트리 조회만 담당한다.
 * - UI: 레지스트리에서 onBackEvent 디스패처를 찾아 실행, 없으면 Dummy 폴백(기존 동작 보존).
 *   예제마다 자기 ViewModelStoreOwner 안에서 그린다 — 닫으면 그 예제의 ViewModel 이 onCleared 된다.
 *   owner 는 예제 키의 SaveableStateProvider 안에서 만든다 — 예제마다 자식 SavedStateRegistryOwner 가 생겨
 *   예제 ViewModel 의 SavedStateHandle 이 프로세스 종료를 넘는다(#208)
 * - ACTIVITY: BottomNavigation 등 Activity 시작 후 상태 초기화
 * - EMPTY: 표시할 화면 없음
 */
@Composable
fun ExampleCaseUI(
    exampleType: MutableState<String>,
    exampleMoveType: MutableState<ExampleMoveType>,
    viewModelStores: ViewModelStoreProvider,
    savedStates: SaveableStateHolder,
    onBackEvent: () -> Unit
) {
    val context = LocalContext.current

    when (exampleMoveType.value) {
        ExampleMoveType.UI -> {
            AnimatedVisibility(
                visible = exampleType.value.isNotEmpty(),
                enter = fadeIn(),
                exit = fadeOut(animationSpec = tween(durationMillis = AnimationConstants.DefaultDurationMillis / 2))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(color = Color.DarkGray)
                        .animateEnterExit(
                            enter = slideInVertically(
                                initialOffsetY = { height -> height },
                                animationSpec = tween()
                            ),
                            exit = slideOutVertically(
                                targetOffsetY = { height -> height },
                                animationSpec = tween(durationMillis = AnimationConstants.DefaultDurationMillis / 2)
                            )
                        )
                ) {
                    // UTIL-01: 146분기 when -> 레지스트리(exampleUiRegistry) 조회로 대체.
                    // 등록된 예제면 해당 UI 디스패처를, 없으면 기존과 동일하게 Dummy 폴백.
                    val exampleContent = exampleUiRegistry[exampleType.value]
                    if (exampleContent != null) {
                        // 예제 하나가 ViewModelStoreOwner 하나 — 예제 안의 koinViewModel() · viewModel() 은 평소처럼 부르고
                        // 저장소 출처만 예제 범위로 바뀐다. 비우는 일은 호스트(BlogExampleScreen)가 예제를 닫을 때 한다
                        key(exampleType.value) {
                            // 저장 상태 칸을 먼저 연다 — 안에서 만든 owner 가 LocalSavedStateRegistryOwner(예제 전용)를 받는다
                            savedStates.SaveableStateProvider(exampleType.value) {
                                val exampleOwner = rememberViewModelStoreOwner(exampleType.value, viewModelStores)
                                CompositionLocalProvider(LocalViewModelStoreOwner provides exampleOwner) {
                                    exampleContent(onBackEvent)
                                }
                            }
                        }
                    } else {
                        Text(
                            text = "Dummy",
                            textAlign = TextAlign.Center,
                            fontSize = 14.sp,
                        )
                    }
                }
            }
        }

        ExampleMoveType.ACTIVITY -> {
            // 액티비티 시작 · 상태 쓰기는 부수 효과라 컴포지션 본문이 아니라 이펙트에서 한다
            // (본문에서 하면 컴포지션이 버려지고 다시 돌 때 액티비티가 두 번 뜰 수 있다)
            LaunchedEffect(exampleType.value) {
                when (exampleType.value) {
                    BottomNavigationExample -> {
                        val intent =
                            Intent(
                                context,
                                BottomNavigationActivity::class.java
                            ).apply { flags = Intent.FLAG_ACTIVITY_CLEAR_TOP }
                        context.startActivity(intent)
                    }

                    else -> {}
                }

                exampleMoveType.value = ExampleMoveType.EMPTY
            }
        }

        ExampleMoveType.EMPTY -> {}
    }
}
