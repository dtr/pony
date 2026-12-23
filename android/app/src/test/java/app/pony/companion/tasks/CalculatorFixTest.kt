package app.pony.companion.tasks

import app.pony.companion.a11y.ControlCandidate
import app.pony.companion.a11y.ControlPicker
import app.pony.companion.voice.SafetyPolicy
import app.pony.companion.voice.TapTarget
import app.pony.companion.voice.Verdict
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class CalculatorFixTest {
    @Test
    fun germanAndHintLabelsArePresentForCalculatorKeys() {
        val equals = SkillRunner.targets(CalcKey.Equals).first
        assertTrue(equals.contains("ist gleich"))
        assertTrue(equals.contains("gleich"))
        val clear = SkillRunner.targets(CalcKey.Clear)
        assertTrue(clear.first.contains("löschen"))
        assertTrue(clear.first.contains("alles löschen"))
        assertTrue(clear.second.contains("btn_c"))
        assertTrue(clear.second.contains("btn_clear"))
        val times = SkillRunner.targets(CalcKey.Op(CalcOp.TIMES)).first
        assertTrue(times.contains("Multiplizieren") || times.contains("multiplizieren"))
        assertTrue(times.contains("mal"))
        val divide = SkillRunner.targets(CalcKey.Op(CalcOp.DIVIDE)).first
        assertTrue(divide.contains("teilen"))
        assertTrue(divide.contains("geteilt"))
        assertTrue(divide.contains("dividieren"))
        val comma = SkillRunner.targets(CalcKey.Digit('.')).first
        assertTrue(comma.contains("komma") || comma.contains(","))
        assertTrue(SkillRunner.targets(CalcKey.Equals).second.contains("btn_equal"))
        assertTrue(SkillRunner.targets(CalcKey.Op(CalcOp.TIMES)).second.contains("btn_mul"))
        assertTrue(SkillRunner.targets(CalcKey.Op(CalcOp.DIVIDE)).second.contains("btn_div"))
    }

    @Test
    fun clearNeverSelectsBackspaceWhenBothAreLoeschen() {
        val clear = ControlCandidate(
            score = 5,
            description = "löschen",
            viewId = "com.miui.calculator:id/btn_c",
            left = 87,
            top = 400,
        )
        val backspace = ControlCandidate(
            score = 5,
            description = "löschen",
            viewId = "com.miui.calculator:id/btn_del",
            left = 356,
            top = 400,
        )
        val chosen = ControlPicker.choose(
            listOf(backspace, clear),
            labels = listOf("c", "ac", "clear", "löschen", "alles löschen"),
            idHints = listOf("btn_c", "btn_clear", "clr"),
        )
        assertEquals(clear, chosen)
        assertNotEquals(backspace, chosen)
    }

    @Test
    fun ambiguousLoeschenTiePrefersTheLeftmostKey() {
        val left = ControlCandidate(score = 5, description = "löschen", left = 87, top = 400)
        val right = ControlCandidate(score = 5, description = "löschen", left = 356, top = 400)
        val chosen = ControlPicker.choose(
            listOf(right, left),
            labels = listOf("löschen"),
            idHints = listOf("btn_clear"),
        )
        assertEquals(left, chosen)
    }

    @Test
    fun clearSearchNeverPicksABackspaceIdEvenIfItScoresHigher() {
        val backspace = ControlCandidate(
            score = 9,
            description = "löschen",
            viewId = "btn_backspace",
            left = 10,
            top = 10,
        )
        val chosen = ControlPicker.choose(
            listOf(backspace),
            labels = listOf("löschen", "clear"),
            idHints = listOf("btn_clear"),
        )
        assertEquals(null, chosen)
    }

    @Test
    fun missingClearOnANonEmptyDisplayIsNotTreatedAsEmpty() {
        val nodes = listOf(
            CalculatorNode("2+22+2", "com.miui.calculator:id/formula", "android.widget.EditText"),
            CalculatorNode("2", className = "android.widget.TextView"),
        )
        assertFalse(CalculatorDisplay.looksEmpty(nodes))
        assertTrue(CalculatorDisplay.demonstrablyNotCleared(nodes))
    }

    @Test
    fun emptyOrZeroDisplayDoesNotCountAsLeftoverInput() {
        assertFalse(CalculatorDisplay.looksEmpty(emptyList()))
        assertTrue(
            CalculatorDisplay.looksEmpty(
                listOf(CalculatorNode("7", className = "android.widget.TextView")),
            ),
        )
        assertTrue(
            CalculatorDisplay.looksEmpty(
                listOf(
                    CalculatorNode("", "formula", "android.widget.EditText"),
                    CalculatorNode("0", className = "android.widget.TextView"),
                ),
            ),
        )
        assertFalse(
            CalculatorDisplay.demonstrablyNotCleared(
                listOf(CalculatorNode("0", "result", "android.widget.TextView")),
            ),
        )
    }

    @Test
    fun leftoverFormulaAfterClearIsDetected() {
        val after = listOf(
            CalculatorNode("\u202D2+22+2\u202C", "formula", "android.widget.EditText"),
        )
        assertTrue(CalculatorDisplay.demonstrablyNotCleared(after))
    }

    @Test
    fun displayTwentySixForTwoPlusTwoIsNotSuccess() {
        val nodes = listOf(
            CalculatorNode("2+2", "formula", "android.widget.EditText"),
            CalculatorNode("= 26", "result", "android.widget.TextView"),
        )
        val raw = CalculatorDisplay.resultText(nodes)
        assertEquals("= 26", raw)
        assertFalse(CalculatorDisplay.matches(raw!!, BigDecimal("4")))
        assertEquals("26", CalculatorDisplay.shownValue(raw))
    }

    @Test
    fun bidiMarkedFourAndEqualsFourSucceed() {
        assertTrue(CalculatorDisplay.matches("\u202D4\u202C", BigDecimal("4")))
        assertTrue(CalculatorDisplay.matches("= 4", BigDecimal("4")))
        val nodes = listOf(
            CalculatorNode("\u202D4\u202C", "result", "android.widget.TextView"),
        )
        assertTrue(CalculatorDisplay.matches(CalculatorDisplay.resultText(nodes)!!, BigDecimal("4")))
    }

    @Test
    fun germanThousandsAndDecimalParse() {
        assertEquals(0, CalculatorDisplay.parseNumber("1.234,5")!!.compareTo(BigDecimal("1234.5")))
        assertTrue(CalculatorDisplay.matches("1.234,5", BigDecimal("1234.5")))
        assertTrue(CalculatorDisplay.matches("1,234.5", BigDecimal("1234.5")))
        assertTrue(CalculatorDisplay.matches("−3", BigDecimal("-3")))
    }

    @Test
    fun unreadableDisplayHasNoResultText() {
        val nodes = listOf(
            CalculatorNode("2", className = "android.widget.TextView"),
            CalculatorNode("+", className = "android.widget.TextView"),
        )
        assertEquals(null, CalculatorDisplay.resultText(nodes))
    }

    @Test
    fun calculatorKeypadDeleteIsExemptOnlyInKnownCalculators() {
        val miui = "com.miui.calculator"
        assertEquals(Verdict.Allow, SafetyPolicy.forTap(TapTarget("löschen", packageName = miui)))
        assertEquals(Verdict.Allow, SafetyPolicy.forAction("tap", TapTarget("löschen", packageName = miui)))
        assertEquals(
            Verdict.Allow,
            SafetyPolicy.forTap(TapTarget("", packageName = miui, contentDescription = "löschen")),
        )
        assertEquals(Verdict.Allow, SafetyPolicy.forTap(TapTarget("clear", packageName = "com.android.calculator2")))
        assertEquals(Verdict.Allow, SafetyPolicy.forTap(TapTarget("C", packageName = miui, contentDescription = "löschen")))
    }

    @Test
    fun loeschenOutsideACalculatorStillAsks() {
        val verdict = SafetyPolicy.forTap(TapTarget("löschen", packageName = "com.android.settings"))
        assertTrue(verdict is Verdict.Confirm)
        assertEquals("delete", (verdict as Verdict.Confirm).reason)
        assertEquals("Delete this?", verdict.prompt)
    }

    @Test
    fun verlaufLoeschenInTheCalculatorStillAsks() {
        val verdict = SafetyPolicy.forTap(TapTarget("Verlauf löschen", packageName = "com.miui.calculator"))
        assertTrue(verdict is Verdict.Confirm)
        assertEquals("delete", (verdict as Verdict.Confirm).reason)
        assertFalse(SafetyPolicy.calculatorKeypadDelete(TapTarget("clear history", packageName = "com.google.android.calculator")))
        assertFalse(SafetyPolicy.calculatorKeypadDelete(TapTarget("Verlauf löschen", packageName = "com.miui.calculator")))
        val memory = SafetyPolicy.forTap(TapTarget("Speicher löschen", packageName = "com.miui.calculator"))
        assertTrue(memory is Verdict.Confirm)
    }

    @Test
    fun unknownOrMissingPackageStillAsksForLoeschen() {
        val unknown = SafetyPolicy.forTap(TapTarget("löschen", packageName = "com.example.notes"))
        assertTrue(unknown is Verdict.Confirm)
        val missing = SafetyPolicy.forTap(TapTarget("löschen"))
        assertTrue(missing is Verdict.Confirm)
        assertEquals("delete", (missing as Verdict.Confirm).reason)
        val nullPkg = SafetyPolicy.forAction("tap", TapTarget("löschen", packageName = null))
        assertTrue(nullPkg is Verdict.Confirm)
    }

    @Test
    fun paymentsAndSendsStayStrictInsideACalculatorPackage() {
        assertTrue(SafetyPolicy.forTap(TapTarget("Pay", packageName = "com.miui.calculator")) is Verdict.Confirm)
        assertTrue(SafetyPolicy.forTap(TapTarget("Send", packageName = "com.miui.calculator")) is Verdict.Confirm)
        assertTrue(SafetyPolicy.forTap(TapTarget("Delete", packageName = "com.whatsapp")) is Verdict.Confirm)
    }

    @Test
    fun calculatorPackagesAreSharedWithAppFinder() {
        assertTrue(CalculatorApps.isKnown("com.miui.calculator"))
        assertTrue(CalculatorApps.PACKAGES.contains("com.google.android.calculator"))
        assertTrue(CalculatorApps.PACKAGES.contains("com.android.calculator2"))
        assertFalse(CalculatorApps.isKnown(null))
        assertFalse(CalculatorApps.isKnown("com.android.settings"))
    }
}
