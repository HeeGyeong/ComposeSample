package com.example.composesample.presentation.example.component.ui.text

import android.annotation.SuppressLint
import android.graphics.Paint
import android.graphics.Typeface
import android.icu.lang.UCharacter
import android.icu.lang.UProperty
import android.os.Build
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.TextPaint
import android.text.style.CharacterStyle
import androidx.annotation.RequiresApi
import androidx.compose.ui.unit.Density
import androidx.text.vertical.EmphasisSpan
import androidx.text.vertical.RubySpan
import androidx.text.vertical.TextOrientation
import androidx.text.vertical.TextOrientationSpan
import androidx.text.vertical.VerticalTextLayout
import androidx.text.vertical.compose.buildVerticalText
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt

/*
 * 세로 쓰기(androidx.text:text-vertical-compose 1.0.0) 실측 — #204.
 * VerticalText 는 배치 결과(열 수 · 열 높이)를 돌려주지 않는다(onTextLayout 이 없다). 그래서 크기는 onSizeChanged 로 재고,
 * 기대값은 라이브러리 1.0.0 소스의 규칙을 플랫폼 Paint 로 다시 계산해 둘을 대조한다.
 *  - 열 폭: 글자는 열 가운데 기준 ±0.5em → 보통 열 하나 = 1em. 권점은 오른쪽에 +0.5em(scale), 루비는 +루비 열 폭
 *    (글자 0.5배 → 0.5em), 가로짜기는 글자 폭이 1em 을 넘으면 열이 1.1em 으로 넓어지고 1.1em 도 넘으면 가로로 눌러 담는다
 *  - 열 높이: 세운 글자는 API 36+ 가 글꼴의 세로 advance(Paint.VERTICAL_TEXT_FLAG), 그 아래는 글자마다 1em 으로 가정한다.
 *    눕힌 글자는 가로 advance(measureText) 그대로. 가로짜기 한 칸은 글꼴 descent − ascent
 */

/** 본문 글자 크기 — 화면 · 기대값 계산이 같은 값을 쓴다 */
const val VT_FONT_SP = 18f

/** 측정 스크립트가 logcat 에서 모으는 태그 */
const val VT_LOG_TAG = "VerticalTextLab"

/** ⑤ 다시 그리는 횟수 */
const val VT_REBUILD_TICKS = 30

/** ① · ④ 문단 — 한글 · 한자 · 라틴 · 숫자 · 세로용 문장부호를 한 문단에 섞었다 */
const val VT_PARAGRAPH =
    "세로쓰기는 오른쪽 열부터 왼쪽으로 흐른다。漢字와 Compose 1.13, 숫자 2026이 한 문단에 섞여도 「괄호」와 쉼표、마침표는 세로 모양으로 바뀐다。"

/** ② 글자 방향 비교 문장 — 한글(세움) · 라틴 · 숫자 · 물음표(Mixed 에서 눕힘) */
const val VT_ORIENTATION_SAMPLE = "세로 Text 12?"

/** 글자 하나가 열 안에서 서는지 눕는지 — 라이브러리 내부 ResolvedOrientation 의 Upright · Rotate */
enum class GlyphTurn { Upright, Rotate }

/** 같은 방향 글자가 이어진 덩어리 [start, end) */
data class TurnRun(val start: Int, val end: Int, val turn: GlyphTurn)

/** 이어진 같은 방향 글자를 한 덩어리로 묶는다 — 라이브러리 forOrientationNoSpans 와 같은 묶음(코드 포인트 단위) */
fun splitTurnRuns(text: CharSequence, turnOf: (Int) -> GlyphTurn): List<TurnRun> {
    val runs = mutableListOf<TurnRun>()
    var runStart = 0
    var runTurn: GlyphTurn? = null
    var i = 0
    while (i < text.length) {
        val cp = Character.codePointAt(text, i)
        val turn = turnOf(cp)
        if (runTurn != null && turn != runTurn) {
            runs += TurnRun(runStart, i, runTurn)
            runStart = i
        }
        runTurn = turn
        i += Character.charCount(cp)
    }
    if (runTurn != null) runs += TurnRun(runStart, text.length, runTurn)
    return runs
}

