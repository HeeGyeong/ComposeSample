package com.example.composesample.presentation.example.component.system.platform.biometric

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.content.pm.PermissionInfo
import android.hardware.biometrics.PromptVerticalListContentView
import android.os.Build
import androidx.biometric.AuthenticationRequest
import androidx.biometric.AuthenticationRequest.Companion.biometricRequest
import androidx.biometric.AuthenticationResult
import androidx.biometric.AuthenticationResultCallback
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators
import androidx.biometric.BiometricPrompt
import androidx.biometric.PromptContentItemBulletedText
import androidx.biometric.PromptContentItemPlainText
import androidx.biometric.compose.rememberAuthenticationLauncher
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.composesample.R

@Composable
fun BiometricAuthExampleUI(onBackEvent: () -> Unit) {
    val context = LocalContext.current

    // 시스템 가용성 진단 (Class2 + DeviceCredential 기준)
    val availability = remember {
        diagnoseAvailability(BiometricManager.from(context))
    }

    // 마지막 결과 / 시도 실패 카운트
    var lastResult by remember { mutableStateOf("아직 시도하지 않음") }
    var lastResultColor by remember { mutableStateOf(Color(0xFFB0BEC5)) }
    val attemptLog = remember { mutableStateListOf<String>() }
    // #203 Crypto 카드 전용 — 인증 뒤 연산 결과 · 인증 없이 써 본 결과
    var cryptoNote by remember { mutableStateOf("") }
    // Class3(강한 생체)만으로 인증할 수 있는지 — Crypto 카드의 버튼 조건
    val strongCode = remember {
        BiometricManager.from(context).canAuthenticate(Authenticators.BIOMETRIC_STRONG)
    }
    val advancedPermission = remember { advancedPermissionStatus(context) }

    fun pushLog(message: String) {
        attemptLog.add(0, message)
        if (attemptLog.size > 8) attemptLog.removeAt(attemptLog.size - 1)
    }

    val resultCallback = remember {
        object : AuthenticationResultCallback {
            override fun onAuthResult(result: AuthenticationResult) {
                when (result) {
                    is AuthenticationResult.Success -> {
                        // #203 Class3 + CryptoObject 요청이면 돌려받은 Cipher/Signature 로 실제 연산까지 한다
                        val cryptoLine = result.crypto?.let { finishCrypto(it) }
                        lastResult = "✅ 성공 (authType=${result.authType})" + (cryptoLine?.let { " — $it" } ?: "")
                        lastResultColor = Color(0xFF66BB6A)
                        pushLog("Success — authType=${result.authType}" + (cryptoLine?.let { " · $it" } ?: ""))
                        if (cryptoLine != null) cryptoNote = cryptoLine
                    }
                    is AuthenticationResult.Error -> {
                        lastResult = "❌ 에러 [${result.errorCode}] ${result.errString}"
                        lastResultColor = Color(0xFFEF5350)
                        pushLog("Error[${result.errorCode}]: ${result.errString}")
                    }
                    // alpha06+ 신규 — CustomOption 폴백을 누르면 Error 가 아니라 이 분기로 온다
                    is AuthenticationResult.CustomFallbackSelected -> {
                        lastResult = "↪ 사용자 지정 폴백 선택: ${result.fallback.text}"
                        lastResultColor = Color(0xFF4FC3F7)
                        pushLog("CustomFallbackSelected: ${result.fallback.text}")
                    }
                }
            }

            override fun onAuthAttemptFailed() {
                // 시스템 UI에 이미 "Not recognized"가 표시되므로 통계 용도만
                pushLog("Attempt failed (잘못된 지문/얼굴)")
            }
        }
    }

    val launcher = rememberAuthenticationLauncher(resultCallback)

    // 시나리오 1: Class2 + 폴백 없음 → 라이브러리가 기본 취소 버튼을 붙인다
    // (alpha05 의 NegativeButton("취소") 는 alpha06+ 에서 internal DefaultCancel 로 바뀌어 앱이 만들 수 없다)
    val basicRequest = remember {
        biometricRequest("기본 생체 인증") {
            setSubtitle("등록된 생체 정보로 인증해 주세요")
            setMinStrength(AuthenticationRequest.Biometric.Strength.Class2)
        }
    }

    // 시나리오 2: Class2 + DeviceCredential 폴백 (PIN/Pattern/Password로 폴백)
    val credentialFallbackRequest = remember {
        biometricRequest(
            "보안 인증",
            AuthenticationRequest.Biometric.Fallback.DeviceCredential
        ) {
            setSubtitle("생체 인증 또는 화면 잠금 자격 증명")
            setMinStrength(AuthenticationRequest.Biometric.Strength.Class2)
        }
    }

    // 시나리오 3: Class3 강력 인증 (Crypto와 결합 가능, 단 API 28/29에서 DeviceCredential과 동시 사용 불가)
    val strongRequest = remember {
        biometricRequest("강력 인증 (Class3)") {
            setSubtitle("결제·키 보호 등 민감 동작에 사용")
            setMinStrength(AuthenticationRequest.Biometric.Strength.Class3())
        }
    }

    // 시나리오 4 (alpha06+): 앱이 처리하는 사용자 지정 폴백 1개 — 누르면 CustomFallbackSelected 로 돌아온다
    val customOptionRequest = remember {
        biometricRequest(
            "사용자 지정 폴백",
            AuthenticationRequest.Biometric.Fallback.CustomOption(
                "비밀번호로 로그인",
                AuthenticationRequest.Biometric.Fallback.ICON_TYPE_PASSWORD
            )
        ) {
            setSubtitle("폴백 버튼을 누르면 앱의 비밀번호 로그인으로 넘어간다")
            setMinStrength(AuthenticationRequest.Biometric.Strength.Class2)
        }
    }

    // 시나리오 5 (alpha06+): 폴백 여러 개(최대 4)
    // Android 16 QPR2(SDK_INT_FULL 3600001) 이상에서만 전부 표시되고, 그 미만에서는 첫 번째만 쓰이고 나머지는 버려진다
    val multiFallbackRequest = remember {
        biometricRequest(
            "폴백 여러 개",
            AuthenticationRequest.Biometric.Fallback.CustomOption(
                "비밀번호로 로그인",
                AuthenticationRequest.Biometric.Fallback.ICON_TYPE_PASSWORD
            ),
            AuthenticationRequest.Biometric.Fallback.CustomOption(
                "QR 코드로 로그인",
                AuthenticationRequest.Biometric.Fallback.ICON_TYPE_QR_CODE
            )
        ) {
            setMinStrength(AuthenticationRequest.Biometric.Strength.Class2)
        }
    }

    // ===== #203 1.4.0 본문 · 로고 · Class3 + CryptoObject =====

    // 시나리오 6: 본문 — PlainText 는 PromptInfo.description 으로 어느 API 에서나 보이고,
    // VerticalList 는 contentView 로 넘어가 API 35+ 에서만 보인다(그 아래는 contentView 를 통째로 넘기지 않아 목록의 설명까지 사라진다)
    val plainBodyRequest = remember {
        biometricRequest("본문 — PlainText") {
            setSubtitle("부제는 그대로")
            setContent(AuthenticationRequest.BodyContent.PlainText("결제 2건을 승인합니다 — 합계 12,000원"))
            setMinStrength(AuthenticationRequest.Biometric.Strength.Class2)
        }
    }
    val listBodyRequest = remember {
        biometricRequest("본문 — VerticalList") {
            setSubtitle("부제는 그대로")
            setContent(
                AuthenticationRequest.BodyContent.VerticalList(
                    "승인할 항목",
                    listOf(
                        PromptContentItemBulletedText("커피 4,500원"),
                        PromptContentItemBulletedText("샌드위치 7,500원"),
                        PromptContentItemPlainText("합계 12,000원")
                    )
                )
            )
            setMinStrength(AuthenticationRequest.Biometric.Strength.Class2)
        }
    }
    val overCountListRequest = remember {
        biometricRequest("본문 — 항목 21개") {
            setContent(
                AuthenticationRequest.BodyContent.VerticalList(
                    "플랫폼 한도보다 한 개 많다",
                    (1..21).map { PromptContentItemBulletedText("항목 $it") }
                )
            )
            setMinStrength(AuthenticationRequest.Biometric.Strength.Class2)
        }
    }
    val overLengthListRequest = remember {
        biometricRequest("본문 — 641자 항목") {
            setContent(
                AuthenticationRequest.BodyContent.VerticalList(
                    "항목 하나가 플랫폼 한도보다 한 글자 길다",
                    listOf(PromptContentItemPlainText("가".repeat(641)))
                )
            )
            setMinStrength(AuthenticationRequest.Biometric.Strength.Class2)
        }
    }

    // 시나리오 7: SET_BIOMETRIC_DIALOG_ADVANCED 권한이 필요한 두 가지 — 추가 옵션 버튼 본문 · 로고
    // MissingPermission 억제: 일반 앱은 받을 수 없는 권한(signature|privileged)이라 매니페스트에 넣지 않고,
    // 권한 없이 launch() 하면 SecurityException 이 난다는 것을 보여 주는 것이 이 카드의 목적이다(launchGuarded 로 잡음)
    @SuppressLint("MissingPermission")
    val moreOptionsRequest = remember {
        biometricRequest("본문 — 추가 옵션 버튼") {
            setContent(
                AuthenticationRequest.BodyContent.ContentViewWithMoreOptionsButton(
                    "추가 옵션을 누르면 앱이 다른 방법을 보여 준다"
                )
            )
            setMinStrength(AuthenticationRequest.Biometric.Strength.Class2)
        }
    }
    @SuppressLint("MissingPermission") // 위와 같은 이유 — 권한 없는 호출의 결과가 실측 대상
    val logoRequest = remember {
        biometricRequest("로고") {
            setLogoRes(R.mipmap.ic_launcher)
            setLogoDescription("ComposeSample")
            setMinStrength(AuthenticationRequest.Biometric.Strength.Class2)
        }
    }

    // 시나리오 6 · 7 은 launch() 를 감싼다 — VerticalList 한도(API 35+ 플랫폼 빌더)를 넘기면 launch() 안에서 바로
    // IllegalArgumentException 이 난다(라이브러리 빌더는 검사하지 않는다). 잡지 않으면 앱이 죽는다
    fun launchGuarded(request: AuthenticationRequest) {
        try {
            launcher.launch(request)
        } catch (e: RuntimeException) {
            lastResult = "💥 launch() 에서 예외 — ${BiometricCryptoLab.describe(e)}"
            lastResultColor = Color(0xFFFF7043)
            pushLog("launch() 예외: ${BiometricCryptoLab.describe(e)}")
        }
    }

    // 시나리오 8: Class3 + CryptoObject — 클릭할 때마다 새 Cipher/Signature 를 준비해 요청에 싣는다
    // (준비를 람다로 넘기지 않는다 — debug 에서 람다를 빠져나온 checked 예외가 한 겹 감싸이므로 BiometricCryptoLab.CryptoOp 로 고른다)
    fun launchCrypto(op: BiometricCryptoLab.CryptoOp) {
        val crypto = try {
            BiometricCryptoLab.prepare(op)
        } catch (e: Exception) {
            // 화면 잠금 · 강한 생체가 없거나 키가 무효화됐으면 준비 단계에서 예외
            val line = "준비 실패 — ${BiometricCryptoLab.describe(e)}"
            cryptoNote = line
            pushLog("${op.label}: $line")
            return
        }
        launcher.launch(
            biometricRequest("Class3 + CryptoObject — ${op.label}") {
                setSubtitle("인증해야 키가 풀린다")
                setMinStrength(AuthenticationRequest.Biometric.Strength.Class3(crypto))
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF263238))
    ) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF37474F))
                .padding(horizontal = 8.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBackEvent) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White
                )
            }
            Text(
                text = "Biometric Auth in Compose",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Default
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            AvailabilityCard(availability)

            Spacer(modifier = Modifier.height(16.dp))

            ResultCard(text = lastResult, accent = lastResultColor)

            Spacer(modifier = Modifier.height(16.dp))

            ScenarioCard(
                title = "1) 기본 인증 (Class2, 폴백 없음)",
                description = "폴백을 주지 않으면 라이브러리가 시스템 문구의 기본 취소 버튼을 붙인다. 누르면 Error로 종료. (1.4.0 알파 초기의 NegativeButton 은 alpha06 에서 internal 이 되어 정식 1.4.0 에는 없다)",
                buttonLabel = "기본 인증 시작",
                enabled = availability.canAuthenticate,
                onClick = { launcher.launch(basicRequest) }
            )

            Spacer(modifier = Modifier.height(12.dp))

            ScenarioCard(
                title = "2) DeviceCredential 폴백 (PIN/Pattern)",
                description = "지문 등 생체 실패 시 화면 잠금 자격 증명으로 폴백. 생체 미등록 기기에서도 동작 가능.",
                buttonLabel = "자격 증명 폴백 인증",
                enabled = true, // DeviceCredential 폴백이 있으므로 NONE_ENROLLED여도 시도 가능
                onClick = { launcher.launch(credentialFallbackRequest) }
            )

            Spacer(modifier = Modifier.height(12.dp))

            ScenarioCard(
                title = "3) 강력 인증 (Class3)",
                description = "Crypto Object와 결합 가능한 Class3(Strong). 결제·키 보호 등 민감 동작에 사용. API 28/29에서 DeviceCredential 폴백과 동시 사용 불가.",
                buttonLabel = "강력 인증 시작",
                enabled = availability.canAuthenticate,
                onClick = { launcher.launch(strongRequest) }
            )

            Spacer(modifier = Modifier.height(12.dp))

            ScenarioCard(
                title = "4) 사용자 지정 폴백 (CustomOption)",
                description = "폴백 버튼을 앱이 처리한다. 누르면 Error 가 아니라 CustomFallbackSelected 결과가 온다. 폴백이 1개면 기존 좌측 버튼 자리에 표시된다.",
                buttonLabel = "사용자 지정 폴백 인증",
                enabled = availability.canAuthenticate,
                onClick = { launcher.launch(customOptionRequest) }
            )

            Spacer(modifier = Modifier.height(12.dp))

            ScenarioCard(
                title = "5) 폴백 여러 개 (최대 4)",
                description = "Android 16 QPR2 이상에서만 목록 전체가 표시된다. 그 미만(예: API 33)에서는 첫 번째 폴백('비밀번호로 로그인')만 쓰이고 나머지는 조용히 버려진다(바이트코드 확인). 5개 이상이면 요청 생성 단계에서 IllegalArgumentException, DeviceCredential 은 하나만 허용.",
                buttonLabel = "폴백 여러 개 인증",
                enabled = availability.canAuthenticate,
                onClick = { launcher.launch(multiFallbackRequest) }
            )

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "1.4.0 본문 · 로고 · Crypto",
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))

            ScenarioActionsCard(
                title = "6) 본문 — PlainText vs VerticalList",
                description = "PlainText 는 어느 API 에서나 설명 줄로 보인다. VerticalList 는 API 35+ 에서만 목록으로 보이고, " +
                    "그 아래에서는 라이브러리가 contentView 를 넘기지 않아 목록의 설명까지 사라진다(제목 · 부제만 남음). " +
                    "한도는 라이브러리가 아니라 플랫폼 빌더가 본다 — 항목 수를 넘기면 launch() 가 바로 IllegalArgumentException" +
                    "(잡지 않으면 크래시, API 35 미만에서는 그냥 지나감), 글자 수를 넘긴 항목은 640자 + '...' 로 잘린다.",
                note = "이 기기 SDK_INT=${Build.VERSION.SDK_INT} · " + verticalListLimits(),
                actions = listOf(
                    ScenarioAction("PlainText 본문", availability.canAuthenticate) { launchGuarded(plainBodyRequest) },
                    ScenarioAction("VerticalList 본문", availability.canAuthenticate) { launchGuarded(listBodyRequest) },
                    ScenarioAction("항목 21개", availability.canAuthenticate) { launchGuarded(overCountListRequest) },
                    ScenarioAction("641자 항목", availability.canAuthenticate) { launchGuarded(overLengthListRequest) }
                )
            )

            Spacer(modifier = Modifier.height(12.dp))

            ScenarioActionsCard(
                title = "7) 추가 옵션 버튼 · 로고 — 권한이 필요한 두 가지",
                description = "ContentViewWithMoreOptionsButton 과 setLogoRes/Bitmap 은 SET_BIOMETRIC_DIALOG_ADVANCED 권한" +
                    "(signature|privileged — 일반 앱은 받을 수 없다)이 있어야 한다. 없으면 launch() 가 바로 SecurityException" +
                    "(잡지 않으면 크래시). API 35 미만은 둘 다 넘기지 않아 그냥 지나간다. 앱 아이콘 · 이름은 권한 없이도 기본으로 보이고, " +
                    "권한이 있는 앱에서 추가 옵션을 누르면 Error 22 로 끝난다.",
                note = advancedPermission,
                actions = listOf(
                    ScenarioAction("추가 옵션 버튼 본문", availability.canAuthenticate) { launchGuarded(moreOptionsRequest) },
                    ScenarioAction("로고", availability.canAuthenticate) { launchGuarded(logoRequest) }
                )
            )

            Spacer(modifier = Modifier.height(12.dp))

            ScenarioActionsCard(
                title = "8) Class3 + CryptoObject — 실제 암호화 · 서명",
                description = "Keystore 키(매번 인증 · 강한 생체만 · 새 지문 등록 시 무효화)로 Cipher/Signature 를 준비해 Class3(crypto) 에 싣고, " +
                    "성공 결과의 crypto 로 연산한다. 프롬프트 없이 같은 연산을 하면 'Key user not authenticated'. " +
                    "생체가 없으면 키 생성부터, 지문을 하나 더 등록하면 준비 단계에서 KeyPermanentlyInvalidatedException — 키를 지우고 다시 만든다. " +
                    "operationHandle 은 Cipher/Signature 로 만든 객체에선 0이다(CryptoObject(operationHandle) 은 API 35+, " +
                    "KeyAgreement 생성자는 API 36.1+).",
                note = "BIOMETRIC_STRONG 코드 $strongCode" + if (cryptoNote.isNotEmpty()) "\n$cryptoNote" else "",
                actions = listOf(
                    ScenarioAction("암호화 (AES-GCM)", strongCode == BiometricManager.BIOMETRIC_SUCCESS) {
                        launchCrypto(BiometricCryptoLab.CryptoOp.ENCRYPT)
                    },
                    ScenarioAction("서명 (ECDSA)", strongCode == BiometricManager.BIOMETRIC_SUCCESS) {
                        launchCrypto(BiometricCryptoLab.CryptoOp.SIGN)
                    },
                    ScenarioAction("인증 없이 써 보기", true) {
                        cryptoNote = BiometricCryptoLab.useWithoutAuth().joinToString("\n")
                        pushLog("인증 없이: $cryptoNote")
                    },
                    ScenarioAction("키 지우기", true) {
                        cryptoNote = BiometricCryptoLab.deleteKeys()
                        pushLog(cryptoNote)
                    }
                )
            )

            Spacer(modifier = Modifier.height(20.dp))

            HorizontalDivider(color = Color(0xFF455A64))

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "이벤트 로그",
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))

            if (attemptLog.isEmpty()) {
                Text(
                    text = "(아직 이벤트 없음)",
                    color = Color(0xFF90A4AE),
                    fontSize = 13.sp
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                ) {
                    items(attemptLog) { entry ->
                        Text(
                            text = "• $entry",
                            color = Color(0xFFCFD8DC),
                            fontSize = 13.sp,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AvailabilityCard(availability: AvailabilityState) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF37474F))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "🔐 BiometricManager 진단",
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = availability.statusMessage,
                color = if (availability.canAuthenticate) Color(0xFF81C784) else Color(0xFFFFB74D),
                fontSize = 13.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "원시 코드: ${availability.rawCode}",
                color = Color(0xFFB0BEC5),
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun ResultCard(text: String, accent: Color) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF37474F))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "최근 결과",
                color = Color(0xFFB0BEC5),
                fontSize = 13.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = text,
                color = accent,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun ScenarioCard(
    title: String,
    description: String,
    buttonLabel: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF37474F))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = description,
                color = Color(0xFFCFD8DC),
                fontSize = 13.sp
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onClick,
                enabled = enabled,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF1976D2),
                    disabledContainerColor = Color(0xFF455A64)
                ),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(text = buttonLabel, color = Color.White)
            }
        }
    }
}

