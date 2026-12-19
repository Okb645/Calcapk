package com.example

import com.example.calculator.CalculatorEngine
import com.example.calculator.CalculatorViewModel
import com.example.calculator.ErrorType
import com.example.calculator.EvaluationResult
import com.example.calculator.Operator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CalculatorEngineTest {

    @Test
    fun basicAdditionAndDecimalPrecision() {
        val result = CalculatorEngine.evaluate("0.1+0.2")
        assertTrue(result is EvaluationResult.Success)
        assertEquals("0.3", (result as EvaluationResult.Success).formatted)
    }

    @Test
    fun respectsOperatorPrecedence() {
        val result = CalculatorEngine.evaluate("2+3\u00D74")
        assertTrue(result is EvaluationResult.Success)
        assertEquals("14", (result as EvaluationResult.Success).formatted)
    }

    @Test
    fun handlesContextualPercent() {
        val addPct = CalculatorEngine.evaluate("200+10%")
        assertEquals("220", (addPct as EvaluationResult.Success).formatted)

        val mulPct = CalculatorEngine.evaluate("200\u00D710%")
        assertEquals("20", (mulPct as EvaluationResult.Success).formatted)

        val soloPct = CalculatorEngine.evaluate("50%")
        assertEquals("0.5", (soloPct as EvaluationResult.Success).formatted)
    }

    @Test
    fun handlesDivideByZero() {
        val result = CalculatorEngine.evaluate("10\u00F70")
        assertEquals(EvaluationResult.Error(ErrorType.DIVIDE_BY_ZERO), result)
    }

    @Test
    fun formatsThousandsSeparators() {
        assertEquals("1,250 \u00D7 12", CalculatorEngine.formatExpressionForDisplay("1250\u00D712"))
        val eval = CalculatorEngine.evaluate("1250\u00D712") as EvaluationResult.Success
        assertEquals("15,000", eval.formatted)
    }

    @Test
    fun handlesNegativeOperands() {
        val eval = CalculatorEngine.evaluate("5\u00D7(\u22123)") as EvaluationResult.Success
        assertEquals("\u221215", eval.formatted)
    }

    @Test
    fun viewModelChainsAfterEqualsAndTracksHistory() {
        val vm = CalculatorViewModel()
        vm.onDigit('1')
        vm.onDigit('2')
        vm.onOperator(Operator.ADD)
        vm.onDigit('8')
        assertEquals("20", vm.uiState.value.previewDisplay)

        vm.onEquals()
        assertEquals("20", vm.uiState.value.primaryDisplay)
        assertEquals(1, vm.uiState.value.history.size)

        vm.onOperator(Operator.MULTIPLY)
        vm.onDigit('3')
        vm.onEquals()
        assertEquals("60", vm.uiState.value.primaryDisplay)
        assertEquals(2, vm.uiState.value.history.size)
    }
}