/** API 24~28 의 Mixed 판정에서 세우는 블록 — 라이브러리 1.0.0 Orientations.kt 의 목록을 그대로 옮겼다(한글 블록은 없다) */
private val UPRIGHT_BLOCKS_BELOW_Q = setOf(
    Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS,
    Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS_EXTENSION_A,
    Character.UnicodeBlock.CJK_COMPATIBILITY_IDEOGRAPHS,
    Character.UnicodeBlock.HIRAGANA,
    Character.UnicodeBlock.KATAKANA,
    Character.UnicodeBlock.CJK_SYMBOLS_AND_PUNCTUATION,
    Character.UnicodeBlock.HALFWIDTH_AND_FULLWIDTH_FORMS,
    Character.UnicodeBlock.GENERAL_PUNCTUATION,
)

/** API 24~28 의 Mixed 판정 — 목록에 있는 블록만 세우고 나머지(한글 포함)는 눕힌다 */
fun turnBelowQ(cp: Int): GlyphTurn =
    if (Character.UnicodeBlock.of(cp)?.let { it in UPRIGHT_BLOCKS_BELOW_Q } == true) GlyphTurn.Upright else GlyphTurn.Rotate

/** API 29+ 의 Mixed 판정 — 유니코드 Vertical_Orientation 이 R 이면 눕히고 나머지(U · Tu · Tr)는 세운다 */
@RequiresApi(Build.VERSION_CODES.Q)
fun turnUnicode(cp: Int): GlyphTurn =
    if (UCharacter.getIntPropertyValue(cp, UProperty.VERTICAL_ORIENTATION) == UCharacter.VerticalOrientation.ROTATED) {
        GlyphTurn.Rotate
    } else {
        GlyphTurn.Upright
    }

/** 이 기기의 Mixed 판정(라이브러리와 같은 API 갈림) */
fun mixedTurn(cp: Int): GlyphTurn =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) turnUnicode(cp) else turnBelowQ(cp)

/** 두 판정이 갈리는 코드 포인트 수 — 이 기기에서는 서지만 API 28 이하 목록으로는 눕는 글자 등 */
fun countTurnDiff(text: CharSequence, a: (Int) -> GlyphTurn, b: (Int) -> GlyphTurn): Int {
    var count = 0
    var i = 0
    while (i < text.length) {
        val cp = Character.codePointAt(text, i)
        if (a(cp) != b(cp)) count++
        i += Character.charCount(cp)
    }
    return count
}

/** API 36 미만 세운 글자 높이 — 폭이 0 이 아닌 글자 수 × 1em(라이브러리 measureTextVertical 백포트의 가정) */
fun uprightHeightBelowBaklava(widths: FloatArray, em: Float): Float = widths.count { it > 0f } * em

/** 방향 덩어리마다 높이를 더한 열 하나의 높이 */
fun columnHeightOf(runs: List<TurnRun>, upright: (Int, Int) -> Float, rotated: (Int, Int) -> Float): Float =
    runs.fold(0f) { acc, run ->
        acc + if (run.turn == GlyphTurn.Upright) upright(run.start, run.end) else rotated(run.start, run.end)
    }

/** 가로짜기 칸 — 열 폭(em 배수) · 가로 눌림 비율 · 눌리기 전 글자 폭(em 배수) */
data class TcyFit(val widthEm: Float, val scaleX: Float, val textEm: Float)

/** 가로짜기 맞춤(라이브러리 TateChuYokoLayoutRun) — 1em 이하면 그대로, 1.1em 까지는 열만 1.1em, 그 위는 1.1em 에 눌러 담는다 */
fun tcyFit(textWidth: Float, em: Float): TcyFit {
    val textEm = textWidth / em
    return when {
        textWidth <= em -> TcyFit(1f, 1f, textEm)
        textWidth <= em * 1.1f -> TcyFit(1.1f, 1f, textEm)
        else -> TcyFit(1.1f, 1.1f * em / textWidth, textEm)
    }
}