/** 버튼이 여러 개인 시나리오 카드의 버튼 하나 */
private data class ScenarioAction(val label: String, val enabled: Boolean, val onClick: () -> Unit)

@Composable
private fun ScenarioActionsCard(
    title: String,
    description: String,
    note: String,
    actions: List<ScenarioAction>
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF37474F))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(6.dp))
            Text(text = description, color = Color(0xFFCFD8DC), fontSize = 13.sp)
            Spacer(modifier = Modifier.height(6.dp))
            Text(text = note, color = Color(0xFFFFE082), fontSize = 12.sp, fontFamily = FontFamily.Monospace)
            actions.forEach { action ->
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = action.onClick,
                    enabled = action.enabled,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF1976D2),
                        disabledContainerColor = Color(0xFF455A64)
                    ),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(text = action.label, color = Color.White)
                }
            }
        }
    }
}

/** 성공 결과에 실린 CryptoObject 로 실제 연산을 하고 한 줄로 돌려준다 */
private fun finishCrypto(crypto: BiometricPrompt.CryptoObject): String = try {
    val cipher = crypto.cipher
    val signature = crypto.signature
    val done = when {
        cipher != null -> BiometricCryptoLab.finishEncrypt(cipher)
        signature != null -> BiometricCryptoLab.finishSign(signature)
        else -> "crypto 는 왔지만 Cipher/Signature 가 없음"
    }
    // API 35+ 는 Keystore 연산 핸들도 읽힌다 — CryptoObject(operationHandle) 생성자가 받는 값
    if (Build.VERSION.SDK_INT >= 35) "$done · operationHandle=${crypto.operationHandle}" else done
} catch (e: Exception) {
    "연산 실패 — ${BiometricCryptoLab.describe(e)}"
}

