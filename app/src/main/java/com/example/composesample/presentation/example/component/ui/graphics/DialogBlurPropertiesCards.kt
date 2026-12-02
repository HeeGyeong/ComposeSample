package com.example.composesample.presentation.example.component.ui.graphics

import android.content.Context
import android.graphics.Outline as AndroidOutline
import android.graphics.Rect
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.view.View
import android.view.Window
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.isCrossWindowBlurEnabled
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.example.composesample.util.boldMarkup
import com.example.composesample.util.component.ValueSlider
import kotlinx.coroutines.delay
import java.util.Locale

/**
 * 다이얼로그 배경 블러 예제의 Compose 1.13 카드(#189) — `DialogProperties`(blurBehindRadius · backgroundBlurRadius ·
 * scrimAlpha · windowShape) · `PopupProperties`(blurBehindRadius · scrimAlpha) · `WindowInfo.isCrossWindowBlurEnabled`.
 * 3번 카드가 `DialogWindowProvider` 로 창을 꺼내 손으로 걸던 것을 선언으로 옮기고, 열린 창에서 값을 되읽어 1.13 구현이
 * 실제로 남기는 것을 보여 준다. 출처 · 실측은 같은 폴더 exampleGuide.kt 의 "Dialog Background Blur" 절.
 */

// ==================== 7. 선언하기 ====================

/** windowShape 후보 — 카드 모양은 늘 같은 모양으로 그려, 블러 모서리가 카드와 어긋나는지 눈으로 본다. */
private enum class ShapeChoice(val label: String, val windowShape: Shape?, val cardShape: Shape) {
    None("null", null, RoundedCornerShape(24.dp)),
    Round("둥근 24dp", RoundedCornerShape(24.dp), RoundedCornerShape(24.dp)),
    TopLeftSquare(
        "왼쪽 위만 0",
        RoundedCornerShape(topStart = 0.dp, topEnd = 32.dp, bottomEnd = 32.dp, bottomStart = 32.dp),
        RoundedCornerShape(topStart = 0.dp, topEnd = 32.dp, bottomEnd = 32.dp, bottomStart = 32.dp),
    ),
    Cut("컷 24dp", CutCornerShape(24.dp), CutCornerShape(24.dp)),
}

