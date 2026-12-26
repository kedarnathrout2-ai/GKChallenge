package com.smartgk.challenge.data

import android.content.Context
import com.smartgk.challenge.logic.Question
import com.smartgk.challenge.logic.Translations

/**
 * Loads the bundled offline questions. Every assets/questions/en_*.json file is English and is loaded.
 * For another language, tr_<lang>.json (same ids) replaces text, options and hint where it is usable.
 * Results are cached per language, so changing the language in Settings gives the new language.
 */
object QuestionBank {
    private const val DIR = "questions"

    private val cache = HashMap<String, List<Question>>()

    @Synchronized
    fun load(context: Context, lang: String): List<Question> {
        val key = lang.ifBlank { "en" }
        cache[key]?.let { return it }
        val english = englishFiles(context).flatMap { name ->
            Translations.parseQuestions(readAsset(context, "$DIR/$name"))
        }
        val translations = if (key == "en") {
            emptyMap()
        } else {
            val name = "$DIR/tr_$key.json"
            if (exists(context, name)) Translations.parseTranslations(readAsset(context, name)) else emptyMap()
        }
        val result = Translations.overlay(english, translations)
        cache[key] = result
        return result
    }

    /** Names of the English files, sorted, e.g. en_part1.json. */
    fun englishFiles(context: Context): List<String> =
        (context.assets.list(DIR) ?: emptyArray())
            .filter { it.startsWith("en_") && it.endsWith(".json") }
            .sorted()

    /** Language codes that have a translation file in the app (for the status and tests). */
    fun translationFiles(context: Context): List<String> =
        (context.assets.list(DIR) ?: emptyArray())
            .filter { it.startsWith("tr_") && it.endsWith(".json") }
            .sorted()

    private fun readAsset(context: Context, path: String): String =
        context.assets.open(path).bufferedReader(Charsets.UTF_8).use { it.readText() }

    private fun exists(context: Context, path: String): Boolean =
        try {
            context.assets.open(path).close()
            true
        } catch (e: Exception) {
            false
        }
}
