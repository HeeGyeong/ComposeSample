package com.example.composesample.presentation.example.component.system.platform.biometric

import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import androidx.biometric.BiometricPrompt
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.PrivateKey
import java.security.Signature
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

/**
 * #203 Class3 + CryptoObject — 인증을 통과해야만 쓸 수 있는 Keystore 키로 실제 암호화 · 서명을 한다.
 *
 * - 키는 매번 인증(timeout 0)을 요구하고 강한 생체(Class3)로만 풀린다. 새 지문이 등록되면 무효화된다(기본값을 명시).
 * - 준비(Cipher.init · Signature.initSign)는 인증 없이도 되지만, 실제 연산(doFinal · sign)은 그 객체를 CryptoObject 로 넘긴
 *   프롬프트가 성공한 뒤에만 된다. 인증 없이 부르면 예외 — [useWithoutAuth] 로 그 예외를 그대로 보여 준다.
 * - Keystore 는 기기에만 있어 JVM 단위 테스트가 없다. 결과는 에뮬레이터 실측(exampleGuide.kt).
 * - checked 예외를 던지는 연산을 람다로 넘기지 않는다 — debug(HotSwan)에서는 람다를 빠져나온 checked 예외가
 *   UndeclaredThrowableException 으로 한 겹 감싸여 release 와 다른 사슬이 보였다. 그래서 연산 종류는 [CryptoOp] 로 고른다.
 */
internal object BiometricCryptoLab {
    private const val KEYSTORE = "AndroidKeyStore"
    private const val AES_ALIAS = "biometric_lab_aes"
    private const val EC_ALIAS = "biometric_lab_ec"

    /** 카드의 두 연산 */
    enum class CryptoOp(val label: String) { ENCRYPT("암호화"), SIGN("서명") }

    /** 프롬프트에 실을 CryptoObject — 키가 없으면 만든다(화면 잠금 · 강한 생체 등록이 없거나 키가 무효화됐으면 여기서 예외) */
    fun prepare(op: CryptoOp): BiometricPrompt.CryptoObject = when (op) {
        CryptoOp.ENCRYPT -> BiometricPrompt.CryptoObject(encryptCipher())
        CryptoOp.SIGN -> BiometricPrompt.CryptoObject(signSignature())
    }

    /** 암호화 · 서명할 평문 — 12 B */
    private val PLAINTEXT = "hello-crypto".toByteArray()

    /** 인증 뒤 쓸 AES-GCM 암호화용 Cipher */
    private fun encryptCipher(): Cipher =
        Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, aesKey()) }

    /** 인증 뒤 쓸 ECDSA 서명용 Signature */
    private fun signSignature(): Signature =
        Signature.getInstance("SHA256withECDSA").apply { initSign(ecPrivateKey()) }

    /** 프롬프트 성공 뒤 — 돌려받은 Cipher 로 평문을 암호화한 결과 한 줄 */
    fun finishEncrypt(cipher: Cipher): String {
        val encrypted = cipher.doFinal(PLAINTEXT)
        // GCM 은 평문 길이 + 태그 16 B. IV 는 Keystore 가 init 때 정한다(12 B)
        return "암호문 ${encrypted.size} B(평문 ${PLAINTEXT.size} + 태그 ${encrypted.size - PLAINTEXT.size}) · IV ${cipher.iv?.size ?: 0} B"
    }

    /** 프롬프트 성공 뒤 — 돌려받은 Signature 로 서명하고, 공개 키로 검증한 결과 한 줄(검증은 인증이 필요 없다) */
    fun finishSign(signature: Signature): String {
        signature.update(PLAINTEXT)
        val signed = signature.sign()
        val publicKey = keyStore().getCertificate(EC_ALIAS).publicKey
        val verified = Signature.getInstance("SHA256withECDSA").run {
            initVerify(publicKey)
            update(PLAINTEXT)
            verify(signed)
        }
        return "서명 ${signed.size} B · 공개 키로 검증 $verified"
    }

    /** 프롬프트 없이 같은 연산을 바로 해 본다 — 준비는 되고 연산에서 막히는지, 어떤 예외인지 */
    fun useWithoutAuth(): List<String> {
        val encrypt = try {
            "성공(예상 밖) — " + finishEncrypt(encryptCipher())
        } catch (e: Exception) {
            describe(e)
        }
        val sign = try {
            "성공(예상 밖) — " + finishSign(signSignature())
        } catch (e: Exception) {
            describe(e)
        }
        return listOf("Cipher.doFinal: $encrypt", "Signature.sign: $sign")
    }

    /** 두 키를 지운다 — 무효화된 키를 다시 만들 때 */
    fun deleteKeys(): String {
        val store = keyStore()
        val deleted = listOf(AES_ALIAS, EC_ALIAS).filter { store.containsAlias(it) }
        deleted.forEach { store.deleteEntry(it) }
        return if (deleted.isEmpty()) "지울 키 없음" else "키 삭제: ${deleted.joinToString()}"
    }

    /** 예외를 '클래스: 메시지 ← 원인' 사슬 한 줄로 — 화면 카드와 로그가 같은 글을 쓴다 */
    fun describe(error: Throwable): String = generateSequence(error) { it.cause }
        .take(3)
        // 원격 예외(SecurityException 등)는 메시지에 원격 스택이 줄바꿈으로 붙어 온다 — 첫 줄만
        .joinToString(" ← ") { "${it.javaClass.simpleName}: ${it.message?.lineSequence()?.first()?.take(90)}" }

    private fun keyStore(): KeyStore = KeyStore.getInstance(KEYSTORE).apply { load(null) }

    private fun aesKey(): SecretKey {
        (keyStore().getKey(AES_ALIAS, null) as? SecretKey)?.let { return it }
        val spec = KeyGenParameterSpec.Builder(
            AES_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .requireStrongBiometricEveryUse()
            .build()
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE)
            .apply { init(spec) }
            .generateKey()
    }

    private fun ecPrivateKey(): PrivateKey {
        (keyStore().getKey(EC_ALIAS, null) as? PrivateKey)?.let { return it }
        val spec = KeyGenParameterSpec.Builder(EC_ALIAS, KeyProperties.PURPOSE_SIGN)
            .setDigests(KeyProperties.DIGEST_SHA256)
            .requireStrongBiometricEveryUse()
            .build()
        return KeyPairGenerator.getInstance(KeyProperties.KEY_ALGORITHM_EC, KEYSTORE)
            .apply { initialize(spec) }
            .generateKeyPair()
            .private
    }

    /** 매번 인증 · 강한 생체만 · 새 지문 등록 시 무효화 */
    private fun KeyGenParameterSpec.Builder.requireStrongBiometricEveryUse(): KeyGenParameterSpec.Builder {
        setUserAuthenticationRequired(true)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            setUserAuthenticationParameters(0, KeyProperties.AUTH_BIOMETRIC_STRONG)
        } else {
            // API 30 미만은 timeout -1 이 '매번 인증(생체)' 의 뜻
            @Suppress("DEPRECATION")
            setUserAuthenticationValidityDurationSeconds(-1)
        }
        setInvalidatedByBiometricEnrollment(true)
        return this
    }
}
