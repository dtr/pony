package app.pony.companion.tasks

import android.content.Context
import android.content.Intent
import android.provider.AlarmClock
import app.pony.companion.a11y.PonyAccessibilityService
import app.pony.companion.display.ScreenRouter
import org.json.JSONObject

/** Finds an installed app by the name the owner said. */
object AppFinder {
    data class App(val packageName: String, val label: String)

    private val aliases = mapOf(
        "calculator" to CalculatorApps.PACKAGES,
        "camera" to listOf("com.sec.android.app.camera", "com.google.android.GoogleCamera", "com.android.camera2", "com.android.camera"),
        "settings" to listOf("com.android.settings"),
        "clock" to listOf("com.sec.android.app.clockpackage", "com.google.android.deskclock", "com.android.deskclock"),
        "photos" to listOf("com.google.android.apps.photos", "com.sec.android.gallery3d"),
        "gallery" to listOf("com.sec.android.gallery3d", "com.google.android.apps.photos"),
        "notes" to listOf("com.samsung.android.app.notes", "com.google.android.keep"),
        "messages" to listOf("com.samsung.android.messaging", "com.google.android.apps.messaging"),
        "calendar" to listOf("com.samsung.android.calendar", "com.google.android.calendar"),
        "browser" to listOf("com.sec.android.app.sbrowser", "com.android.chrome"),
        "maps" to listOf("com.google.android.apps.maps"),
        "files" to listOf("com.sec.android.app.myfiles", "com.google.android.apps.nbu.files"),
    )

    fun find(context: Context, query: String): App? {
        val pm = context.packageManager
        val launchers = runCatching {
            pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
        }.getOrDefault(emptyList())
        val apps = launchers.mapNotNull { info ->
            val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
            App(pkg, info.loadLabel(pm).toString())
        }.distinctBy { it.packageName }
        val wanted = query.lowercase().trim()
        aliases[wanted]?.firstNotNullOfOrNull { pkg -> apps.firstOrNull { it.packageName == pkg } }?.let { return it }
        return apps.firstOrNull { it.label.lowercase() == wanted }
            ?: apps.firstOrNull { it.label.lowercase().startsWith(wanted) }
            ?: apps.firstOrNull { it.label.lowercase().contains(wanted) }
            ?: aliases.entries.firstOrNull { (name, _) -> wanted.contains(name) }?.value
                ?.firstNotNullOfOrNull { pkg -> apps.firstOrNull { it.packageName == pkg } }
    }
}

/**
 * Runs Pony Basics on the main screen, where the owner can watch. Every
 * press is a real accessibility action on the app in front, recorded as a
 * step of the live task.
 */
object SkillRunner {
    data class Outcome(val ok: Boolean, val message: String)

    fun run(context: Context, skills: List<Skill>, cancelled: () -> Boolean): Outcome {
        if (PonyAccessibilityService.instance == null) {
            return Outcome(false, "Turn on Pony control first, then try again.")
        }
        var message: String? = null
        for (skill in skills) {
            if (cancelled()) return Outcome(false, "Stopped.")
            val a11y = PonyAccessibilityService.instance ?: return Outcome(false, "Pony control turned off.")
            when (skill) {
                is Skill.OpenApp -> {
                    val app = AppFinder.find(context, skill.query)
                        ?: return Outcome(false, missingApp(skill.query))
                    val opened = ScreenRouter.open(context, app.packageName, JSONObject().put("display", "main"), consent = { true })
                    TaskRuntime.step(StepKind.Open, "Opened ${app.label}", opened.ok)
                    if (!opened.ok) return Outcome(false, "${app.label} didn't open.")
                    ScreenRouter.expectPackage(app.packageName)
                    if (!awaitForeground(a11y, app.packageName, 6_000, cancelled)) {
                        return Outcome(false, "${app.label} didn't come to the front.")
                    }
                    pause(450)
                    message = message ?: "Opened ${app.label}."
                }
                is Skill.Calculate -> {
                    val outcome = calculate(a11y, skill, cancelled)
                    if (!outcome.ok) return outcome
                    message = outcome.message
                }
                is Skill.SetTimer -> {
                    val intent = Intent(AlarmClock.ACTION_SET_TIMER)
                        .putExtra(AlarmClock.EXTRA_LENGTH, skill.seconds)
                        .putExtra(AlarmClock.EXTRA_SKIP_UI, false)
                        .putExtra(AlarmClock.EXTRA_MESSAGE, "Pony")
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    val ok = runCatching { a11y.launch(intent, null) }.getOrDefault(false)
                    val length = describe(skill.seconds)
                    TaskRuntime.step(StepKind.Open, "Set a $length timer in Clock", ok)
                    if (!ok) return Outcome(false, "The clock app didn't take the timer.")
                    message = "Your $length timer is running."
                }
                Skill.GoHome -> {
                    val ok = a11y.press("home")
                    TaskRuntime.step(StepKind.Key, "Went to the home screen", ok)
                    message = message ?: "Home screen."
                }
                Skill.GoBack -> {
                    val ok = a11y.press("back")
                    TaskRuntime.step(StepKind.Key, "Went back", ok)
                    message = message ?: "Went back."
                }
            }
        }
        return Outcome(true, message ?: "Done.")
    }

