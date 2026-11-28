package com.digitaldiscipline.coach.data.local.quotes

import com.digitaldiscipline.coach.domain.model.Quote
import com.digitaldiscipline.coach.domain.model.QuoteCategory

/**
 * Zero-dependency RFC-8259 JSON parser tailored for `res/raw/quotes_catalog.json`.
 *
 * Works identically on Android runtime and pure JVM unit tests without requiring
 * `org.json` Android framework stubs or external serialization plugins.
 */
object QuoteCatalogParser {

    fun parse(rawJson: String): List<Quote> {
        val reader = JsonReader(rawJson)
        reader.skipWhitespace()
        reader.expect('[')
        reader.skipWhitespace()

        val quotes = mutableListOf<Quote>()
        if (reader.peek() == ']') {
            reader.advance()
            return quotes
        }

        while (true) {
            reader.skipWhitespace()
            val fields = reader.readObject()
            val categoryRaw = fields["category"]?.trim()
                ?: throw IllegalArgumentException("Quote entry missing required 'category' field")
            val text = fields["text"]?.trim().orEmpty()
            require(text.isNotEmpty()) { "Quote entry has blank 'text' field" }

            val category = QuoteCategory.entries.firstOrNull { it.name == categoryRaw }
                ?: throw IllegalArgumentException("Unknown quote category '$categoryRaw'")
            val author = fields["author"]?.trim()?.takeIf { it.isNotEmpty() }

            quotes += Quote(
                text = text,
                author = author,
                category = category,
                isCustom = false,
            )

            reader.skipWhitespace()
            when (reader.peek()) {
                ',' -> reader.advance()
                ']' -> {
                    reader.advance()
                    break
                }
                else -> throw IllegalArgumentException("Expected ',' or ']' at position ${reader.position}")
            }
        }

        reader.skipWhitespace()
        require(reader.isAtEnd()) { "Unexpected trailing content at position ${reader.position}" }
        return quotes
    }

    private class JsonReader(private val input: String) {
        var position: Int = 0
            private set

        fun isAtEnd(): Boolean = position >= input.length

        fun peek(): Char {
            if (isAtEnd()) throw IllegalArgumentException("Unexpected end of JSON input")
            return input[position]
        }

        fun advance(): Char {
            val ch = peek()
            position++
            return ch
        }

        fun expect(expected: Char) {
            val actual = advance()
            if (actual != expected) {
                throw IllegalArgumentException("Expected '$expected' but found '$actual' at position ${position - 1}")
            }
        }

        fun skipWhitespace() {
            while (!isAtEnd() && input[position].isWhitespace()) {
                position++
            }
        }

        fun readObject(): Map<String, String?> {
            expect('{')
            skipWhitespace()
            val map = linkedMapOf<String, String?>()
            if (peek() == '}') {
                advance()
                return map
            }

            while (true) {
                skipWhitespace()
                val key = readString()
                skipWhitespace()
                expect(':')
                skipWhitespace()
                val value = readNullableString()
                map[key] = value

                skipWhitespace()
                when (peek()) {
                    ',' -> advance()
                    '}' -> {
                        advance()
                        return map
                    }
                    else -> throw IllegalArgumentException("Expected ',' or '}' at position $position")
                }
            }
        }

        private fun readNullableString(): String? {
            if (peek() == 'n') {
                expect('n')
                expect('u')
                expect('l')
                expect('l')
                return null
            }
            return readString()
        }

        private fun readString(): String {
            expect('"')
            val sb = StringBuilder()
            while (true) {
                val ch = advance()
                when (ch) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        val escaped = advance()
                        when (escaped) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                val hex = buildString {
                                    repeat(4) { append(advance()) }
                                }
                                sb.append(hex.toInt(16).toChar())
                            }
                            else -> throw IllegalArgumentException("Invalid escape '\\$escaped' at position ${position - 1}")
                        }
                    }
                    else -> sb.append(ch)
                }
            }
        }
    }
}
