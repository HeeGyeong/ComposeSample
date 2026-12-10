package com.example.composesample.presentation.example.component.ui.media.lottie

import android.os.Build.VERSION.SDK_INT
import android.util.Log
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImagePainter.State
import coil3.compose.rememberAsyncImagePainter
import coil3.gif.GifDecoder
import coil3.gif.AnimatedImageDecoder
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.gif.onAnimationEnd
import coil3.gif.onAnimationStart
import coil3.gif.repeatCount
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import com.example.composesample.R
import com.example.composesample.presentation.MainHeader
import com.example.composesample.util.noRippleClickable

@Composable
fun LottieExampleUI(
    onBackEvent: () -> Unit
) {
    val context = LocalContext.current
    var isPlaying by remember { mutableStateOf(true) }
    var isReplay by remember { mutableStateOf(false) }

    // Lottie Value
    val composition by rememberLottieComposition(LottieCompositionSpec.RawRes(R.raw.lottie_sample))
    val progress by animateLottieCompositionAsState(
        composition = composition,
        isPlaying = isPlaying,
        iterations = 1,
        speed = 1f,
        restartOnPlay = true
    )

    // Gif Value -> 같은 painter 로는 클릭해도 다시 재생되지 않는다.
    // 새 ImageRequest 인스턴스를 넘겨도 painter 는 data · 캐시 키 · 크기만 비교해(AsyncImageModelEqualityDelegate.Default)
    // 같은 요청으로 보고 다시 실행하지 않는다 — 그래서 아래에서 key(replayCount) 로 painter 자체를 새로 만든다.
    var replayCount by remember { mutableIntStateOf(0) }
    val imageRequest = remember {
        ImageRequest.Builder(context)
            .data(R.drawable.gif_lottie_sample)
            .repeatCount(0) // GIF를 한 번만 재생하도록 설정
            .crossfade(true)
            .decoderFactory(
                if (SDK_INT >= 28) {
                    AnimatedImageDecoder.Factory()
                } else {
                    GifDecoder.Factory()
                }
            )
            .onAnimationStart {
                Log.d("CoilTransform", "onAnimationStart")
            }
            .onAnimationEnd {
                Log.d("CoilTransform", "onAnimationEnd")
            }
            .build()
    }

    LazyColumn(modifier = Modifier.padding(horizontal = 20.dp)) {
        stickyHeader {
            MainHeader(
                title = "Lottie, Gif 사용 방법",
                onBackIconClicked = onBackEvent
            )
        }

        item {
            Column {
                LottieAnimation(
                    modifier = Modifier.size(100.dp),
                    composition = composition,
                    iterations = Int.MAX_VALUE
                )

                Spacer(modifier = Modifier.height(20.dp))

                LottieAnimation(
                    modifier = Modifier
                        .size(100.dp)
                        .clickable {
                            if (progress == 1.0f) {
                                isReplay = true
                            }
                            isPlaying = true
                        },
                    composition = composition,
                    progress = {
                        if (progress == 1.0f) {
                            isPlaying = false
                        }

                        // lottie가 끝났을 때, 한번 더 클릭하면 progress가 1.0에서 0.0으로 초기화 되는 동작을 수행한다.
                        if (isReplay) {
                            isPlaying = true
                            isReplay = false
                        }
                        progress
                    },
                )

                Spacer(modifier = Modifier.height(20.dp))

                // 누를 때마다 painter 를 새로 만들어 요청을 다시 실행 → 디코딩된 GIF 가 처음부터 한 번 재생된다
                key(replayCount) {
                    val painter = rememberAsyncImagePainter(
                        model = imageRequest,
                        transform = { data ->
                            if (data is State.Success) {
                                Log.d("CoilTransform", "result : ${data.result.request}")
                            }
                            data
                        }
                    )
                    Image(
                        painter = painter,
                        contentDescription = null,
                        modifier = Modifier
                            .size(100.dp)
                            .noRippleClickable {
                                replayCount++
                            },
                    )
                }
            }
        }
    }
}