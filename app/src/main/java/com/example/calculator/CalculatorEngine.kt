package com.example.calculator

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

sealed interface EvaluationResult {
    data class Success(val value: BigDecimal, val formatted: String) : EvaluationResult
    data class Error(val type: ErrorType) : EvaluationResult
}

enum class ErrorType {
    DIVIDE_BY_ZERO,
    INVALID,
}

enum class Operator(val symbol: Char) {
    ADD('+'),
    SUBTRACT('\u2212'),
    MULTIPLY('\u00D7'),
    DIVIDE('\u00F7');

    companion object {
        val allSymbols: Set<Char> = entries.map { it.symbol }.toSet()
        fun fromSymbol(ch: Char): Operator? = entries.firstOrNull { it.symbol == ch }
    }
}

/**
 * Pure Kotlin arithmetic engine powered by [BigDecimal] so decimal arithmetic
 * like 0.1 + 0.2 evaluates cleanly to 0.3 with standard operator precedence.
 */
object CalculatorEngine {

    private val mathContext = MathContext(16, RoundingMode.HALF_UP)
    private val hundred = BigDecimal(100)
    private val maxPlain = BigDecimal("1E12")
    private val minPlain = BigDecimal("1E-7")

    fun evaluate(expression: String): EvaluationResult {
        val trimmed = expression.trim()
        if (trimmed.isEmpty()) {
            return EvaluationResult.Success(BigDecimal.ZERO, "0")
        }

        val tokens = tokenize(trimmed) ?: return EvaluationResult.Error(ErrorType.INVALID)
        if (tokens.isEmpty()) {
            return EvaluationResult.Success(BigDecimal.ZERO, "0")
        }

        // Strip trailing binary operator for live preview gracefully
        val normalized = if (tokens.last() is Token.Op) tokens.dropLast(1) else tokens
        if (normalized.isEmpty()) {
            return EvaluationResult.Error(ErrorType.INVALID)
        }

        // Step 1: Resolve multiplication and division left-to-right (higher precedence)
        val additiveTokens = mutableListOf<Token>()
        var i = 0
        while (i < normalized.size) {
            val token = normalized[i]
            if (token is Token.Op && (token.op == Operator.MULTIPLY || token.op == Operator.DIVIDE)) {
                val left = additiveTokens.removeLastOrNull() as? Token.Number
                    ?: return EvaluationResult.Error(ErrorType.INVALID)
                val rightToken = normalized.getOrNull(i + 1) as? Token.Number
                    ?: return EvaluationResult.Error(ErrorType.INVALID)
                val rightVal = if (rightToken.isPercent) {
                    rightToken.value.divide(hundred, mathContext)
                } else {
                    rightToken.value
                }
                val result = when (token.op) {
                    Operator.MULTIPLY -> left.value.multiply(rightVal, mathContext)
                    Operator.DIVIDE -> {
                        if (rightVal.compareTo(BigDecimal.ZERO) == 0) {
                            return EvaluationResult.Error(ErrorType.DIVIDE_BY_ZERO)
                        }
                        left.value.divide(rightVal, mathContext)
                    }
                    else -> return EvaluationResult.Error(ErrorType.INVALID)
                }
                additiveTokens.add(Token.Number(result, isPercent = false))
                i += 2
            } else {
                additiveTokens.add(token)
                i += 1
            }
        }

        // Step 2: Resolve addition and subtraction left-to-right with contextual percentages
        val first = additiveTokens.firstOrNull() as? Token.Number
            ?: return EvaluationResult.Error(ErrorType.INVALID)
        var acc = if (first.isPercent) first.value.divide(hundred, mathContext) else first.value

        var j = 1
        while (j < additiveTokens.size) {
            val opToken = additiveTokens[j] as? Token.Op
                ?: return EvaluationResult.Error(ErrorType.INVALID)
            val rightToken = additiveTokens.getOrNull(j + 1) as? Token.Number
                ?: return EvaluationResult.Error(ErrorType.INVALID)

            // Standard calculator behavior: 200 + 10% = 200 + (200 * 0.10) = 220
            val rightVal = if (rightToken.isPercent) {
                acc.multiply(rightToken.value, mathContext).divide(hundred, mathContext)
            } else {
                rightToken.value
            }

            acc = when (opToken.op) {
                Operator.ADD -> acc.add(rightVal, mathContext)
                Operator.SUBTRACT -> acc.subtract(rightVal, mathContext)
                else -> return EvaluationResult.Error(ErrorType.INVALID)
            }
            j += 2
        }

        val cleaned = normalizeZero(acc)
        return EvaluationResult.Success(cleaned, formatResult(cleaned))
    }

    /**
     * Checks whether the expression contains an operator or percent symbol
     * worth evaluating into a preview or history entry.
     */
    fun hasOperation(expression: String): Boolean {
        val tokens = tokenize(expression) ?: return false
        return tokens.any { it is Token.Op || (it is Token.Number && it.isPercent) }
    }

