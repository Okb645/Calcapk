package com.example.calculator

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class HistoryEntry(
    val id: Long,
    val expression: String,
    val resultFormatted: String,
    val resultRaw: String,
)

data class CalculatorUiState(
    val rawExpression: String = "",
    val formattedExpression: String = "",
    val primaryDisplay: String = "0",
    val previewDisplay: String = "",
    val activeOperator: Operator? = null,
    val error: ErrorType? = null,
    val justEvaluated: Boolean = false,
    val history: List<HistoryEntry> = emptyList(),
    val darkThemeOverride: Boolean? = null,
)

class CalculatorViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(CalculatorUiState())
    val uiState: StateFlow<CalculatorUiState> = _uiState.asStateFlow()

    private var nextHistoryId = 1L

    fun onDigit(digit: Char) {
        if (!digit.isDigit()) return
        _uiState.update { state ->
            val base = if (state.justEvaluated || state.error != null) "" else state.rawExpression

            // Don't append digits directly after a percent symbol without an operator
            if (base.endsWith('%')) return@update state

            // Prevent excessively long single operands
            val currentOperandDigits = extractTrailingOperandDigits(base)
            if (currentOperandDigits.count { it.isDigit() } >= MAX_OPERAND_DIGITS) {
                return@update state
            }

            val updated = when {
                base.endsWith(')') -> {
                    // Insert digit inside negative parentheses: (-12) -> (-123)
                    val inner = base.substringBeforeLast(')')
                    val innerDigits = inner.substringAfterLast(Operator.SUBTRACT.symbol)
                    if (innerDigits == "0") {
                        "${inner.dropLast(1)}$digit)"
                    } else {
                        "$inner$digit)"
                    }
                }
                base == "0" -> digit.toString()
                base == "${Operator.SUBTRACT.symbol}0" -> "${Operator.SUBTRACT.symbol}$digit"
                endsWithStandaloneZeroOperand(base) -> "${base.dropLast(1)}$digit"
                else -> base + digit
            }

            recompute(
                state.copy(
                    rawExpression = updated,
                    justEvaluated = false,
                    error = null,
                )
            )
        }
    }

    fun onDecimal() {
        _uiState.update { state ->
            val base = if (state.justEvaluated || state.error != null) "" else state.rawExpression
            if (base.endsWith('%')) return@update state

            val updated = when {
                base.isEmpty() -> "0."
                base.last() in Operator.allSymbols -> "${base}0."
                base.endsWith(')') -> {
                    val inner = base.substringBeforeLast(')')
                    val openIdx = inner.lastIndexOf('(')
                    val numPart = if (openIdx >= 0) inner.substring(openIdx + 2) else ""
                    if (numPart.contains('.')) return@update state
                    if (numPart.isEmpty()) "${inner}0.)" else "$inner.)"
                }
                else -> {
                    val trailing = extractTrailingOperandDigits(base)
                    if (trailing.contains('.')) return@update state
                    "$base."
                }
            }

            recompute(
                state.copy(
                    rawExpression = updated,
                    justEvaluated = false,
                    error = null,
                )
            )
        }
    }

    fun onOperator(operator: Operator) {
        _uiState.update { state ->
            if (state.error != null) return@update state

            val base = when {
                state.justEvaluated -> {
                    val lastResult = CalculatorEngine.evaluate(state.rawExpression)
                    if (lastResult is EvaluationResult.Success) {
                        CalculatorEngine.toRawEditableString(lastResult.value)
                    } else {
                        "0"
                    }
                }
                state.rawExpression.isEmpty() -> "0"
                state.rawExpression == Operator.SUBTRACT.symbol.toString() -> "0"
                else -> state.rawExpression
            }

            val updated = if (base.last() in Operator.allSymbols && base.length > 1) {
                base.dropLast(1) + operator.symbol
            } else if (base.endsWith('.')) {
                base.dropLast(1) + operator.symbol
            } else {
                base + operator.symbol
            }

            recompute(
                state.copy(
                    rawExpression = updated,
                    justEvaluated = false,
                    error = null,
                )
            )
        }
    }

    fun onPercent() {
        _uiState.update { state ->
            if (state.error != null) return@update state
            val base = if (state.justEvaluated) {
                val res = CalculatorEngine.evaluate(state.rawExpression)
                if (res is EvaluationResult.Success) {
                    CalculatorEngine.toRawEditableString(res.value)
                } else {
                    return@update state
                }
            } else {
                state.rawExpression
            }

            if (base.isEmpty() || base.last() in Operator.allSymbols || base.endsWith('%')) {
                return@update state
            }

            val cleaned = if (base.endsWith('.')) base.dropLast(1) else base
            val updated = "$cleaned%"

            recompute(
                state.copy(
                    rawExpression = updated,
                    justEvaluated = false,
                    error = null,
                )
            )
        }
    }

    fun onToggleSign() {
        _uiState.update { state ->
            if (state.error != null) return@update state

            val base = if (state.justEvaluated) {
                val res = CalculatorEngine.evaluate(state.rawExpression)
                if (res is EvaluationResult.Success) {
                    CalculatorEngine.toRawEditableString(res.value)
                } else {
                    return@update state
                }
            } else {
                state.rawExpression
            }

            if (base.isEmpty() || base == "0" || base.last() in Operator.allSymbols) {
                return@update state
            }

            val hasPercent = base.endsWith('%')
            val withoutPercent = if (hasPercent) base.dropLast(1) else base
            val suffix = if (hasPercent) "%" else ""

            val updated = when {
                // Case 1: trailing operand wrapped as (-x)
                withoutPercent.endsWith(')') -> {
                    val openIdx = withoutPercent.lastIndexOf("(${Operator.SUBTRACT.symbol}")
                    if (openIdx == -1) return@update state
                    val prefix = withoutPercent.substring(0, openIdx)
                    val inner = withoutPercent.substring(openIdx + 2, withoutPercent.length - 1)
                    "$prefix$inner$suffix"
                }
                // Case 2: single leading negative operand -x
                withoutPercent.startsWith(Operator.SUBTRACT.symbol) &&
                    withoutPercent.drop(1).none { it in Operator.allSymbols } -> {
                    withoutPercent.drop(1) + suffix
                }
                // Case 3: single positive operand x
                withoutPercent.none { it in Operator.allSymbols } -> {
                    "${Operator.SUBTRACT.symbol}$withoutPercent$suffix"
                }
                // Case 4: trailing positive operand after an operator
                else -> {
                    val lastOpIdx = withoutPercent.indexOfLast { it in Operator.allSymbols }
                    val prefix = withoutPercent.substring(0, lastOpIdx + 1)
                    val operand = withoutPercent.substring(lastOpIdx + 1)
                    if (operand.isEmpty()) return@update state
                    "$prefix(${Operator.SUBTRACT.symbol}$operand)$suffix"
                }
            }

            recompute(
                state.copy(
                    rawExpression = updated,
                    justEvaluated = false,
                    error = null,
                )
            )
        }
    }

    fun onBackspace() {
        _uiState.update { state ->
            if (state.error != null) {
                return@update CalculatorUiState(
                    history = state.history,
                    darkThemeOverride = state.darkThemeOverride,
                )
            }

            val base = state.rawExpression
            if (base.isEmpty()) return@update state

            // If user just pressed =, backspace returns to clearing back toward fresh state
            if (state.justEvaluated) {
                return@update CalculatorUiState(
                    history = state.history,
                    darkThemeOverride = state.darkThemeOverride,
                )
            }

            val updated = when {
                base.endsWith(')') -> {
                    val openIdx = base.lastIndexOf("(${Operator.SUBTRACT.symbol}")
                    if (openIdx != -1) {
                        val inner = base.substring(openIdx + 2, base.length - 1)
                        if (inner.length <= 1) {
                            base.substring(0, openIdx)
                        } else {
                            "${base.substring(0, openIdx)}(${Operator.SUBTRACT.symbol}${inner.dropLast(1)})"
                        }
                    } else {
                        base.dropLast(1)
                    }
                }
                base.length == 2 && base.startsWith(Operator.SUBTRACT.symbol) -> ""
                else -> base.dropLast(1)
            }

            recompute(
                state.copy(
                    rawExpression = updated,
                    justEvaluated = false,
                    error = null,
                )
            )
        }
    }

    fun onClearAll() {
        _uiState.update { state ->
            CalculatorUiState(
                history = state.history,
                darkThemeOverride = state.darkThemeOverride,
            )
        }
    }

    fun onEquals() {
        _uiState.update { state ->
            val expr = state.rawExpression
            if (expr.isEmpty() || state.justEvaluated) return@update state

            val trimmed = if (expr.last() in Operator.allSymbols) expr.dropLast(1) else expr
            if (trimmed.isEmpty()) return@update state

            when (val result = CalculatorEngine.evaluate(trimmed)) {
                is EvaluationResult.Success -> {
                    val displayExpr = CalculatorEngine.formatExpressionForDisplay(trimmed)
                    val shouldRecord = CalculatorEngine.hasOperation(trimmed)
                    val updatedHistory = if (shouldRecord) {
                        val entry = HistoryEntry(
                            id = nextHistoryId++,
                            expression = displayExpr,
                            resultFormatted = result.formatted,
                            resultRaw = CalculatorEngine.toRawEditableString(result.value),
                        )
                        (listOf(entry) + state.history).take(MAX_HISTORY_ITEMS)
                    } else {
                        state.history
                    }

                    state.copy(
                        rawExpression = trimmed,
                        formattedExpression = "$displayExpr =",
                        primaryDisplay = result.formatted,
                        previewDisplay = "",
                        activeOperator = null,
                        error = null,
                        justEvaluated = true,
                        history = updatedHistory,
                    )
                }
                is EvaluationResult.Error -> {
                    state.copy(
                        previewDisplay = "",
                        activeOperator = null,
                        error = result.type,
                        justEvaluated = false,
                    )
                }
            }
        }
    }

    fun onHistoryItemSelected(entry: HistoryEntry) {
        _uiState.update { state ->
            recompute(
                state.copy(
                    rawExpression = entry.resultRaw,
                    justEvaluated = false,
                    error = null,
                )
            )
        }
    }

    fun onClearHistory() {
        _uiState.update { it.copy(history = emptyList()) }
    }

    fun onToggleTheme(currentlyDark: Boolean) {
        _uiState.update { it.copy(darkThemeOverride = !currentlyDark) }
    }

    private fun recompute(state: CalculatorUiState): CalculatorUiState {
        val raw = state.rawExpression
        if (raw.isEmpty()) {
            return state.copy(
                formattedExpression = "",
                primaryDisplay = "0",
                previewDisplay = "",
                activeOperator = null,
                error = null,
            )
        }

        val displayExpr = CalculatorEngine.formatExpressionForDisplay(raw)
        val trailingOp = raw.lastOrNull()?.takeIf { it in Operator.allSymbols && raw.length > 1 }
            ?.let { Operator.fromSymbol(it) }

        val preview = if (CalculatorEngine.hasOperation(raw)) {
            when (val eval = CalculatorEngine.evaluate(raw)) {
                is EvaluationResult.Success -> eval.formatted
                is EvaluationResult.Error -> ""
            }
        } else {
            ""
        }

        return state.copy(
            formattedExpression = "",
            primaryDisplay = displayExpr,
            previewDisplay = preview,
            activeOperator = trailingOp,
            error = null,
        )
    }

    private fun extractTrailingOperandDigits(expr: String): String {
        if (expr.isEmpty()) return ""
        if (expr.endsWith(')')) {
            val openIdx = expr.lastIndexOf('(')
            return if (openIdx >= 0) expr.substring(openIdx + 2, expr.length - 1) else ""
        }
        val lastOpIdx = expr.indexOfLast { it in Operator.allSymbols }
        return if (lastOpIdx >= 0) expr.substring(lastOpIdx + 1) else expr
    }

    private fun endsWithStandaloneZeroOperand(expr: String): Boolean {
        if (expr.length < 2) return false
        val last = expr.last()
        val prev = expr[expr.length - 2]
        return last == '0' && prev in Operator.allSymbols
    }

    companion object {
        private const val MAX_OPERAND_DIGITS = 15
        private const val MAX_HISTORY_ITEMS = 50
    }
}
