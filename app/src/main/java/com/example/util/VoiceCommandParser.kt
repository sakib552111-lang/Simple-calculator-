package com.example.util

import java.util.Locale

object VoiceCommandParser {

    /**
     * Translates a spoken string (e.g. "five times twelve plus eight")
     * into a standard mathematical expression (e.g. "5 * 12 + 8").
     */
    fun parseVoiceInput(spokenText: String): String {
        var cleanText = spokenText.lowercase(Locale.getDefault()).trim()

        // Replace common wordings with operators
        cleanText = cleanText
            .replace("multiplied by", "*")
            .replace("multiply by", "*")
            .replace("times", "*")
            .replace("divided by", "/")
            .replace("divide by", "/")
            .replace("over", "/")
            .replace("plus", "+")
            .replace("minus", "-")
            .replace("subtract", "-")
            .replace("add", "+")
            
        // Replace powers and roots
        cleanText = cleanText
            .replace("to the power of", "^")
            .replace("raised to", "^")
            .replace("power of", "^")
            .replace("power", "^")
            .replace("square root of", "sqrt(")
            .replace("square root", "sqrt(")

        // Replace functions
        cleanText = cleanText
            .replace("sine of", "sin(")
            .replace("sine", "sin(")
            .replace("cosine of", "cos(")
            .replace("cosine", "cos(")
            .replace("cos of", "cos(")
            .replace("tangent of", "tan(")
            .replace("tangent", "tan(")
            .replace("tan of", "tan(")
            .replace("natural log of", "ln(")
            .replace("natural log", "ln(")
            .replace("log of", "log(")
            .replace("log base 10 of", "log(")

        // Replace constants
        cleanText = cleanText
            .replace("constant e", "e")
            .replace("pi", "π")

        // Replace parentheses words
        cleanText = cleanText
            .replace("open bracket", "(")
            .replace("open parenthesis", "(")
            .replace("open", "(")
            .replace("close bracket", ")")
            .replace("close parenthesis", ")")
            .replace("close", ")")

        // Replace numbers spelled out
        cleanText = replaceSpelledNumbers(cleanText)

        // Replace points and spaces around operators
        cleanText = cleanText
            .replace("point", ".")
            .replace("dot", ".")
            .replace(" ", "") // Remove all spaces to make it a clean mathematical expression

        // Fix potential parenthesis mismatch: if there are open parentheses but no close ones at the end
        val openCount = cleanText.count { it == '(' }
        val closeCount = cleanText.count { it == ')' }
        if (openCount > closeCount) {
            cleanText += ")".repeat(openCount - closeCount)
        }

        return cleanText
    }

    private fun replaceSpelledNumbers(text: String): String {
        val numberMap = mapOf(
            "zero" to "0",
            "one" to "1",
            "two" to "2",
            "three" to "3",
            "four" to "4",
            "five" to "5",
            "six" to "6",
            "seven" to "7",
            "eight" to "8",
            "nine" to "9",
            "ten" to "10",
            "eleven" to "11",
            "twelve" to "12",
            "thirteen" to "13",
            "fourteen" to "14",
            "fifteen" to "15",
            "sixteen" to "16",
            "seventeen" to "17",
            "eighteen" to "18",
            "nineteen" to "19",
            "twenty" to "20",
            "thirty" to "30",
            "forty" to "40",
            "fifty" to "50",
            "sixty" to "60",
            "seventy" to "70",
            "eighty" to "80",
            "ninety" to "90",
            "hundred" to "100"
        )

        var result = text
        // Replace in descending length of words to avoid partial match replacement errors
        val sortedKeys = numberMap.keys.sortedByDescending { it.length }
        for (word in sortedKeys) {
            val replacement = numberMap[word] ?: continue
            // Match with word boundary in regex to prevent replacing "seven" in "seventeen"
            val regex = "\\b$word\\b".toRegex()
            result = result.replace(regex, replacement)
        }
        return result
    }
}
