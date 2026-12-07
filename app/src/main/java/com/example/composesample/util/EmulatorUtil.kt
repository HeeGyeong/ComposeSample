package com.example.composesample.util

import android.os.Build

/**
 * 에뮬레이터 감지를 위한 유틸리티 클래스
 */
object EmulatorUtil {
    /**
     * 현재 디바이스가 에뮬레이터인지 확인
     * @return 에뮬레이터 여부
     */
    fun isEmulator(): Boolean {
        // 에뮬레이터에만 나오는 값만 본다. 전에는 MANUFACTURER 에 "Google" · "unknown", HARDWARE 에 "intel" · "amd",
        // PRODUCT 에 "sdk" · "arm64-v8a", BOOTLOADER 에 "unknown" 이 들어 있으면 에뮬레이터로 봐서 실제 Pixel 등도 걸렸다
        return (Build.BRAND.startsWith("generic") && Build.DEVICE.startsWith("generic")) // 기본 Android 에뮬레이터
                || Build.FINGERPRINT.startsWith("generic") // 제네릭 에뮬레이터
                || Build.FINGERPRINT.startsWith("unknown")
                || Build.HARDWARE.contains("goldfish") // Android 에뮬레이터 하드웨어
                || Build.HARDWARE.contains("ranchu") // Android 에뮬레이터 하드웨어(현재)
                || Build.HARDWARE.contains("vbox") // VirtualBox 기반 에뮬레이터
                || Build.MODEL.contains("google_sdk")
                || Build.MODEL.contains("Emulator")
                || Build.MODEL.contains("Android SDK built for") // x86 · arm SDK 이미지
                || Build.MANUFACTURER.contains("Genymotion")
                || Build.PRODUCT.contains("sdk_gphone") // Google Phone 에뮬레이터 이미지
                || Build.PRODUCT.contains("google_sdk")
                || Build.PRODUCT.contains("sdk_x86")
                || Build.PRODUCT.contains("vbox86p")
                || Build.PRODUCT.contains("emulator")
                || Build.PRODUCT.contains("simulator")
                || Build.BOARD.contains("goldfish")
    }
} 