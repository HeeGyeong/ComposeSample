package com.example.composesample.example

import com.example.composesample.presentation.example.component.system.security.tls.GROUP_X25519_MLKEM768
import com.example.composesample.presentation.example.component.system.security.tls.KeyShare
import com.example.composesample.presentation.example.component.system.security.tls.groupName
import com.example.composesample.presentation.example.component.system.security.tls.isGrease
import com.example.composesample.presentation.example.component.system.security.tls.parseClientHello
import com.example.composesample.presentation.example.component.system.security.tls.readClientHelloRecords
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream

/**
 * ClientHello 해석기(#211)
 * given : 손으로 만든 ClientHello 바이트
 * when : 레코드 하나 · 여러 개 · 중간에서 끊긴 상태로 해석한다
 * then : 그룹 · 키 크기를 읽고, 덜 온 메시지는 예외로 알린다
 */
class ClientHelloParserTest {

    private fun u16(value: Int) = byteArrayOf((value shr 8).toByte(), value.toByte())
    private fun extension(type: Int, content: ByteArray) = u16(type) + u16(content.size) + content

    private fun message(): ByteArray {
        val groups = u16(0x5A5A) + u16(GROUP_X25519_MLKEM768) + u16(0x001D)
        val shares = u16(GROUP_X25519_MLKEM768) + u16(1216) + ByteArray(1216) + u16(0x001D) + u16(32) + ByteArray(32)
        val extensions = extension(10, u16(groups.size) + groups) +
            extension(43, byteArrayOf(2) + u16(0x0304)) +
            extension(51, u16(shares.size) + shares)
        val body = u16(0x0303) + ByteArray(32) + byteArrayOf(0) + u16(2) + u16(0x1301) + byteArrayOf(1, 0) +
            u16(extensions.size) + extensions
        return byteArrayOf(1, 0) + u16(body.size) + body
    }

    private fun record(payload: ByteArray) = byteArrayOf(22, 3, 1) + u16(payload.size) + payload

    @Test
    fun reads_groups_shares_and_versions() {
        val hello = parseClientHello(record(message()))
        assertEquals(listOf("GREASE", "X25519MLKEM768", "X25519"), hello.groups.map(::groupName))
        assertEquals(listOf(KeyShare(GROUP_X25519_MLKEM768, 1216), KeyShare(0x001D, 32)), hello.keyShares)
        assertEquals(listOf(0x0304), hello.versions)
        assertEquals(message().size, hello.handshakeBytes)
        assertTrue(hello.offersPostQuantum)
    }

    @Test
    fun joins_message_split_over_two_records() {
        val message = message()
        val records = record(message.copyOfRange(0, 700)) + record(message.copyOfRange(700, message.size))
        // 뒤에 다른 바이트가 더 있어도 ClientHello 까지만 읽는다
        val received = readClientHelloRecords(ByteArrayInputStream(records + byteArrayOf(1, 2, 3)))
        assertArrayEquals(records, received)
        assertEquals(parseClientHello(record(message)), parseClientHello(received))
    }

    @Test
    fun truncated_message_is_reported() {
        val records = record(message())
        assertThrows(IllegalArgumentException::class.java) { parseClientHello(records.copyOf(1_000)) }
        assertThrows(IllegalArgumentException::class.java) { parseClientHello(record(message().copyOf(500))) }
    }

    @Test
    fun grease_needs_matching_bytes() {
        assertTrue(isGrease(0xFAFA))
        assertFalse(isGrease(0x1A2A))
        assertFalse(isGrease(0x001D))
        assertEquals("0x0100", groupName(0x0100))
    }
}
