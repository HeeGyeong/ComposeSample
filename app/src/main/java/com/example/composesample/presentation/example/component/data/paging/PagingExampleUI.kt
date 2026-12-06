package com.example.composesample.presentation.example.component.data.paging

import android.util.Log
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import com.example.composesample.presentation.MainHeader
import org.koin.androidx.compose.koinViewModel

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun PagingExampleUI(
    onBackEvent: () -> Unit,
) {
    val viewModelStoreOwner = checkNotNull(LocalViewModelStoreOwner.current)
    val pagingViewModel = koinViewModel<PagingViewModel>(viewModelStoreOwner = viewModelStoreOwner)
    val pagingItems = pagingViewModel.pagingDataFlow.collectAsLazyPagingItems()

    LaunchedEffect(key1 = pagingItems.itemCount) {
        Log.d("PagingLog", "itemCount: ${pagingItems.itemCount}")
    }

    PullToRefreshBox(
        // 새로고침 중인지는 Paging 이 안다 — 직접 true → false 로 바꾸면 같은 프레임에 끝나 표시가 보이지 않는다
        isRefreshing = pagingItems.loadState.refresh is LoadState.Loading,
        onRefresh = { pagingItems.refresh() },
        modifier = Modifier
            .fillMaxSize()
            .background(color = Color.White)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(color = Color.White)
        ) {
            stickyHeader {
                MainHeader(
                    title = "Paging Example",
                    onBackIconClicked = onBackEvent
                )
            }

            items(
                count = pagingItems.itemCount,
                key = { index -> pagingItems.peek(index)?.hashCode() ?: index }   // peek — [] 는 접근 기록을 남겨 추가 로드를 부른다
            ) { index ->
                pagingItems[index]?.let { item ->
                    Text(text = "Item: $item", fontSize = 40.sp)

                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                }
            }

            when (pagingItems.loadState.append) {
                is LoadState.Loading -> {
                    item {
                        CircularProgressIndicator()
                    }
                }

                is LoadState.Error -> {
                    item {
                        Text(
                            text = "에러 발생",
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(8.dp)
                                .clickable { pagingItems.retry() }
                        )
                    }
                }

                else -> Unit
            }
        }
    }
}