package app.pony.companion.display

/**
 * Why a hidden-screen launch was not used, as one word a paired assistant
 * can report back. Null means it worked, or the owner has the hidden screen off.
 * This Android 9 port has no shell display, so callers never consult this.
 */
object ShellReport {
    const val NOT_GRANTED = "not_granted"
    const val SERVICE_NOT_CONNECTED = "service_not_connected"
    const val NO_DISPLAY = "no_display"
    const val DISPLAY_NOT_TRUSTED = "display_not_trusted"
    const val NO_ACTIVITY = "no_activity"
    const val APP_REFUSED = "app_refused"

    /** The display half: what stopped Pony before it even tried the app. */
    fun display(connected: Boolean, displayId: Int, trusted: Boolean): String? = when {
        !connected -> SERVICE_NOT_CONNECTED
        displayId <= 0 -> NO_DISPLAY
        !trusted -> DISPLAY_NOT_TRUSTED
        else -> null
    }
}
