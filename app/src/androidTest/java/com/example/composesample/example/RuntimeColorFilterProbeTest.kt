package com.example.composesample.example

import android.os.Build
import androidx.test.filters.SdkSuppress
import com.example.composesample.presentation.example.component.ui.shader.ColorGradeMath
import com.example.composesample.presentation.example.component.ui.shader.PixelMath
import com.example.composesample.presentation.example.component.ui.shader.RuntimeColorFilterApi36
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * AGSL 예제의 RuntimeColorFilter 카드(#180)가 기대는 플랫폼 동작 — 소프트웨어 Canvas(비트맵)에 그려 픽셀로 확인한다. API 36 이상에서만 돈다.
 * given : 원문 그레이딩 셰이더 · 'rgb 를 불투명으로' 셰이더를 건 RuntimeColorFilter
 * when : 흰색을 알파만 바꿔 칠하기 / 유니폼만 바꾸기 · 같은 객체 다시 넣기 · null 뒤 다시 넣기 · 새 Paint
 * then : 입력은 프리멀티플라이드이고, 같은 Paint 에 같은 필터를 둔 채로는 유니폼을 바꿔도 옛 값으로 그린다(android-16.0.0_r1 Paint 캐시)
 *
 * 앞으로 플랫폼이 이 캐시를 고치면 두 번째 테스트가 깨진다 — 그때는 ④ 카드 문구와 가이드를 함께 고친다.
 * 화면(하드웨어 렌더링) 일곱 칸 대조는 카드의 버튼으로 잰다(PixelCopy — 가이드에 결과).
 * API 36 미만 기기에서는 러너가 @SdkSuppress 로 클래스를 건너뛴다(lint UseSdkSuppress — 테스트에는 @RequiresApi 대신).
 */
@SdkSuppress(minSdkVersion = Build.VERSION_CODES.BAKLAVA)
class RuntimeColorFilterProbeTest {

    private val gray = RuntimeColorFilterApi36.GRAY
    private val pink = ColorGradeMath.applyToOpaque(RuntimeColorFilterApi36.GRAY, 1f)

    @Test
    fun inColor_is_premultiplied() {
        val rows = RuntimeColorFilterApi36.premultipliedProbe()
        assertEquals(listOf(255, 128, 64), rows.map { it.alpha8 })
        rows.forEach { row ->
            val red = (row.observed ushr 16) and 0xFF
            assertTrue("a=${row.alpha8} → $red", kotlin.math.abs(red - row.alpha8) <= 1)
        }
    }

    @Test
    fun same_paint_keeps_old_uniform_until_reassigned_through_null() {
        val steps = RuntimeColorFilterApi36.reassignProbe()
        val observed = steps.map { it.observed }
        fun near(a: Int, b: Int) = PixelMath.distance(a, b) <= 2
        assertTrue("① 0 으로 붙여 칠하기 = 회색", near(observed[0], gray))
        assertTrue("② 값만 1 로 = 옛 값(회색)", near(observed[1], gray))
        assertTrue("③ 같은 객체 다시 넣기 = 옛 값(회색)", near(observed[2], gray))
        assertTrue("④ null 뒤 다시 넣기 = 새 값", near(observed[3], pink))
        assertTrue("⑤ 새 Paint = 새 값", near(observed[4], pink))
        assertTrue("⑥ 값을 0 으로 되돌려도 ④ 의 Paint 는 옛 값(분홍)", near(observed[5], pink))
    }

    @Test
    fun software_canvas_matches_cpu_mirror() {
        val pattern = RuntimeColorFilterApi36.testPattern(240, 100)
        val check = RuntimeColorFilterApi36.softwareVsMirror(pattern, 1f)
        assertEquals(240 * 100, check.pixels)
        assertTrue("가장 큰 채널 차이 ${check.maxDistance}", check.maxDistance <= 2)
    }
}