    /**
     * Converts a raw editable expression string (e.g. "1250+3.5") into a nicely
     * formatted display string with thousands separators (e.g. "1,250 + 3.5").
     */
    fun formatExpressionForDisplay(expression: String): String {
        if (expression.isEmpty()) return "0"
        val sb = StringBuilder()
        var i = 0
        while (i < expression.length) {
            val ch = expression[i]
            when {
                ch == '(' && expression.getOrNull(i + 1) == Operator.SUBTRACT.symbol -> {
                    // Negative operand written as (-123.45)
                    val end = expression.indexOf(')', i)
                    val inner = if (end != -1) {
                        expression.substring(i + 2, end)
                    } else {
                        expression.substring(i + 2)
                    }
                    sb.append("(\u2212")
                    sb.append(formatNumberSegment(inner))
                    if (end != -1) {
                        sb.append(')')
                        i = end + 1
                    } else {
                        i = expression.length
                    }
                }
                ch in Operator.allSymbols -> {
                    // Leading negative sign on the very first number
                    if (i == 0 && ch == Operator.SUBTRACT.symbol) {
                        sb.append(ch)
                        i++
                    } else {
                        sb.append(' ')
                        sb.append(ch)
                        sb.append(' ')
                        i++
                    }
                }
                ch == '%' -> {
                    sb.append('%')
                    i++
                }
                ch.isDigit() || ch == '.' -> {
                    val start = i
                    while (i < expression.length && (expression[i].isDigit() || expression[i] == '.')) {
                        i++
                    }
                    sb.append(formatNumberSegment(expression.substring(start, i)))
                }
                else -> {
                    sb.append(ch)
                    i++
                }
            }
        }
        return sb.toString().trim()
    }

    /**
     * Formats a raw numeric result without scientific notation where readable,
     * stripping unnecessary trailing zeroes and adding grouping commas.
     */
    fun formatResult(value: BigDecimal): String {
        val clean = normalizeZero(value)
        if (clean.compareTo(BigDecimal.ZERO) == 0) return "0"

        val abs = clean.abs()
        val raw = if (abs >= maxPlain || (abs > BigDecimal.ZERO && abs < minPlain)) {
            val rounded = clean.round(MathContext(8, RoundingMode.HALF_UP)).stripTrailingZeros()
            rounded.toString()
        } else {
            // Round to at most 10 decimal places for clean readability
            val scaled = if (clean.scale() > 10) {
                clean.setScale(10, RoundingMode.HALF_UP).stripTrailingZeros()
            } else {
                clean.stripTrailingZeros()
            }
            scaled.toPlainString()
        }

        return if (raw.contains('E', ignoreCase = true)) {
            raw.replace("-", "\u2212")
        } else {
            val negative = raw.startsWith("-")
            val unsigned = if (negative) raw.substring(1) else raw
            val formatted = formatNumberSegment(unsigned)
            if (negative) "\u2212$formatted" else formatted
        }
    }

    /**
     * Returns an editable plain string representation of a BigDecimal for chaining calculations.
     */
    fun toRawEditableString(value: BigDecimal): String {
        val clean = normalizeZero(value)
        if (clean.compareTo(BigDecimal.ZERO) == 0) return "0"
        val scaled = if (clean.scale() > 10) {
            clean.setScale(10, RoundingMode.HALF_UP).stripTrailingZeros()
        } else {
            clean.stripTrailingZeros()
        }
        return scaled.toPlainString().replace('-', Operator.SUBTRACT.symbol)
    }

    private fun normalizeZero(value: BigDecimal): BigDecimal {
        return if (value.compareTo(BigDecimal.ZERO) == 0) BigDecimal.ZERO else value
    }

    private fun formatNumberSegment(segment: String): String {
        if (segment.isEmpty()) return ""
        val dotIndex = segment.indexOf('.')
        val intPart = if (dotIndex >= 0) segment.substring(0, dotIndex) else segment
        val fracPart = if (dotIndex >= 0) segment.substring(dotIndex) else ""
        val grouped = buildString {
            var count = 0
            for (k in intPart.length - 1 downTo 0) {
                if (count > 0 && count % 3 == 0 && intPart[k].isDigit()) {
                    append(',')
                }
                append(intPart[k])
                count++
            }
        }.reversed()
        return grouped + fracPart
    }

    private fun tokenize(expression: String): List<Token>? {
        val tokens = mutableListOf<Token>()
        var i = 0
        while (i < expression.length) {
            val ch = expression[i]
            when {
                ch.isWhitespace() -> i++
                ch == '(' && expression.getOrNull(i + 1) == Operator.SUBTRACT.symbol -> {
                    val closeIdx = expression.indexOf(')', i)
                    if (closeIdx == -1) return null
                    val inner = expression.substring(i + 2, closeIdx)
                    val bd = inner.toBigDecimalOrNull() ?: return null
                    var end = closeIdx + 1
                    val isPercent = if (expression.getOrNull(end) == '%') {
                        end++
                        true
                    } else {
                        false
                    }
                    tokens.add(Token.Number(bd.negate(), isPercent))
                    i = end
                }
                ch == Operator.SUBTRACT.symbol && tokens.isEmpty() -> {
                    // Leading negative number
                    i++
                    val start = i
                    while (i < expression.length && (expression[i].isDigit() || expression[i] == '.')) {
                        i++
                    }
                    if (start == i) return null
                    val bd = expression.substring(start, i).toBigDecimalOrNull() ?: return null
                    val isPercent = if (expression.getOrNull(i) == '%') {
                        i++
                        true
                    } else {
                        false
                    }
                    tokens.add(Token.Number(bd.negate(), isPercent))
                }
                ch in Operator.allSymbols -> {
                    val op = Operator.fromSymbol(ch) ?: return null
                    tokens.add(Token.Op(op))
                    i++
                }
                ch.isDigit() || ch == '.' -> {
                    val start = i
                    while (i < expression.length && (expression[i].isDigit() || expression[i] == '.')) {
                        i++
                    }
                    val numStr = expression.substring(start, i)
                    val bd = numStr.toBigDecimalOrNull() ?: return null
                    val isPercent = if (expression.getOrNull(i) == '%') {
                        i++
                        true
                    } else {
                        false
                    }
                    tokens.add(Token.Number(bd, isPercent))
                }
                else -> return null
            }
        }
        return tokens
    }

    private sealed interface Token {
        data class Number(val value: BigDecimal, val isPercent: Boolean = false) : Token
        data class Op(val op: Operator) : Token
    }
}
