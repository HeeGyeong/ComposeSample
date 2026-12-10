package com.example.composesample.util

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.widget.Toast

/**
 * 받을 앱이 없을 수 있는 인텐트(브라우저 · 시스템 설정 화면)를 연다.
 * 처리할 액티비티가 없으면 startActivity 는 ActivityNotFoundException 을 던진다 — 받아서 한 줄 안내로 바꾼다.
 */
fun Context.startActivitySafely(intent: Intent): Boolean = try {
    startActivity(intent)
    true
} catch (e: ActivityNotFoundException) {
    Toast.makeText(this, "이 기기에서 열 수 있는 화면이 없습니다.", Toast.LENGTH_SHORT).show()
    false
}

/**
 * Compose 의 Context 체인을 거슬러 호스트 Activity 를 찾는다(예제 8곳에 같은 본문으로 흩어져 있던 것을 모았다).
 * tailrec 재귀 대신 반복문 — Kotlin 2.5.0 이 HotSwan 이 붙는 debug 컴파일에서만 "꼬리 호출이 없다" 경고를 냈다(release 는 tailrec 도 반복문이었다).
 */
fun Context.findActivity(): Activity? {
    var current: Context? = this
    while (current != null) {
        if (current is Activity) return current
        current = (current as? ContextWrapper)?.baseContext
    }
    return null
}