@Composable
internal fun DialogPropertiesCard() {
    var behindDp by remember { mutableFloatStateOf(12f) }
    var backgroundDp by remember { mutableFloatStateOf(30f) }
    var scrim by remember { mutableFloatStateOf(0.3f) }
    var shape by remember { mutableStateOf(ShapeChoice.Round) }
    var platformWidth by remember { mutableStateOf(true) }
    // 아래 두 값은 열린 다이얼로그 안에서 바꾼다 — 바뀌면 이 카드가 다시 그려지고 Dialog 의 SideEffect 가 창을 갱신한다
    var behindRequest by remember { mutableStateOf(BlurRequest.Value) }
    var scrimNaN by remember { mutableStateOf(false) }
    var open by remember { mutableStateOf(false) }
    val density = LocalDensity.current.density

    DbpCard("7. Compose 1.13 — DialogProperties 로 선언하기") {
        DbpBody(
            "1.13 부터 3번 카드의 일을 `DialogProperties` 네 인자로 선언한다. 창을 꺼내는 캐스팅도, 플래그도 없다. " +
                "**단위는 dp** 다(3번 카드 슬라이더는 px) — 이 기기에서 12.dp 는 ${ReadoutText.px(12f, density)} px."
        )
        DbpCode(
            "Dialog(\n" +
                "    onDismissRequest = { open = false },\n" +
                "    properties = DialogProperties(\n" +
                "        blurBehindRadius = 12.dp,        // 뒤 화면 전체\n" +
                "        backgroundBlurRadius = 30.dp,    // 창 영역 안\n" +
                "        scrimAlpha = 0.3f,               // dim\n" +
                "        windowShape = RoundedCornerShape(24.dp), // 배경 블러 모서리\n" +
                "    ),\n" +
                ") { … }"
        )
        DbpSlider("뒤 블러", behindDp, 0f..40f, "%.0f dp") { behindDp = it }
        DbpSlider("배경 블러", backgroundDp, 0f..60f, "%.0f dp") { backgroundDp = it }
        DbpSlider("scrim", scrim, 0f..1f, "%.2f") { scrim = it }
        DbpChoiceRow("windowShape", ShapeChoice.entries, shape, { it.label }) { shape = it }
        DbpChoiceRow(
            "usePlatformDefaultWidth",
            listOf(true, false),
            platformWidth,
            { if (it) "true(기본)" else "false" },
        ) { platformWidth = it }
        Spacer(modifier = Modifier.height(6.dp))
        DbpButton("다이얼로그 열기", Color(0xFF3949AB)) {
            behindRequest = BlurRequest.Value
            scrimNaN = false
            open = true
        }

        if (open) {
            val properties = DialogProperties(
                usePlatformDefaultWidth = platformWidth,
                blurBehindRadius = when (behindRequest) {
                    BlurRequest.Value -> behindDp.dp
                    BlurRequest.Zero -> 0.dp
                    BlurRequest.Unspecified -> Dp.Unspecified
                },
                backgroundBlurRadius = backgroundDp.dp,
                scrimAlpha = if (scrimNaN) Float.NaN else scrim,
                windowShape = shape.windowShape,
            )
            LabDialog(
                properties = properties,
                shape = shape,
                requestedBehindPx = ReadoutText.px(behindDp, density),
                behindRequest = behindRequest,
                onBehindRequest = { behindRequest = it },
                scrimNaN = scrimNaN,
                onScrimNaN = { scrimNaN = it },
                lastScrim = scrim,
                onDismiss = { open = false },
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        DbpBody(
            "다이얼로그 안의 숫자는 **열린 창에서 250ms 마다 되읽은 값**이다(`window.attributes` · 창 배경 drawable 의 Outline). " +
                "안에서 '뒤 블러 요청'과 'scrim' 을 바꿔 보면 1.13 이 창에 무엇을 남기는지 보인다."
        )
        Spacer(modifier = Modifier.height(8.dp))
        DbpTable(
            "실측(조작)" to "창에 남은 값 / 화면 — Pixel 8 API 36 에뮬(420dpi), 선명도는 캡처의 가장자리 세기",
            "기본(12 · 30dp · 0.3 · 둥근 24dp)" to "32px · FLAG_BLUR_BEHIND · dim 0.30 · 모서리 63px = 카드, 다이얼로그 밖 선명도 15.1 → 1.1",
            "안에서 Unspecified" to "**32px · 플래그 그대로** — 화면도 1.1 그대로(이전 값이 남음)",
            "안에서 0.dp" to "플래그 내려감 — 12.3(dim 0.3 만)",
            "scrimAlpha NaN" to "**dim 0.30 그대로** — 테마 기본 0.60 으로 안 돌아감",
            "왼쪽 위만 0" to "블러 모서리 0px ↔ 카드 0 · 84 · 84 · 84px — 나머지 세 모서리 밖이 네모로 흐려짐",
            "컷 24dp" to "outline 이 경로 → 블러는 직사각형, 잘린 삼각형까지 흐려짐",
            "usePlatformDefaultWidth false" to "창 1080 × 1083 ↔ 카드 788 × 1083 — 화면 폭 띠가 흐려짐(띠 2.2 · 창 밖 8.8)",
            "windowShape null" to "창 배경 #00000000(완전 투명)인데도 배경 블러가 걸림(띠 2.1)",
        )
    }
}

@Composable
private fun LabDialog(
    properties: DialogProperties,
    shape: ShapeChoice,
    requestedBehindPx: Int,
    behindRequest: BlurRequest,
    onBehindRequest: (BlurRequest) -> Unit,
    scrimNaN: Boolean,
    onScrimNaN: (Boolean) -> Unit,
    lastScrim: Float,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss, properties = properties) {
        val view = LocalView.current
        val window = (view.parent as? DialogWindowProvider)?.window
        val blurOn = LocalWindowInfo.current.isCrossWindowBlurEnabled
        val themeDim = remember(window) { window?.context?.themeDimAmount() ?: Float.NaN }
        var cardSize by remember { mutableStateOf(IntSize.Zero) }
        val readout = rememberWindowReadout { window?.readout() }
        val density = LocalDensity.current
        val layoutDirection = LocalLayoutDirection.current
        val requested = remember(shape, cardSize, density, layoutDirection) {
            requestedCorners(shape.cardShape, cardSize, density, layoutDirection)
        }

        Column(
            modifier = Modifier
                .width(300.dp)
                .onSizeChanged { cardSize = it }
                .clip(shape.cardShape)
                .background(Color(0x99FFFFFF))
                .padding(18.dp)
        ) {
            Text(text = "DialogProperties 로 연 창", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1A237E))
            Spacer(modifier = Modifier.height(6.dp))
            DbpResult("블러 켜짐", if (blurOn) "true" else "false — 아래 값이 들어가도 그림은 없다")
            if (readout == null) {
                DbpResult("창", "읽는 중…")
            } else {
                DbpResult("창 / 카드", ReadoutText.size(readout.windowWidth, readout.windowHeight) + " / " +
                    ReadoutText.size(cardSize.width, cardSize.height))
                val verdict = readout.blurBehindPx?.let {
                    StickyJudge.judge(behindRequest, requestedBehindPx, readout.blurFlag, it).label
                } ?: "-"
                DbpResult("뒤 블러", ReadoutText.blurBehind(readout) + " → $verdict")
                val scrimVerdict = if (scrimNaN && !themeDim.isNaN()) {
                    " → " + StickyJudge.judgeScrim(themeDim, lastScrim, readout.dimAmount).label
                } else {
                    ""
                }
                DbpResult("dim", ReadoutText.dim(readout) + scrimVerdict)
                DbpResult("테마 기본 dim", if (themeDim.isNaN()) "-" else String.format(Locale.US, "%.2f", themeDim))
                DbpResult("창 배경", readout.background)
                DbpResult("블러 모서리", ReadoutText.corner(readout))
                val cornerText = requested?.joinToString(" · ", postfix = " px") { String.format(Locale.US, "%.0f", it) }
                    ?: "경로(자른 모서리)"
                // 모서리 반경이 같아도 창이 카드보다 크면(usePlatformDefaultWidth = false) 블러 모서리는 화면 가장자리에 생긴다
                val sameBox = readout.windowWidth == cardSize.width && readout.windowHeight == cardSize.height
                val cornerMatch = requested != null && BlurCornerRule.matches(requested, readout.blurCornerPx)
                DbpResult(
                    "카드 모서리",
                    cornerText + when {
                        !sameBox -> " ≠ 블러(창이 카드보다 큼)"
                        cornerMatch -> " ✅"
                        else -> " ≠ 블러"
                    }
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            DbpChoiceRow("뒤 블러 요청", BlurRequest.entries, behindRequest, { it.label }, onBehindRequest)
            DbpChoiceRow("scrimAlpha", listOf(false, true), scrimNaN, { if (it) "NaN" else "값" }, onScrimNaN)
            Spacer(modifier = Modifier.height(6.dp))
            DbpButton("닫기", Color(0xFF546E7A)) { onDismiss() }
        }
    }
}

// ==================== 8. 블러가 꺼진 기기 ====================

private enum class ScrimMode(val label: String) { Fixed("scrim 0.1 고정"), Adaptive("블러 여부로 고름") }

@Composable
internal fun BlurDisabledCard() {
    // 1.13 — 상태로 읽히는 값이라 시스템이 켜고 끄면 이 카드가 다시 그려진다(2번 카드는 리스너를 손으로 달았다)
    val blurOn = LocalWindowInfo.current.isCrossWindowBlurEnabled
    var mode by remember { mutableStateOf<ScrimMode?>(null) }

    DbpCard("8. 블러가 꺼진 기기에서 1.13 은 무엇을 하나") {
        DbpBody(
            "1.13 Dialog 는 API 31 이상이면 반경 · 플래그를 **그냥 넣는다** — isCrossWindowBlurEnabled 는 보지 않고, " +
                "꺼져 있어도 scrim 을 대신 진하게 하지 않는다(ui 1.13.0 AndroidDialog updateParameters). " +
                "꺼진 기기에서는 플랫폼이 블러를 그리지 않으니 **블러를 믿고 옅게 준 scrim 만 남는다.**"
        )
        Spacer(modifier = Modifier.height(8.dp))
        DbpResult("isCrossWindowBlurEnabled", if (blurOn) "true(켜짐)" else "false(꺼짐)")
        DbpCaption("`LocalWindowInfo.current.isCrossWindowBlurEnabled` — 1.13 확장 속성. API 31 미만은 늘 false.")
        DbpCode(
            "val blurOn = LocalWindowInfo.current.isCrossWindowBlurEnabled\n" +
                "DialogProperties(\n" +
                "    blurBehindRadius = 16.dp,\n" +
                "    scrimAlpha = if (blurOn) 0.1f else 0.6f, // 꺼지면 dim 으로 대신\n" +
                ")"
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ScrimMode.entries.forEach { m ->
                DbpButton(m.label, if (m == ScrimMode.Fixed) Color(0xFF6D4C41) else Color(0xFF00897B)) { mode = m }
            }
        }
        mode?.let { m ->
            val scrim = if (m == ScrimMode.Fixed) 0.1f else ScrimChoice.scrimFor(blurOn, withBlur = 0.1f, withoutBlur = 0.6f)
            ScrimDialog(mode = m, scrim = scrim, onDismiss = { mode = null })
        }
        Spacer(modifier = Modifier.height(8.dp))
        DbpCaption(
            "에뮬레이터에서는 `adb shell settings put global disable_window_blurs 1` 로 끄고 `0` 으로 켠다 " +
                "(API 36 셸에서 `wm disable-blur 1` 은 SecurityException). 다이얼로그를 연 채로 바꿔도 '블러 여부로 고름' 은 " +
                "scrim 이 따라 바뀐다 — 이 카드가 다시 그려지면 Dialog 의 SideEffect 가 창 dim 을 다시 넣는다."
        )
        Spacer(modifier = Modifier.height(8.dp))
        DbpTable(
            "실측(블러 끔)" to "창에 남은 값 / 화면 — Pixel 8 API 36 에뮬",
            "scrim 0.1 고정" to "**42px · FLAG_BLUR_BEHIND 가 그대로 들어감**, dim 0.10 — 뒤가 선명(6.97 → 6.67), 밝기 229 → 206 만",
            "블러 여부로 고름" to "같은 42px · 플래그, dim 0.60 — 밝기 229 → 92 로 내용이 뒤로 물러남",
            "연 채로 블러 켜기" to "dim 0.60 → 0.10 으로 따라 바뀌고 블러가 나타남(선명도 1.0)",
        )
    }
}

@Composable
private fun ScrimDialog(mode: ScrimMode, scrim: Float, onDismiss: () -> Unit) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            blurBehindRadius = 16.dp,
            scrimAlpha = scrim,
            windowShape = RoundedCornerShape(24.dp),
        ),
    ) {
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        val blurOn = LocalWindowInfo.current.isCrossWindowBlurEnabled
        val readout = rememberWindowReadout { window?.readout() }
        Column(
            modifier = Modifier
                .width(280.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Color.White)
                .padding(18.dp)
        ) {
            Text(text = mode.label, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF212121))
            Spacer(modifier = Modifier.height(6.dp))
            DbpResult("블러 켜짐", if (blurOn) "true" else "false")
            DbpResult("준 scrim", String.format(Locale.US, "%.2f", scrim))
            readout?.let {
                DbpResult("뒤 블러", ReadoutText.blurBehind(it))
                DbpResult("dim", ReadoutText.dim(it))
            }
            Spacer(modifier = Modifier.height(8.dp))
            DbpButton("닫기", Color(0xFF546E7A)) { onDismiss() }
        }
    }
}

