package com.example.composesample.presentation.example.component.system.platform.intent

import android.os.Bundle
import android.util.Log
import androidx.core.os.BundleCompat
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@ExperimentalAnimationApi
class PassingIntentDataActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val passingIntentData: Bundle? = intent.extras

        setContent {
            Scaffold(
                containerColor = Color.LightGray // 파란색 배경 적용
            ) { paddingValues ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .background(color = Color.White)
                ) {
                    Column {
                        Text(
                            modifier = Modifier
                                .padding(vertical = 10.dp)
                                .fillMaxWidth(),
                            text = "Intent Data ---",
                            textAlign = TextAlign.Center
                        )


                        if (passingIntentData != null) {
                            PrintTextComponent("----- Search Key-Value -----")
                            for (key in passingIntentData.keySet()) {
                                // 타입을 모르는 채 모든 키의 값을 보이는 용도라 Bundle.get(String) 을 쓴다(API 33 에서 deprecated 지만
                                // 타입 없이 꺼내는 다른 방법이 없다). 전에는 API 33+ 에서 getString ?: getInt 로 꺼냈는데, getInt 는 타입이
                                // 달라도 예외 없이 0 을 돌려줘 Boolean · Parcelable 값이 전부 "0" 으로 보였다
                                @Suppress("DEPRECATION")
                                val value: Any? = passingIntentData.get(key)
                                Log.d("Intent Data", "Key: $key, Value: $value")

                                if (key == "BundleData") {
                                    val bundleData = passingIntentData.getBundle(key)?.let { bundle ->
                                        BundleCompat.getParcelable(bundle, "ParcelableData", ParcelableDataClass::class.java)
                                    }

                                    PrintTextComponent("Key: $key, Value: $bundleData")
                                } else {
                                    PrintTextComponent("Key: $key, Value: $value")
                                }
                            }


                            PrintTextComponent("----- get Key Data -----")
                            PrintTextComponent("BooleanData Value: ${passingIntentData.getBoolean("BooleanData")}")
                            PrintTextComponent("StringData Value: ${passingIntentData.getString("StringData")}")
                            PrintTextComponent("BundleData Value: ${passingIntentData.getBundle("BundleData")}")
                            PrintTextComponent("NumberData Value: ${passingIntentData.getInt("NumberData")}")
                        }
                    }
                }
            }

        }
    }
}

@Composable
fun PrintTextComponent(text: String) {
    Text(
        modifier = Modifier
            .padding(vertical = 10.dp)
            .fillMaxWidth(),
        text = text,
        textAlign = TextAlign.Center
    )
}