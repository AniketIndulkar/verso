package dev.novanest.verso.ai

import dev.novanest.verso.domain.Grade
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

object GradeParser {
    private val json = Json { ignoreUnknownKeys = true }

    fun parse(raw: String): Grade {
        val cleaned = stripCodeFence(raw.trim())
        val obj = json.parseToJsonElement(cleaned).jsonObject
        return Grade(
            score = obj.int("score") ?: error("grade missing score"),
            hit = obj.array("hit")?.mapNotNull { it.jsonPrimitive.contentOrNull }.orEmpty(),
            missed = obj.array("missed")?.mapNotNull { it.jsonPrimitive.contentOrNull }.orEmpty(),
            contradiction = obj.boolean("contradiction")
                ?: error("grade missing contradiction"),
            evidenceQuote = obj.string("evidence_quote")
                ?: error("grade missing evidence_quote"),
            feedback = obj.string("feedback")
                ?: error("grade missing feedback"),
        )
    }

    private fun JsonObject.string(key: String): String? =
        get(key)?.jsonPrimitive?.contentOrNull

    private fun JsonObject.int(key: String): Int? =
        get(key)?.jsonPrimitive?.intOrNull

    private fun JsonObject.boolean(key: String): Boolean? =
        get(key)?.jsonPrimitive?.booleanOrNull

    private fun JsonObject.array(key: String): JsonArray? =
        get(key)?.jsonArray

    private fun stripCodeFence(text: String): String {
        if (!text.startsWith("```")) return text
        val withoutFence = text.removePrefix("```").trimStart()
        val body = if (withoutFence.startsWith("json", ignoreCase = true)) {
            withoutFence.drop(4).trimStart()
        } else {
            withoutFence
        }
        return body.substringBeforeLast("```").trim()
    }
}