// ==================== 9. 옮길 때 걸리는 것 ====================

@Composable
internal fun MigrationPitfallCard() {
    var popupOpen by remember { mutableStateOf(false) }
    var popupRequest by remember { mutableStateOf(BlurRequest.Value) }
    var popupScrimNaN by remember { mutableStateOf(false) }

    DbpCard("9. 손으로 걸던 코드를 선언으로 옮길 때") {
        DbpPitfall(
            "Unspecified 는 '끄기' 가 아니라 '안 건드림'",
            "Dialog 는 `Dp.Unspecified` · `Float.NaN` 이면 창을 건드리지 않는다. 열린 다이얼로그에서 값 → Unspecified 로 바꾸면 " +
                "앞서 넣은 반경 · 플래그 · dim 이 **그대로 남는다**(7번 카드 안에서 바꿔 보면 '이전 값이 남음'). 끄려면 `0.dp`, dim 은 `0f` 를 명시한다."
        )
        DbpPitfall(
            "Popup 은 반대로 풀린다",
            "Popup 은 갱신마다 플래그를 properties 에서 새로 만든다(ui 1.13.0 AndroidPopup updateParameters). 아래 Popup 에서 " +
                "Unspecified 로 바꾸면 FLAG_BLUR_BEHIND 가 내려가 블러가 풀리고(선명도 1.1 → 10.6), scrimAlpha 를 NaN 으로 바꾸면 " +
                "FLAG_DIM_BEHIND 도 내려가 밝기가 원래대로(164 → 235) 돌아온다. **같은 1.13 의 두 창이 같은 인자에 반대로 반응한다.**"
        )
        DbpPitfall(
            "windowShape 는 왼쪽 위 반경 하나만 간다",
            "Compose 는 Rounded 모양이면 왼쪽 위 x 반경으로 창 배경 outline 을 만들고, 플랫폼(DecorView)은 둥근 사각형일 때만 그 반경을 " +
                "블러 모서리로 쓴다. 그래서 모서리마다 다른 둥근 모양은 네 모서리가 왼쪽 위 값으로, 자른 모서리(경로)는 직사각형으로 블러된다."
        )
        DbpPitfall(
            "손으로 깐 창 배경은 1.13 이 덮는다",
            "1.12.1 Dialog 는 창 배경을 생성할 때 한 번만 투명으로 깔았지만, 1.13 은 updateParameters(Dialog 를 부른 쪽이 그려질 때마다 " +
                "SideEffect 로 불림)에서 windowShape 로 다시 깐다. 3번 카드가 내용 안에서 깐 흰 70 배경은 바로 덮여 " +
                "**화면에 없다**(창 띠 픽셀 177 = dim 만 걸린 값, 흰 70 이 남았다면 약 199). 3번 다이얼로그의 '창 배경' 줄이 그 값이다."
        )
        DbpPitfall(
            "배경 블러에 반투명 배경은 필요 없다",
            "windowShape = null 이면 창 배경은 #00000000 인데도 배경 블러가 걸린다. 플랫폼(DecorView)이 보는 것은 창이 " +
                "translucent 인지와 isCrossWindowBlurEnabled 뿐이고, Compose 다이얼로그 테마가 windowIsTranslucent = true 다."
        )
        DbpPitfall(
            "블러 영역은 카드가 아니라 창이다",
            "backgroundBlurRadius · windowShape 는 **창 크기**에 걸린다. usePlatformDefaultWidth = false 면 창이 화면 폭이라 " +
                "카드 밖까지 띠로 흐려지고 windowShape 모서리는 화면 가장자리에 생긴다(7번 카드의 '창 / 카드')."
        )

        Spacer(modifier = Modifier.height(4.dp))
        // 카드 폭 Box 의 아래 가운데에 맞춰 Popup 이 버튼 위로 뜨게 한다(버튼만 감싸면 버튼 가운데 기준이라 화면 구석에 붙는다)
        Box(modifier = Modifier.fillMaxWidth()) {
            DbpButton("Popup 으로 같은 실험", Color(0xFF5E35B1)) {
                popupRequest = BlurRequest.Value
                popupScrimNaN = false
                popupOpen = true
            }
            if (popupOpen) {
                Popup(
                    alignment = Alignment.BottomCenter,
                    onDismissRequest = { popupOpen = false },
                    properties = PopupProperties(
                        focusable = true,
                        blurBehindRadius = when (popupRequest) {
                            BlurRequest.Value -> 12.dp
                            BlurRequest.Zero -> 0.dp
                            BlurRequest.Unspecified -> Dp.Unspecified
                        },
                        scrimAlpha = if (popupScrimNaN) Float.NaN else 0.3f,
                    ),
                ) {
                    PopupLabContent(
                        request = popupRequest,
                        onRequest = { popupRequest = it },
                        scrimNaN = popupScrimNaN,
                        onScrimNaN = { popupScrimNaN = it },
                        onClose = { popupOpen = false },
                    )
                }
            }
        }
    }
}

