// UsingMaterialAndMaterial3Libraries 억제: M2 ModalBottomSheetLayout 자체가 이 예제의 주제다.
@file:Suppress("UsingMaterialAndMaterial3Libraries")

package com.example.composesample.presentation.example.component.ui.layout.bottomsheet

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Button
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.ModalBottomSheetLayout
import androidx.compose.material.ModalBottomSheetValue
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.composesample.util.component.M2LegacyNotice
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterialApi::class)
@Composable
fun ModalBottomSheetExampleUI(
    onBackEvent: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val bottomState = rememberModalBottomSheetState(
        initialValue = ModalBottomSheetValue.Hidden,
    )
    val containerHeight = remember { mutableIntStateOf(0) }
    val sheetContentHeight = remember { mutableIntStateOf(0) }

    Log.d("ModalBottomSheetExampleUI", "-----------------------------------------------------")

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .zIndex(1f),
        contentAlignment = Alignment.Center
    ) {
        ModalBottomSheetLayout(
            modifier = Modifier.onSizeChanged { size -> // MaxSize라서 처음부터 다 그려둔다
                containerHeight.intValue = size.height
                Log.d("ModalBottomSheetExampleUI", "containerHeight.intValue ? ${containerHeight.intValue}")
            },
            scrimColor = Color.Black.copy(alpha = 0.6f),
            sheetState = bottomState,
            sheetShape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
            sheetBackgroundColor = Color.Transparent,
            sheetContent = {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .onSizeChanged { size -> // MaxSize라서 처음부터 다 그려둔다
                            sheetContentHeight.intValue = size.height
                            Log.d(
                                "ModalBottomSheetExampleUI",
                                "sheetContentHeight.intValue ? ${sheetContentHeight.intValue}"
                            )
                        }
                ) {
                    ModalExpandedBottomSheet()
                }
            },
        ) {
            BackgroundScreen(
                onButtonClick = {
                    coroutineScope.launch {
                        bottomState.show()
                    }
                },
                onBackEvent = onBackEvent
            )
        }
    }
}

@Composable
fun BackgroundScreen(
    onButtonClick: () -> Unit,
    onBackEvent: () -> Unit,
) {
    Log.d("ModalBottomSheetExampleUI", "BackgroundScreen Call")
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(color = Color.White)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(color = Color.White)
                    .padding(top = 10.dp, bottom = 10.dp)
            ) {
                IconButton(
                    onClick = {
                        onBackEvent.invoke()
                    }
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "뒤로 가기")
                }
                M2LegacyNotice(modifier = Modifier.align(Alignment.CenterVertically).padding(end = 12.dp))
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(color = Color.DarkGray),
                verticalArrangement = Arrangement.Top,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Button(
                    modifier = Modifier.padding(20.dp),
                    onClick = {
                        onButtonClick.invoke()
                    }
                ) {
                    Text(text = "BS State Change")
                }
            }
        }
    }
}
