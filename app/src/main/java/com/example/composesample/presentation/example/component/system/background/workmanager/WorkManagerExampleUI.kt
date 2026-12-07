package com.example.composesample.presentation.example.component.system.background.workmanager

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Observer
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.work.BackoffPolicy
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequest
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkRequest
import com.example.composesample.presentation.MainHeader
import com.example.composesample.util.BackGroundWorker
import java.util.UUID
import java.util.concurrent.TimeUnit

@Composable
fun WorkManagerExampleUI(
    onBackEvent: () -> Unit
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        MainHeader(
            title = "WorkManager Example",
            onBackIconClicked = onBackEvent
        )

        // M3 1.4.0에서 TabRow가 deprecated되어 동작이 동일한 SecondaryTabRow로 대체
        SecondaryTabRow(
            selectedTabIndex = selectedTab,
            containerColor = Color(0xFF37474F),
            contentColor = Color.White
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("기본 사용", fontSize = 12.sp) }
            )
            // 첫 탭은 1회성 작업 위주다 — 이 탭은 주기 작업을 같은 이름으로 다시 등록할 때의 정책 차이를 실측한다
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("주기 작업 재등록", fontSize = 12.sp) }
            )
            // 재등록 정책(같은 이름) 다음 단계 — 다음 실행 '시각'을 정하는 규칙과 setNextScheduleTimeOverride
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text("주기 작업 실행 시각", fontSize = 12.sp) }
            )
        }

        when (selectedTab) {
            0 -> BasicUsageTab()
            1 -> PeriodicPolicyTab()
            2 -> PeriodicScheduleTab()
        }
    }
}

/** 첫 탭 — 블로그 글의 원래 화면(1회성·고유 작업 등록과 진행률 관찰) */
@Composable
private fun BasicUsageTab() {
    val context = LocalContext.current
    val lifecycleContext = LocalLifecycleOwner.current
    val map = mapOf("workManagerData" to "워커에서 사용할 데이터 입니다.")
    val data = Data.Builder().putAll(map).build()
    val workerRequestId = remember { mutableStateOf<UUID?>(null) }

    val uniqueWorkTag = "unique_work_tag"
    val uniqueWorkRequest = OneTimeWorkRequest.Builder(BackGroundWorker::class.java)
        .setInputData(data)
        .setBackoffCriteria(
            BackoffPolicy.EXPONENTIAL,
            WorkRequest.MIN_BACKOFF_MILLIS,
            TimeUnit.MILLISECONDS
        )
        .addTag(uniqueWorkTag)
        .build()

    val uniqueReplaceWorkTag = "unique_replace_work_tag"
    val uniqueReplaceWorkRequest = OneTimeWorkRequest.Builder(BackGroundWorker::class.java)
        .setInputData(data)
        .setInitialDelay(2, TimeUnit.SECONDS)
        .setBackoffCriteria(
            BackoffPolicy.LINEAR,
            WorkRequest.MIN_BACKOFF_MILLIS,
            TimeUnit.MILLISECONDS
        )
        .addTag(uniqueReplaceWorkTag)
        .build()

    var workerResponseText by remember { mutableStateOf("Stop Worker") }

    // 등록한 요청만 관찰하고, 화면을 떠나거나 대상이 바뀌면 옵저버를 뗀다.
    // 전에는 컴포지션 본문에서 observe 를 불러, 다시 그려질 때마다(진행률 갱신 때마다) 새 요청 id 에 옵저버가 하나씩 쌓였다
    var observedId by remember { mutableStateOf<UUID?>(null) }
    DisposableEffect(observedId, lifecycleContext) {
        val id = observedId ?: return@DisposableEffect onDispose { }
        val liveData = WorkManager.getInstance(context).getWorkInfoByIdLiveData(id)
        val observer = Observer<WorkInfo?> { workInfo ->
            if (workInfo != null) {
                when (workInfo.state) {
                    WorkInfo.State.RUNNING -> {
                        val progress = workInfo.progress.getInt("progress", 0)

                        val progressText = when {
                            progress < 10 -> "Normal : $progress"
                            progress < 200 -> "first in IO : $progress"
                            progress < 3000 -> "first in IO in launch : $progress"
                            progress < 40000 -> "second in IO : $progress"
                            progress < 500000 -> "second in IO in launch : $progress"
                            progress < 6000000 -> "second in IO in IO : $progress"
                            else -> "second in IO in IO in launch : $progress"
                        }

                        workerResponseText = "Progress: $progressText"
                    }

                    WorkInfo.State.SUCCEEDED -> {
                        val finalProgress = workInfo.outputData.getInt("finalProgress", 0)
                        workerResponseText = "Work completed. Final progress: $finalProgress"
                    }

                    WorkInfo.State.FAILED -> {
                        workerResponseText = "Work failed"
                    }

                    else -> {
                        // 다른 상태 처리
                        workerResponseText = "else  case"
                    }
                }
            }
        }
        liveData.observe(lifecycleContext, observer)
        onDispose { liveData.removeObserver(observer) }
    }

    LazyColumn(modifier = Modifier.padding(horizontal = 20.dp)) {
        item {
            Spacer(modifier = Modifier.height(10.dp))

            Button(onClick = {
                // 매번 생성.
                val workRequest = OneTimeWorkRequestBuilder<BackGroundWorker>()
                    .setInputData(data)
                    .build()

                WorkManager.getInstance(context).enqueue(workRequest)
            }) {
                Text(text = "Call WorkManager")
            }

            Spacer(modifier = Modifier.height(10.dp))

            Button(onClick = {
                WorkManager.getInstance(context).enqueue(uniqueWorkRequest)
                workerRequestId.value = uniqueWorkRequest.id
            }) {
                Text(text = "Call Unique WorkManager")
            }

            Spacer(modifier = Modifier.height(10.dp))

            Button(onClick = {
                workerRequestId.value?.let { WorkManager.getInstance(context).cancelWorkById(it) }
//                WorkManager.getInstance(context).cancelAllWorkByTag(uniqueReplaceWorkTag)
            }) {
                Text(text = "Stop Unique WorkManager")
            }

            Spacer(modifier = Modifier.height(10.dp))

            Button(onClick = {
                WorkManager.getInstance(context).enqueueUniqueWork(
                    "uniqueWorkNameSample",
                    ExistingWorkPolicy.REPLACE,
                    uniqueReplaceWorkRequest
                )
                observedId = uniqueReplaceWorkRequest.id
//                WorkManager.getInstance(context).cancelUniqueWork("uniqueWorkNameSample")
            }) {
                Text(text = "Call Unique Replace WorkManager")
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = workerResponseText,
                fontSize = 16.sp,
                color = Color.White
            )

            Button(onClick = {
                WorkManager.getInstance(context)
                    .beginWith(uniqueReplaceWorkRequest)
                    .then(uniqueReplaceWorkRequest)
                    .enqueue()
            }) {
                Text(text = "The operation has not been confirmed. This is just sample code.")
            }
        }
    }
}