@Composable
private fun PopupLabContent(
    request: BlurRequest,
    onRequest: (BlurRequest) -> Unit,
    scrimNaN: Boolean,
    onScrimNaN: (Boolean) -> Unit,
    onClose: () -> Unit,
) {
    val view = LocalView.current
    val readout = rememberWindowReadout { view.popupReadout() }
    val requestedPx = ReadoutText.px(12f, LocalDensity.current.density)
    Column(
        modifier = Modifier
            .width(280.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .padding(16.dp)
    ) {
        Text(text = "PopupProperties 로 연 창", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF4527A0))
        Spacer(modifier = Modifier.height(6.dp))
        readout?.let { r ->
            val verdict = r.blurBehindPx?.let { StickyJudge.judge(request, requestedPx, r.blurFlag, it).label } ?: "-"
            DbpResult("뒤 블러", ReadoutText.blurBehind(r) + " → $verdict")
            DbpResult("dim", ReadoutText.dim(r))
        } ?: DbpResult("창", "읽는 중…")
        Spacer(modifier = Modifier.height(8.dp))
        DbpChoiceRow("뒤 블러 요청", BlurRequest.entries, request, { it.label }, onRequest)
        DbpChoiceRow("scrimAlpha", listOf(false, true), scrimNaN, { if (it) "NaN" else "0.3" }, onScrimNaN)
        Spacer(modifier = Modifier.height(6.dp))
        DbpButton("닫기", Color(0xFF546E7A)) { onClose() }
    }
}

