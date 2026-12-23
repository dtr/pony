package app.pony.companion.display

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ShellReportTest {
    @Test
    fun theFirstThingThatStoppedTheHiddenScreenIsNamed() {
        assertEquals("service_not_connected", ShellReport.display(connected = false, displayId = -1, trusted = false))
        assertEquals("no_display", ShellReport.display(connected = true, displayId = -1, trusted = false))
        assertEquals("display_not_trusted", ShellReport.display(connected = true, displayId = 7, trusted = false))
        assertNull(ShellReport.display(connected = true, displayId = 7, trusted = true))
    }
}
