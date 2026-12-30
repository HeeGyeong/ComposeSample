package com.example.composesample.di

import com.example.composesample.presentation.example.BlogExampleViewModel
import com.example.composesample.presentation.example.component.architecture.lifecycle.savedstate.SavedStateLayerViewModel
import com.example.composesample.presentation.example.component.ui.dynamic.A2uiDemoViewModel
import com.example.coordinator.CoordinatorViewModel
import com.example.composesample.presentation.example.component.architecture.development.concurrency.CoroutineBridgesViewModel
import com.example.composesample.presentation.example.component.architecture.development.init.InitTestViewModel
import com.example.composesample.presentation.example.component.architecture.development.type.TypeExampleViewModel
import com.example.composesample.presentation.example.component.architecture.development.test.PowerAssertViewModel
import com.example.composesample.presentation.example.component.architecture.development.tracing.CoroutineTracingViewModel
import com.example.composesample.presentation.example.component.architecture.development.tracing.RecompositionTracingViewModel
import com.example.composesample.presentation.example.component.architecture.development.tracing.ProfilingManagerViewModel
import com.example.composesample.presentation.example.component.system.ai.appfunctions.AppFunctionsViewModel
import com.example.composesample.presentation.example.component.system.platform.webview.WebContentViewModel
import com.example.composesample.presentation.example.component.architecture.pattern.compositionLocal.CompositionLocalViewModel
import com.example.composesample.presentation.example.component.architecture.pattern.mvi.MVIExampleViewModel
import com.example.composesample.presentation.example.component.architecture.pattern.molecule.MoleculePresenterViewModel
import com.example.composesample.presentation.example.component.architecture.state.SnapshotFlowExampleViewModel
import com.example.composesample.presentation.example.component.architecture.lifecycle.AutoCloseableExampleViewModel
import com.example.composesample.presentation.example.component.architecture.lifecycle.ComposeLifecycleOwnerViewModel
import com.example.composesample.presentation.example.component.data.cache.KtorHttpCacheViewModel
import com.example.composesample.presentation.example.component.data.download.RangeDownloadViewModel
import com.example.composesample.presentation.example.component.data.outbox.OutboxViewModel
import com.example.composesample.presentation.example.component.data.storage.DataStoreViewModel
import com.example.composesample.presentation.example.component.system.deeplink.DeepLinkReceiveViewModel
import com.example.composesample.presentation.example.component.system.platform.language.AppLocaleViewModel
import com.example.composesample.presentation.example.component.architecture.lifecycle.RealItemsService
import com.example.composesample.presentation.example.component.architecture.lifecycle.RealCustomersService
import com.example.composesample.presentation.example.component.architecture.lifecycle.RealNetworkService
import com.example.composesample.presentation.example.component.data.api.ApiExampleUseCaseViewModel
import com.example.composesample.presentation.example.component.data.api.ApiExampleViewModel
import com.example.composesample.presentation.example.component.data.cache.DataCacheViewModel
import com.example.composesample.presentation.example.component.data.paging.PagingViewModel
import com.example.composesample.presentation.example.component.data.paging.RemoteMediatorViewModel
import com.example.composesample.presentation.example.component.data.repository.AdvancedRepositoryPatternViewModel
import com.example.composesample.presentation.example.component.data.sse.SSEViewModel
import com.example.composesample.presentation.example.component.system.platform.file.SafFileSelectionViewModel
import com.example.composesample.presentation.example.component.system.platform.process.MultiProcessViewModel
import com.example.composesample.presentation.example.component.system.platform.powersave.BackgroundRestrictionViewModel
import com.example.composesample.presentation.example.component.system.platform.exitinfo.ProcessExitAnalysisViewModel
import com.example.composesample.presentation.example.component.system.security.SecurityStateViewModel
import com.example.composesample.presentation.example.component.system.background.workmanager.PeriodicPolicyViewModel
import com.example.composesample.presentation.example.component.system.background.workmanager.PeriodicScheduleViewModel
import com.example.composesample.presentation.example.component.system.background.workmanager.WorkEventListenerViewModel
import com.example.composesample.presentation.example.component.system.security.AppSecurityViewModel
import com.example.composesample.presentation.example.component.system.security.RequestSigningViewModel
import org.koin.android.ext.koin.androidApplication
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.core.qualifier.named
import org.koin.dsl.module

