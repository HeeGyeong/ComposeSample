package com.example.composesample.presentation.example.component.architecture.development.tracing

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.IntState
import androidx.compose.runtime.MutableIntState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp

/**
 * 읽기 비용 프로브(#190) — 다시 그려질 때마다 상태 [states] 를 모두 읽고, 그 읽기에 걸린 시간을 [samples] 에 넣는다.
 * 리컴포지션 추적이 켜지고 범주(androidx.compose)도 켜져 있으면 읽기마다 스택 · 문자열을 남겨 이 시간이 늘어난다.
 * 인터프리터 비용이 섞이지 않도록 이 파일은 HotSwan 에서 제외한다(app/build.gradle).
 * [samples] 는 상태가 아닌 평범한 목록 — 측정 기록이 다시 그리기를 부르지 않게.
 */
@Composable
internal fun ReadCostProbe(trigger: IntState, states: List<MutableIntState>, samples: MutableList<Long>) {
    val start = System.nanoTime()
    var sum = trigger.intValue
    for (state in states) sum += state.intValue
    samples += System.nanoTime() - start
    Text(
        text = "프로브: 상태 ${states.size + 1}개 읽음 · 합 $sum",
        fontSize = 10.sp,
        fontFamily = FontFamily.Monospace,
        color = Color(0xFF455A64)
    )
}
