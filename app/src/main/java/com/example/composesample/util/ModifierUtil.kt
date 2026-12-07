package com.example.composesample.util

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.debounce

fun Modifier.noRippleClickable(onClick: () -> Unit): Modifier = composed {
    clickable(
        onClick = onClick,
        indication = null, // Ripple Effect 제거
        interactionSource = remember { MutableInteractionSource() }
    )
}

fun Modifier.noRippleSingleClickable(
    onClick: () -> Unit,
): Modifier = composed {
    singleClickEvent { singleEvent ->
        clickable(
            onClick = { singleEvent.event { onClick() } },
            indication = null,
            interactionSource = remember { MutableInteractionSource() }
        )
    }
}

fun Modifier.singleClickable(
    onClick: () -> Unit,
) = composed {
    // (같은 호출이 두 번 적혀 있어 앞의 결과는 버려지고 디바운스 흐름만 하나 더 생겼다 — 하나만 둔다)
    singleClickEvent(content = { singleEvent ->
        clickable(
            onClick = { singleEvent.event { onClick() } },
        )
    })
}

interface SingleClickEventInterface {
    fun event(event: () -> Unit)
}

@OptIn(FlowPreview::class)
@Composable
fun <T> singleClickEvent(
    // Interface를 변수로 사용하여 지정된 함수를 Override하여 Compose 함수에 적용시킨다.
    content: @Composable (SingleClickEventInterface) -> T,
): T {
    val debounceState = remember {
        MutableSharedFlow<() -> Unit>(
            replay = 0, // 캐시의 크기.
            extraBufferCapacity = 1, // 버퍼 크기
            onBufferOverflow = BufferOverflow.DROP_OLDEST // 오래된 것부터 버린다.
        )
    }

    val result = content(
        object : SingleClickEventInterface {
            // 매개 변수로 받은 event를 실행시킨다. tryEmit을 통해 함수를 실행시킨다.
            // emit는 suspend 환경에서만 사용이 가능하고, tryEmit은 suspend 환경이 아닐 때 사용이 가능하다.
            override fun event(event: () -> Unit) {
                debounceState.tryEmit(event)
//                debounceState.emit(event)
            }
        }
    )

    LaunchedEffect(Unit) {
        debounceState
            // 0.3초의 시간동안 추가적인 입력이 없으면 가장 마지막의 이벤트를 발생시킨다.
            .debounce(300L)
            .collect { onClick ->
                onClick.invoke()
            }
    }

    return result
}