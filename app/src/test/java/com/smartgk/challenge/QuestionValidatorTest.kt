package com.smartgk.challenge

import com.smartgk.challenge.logic.Categories
import com.smartgk.challenge.logic.QuestionValidator
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class QuestionValidatorTest {

    private fun assetFile(name: String): File {
        // Unit tests run with the module folder (app/) as the working directory.
        val f = File("src/main/assets/questions/$name")
        assertTrue("Missing ${f.absolutePath}", f.exists())
        return f
    }

    private fun englishFileNames(): List<String> =
        File("src/main/assets/questions").listFiles()!!
            .map { it.name }
            .filter { it.startsWith("en_") && it.endsWith(".json") }
            .sorted()

    private fun loadAll(): List<Pair<String, Any>> =
        englishFileNames().flatMap { name ->
            val arr = JSONArray(assetFile(name).readText(Charsets.UTF_8))
            (0 until arr.length()).map { name to arr.get(it) }
        }

    @Test
    fun eachFileIsValid() {
        assertTrue("No English files found", englishFileNames().isNotEmpty())
        for (name in englishFileNames()) {
            val problems = QuestionValidator.validate(assetFile(name).readText(Charsets.UTF_8), name)
            assertEquals("Problems in $name: $problems", emptyList<String>(), problems)
        }
    }

    @Test
    fun validatorRejectsBadQuestion() {
        val bad = """[{"id":"x","category":"nope","difficulty":"easy","text":"","options":["A","A","B"],"correct":5,"hint":""}]"""
        val problems = QuestionValidator.validate(bad, "bad.json")
        assertTrue(problems.any { it.contains("unknown category") })
        assertTrue(problems.any { it.contains("empty question text") })
        assertTrue(problems.any { it.contains("exactly 4 options") })
        assertTrue(problems.any { it.contains("correct index") })
    }

    @Test
    fun validatorRejectsNonArray() {
        val problems = QuestionValidator.validate("{not an array", "broken.json")
        assertEquals(1, problems.size)
    }

    @Test
    fun bankHasNoDuplicateIdsOrTextsAcrossFiles() {
        val all = loadAll().map { it.second as org.json.JSONObject }
        val ids = all.map { it.getString("id") }
        assertEquals("Duplicate ids", ids.size, ids.toSet().size)
        val texts = all.map { it.getString("text") }
        assertEquals("Duplicate question texts: ${QuestionValidator.duplicateTexts(texts)}", emptyList<String>(), QuestionValidator.duplicateTexts(texts))
    }

    @Test
    fun everyCategoryHasAtLeastTwentyFiveQuestions() {
        val all = loadAll().map { it.second as org.json.JSONObject }
        val counts = all.groupingBy { it.getString("category") }.eachCount()
        for (cat in Categories.all) {
            assertTrue("Category $cat has ${counts[cat] ?: 0} questions", (counts[cat] ?: 0) >= 25)
        }
    }

    @Test
    fun optionsAreDistinctAndCorrectIndexInRange() {
        for ((_, obj) in loadAll()) {
            val o = obj as org.json.JSONObject
            val opts = o.getJSONArray("options")
            val set = (0 until opts.length()).map { opts.getString(it).trim() }.toSet()
            assertEquals("Options not distinct in ${o.getString("id")}", 4, set.size)
            val c = o.getInt("correct")
            assertTrue("Bad correct index in ${o.getString("id")}", c in 0..3)
        }
    }
}
