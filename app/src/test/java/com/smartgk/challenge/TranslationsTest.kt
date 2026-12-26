package com.smartgk.challenge

import com.smartgk.challenge.logic.Difficulty
import com.smartgk.challenge.logic.Question
import com.smartgk.challenge.logic.Translation
import com.smartgk.challenge.logic.Translations
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class TranslationsTest {

    private fun english(): List<Question> = listOf(
        Question("indian_gk-101", "indian_gk", Difficulty.EASY, "Q1 english", listOf("a1", "b1", "c1", "d1"), 2, "h1"),
        Question("indian_gk-102", "indian_gk", Difficulty.MEDIUM, "Q2 english", listOf("a2", "b2", "c2", "d2"), 0, "h2"),
        Question("indian_gk-103", "indian_gk", Difficulty.HARD, "Q3 english", listOf("a3", "b3", "c3", "d3"), 3, "h3"),
    )

    @Test
    fun overlayReplacesTextOptionsAndHintForTranslatedIds() {
        val tr = mapOf(
            "indian_gk-101" to Translation("indian_gk-101", "Q1 translated", listOf("A1", "B1", "C1", "D1"), "H1")
        )
        val out = Translations.overlay(english(), tr)
        assertEquals("Q1 translated", out[0].text)
        assertEquals(listOf("A1", "B1", "C1", "D1"), out[0].options)
        assertEquals("H1", out[0].hint)
        assertTrue(out[0].translated)
    }

    @Test
    fun overlayKeepsOptionOrderCorrectIndexIdsAndCategory() {
        val tr = mapOf(
            "indian_gk-101" to Translation("indian_gk-101", "T", listOf("w", "x", "y", "z"), "H")
        )
        val out = Translations.overlay(english(), tr)
        assertEquals("y", out[0].options[out[0].correctIndex])
        assertEquals("indian_gk-101", out[0].id)
        assertEquals("indian_gk", out[0].category)
        assertEquals(Difficulty.EASY, out[0].difficulty)
    }

    @Test
    fun missingTranslationFallsBackToEnglishPerQuestion() {
        val tr = mapOf(
            "indian_gk-102" to Translation("indian_gk-102", "Q2 translated", listOf("A2", "B2", "C2", "D2"), "H2")
        )
        val out = Translations.overlay(english(), tr)
        assertEquals("Q1 english", out[0].text)
        assertFalse(out[0].translated)
        assertEquals("Q2 translated", out[1].text)
        assertTrue(out[1].translated)
        assertEquals("Q3 english", out[2].text)
        assertFalse(out[2].translated)
    }

    @Test
    fun unusableTranslationFallsBackToEnglish() {
        val bad = mapOf(
            "indian_gk-101" to Translation("indian_gk-101", "", listOf("A", "B", "C", "D"), "H"),
            "indian_gk-102" to Translation("indian_gk-102", "T", listOf("A", "A", "C", "D"), "H"),
            "indian_gk-103" to Translation("indian_gk-103", "T", listOf("A", "B", "C"), "H"),
        )
        val out = Translations.overlay(english(), bad)
        assertEquals(english(), out)
    }

    @Test
    fun brokenTranslationRowsAreSkippedNotFatal() {
        val json = """[
            {"id":"indian_gk-101","text":"T1","options":["a","b","c","d"],"hint":"h"},
            {"text":"no id","options":["a","b","c","d"],"hint":"h"},
            {"id":"indian_gk-102","text":"no options","hint":"h"},
            "not an object",
            {"id":"indian_gk-103","text":"T3","options":["a","b","c","d"],"hint":"h"}
        ]"""
        val map = Translations.parseTranslations(json)
        assertEquals(setOf("indian_gk-101", "indian_gk-103"), map.keys)
    }

    @Test
    fun brokenTranslationFileGivesNoTranslations() {
        assertTrue(Translations.parseTranslations("{not json").isEmpty())
    }

    @Test
    fun everyTranslationFileMatchesEnglishIds() {
        val dir = File("src/main/assets/questions")
        val englishIds = dir.listFiles()!!
            .filter { it.name.startsWith("en_") && it.name.endsWith(".json") }
            .flatMap { Translations.parseQuestions(it.readText(Charsets.UTF_8)) }
            .map { it.id }
            .toSet()
        val translationFiles = dir.listFiles()!!
            .filter { it.name.startsWith("tr_") && it.name.endsWith(".json") }
            .sortedBy { it.name }
        for (f in translationFiles) {
            val rows = Translations.parseTranslations(f.readText(Charsets.UTF_8))
            val raw = org.json.JSONArray(f.readText(Charsets.UTF_8))
            assertEquals("${f.name}: rows with problems", raw.length(), rows.size)
            for ((id, t) in rows) {
                assertTrue("${f.name}: id $id not in English", id in englishIds)
                assertTrue("${f.name}: empty text in $id", t.text.isNotBlank())
                assertTrue("${f.name}: empty hint in $id", t.hint.isNotBlank())
                assertEquals("${f.name}: options count in $id", 4, t.options.size)
                assertTrue("${f.name}: empty option in $id", t.options.all { it.isNotBlank() })
            }
        }
    }
}
