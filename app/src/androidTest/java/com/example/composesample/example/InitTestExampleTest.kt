package com.example.composesample.example

import android.content.pm.ActivityInfo
import android.util.Log
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.composesample.presentation.example.BlogExampleActivity
import com.example.composesample.presentation.example.component.architecture.development.init.InitTestExampleUI
import com.example.composesample.presentation.example.component.architecture.development.init.InitTestViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * InitTestExampleTest Class를 실행하는 경우,
 * 이하의 @Test 함수는 순차적으로 실행되지 않는다.
 *
 * 단언은 JUnit 것을 쓴다 — Kotlin 의 assert() 는 JVM 단언이 켜져 있을 때만 던지는데 기기(ART)에서는 꺼져 있어
 * 값이 틀려도 통과한다.
 *
 * 상태 검증 테스트들이 보는 [viewModel] 은 이 테스트가 직접 만든 인스턴스다. 화면(InitTestExampleUI)은 koinViewModel() 로
 * 자기 인스턴스를 따로 쓰므로, 이 테스트들이 확인하는 것은 화면이 아니라 ViewModel 의 초기화 횟수 규칙이다.
 */
@RunWith(AndroidJUnit4::class)
class InitTestExampleTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var viewModel: InitTestViewModel

    // @Test가 실행되기 전에 반드시 실행된다
    @Before
    fun setUp() {
        // ViewModel 초기화
        Log.d("TAG", "setUp Start")
        viewModel = InitTestViewModel()
        Log.d("TAG", "setUp Fin")
    }

    // 초기 UI 요소들이 제대로 존재하는지 검증
    @Test
    fun verify_initial_ui_elements_exist() {
        // When
        composeTestRule.setContent {
            InitTestExampleUI(onBackEvent = {})
        }

        // Then
        composeTestRule.onNodeWithText("Init Test Example")
            .assertExists()
            .assertIsDisplayed()

        // MainHeader 의 뒤로가기 아이콘 contentDescription 은 "Back" 이다.
        composeTestRule.onNodeWithContentDescription("Back")
            .assertExists()
            .assertIsDisplayed()
            .assertHasClickAction()
    }

    // 뒤로가기 버튼 클릭 시 콜백이 정상적으로 동작하는지 검증
    @Test
    fun verify_back_button_triggers_callback() {
        // Given
        var backButtonClicked = false

        // When
        composeTestRule.setContent {
            InitTestExampleUI(onBackEvent = { backButtonClicked = true })
        }

        // MainHeader 의 뒤로가기 아이콘 contentDescription 은 "Back" 이다.
        composeTestRule.onNodeWithContentDescription("Back")
            .performClick()

        // Then
        assertTrue("Back button click should trigger callback", backButtonClicked)
    }

    // LaunchedEffect가 트리거될 때 모든 로딩 상태를 검증
    @Test
    fun verify_all_loading_states_when_launched_effect_triggered() = runTest {
        // Given
        viewModel.changeLaunchedEffectLoading()

        // When
        composeTestRule.setContent {
            InitTestExampleUI(onBackEvent = {})
        }
        // isInitLoading을 구독하여 true로 설정
        viewModel.isInitLoading.first { it }

        // Then
        // StateFlow 값 검증
        assertTrue("LaunchedEffectLoading should be true", viewModel.isLaunchedEffectLoading.value)
        assertTrue("ViewModelInitLoading should be true", viewModel.isViewModelInitLoading.value)
        assertTrue("InitLoading should be true", viewModel.isInitLoading.value)

        // isTestLoadingCount 값 검증
        assertEquals("TestLoadingCount should be 3", 3, viewModel.testLoadingCount.value)

        verify_loading_count_increments_on_subsequent_trigger()
    }

    // test 작성 시, test 함수를 체이닝해서 사용하는 것은 좋지 않다. 하지만, 데이터 확인을 위해 추가하였다.
    // 후속 트리거 시 로딩 카운트가 증가하는지 검증
    private fun verify_loading_count_increments_on_subsequent_trigger() = runTest {
        // Given
        viewModel.changeLaunchedEffectLoading() // +1
        viewModel.isInitLoading.first { it } // collect가 해제되지 않으므로 동작 X

        // Then
        assertEquals("TestLoadingCount should be 4", 4, viewModel.testLoadingCount.value)

        verify_loading_count_after_viewmodel_reset()
    }

    // ViewModel 리셋 후 로딩 카운트를 검증
    private fun verify_loading_count_after_viewmodel_reset() = runTest {
        // Given
        val newViewModel = InitTestViewModel()

        // When
        newViewModel.changeLaunchedEffectLoading()
        newViewModel.isInitLoading.first { it }

        // Then
        assertEquals("Loading count should be 3 after ViewModel reset", 3, newViewModel.testLoadingCount.value)
    }

    // 화면 회전 후에도 로딩 상태가 유지되는지 검증
    @OptIn(ExperimentalAnimationApi::class)
    @Test
    fun verify_loading_state_persists_after_rotation() = runTest {
        // Given
        composeTestRule.setContent {
            InitTestExampleUI(onBackEvent = {})
        }
        viewModel.changeLaunchedEffectLoading()
        viewModel.isInitLoading.first { it }

        // When
        ActivityScenario.launch(BlogExampleActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            }

            // StateFlow 값이 업데이트될 때까지 대기
            viewModel.isInitLoading.first { it }

            // Then
            assertTrue("LaunchedEffect loading should remain true after rotation", viewModel.isLaunchedEffectLoading.value)
            assertEquals("Loading count should be 3 after rotation", 3, viewModel.testLoadingCount.value)
        }
    }

    // 새로운 트리거 발생 시 로딩 카운트가 일관성있게 유지되는지 검증
    @Test
    fun verify_loading_count_remains_consistent_on_new_trigger() = runTest {
        // Given
        viewModel.changeLaunchedEffectLoading()

        // When
        composeTestRule.setContent {
            InitTestExampleUI(onBackEvent = {})
        }
        viewModel.isInitLoading.first { it }

        // Then
        assertEquals("TestLoadingCount should be 3", 3, viewModel.testLoadingCount.value)
    }
}
