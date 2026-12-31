package com.example.composesample.presentation.example.component.system.security.tls

import java.io.DataInputStream
import java.io.InputStream

/** ClientHello 가 key_share 로 미리 보낸 공개 키 한 개 */
data class KeyShare(val group: Int, val bytes: Int)

/**
 * TLS 연결의 첫 메시지에서 키 교환과 관련된 부분만 읽은 것.
 * @param handshakeBytes 핸드셰이크 메시지 길이(레코드 머리 5바이트는 뺀 값)
 * @param groups supported_groups — 클라이언트가 받아들이는 키 교환 방식, 앞이 우선
 * @param keyShares key_share — 왕복을 줄이려고 미리 보낸 공개 키
 * @param versions supported_versions — 없으면(TLS 1.2 이하만 제안) 빈 목록
 */
data class ClientHello(
    val handshakeBytes: Int,
    val groups: List<Int>,
    val keyShares: List<KeyShare>,
    val versions: List<Int>
) {
    val offersPostQuantum: Boolean get() = groups.any { it in POST_QUANTUM_GROUPS }
}

private const val RECORD_HANDSHAKE = 22
private const val CLIENT_HELLO = 1
private const val EXT_SUPPORTED_GROUPS = 10
private const val EXT_SUPPORTED_VERSIONS = 43
private const val EXT_KEY_SHARE = 51

const val GROUP_X25519_MLKEM768 = 0x11EC

private val GROUP_NAMES = mapOf(
    0x0017 to "P-256",
    0x0018 to "P-384",
    0x0019 to "P-521",
    0x001D to "X25519",
    GROUP_X25519_MLKEM768 to "X25519MLKEM768",
    0x6399 to "X25519Kyber768Draft00"
)

private val POST_QUANTUM_GROUPS = setOf(GROUP_X25519_MLKEM768, 0x6399)

/** GREASE(RFC 8701) — 서버가 모르는 값을 무시하는지 보려고 일부러 섞는 0x?A?A 값 */
fun isGrease(value: Int): Boolean = value and 0x0F0F == 0x0A0A && value shr 8 == value and 0xFF

fun groupName(group: Int): String = when {
    isGrease(group) -> "GREASE"
    else -> GROUP_NAMES[group] ?: "0x%04X".format(group)
}

private class ByteReader(private val bytes: ByteArray, var position: Int = 0, private val end: Int = bytes.size) {
    val hasMore: Boolean get() = position < end
    fun u8(): Int {
        require(position < end) { "ClientHello 가 중간에서 끊김" }
        return bytes[position++].toInt() and 0xFF
    }
    fun u16(): Int = (u8() shl 8) or u8()
    fun u24(): Int = (u8() shl 16) or u16()
    fun skip(count: Int) {
        require(count <= end - position) { "ClientHello 가 중간에서 끊김" }
        position += count
    }
    fun slice(count: Int): ByteReader {
        val start = position
        skip(count)
        return ByteReader(bytes, start, start + count)
    }
}

/** 핸드셰이크 메시지가 다 올 때까지 읽는다 — TCP 조각이나 TLS 레코드 여러 개로 나뉘어도 된다. 레코드 머리를 포함한 원문을 돌려준다 */
fun readClientHelloRecords(input: InputStream): ByteArray {
    val data = DataInputStream(input)
    var raw = ByteArray(0)
    var payload = ByteArray(0)
    while (payload.size < 4 || payload.size < 4 + ByteReader(payload, 1).u24()) {
        val header = ByteArray(5).also(data::readFully)
        require(header[0].toInt() == RECORD_HANDSHAKE) { "TLS 핸드셰이크 레코드가 아님" }
        val body = ByteArray(ByteReader(header, 3).u16()).also(data::readFully)
        raw += header + body
        payload += body
    }
    return raw
}

/** 받은 바이트로 ClientHello 를 해석한다. 덜 왔으면 [IllegalArgumentException] */
fun parseClientHello(records: ByteArray): ClientHello {
    var payload = ByteArray(0)
    val recordReader = ByteReader(records)
    while (recordReader.hasMore) {
        require(recordReader.u8() == RECORD_HANDSHAKE) { "TLS 핸드셰이크 레코드가 아님" }
        recordReader.skip(2)
        val length = recordReader.u16()
        val start = recordReader.position
        recordReader.skip(length)
        payload += records.copyOfRange(start, start + length)
    }
    val message = ByteReader(payload)
    require(message.u8() == CLIENT_HELLO) { "ClientHello 가 아님" }
    val body = message.slice(message.u24())
    body.skip(2 + 32) // legacy_version, random
    body.skip(body.u8()) // session id
    body.skip(body.u16()) // cipher suites
    body.skip(body.u8()) // compression methods

    var groups = emptyList<Int>()
    var shares = emptyList<KeyShare>()
    var versions = emptyList<Int>()
    val extensions = if (body.hasMore) body.slice(body.u16()) else body
    while (extensions.hasMore) {
        val type = extensions.u16()
        val content = extensions.slice(extensions.u16())
        when (type) {
            EXT_SUPPORTED_GROUPS -> groups = content.slice(content.u16()).list { u16() }
            EXT_SUPPORTED_VERSIONS -> versions = content.slice(content.u8()).list { u16() }
            EXT_KEY_SHARE -> shares = content.slice(content.u16()).list {
                val group = u16()
                KeyShare(group, u16().also(::skip))
            }
        }
    }
    return ClientHello(payload.size, groups, shares, versions)
}

private fun <T> ByteReader.list(read: ByteReader.() -> T): List<T> = buildList { while (hasMore) add(read()) }
