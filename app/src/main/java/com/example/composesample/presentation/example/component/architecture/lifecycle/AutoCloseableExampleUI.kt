package com.example.composesample.presentation.example.component.architecture.lifecycle

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.CardDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.composesample.presentation.MainHeader
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

@Composable
fun AutoCloseableExampleUI(
    onBackEvent: () -> Unit,
    viewModel: AutoCloseableExampleViewModel = koinViewModel()
) {
    val items by viewModel.items.collectAsStateWithLifecycle()
    val customers by viewModel.customers.collectAsStateWithLifecycle()
    val networkStatus by viewModel.networkStatus.collectAsStateWithLifecycle()
    val serviceStatus by viewModel.serviceStatus.collectAsStateWithLifecycle()
    val lastClosedService by viewModel.lastClosedService.collectAsStateWithLifecycle()

    // 현재 시간을 표시하여 UI가 살아있음을 보여줌
    var currentTime by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            currentTime = System.currentTimeMillis()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        MainHeader(
            title = "AutoCloseable ViewModel",
            onBackIconClicked = onBackEvent
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item { LiveDemoCard(currentTime) }
            item {
                ManualCloseControlCard(
                    onCloseService = viewModel::forceCloseService,
                    onSimulateClear = viewModel::simulateViewModelClear,
                    lastClosedService = lastClosedService
                )
            }
            item { ServiceStatusCard(serviceStatus) }
            item { ItemsServiceCard(items, viewModel::addItem) }
            item { CustomersServiceCard(customers, viewModel::addCustomer) }
            item {
                NetworkServiceCard(
                    networkStatus,
                    viewModel::connectNetwork,
                    viewModel::disconnectNetwork
                )
            }
            item { ClearRulesCard() }
        }
    }
}

