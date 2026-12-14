package com.example.composesample.presentation.example.component.ui.graphics

import android.os.Build
import android.view.Choreographer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.RememberObserver
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.MeshGradientPainter
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.painter.Painter

/**
 * Android 14(API 34) 에서 화면에 붙인 MeshGradientPainter 가 RenderThread 를 죽이는 문제를 피한다 (#199).
 *
 * 원인(Android 14 hwui 소스 + SM-A725F 실측):
 * - API 34 의 화면 경로는 Compose 1.13 `MeshGradientRendererV34Impl` — 패치마다 플랫폼 `android.graphics.Mesh` 를 만들어 drawMesh 한다.
 *   분할 수 · 크기 · 패치 수가 바뀌면 Mesh 배열을 통째로 새로 만들고 옛 Mesh 는 버린다(GC 가 네이티브 Mesh 를 해제).
 * - Android 14 hwui 의 표시 목록은 Mesh 를 참조 없이 원시 포인터(`const Mesh&` · `std::vector<const Mesh*> mMeshes`)로만 들고,
 *   prepareTree 마다 `Mesh::updateSkMesh` 로 다시 읽는다. Android 15 는 기록 시점 스냅숏(`Mesh::Snapshot`)으로 바꿔 이 문제가 없다.
 * - ripple 처럼 RenderThread 가 혼자 돌리는 애니메이션은 UI 스레드 없이 프레임을 만든다(`CanvasContext::prepareAndDraw`,
 *   MODE_RT_ONLY — UI 가 새로 기록한 목록을 반영하지 않는다). UI 가 다음 프레임을 그리다 옛 Mesh 를 버렸고 GC 가 그것을 해제한 뒤
 *   그런 프레임이 직전 표시 목록을 준비하면, 이미 소멸한 Mesh 를 읽어 SIGSEGV(`Mesh::updateSkMesh+244`, `mBuilder` 가 null).
 *
 * 우회:
 * 1. 같은 블록의 Painter 두 개를 draw 마다 번갈아 그린다 — 직전 프레임(RenderThread 가 들고 있는 표시 목록)이 그린 Mesh 는
 *    이번 프레임에 손대지 않으므로 버려지지도, uniform 이 바뀌지도 않는다.
 * 2. 컴포지션에서 빠진 Painter(격자 변경 · 카드가 화면 밖으로 나감 · 예제 닫기)는 두 프레임 뒤까지 붙잡아 둔다 —
 *    그사이 UI 프레임이 동기화되어 표시 목록이 그 Mesh 를 더는 가리키지 않는다.
 *
 * API 34 가 아니면 Painter 하나를 그대로 쓴다(API 33 이하는 drawVertices, API 35+ 는 hwui 가 고쳐짐).
 */
@Composable
internal fun rememberScreenMeshPainter(vararg keys: Any?, create: () -> MeshGradientPainter): Painter =
    remember(*keys) { if (meshLifetimeGuardNeeded()) Api34MeshPainter(create) else create() }

/** 이 기기에서 Mesh 수명 우회가 켜지는가 — Android 14(API 34)만 */
internal fun meshLifetimeGuardNeeded(): Boolean = Build.VERSION.SDK_INT == Build.VERSION_CODES.UPSIDE_DOWN_CAKE

/**
 * 같은 블록으로 만든 MeshGradientPainter 두 개를 draw 마다 번갈아 그리는 Painter.
 * 블록은 그리는 Painter 의 onDraw 안에서 실행되므로 블록의 State 읽기는 원래처럼 draw 단계에서 관찰된다.
 * 대가: 생성(MeshSpecification.make — AGSL 컴파일)과 Mesh 메모리가 두 배.
 */
private class Api34MeshPainter(create: () -> MeshGradientPainter) : Painter(), RememberObserver {
    private val painters = arrayOf(create(), create())
    private var next = 0

    override val intrinsicSize: Size
        get() = painters[0].intrinsicSize

    override fun DrawScope.onDraw() {
        // 소프트웨어 캔버스(호환 모드 · 비트맵)는 drawVertices 로 그려 Mesh 를 쓰지 않는다 — 번갈기 순서에 끼우지 않는다.
        // 끼우면 화면과 호환 칸에 한 프레임씩 같이 그리는 카드에서 화면 쪽이 늘 같은 Painter 에 걸린다
        if (!drawContext.canvas.nativeCanvas.isHardwareAccelerated) {
            with(painters[0]) { draw(size) }
            return
        }
        val painter = painters[next]
        next = next xor 1
        with(painter) { draw(size) }
    }

    override fun onRemembered() = Unit

    // 컴포지션에서 빠지는 순간 — 직전 표시 목록이 아직 이 Painter 의 Mesh 를 가리킬 수 있다
    override fun onForgotten() = MeshRetention.retire(this)

    // 한 번도 그려지지 않았으므로 붙잡을 Mesh 가 없다
    override fun onAbandoned() = Unit
}

/** 컴포지션에서 빠진 Painter 를 두 프레임 뒤까지 강하게 참조해 GC 가 Mesh 를 먼저 해제하지 못하게 한다(메인 스레드 전용) */
private object MeshRetention {
    private val retired = ArrayList<Any>()

    fun retire(painter: Any) {
        retired += painter
        // 이번 프레임 안에서 올린 콜백은 다음 프레임에 돈다 → 다음 프레임에서 한 번 더 올려 두 프레임 뒤에 놓는다
        Choreographer.getInstance().postFrameCallback {
            Choreographer.getInstance().postFrameCallback { retired.remove(painter) }
        }
    }
}
