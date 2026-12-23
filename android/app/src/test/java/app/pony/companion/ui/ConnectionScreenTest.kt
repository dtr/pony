package app.pony.companion.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import app.pony.companion.ui.screens.ConnectionScreen
import app.pony.companion.ui.screens.ConnectionState
import app.pony.companion.ui.theme.LocalStillFrame
import app.pony.companion.ui.theme.PonyTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE) // Real path math, so taps inside the rounded cards land as they do on a phone.
@Config(sdk = [33], qualifiers = "w411dp-h1400dp-xxhdpi")
class ConnectionScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val saved = mutableListOf<String>()
    private var cloudTaps = 0

    private fun show(privateRelay: String) = compose.setContent {
        CompositionLocalProvider(LocalStillFrame provides true) {
            PonyTheme(dark = false) {
                ConnectionScreen(
                    ConnectionState(true, privateRelay, emptyList(), false, "", null, null),
                    null, { cloudTaps++ }, { saved += it }, {}, {}, {},
                )
            }
        }
    }

    @Test
    fun privateNetworkCanBeChosenBeforeAnyAddressIsSaved() {
        show(privateRelay = "")
        compose.onNodeWithContentDescription("Relay address").assertIsNotEnabled()

        compose.onNodeWithText("Private network").performClick()
        compose.onNodeWithContentDescription("Relay address").assertIsEnabled()
        // Nothing is saved until there is an address, so pairing still works meanwhile.
        assertEquals(emptyList<String>(), saved)

        compose.onNodeWithContentDescription("Relay address").performTextInput("http://100.64.1.10:8787")
        compose.onNodeWithText("Save").performScrollTo().assertIsEnabled().performClick()
        assertEquals(listOf("http://100.64.1.10:8787"), saved)
    }

    @Test
    fun goingBackToPonyCloudLocksTheAddressAgain() {
        show(privateRelay = "")
        compose.onNodeWithText("Private network").performClick()
        compose.onNodeWithText("Pony Cloud").performClick()
        compose.onNodeWithContentDescription("Relay address").assertIsNotEnabled()
        assertEquals(1, cloudTaps)
    }
}