@Composable
private fun LiveDemoCard(currentTime: Long) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "🎬 실시간 데모",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFD32F2F)
            )

            Spacer(modifier = Modifier.height(12.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                color = Color(0xFFD32F2F).copy(alpha = 0.1f)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp)
                ) {
                    Text(
                        text = "⏱️ UI 활성 시간: ${currentTime % 100000}ms",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFFD32F2F),
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "아래에서 각 서비스가 백그라운드에서 자동으로 데이터를 업데이트하는 것을 확인하세요",
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                color = Color(0xFFFFF3E0)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp)
                ) {
                    Text(
                        text = "📋 테스트 방법:",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFE65100)
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    listOf(
                        "1️⃣ 아래로 스크롤하여 자동 업데이트되는 데이터 확인",
                        "2️⃣ ItemsService: 5초마다 자동 추가",
                        "3️⃣ CustomersService: 7초마다 DB 동기화",
                        "4️⃣ NetworkService: 연결 시 3초마다 메시지 수신",
                        "5️⃣ 뒤로가기 → Logcat에서 🔴 close() 로그 확인"
                    ).forEach { step ->
                        Row(
                            modifier = Modifier.padding(vertical = 2.dp)
                        ) {
                            Text(
                                text = step,
                                fontSize = 12.sp,
                                color = Color(0xFF666666),
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ManualCloseControlCard(
    onCloseService: (String) -> Unit,
    onSimulateClear: () -> Unit,
    lastClosedService: String?
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF8E1)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "🎮 수동 제어 패널",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFF57C00)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "각 서비스를 수동으로 close()하거나, clear() 가 하는 일(등록 순서대로 close)을 흉내 낼 수 있습니다. 진짜 clear() 는 맨 아래 카드에서 잰다",
                fontSize = 12.sp,
                color = Color.Gray
            )

            Spacer(modifier = Modifier.height(12.dp))

            // 개별 서비스 종료 버튼들
            Text(
                text = "개별 서비스 종료:",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFFF57C00)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onCloseService("ItemsService") },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE65100)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("🛒", fontSize = 16.sp)
                        Text("Items", color = Color.White, fontSize = 10.sp)
                    }
                }

                Button(
                    onClick = { onCloseService("CustomersService") },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("👥", fontSize = 16.sp)
                        Text("Customers", color = Color.White, fontSize = 10.sp)
                    }
                }

                Button(
                    onClick = { onCloseService("NetworkService") },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7B1FA2)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("🌐", fontSize = 16.sp)
                        Text("Network", color = Color.White, fontSize = 10.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // ViewModel Clear 시뮬레이션
            Button(
                onClick = onSimulateClear,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F)),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Clear",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    "🔴 clear() 흉내 — 세 서비스 close() (onCleared 는 빈 훅)",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // 마지막 종료된 서비스 표시
            lastClosedService?.let { service ->
                Spacer(modifier = Modifier.height(12.dp))

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFFD32F2F).copy(alpha = 0.1f)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = "Closed",
                            tint = Color(0xFFD32F2F),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "✅ $service.close() 호출됨! → Logcat 확인",
                            fontSize = 12.sp,
                            color = Color(0xFFD32F2F),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ServiceStatusCard(serviceStatus: Map<String, ServiceStatusInfo>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E8)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "📊 서비스 상태 모니터링",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF388E3C)
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "AutoCloseable 서비스들의 실시간 상태를 확인할 수 있습니다:",
                fontSize = 14.sp,
                color = Color.Gray
            )

            Spacer(modifier = Modifier.height(16.dp))

            serviceStatus.values.forEach { status ->
                ServiceStatusItem(status)
                Spacer(modifier = Modifier.height(8.dp))
            }

            Spacer(modifier = Modifier.height(8.dp))

            val allActive = serviceStatus.values.all { it.isActive }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                color = if (allActive)
                    Color(0xFF388E3C).copy(alpha = 0.1f)
                else
                    Color(0xFFD32F2F).copy(alpha = 0.1f)
            ) {
                Text(
                    text = if (allActive)
                        "✅ 모든 서비스 활성화 중 → 뒤로가기 시 자동으로 close() 호출됨"
                    else
                        "🔴 일부 서비스가 종료되었습니다",
                    modifier = Modifier.padding(12.dp),
                    fontSize = 12.sp,
                    color = if (allActive) Color(0xFF388E3C) else Color(0xFFD32F2F),
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun ServiceStatusItem(status: ServiceStatusInfo) {
    val animatedSize by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (status.isActive) 12f else 8f,
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
            stiffness = androidx.compose.animation.core.Spring.StiffnessLow
        )
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (status.isActive) Color.White else Color(0xFFFFEBEE),
                RoundedCornerShape(8.dp)
            )
            .border(
                width = if (status.isActive) 0.dp else 2.dp,
                color = if (status.isActive) Color.Transparent else Color(0xFFD32F2F),
                shape = RoundedCornerShape(8.dp)
            )
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(animatedSize.dp)
                .background(
                    color = if (status.isActive) Color(0xFF4CAF50) else Color(0xFFD32F2F),
                    shape = CircleShape
                )
        )

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = status.name,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = if (status.isActive) Color(0xFF388E3C) else Color(0xFFD32F2F)
            )
            Text(
                text = status.description,
                fontSize = 12.sp,
                color = Color.Gray
            )
        }

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (status.isActive)
                Color(0xFF4CAF50).copy(alpha = 0.1f)
            else
                Color(0xFFD32F2F).copy(alpha = 0.2f)
        ) {
            Text(
                text = if (status.isActive) "🟢 Active" else "🔴 Closed",
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                fontSize = 12.sp,
                color = if (status.isActive) Color(0xFF4CAF50) else Color(0xFFD32F2F),
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun ItemsServiceCard(items: List<String>, onAddItem: (String) -> Unit) {
    val newItemState = rememberTextFieldState()
    val newItem = newItemState.text.toString()

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3E0)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.ShoppingCart,
                    contentDescription = "Items",
                    tint = Color(0xFFE65100),
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "🛒 ItemsService",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFE65100)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "CoroutineScope를 관리하는 서비스입니다. close() 시 scope.cancel() 호출",
                fontSize = 12.sp,
                color = Color.Gray
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    state = newItemState,
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("새 아이템 입력", fontSize = 12.sp) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFFE65100)
                    )
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        if (newItem.isNotBlank()) {
                            onAddItem(newItem)
                            newItemState.clearText()
                        }
                    },
                    modifier = Modifier
                        .background(Color(0xFFE65100), CircleShape)
                        .size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "Add",
                        tint = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "현재 아이템 (${items.size}개):",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFFE65100)
                )
                Text(
                    text = "⏱️ 5초마다 자동 추가",
                    fontSize = 11.sp,
                    color = Color(0xFFFF9800),
                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (items.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFFFFF3E0)
                ) {
                    Text(
                        text = "⏳ 로딩 중...",
                        modifier = Modifier.padding(12.dp),
                        fontSize = 13.sp,
                        color = Color.Gray,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                items.takeLast(5).forEach { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.White, RoundedCornerShape(8.dp))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = "Item",
                            tint = Color(0xFF4CAF50),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = item,
                            fontSize = 13.sp,
                            color = Color(0xFF333333),
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                }

                if (items.size > 5) {
                    Text(
                        text = "... 그 외 ${items.size - 5}개 아이템",
                        fontSize = 11.sp,
                        color = Color.Gray,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CustomersServiceCard(customers: List<String>, onAddCustomer: (String) -> Unit) {
    val newCustomerState = rememberTextFieldState()
    val newCustomer = newCustomerState.text.toString()

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.Person,
                    contentDescription = "Customers",
                    tint = Color(0xFFD32F2F),
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "👥 CustomersService",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFD32F2F)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "데이터베이스 연결을 관리하는 서비스입니다. close() 시 연결 종료",
                fontSize = 12.sp,
                color = Color.Gray
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    state = newCustomerState,
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("새 고객 입력", fontSize = 12.sp) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFFD32F2F)
                    )
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        if (newCustomer.isNotBlank()) {
                            onAddCustomer(newCustomer)
                            newCustomerState.clearText()
                        }
                    },
                    modifier = Modifier
                        .background(Color(0xFFD32F2F), CircleShape)
                        .size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "Add",
                        tint = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "현재 고객 (${customers.size}명):",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFFD32F2F)
                )
                Text(
                    text = "⏱️ 7초마다 DB 동기화",
                    fontSize = 11.sp,
                    color = Color(0xFFE91E63),
                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (customers.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFFFFEBEE)
                ) {
                    Text(
                        text = "⏳ DB 연결 중...",
                        modifier = Modifier.padding(12.dp),
                        fontSize = 13.sp,
                        color = Color.Gray,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                customers.takeLast(5).forEach { customer ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.White, RoundedCornerShape(8.dp))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Person,
                            contentDescription = "Customer",
                            tint = Color(0xFF4CAF50),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = customer,
                            fontSize = 13.sp,
                            color = Color(0xFF333333),
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                }

                if (customers.size > 5) {
                    Text(
                        text = "... 그 외 ${customers.size - 5}명",
                        fontSize = 11.sp,
                        color = Color.Gray,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun NetworkServiceCard(
    status: String,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF3E5F5)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = "Network",
                    tint = Color(0xFF7B1FA2),
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "🌐 NetworkService",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF7B1FA2)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "네트워크 연결을 관리하는 서비스입니다. close() 시 연결 종료",
                fontSize = 12.sp,
                color = Color.Gray
            )

            Spacer(modifier = Modifier.height(12.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                color = Color.White
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "연결 상태",
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = status,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (status.contains("Connected")) Color(0xFF4CAF50) else Color(
                            0xFFD32F2F
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onConnect,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("연결", color = Color.White)
                }

                Button(
                    onClick = onDisconnect,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Disconnect",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("종료", color = Color.White)
                }
            }
        }
    }
}

