package dev.novanest.verso.domain

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long

private val json = Json { ignoreUnknownKeys = true }

internal fun parseObject(relativePath: String): JsonObject =
    json.parseToJsonElement(readContractsFile(relativePath)).jsonObject

internal fun JsonObject.reqString(key: String): String =
    getValue(key).jsonPrimitive.content

internal fun JsonObject.optString(key: String): String? {
    val value = get(key) ?: return null
    if (value is JsonNull) return null
    return value.jsonPrimitive.contentOrNull
}

internal fun JsonObject.reqInt(key: String): Int = getValue(key).jsonPrimitive.int

internal fun JsonObject.reqLong(key: String): Long = getValue(key).jsonPrimitive.long

internal fun JsonObject.reqBoolean(key: String): Boolean = getValue(key).jsonPrimitive.boolean

internal fun JsonObject.stringList(key: String): List<String> =
    getValue(key).jsonArray.map { it.jsonPrimitive.content }

internal fun JsonElement.asObject(): JsonObject = jsonObject

internal fun JsonArray.objects(): List<JsonObject> = map { it.jsonObject }

internal fun parseQuestionSet(relativePath: String): QuestionSet {
    val questions = parseObject(relativePath).getValue("questions").jsonArray.objects().map { obj ->
        Question(
            id = obj.reqString("id"),
            type = when (obj.reqString("type")) {
                "recall" -> QuestionType.RECALL
                "inference" -> QuestionType.INFERENCE
                "main_idea" -> QuestionType.MAIN_IDEA
                else -> error("Unknown question type ${obj["type"]}")
            },
            question = obj.reqString("question"),
            keyPoints = obj.stringList("key_points"),
            evidenceQuote = obj.reqString("evidence_quote"),
            choices = obj.stringList("choices"),
            correctIndex = obj.reqInt("correct_index"),
        )
    }
    return QuestionSet(questions)
}

internal fun parseGrade(relativePath: String): Grade {
    val obj = parseObject(relativePath)
    return Grade(
        score = obj.reqInt("score"),
        hit = obj.stringList("hit"),
        missed = obj.stringList("missed"),
        contradiction = obj.reqBoolean("contradiction"),
        evidenceQuote = obj.reqString("evidence_quote"),
        feedback = obj.reqString("feedback"),
    )
}

internal fun parseLearnCard(relativePath: String): LearnCard {
    val obj = parseObject(relativePath)
    return LearnCard(
        title = obj.reqString("title"),
        gotIt = obj.stringList("got_it"),
        stillFuzzy = obj.stringList("still_fuzzy"),
        oneLineSummary = obj.reqString("one_line_summary"),
        keyQuote = obj.reqString("key_quote"),
    )
}

internal fun parseExtractedAnswers(relativePath: String): ExtractedAnswerSet {
    val answers = parseObject(relativePath).getValue("answers").jsonArray.objects().map { obj ->
        ExtractedAnswer(
            questionId = obj.reqString("question_id"),
            answerText = obj.optString("answer_text"),
        )
    }
    return ExtractedAnswerSet(answers)
}

internal fun parseCapture(relativePath: String): Capture {
    val obj = parseObject(relativePath)
    return Capture(
        id = obj.reqString("id"),
        text = obj.reqString("text"),
        title = obj.optString("title"),
        url = obj.optString("url"),
        sourceType = SourceType.valueOf(obj.reqString("sourceType")),
        state = CaptureState.valueOf(obj.reqString("state")),
        createdAt = obj.reqLong("createdAt"),
        updatedAt = obj.reqLong("updatedAt"),
        syncState = SyncState.valueOf(obj.reqString("syncState")),
    )
}

internal fun readPassage(): String = readContractsFile("fixtures/passage.txt").trim()
