package com.example.multicalc.logic

import java.math.BigDecimal
import java.math.MathContext
import kotlin.math.*

/**
 * 수식 계산기 (재귀 하강 파서).
 * 지원: + − × ÷ ^ ( ) ! % π e, 함수 sin cos tan asin acos atan sinh cosh tanh ln log √ ∛ abs exp
 * 숫자/괄호/상수 사이의 생략된 곱셈(예: 2π, 3(4+1))도 처리합니다.
 */
/** 계산 오류 종류 (화면 언어에 맞게 UI에서 메시지로 바꿈) / Error kinds, turned into text by the UI */
enum class CalcError { EMPTY, SYNTAX, DIVIDE_BY_ZERO, UNDEFINED, OVERFLOW, FACTORIAL }

class CalcException(val error: CalcError) : ArithmeticException(error.name)

class Evaluator(private val degrees: Boolean = true) {
    private lateinit var s: String
    private var pos = 0

    fun evaluate(expression: String): Double {
        s = expression
            .replace('×', '*').replace('÷', '/').replace('−', '-')
            .replace(" ", "").replace(",", "")
        pos = 0
        if (s.isEmpty()) throw CalcException(CalcError.EMPTY)
        val v = parseExpr()
        if (pos < s.length) throw CalcException(CalcError.SYNTAX)
        if (v.isNaN()) throw CalcException(CalcError.UNDEFINED)
        if (v.isInfinite()) throw CalcException(CalcError.OVERFLOW)
        return v
    }

    private fun peek(): Char? = s.getOrNull(pos)

    private fun eat(c: Char): Boolean {
        if (peek() == c) { pos++; return true }
        return false
    }

    private fun parseExpr(): Double {
        var v = parseTerm()
        while (true) {
            v = when {
                eat('+') -> v + parseTerm()
                eat('-') -> v - parseTerm()
                else -> return v
            }
        }
    }

    private fun startsFactor(): Boolean {
        val c = peek() ?: return false
        return c.isDigit() || c == '.' || c == '(' || c == 'π' || c == '√' || c == '∛' || c.isLetter()
    }

    private fun parseTerm(): Double {
        var v = parseUnary()
        while (true) {
            v = when {
                eat('*') -> v * parseUnary()
                eat('/') -> {
                    val d = parseUnary()
                    if (d == 0.0) throw CalcException(CalcError.DIVIDE_BY_ZERO)
                    v / d
                }
                startsFactor() -> v * parseUnary() // 생략된 곱셈
                else -> return v
            }
        }
    }

    private fun parseUnary(): Double = when {
        eat('-') -> -parseUnary()
        eat('+') -> parseUnary()
        else -> parsePower()
    }

    private fun parsePower(): Double {
        val base = parsePostfix()
        if (eat('^')) {
            val exp = parseUnary() // 오른쪽 결합
            return base.pow(exp)
        }
        return base
    }

    private fun parsePostfix(): Double {
        var v = parsePrimary()
        while (true) {
            v = when {
                eat('!') -> factorial(v)
                eat('%') -> v / 100.0
                else -> return v
            }
        }
    }

    private fun parsePrimary(): Double {
        val c = peek() ?: throw CalcException(CalcError.SYNTAX)
        when {
            eat('(') -> {
                val v = parseExpr()
                eat(')') // 닫는 괄호 생략 허용
                return v
            }
            c.isDigit() || c == '.' -> {
                val start = pos
                while (peek()?.let { it.isDigit() || it == '.' } == true) pos++
                if (peek() == 'E' && s.getOrNull(pos + 1)?.let { it.isDigit() || it == '-' || it == '+' } == true) {
                    pos++
                    if (peek() == '-' || peek() == '+') pos++
                    while (peek()?.isDigit() == true) pos++
                }
                return s.substring(start, pos).toDoubleOrNull()
                    ?: throw CalcException(CalcError.SYNTAX)
            }
            eat('π') -> return PI
            eat('√') -> return sqrt(parseUnaryArg())
            eat('∛') -> return cbrt(parseUnaryArg())
            c.isLetter() -> {
                val name = NAMES.firstOrNull { s.startsWith(it, pos) }
                    ?: throw CalcException(CalcError.SYNTAX)
                pos += name.length
                if (name == "e") return E
                if (name == "pi") return PI
                return applyFunc(name, parseUnaryArg())
            }
            else -> throw CalcException(CalcError.SYNTAX)
        }
    }

    /** 함수 인자: 괄호가 있으면 괄호 안만(sin(30)^2 = sin²30), 없으면 단항식 */
    private fun parseUnaryArg(): Double = if (peek() == '(') parsePrimary() else parseUnary()

    private fun toRad(x: Double) = if (degrees) Math.toRadians(x) else x
    private fun fromRad(x: Double) = if (degrees) Math.toDegrees(x) else x

    private fun applyFunc(name: String, x: Double): Double = when (name) {
        "sin" -> cleanTrig(sin(toRad(x)))
        "cos" -> cleanTrig(cos(toRad(x)))
        "tan" -> {
            val c = cleanTrig(cos(toRad(x)))
            if (c == 0.0) throw CalcException(CalcError.UNDEFINED)
            cleanTrig(sin(toRad(x))) / c
        }
        "asin" -> fromRad(asin(x))
        "acos" -> fromRad(acos(x))
        "atan" -> fromRad(atan(x))
        "sinh" -> sinh(x)
        "cosh" -> cosh(x)
        "tanh" -> tanh(x)
        "ln" -> ln(x)
        "log" -> log10(x)
        "sqrt" -> sqrt(x)
        "abs" -> abs(x)
        "exp" -> exp(x)
        else -> throw CalcException(CalcError.SYNTAX)
    }

    /** sin(180°) 같은 값의 부동소수점 오차 제거 */
    private fun cleanTrig(v: Double) = if (abs(v) < 1e-12) 0.0 else v

    private fun factorial(x: Double): Double {
        if (x < 0 || x != floor(x)) throw CalcException(CalcError.FACTORIAL)
        if (x > 170) throw CalcException(CalcError.OVERFLOW)
        var r = 1.0
        for (i in 2..x.toInt()) r *= i
        return r
    }

    companion object {
        private val NAMES = listOf(
            "asin", "acos", "atan", "sinh", "cosh", "tanh", "sqrt",
            "sin", "cos", "tan", "abs", "exp", "log", "ln", "pi", "e"
        )

        /** 계산 결과를 보기 좋게 표시 (최대 유효숫자 12자리, 천 단위 구분 없음) */
        fun format(v: Double, maxDigits: Int = 12): String {
            if (v.isNaN()) return "NaN"
            if (v.isInfinite()) return if (v > 0) "∞" else "-∞"
            if (v == 0.0) return "0"
            val a = abs(v)
            if (a >= 1e15 || a < 1e-9) {
                val bd = BigDecimal(v).round(MathContext(10))
                return String.format("%.9E", bd.toDouble())
                    .replace(Regex("0+E"), "E").replace(".E", "E")
            }
            val bd = BigDecimal(v).round(MathContext(maxDigits)).stripTrailingZeros()
            return bd.toPlainString()
        }

        /** 천 단위 구분 기호를 넣어 표시 */
        fun formatGrouped(v: Double, maxFraction: Int = 2): String {
            if (v.isNaN() || v.isInfinite()) return format(v)
            val nf = java.text.NumberFormat.getNumberInstance(java.util.Locale.US)
            nf.maximumFractionDigits = maxFraction
            nf.minimumFractionDigits = 0
            return nf.format(v)
        }
    }
}
