package com.example.composesample.presentation.example.component.architecture.pattern.effect

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.composesample.presentation.MainHeader
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SideEffectExampleUI(
    onBackEvent: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()

    /** TextField Data 변경 시 마다 해당 데이터 변경하도록 설정. */
    val isChanged = remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(color = Color.White)
    ) {
        stickyHeader {
            MainHeader(
                title = "Side Effect Example",
                onBackIconClicked = onBackEvent
            )
        }

        item {
            /** Key 값을 Unit으로 하면, 생성 시 최초 한번만 호출된다. */
            LaunchedEffect(key1 = Unit, block = {
                Log.d("SideEffectLog", "LaunchedEffect Unit - 생성 시 최초 한번 호출.")
            })

            DisposableEffect(key1 = Unit, effect = {
                Log.d("SideEffectLog", "DisposableEffect Unit - 생성 시 최초 한번 호출.")

                onDispose {
                    Log.d("SideEffectLog", "DisposableEffect onDispose - 제거 시 최초 한번 호출.")
                }
            })

            /** Key 값이 변경될 때 마다 호출 된다. */
            LaunchedEffect(key1 = isChanged.value, block = {
                Log.d(
                    "SVSideEffectLog",
                    "LaunchedEffect isChanged.value - isChanged.value 변경 시 마다 호출."
                )
            })

            DisposableEffect(key1 = isChanged.value, effect = {
                Log.d(
                    "SideEffectLog",
                    "DisposableEffect isChanged.value - isChanged.value[${isChanged.value}] 변경 시 마다 호출."
                )

                onDispose {
                    Log.d(
                        "SideEffectLog",
                        "DisposableEffect isChanged.value onDispose - isChanged.value[${isChanged.value}] 변경 시 마다 호출."
                    )
                }
            })

            /**
             * 화면이 그려질 때 마다 호출 된다.
             * recomposition이 발생하지 않으면, 최초 1회 호출하고 호출되지 않는다.
             */
            SideEffect {
                Log.d("SideEffectLog", "SideEffect - reComposable이 성공적으로 완료될 때 마다 호출")
            }

            /**
             * snapshotFlow 를 통해 isChanged.value 의 상태를 관찰하며, flow로 변환하여 사용한다.
             *
             * Unit으로 선언하여 최초 한번 실행되지만, 명시적으로 수집을 취소하지 않거나 다른 Flow를 사용하지 않으면,
             * 무기한 계속 관찰한다.
             */
            LaunchedEffect(key1 = Unit, block = {
                snapshotFlow { isChanged.value }
                    .collect {
                        Log.d("SVSideEffectLog", "snapshotFlow $it")
                    }
            })

            // remember 관련 sideEffect Example
            UpdateRememberExample(
                isChanged = isChanged
            )

            var isTimer by remember { mutableStateOf(false) }

            /**
             * produceState 는 key값이 변화할 때 마다 producer block을 실행하며, 해당 block에서 value 값을 변경하여 저장한다.
             *
             * 즉, 아래의 produceState에서 value 값은 initialValue를 0으로 설정했으므로 int Type으로 사용이 되며,
             * isTimer 가 true일 때 시간에 따라 1씩 증가하도록 되어있다.
             */
            val timer by produceState(initialValue = 0, key1 = isTimer, producer = {
                // 해당 블럭에서 Flow 등의 작업을 처리 후 initialValue에서 설정한 타입의 데이터의 값을 갱신한다.
                var job: Job? = null
                Log.d("SideEffectLog", "produceState .. $value") // value : Int Type.
                if (isTimer) {
                    job = coroutineScope.launch {
                        while (true) {
                            delay(1000)
                            value++
                        }
                    }
                }

                // produceState 종료 시 호출, key 값이 변경될 때 마다 이전에 호출된 produceState가 있으면 종료 후 시작한다.
                awaitDispose {
                    Log.d("SideEffectLog", "produceState awaitDispose .. $value")
                    job?.cancel()
                }
            })

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Time : $timer")
                Button(onClick = {
                    isTimer = !isTimer
                }) {
                    Text(if (isTimer) "Stop" else "Start")
                }
            }

            /**
             * derivedStateOf 는 block에서 계산된 결과를 반환한다.
             *
             * 특정 값이 변경될 때마다 데이터를 변경하는 것이 아닌 추가적인 계산을 해야할 때 사용한다.
             */
            val derivedStateCheckDataBy by remember(timer) {
                derivedStateOf {
                    if (timer == 0) {
                        99999
                    } else {
                        Log.d("SideEffectLog", "derivedStateOf .. $timer")
                        timer / 5
                    }
                }
            }

            val derivedStateCheckData = remember(timer) {
                derivedStateOf { timer > 0 && timer % 2 != 0 }
            }

            Text(text = "derivedStateCheckData : $derivedStateCheckDataBy")
            Text(text = "derivedStateCheckData2 : ${derivedStateCheckData.value}")
        }
    }
}

