package app.pony.companion.session

/**
 * When the pairing screen may close after a fresh pair.
 * Pure so confirm, capture, reconnect, and a later reopen can be unit-tested.
 */
object PairScreenClose {
    /**
     * Close only for this pairing attempt: the owner tapped It matches, capture
     * was granted, and the session is Connected. Reconnecting waits. Opening
     * Pair later with a session that was already running does not close.
     */
    fun shouldClose(
        ownerConfirmed: Boolean,
        captureGrantedThisAttempt: Boolean,
        connection: Connection,
        alreadyClosedThisAttempt: Boolean = false,
    ): Boolean {
        if (alreadyClosedThisAttempt) return false
        if (!ownerConfirmed) return false
        if (!captureGrantedThisAttempt) return false
        return connection == Connection.Connected
    }

    /**
     * Pairing that started onboarding, or Pair sitting as the root route,
     * must not pop(). The existing finish path replaces the stack with Home.
     */
    fun shouldFinishOnboarding(
        currentOnboarding: Boolean,
        previousOnboarding: Boolean,
        canPop: Boolean,
    ): Boolean = currentOnboarding || previousOnboarding || !canPop
}
