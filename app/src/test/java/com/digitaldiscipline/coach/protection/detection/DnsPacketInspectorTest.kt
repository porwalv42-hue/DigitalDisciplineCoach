package com.digitaldiscipline.coach.protection.detection

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.ByteArrayOutputStream

class DnsPacketInspectorTest {

    @Test
    fun `extracts domain name from valid IPv4 UDP port 53 DNS query packet`() {
        val packet = buildIpv4UdpDnsPacket(
            domain = "video.adult-test.invalid",
            destinationPort = 53,
            isResponse = false,
        )

        val extracted = DnsPacketInspector.extractQueriedDomain(packet)
        assertEquals("video.adult-test.invalid", extracted)
    }

    @Test
    fun `ignores DNS responses non-DNS ports and truncated or malformed packets`() {
        val responsePacket = buildIpv4UdpDnsPacket(
            domain = "adult-test.invalid",
            destinationPort = 53,
            isResponse = true,
        )
        val wrongPortPacket = buildIpv4UdpDnsPacket(
            domain = "adult-test.invalid",
            destinationPort = 443,
            isResponse = false,
        )

        assertNull(DnsPacketInspector.extractQueriedDomain(responsePacket))
        assertNull(DnsPacketInspector.extractQueriedDomain(wrongPortPacket))
        assertNull(DnsPacketInspector.extractQueriedDomain(ByteArray(10)))
        assertNull(DnsPacketInspector.extractQueriedDomain(ByteArray(64))) // version 0 invalid
    }

    private fun buildIpv4UdpDnsPacket(
        domain: String,
        destinationPort: Int,
        isResponse: Boolean,
    ): ByteArray {
        val dnsPayload = ByteArrayOutputStream().apply {
            // 12-byte DNS header
            write(0x12); write(0x34) // Transaction ID
            write(if (isResponse) 0x81 else 0x01); write(0x00) // Flags (QR bit)
            write(0x00); write(0x01) // QDCOUNT = 1
            write(0x00); write(0x00) // ANCOUNT = 0
            write(0x00); write(0x00) // NSCOUNT = 0
            write(0x00); write(0x00) // ARCOUNT = 0

            // QNAME labels
            for (label in domain.split('.')) {
                val bytes = label.toByteArray(Charsets.US_ASCII)
                write(bytes.size)
                write(bytes)
            }
            write(0x00) // Root terminator
            write(0x00); write(0x01) // QTYPE = A
            write(0x00); write(0x01) // QCLASS = IN
        }.toByteArray()

        val udpLength = 8 + dnsPayload.size
        val totalLength = 20 + udpLength

        return ByteArrayOutputStream().apply {
            // Minimal 20-byte IPv4 header
            write(0x45) // Version 4, IHL 5 (20 bytes)
            write(0x00) // DSCP/ECN
            write((totalLength ushr 8) and 0xFF); write(totalLength and 0xFF)
            write(0x00); write(0x01) // Identification
            write(0x00); write(0x00) // Flags/Fragment offset
            write(64) // TTL
            write(17) // Protocol = UDP
            write(0x00); write(0x00) // Header checksum (not checked by inspector)
            write(byteArrayOf(10, 215.toByte(), 173.toByte(), 1)) // Src IP
            write(byteArrayOf(10, 215.toByte(), 173.toByte(), 2)) // Dst IP

            // 8-byte UDP header
            write(0xC0); write(0x01) // Source port 49153
            write((destinationPort ushr 8) and 0xFF); write(destinationPort and 0xFF)
            write((udpLength ushr 8) and 0xFF); write(udpLength and 0xFF)
            write(0x00); write(0x00) // UDP checksum

            // DNS payload
            write(dnsPayload)
        }.toByteArray()
    }
}
