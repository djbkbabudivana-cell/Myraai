package com.myra.ai

import android.os.Handler
import android.os.Looper
import org.json.JSONObject
import org.json.JSONArray
import java.net.URL
import java.net.HttpURLConnection
import java.net.URLEncoder

object AiClient {

    fun ask(
        provider: String,
        apiKey: String,
        question: String,
        onResult: (String) -> Unit
    ) {
        Thread {
            val answer = try {
                when (provider.lowercase()) {
                    "gemini" -> askGemini(apiKey, question)
                    "openai" -> askOpenAI(apiKey, question)
                    else -> "AI provider select nahi hua."
                }
            } catch (e: Exception) {
                "AI Error: ${e.message ?: "Connection failed"}"
            }

            Handler(Looper.getMainLooper()).post {
                onResult(answer)
            }
        }.start()
    }

    private fun askGemini(key: String, question: String): String {
        val url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash-lite:generateContent"

        val body = JSONObject().put(
            "contents",
            JSONArray().put(
                JSONObject().put(
                    "parts",
                    JSONArray().put(
                        JSONObject().put(
                            "text",
                            "हिंदी में सरल और उपयोगी जवाब दो: $question"
                        )
                    )
                )
            )
        )

        val response = post(url, mapOf("x-goog-api-key" to key), body)
        return response.getJSONArray("candidates")
            .getJSONObject(0)
            .getJSONObject("content")
            .getJSONArray("parts")
            .getJSONObject(0)
            .getString("text")
    }

    private fun askOpenAI(key: String, question: String): String {
        val body = JSONObject()
            .put("model", "gpt-6.3-astra")
            .put("input", "हिंदी में सरल और उपयोगी जवाब दो: $question")

        val response = post(
            "https://api.openai.com/v1/responses",
            mapOf("Authorization" to "Bearer $key"),
            body
        )

        val output = response.getJSONArray("output")
        val answer = StringBuilder()

        for (i in 0 until output.length()) {
            val item = output.getJSONObject(i)
            val content = item.optJSONArray("content") ?: continue

            for (j in 0 until content.length()) {
                val part = content.getJSONObject(j)
                if (part.optString("type") == "output_text") {
                    answer.append(part.optString("text"))
                }
            }
        }

        return answer.toString().ifBlank {
            "OpenAI se jawab nahi mila."
        }
    }

    private fun post(
        address: String,
        headers: Map<String, String>,
        body: JSONObject
    ): JSONObject {
        val connection = URL(address).openConnection() as HttpURLConnection

        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = 15000
            connection.readTimeout = 30000
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json")

            headers.forEach { (name, value) ->
                connection.setRequestProperty(name, value)
            }

            connection.outputStream.use {
                it.write(body.toString().toByteArray(Charsets.UTF_8))
            }

            val stream = if (connection.responseCode in 200..299) {
                connection.inputStream
            } else {
                connection.errorStream
            }

            val text = stream.bufferedReader().use { it.readText() }

            if (connection.responseCode !in 200..299) {
                val message = JSONObject(text)
                    .optJSONObject("error")
                    ?.optString("message")
                    ?: "HTTP ${connection.responseCode}"
                throw Exception(message)
            }

            return JSONObject(text)
        } finally {
            connection.disconnect()
        }
    }
}
