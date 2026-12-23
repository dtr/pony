package app.pony.companion.tasks

import java.math.BigDecimal

/** One visible node used when reading a calculator display. */
data class CalculatorNode(
    val text: String,
    val viewId: String? = null,
    val className: String? = null,
)

/**
 * Reads and compares what a calculator actually shows. Parsing strips bidi
 * marks and accepts German decimal commas as well as English grouping.
 */
object CalculatorDisplay {
    private val FORMAT = Regex("[\\u200E\\u200F\\u202A-\\u202E\\u2066-\\u2069]")
    private val DISPLAY_ID = Regex("result|formula|display|edt|edit|input|screen", RegexOption.IGNORE_CASE)
    private val KEYPAD_DIGIT = Regex("^[0-9]$")
    private val EXPRESSION = Regex("[+\\-−×÷*/xX]")

    fun strip(raw: String): String {
        var text = FORMAT.replace(raw, "")
        text = text.replace('\u00A0', ' ').replace('\u202F', ' ').replace('\u2007', ' ')
        text = text.trim()
        if (text.startsWith("=")) text = text.substring(1).trim()
        return text.replace('−', '-')
    }

    fun interpretations(raw: String): List<BigDecimal> {
        val stripped = strip(raw).replace(" ", "")
        if (stripped.isEmpty()) return emptyList()
        val negative = stripped.startsWith("-")
        val body = if (negative) stripped.substring(1) else stripped
        if (body.isEmpty() || body.any { it !in "0123456789.," }) return emptyList()
        val parsed = parseBody(body) ?: return emptyList()
        return parsed.map { if (negative) it.negate() else it }.distinct()
    }

    fun parseNumber(raw: String): BigDecimal? = interpretations(raw).singleOrNull()
        ?: interpretations(raw).firstOrNull()

    fun matches(raw: String, expected: BigDecimal): Boolean =
        interpretations(raw).any { it.compareTo(expected) == 0 }

    fun isEmptyOrZero(raw: String?): Boolean {
        if (raw.isNullOrBlank()) return true
        val stripped = strip(raw)
        if (stripped.isEmpty()) return true
        val values = interpretations(raw)
        return values.isNotEmpty() && values.all { it.compareTo(BigDecimal.ZERO) == 0 }
    }

    fun displayNodes(nodes: List<CalculatorNode>): List<CalculatorNode> {
        val preferred = nodes.filter { node ->
            val id = node.viewId.orEmpty()
            val cls = node.className.orEmpty()
            DISPLAY_ID.containsMatchIn(id) || cls.contains("EditText")
        }
        if (preferred.isNotEmpty()) return preferred.filter { it.text.isNotBlank() || it.className.orEmpty().contains("EditText") }
        val equalsLines = nodes.filter { strip(it.text).isNotEmpty() && it.text.contains('=') }
        if (equalsLines.isNotEmpty()) return equalsLines
        return nodes.filter { node ->
            val text = node.text.trim()
            text.isNotEmpty() && !KEYPAD_DIGIT.matches(text) && (interpretations(text).isNotEmpty() || looksLikeExpression(text))
        }
    }

    fun looksEmpty(nodes: List<CalculatorNode>): Boolean {
        val display = displayNodes(nodes)
        if (display.isEmpty()) {
            // A cleared formula field often has no text at all. Keypad digits
            // alone mean the calculator is showing an empty / idle display.
            return nodes.any { KEYPAD_DIGIT.matches(it.text.trim()) || it.className.orEmpty().contains("EditText") }
        }
        return display.all { isEmptyOrZero(it.text) }
    }

    fun demonstrablyNotCleared(nodes: List<CalculatorNode>): Boolean {
        val display = displayNodes(nodes)
        if (display.isEmpty()) return false
        return display.any { !isEmptyOrZero(it.text) }
    }

    fun resultText(nodes: List<CalculatorNode>): String? {
        val display = displayNodes(nodes)
        val ranked = display.sortedByDescending { node ->
            val id = node.viewId.orEmpty().lowercase()
            when {
                id.contains("result") -> 3
                node.text.contains('=') -> 2
                id.contains("formula") || id.contains("display") || node.className.orEmpty().contains("EditText") -> 1
                else -> 0
            }
        }
        for (node in ranked) {
            val stripped = strip(node.text)
            if (stripped.isEmpty()) continue
            if (looksLikeExpression(stripped) && interpretations(node.text).isEmpty()) continue
            if (interpretations(node.text).isNotEmpty()) return node.text
        }
        return null
    }

    fun shownValue(raw: String): String {
        val parsed = parseNumber(raw)
        return parsed?.let { Basics.format(it) } ?: strip(raw)
    }

    private fun looksLikeExpression(text: String): Boolean {
        val stripped = strip(text)
        return stripped.any { it.isDigit() } && EXPRESSION.containsMatchIn(stripped)
    }

    private fun parseBody(body: String): List<BigDecimal>? {
        val lastComma = body.lastIndexOf(',')
        val lastDot = body.lastIndexOf('.')
        return when {
            lastComma >= 0 && lastDot >= 0 -> {
                val decimalComma = lastComma > lastDot
                val normalized = if (decimalComma) {
                    body.replace(".", "").replace(',', '.')
                } else {
                    body.replace(",", "")
                }
                listOfNotNull(normalized.toBigDecimalOrNull())
            }
            lastComma >= 0 -> commaOnly(body)
            lastDot >= 0 -> dotOnly(body)
            else -> listOfNotNull(body.toBigDecimalOrNull())
        }
    }

    private fun commaOnly(body: String): List<BigDecimal>? {
        val grouping = body.matches(Regex("\\d{1,3}(,\\d{3})+"))
        val decimal = body.replace(',', '.').toBigDecimalOrNull()
        val grouped = if (grouping) body.replace(",", "").toBigDecimalOrNull() else null
        return listOfNotNull(grouped, decimal).distinct().ifEmpty { null }
    }

    private fun dotOnly(body: String): List<BigDecimal>? {
        val grouping = body.matches(Regex("\\d{1,3}(\\.\\d{3})+"))
        val decimal = body.toBigDecimalOrNull()
        val grouped = if (grouping) body.replace(".", "").toBigDecimalOrNull() else null
        return listOfNotNull(grouped, decimal).distinct().ifEmpty { null }
    }

    private fun String.toBigDecimalOrNull(): BigDecimal? =
        runCatching { BigDecimal(this) }.getOrNull()
}