/** ③ 열 폭을 바꾸는 장식 — note 는 화면에 그리는 글자 */
enum class WidthCase(val label: String, val note: String) {
    Plain("보통", "세로"),
    Tcy2("가로짜기 2자", "12월"),
    Tcy4("가로짜기 4자", "2026년"),
    Ruby("루비", "漢字(한자)"),
    EmphasisHangul("권점 · 한글", "세로"),
    EmphasisLatin("권점 · 눕힌 라틴", "Text"),
    EmphasisUpright("권점 · 세운 라틴", "Text"),
}

/** ③ 장식별 세로 글 — buildVerticalText 의 Density 오버로드(컴포저블 밖에서 만든다) */
fun widthCaseText(case: WidthCase, density: Density): Spanned = buildVerticalText(density) {
    when (case) {
        WidthCase.Plain -> text("세로")
        WidthCase.Tcy2 -> { combineUpright("12"); text("월") }
        WidthCase.Tcy4 -> { combineUpright("2026"); text("년") }
        WidthCase.Ruby -> withRuby("한자") { text("漢字") }
        WidthCase.EmphasisHangul -> withEmphasis { text("세로") }
        WidthCase.EmphasisLatin -> withEmphasis { text("Text") }
        WidthCase.EmphasisUpright -> withEmphasis { upright("Text") }
    }
}

/** 장식별 기대 열 폭(em 배수) — 가로짜기는 [tcy] 로 계산한 값을 받는다 */
fun expectedWidthEm(case: WidthCase, tcy: TcyFit?): Float = when (case) {
    WidthCase.Plain -> 1f
    // 눕힌 덩어리(RotateLayoutRun)는 권점 폭을 더하지도, 그리지도 않는다(1.0.0 소스 'TODO: Draw Emphasis for rotated text')
    WidthCase.EmphasisLatin -> 1f
    WidthCase.Tcy2, WidthCase.Tcy4 -> maxOf(1f, requireNotNull(tcy) { "가로짜기는 tcy 가 필요하다" }.widthEm)
    // 루비 열 = 루비 글자(0.5배)의 열 폭 0.5em 이 본문 오른쪽에 붙는다
    WidthCase.Ruby -> 1f + RubySpan.DEFAULT_TEXT_SCALE
    // 권점 = 글자 크기 × scale(0.5) 이 오른쪽에 붙는다
    WidthCase.EmphasisHangul, WidthCase.EmphasisUpright -> 1f + EmphasisSpan.DEFAULT_SCALE
}

/** ⑤ 같은 글을 매 프레임 다시 그릴 때 넘기는 방식 */
enum class RebuildCase(val label: String, val code: String) {
    Remembered("기억한 Spanned", "remember { buildVerticalText { … } }"),
    Rebuilt("매번 새로 만든 Spanned", "buildVerticalText { … } // remember 없음"),
    CopiedSpans("새 문자열 · 같은 span", "SpannableString(remembered) // 매번 새 객체"),
    IntrinsicQuery("기억한 Spanned + 고유 높이 질의", "Modifier.layout { maxIntrinsicHeight(); measure() }"),
}

/** 측정(창) 수와 그중 배치를 새로 만든 수 */
data class RebuildCount(val measures: Int, val builds: Int)

/**
 * 기대 횟수 — 두 단계에서 거른다.
 *  1) 호출: VerticalText(1.0.0 바이트코드)는 호출 쪽 `$changed` 에 text 의 불안정 비트가 없으면 Composer.changed(= equals)로
 *     비교한다. 이 앱의 호출 지점은 CharSequence · SpannableString 어느 타입 식으로 넘겨도 그 비트를 주지 않았다($changed 384)
 *     → equals 로 같으면 호출째 건너뛴다.
 *  2) 측정: 다시 재게 되면 캐시(VerticalTextLayoutCache)가 직전 입력과 equals 로 비교한다.
 * Spanned 의 equals 는 span 을 equals 로 비교하는데 RubySpan · 스타일 span 은 equals 를 재정의하지 않아 새 객체면 다르다.
 * 고유 높이 질의는 높이 무한으로 같은 캐시를 써서, 다음 실제 측정과 서로를 밀어낸다(1.0.0 소스 TODO b/571750156).
 */
