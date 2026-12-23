package app.pony.companion.a11y

/** One on-screen candidate for [PonyAccessibilityService.pressControl], without Android types. */
data class ControlCandidate(
    val score: Int,
    val text: String = "",
    val description: String = "",
    val viewId: String = "",
    val left: Int = 0,
    val top: Int = 0,
)

/**
 * Picks which matching control to press. Clear must never land on backspace
 * when both share a label such as German "löschen".
 */
object ControlPicker {
    private val CLEAR_LABELS = setOf(
        "c", "ac", "clr", "clear", "all clear", "ce",
        "löschen", "alles löschen",
        "effacer", "tout effacer",
        "borrar", "borrar todo",
        "cancella", "cancella tutto",
        "limpar", "limpar tudo",
    )
    private val CLEAR_IDS = setOf("clr", "clear", "btn_clear", "btn_c", "all_clear", "calc_keypad_btn_clear")
    private val ALL_CLEAR_LABELS = setOf(
        "c", "ac", "clr", "clear", "all clear", "ce",
        "alles löschen", "tout effacer", "borrar todo", "cancella tutto", "limpar tudo",
    )
    private val BACKSPACE_WORDS = listOf("backspace", "rückschritt", "ruckschritt", "rücktaste", "back space")
    private val BACKSPACE_ID = Regex("(^|[_./-])(del|delete|bsp|backspace|back)([_.-]|$)")

    fun seekingClear(labels: List<String>, idHints: List<String>): Boolean {
        val wanted = labels.map { it.trim().lowercase() }
        val ids = idHints.map { it.trim().lowercase() }
        return wanted.any { it in CLEAR_LABELS } || ids.any { hint ->
            hint in CLEAR_IDS || CLEAR_IDS.any { hint == it || hint.endsWith("_$it") }
        }
    }

    fun looksLikeBackspace(candidate: ControlCandidate): Boolean {
        val id = candidate.viewId.substringAfter(":id/").lowercase()
        val desc = candidate.description.trim().lowercase()
        val text = candidate.text.trim().lowercase()
        val blob = "$id $desc $text"
        if (BACKSPACE_WORDS.any { blob.contains(it) }) return true
        if (id.isNotEmpty() && BACKSPACE_ID.containsMatchIn(id)) return true
        if (desc in setOf("del", "delete", "entf") || text in setOf("del", "delete", "entf")) return true
        return false
    }

    fun isAllClear(candidate: ControlCandidate): Boolean {
        val id = candidate.viewId.substringAfter(":id/").lowercase()
        val desc = candidate.description.trim().lowercase()
        val text = candidate.text.trim().lowercase()
        if (text in ALL_CLEAR_LABELS || desc in ALL_CLEAR_LABELS) return true
        if (id.isEmpty()) return false
        return id.contains("clr") || id.contains("clear") || id.contains("all_clear") ||
            id == "btn_c" || id.endsWith("_btn_c") || id.endsWith("/btn_c")
    }

    /**
     * Highest score wins. Clear searches drop backspace nodes and prefer
     * all-clear labels/ids. Remaining ties go to the leftmost, then topmost.
     */
    fun choose(
        candidates: List<ControlCandidate>,
        labels: List<String>,
        idHints: List<String>,
    ): ControlCandidate? {
        if (candidates.isEmpty()) return null
        val clear = seekingClear(labels, idHints)
        val usable = if (clear) candidates.filterNot { looksLikeBackspace(it) } else candidates
        if (usable.isEmpty()) return null
        val ranked = usable.map { candidate ->
            val bonus = if (clear && isAllClear(candidate)) 8 else 0
            candidate to (candidate.score + bonus)
        }
        return ranked.minWith(
            compareByDescending<Pair<ControlCandidate, Int>> { it.second }
                .thenBy { it.first.left }
                .thenBy { it.first.top },
        ).first
    }
}
