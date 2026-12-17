package dev.novanest.verso.ai

import dev.novanest.verso.domain.Question
import dev.novanest.verso.domain.QuestionSet
import dev.novanest.verso.domain.QuestionType
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

object QuestionSetParser {
    private val json = Json { ignoreUnknownKeys = true }

    fun parse(raw: String): QuestionSet {
        val cleaned = stripCodeFence(raw.trim())
        val root = json.parseToJsonElement(cleaned).jsonObject
        val questions = root.getValue("questions").jsonArray.mapIndexed { index, element ->
            parseQuestion(element.jsonObject, index)
        }
        return QuestionSet(questions)
    }

    private fun parseQuestion(obj: JsonObject, index: Int): Question {
        val typeRaw = obj.string("type")
            ?: error("question missing type")
        val type = when (typeRaw) {
            "recall" -> QuestionType.RECALL
            "inference" -> QuestionType.INFERENCE
            "main_idea" -> QuestionType.MAIN_IDEA
            else -> error("unknown question type: $typeRaw")
        }
        val choices = obj.array("choices")?.mapNotNull { it.jsonPrimitive.contentOrNull }
            ?: error("question missing choices")
        return Question(
            id = obj.string("id") ?: "q${index + 1}",
            type = type,
            question = obj.string("question") ?: error("question missing question text"),
            keyPoints = obj.array("key_points")?.mapNotNull { it.jsonPrimitive.contentOrNull }
                ?: error("question missing key_points"),
            evidenceQuote = obj.string("evidence_quote")
                ?: error("question missing evidence_quote"),
            choices = choices,
            correctIndex = obj.int("correct_index")
                ?: error("question missing correct_index"),
        )
    }

    private fun JsonObject.string(key: String): String? =
        get(key)?.jsonPrimitive?.contentOrNull

    private fun JsonObject.int(key: String): Int? =
        get(key)?.jsonPrimitive?.intOrNull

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
