package app.pony.companion.brain

data class ToolCall(
    val id: String,
    val name: String,
    val args: Map<String, String>,
    /**
     * The provider's own part for this call, sent back untouched in the history.
     * Gemini 3 and later attach a thought signature here and want it returned
     * exactly as received. Null for providers that don't need it.
     */
    val native: JsonValue? = null,
)

data class LoopMessage(
    val role: String,
    val text: String = "",
    val imageBase64: String? = null,
    val toolCallId: String? = null,
    val calls: List<ToolCall> = emptyList(),
)

data class ModelTurn(
    val text: String = "",
    val calls: List<ToolCall> = emptyList(),
)

data class AdapterRequest(
    val url: String,
    val headers: Map<String, String>,
    val body: String,
)

data class ScreenView(
    val tree: String,
    val imageBase64: String? = null,
)

data class LoopResult(
    val status: String,
    val message: String,
    val steps: Int,
)