/** 플랫폼의 VerticalList 한도(API 35+) */
private fun verticalListLimits(): String =
    if (Build.VERSION.SDK_INT >= 35) {
        "플랫폼 한도: 항목 ${PromptVerticalListContentView.getMaxItemCount()}개 · " +
            "항목당 ${PromptVerticalListContentView.getMaxEachItemCharacterNumber()}자"
    } else {
        "API 35 미만 — 목록이 보이지 않는다"
    }

/** SET_BIOMETRIC_DIALOG_ADVANCED — 이 앱이 가졌는지 · 시스템이 정한 보호 수준 */
private fun advancedPermissionStatus(context: Context): String {
    val name = "android.permission.SET_BIOMETRIC_DIALOG_ADVANCED"
    val granted = context.checkSelfPermission(name) == PackageManager.PERMISSION_GRANTED
    val level = try {
        val info = context.packageManager.getPermissionInfo(name, 0)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            protectionText(info.protection, info.protectionFlags)
        } else {
            @Suppress("DEPRECATION")
            "protectionLevel=0x${Integer.toHexString(info.protectionLevel)}"
        }
    } catch (e: PackageManager.NameNotFoundException) {
        "이 OS 에 없는 권한"
    }
    return "권한 ${if (granted) "있음" else "없음"} · $level"
}

