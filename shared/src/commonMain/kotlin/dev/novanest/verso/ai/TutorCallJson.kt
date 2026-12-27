package dev.novanest.verso.ai

import dev.novanest.verso.domain.TutorMode
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray

object TutorCallJson {
    private val json = Json { ignoreUnknownKeys = true }

    fun encode(ctx: TutorContext, mode: TutorMode): String {
        val root = buildJsonObject {
            put("title", ctx.title)
            put("passage", ctx.passage)
            put("mode", mode.name)
            putJsonArray("missed_points") {
                ctx.missedPoints.forEach { add(JsonPrimitive(it)) }
            }
            putJsonArray("quiz") {
                ctx.quiz.forEach { item ->
                    add(
                        buildJsonObject {
                            put("id", item.id)
                            put("type", item.type)
                            put("question", item.question)
                            putJsonArray("key_points") {
                                item.keyPoints.forEach { add(JsonPrimitive(it)) }
                            }
                            put("answer", item.answer)
                            put("score", item.score)
                            putJsonArray("missed") {
                                item.missed.forEach { add(JsonPrimitive(it)) }
                            }
                            putJsonArray("hit") {
                                item.hit.forEach { add(JsonPrimitive(it)) }
                            }
                        },
                    )
                }
            }
        }
        return json.encodeToString(JsonObject.serializer(), root)
    }

    fun decode(raw: String): Pair<TutorContext, TutorMode> {
        val root = json.parseToJsonElement(raw).jsonObject
        val mode = runCatching {
            TutorMode.valueOf(root["mode"]?.jsonPrimitive?.content ?: TutorMode.EXPLAIN_MISSED.name)
        }.getOrDefault(TutorMode.EXPLAIN_MISSED)
        val quiz = (root["quiz"] as? JsonArray).orEmpty().map { element ->
            val obj = element.jsonObject
            TutorQuizItem(
                id = obj.string("id"),
                type = obj.string("type"),
                question = obj.string("question"),
                keyPoints = obj.stringList("key_points"),
                answer = obj.string("answer"),
                score = obj["score"]?.jsonPrimitive?.int ?: 0,
                missed = obj.stringList("missed"),
                hit = obj.stringList("hit"),
            )
        }
        val ctx = TutorContext(
            title = root.string("title"),
            passage = root.string("passage"),
            quiz = quiz,
            missedPoints = root.stringList("missed_points"),
        )
        return ctx to mode
    }

    private fun JsonObject.string(key: String): String =
        this[key]?.jsonPrimitive?.contentOrNull.orEmpty()

    private fun JsonObject.stringList(key: String): List<String> =
        (this[key] as? JsonArray)?.mapNotNull { it.jsonPrimitive.contentOrNull }.orEmpty()

    private fun JsonArray?.orEmpty(): JsonArray = this ?: JsonArray(emptyList())
}
