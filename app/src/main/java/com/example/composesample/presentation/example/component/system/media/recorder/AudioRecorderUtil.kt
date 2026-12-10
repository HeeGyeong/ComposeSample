package com.example.composesample.presentation.example.component.system.media.recorder

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.util.Log
import androidx.compose.runtime.MutableState
import androidx.core.net.toUri
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun pauseMediaRecorder(
    mediaRecorder: MutableState<MediaRecorder?>,
) {
    mediaRecorder.value?.apply {
        pause()
    }
}

fun resumeMediaRecorder(
    mediaRecorder: MutableState<MediaRecorder?>,
) {
    mediaRecorder.value?.apply {
        resume()
    }
}

/**
 * 녹음을 끝낸다. 받은 데이터가 없으면(시작 직후 종료) stop() 이 RuntimeException("stop failed")을 던지고
 * 출력 파일은 쓸 수 없는 상태로 남는다 — 그때는 false 를 돌려주고 호출자가 파일을 지운다.
 */
fun finishMediaRecorder(
    mediaRecorder: MutableState<MediaRecorder?>,
): Boolean {
    val recorder = mediaRecorder.value ?: return true
    val stopped = runCatching { recorder.stop() }
        .onFailure { Log.e("AudioRecorder", "녹음 종료 실패: ${it.message}", it) }
        .isSuccess
    val _ = runCatching { recorder.reset() }
    recorder.release()
    mediaRecorder.value = null
    return stopped
}

/**
 * 녹음을 시작하고 성공 여부를 돌려준다.
 * RECORD_AUDIO 권한이 없으면 setAudioSource 가 RuntimeException("setAudioSource failed")을, 준비 · 시작 단계는
 * IOException · IllegalStateException 을 던진다 — 어느 쪽이든 레코더를 놓고 만들던 파일을 지운 뒤 false.
 */
fun startMediaRecorder(
    context: Context,
    outputFile: MutableState<File?>,
    mediaRecorder: MutableState<MediaRecorder?>,
): Boolean {
    return try {
        // API 31(S)+ 부터 context-aware constructor 권장. 이하 단말은 deprecated no-arg 사용.
        mediaRecorder.value = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
        outputFile.value = createOutputFile(context)

        mediaRecorder.value?.apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setOutputFile(outputFile.value?.absolutePath)
            prepare()
            start()
        }
        true
    } catch (e: IOException) {
        abandonRecording(e, outputFile, mediaRecorder)
    } catch (e: RuntimeException) {
        abandonRecording(e, outputFile, mediaRecorder)
    }
}

private fun abandonRecording(
    cause: Exception,
    outputFile: MutableState<File?>,
    mediaRecorder: MutableState<MediaRecorder?>,
): Boolean {
    Log.e("AudioRecorder", "녹음 시작 실패: ${cause.message}", cause)
    mediaRecorder.value?.release()
    mediaRecorder.value = null
    outputFile.value?.delete()
    outputFile.value = null
    return false
}

fun createOutputFile(context: Context): File {
    val timeStamp: String = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
    val storageDir: File? = context.getExternalFilesDir(null)
    return File.createTempFile(
        "AUDIO_${timeStamp}_",
        ".m4a",
        storageDir
    )
}

fun closeMediaPlayer(
    mediaPlayer: MutableState<MediaPlayer?>,
) {
    if (mediaPlayer.value != null) {
        mediaPlayer.value!!.release()
        mediaPlayer.value = null
    }
}

fun startMediaPlayer(
    context: Context,
    mediaPlayer: MutableState<MediaPlayer?>,
    outputFile: MutableState<File?>,
    isPlaying: MutableState<Boolean>,
) {
    // create() 는 파일이 비었거나 읽을 수 없으면 null 을 돌려준다
    val player = MediaPlayer.create(context, outputFile.value?.absolutePath?.toUri())
    if (player == null) {
        Log.e("AudioRecorder", "재생할 수 없는 파일: ${outputFile.value?.absolutePath}")
        isPlaying.value = false
        return
    }
    mediaPlayer.value = player
        .apply {
            setAudioAttributes(
                AudioAttributes
                    .Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setLegacyStreamType(AudioManager.STREAM_MUSIC)
                    .build()
            )
            start()
        }

    mediaPlayer.value?.setOnCompletionListener {
        isPlaying.value = false
    }
}