    private fun calculate(a11y: PonyAccessibilityService, skill: Skill.Calculate, cancelled: () -> Boolean): Outcome {
        val answer = skill.answer
        for (key in skill.keys) {
            if (cancelled()) return Outcome(false, "Stopped.")
            val (labels, ids) = targets(key)
            if (key == CalcKey.Clear) {
                val before = a11y.calculatorNodes()
                val pressed = a11y.pressControl(labels, ids)
                if (pressed == null) {
                    if (!CalculatorDisplay.looksEmpty(before)) {
                        TaskRuntime.step(StepKind.Tap, "Couldn't find “${key.label}”", ok = false)
                        return Outcome(false, "The calculator in front has no “${key.label}” key Pony can press, and the display is not empty.")
                    }
                    continue
                }
                TaskRuntime.step(StepKind.Tap, "Tapped “${key.label}”")
                pause(220)
                val after = a11y.calculatorNodes()
                if (CalculatorDisplay.demonstrablyNotCleared(after)) {
                    TaskRuntime.step(StepKind.Read, "Clear left the previous input on the display", ok = false)
                    return Outcome(false, "Clear didn't empty the calculator display.")
                }
                continue
            }
            val pressed = a11y.pressControl(labels, ids)
            if (pressed == null) {
                TaskRuntime.step(StepKind.Tap, "Couldn't find “${key.label}”", ok = false)
                return Outcome(false, "The calculator in front has no “${key.label}” key Pony can press.")
            }
            TaskRuntime.step(StepKind.Tap, "Tapped “${key.label}”")
            pause(if (key == CalcKey.Equals) 500 else 220)
        }
        val expression = skill.expression
        if (answer == null) {
            return Outcome(true, "$expression has no answer. The calculator shows why.")
        }
        val nodes = a11y.calculatorNodes()
        val raw = CalculatorDisplay.resultText(nodes)
        if (raw == null) {
            TaskRuntime.step(StepKind.Read, "Couldn't read the calculator display", ok = false)
            return Outcome(false, "Pony couldn't read the result from the calculator display.")
        }
        val shown = CalculatorDisplay.shownValue(raw)
        TaskRuntime.step(StepKind.Read, "Read the result: $shown")
        return if (CalculatorDisplay.matches(raw, answer)) {
            Outcome(true, "$expression = $shown")
        } else {
            Outcome(false, "The calculator shows $shown, but $expression should be ${Basics.format(answer)}.")
        }
    }

    internal fun targets(key: CalcKey): Pair<List<String>, List<String>> = when (key) {
        is CalcKey.Digit -> if (key.char == '.') {
            listOf(".", ",", "point", "decimal point", "decimal", "komma", "virgule", "coma", "virgola", "vírgula") to
                listOf("dec_point", "btn_dot", "calc_keypad_btn_dot", "point", "decimal")
        } else {
            val d = key.char
            listOf(d.toString()) to listOf("digit_$d", "btn_0$d", "calc_keypad_btn_0$d", "btn_$d", "key_$d", "bt_0$d")
        }
        is CalcKey.Op -> when (key.op) {
            CalcOp.PLUS -> listOf("+", "plus", "add", "addition") to listOf("op_add", "btn_add", "calc_keypad_btn_add", "plus")
            CalcOp.MINUS -> listOf("−", "-", "minus", "subtract", "moins", "menos", "meno") to listOf("op_sub", "btn_sub", "calc_keypad_btn_sub", "minus")
            CalcOp.TIMES -> listOf(
                "×", "*", "x", "multiply", "times", "multiplication",
                "multiplizieren", "mal",
                "multiplier", "fois",
                "multiplicar", "por",
                "moltiplica", "moltiplicazione",
            ) to listOf("op_mul", "btn_mul", "calc_keypad_btn_mul", "multiply")
            CalcOp.DIVIDE -> listOf(
                "÷", "/", "divide", "divided by", "division",
                "teilen", "geteilt", "dividieren",
                "diviser", "divisé",
                "dividir", "dividido",
                "dividi", "diviso",
            ) to listOf("op_div", "btn_div", "calc_keypad_btn_div", "divide")
        }
        CalcKey.Equals -> listOf(
            "=", "equals", "equal", "calculate",
            "ist gleich", "gleich",
            "égal", "egale", "égale",
            "igual", "es igual",
            "uguale",
        ) to listOf("eq", "equal", "btn_equal", "calc_keypad_btn_equal", "equals")
        // View-id strings below are unverified hints only; labels are the reliable match.
        CalcKey.Clear -> listOf(
            "c", "ac", "clr", "clear", "all clear", "ce",
            "löschen", "alles löschen",
            "effacer", "tout effacer",
            "borrar", "borrar todo",
            "cancella", "cancella tutto",
            "limpar",
        ) to listOf("clr", "clear", "btn_clear", "btn_c", "calc_keypad_btn_clear", "all_clear")
    }

    private fun awaitForeground(a11y: PonyAccessibilityService, packageName: String, timeoutMs: Long, cancelled: () -> Boolean): Boolean {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (cancelled()) return false
            if (a11y.foregroundPackage() == packageName) return true
            pause(150)
        }
        return a11y.foregroundPackage() == packageName
    }

    fun missingApp(query: String): String =
        if (Basics.isCalculator(query)) {
            "This phone doesn't have a calculator app Pony can open. Install one, then try again."
        } else {
            "Pony couldn't find an app called “${query.replaceFirstChar { it.uppercase() }}” on this phone."
        }

    private fun describe(seconds: Int): String = when {
        seconds % 3600 == 0 -> "${seconds / 3600}-hour"
        seconds % 60 == 0 -> "${seconds / 60}-minute"
        else -> "$seconds-second"
    }

    private fun pause(ms: Long) {
        try {
            Thread.sleep(ms)
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
        }
    }
}