fun expectedRebuild(case: RebuildCase, ticks: Int): RebuildCount = when (case) {
    RebuildCase.Remembered -> RebuildCount(0, 0)
    RebuildCase.Rebuilt -> RebuildCount(ticks, ticks)
    // 새 문자열이어도 span 객체가 같아 equals 로 같다 → VerticalText 호출째 건너뛴다(측정도 없다)
    RebuildCase.CopiedSpans -> RebuildCount(0, 0)
    RebuildCase.IntrinsicQuery -> RebuildCount(2 * ticks, 2 * ticks)
}

/**
 * 배치를 새로 만들었는지 세는 탐침. 라이브러리는 배치를 만들 때 글자 묶음마다 span 의 updateDrawState 를 부른다
 * (캐시 적중이면 부르지 않는다). 측정 창 안에서 [ProbeSpan] 이 한 번이라도 불리면 그 창을 '새 배치'로 센다.
 * 그리기도 updateDrawState 를 부르므로 창 밖 호출은 버린다. 메인 스레드에서만 쓴다.
 */
class RelayoutProbe {
    var measures = 0
        private set
    var builds = 0
        private set
    private var inWindow = false
    private var touched = false

    fun onSpanTouched() {
        if (inWindow) touched = true
    }

    fun <T> window(block: () -> T): T {
        inWindow = true
        touched = false
        try {
            return block()
        } finally {
            inWindow = false
            measures++
            if (touched) builds++
        }
    }

    fun reset() {
        measures = 0
        builds = 0
    }

    fun snapshot() = RebuildCount(measures, builds)
}

/** 그리기에 아무 영향 없는 span — 불릴 때마다 탐침에 알린다 */
class ProbeSpan(private val probe: RelayoutProbe) : CharacterStyle() {
    override fun updateDrawState(tp: TextPaint) = probe.onSpanTouched()
}

/** ⑤ 다시 그릴 글 — 루비(RubySpan) + 전체를 덮는 탐침 span */
fun rebuildText(density: Density, probe: RelayoutProbe): Spanned =
    SpannableStringBuilder(buildVerticalText(density) { text("세로 "); withRuby("한자") { text("漢字") } }).apply {
        setSpan(ProbeSpan(probe), 0, length, Spanned.SPAN_INCLUSIVE_EXCLUSIVE)
    }