// ==================== 실제 clear() 로 재는 닫힘 규칙 (#207) ====================

@Composable
private fun ClearRulesCard() {
    val scope = rememberCoroutineScope()
    var runs by remember { mutableStateOf<List<ClearRun>>(emptyList()) }
    var running by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFE8EAF6)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "🧪 실제 clear() 로 재기 — 키 자원 · 닫힘 순서 · scope 주입",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF283593)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "시나리오마다 새 ViewModelStore 에 ViewModel 을 만들고 store.clear() 를 부른다 — ViewModel.clear() 는 internal 이라 " +
                    "앱이 부를 수 있는 진짜 경로가 이것이다. 무엇이 어떤 순서로 닫혔는지 적는다.",
                fontSize = 12.sp,
                color = Color(0xFF555555),
                lineHeight = 17.sp
            )
            Spacer(modifier = Modifier.height(10.dp))
            ClearScenario.entries.forEach { scenario ->
                Text(text = scenario.label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF37474F))
                LabCodeBlock(scenario.code)
                Spacer(modifier = Modifier.height(6.dp))
            }
            Button(
                onClick = {
                    if (!running) {
                        running = true
                        scope.launch {
                            val sync = ClearScenario.entries
                                .filter { it != ClearScenario.SHARED_SCOPE }
                                .map { runClearScenario(it) }
                            runs = sync + runSharedScope()
                            running = false
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF3949AB)),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(if (running) "실행 중…" else "7가지 실행", color = Color.White, fontSize = 13.sp)
            }

            if (runs.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                runs.forEach { run ->
                    Text(text = run.scenario.label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF283593))
                    run.lines.forEach { line ->
                        Text(
                            text = line,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            color = if (line.startsWith("close(") || line.contains("취소")) Color(0xFFC62828) else Color(0xFF424242),
                            lineHeight = 15.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
                Text(
                    text = "clear() 는 키 자원을 넣은 순서대로 → 생성자 · 키 없는 자원을 넣은 순서대로 닫은 뒤 onCleared() 를 부른다(역순이 아니다). " +
                        "기본 viewModelScope 는 처음 읽은 순간 키 자원 자리에 들어가고, 생성자로 주입한 scope 는 맨 먼저 취소된다 — " +
                        "어느 쪽이든 onCleared() 에서는 이미 취소돼 있어 거기서 launch 하면 돌지 않는다.",
                    fontSize = 12.sp,
                    color = Color(0xFF424242),
                    lineHeight = 17.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "같은 키로 다시 넣으면 이전 자원이 그 자리에서 닫히고, clear 가 시작된 뒤 넣은 자원은 바로 닫힌다. " +
                        "다만 clear 는 키 맵을 비우지 않아 getCloseable 이 닫힌 자원을 그대로 돌려준다 — 확장 속성이 clear 뒤에 불리면 새로 만들지 않고 닫힌 것을 쓴다. " +
                        "잠금 없는 확장 속성은 두 스레드가 처음 읽을 때 둘 다 만들어 한쪽이 쥔 것이 닫힌다(viewModelScope 는 전역 잠금으로 감쌈). " +
                        "주입한 scope 는 clear 때 함께 취소되므로 applicationScope 같은 공유 scope 를 넘기면 다른 ViewModel 의 작업까지 끝난다.",
                    fontSize = 11.sp,
                    color = Color(0xFF757575),
                    lineHeight = 16.sp
                )
            }
        }
    }
}

/** 코드는 접히면 읽기 어려워 가로 스크롤로 원문 모양을 유지한다 */
@Composable
private fun LabCodeBlock(text: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .background(Color(0xFF263238), RoundedCornerShape(6.dp))
            .horizontalScroll(rememberScrollState())
            .padding(10.dp)
    ) {
        Text(text = text, fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = Color(0xFFECEFF1), lineHeight = 15.sp)
    }
}
