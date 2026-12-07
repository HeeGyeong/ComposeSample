package com.example.composesample.presentation.example

import android.app.Application
import com.example.core.BaseViewModel
import com.example.core.navigation.Navigation
import com.example.composesample.presentation.example.model.ExampleObject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update


/**
 * Example 추가 시 Data Update 필요
 */
class BlogExampleViewModel(
    private val navigation: Navigation,
    application: Application
) : BaseViewModel(navigation, application) {
    val toast = MutableStateFlow("")
    fun sendToastMessage(message: String) {
        toast.update { message }
    }

    private val _exampleObjectList = MutableStateFlow<List<ExampleObject>>(emptyList())
    val exampleObjectList: StateFlow<List<ExampleObject>> = _exampleObjectList.asStateFlow()

    private val _subCategoryList = MutableStateFlow<List<ExampleObject>>(emptyList())
    val subCategoryList: StateFlow<List<ExampleObject>> = _subCategoryList.asStateFlow()

    private val _searchText = MutableStateFlow("")
    val searchText: StateFlow<String> = _searchText.asStateFlow()

    private val _previewExampleData = MutableStateFlow("")
    val previewExampleData: StateFlow<String> = _previewExampleData.asStateFlow()

    val searchExampleList = searchText.combine(exampleObjectList) { query, list ->
        when {
            query.isBlank() -> list
            // 제목과 설명 모두에서 찾는다 — 예제가 230개를 넘어 제목만으로는 찾기 어렵다
            else -> list.filter {
                it.title.contains(query, ignoreCase = true) || it.description.contains(query, ignoreCase = true)
            }
        }
    }

    fun initExampleObject() {
        _exampleObjectList.update { exampleObjectList() }
    }

    fun setSubCategoryList(
        filter: String,
    ) {
        _subCategoryList.update {
            subCategoryList()
                .filter {
                    it.subCategory == filter
                }
        }
    }

    fun onSearchTextChange(text: String) {
        _searchText.value = text
    }

    fun reverseExampleList() {
        _exampleObjectList.update { it.reversed() }
    }

    fun setPreviewExampleData(message: String) {
        _previewExampleData.update { message }
    }
}