// ==================== 창 되읽기 ====================

/** 열린 창을 250ms 마다 되읽는다 — Dialog 의 SideEffect 가 창을 바꾼 뒤의 값을 보려는 것이라 프레임마다 읽을 필요는 없다. */
@Composable
private fun rememberWindowReadout(read: () -> WindowReadout?): WindowReadout? {
    val latest by rememberUpdatedState(read)
    val state = produceState<WindowReadout?>(initialValue = null) {
        while (true) {
            value = latest()
            delay(250)
        }
    }
    return state.value
}

private fun Window.readout(): WindowReadout {
    val attrs = attributes
    val decor = peekDecorView()
    // DecorView.getBackground() 는 블러 층을 씌우기 전 원래 배경을 돌려준다(android-16.0.0_r1) — 블러 모서리를 정하는 그 drawable
    val original = decor?.background
    val outline = AndroidOutline()
    original?.getOutline(outline)
    // DecorView 와 같은 판정 — getRect 는 MODE_ROUND_RECT(직사각형 포함)일 때만 true
    val kind = when {
        original == null || outline.isEmpty -> OutlineKind.Empty
        outline.getRect(Rect()) -> OutlineKind.RoundRect
        else -> OutlineKind.Path
    }
    return WindowReadout(
        blurBehindPx = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) attrs.blurBehindRadius else null,
        blurFlag = attrs.flags and WindowManager.LayoutParams.FLAG_BLUR_BEHIND != 0,
        dimFlag = attrs.flags and WindowManager.LayoutParams.FLAG_DIM_BEHIND != 0,
        dimAmount = attrs.dimAmount,
        windowWidth = decor?.width ?: 0,
        windowHeight = decor?.height ?: 0,
        background = describeBackground(original),
        outlineKind = kind,
        outlineRadius = if (kind == OutlineKind.RoundRect) outline.radius else 0f,
    )
}