/** API 28 이하 재현 — 블록 목록으로 눕는 덩어리를 Sideways span 으로 감싼다(이 기기에서도 그 모양으로 그려진다) */
fun simulateBelowQ(text: String): Spanned = SpannableStringBuilder(text).apply {
    splitTurnRuns(text, ::turnBelowQ).filter { it.turn == GlyphTurn.Rotate }.forEach { run ->
        setSpan(TextOrientationSpan.Sideways(), run.start, run.end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
    }
}

/** 잰 px 이 기대값(라이브러리처럼 올림)과 1px 안에서 같은지 */
fun pxMatches(measured: Int, expected: Float): Boolean = abs(measured - ceil(expected)) <= 1f

/** 보통 열만 있을 때 폭 ÷ 1em = 열 수 */
fun columnsFromWidth(widthPx: Int, em: Float): Int = if (em <= 0f) 0 else (widthPx / em).roundToInt()

/** logcat 한 줄 — card · key · 잰 값 · 기대값 · 일치 · API */
fun vtProbeLine(card: String, key: String, measured: Int, expected: Float): String =
    "card=$card key=$key measured=$measured expected=${ceil(expected).toInt()} ok=${pxMatches(measured, expected)} " +
        "sdk=${Build.VERSION.SDK_INT}"

/**
 * 플랫폼 Paint 로 라이브러리 규칙을 다시 계산한다. VerticalText 의 기본 글꼴(Typeface.DEFAULT)과 같은 크기를 쓴다.
 * 공개 API 만 쓴다 — VerticalTextLayout 의 columnWidth · getLineWidth 등은 1.0.0 에서 @RestrictTo 다.
 */
class VerticalMetrics(val em: Float, private val typeface: Typeface = Typeface.DEFAULT) {
    private val paint = newPaint(em)

    private fun newPaint(size: Float) = TextPaint().apply {
        textSize = size
        typeface = this@VerticalMetrics.typeface
    }

    /** 눕힌 글자 높이 = 가로 advance */
    fun rotated(text: CharSequence, start: Int, end: Int): Float = paint.measureText(text, start, end)

    /** 세운 글자 높이 — API 36+ 는 글꼴 세로 advance, 그 아래는 글자마다 1em */
    fun upright(text: CharSequence, start: Int, end: Int): Float =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
            uprightVertical(paint, text, start, end)
        } else {
            val widths = FloatArray(end - start)
            paint.getTextWidths(text, start, end, widths)
            uprightHeightBelowBaklava(widths, em)
        }

    /** 가로짜기 한 칸 높이 = descent − ascent — API 34+ 는 그 글자들의 글꼴 메트릭, 그 아래는 Paint 기본 메트릭 */
    fun tcyHeight(text: CharSequence, start: Int, end: Int): Float {
        val fm = Paint.FontMetricsInt()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            paint.getFontMetricsInt(text, start, end - start, start, end - start, false, fm)
        } else {
            paint.getFontMetricsInt(fm)
        }
        return (fm.descent - fm.ascent).toFloat()
    }

    fun tcyFitOf(text: CharSequence, start: Int, end: Int): TcyFit = tcyFit(paint.measureText(text, start, end), em)

    /** 열 하나에 다 들어갈 때의 높이 */
    fun columnHeight(text: CharSequence, orientation: TextOrientation): Float = when (orientation) {
        TextOrientation.Upright -> upright(text, 0, text.length)
        TextOrientation.Sideways -> rotated(text, 0, text.length)
        else -> columnHeightOf(splitTurnRuns(text, ::mixedTurn), { s, e -> upright(text, s, e) }, { s, e -> rotated(text, s, e) })
    }

    /** ③ 장식별 기대 높이 */
    fun widthCaseHeight(case: WidthCase): Float = when (case) {
        WidthCase.Plain, WidthCase.EmphasisHangul -> upright("세로", 0, 2)
        WidthCase.Tcy2 -> tcyHeight("12", 0, 2) + upright("월", 0, 1)
        WidthCase.Tcy4 -> tcyHeight("2026", 0, 4) + upright("년", 0, 1)
        // 루비 덩어리 높이 = max(본문, 루비 글(0.5배 크기))
        WidthCase.Ruby -> maxOf(upright("漢字", 0, 2), VerticalMetrics(em * RubySpan.DEFAULT_TEXT_SCALE, typeface).upright("한자", 0, 2))
        WidthCase.EmphasisLatin -> rotated("Text", 0, 4)
        WidthCase.EmphasisUpright -> upright("Text", 0, 4)
    }

    fun widthCaseTcy(case: WidthCase): TcyFit? = when (case) {
        WidthCase.Tcy2 -> tcyFitOf("12", 0, 2)
        WidthCase.Tcy4 -> tcyFitOf("2026", 0, 4)
        else -> null
    }

    /** 라이브러리 공개 API(VerticalTextLayout)가 그 높이에서 만드는 열 수 — VerticalText 와 같은 새 TextPaint */
    fun layoutColumns(text: CharSequence, heightPx: Float, orientation: TextOrientation = TextOrientation.Mixed): Int =
        VerticalTextLayout(text, 0, text.length, newPaint(em), heightPx, orientation).lineCount
}

/** API 36 세로 advance — 라이브러리 withVerticalFlag 와 같이 플래그를 잠깐 켜고 잰다 */
// lint 의 Paint 플래그 목록(@PaintFlag)에 API 36 의 VERTICAL_TEXT_FLAG 가 없어 WrongConstant 오탐 — 플랫폼 공개 플래그이고
// 에뮬(API 36) 실측 열 높이가 라이브러리 결과와 일치했다
@SuppressLint("WrongConstant")
@RequiresApi(Build.VERSION_CODES.BAKLAVA)
private fun uprightVertical(paint: Paint, text: CharSequence, start: Int, end: Int): Float {
    val old = paint.flags
    paint.flags = old or Paint.VERTICAL_TEXT_FLAG
    try {
        return paint.measureText(text, start, end)
    } finally {
        paint.flags = old
    }
}
