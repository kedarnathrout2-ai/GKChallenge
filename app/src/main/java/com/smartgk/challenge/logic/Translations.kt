package com.smartgk.challenge.logic

import org.json.JSONArray
import org.json.JSONObject

/** One translated question. Options keep the same order as the English question. */
data class Translation(
    val id: String,
    val text: String,
    val options: List<String>,
    val hint: String
)

/**
 * Pure parsing and merging for the question bank (no Android classes, so unit tests can run it).
 *
 * English files (en_*.json) hold every question. A translation file (tr_<lang>.json) holds the same ids
 * with translated text, options and hint. Missing or broken translations fall back to English for that
 * question only.
 */
object Translations {

    /** Parses an English question file. Throws on broken JSON so the caller can report it. */
    fun parseQuestions(json: String): List<Question> {
        val array = JSONArray(json)
        val out = ArrayList<Question>(array.length())
        for (i in 0 until array.length()) {
            out.add(parseQuestion(array.getJSONObject(i)))
        }
        return out
    }

    fun parseQuestion(o: JSONObject): Question {
        val options = o.getJSONArray("options")
        return Question(
            id = o.getString("id"),
            category = o.getString("category"),
            difficulty = Difficulty.fromKey(o.getString("difficulty")) ?: Difficulty.EASY,
            text = o.getString("text"),
            options = (0 until options.length()).map { options.getString(it) },
            correctIndex = o.getInt("correct"),
            hint = o.getString("hint")
        )
    }

    /**
     * Parses a translation file into a map by id. Entries that are broken are skipped, so one bad row
     * never blocks the other questions.
     */
    fun parseTranslations(json: String): Map<String, Translation> {
        val out = LinkedHashMap<String, Translation>()
        val array = try {
            JSONArray(json)
        } catch (e: Exception) {
            return out
        }
        for (i in 0 until array.length()) {
            val o = array.optJSONObject(i) ?: continue
            val id = o.optString("id").trim()
            if (id.isEmpty()) continue
            val opts = o.optJSONArray("options") ?: continue
            val options = (0 until opts.length()).map { opts.optString(it) }
            out[id] = Translation(
                id = id,
                text = o.optString("text"),
                options = options,
                hint = o.optString("hint")
            )
        }
        return out
    }

    /** True when a translation can be used for this question: same option count and no empty parts. */
    fun isUsable(t: Translation): Boolean =
        t.text.isNotBlank() &&
            t.hint.isNotBlank() &&
            t.options.size == 4 &&
            t.options.all { it.isNotBlank() } &&
            t.options.toSet().size == 4

    /**
     * Returns the questions in the chosen language. A question takes its translation only when the
     * translation is usable; otherwise the English copy is kept with translated = false.
     * Question order, ids, categories, difficulty and the correct index are never changed by this.
     */
    fun overlay(english: List<Question>, translations: Map<String, Translation>): List<Question> =
        english.map { q ->
            val t = translations[q.id]
            if (t != null && isUsable(t)) {
                q.copy(text = t.text, options = t.options, hint = t.hint, translated = true)
            } else {
                q
            }
        }
}