/** Popup 은 Window 객체가 없다 — 창에 붙은 루트 뷰(PopupLayout)의 LayoutParams 를 읽는다. */
private fun View.popupReadout(): WindowReadout? {
    val root = rootView
    val params = root.layoutParams as? WindowManager.LayoutParams ?: return null
    return WindowReadout(
        blurBehindPx = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) params.blurBehindRadius else null,
        blurFlag = params.flags and WindowManager.LayoutParams.FLAG_BLUR_BEHIND != 0,
        dimFlag = params.flags and WindowManager.LayoutParams.FLAG_DIM_BEHIND != 0,
        dimAmount = params.dimAmount,
        windowWidth = root.width,
        windowHeight = root.height,
        background = "-",
        outlineKind = OutlineKind.Empty,
        outlineRadius = 0f,
    )
}

/** 3번 카드(손으로 창 배경을 까는 다이얼로그)도 같은 줄을 쓴다 — 1.13 이 그 배경을 덮는 것을 화면에서 본다. */
internal fun Window.backgroundText(): String = describeBackground(peekDecorView()?.background)

private fun describeBackground(drawable: Drawable?): String = when (drawable) {
    null -> "없음"
    is ColorDrawable -> String.format(Locale.US, "색 #%08X", drawable.color)
    // windowShape 를 주면 Compose 의 WindowBackgroundShapeDrawable(아무것도 그리지 않고 Outline 만 준다) — R8 난독화를 켜면 이름이 바뀔 수 있다(이 앱 release 는 minify 꺼짐)
    else -> "모양 drawable(${drawable.javaClass.simpleName})"
}

