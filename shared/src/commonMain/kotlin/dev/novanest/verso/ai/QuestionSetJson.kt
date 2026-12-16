package dev.novanest.verso.ai

import dev.novanest.verso.domain.QuestionSet
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray

object QuestionSetJson {
    private val json = Json { ignoreUnknownKeys = true }

    fun encode(questions: QuestionSet): String {
        val root = buildJsonObject {
            putJsonArray("questions") {
                questions.questions.forEach { q ->
                    add(
                        buildJsonObject {
                            put("id", q.id)
                            put("type", q.type.name)
                            put("question", q.question)
                            putJsonArray("key_points") {
                                q.keyPoints.forEach { add(JsonPrimitive(it)) }
                            }
                            put("evidence_quote", q.evidenceQuote)
                            putJsonArray("choices") {
                                q.choices.forEach { add(JsonPrimitive(it)) }
                            }
                            put("correct_index", q.correctIndex)
                        },
                    )
                }
            }
        }
        return json.encodeToString(JsonObject.serializer(), root)
    }

    fun decode(raw: String): QuestionSet {
        if (raw.isBlank()) return QuestionSet(emptyList())
        // Reuse the AI parser path for wire format that already uses contract field names,
        // but Activity encodes type as enum name (RECALL). Normalize first.
        val root = json.parseToJsonElement(raw)
        if (root !is JsonObject) error("questions payload must be an object")
        val array = root["questions"] as? JsonArray ?: error("missing questions")
        val normalized = buildJsonObject {
            putJsonArray("questions") {
                array.forEach { element ->
                    val obj = element as JsonObject
                    add(
                        buildJsonObject {
                            obj.forEach { (key, value) ->
                                if (key == "type" && value is JsonPrimitive) {
                                    put(
                                        "type",
                                        when (value.content.uppercase()) {
                                            "RECALL" -> "recall"
                                            "INFERENCE" -> "inference"
                                            "MAIN_IDEA" -> "main_idea"
                                            else -> value.content
                                        },
                                    )
                                } else {
                                    put(key, value)
                                }
                            }
                        },
                    )
                }
            }
        }
        return QuestionSetParser.parse(normalized.toString())
    }
}
