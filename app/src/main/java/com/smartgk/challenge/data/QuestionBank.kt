package com.smartgk.challenge.data

import android.content.Context
import com.smartgk.challenge.logic.Difficulty
import com.smartgk.challenge.logic.Question
import org.json.JSONArray
import org.json.JSONObject

/** Loads the bundled offline question files from assets. Files are checked by QuestionValidator in unit tests. */
object QuestionBank {
    private val files = listOf("questions/en_part1.json", "questions/en_part2.json")

    @Volatile
    private var cache: List<Question>? = null

    fun load(context: Context): List<Question> {
        cache?.let { return it }
        val out = ArrayList<Question>()
        for (file in files) {
            val text = context.assets.open(file).bufferedReader(Charsets.UTF_8).use { it.readText() }
            val array = JSONArray(text)
            for (i in 0 until array.length()) {
                out.add(parse(array.getJSONObject(i)))
            }
        }
        cache = out
        return out
    }

    fun parse(o: JSONObject): Question {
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
}