/** PhoneWindow 가 scrim 을 따로 주지 않았을 때 쓰는 테마 값(backgroundDimAmount, 없으면 0.5). */
private fun Context.themeDimAmount(): Float {
    val typed = obtainStyledAttributes(intArrayOf(android.R.attr.backgroundDimAmount))
    return try {
        typed.getFloat(0, 0.5f)
    } finally {
        typed.recycle()
    }
}

/** 카드 모양의 네 모서리(px, 왼쪽 위부터 시계 방향). 경로 모양이면 null. */
private fun requestedCorners(shape: Shape, size: IntSize, density: Density, layoutDirection: LayoutDirection): List<Float>? {
    if (size.width <= 0 || size.height <= 0) return null
    return when (val outline = shape.createOutline(Size(size.width.toFloat(), size.height.toFloat()), layoutDirection, density)) {
        is Outline.Rectangle -> listOf(0f, 0f, 0f, 0f)
        is Outline.Rounded -> with(outline.roundRect) {
            listOf(topLeftCornerRadius.x, topRightCornerRadius.x, bottomRightCornerRadius.x, bottomLeftCornerRadius.x)
        }
        is Outline.Generic -> null
    }
}

// ==================== 공통 요소(이 파일 전용) ====================

@Composable
private fun DbpCard(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF3F5FB)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1A237E))
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun DbpBody(text: String) {
    Text(text = text.boldMarkup(), fontSize = 13.sp, color = Color(0xFF424242), lineHeight = 19.sp)
}

