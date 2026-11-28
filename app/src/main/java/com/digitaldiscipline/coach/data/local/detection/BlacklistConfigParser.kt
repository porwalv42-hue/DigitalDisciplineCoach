package com.digitaldiscipline.coach.data.local.detection

import com.digitaldiscipline.coach.domain.detection.DomainBlacklistConfig

/**
 * Zero-dependency, pure-Kotlin parser for `res/raw/domain_blacklist.json`.
 *
 * Uses pure Kotlin parsing (no `org.json` Android stub dependency) so unit tests
 * and Android runtime validate the exact same bundled blacklist configuration.
 */
object BlacklistConfigParser {

    fun parse(rawJson: String): DomainBlacklistConfig {
        val reader = JsonReader(rawJson)
        reader.skipWhitespace()
        reader.expect('{')

        var version = "1.0.0"
        val blockedDomains = linkedSetOf<String>()
        val allowlistedDomains = linkedSetOf<String>()
        val blockedUrlKeywords = linkedSetOf<String>()

        reader.skipWhitespace()
        if (reader.peek() != '}') {
            while (true) {
                reader.skipWhitespace()
                val key = reader.readString()
                reader.skipWhitespace()
                reader.expect(':')
                reader.skipWhitespace()

                when (key) {
                    "version" -> version = reader.readString()
                    "blocked_domains" -> blockedDomains += reader.readStringArray()
                    "allowlisted_domains" -> allowlistedDomains += reader.readStringArray()
                    "blocked_url_keywords" -> blockedUrlKeywords += reader.readStringArray()
                    else -> reader.skipValue()
                }

                reader.skipWhitespace()
                when (reader.peek()) {
                    ',' -> reader.advance()
                    '}' -> break
                    else -> error("Expected ',' or '}' in blacklist JSON at index ${reader.position}")
                }
            }
        }
        reader.expect('}')

        return DomainBlacklistConfig(
            version = version,
            blockedDomains = blockedDomains,
            allowlistedDomains = allowlistedDomains,
            blockedUrlKeywords = blockedUrlKeywords,
        )
    }

    private class JsonReader(private val source: String) {
        var position: Int = 0
            private set

        fun peek(): Char =
            if (position < source.length) source[position]
            else error("Unexpected end of blacklist JSON at index $position")

        fun advance(): Char = peek().also { position++ }

        fun skipWhitespace() {
            while (position < source.length && source[position].isWhitespace()) {
                position++
            }
        }

        fun expect(expected: Char) {
            val actual = advance()
            require(actual == expected) {
                "Expected '$expected' but found '$actual' at index ${position - 1}"
            }
        }

        fun readStringArray(): List<String> {
            expect('[')
            val items = mutableListOf<String>()
            skipWhitespace()
            if (peek() != ']') {
                while (true) {
                    skipWhitespace()
                    items += readString()
                    skipWhitespace()
                    when (peek()) {
                        ',' -> advance()
                        ']' -> break
                        else -> error("Expected ',' or ']' in string array at index $position")
                    }
                }
            }
            expect(']')
            return items
        }

        fun readString(): String {
            expect('"')
            val builder = StringBuilder()
            while (position < source.length) {
                val ch = advance()
                when (ch) {
                    '"' -> return builder.toString()
                    '\\' -> {
                        val escaped = advance()
                        when (escaped) {
                            '"', '\\', '/' -> builder.append(escaped)
                            'b' -> builder.append('\b')
                            'f' -> builder.append('\u000C')
                            'n' -> builder.append('\n')
                            'r' -> builder.append('\r')
                            't' -> builder.append('\t')
                            'u' -> {
                                val hex = source.substring(position, position + 4)
                                position += 4
                                builder.append(hex.toInt(16).toChar())
                            }
                            else -> error("Unsupported JSON escape '\\$escaped' at index ${position - 1}")
                        }
                    }
                    else -> builder.append(ch)
                }
            }
            error("Unterminated string literal in blacklist JSON")
        }

        fun skipValue() {
            skipWhitespace()
            when (peek()) {
                '"' -> readString()
                '[' -> {
                    advance()
                    skipWhitespace()
                    if (peek() != ']') {
                        while (true) {
                            skipValue()
                            skipWhitespace()
                            when (peek()) {
                                ',' -> advance()
                                ']' -> break
                                else -> error("Malformed array in blacklist JSON at index $position")
                            }
                        }
                    }
                    expect(']')
                }
                '{' -> {
                    advance()
                    skipWhitespace()
                    if (peek() != '}') {
                        while (true) {
                            skipWhitespace()
                            readString()
                            skipWhitespace()
                            expect(':')
                            skipValue()
                            skipWhitespace()
                            when (peek()) {
                                ',' -> advance()
                                '}' -> break
                                else -> error("Malformed object in blacklist JSON at index $position")
                            }
                        }
                    }
                    expect('}')
                }
                else -> {
                    while (position < source.length && source[position] !in setOf(',', '}', ']', ' ', '\n', '\r', '\t')) {
                        position++
                    }
                }
            }
        }
    }
}
