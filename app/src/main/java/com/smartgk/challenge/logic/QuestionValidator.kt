package com.smartgk.challenge.logic

import org.json.JSONArray
import org.json.JSONObject

/**
 * Checks question JSON files. Used when the app loads the bank and by the unit tests.
 * Each file is a JSON array of objects with: id, category, difficulty, text, options (4), correct (0-3), hint.
 */
object QuestionValidator {

    /** Returns a list of problems. An empty list means the file is valid. */
    fun validate(json: String, fileName: String): List<String> {
        val problems = mutableListOf<String>()
        val array = try {
            JSONArray(json)
        } catch (e: Exception) {
            return listOf("$fileName: not a valid JSON array")
        }
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i)
            if (obj == null) {
                problems += "$fileName[$i]: not an object"
                continue
            }
            problems += checkOne(obj, "$fileName[$i]")
        }
        return problems
    }

    /** Checks one question object. */
    fun checkOne(obj: JSONObject, where: String): List<String> {
        val problems = mutableListOf<String>()
        val id = obj.optString("id").trim()
        if (id.isEmpty()) problems += "$where: missing id"
        val category = obj.optString("category")
        if (category !in Categories.all) problems += "$where: unknown category '$category'"
        if (Difficulty.fromKey(obj.optString("difficulty")) == null) {
            problems += "$where: unknown difficulty"
        }
        val text = obj.optString("text").trim()
        if (text.isEmpty()) problems += "$where: empty question text"
        val hint = obj.optString("hint").trim()
        if (hint.isEmpty()) problems += "$where: empty hint"
        val options = obj.optJSONArray("options")
        if (options == null || options.length() != 4) {
            problems += "$where: needs exactly 4 options"
        } else {
            val texts = (0 until 4).map { options.optString(it).trim() }
            if (texts.any { it.isEmpty() }) problems += "$where: an option is empty"
            if (texts.toSet().size != texts.size) problems += "$where: options are not all different"
        }
        val correct = obj.optInt("correct", -1)
        if (!obj.has("correct") || correct !in 0..3) problems += "$where: correct index must be 0 to 3"
        return problems
    }

    /** Finds question texts that appear more than once, ignoring case and extra spaces. */
    fun duplicateTexts(texts: List<String>): List<String> =
        texts.map { it.trim().lowercase().replace(Regex("\\s+"), " ") }
            .groupingBy { it }.eachCount()
            .filter { it.value > 1 }.keys.toList()
}
