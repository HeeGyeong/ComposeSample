package com.example.composesample.presentation.example.component.system.media.recorder

import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.composesample.presentation.MainHeader
import com.example.composesample.util.noRippleClickable
import com.example.composesample.util.noRippleSingleClickable
import java.io.File

@Composable
fun AudioRecorderExampleUI(
    onBackEvent: () -> Unit
) {
    val context = LocalContext.current
    val isRecoding = remember { mutableStateOf(false) }
    val mediaRecorder = remember { mutableStateOf<MediaRecorder?>(null) }
    val mediaPlayer = remember { mutableStateOf<MediaPlayer?>(null) }
    val outputFile = remember { mutableStateOf<File?>(null) }
    val isPlaying = remember { mutableStateOf(false) }
    val isPause = remember { mutableStateOf(false) }

    // 권한 거부 안내 한 줄
    val notice = remember { mutableStateOf("") }

    fun startRecording() {
        isPause.value = false
        isRecoding.value = startMediaRecorder(
            context = context,
            mediaRecorder = mediaRecorder,
            outputFile = outputFile
        )
        notice.value = if (isRecoding.value) "" else "녹음을 시작하지 못했습니다."
    }

    // RECORD_AUDIO 는 런타임 권한 — 없이 setAudioSource 를 부르면 RuntimeException 으로 앱이 죽는다
    val recordPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startRecording() else notice.value = "마이크 권한이 없어 녹음할 수 없습니다."
    }

    // Composable 이탈 시 MediaRecorder/MediaPlayer 네이티브 리소스 해제. 누락 시 네이티브 메모리 누수.
    DisposableEffect(Unit) {
        onDispose {
            mediaRecorder.value?.apply {
                val _ = runCatching { stop() }
                release()
            }
            mediaRecorder.value = null
            mediaPlayer.value?.apply {
                val _ = runCatching { if (this.isPlaying) stop() }
                release()
            }
            mediaPlayer.value = null
        }
    }

    LazyColumn(modifier = Modifier.padding(horizontal = 20.dp)) {
        stickyHeader {
            MainHeader(
                title = "Audio Recorder Example",
                onBackIconClicked = onBackEvent
            )
        }

        item {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isRecoding.value) {
                            "녹음 종료"
                        } else {
                            if (outputFile.value != null) {
                                "저장 된 파일 제거"
                            } else {
                                "녹음 시작"
                            }
                        }
                    )

                    Spacer(modifier = Modifier.width(10.dp))

                    // 녹음 중이면 녹음 종료
                    if (isRecoding.value) {
                        Icon(
                            modifier = Modifier
                                .size(36.dp)
                                .noRippleSingleClickable {
                                    isRecoding.value = false
                                    isPause.value = false
                                    // 받은 데이터 없이 끝나면 파일을 쓸 수 없다 — 지우고 처음 상태로
                                    if (!finishMediaRecorder(mediaRecorder)) {
                                        outputFile.value?.delete()
                                        outputFile.value = null
                                        notice.value = "녹음된 내용이 없습니다."
                                    }
                                },
                            imageVector = Icons.Filled.Check,
                            contentDescription = "녹음 종료"
                        )
                    }
                    // 눅음 중이 아니면 녹음 시작
                    else {
                        Icon(
                            modifier = Modifier
                                .size(36.dp)
                                .noRippleSingleClickable {
                                    // 이미 저장 된 파일이 있으면 파일 제거
                                    if (outputFile.value != null) {
                                        // deleteOnExit 는 프로세스가 정상 종료될 때만 지워 Android 에서는 파일이 쌓인다
                                        outputFile.value?.delete()

                                        outputFile.value = null
                                        isRecoding.value = false
                                        isPlaying.value = false

                                        // 녹음 종료
                                        finishMediaRecorder(mediaRecorder)

                                        // 플레이어 종료.
                                        closeMediaPlayer(mediaPlayer)
                                    } else if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                                        PackageManager.PERMISSION_GRANTED
                                    ) {
                                        startRecording()
                                    } else {
                                        recordPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                },
                            imageVector = if (outputFile.value != null) {
                                Icons.Filled.Refresh
                            } else {
                                Icons.Filled.Call
                            },
                            contentDescription = if (outputFile.value != null) "저장된 파일 지우기" else "녹음 시작"
                        )
                    }
                }

                if (notice.value.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = notice.value)
                }

                if (isRecoding.value) {
                    Spacer(modifier = Modifier.height(20.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isPause.value) {
                                "녹음 재개"
                            } else {
                                "녹음 일시 정지"
                            }
                        )

                        Spacer(modifier = Modifier.width(10.dp))

                        Icon(
                            modifier = Modifier
                                .size(36.dp)
                                .noRippleSingleClickable {
                                    if (isPause.value) {
                                        isPause.value = false
                                        resumeMediaRecorder(
                                            mediaRecorder = mediaRecorder
                                        )
                                    } else {
                                        isPause.value = true
                                        pauseMediaRecorder(
                                            mediaRecorder = mediaRecorder
                                        )
                                    }
                                },
                            imageVector = if (isPause.value) {
                                Icons.Filled.PlayArrow
                            } else {
                                Icons.Filled.Edit
                            },
                            contentDescription = if (isPause.value) "녹음 재개" else "녹음 일시 정지"
                        )
                    }

                }

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .noRippleClickable {
                            if (isPlaying.value) {
                                isPlaying.value = false

                                closeMediaPlayer(mediaPlayer)
                            } else {
                                if (!isRecoding.value && outputFile.value != null) {
                                    isPlaying.value = true

                                    startMediaPlayer(
                                        context = context,
                                        mediaPlayer = mediaPlayer,
                                        outputFile = outputFile,
                                        isPlaying = isPlaying,
                                    )
                                } else {
                                    if (outputFile.value != null) {
                                        Log.d("MediaPlayerLog", "녹음 중에는 재생할 수 없습니다.")
                                    }
                                }
                            }
                        },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (!isPlaying.value) {
                            "녹음 된 음성 재생"
                        } else {
                            "재생 종료"
                        }
                    )

                    Spacer(modifier = Modifier.width(10.dp))

                    Icon(
                        modifier = Modifier
                            .size(44.dp),
                        imageVector = if (!isPlaying.value) {
                            Icons.Filled.PlayArrow
                        } else {
                            Icons.Filled.Clear
                        },
                        contentDescription = null // 줄 전체가 버튼이고 옆 글자가 같은 뜻을 읽어 준다
                    )
                }
            }
        }
    }
}