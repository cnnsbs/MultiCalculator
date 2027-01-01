package com.example.multicalc.ui

import com.example.multicalc.logic.CalcException
import com.example.multicalc.logic.CalcError
import com.example.multicalc.i18n.tr
import com.example.multicalc.i18n.t
import com.example.multicalc.i18n.LocalLang
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.multicalc.logic.Evaluator

/** prev 가 이 기호로 시작하면 오류 코드 / prev starting with this holds an error code */
const val ERROR_MARK = "\u26A0"

private val OPERATORS = setOf('+', '−', '×', '÷', '^')
private val FUNC_TOKENS = listOf("asin(", "acos(", "atan(", "sin(", "cos(", "tan(", "ln(", "log(", "√(", "∛(")

/** 수식 입력 상태 (기본·공학용 계산기 공용) */
class CalcInput(
    exprState: MutableState<String>,
    prevState: MutableState<String>,
    justState: MutableState<Boolean>,
) {
    var expr by exprState
    var prev by prevState
    var justEvaluated by justState

    fun preview(degrees: Boolean): String {
        if (expr.isEmpty() || justEvaluated) return ""
        if (expr.all { it.isDigit() || it == '.' }) return ""
        return try {
            "= " + Evaluator.format(Evaluator(degrees).evaluate(expr))
        } catch (e: Exception) {
            ""
        }
    }

    /** 숫자·상수·함수처럼 '새 값'을 시작하는 입력 */
    fun insertValue(text: String) {
        if (justEvaluated) { expr = ""; justEvaluated = false }
        expr += text
    }

    fun insertOperator(op: Char) {
        if (justEvaluated) justEvaluated = false
        if (expr.isEmpty()) {
            if (op == '−') expr = "−"
            return
        }
        val last = expr.last()
        expr = when {
            // ×, ÷, ^ 다음의 − 는 음수 기호로 허용
            op == '−' && (last == '×' || last == '÷' || last == '^' || last == '(') -> expr + op
            last in OPERATORS -> expr.dropLast(1).let {
                // "×−" 처럼 두 개 쌓였으면 둘 다 바꿈
                if (it.isNotEmpty() && it.last() in OPERATORS) it.dropLast(1) else it
            } + op
            last == '(' -> expr
            else -> expr + op
        }
    }

    fun insertPostfix(text: String) {
        if (justEvaluated) justEvaluated = false
        if (expr.isEmpty() || expr.last() in OPERATORS || expr.last() == '(') return
        expr += text
    }

    fun insertDot() {
        if (justEvaluated) { expr = ""; justEvaluated = false }
        val lastNumber = expr.takeLastWhile { it.isDigit() || it == '.' }
        if ('.' in lastNumber) return
        expr += if (lastNumber.isEmpty()) "0." else "."
    }

    /** 괄호 자동 판단: 열린 괄호가 있고 앞이 값이면 닫기, 아니면 열기 */
    fun insertParen() {
        if (justEvaluated) justEvaluated = false
        val open = expr.count { it == '(' } - expr.count { it == ')' }
        val last = expr.lastOrNull()
        val afterValue = last != null && (last.isDigit() || last == ')' || last == 'π' || last == 'e' || last == '!' || last == '%')
        expr += if (open > 0 && afterValue) ")" else "("
    }

    fun toggleSign() {
        if (justEvaluated) justEvaluated = false
        if (expr.isEmpty()) { expr = "−"; return }
        val numLen = expr.takeLastWhile { it.isDigit() || it == '.' }.length
        val start = expr.length - numLen
        val before = expr.getOrNull(start - 1)
        val beforeBefore = expr.getOrNull(start - 2)
        expr = if (before == '−' && (beforeBefore == null || beforeBefore in OPERATORS || beforeBefore == '(')) {
            expr.removeRange(start - 1, start)
        } else {
            expr.substring(0, start) + "−" + expr.substring(start)
        }
    }

    fun backspace() {
        if (justEvaluated) { justEvaluated = false }
        val token = FUNC_TOKENS.firstOrNull { expr.endsWith(it) }
        expr = if (token != null) expr.dropLast(token.length) else expr.dropLast(1)
    }

    fun clear() { expr = ""; prev = ""; justEvaluated = false }

    fun equals(degrees: Boolean) {
        if (expr.isEmpty()) return
        try {
            // 닫히지 않은 괄호를 자동으로 닫아 기록
            val open = expr.count { it == '(' } - expr.count { it == ')' }
            val full = expr + ")".repeat(maxOf(open, 0))
            val v = Evaluator(degrees).evaluate(full)
            prev = "$full ="
            expr = Evaluator.format(v).replace('-', '−')
            justEvaluated = true
        } catch (e: Exception) {
            // 수식은 그대로 두고 오류만 표시 (언어별 문구는 화면에서) / keep the expression, flag the error
            prev = ERROR_MARK + ((e as? CalcException)?.error ?: CalcError.SYNTAX).name
            justEvaluated = false
        }
    }
}

@Composable
fun rememberCalcInput(key: String): CalcInput {
    val expr = rememberSaveable(key = "$key-expr") { mutableStateOf("") }
    val prev = rememberSaveable(key = "$key-prev") { mutableStateOf("") }
    val just = rememberSaveable(key = "$key-just") { mutableStateOf(false) }
    return remember(expr, prev, just) { CalcInput(expr, prev, just) }
}