private fun protectionText(base: Int, flags: Int): String {
    val baseText = when (base) {
        PermissionInfo.PROTECTION_NORMAL -> "normal"
        PermissionInfo.PROTECTION_DANGEROUS -> "dangerous"
        PermissionInfo.PROTECTION_SIGNATURE -> "signature"
        else -> "base=$base"
    }
    val flagText = buildList {
        if (flags and PermissionInfo.PROTECTION_FLAG_PRIVILEGED != 0) add("privileged")
        if (flags and PermissionInfo.PROTECTION_FLAG_DEVELOPMENT != 0) add("development")
    }
    return "보호 수준 " + (listOf(baseText) + flagText).joinToString("|")
}

private data class AvailabilityState(
    val canAuthenticate: Boolean,
    val statusMessage: String,
    val rawCode: Int
)

private fun diagnoseAvailability(manager: BiometricManager): AvailabilityState {
    val authenticators = Authenticators.BIOMETRIC_WEAK or Authenticators.DEVICE_CREDENTIAL
    val code = manager.canAuthenticate(authenticators)
    val (ok, msg) = when (code) {
        BiometricManager.BIOMETRIC_SUCCESS ->
            true to "사용 가능 — 등록된 생체/자격 증명 확인됨"
        BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE ->
            false to "하드웨어 없음 — DeviceCredential 폴백만 사용 가능"
        BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE ->
            false to "하드웨어 일시 불가 — 잠시 후 재시도"
        BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED ->
            false to "등록된 생체 정보 없음 — 시스템 설정에서 등록 필요"
        BiometricManager.BIOMETRIC_ERROR_SECURITY_UPDATE_REQUIRED ->
            false to "보안 업데이트 필요"
        BiometricManager.BIOMETRIC_ERROR_UNSUPPORTED ->
            false to "현재 인증자 조합 미지원"
        BiometricManager.BIOMETRIC_STATUS_UNKNOWN ->
            false to "상태 알 수 없음"
        else ->
            false to "알 수 없는 코드"
    }
    return AvailabilityState(canAuthenticate = ok, statusMessage = msg, rawCode = code)
}
