package com.digitaldiscipline.coach.protection.detection

import java.util.Locale

/**
 * Pure-Kotlin, zero-allocation-friendly RFC-1035 IPv4/UDP DNS query packet inspector.
 *
 * Extracts the queried domain name from raw TUN packets strictly on-device without
 * requiring network access or root privileges. Guards cleanly against malformed headers,
 * truncated frames, oversized labels, and compression pointer loops.
 */
object DnsPacketInspector {

    private const val IPV4_VERSION: Int = 4
    private const val PROTOCOL_UDP: Int = 17
    private const val DNS_PORT: Int = 53
    private const val MIN_IPV4_HEADER_BYTES: Int = 20
    private const val UDP_HEADER_BYTES: Int = 8
    private const val DNS_HEADER_BYTES: Int = 12
    private const val MAX_DNS_LABELS: Int = 127
    private const val MAX_DOMAIN_LENGTH: Int = 253

    /**
     * Parses a raw IPv4 packet and returns the normalized queried domain name if the
     * packet is a standard UDP port-53 DNS query; returns `null` otherwise.
     */
    fun extractQueriedDomain(packet: ByteArray, length: Int = packet.size): String? {
        if (length < MIN_IPV4_HEADER_BYTES + UDP_HEADER_BYTES + DNS_HEADER_BYTES) return null
        if (length > packet.size) return null

        val versionAndIhl = packet[0].toInt() and 0xFF
        val version = versionAndIhl ushr 4
        if (version != IPV4_VERSION) return null

        val ipHeaderLength = (versionAndIhl and 0x0F) * 4
        if (ipHeaderLength < MIN_IPV4_HEADER_BYTES) return null

        val protocol = packet[9].toInt() and 0xFF
        if (protocol != PROTOCOL_UDP) return null

        val udpStart = ipHeaderLength
        val dnsStart = udpStart + UDP_HEADER_BYTES
        if (dnsStart + DNS_HEADER_BYTES >= length) return null

        val destinationPort = readUInt16(packet, udpStart + 2)
        if (destinationPort != DNS_PORT) return null

        // DNS flags byte: QR bit (MSB) == 0 indicates a query (not a response)
        val flags = readUInt16(packet, dnsStart + 2)
        val isResponse = (flags and 0x8000) != 0
        if (isResponse) return null

        val questionCount = readUInt16(packet, dnsStart + 4)
        if (questionCount < 1) return null

        val qnameStart = dnsStart + DNS_HEADER_BYTES
        return parseDnsName(packet = packet, offset = qnameStart, limit = length)
    }

    private fun parseDnsName(packet: ByteArray, offset: Int, limit: Int): String? {
        val labels = mutableListOf<String>()
        var cursor = offset
        var totalLength = 0

        while (cursor < limit && labels.size < MAX_DNS_LABELS) {
            val labelLength = packet[cursor].toInt() and 0xFF
            cursor++

            if (labelLength == 0) {
                break
            }

            // Reject compression pointers (top 2 bits set) or extended labels in question section
            if ((labelLength and 0xC0) != 0 || labelLength > 63) {
                return null
            }
            if (cursor + labelLength > limit) {
                return null
            }

            val label = buildString(labelLength) {
                for (i in 0 until labelLength) {
                    val ch = (packet[cursor + i].toInt() and 0xFF).toChar()
                    append(ch)
                }
            }.lowercase(Locale.US)

            totalLength += label.length + 1
            if (totalLength > MAX_DOMAIN_LENGTH) return null

            labels += label
            cursor += labelLength
        }

        if (labels.size < 2) return null
        return labels.joinToString(".")
    }

    private fun readUInt16(bytes: ByteArray, offset: Int): Int =
        ((bytes[offset].toInt() and 0xFF) shl 8) or (bytes[offset + 1].toInt() and 0xFF)
}
