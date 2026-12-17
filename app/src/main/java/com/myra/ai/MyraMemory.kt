package com.myra.ai

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class MemoryEntry(
    val id: String,
    val type: String,
    val content: String,
    val createdAt: Long,
    val updatedAt: Long
)

class MyraMemory(context: Context) {

    private val prefs = context.getSharedPreferences(
        "myra_permanent_memory",
        Context.MODE_PRIVATE
    )

    private val storageKey = "memory_entries"

    private val entries = mutableListOf<MemoryEntry>()

    init {
        loadFromStorage()
    }

    @Synchronized
    private fun loadFromStorage() {
        entries.clear()

        val saved = prefs.getString(storageKey, null) ?: return

        try {
            val array = JSONArray(saved)

            for (i in 0 until array.length()) {
                val item = array.getJSONObject(i)

                entries.add(
                    MemoryEntry(
                        id = item.getString("id"),
                        type = item.getString("type"),
                        content = item.getString("content"),
                        createdAt = item.getLong("createdAt"),
                        updatedAt = item.getLong("updatedAt")
                    )
                )
            }
        } catch (e: Exception) {
            android.util.Log.e(
                "MyraMemory",
                "Memory loading failed",
                e
            )
        }
    }

    @Synchronized
    private fun saveToStorage(): Boolean {
        val array = JSONArray()

        entries.forEach { entry ->
            array.put(
                JSONObject()
                    .put("id", entry.id)
                    .put("type", entry.type)
                    .put("content", entry.content)
                    .put("createdAt", entry.createdAt)
                    .put("updatedAt", entry.updatedAt)
            )
        }

        return prefs.edit()
            .putString(storageKey, array.toString())
            .commit()
    }

    @Synchronized
    fun addMemory(content: String): Boolean {
        if (content.isBlank()) return false

        val now = System.currentTimeMillis()

        entries.add(
            MemoryEntry(
                id = UUID.randomUUID().toString(),
                type = "note",
                content = content.trim(),
                createdAt = now,
                updatedAt = now
            )
        )

        return saveToStorage()
    }

    @Synchronized
    fun addExchange(question: String, answer: String): Boolean {
        if (question.isBlank() || answer.isBlank()) return false

        val now = System.currentTimeMillis()

        entries.add(
            MemoryEntry(
                id = UUID.randomUUID().toString(),
                type = "conversation",
                content = "User: ${question.trim()}\nMyra: ${answer.trim()}",
                createdAt = now,
                updatedAt = now
            )
        )

        return saveToStorage()
    }

    @Synchronized
    fun allEntries(): List<MemoryEntry> {
        return entries.toList().asReversed()
    }

    @Synchronized
    fun searchMemory(query: String): List<MemoryEntry> {
        if (query.isBlank()) return allEntries()

        return entries.filter {
            it.content.contains(query.trim(), ignoreCase = true)
        }.asReversed()
    }

    @Synchronized
    fun updateMemory(id: String, newContent: String): Boolean {
        if (newContent.isBlank()) return false

        val index = entries.indexOfFirst { it.id == id }
        if (index == -1) return false

        val old = entries[index]

        entries[index] = old.copy(
            content = newContent.trim(),
            updatedAt = System.currentTimeMillis()
        )

        return saveToStorage()
    }

    @Synchronized
    fun buildContext(): String {
        return entries
            .takeLast(20)
            .joinToString("\n") { it.content }
    }

    @Synchronized
    fun size(): Int = entries.size

    @Synchronized
    fun exportJson(): String {
        val array = JSONArray()

        entries.forEach { entry ->
            array.put(
                JSONObject()
                    .put("id", entry.id)
                    .put("type", entry.type)
                    .put("content", entry.content)
                    .put("createdAt", entry.createdAt)
                    .put("updatedAt", entry.updatedAt)
            )
        }

        return JSONObject()
            .put("format", "myra-memory-v1")
            .put("entries", array)
            .toString(2)
    }

    @Synchronized
    fun importJson(backup: String): Int {
        val root = JSONObject(backup)

        require(root.getString("format") == "myra-memory-v1") {
            "Invalid Myra Memory backup"
        }

        val array = root.getJSONArray("entries")
        var imported = 0

        for (i in 0 until array.length()) {
            val item = array.getJSONObject(i)
            val id = item.getString("id")

            if (entries.none { it.id == id }) {
                entries.add(
                    MemoryEntry(
                        id = id,
                        type = item.getString("type"),
                        content = item.getString("content"),
                        createdAt = item.getLong("createdAt"),
                        updatedAt = item.getLong("updatedAt")
                    )
                )
                imported++
            }
        }

        if (!saveToStorage()) {
            throw IllegalStateException("Memory could not be saved")
        }

        return imported
    }
}
