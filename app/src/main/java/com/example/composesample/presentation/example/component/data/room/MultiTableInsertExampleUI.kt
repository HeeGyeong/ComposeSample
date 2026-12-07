package com.example.composesample.presentation.example.component.data.room

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.composesample.presentation.MainHeader
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun MultiTableInsertExampleUI(onBackEvent: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // 예제용 in-memory DB — Composition 동안만 유지
    val db = remember { MultiTableInsertDatabase.create(context) }
    // 화면을 떠날 때 닫는다 — 닫지 않으면 들어올 때마다 새 인메모리 DB 가 생기고 연결 · 실행기가 GC 에만 맡겨진다
    DisposableEffect(db) { onDispose { db.close() } }
    val repo = remember { MultiTableInsertRepository(db) }

    var snapshot by remember { mutableStateOf<TableSnapshot?>(null) }
    var lastResult by remember { mutableStateOf<String?>(null) }
    var counter by remember { mutableIntStateOf(0) }

    // 초기 스냅샷 로드
    LaunchedEffect(Unit) { snapshot = repo.snapshot() }

    val refresh: suspend () -> Unit = { snapshot = repo.snapshot() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF5F5F5))
            .verticalScroll(rememberScrollState())
    ) {
        // 상단 바
        MainHeader(
            title = "Multi-Table Inserts in Room",
            onBackIconClicked = onBackEvent
        )

        // 설명
        SectionCard(title = "패턴 요약") {
            Text(
                """
                • BaseInsertDao<T> 인터페이스로 @Insert 시그니처를 공통화
                  → 자식 DAO 4개 (Author/Post/Tag/PostTag) 가 보일러플레이트 없이 insert/insertAll 재사용
                • db.withTransaction { ... } 으로 다중 테이블 insert 를 원자적으로 묶음
                  → 트랜잭션 도중 예외 발생 시 모든 테이블 변경 롤백
                • In-memory DB 사용 (화면을 다시 열면 초기화)
                """.trimIndent(),
                fontSize = 13.sp,
                fontFamily = FontFamily.Monospace
            )
        }

        // 카운트 표시
        SectionCard(title = "테이블 상태") {
            val s = snapshot
            if (s == null) {
                Text("로딩 중…", fontSize = 13.sp)
            } else {
                Text("Author : ${s.authorCount}", fontSize = 13.sp)
                Text("Post   : ${s.postCount}", fontSize = 13.sp)
                Text("Tag    : ${s.tagCount}", fontSize = 13.sp)
                Text("PostTag: ${s.postTagCount}", fontSize = 13.sp)
                Spacer(Modifier.height(8.dp))
                if (s.posts.isNotEmpty()) {
                    Text("최근 Post:", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    s.posts.take(3).forEach {
                        Text("  #${it.id} authorId=${it.authorId} \"${it.title}\"", fontSize = 11.sp)
                    }
                }
            }
        }

        // 액션 버튼
        SectionCard(title = "액션") {
            Button(
                onClick = {
                    scope.launch {
                        counter += 1
                        val author = AuthorEntity(
                            name = "Author #$counter",
                            email = "author$counter@example.com"
                        )
                        val post = PostEntity(
                            authorId = 0, // Repository 에서 실제 authorId 로 교체됨
                            title = "Post Title #$counter",
                            body = "Body of post #$counter"
                        )
                        val tags = listOf(
                            TagEntity(label = "kotlin-$counter"),
                            TagEntity(label = "room-$counter"),
                            TagEntity(label = "compose-$counter")
                        )
                        runCatching {
                            repo.publishPost(author, post, tags)
                        }.onFailure {
                            // 취소는 실패가 아니다 — runCatching 은 Throwable 을 잡으므로 다른 처리보다 먼저 다시 던진다
                            if (it is CancellationException) throw it
                        }.onSuccess { result ->
                            lastResult = "✅ 성공: authorId=${result.authorId}, " +
                                "postId=${result.postId}, tagIds=${result.tagIds}"
                        }.onFailure { e ->
                            lastResult = "❌ 실패: ${e.message}"
                        }
                        refresh()
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Multi-Table Insert (Author + Post + 3 Tags + CrossRef)") }

            Spacer(Modifier.height(8.dp))

            Button(
                onClick = {
                    scope.launch {
                        counter += 1
                        val author = AuthorEntity(
                            name = "FailAuthor #$counter",
                            email = "fail$counter@example.com"
                        )
                        val post = PostEntity(
                            authorId = 0,
                            title = "Will be rolled back #$counter",
                            body = ""
                        )
                        runCatching {
                            repo.publishPost(
                                author = author,
                                post = post,
                                tags = listOf(TagEntity(label = "rollback-$counter")),
                                forceFailure = true
                            )
                        }.onFailure {
                            // 취소는 실패가 아니다 — runCatching 은 Throwable 을 잡으므로 다른 처리보다 먼저 다시 던진다
                            if (it is CancellationException) throw it
                        }.onSuccess {
                            lastResult = "예상과 다름: 성공해선 안 됨"
                        }.onFailure { e ->
                            lastResult = "✅ 롤백 검증: \"${e.message}\" — author/post 모두 미반영"
                        }
                        refresh()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE57373))
            ) { Text("의도적 실패 → 트랜잭션 롤백 검증") }

            Spacer(Modifier.height(8.dp))

            Button(
                onClick = {
                    scope.launch {
                        repo.clearAll()
                        lastResult = "🧹 모든 테이블 초기화"
                        refresh()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF9E9E9E))
            ) { Text("모두 삭제") }
        }

        // 결과
        SectionCard(title = "마지막 실행 결과") {
            Text(lastResult ?: "—", fontSize = 12.sp, fontFamily = FontFamily.Monospace)
        }

        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        shape = RoundedCornerShape(8.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Column(modifier = Modifier.padding(top = 4.dp)) { content() } // 여러 자식이 겹치지 않게 세로로 — Box 면 모두 같은 자리에 그려진다
        }
    }
}
