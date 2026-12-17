package com.myra.ai

class MyraAgent(
    private val memory: MyraMemory = MyraMemory()
) {

    fun ask(
        provider: String,
        apiKey: String,
        question: String,
        assistantName: String,
        userName: String,
        onResult: (String) -> Unit
    ) {
        if (question.isBlank()) {
            onResult("Apna sawal likhiye.")
            return
        }

        val context = memory.buildContext()

        val prompt = buildString {
            appendLine("Tumhara naam ${assistantName.ifBlank { "Myra" }} hai.")
            appendLine("User ka naam ${userName.ifBlank { "दोस्त" }} hai.")
            appendLine("Hindi mein saral aur upyogi jawab do.")
            appendLine("Pichhli baatcheet:")
            appendLine(context.ifBlank { "Abhi koi purani baatcheet nahi hai." })
            appendLine()
            appendLine("User ka naya sawal:")
            appendLine(question)
        }

        AiClient.ask(provider, apiKey, prompt) { answer ->
            if (!answer.startsWith("AI Error:")) {
                memory.addExchange(question, answer)
            }
            onResult(answer)
        }
    }

    fun clearMemory() {
        memory.clear()
    }

    fun memorySize(): Int = memory.size()
}
