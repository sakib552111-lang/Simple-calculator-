package com.example.util

import kotlin.math.*
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

class ExpressionEvaluator(private val isRadians: Boolean = true) {

    fun evaluate(expression: String): Double {
        val prepared = preprocess(expression)
        if (prepared.trim().isEmpty()) return 0.0
        return Parser(prepared, isRadians).parse()
    }

    private fun preprocess(expr: String): String {
        return expr
            .replace("×", "*")
            .replace("÷", "/")
            .replace("π", "pi")
            .replace("√", "sqrt")
    }

    companion object {
        fun formatResult(value: Double): String {
            if (value.isNaN()) return "Error"
            if (value.isInfinite()) return "Infinity"
            
            val absVal = abs(value)
            return if (absVal > 0 && (absVal >= 1e12 || absVal < 1e-6)) {
                // Use scientific notation for very large/small values
                val symbols = DecimalFormatSymbols(Locale.US)
                val formatter = DecimalFormat("0.######E0", symbols)
                formatter.format(value).replace("E", "e")
            } else {
                // Standard formatting
                val symbols = DecimalFormatSymbols(Locale.US)
                val formatter = DecimalFormat("0.########", symbols)
                val formatted = formatter.format(value)
                if (formatted == "-0") "0" else formatted
            }
        }
    }

    private class Parser(val str: String, val isRadians: Boolean) {
        var pos = -1
        var ch = 0

        fun nextChar() {
            ch = if (++pos < str.length) str[pos].code else -1
        }

        fun eat(charToEat: Int): Boolean {
            while (ch == ' '.code) nextChar()
            if (ch == charToEat) {
                nextChar()
                return true
            }
            return false
        }

        fun parse(): Double {
            nextChar()
            val x = parseExpression()
            while (ch == ' '.code) nextChar()
            if (pos < str.length) throw IllegalArgumentException("Unexpected character: " + ch.toChar())
            return x
        }

        // expression = term | expression `+` term | expression `-` term
        fun parseExpression(): Double {
            var x = parseTerm()
            while (true) {
                if (eat('+'.code)) x += parseTerm()
                else if (eat('-'.code)) x -= parseTerm()
                else break
            }
            return x
        }

        // term = factor | term `*` factor | term `/` factor
        fun parseTerm(): Double {
            var x = parseFactor()
            while (true) {
                if (eat('*'.code)) x *= parseFactor()
                else if (eat('/'.code)) {
                    val divisor = parseFactor()
                    if (divisor == 0.0) throw ArithmeticException("Division by zero")
                    x /= divisor
                } else if (eat('%'.code)) {
                    x %= parseFactor()
                } else if (canStartFactor()) {
                    // Implicit multiplication (e.g., 2pi or 5(3+4))
                    x *= parseFactor()
                } else break
            }
            return x
        }

        fun canStartFactor(): Boolean {
            var tempPos = pos
            while (tempPos < str.length && str[tempPos] == ' ') {
                tempPos++
            }
            if (tempPos >= str.length) return false
            val c = str[tempPos]
            return c == '(' || 
                   c in '0'..'9' || 
                   c == '.' || 
                   c in 'a'..'z' || 
                   c == 'π'
        }

        // factor = `+` factor | `-` factor | `(` expression `)` | number | functionName factor | factor `^` factor
        fun parseFactor(): Double {
            if (eat('+'.code)) return parseFactor()
            if (eat('-'.code)) return -parseFactor()

            var x: Double
            val startPos = this.pos
            if (eat('('.code)) {
                x = parseExpression()
                eat(')'.code)
            } else if ((ch >= '0'.code && ch <= '9'.code) || ch == '.'.code) {
                while ((ch >= '0'.code && ch <= '9'.code) || ch == '.'.code) nextChar()
                // Check for scientific notation (e.g. 1.23e+5)
                if (ch == 'e'.code || ch == 'E'.code) {
                    var offset = 1
                    var nextCh = if (pos + offset < str.length) str[pos + offset].code else -1
                    if (nextCh == '+'.code || nextCh == '-'.code) {
                        offset++
                        nextCh = if (pos + offset < str.length) str[pos + offset].code else -1
                    }
                    if (nextCh >= '0'.code && nextCh <= '9'.code) {
                        nextChar() // eat 'e'
                        if (ch == '+'.code || ch == '-'.code) nextChar()
                        while (ch >= '0'.code && ch <= '9'.code) nextChar()
                    }
                }
                val numStr = str.substring(startPos, this.pos)
                x = numStr.toDoubleOrNull() ?: throw IllegalArgumentException("Invalid number: $numStr")
            } else if ((ch >= 'a'.code && ch <= 'z'.code) || ch == 'π'.code) {
                while ((ch >= 'a'.code && ch <= 'z'.code) || ch == 'π'.code) nextChar()
                val id = str.substring(startPos, this.pos)
                if (id == "pi" || id == "π") {
                    x = Math.PI
                } else if (id == "e") {
                    x = Math.E
                } else {
                    val arg: Double = if (eat('('.code)) {
                        val exprVal = parseExpression()
                        eat(')'.code)
                        exprVal
                    } else {
                        parseFactor()
                    }
                    x = when (id) {
                        "sqrt" -> {
                            if (arg < 0) throw ArithmeticException("Square root of negative number")
                            sqrt(arg)
                        }
                        "sin" -> if (isRadians) sin(arg) else sin(Math.toRadians(arg))
                        "cos" -> if (isRadians) cos(arg) else cos(Math.toRadians(arg))
                        "tan" -> if (isRadians) {
                            val t = tan(arg)
                            if (abs(t) > 1e15) throw ArithmeticException("Tangent undefined")
                            t
                        } else {
                            val t = tan(Math.toRadians(arg))
                            if (abs(t) > 1e15) throw ArithmeticException("Tangent undefined")
                            t
                        }
                        "log" -> {
                            if (arg <= 0) throw ArithmeticException("Logarithm must be positive")
                            log10(arg)
                        }
                        "ln" -> {
                            if (arg <= 0) throw ArithmeticException("Logarithm must be positive")
                            ln(arg)
                        }
                        else -> throw IllegalArgumentException("Unknown function: $id")
                    }
                }
            } else {
                throw IllegalArgumentException("Unexpected character: " + ch.toChar())
            }

            if (eat('^'.code)) {
                x = x.pow(parseFactor())
            }

            return x
        }
    }
}