/** remember 관련 sideEffect Example */
@Composable
fun UpdateRememberExample(
    isChanged: MutableState<Boolean>
) {
    var textState by remember { mutableStateOf("Default") }

    Column(modifier = Modifier.padding(16.dp)) {
        StringStateTextField(
            value = textState,
            onValueChange = { change ->
                textState = change
                isChanged.value = isChanged.value.not()
            }
        )

        Text("textState : $textState")

        Spacer(modifier = Modifier.height(20.dp))

        HorizontalDivider(
            thickness = 5.dp,
            color = Color.Black
        )

        Spacer(modifier = Modifier.height(20.dp))

        RememberUpdateTestText(textState)
    }
}

@Composable
fun RememberUpdateTestText(text: String) {
    SideEffect {
        Log.d("SideEffectLog", "RememberUpdateTestText recomposition ")
    }

    var rememberTextBy by remember { mutableStateOf(text) }
    val rememberText = remember { mutableStateOf(text) }

    /** rememberUpdatedState를 확인 해보면 rememberTextByApply 와 동일한 것을 알 수 있다. */
    val rememberUpdatedText by rememberUpdatedState(text)
    var rememberTextByApply by remember { mutableStateOf(text) }
        .apply {
            value = text
        }

    Text("text : $text")
    Text("rememberTextBy : $rememberTextBy")
    Text("rememberText : ${rememberText.value}")
    Text("rememberUpdatedText : $rememberUpdatedText")
    Text("rememberTextByApply : $rememberTextByApply")

    StringStateTextField(
        value = rememberTextBy,
        onValueChange = { change ->
            rememberTextBy = change
        }
    )

    StringStateTextField(
        value = rememberText.value,
        onValueChange = { change ->
            rememberText.value = change
        }
    )

    // apply 로 매 컴포지션 text 를 다시 넣으므로, 여기서 입력해도 다음 컴포지션에 되돌아간다(값 제어 그대로)
    StringStateTextField(
        value = rememberTextByApply,
        onValueChange = { change ->
            rememberTextByApply = change
        }
    )
}

/**
 * String 상태를 그대로 쓰는 입력 칸 — 값 기반 TextField(value, onValueChange)가 material3 1.6.0-alpha02 에서 deprecated 되어
 * TextFieldState 판 위에 같은 '값 제어'를 만든다. 이 예제는 String 상태를 어떻게 보관하느냐(remember · apply ·
 * rememberUpdatedState)가 주제라 상태를 TextFieldState 로 바꾸지 않는다.
 *
 * - 사용자 입력: InputTransformation 이 편집 직후(같은 편집 안에서) 바뀐 글자를 onValueChange 로 알린다.
 *   비동기 snapshotFlow 로 알리면 그 사이 컴포지션이 옛 value 로 칸을 덮어 입력이 사라진다.
 * - 바깥 value: 컴포지션이 끝난 뒤(SideEffect) 칸과 다르면 칸을 value 로 맞춘다(프로그램 편집이라 InputTransformation 은
 *   돌지 않는다). 컴포지션 안에서 바로 쓰면 방금 읽은 상태를 거꾸로 쓰는 것(backwards write)이라 피한다.
 * - 칸 글자는 컴포지션에서 읽는다(shown). 바깥이 입력을 받아들이지 않으면(apply 처럼 되돌리면) value 가 그대로라 이 함수가
 *   건너뛰어지는데, 칸 글자를 읽어 두면 입력이 이 함수를 다시 컴포즈해 칸이 value 로 되돌아간다 — 옛 값 기반 TextField 와 같다.
 *   SideEffect 안에서만 읽으면 구독이 안 돼 입력한 글자가 칸에 남았다(에뮬 실측: 4번째 칸 'DefaultAC', 옛 판 'DefaultA').
 */
@Composable
private fun StringStateTextField(value: String, onValueChange: (String) -> Unit) {
    val state = rememberTextFieldState(value)
    val latestOnValueChange by rememberUpdatedState(onValueChange)
    val shown = state.text.toString()
    SideEffect {
        if (shown != value) state.setTextAndPlaceCursorAtEnd(value)
    }
    val notifyChange = remember {
        InputTransformation {
            val changed = asCharSequence().toString()
            if (changed != originalText.toString()) latestOnValueChange(changed)
        }
    }
    TextField(state = state, inputTransformation = notifyChange)
}