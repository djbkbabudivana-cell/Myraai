package com.myra.ai

class MyraMemory(private val maxTurns: Int = 8) {

    private data class Turn(
        val question: String,
        val answer: String
    )

    private val turns = ArrayDeque<Turn>()

    @Synchronized
    fun addExchange(question: String, answer: String) {
        if (question.isBlank() || answer.isBlank()) return

        turns.addLast(Turn(question.take(2000), answer.take(2000)))

        while (turns.size > maxTurns.coerceAtLeast(1)) {
            turns.removeFirst()
        }
    }

    @Synchronized
    fun buildContext(): String {
        return turns.joinToString("\n") { turn ->
            "User: ${turn.question}\nMyra: ${turn.answer}"
        }
    }

    @Synchronized
    fun clear() {
        turns.clear()
    }

    @Synchronized
    fun size(): Int = turns.size
}
