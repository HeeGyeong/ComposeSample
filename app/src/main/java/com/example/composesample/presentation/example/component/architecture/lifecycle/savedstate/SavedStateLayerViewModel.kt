package com.example.composesample.presentation.example.component.architecture.lifecycle.savedstate

import android.os.Process
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.serialization.saved
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * SavedStateHandle.saved { } 위임 하나를 쥔 ViewModel — 같은 클래스를 세 owner 에 만들어 프로세스 종료 뒤 복원을 비교한다.
 * - 위임은 처음 읽을 때 handle.setSavedStateProvider(key, 위임) 을 걸고, 실제 인코딩은 저장 순간(saveState)에 한다
 * - restoredAtCreation: 만들어지는 순간 handle 에 이 키가 있었나 — 프로세스가 죽었다 살아난 복원이면 true 여야 한다
 */
internal class SavedStateLayerViewModel(private val handle: SavedStateHandle) : ViewModel() {

    val restoredAtCreation: Boolean = handle.contains(FILTER_KEY)
    val createdInPid: Int = Process.myPid()

    private var filter by handle.saved(key = FILTER_KEY) { SearchFilterV1() }

    private val _current = MutableStateFlow(filter)
    val current: StateFlow<SearchFilterV1> = _current.asStateFlow()

    fun update(next: SearchFilterV1) {
        filter = next
        _current.value = next
    }

    fun handleKeys(): List<String> = handle.keys().sorted()

    companion object {
        const val FILTER_KEY = "filter"
    }
}