/** 오류 코드를 현재 언어 문구로 / Turn an error code into text */
@Composable
private fun errorText(prev: String): String {
    if (!prev.startsWith(ERROR_MARK)) return prev
    val lang = LocalLang.current
    val msg = when (runCatching { CalcError.valueOf(prev.removePrefix(ERROR_MARK)) }.getOrNull()) {
        CalcError.DIVIDE_BY_ZERO -> lang.t("0으로 나눌 수 없습니다", "Cannot divide by zero")
        CalcError.UNDEFINED -> lang.t("정의되지 않은 값입니다", "Undefined result")
        CalcError.OVERFLOW -> lang.t("숫자가 너무 큽니다", "Number too large")
        CalcError.FACTORIAL -> lang.t("계승(!)은 0 이상의 정수만 가능합니다", "Factorial needs a whole number ≥ 0")
        CalcError.EMPTY -> lang.t("수식을 입력하세요", "Enter an expression")
        else -> lang.t("잘못된 수식입니다", "Invalid expression")
    }
    return lang.t("오류: ", "Error: ") + msg
}

@Composable
private fun CalcDisplay(input: CalcInput, degrees: Boolean, modifier: Modifier = Modifier, badge: String? = null) {
    val fontSize = when {
        input.expr.length <= 10 -> 52
        input.expr.length <= 16 -> 40
        input.expr.length <= 24 -> 30
        else -> 24
    }
    Column(
        modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.Bottom,
    ) {
        if (badge != null) {
            Text(badge, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.fillMaxWidth())
        }
        Text(
            errorText(input.prev),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.outline,
            textAlign = TextAlign.End,
            maxLines = 2,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            input.expr.ifEmpty { "0" },
            fontSize = fontSize.sp,
            fontWeight = FontWeight.Light,
            textAlign = TextAlign.End,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.horizontalScroll(rememberScrollState(), reverseScrolling = true),
        )
        Text(
            input.preview(degrees),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.outline,
            textAlign = TextAlign.End,
        )
    }
}

private data class K(val label: String, val style: KeyStyle, val fontSize: Int = 24, val action: () -> Unit)

@Composable
private fun KeyGrid(rows: List<List<K>>, modifier: Modifier = Modifier) {
    Column(modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEach { row ->
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { k ->
                    CalcKey(k.label, Modifier.weight(1f), k.style, k.fontSize, k.action)
                }
            }
        }
    }
}

/** 숫자 패드 (기본·공학용 공용) */
private fun numberRows(input: CalcInput, degrees: () -> Boolean): List<List<K>> {
    val n = KeyStyle.NUMBER; val o = KeyStyle.OPERATOR
    fun d(x: String) = K(x, n) { input.insertValue(x) }
    return listOf(
        listOf(K("AC", KeyStyle.CLEAR) { input.clear() }, K("⌫", KeyStyle.FUNCTION) { input.backspace() },
            K("%", KeyStyle.FUNCTION) { input.insertPostfix("%") }, K("÷", o) { input.insertOperator('÷') }),
        listOf(d("7"), d("8"), d("9"), K("×", o) { input.insertOperator('×') }),
        listOf(d("4"), d("5"), d("6"), K("−", o) { input.insertOperator('−') }),
        listOf(d("1"), d("2"), d("3"), K("+", o) { input.insertOperator('+') }),
        listOf(K("±", n) { input.toggleSign() }, d("0"), K(".", n) { input.insertDot() },
            K("=", KeyStyle.ACCENT) { input.equals(degrees()) }),
    )
}

@Composable
fun BasicCalculatorScreen() {
    val input = rememberCalcInput("basic")
    Column(Modifier.fillMaxSize()) {
        CalcDisplay(input, degrees = true, modifier = Modifier.weight(0.35f))
        KeyGrid(numberRows(input) { true }, Modifier.weight(0.65f))
    }
}

@Composable
fun ScientificCalculatorScreen() {
    val input = rememberCalcInput("sci")
    var degrees by rememberSaveable { mutableStateOf(true) }
    val f = KeyStyle.FUNCTION
    fun fn(label: String, insert: String = "$label(") = K(label, f, 17) { input.insertValue(insert) }
    val sciRows = listOf(
        listOf(K(if (degrees) "DEG" else "RAD", KeyStyle.OPERATOR, 16) { degrees = !degrees },
            fn("sin"), fn("cos"), fn("tan"), K("π", f, 20) { input.insertValue("π") }),
        listOf(fn("asin"), fn("acos"), fn("atan"), fn("ln"), K("e", f, 20) { input.insertValue("e") }),
        listOf(K("x²", f, 17) { input.insertPostfix("^2") }, K("xʸ", f, 17) { input.insertOperator('^') },
            fn("√", "√("), fn("∛", "∛("), fn("log")),
        listOf(K("( )", f, 17) { input.insertParen() }, K("n!", f, 17) { input.insertPostfix("!") },
            K("1/x", f, 17) { input.insertPostfix("^(−1)") }, K("eˣ", f, 17) { input.insertValue("e^(") },
            K("10ˣ", f, 17) { input.insertValue("10^(") }),
    )
    Column(Modifier.fillMaxSize()) {
        CalcDisplay(input, degrees, Modifier.weight(0.25f), badge = if (degrees) tr("DEG (도)", "DEG (degrees)") else tr("RAD (라디안)", "RAD (radians)"))
        KeyGrid(sciRows, Modifier.weight(0.3f))
        KeyGrid(numberRows(input) { degrees }, Modifier.weight(0.45f))
    }
}