val viewModelModule: Module = module {
    viewModel {
        ApiExampleViewModel(
            application = get(),
            postApiInterface = get(named("post")),
            ktorClient = get(named("jsonplaceholder"))
        )
    }

    viewModel { BlogExampleViewModel(get(), get()) }
    viewModel { ApiExampleUseCaseViewModel(get(), get()) }
    viewModel { DataCacheViewModel(get()) }
    viewModel { AdvancedRepositoryPatternViewModel(get(), get()) }

    viewModel { MVIExampleViewModel(get()) }
    viewModel { SSEViewModel() }
    viewModel { AppSecurityViewModel() }
    viewModel { RequestSigningViewModel() }
    // WorkManager 인스턴스를 얻어야 하므로 Application 컨텍스트를 주입한다
    viewModel { WorkEventListenerViewModel(androidApplication()) }
    // WorkManager 인스턴스를 얻어야 하므로 Application 컨텍스트를 주입한다
    viewModel { PeriodicPolicyViewModel(androidApplication()) }
    // WorkManager 인스턴스를 얻어야 하므로 Application 컨텍스트를 주입한다
    viewModel { PeriodicScheduleViewModel(androidApplication()) }
    // PowerManager·ActivityManager·UsageStatsManager 와 브로드캐스트 등록에 Application 컨텍스트가 필요하다
    viewModel { BackgroundRestrictionViewModel(androidApplication()) }
    // ActivityManager·SharedPreferences 에 Application 컨텍스트가 필요하다
    viewModel { ProcessExitAnalysisViewModel(androidApplication()) }
    // SecurityPatchState 가 Context 로 PackageManager·시스템 서비스를 쓴다
    viewModel { SecurityStateViewModel(androidApplication()) }
    viewModel { CompositionLocalViewModel() }
    viewModel { InitTestViewModel() }
    viewModel { PagingViewModel() }
    // Room 파일 DB 를 생성해야 하므로 Application 컨텍스트를 주입한다
    viewModel { RemoteMediatorViewModel(androidApplication()) }
    viewModel { TypeExampleViewModel() }
    viewModel { SafFileSelectionViewModel() }
    viewModel { SnapshotFlowExampleViewModel() }
    viewModel { ComposeLifecycleOwnerViewModel() }
    viewModel { KtorHttpCacheViewModel() }
    viewModel { RangeDownloadViewModel(androidApplication()) }
    // Room 파일 DB·WorkManager 를 써야 하므로 Application 컨텍스트를 주입한다
    viewModel { OutboxViewModel(androidApplication()) }
    // filesDir 의 DataStore 파일과 SharedPreferences 를 열어야 하므로 Application 컨텍스트를 주입한다
    viewModel { DataStoreViewModel(androidApplication()) }
    // SharedPreferences 저장소를 열어야 하므로 Application 컨텍스트를 주입한다
    viewModel { DeepLinkReceiveViewModel(androidApplication()) }
    // LocaleManager 시스템 서비스를 얻어야 하므로 Application 컨텍스트를 주입한다
    viewModel { AppLocaleViewModel(androidApplication()) }
    // 서비스를 bind 해야 하므로 Application 컨텍스트를 주입한다
    viewModel { MultiProcessViewModel(androidApplication()) }
    viewModel { PowerAssertViewModel() }
    // TraceDriver(프로세스 이름)와 filesDir 의 트레이스 파일에 Application 컨텍스트가 필요하다
    viewModel { CoroutineTracingViewModel(androidApplication()) }
    viewModel { RecompositionTracingViewModel(androidApplication()) }
    // filesDir(결과 파일)와 ProfilingManager 시스템 서비스 조회에 Application 컨텍스트가 필요하다
    viewModel { ProfilingManagerViewModel(androidApplication()) }
    // AppFunctionManager.getInstance(context) · 패키지 이름에 Application 컨텍스트가 필요하다(#169)
    viewModel { AppFunctionsViewModel(androidApplication()) }
    // A2UI 기본 카탈로그의 함수(openUrl)가 Application 컨텍스트를 쥔다
    viewModel { A2uiDemoViewModel(androidApplication()) }
    // 웹 세션(WebContent)을 액티비티 재생성 너머로 보관 — 예제를 닫으면 onCleared 에서 close()(#170)
    viewModel { WebContentViewModel() }
    viewModel { CoroutineBridgesViewModel() }
    viewModel { MoleculePresenterViewModel() }
    // SavedStateHandle 은 koinViewModel 이 넘긴 CreationExtras 로 만든다(예제 owner 의 레지스트리에 실린다 — #208)
    viewModel { SavedStateLayerViewModel(get()) }
    viewModel { CoordinatorViewModel(get(), get()) }
    viewModel {
        AutoCloseableExampleViewModel(
            RealItemsService(),
            RealCustomersService(),
            RealNetworkService()
        )
    }
}