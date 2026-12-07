package dev.launcherd.core.search

import kotlin.math.abs

/**
 * Pure, zero-eval, bounded recursive-descent arithmetic parser.
 * Bounds: length <= 64, depth <= 8, operations <= 32, magnitude <= 1e9.
 * Rejects division by zero, NaN/Infinity, whitespace-fused numbers ("1 2"), and any non-math tokens.
 */
object SafeCalculator {
    const val MAX_LENGTH = 64
    const val MAX_DEPTH = 8
    const val MAX_OPERATIONS = 32
    const val MAX_MAGNITUDE = 1e9

    fun evaluate(raw: String): Double? {
        val input = raw.trim()
        if (input.isEmpty() || input.length > MAX_LENGTH) return null
        // Must contain at least one operator to distinguish a calculation from a plain number search
        if (input.none { it in charArrayOf('+', '-', '*', '/') }) return null
        val tokens = tokenize(input) ?: return null
        if (tokens.isEmpty()) return null
        val parser = Parser(tokens)
        val value = parser.parseExpression(depth = 0) ?: return null
        if (!parser.isAtEnd()) return null
        if (!value.isFinite() || abs(value) > MAX_MAGNITUDE) return null
        return value
    }

    fun formatResult(value: Double): String {
        val longVal = value.toLong()
        if (value == longVal.toDouble()) return longVal.toString()
        val fixed = "%.4f".format(java.util.Locale.ROOT, value).trimEnd('0').trimEnd('.')
        // Avoid misleading "0" for tiny non-zero numbers (e.g., 1/100000 = 0.00001)
        return if (value != 0.0 && (fixed == "0" || fixed == "-0")) {
            "≈ %.4g".format(java.util.Locale.ROOT, value)
        } else fixed
    }

    private sealed class Token {
        data class Num(val v: Double) : Token()
        data class Op(val c: Char) : Token()
        data object LParen : Token()
        data object RParen : Token()
    }

    private fun tokenize(s: String): List<Token>? {
        val out = mutableListOf<Token>()
        var i = 0
        while (i < s.length) {
            val c = s[i]
            when {
                c.isWhitespace() -> i++
                c.isDigit() || c == '.' -> {
                    // Reject adjacent numbers separated by whitespace (e.g., "1 2")
                    if (out.lastOrNull() is Token.Num || out.lastOrNull() is Token.RParen) return null
                    val start = i
                    var dots = 0
                    while (i < s.length && (s[i].isDigit() || s[i] == '.')) {
                        if (s[i] == '.') dots++
                        i++
                    }
                    if (dots > 1) return null
                    val num = s.substring(start, i).toDoubleOrNull() ?: return null
                    if (!num.isFinite() || abs(num) > MAX_MAGNITUDE) return null
                    out.add(Token.Num(num))
                }
                c in charArrayOf('+', '-', '*', '/') -> {
                    out.add(Token.Op(c))
                    i++
                }
                c == '(' -> {
                    if (out.lastOrNull() is Token.Num || out.lastOrNull() is Token.RParen) return null
                    out.add(Token.LParen)
                    i++
                }
                c == ')' -> {
                    out.add(Token.RParen)
                    i++
                }
                else -> return null
            }
        }
        return out
    }

    private class Parser(private val tokens: List<Token>) {
        private var pos = 0
        private var ops = 0

        fun isAtEnd(): Boolean = pos >= tokens.size
        private fun peek(): Token? = tokens.getOrNull(pos)

        fun parseExpression(depth: Int): Double? {
            if (depth > MAX_DEPTH) return null
            var left = parseTerm(depth) ?: return null
            while (true) {
                val t = peek() as? Token.Op ?: break
                if (t.c != '+' && t.c != '-') break
                pos++
                if (++ops > MAX_OPERATIONS) return null
                val right = parseTerm(depth) ?: return null
                left = if (t.c == '+') left + right else left - right
                if (!left.isFinite() || abs(left) > MAX_MAGNITUDE) return null
            }
            return left
        }

        private fun parseTerm(depth: Int): Double? {
            var left = parseUnary(depth) ?: return null
            while (true) {
                val t = peek() as? Token.Op ?: break
                if (t.c != '*' && t.c != '/') break
                pos++
                if (++ops > MAX_OPERATIONS) return null
                val right = parseUnary(depth) ?: return null
                if (t.c == '/') {
                    if (right == 0.0) return null
                    left /= right
                } else {
                    left *= right
                }
                if (!left.isFinite() || abs(left) > MAX_MAGNITUDE) return null
            }
            return left
        }

        private fun parseUnary(depth: Int): Double? {
            if (depth > MAX_DEPTH) return null
            val t = peek()
            if (t is Token.Op && (t.c == '+' || t.c == '-')) {
                pos++
                if (++ops > MAX_OPERATIONS) return null
                val v = parseUnary(depth + 1) ?: return null
                return if (t.c == '-') -v else v
            }
            return parsePrimary(depth)
        }

        private fun parsePrimary(depth: Int): Double? {
            val t = peek() ?: return null
            return when (t) {
                is Token.Num -> {
                    pos++
                    t.v
                }
                is Token.LParen -> {
                    pos++
                    val v = parseExpression(depth + 1) ?: return null
                    if (peek() !is Token.RParen) return null
                    pos++
                    v
                }
                else -> null
            }
        }
    }
}
