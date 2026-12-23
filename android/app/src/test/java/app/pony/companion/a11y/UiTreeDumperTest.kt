package app.pony.companion.a11y

import org.junit.Assert.assertEquals
import org.junit.Test

class UiTreeDumperTest {
    @Test
    fun formatsLabelFlagsAndBounds() {
        assertEquals(
            "TextView \"Stay awake\" clickable bounds=0,100,200,160",
            UiTreeDumper.nodeLine(0, "TextView", "\"Stay awake\"", listOf("clickable"), 0, 100, 200, 160),
        )
    }

    @Test
    fun indentsByDepth() {
        assertEquals(
            "    Switch bounds=10,20,30,40",
            UiTreeDumper.nodeLine(2, "Switch", null, emptyList(), 10, 20, 30, 40),
        )
    }

    @Test
    fun keepsOffscreenRowsVisibleInTheDump() {
        // A row accessibility hides from sight is still listed, tagged offscreen.
        assertEquals(
            "Switch \"Stay awake\" clickable offscreen bounds=0,0,100,50",
            UiTreeDumper.nodeLine(0, "Switch", "\"Stay awake\"", listOf("clickable", "offscreen"), 0, 0, 100, 50),
        )
    }

    @Test
    fun aBareContainerIsJustClassAndBounds() {
        assertEquals(
            "FrameLayout bounds=0,0,1080,2400",
            UiTreeDumper.nodeLine(0, "FrameLayout", null, emptyList(), 0, 0, 1080, 2400),
        )
    }

    @Test
    fun aCheckableRowReportsWhetherItIsOn() {
        assertEquals(listOf("clickable", "checked"), UiTreeDumper.nodeFlags(
            clickable = true, editable = false, focused = false, password = false,
            checkable = true, checked = true, visibleToUser = true,
        ))
        assertEquals(listOf("clickable", "unchecked"), UiTreeDumper.nodeFlags(
            clickable = true, editable = false, focused = false, password = false,
            checkable = true, checked = false, visibleToUser = true,
        ))
    }

    @Test
    fun aPlainRowHasNoCheckState() {
        assertEquals(emptyList<String>(), UiTreeDumper.nodeFlags(
            clickable = false, editable = false, focused = false, password = false,
            checkable = false, checked = false, visibleToUser = true,
        ))
    }

    @Test
    fun theCheckStateShowsOnTheSwitchLine() {
        assertEquals(
            "Switch \"Stay awake\" clickable checked bounds=0,0,100,50",
            UiTreeDumper.nodeLine(0, "Switch", "\"Stay awake\"", listOf("clickable", "checked"), 0, 0, 100, 50),
        )
    }

    @Test
    fun longTextIsCutWithAMarkAndShortTextIsLeftAlone() {
        val message = "m".repeat(500)
        assertEquals(message, UiTreeDumper.clip(message, UiTreeDumper.DEFAULT_TEXT))
        assertEquals("m".repeat(80) + "…", UiTreeDumper.clip(message, UiTreeDumper.SHORT_TEXT))
        assertEquals("abc", UiTreeDumper.clip("abc", 3))
    }

    @Test
    fun aCutNeverSplitsAnEmoji() {
        assertEquals("ab…", UiTreeDumper.clip("ab\uD83D\uDE00cd", 3))
        assertEquals("ab\uD83D\uDE00…", UiTreeDumper.clip("ab\uD83D\uDE00cd", 4))
    }

    @Test
    fun theTextLimitHasADefaultAndACeiling() {
        assertEquals(2_000, UiTreeDumper.textLimit(null))
        assertEquals(300, UiTreeDumper.textLimit(300))
        assertEquals(8_000, UiTreeDumper.textLimit(1_000_000))
        assertEquals(1, UiTreeDumper.textLimit(-5))
    }
}
