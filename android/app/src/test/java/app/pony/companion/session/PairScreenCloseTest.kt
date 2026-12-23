package app.pony.companion.session

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PairScreenCloseTest {
    @Test
    fun closesOnceConfirmAndCaptureGrantReachConnected() {
        assertTrue(
            PairScreenClose.shouldClose(
                ownerConfirmed = true,
                captureGrantedThisAttempt = true,
                connection = Connection.Connected,
            ),
        )
    }

    @Test
    fun staysOpenBeforeTheOwnerTapsItMatches() {
        assertFalse(
            PairScreenClose.shouldClose(
                ownerConfirmed = false,
                captureGrantedThisAttempt = true,
                connection = Connection.Connected,
            ),
        )
        assertFalse(
            PairScreenClose.shouldClose(
                ownerConfirmed = false,
                captureGrantedThisAttempt = false,
                connection = Connection.Pairing,
            ),
        )
    }

    @Test
    fun staysOpenWhenCaptureWasDeclined() {
        assertFalse(
            PairScreenClose.shouldClose(
                ownerConfirmed = true,
                captureGrantedThisAttempt = false,
                connection = Connection.Connected,
            ),
        )
        assertFalse(
            PairScreenClose.shouldClose(
                ownerConfirmed = true,
                captureGrantedThisAttempt = false,
                connection = Connection.Pairing,
            ),
        )
    }

    @Test
    fun waitsWhilePairingOrReconnecting() {
        assertFalse(
            PairScreenClose.shouldClose(
                ownerConfirmed = true,
                captureGrantedThisAttempt = true,
                connection = Connection.Pairing,
            ),
        )
        assertFalse(
            PairScreenClose.shouldClose(
                ownerConfirmed = true,
                captureGrantedThisAttempt = true,
                connection = Connection.Reconnecting,
            ),
        )
        assertTrue(
            PairScreenClose.shouldClose(
                ownerConfirmed = true,
                captureGrantedThisAttempt = true,
                connection = Connection.Connected,
            ),
        )
    }

    @Test
    fun doesNotCloseWhenPairIsOpenedLaterOnALiveSession() {
        assertFalse(
            PairScreenClose.shouldClose(
                ownerConfirmed = true,
                captureGrantedThisAttempt = false,
                connection = Connection.Connected,
            ),
        )
        assertFalse(
            PairScreenClose.shouldClose(
                ownerConfirmed = true,
                captureGrantedThisAttempt = false,
                connection = Connection.Reconnecting,
            ),
        )
    }

    @Test
    fun closesOnlyOncePerAttempt() {
        assertFalse(
            PairScreenClose.shouldClose(
                ownerConfirmed = true,
                captureGrantedThisAttempt = true,
                connection = Connection.Connected,
                alreadyClosedThisAttempt = true,
            ),
        )
    }

    @Test
    fun pairingFromHomeOrSettingsPopsBack() {
        assertFalse(
            PairScreenClose.shouldFinishOnboarding(
                currentOnboarding = false,
                previousOnboarding = false,
                canPop = true,
            ),
        )
    }

    @Test
    fun pairingFromOnboardingOrARootRouteGoesHome() {
        assertTrue(
            PairScreenClose.shouldFinishOnboarding(
                currentOnboarding = true,
                previousOnboarding = false,
                canPop = false,
            ),
        )
        assertTrue(
            PairScreenClose.shouldFinishOnboarding(
                currentOnboarding = false,
                previousOnboarding = true,
                canPop = true,
            ),
        )
        assertTrue(
            PairScreenClose.shouldFinishOnboarding(
                currentOnboarding = false,
                previousOnboarding = false,
                canPop = false,
            ),
        )
    }
}
