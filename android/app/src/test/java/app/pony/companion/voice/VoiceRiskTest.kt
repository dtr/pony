package app.pony.companion.voice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceRiskTest {
    @Test
    fun riskyLabelsNeedASpokenYes() {
        assertEquals("Send this?", VoiceRisk.promptFor("tap", "Send"))
        assertEquals("Pay?", VoiceRisk.promptFor("tap", "Pay now"))
        assertEquals("Buy this?", VoiceRisk.promptFor("tap", "Place order"))
        assertEquals("Delete this?", VoiceRisk.promptFor("tap", "Delete"))
        assertEquals("Place this call?", VoiceRisk.promptFor("tap", "Call"))
        assertEquals("Transfer this?", VoiceRisk.promptFor("tap", "Transfer"))
        assertEquals("Change security settings?", VoiceRisk.promptFor("tap", "Change password"))
    }

    @Test
    fun ordinaryLabelsAndNonTapActionsPass() {
        assertNull(VoiceRisk.promptFor("tap", "What are you looking for?"))
        assertNull(VoiceRisk.promptFor("tap", "Recall"))
        assertNull(VoiceRisk.promptFor("tap", "Display"))
        assertNull(VoiceRisk.promptFor("swipe", "Recall"))
        assertNull(VoiceRisk.promptFor("press", "Display"))
        assertNull(VoiceRisk.promptFor("long_press", "What are you looking for?"))
        // Type itself is not an acting verb; type-then-submit is press.
        assertNull(VoiceRisk.promptFor("type", "Send"))
        // Risky labels prompt on every acting verb.
        assertEquals("Delete this?", VoiceRisk.promptFor("swipe", "Delete"))
        assertEquals("Delete this?", VoiceRisk.promptFor("press", "Delete"))
        assertEquals("Delete this?", VoiceRisk.promptFor("long_press", "Delete"))
        assertEquals("Send this?", VoiceRisk.promptFor("swipe", "Send"))
        assertEquals("Send this?", VoiceRisk.promptFor("press", "Send"))
        assertEquals("Send this?", VoiceRisk.promptFor("long_press", "Send"))
    }

    @Test
    fun safetyPolicyInitializesAndFlagsEnglishRiskyLabels() {
        assertEquals("payment", reason("Pay now"))
        assertEquals("delete", reason("Delete"))
        assertEquals("send", reason("Send"))
        assertEquals("Pay?", prompt("Pay now"))
        assertEquals("Delete this?", prompt("Delete"))
        assertEquals("Send this?", prompt("Send"))
    }

    @Test
    fun safetyPolicyMatchesGermanUmlautLabels() {
        assertEquals("delete", reason("löschen"))
        assertEquals("delete", reason("LÖSCHEN"))
        assertEquals("transfer", reason("überweisen"))
        assertEquals("post", reason("veröffentlichen"))
        assertEquals("Delete this?", prompt("löschen"))
        assertEquals("Transfer this?", prompt("überweisen"))
        assertEquals("Post this?", prompt("veröffentlichen"))
        val confirmAmount = SafetyPolicy.forAction("tap", TapTarget("Bestätigen $12.00"))
        assertTrue(confirmAmount is Verdict.Confirm)
        assertEquals("payment", (confirmAmount as Verdict.Confirm).reason)
        val security = SafetyPolicy.forAction("tap", TapTarget("ändern des Passworts"))
        assertTrue(security is Verdict.Confirm)
        assertEquals("security", (security as Verdict.Confirm).reason)
        val factory = SafetyPolicy.forAction("tap", TapTarget("restablecer de fábrica"))
        assertTrue(factory is Verdict.Confirm)
        assertEquals("security", (factory as Verdict.Confirm).reason)
    }

    @Test
    fun safetyPolicyDoesNotMatchEmbeddedSubstrings() {
        assertEquals(Verdict.Allow, SafetyPolicy.forAction("tap", TapTarget("Recall")))
        assertEquals(Verdict.Allow, SafetyPolicy.forAction("tap", TapTarget("Display")))
        assertEquals(Verdict.Allow, SafetyPolicy.forAction("tap", TapTarget("ablöschen")))
        assertEquals(Verdict.Allow, SafetyPolicy.forAction("tap", TapTarget("überweisungen")))
        assertNull(VoiceRisk.promptFor("tap", "Recall"))
        assertNull(VoiceRisk.promptFor("tap", "Display"))
    }

    @Test
    fun stopAndYesAreExplicit() {
        assertTrue(VoiceWords.isStop("Stop"))
        assertTrue(VoiceWords.isStop("stop pony"))
        assertTrue(VoiceWords.isYes("Yes"))
        assertTrue(VoiceWords.isYes("do it"))
        assertTrue(VoiceWords.isNo("nope"))
        assertTrue(!VoiceWords.isYes("yesterday"))
        assertTrue(!VoiceWords.isStop("unstoppable"))
    }

    private fun prompt(label: String): String? =
        (SafetyPolicy.forAction("tap", TapTarget(label)) as? Verdict.Confirm)?.prompt

    private fun reason(label: String): String? =
        (SafetyPolicy.forAction("tap", TapTarget(label)) as? Verdict.Confirm)?.reason
}
