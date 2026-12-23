package app.pony.companion.session

/**
 * Connection-status decisions that must not clobber a live relay.
 * Pure so the capture-dialog and attach paths can be unit-tested.
 */
object ConnectionStatus {
    const val STARTING_STATUS = "Starting the session…"

    /**
     * After the screen-capture dialog, Pairing is only for a session that is
     * not already Connected or Reconnecting. The relay can come up while the
     * system capture prompt is on screen.
     */
    fun shouldMarkStarting(connection: Connection): Boolean =
        connection != Connection.Connected && connection != Connection.Reconnecting

    /**
     * Attach after capture must put Connected back when the session and relay
     * are already live. A Pairing overwrite would otherwise stick until the
     * next reconnect, because ensureSession returns early on a live session.
     */
    fun shouldRestoreConnected(
        uiConnection: Connection,
        sessionLive: Boolean,
        relayReady: Boolean,
    ): Boolean {
        if (!sessionLive || !relayReady) return false
        return uiConnection != Connection.Connected
    }
}
