package com.example.composesample.presentation.example.component.architecture.development.tracing

import android.app.Activity
import android.content.Context
import android.os.Bundle
import android.os.Process
import android.os.SystemClock
import android.view.Choreographer
import androidx.core.content.edit

/**
 * ProfilingManager 예제 ⑥(#193) — 앱 프로세스가 바뀌어도 남아야 하는 값.
 *
 * APP_FULLY_DRAWN 트리거는 콜드 스타트 실행의 reportFullyDrawn 만 센다(AOSP ActivityManagerService.onReportFullyDrawn 이
 * ApplicationStartInfo 의 시작 유형이 COLD 일 때만 트리거를 알린다). 그래서 예제 화면에서 '다음 콜드 스타트에서 보고'를
 * 예약해 두면, 다음 콜드 스타트의 첫 액티비티(MainActivity)가 첫 프레임 뒤 한 번 reportFullyDrawn 을 부르고 예약을 지운다.
 * 예약하지 않았으면 아무 일도 하지 않는다. 시각은 elapsedRealtime(부팅 뒤 경과 — 프로세스가 바뀌어도 같은 축)으로 남긴다.
 */
object ProfilingTriggerProbe {

    private const val PREFS = "cs193_profiling_trigger"
    private const val KEY_ARMED = "cold_armed"
    private const val KEY_COLD_REPORT_AT = "cold_report_at"
    private const val KEY_COLD_REPORT_PID = "cold_report_pid"
    private const val KEY_BLOCK_AT = "block_at"
    private const val KEY_BLOCK_PID = "block_pid"

    /** 프로세스 시작 뒤 이 안에 만들어진 첫 액티비티만 콜드 스타트로 본다 — 같은 프로세스의 재생성은 예약을 남겨 둔다 */
    private const val COLD_START_WINDOW_MS = 10_000L

    fun arm(context: Context, armed: Boolean) = prefs(context).edit { putBoolean(KEY_ARMED, armed) }

    fun isArmed(context: Context): Boolean = prefs(context).getBoolean(KEY_ARMED, false)

    /** MainActivity.onCreate 에서 부른다 — 예약이 있고 이 프로세스의 콜드 스타트일 때만 첫 프레임 뒤 한 번 보고 */
    fun reportIfArmed(activity: Activity, savedInstanceState: Bundle?) {
        if (savedInstanceState != null || !isArmed(activity)) return
        if (SystemClock.elapsedRealtime() - Process.getStartElapsedRealtime() > COLD_START_WINDOW_MS) return
        arm(activity, false)
        // 공식 가이드 예시처럼 다음 프레임에서 — 시스템은 창이 그려지기 전의 보고를 그려질 때까지 미룬다(ActivityMetricsLogger)
        Choreographer.getInstance().postFrameCallback {
            activity.reportFullyDrawn()
            prefs(activity).edit {
                putLong(KEY_COLD_REPORT_AT, SystemClock.elapsedRealtime())
                putInt(KEY_COLD_REPORT_PID, Process.myPid())
            }
        }
    }

    /** 마지막 콜드 스타트 보고 — (elapsedRealtime, pid). 재부팅 뒤라면 시각이 지금보다 커서 버린다 */
    fun lastColdReport(context: Context): Pair<Long, Int>? = timeAndPid(context, KEY_COLD_REPORT_AT, KEY_COLD_REPORT_PID)

    /** ANR 을 만들려고 메인 스레드를 막기 시작한 때 — 앱이 닫혀 다음 실행에서 결과를 받아도 비교할 수 있게 남긴다 */
    fun recordBlock(context: Context, at: Long) = prefs(context).edit {
        putLong(KEY_BLOCK_AT, at)
        putInt(KEY_BLOCK_PID, Process.myPid())
    }

    fun lastBlock(context: Context): Pair<Long, Int>? = timeAndPid(context, KEY_BLOCK_AT, KEY_BLOCK_PID)

    private fun timeAndPid(context: Context, timeKey: String, pidKey: String): Pair<Long, Int>? {
        val p = prefs(context)
        val at = p.getLong(timeKey, -1L)
        if (at < 0 || at > SystemClock.elapsedRealtime()) return null
        return at to p.getInt(pidKey, 0)
    }

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
