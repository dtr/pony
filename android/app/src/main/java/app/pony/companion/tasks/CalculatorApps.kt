package app.pony.companion.tasks

/**
 * Exact package names of known calculator apps. Shared by [AppFinder] and
 * the safety policy so a keypad C / backspace tap can be recognised without
 * trusting a remote caller's claimed package.
 */
object CalculatorApps {
    val PACKAGES: List<String> = listOf(
        "com.sec.android.app.popupcalculator",
        "com.google.android.calculator",
        "com.android.calculator2",
        "com.miui.calculator",
        "com.oneplus.calculator",
        "com.coloros.calculator",
        "com.oppo.calculator",
        "com.huawei.calculator",
        "com.asus.calculator",
        "com.motorola.calculator",
    )

    fun isKnown(packageName: String?): Boolean {
        val pkg = packageName?.trim().orEmpty()
        return pkg.isNotEmpty() && pkg in PACKAGES
    }
}