@Composable
private fun DbpCaption(text: String) {
    Text(text = text.boldMarkup(), fontSize = 11.sp, color = Color(0xFF757575), lineHeight = 16.sp)
}

@Composable
private fun DbpCode(text: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .background(Color(0xFF263238), RoundedCornerShape(6.dp))
            .horizontalScroll(rememberScrollState())
            .padding(10.dp)
    ) {
        Text(text = text, fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = Color(0xFFECEFF1), lineHeight = 15.sp)
    }
}

@Composable
private fun DbpResult(label: String, value: String) {
    Row(modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 2.dp)) {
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
            color = Color(0xFF424242),
            lineHeight = 15.sp
        )
    }
}

@Composable
private fun DbpTable(header: Pair<String, String>, vararg rows: Pair<String, String>) {
    Column(modifier = Modifier.fillMaxWidth()) {
        (listOf(header) + rows).forEachIndexed { index, (first, second) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (index == 0) Color(0xFFE3E7F3) else Color.Transparent)
                    .padding(vertical = 4.dp, horizontal = 6.dp)
            ) {
                Text(
                    text = first.boldMarkup(),
                    modifier = Modifier.width(110.dp),
                    fontSize = 11.sp,
                    fontWeight = if (index == 0) FontWeight.Bold else FontWeight.Normal,
                    color = Color(0xFF37474F),
                    lineHeight = 15.sp
                )
                Text(
                    text = second.boldMarkup(),
                    modifier = Modifier.weight(1f),
                    fontSize = 11.sp,
                    fontWeight = if (index == 0) FontWeight.Bold else FontWeight.Normal,
                    color = Color(0xFF616161),
                    lineHeight = 15.sp
                )
            }
        }
    }
}

@Composable
private fun DbpPitfall(title: String, description: String) {
    Column(modifier = Modifier.padding(bottom = 10.dp)) {
        Text(text = title, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF37474F))
        Spacer(modifier = Modifier.height(2.dp))
        DbpCaption(description)
    }
}

@Composable
private fun DbpSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    format: String,
    onChange: (Float) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(text = label, modifier = Modifier.width(64.dp), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF37474F))
        ValueSlider(value = value, onValueChange = onChange, valueRange = range, modifier = Modifier.weight(1f))
        Text(
            text = String.format(Locale.US, format, value),
            modifier = Modifier.width(48.dp),
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace,
            color = Color(0xFF616161)
        )
    }
}

@Composable
private fun <T> DbpChoiceRow(
    label: String,
    options: List<T>,
    selected: T,
    text: (T) -> String,
    onSelect: (T) -> Unit,
) {
    Column(modifier = Modifier.padding(vertical = 3.dp)) {
        Text(text = label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF37474F))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            options.forEach { option ->
                val isSelected = option == selected
                Text(
                    text = text(option),
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isSelected) Color(0xFF3949AB) else Color(0xFFE0E0E0))
                        .clickable { onSelect(option) }
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    fontSize = 11.sp,
                    color = if (isSelected) Color.White else Color(0xFF424242)
                )
            }
        }
    }
}

@Composable
private fun DbpButton(text: String, color: Color, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = color),
        shape = RoundedCornerShape(8.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(text = text, fontSize = 12.sp, color = Color.White)
    }
}
