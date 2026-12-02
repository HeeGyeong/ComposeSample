package com.example.composesample.presentation.example.component.ui.graphics

import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * 다이얼로그 배경 블러 예제의 7~9번 카드(Compose 1.13 `DialogProperties` · `PopupProperties` 블러, #189)가 쓰는 순수 계산.
 * 기기 없이 단위 테스트한다(DialogBlurLabTest). 창에서 값을 읽는 쪽은 DialogBlurPropertiesCards.kt 에 있다.
 */

/** 창 배경 drawable 의 Outline 모양. 플랫폼 DecorView 는 [RoundRect] 일 때만 그 반경을 배경 블러 모서리로 쓴다. */
internal enum class OutlineKind { RoundRect, Path, Empty }

internal object BlurCornerRule {
    /**
     * 배경 블러 모서리 — DecorView.updateBackgroundBlurCorners(android-16.0.0_r1)를 그대로 옮겼다:
     * 원래 배경의 outline 이 MODE_ROUND_RECT(직사각형도 반경 0 인 둥근 사각형)면 그 반경, 그 밖(경로 · 빈 outline)은 0.
     */
    fun blurCornerPx(kind: OutlineKind, radius: Float): Float =
        if (kind == OutlineKind.RoundRect && radius.isFinite()) radius.coerceAtLeast(0f) else 0f

    /**
     * Compose 1.13 이 `windowShape` 로 창 배경에 넘기는 반경 — WindowBackgroundShapeDrawable.getOutline 은
     * Rounded 모양이면 네 모서리 중 **왼쪽 위 x 반경 하나**로 setRoundRect 를 한다. [cornersPx] 순서는 왼쪽 위 · 오른쪽 위 · 오른쪽 아래 · 왼쪽 아래.
     */
    fun composeRoundRectRadius(cornersPx: List<Float>): Float = cornersPx.firstOrNull() ?: 0f

    /** 요청한 네 모서리가 모두 블러 모서리와 같은가(허용 [tolerance] px). 경로 모양(모서리 목록 없음)은 늘 다르다. */
    fun matches(cornersPx: List<Float>, blurCorner: Float, tolerance: Float = 1f): Boolean =
        cornersPx.size == 4 && cornersPx.all { abs(it - blurCorner) <= tolerance }
}

/** 열린 다이얼로그에서 뒤 블러를 어떻게 바꿔 달라고 했나 — 값 · `0.dp` · `Dp.Unspecified`. */
internal enum class BlurRequest(val label: String) {
    Value("값"),
    Zero("0.dp"),
    Unspecified("Unspecified"),
}

internal enum class StickyVerdict(val label: String) {
    AsRequested("요청대로 ✅"),
    Off("꺼짐 ✅"),
    Leftover("이전 값이 남음 ❗"),
    Other("다른 값"),
}

internal object StickyJudge {
    /**
     * 창에 실제로 남은 뒤 블러를 요청과 견준다. Unspecified 는 "블러 없음(기본)" 을 기대하고 쓴 경우를 기준으로 본다 —
     * Dialog 는 Unspecified 면 창을 건드리지 않아 앞서 넣은 플래그 · 반경이 남고, Popup 은 매 갱신마다 플래그를 새로 만들어 풀린다.
     */
    fun judge(request: BlurRequest, requestedPx: Int, flagOn: Boolean, radiusPx: Int): StickyVerdict = when (request) {
        BlurRequest.Value -> if (flagOn && radiusPx == requestedPx) StickyVerdict.AsRequested else StickyVerdict.Other
        BlurRequest.Zero -> if (!flagOn) StickyVerdict.Off else StickyVerdict.Leftover
        BlurRequest.Unspecified -> if (!flagOn) StickyVerdict.Off else StickyVerdict.Leftover
    }

    /** scrim 을 NaN(테마 기본)으로 되돌린 뒤의 dim — 테마 기본값이 아니라 마지막으로 준 값이면 남은 것이다. */
    fun judgeScrim(themeDefault: Float, lastGiven: Float, observed: Float): StickyVerdict = when {
        abs(observed - themeDefault) < 0.005f -> StickyVerdict.AsRequested
        abs(observed - lastGiven) < 0.005f -> StickyVerdict.Leftover
        else -> StickyVerdict.Other
    }
}

internal object ScrimChoice {
    /** 블러가 꺼진 기기(isCrossWindowBlurEnabled = false)에선 dim 을 진하게 — 1.13 Dialog 는 스스로 바꿔 주지 않는다. */
    fun scrimFor(blurEnabled: Boolean, withBlur: Float, withoutBlur: Float): Float = if (blurEnabled) withBlur else withoutBlur
}

/** 창에서 되읽은 값 한 묶음. [blurBehindPx] 는 API 31 미만이면 null(읽을 필드가 없다). */
internal data class WindowReadout(
    val blurBehindPx: Int?,
    val blurFlag: Boolean,
    val dimFlag: Boolean,
    val dimAmount: Float,
    val windowWidth: Int,
    val windowHeight: Int,
    val background: String,
    val outlineKind: OutlineKind,
    val outlineRadius: Float,
) {
    val blurCornerPx: Float get() = BlurCornerRule.blurCornerPx(outlineKind, outlineRadius)
}

internal object ReadoutText {
    fun px(dp: Float, density: Float): Int = (dp * density).roundToInt()

    fun blurBehind(r: WindowReadout): String =
        (r.blurBehindPx?.let { "$it px" } ?: "API 31 미만") + " · FLAG_BLUR_BEHIND " + if (r.blurFlag) "켜짐" else "꺼짐"

    fun dim(r: WindowReadout): String =
        String.format(Locale.US, "%.2f", r.dimAmount) + " · FLAG_DIM_BEHIND " + if (r.dimFlag) "켜짐" else "꺼짐"

    fun size(width: Int, height: Int): String = "${width}×$height px"

    fun corner(r: WindowReadout): String = when (r.outlineKind) {
        OutlineKind.RoundRect -> String.format(Locale.US, "둥근 사각형 %.0f px", r.outlineRadius)
        OutlineKind.Path -> "경로 → 플랫폼은 0(직사각형)"
        OutlineKind.Empty -> "없음"
    }
}
