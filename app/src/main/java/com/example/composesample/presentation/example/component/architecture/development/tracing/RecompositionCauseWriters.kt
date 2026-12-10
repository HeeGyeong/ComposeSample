package com.example.composesample.presentation.example.component.architecture.development.tracing

import androidx.compose.runtime.MutableIntState

/**
 * 리컴포지션 원인 트레이싱(#190)의 쓰기 데모 — 같은 일을 하는 두 함수.
 * 리컴포지션 추적은 쓰기마다 그 순간의 스택을 남긴다. debug 빌드는 HotSwan 이 앱 함수 몸통을 자기 인터프리터로 돌리므로,
 * 해석되는 함수에서 쓰면 스택에 앱 줄 대신 인터프리터 프레임만 남는다.
 */
object InterpretedCauseWriter {
    /** HotSwan 이 해석한다 — 트레이스 스택에 이 줄이 남지 않는다 */
    fun bump(state: MutableIntState) {
        state.intValue += 1
    }
}

/** app/build.gradle 의 hotSwanCompiler.exclude 에 올린 쪽 — 원래 바이트코드로 돌아 이 줄이 스택에 그대로 남는다 */
object ExcludedCauseWriter {
    fun bump(state: MutableIntState) {
        state.intValue += 1
    }
}
