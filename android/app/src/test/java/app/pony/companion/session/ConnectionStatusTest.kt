package app.pony.companion.session

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ConnectionStatusTest {
    @Test
    fun captureDialogDoesNotOverwriteALiveRelay() {
        assertFalse(ConnectionStatus.shouldMarkStarting(Connection.Connected))
        assertFalse(ConnectionStatus.shouldMarkStarting(Connection.Reconnecting))
    }

    @Test
    fun captureDialogMarksStartingWhenTheSessionIsNotLive() {
        assertTrue(ConnectionStatus.shouldMarkStarting(Connection.Idle))
        assertTrue(ConnectionStatus.shouldMarkStarting(Connection.Pairing))
        assertTrue(ConnectionStatus.shouldMarkStarting(Connection.Error))
        assertTrue(ConnectionStatus.shouldMarkStarting(Connection.Ending))
    }

    @Test
    fun attachRestoresConnectedWhenTheRelayIsAlreadyReady() {
        assertTrue(
            ConnectionStatus.shouldRestoreConnected(
                uiConnection = Connection.Pairing,
                sessionLive = true,
                relayReady = true,
            ),
        )
        assertTrue(
            ConnectionStatus.shouldRestoreConnected(
                uiConnection = Connection.Idle,
                sessionLive = true,
                relayReady = true,
            ),
        )
        assertTrue(
            ConnectionStatus.shouldRestoreConnected(
                uiConnection = Connection.Reconnecting,
                sessionLive = true,
                relayReady = true,
            ),
        )
    }

    @Test
    fun attachLeavesAHealthyConnectedUiAlone() {
        assertFalse(
            ConnectionStatus.shouldRestoreConnected(
                uiConnection = Connection.Connected,
                sessionLive = true,
                relayReady = true,
            ),
        )
    }

    @Test
    fun attachDoesNotClaimConnectedWithoutALiveRelay() {
        assertFalse(
            ConnectionStatus.shouldRestoreConnected(
                uiConnection = Connection.Pairing,
                sessionLive = true,
                relayReady = false,
            ),
        )
        assertFalse(
            ConnectionStatus.shouldRestoreConnected(
                uiConnection = Connection.Pairing,
                sessionLive = false,
                relayReady = true,
            ),
        )
        assertFalse(
            ConnectionStatus.shouldRestoreConnected(
                uiConnection = Connection.Reconnecting,
                sessionLive = true,
                relayReady = false,
            ),
        )
    }
}
