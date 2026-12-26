package com.smartgk.challenge

import com.smartgk.challenge.logic.Categories
import com.smartgk.challenge.logic.Difficulty
import com.smartgk.challenge.logic.Mode
import com.smartgk.challenge.logic.Question
import com.smartgk.challenge.logic.Scoring
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ScoringTest {

    private fun q(i: Int, category: String, difficulty: Difficulty) = Question(
        id = "$category-%02d".format(i),
        category = category,
        difficulty = difficulty,
        text = "Question $category $i",
        options = listOf("A", "B", "C", "D"),
        correctIndex = 0,
        hint = "Hint"
    )

    @Test
    fun pointsAreTenPerCorrectAnswer() {
        assertEquals(0, Scoring.pointsFor(0))
        assertEquals(70, Scoring.pointsFor(7))
        assertEquals(0, Scoring.pointsFor(-3))
    }

    @Test
    fun xpForQuizAddsPerfectBonus() {
        assertEquals(0, Scoring.xpForQuiz(0, 0))
        assertEquals(5, Scoring.xpForQuiz(0, 10))
        assertEquals(17, Scoring.xpForQuiz(6, 10))
        assertEquals(35, Scoring.xpForQuiz(10, 10)) // 20 + 5 + 10
    }

    @Test
    fun virtualCoinsOnlyForHalfAndPerfect() {
        assertEquals(0, Scoring.coinsForQuiz(0, 10))
        assertEquals(3, Scoring.coinsForQuiz(7, 10))
        assertEquals(10, Scoring.coinsForQuiz(10, 10)) // 5 + 5 perfect bonus
        assertEquals(0, Scoring.coinsForQuiz(0, 0))
    }

    @Test
    fun levelsAndRanks() {
        assertEquals(1, Scoring.levelFor(0))
        assertEquals(1, Scoring.levelFor(199))
        assertEquals(2, Scoring.levelFor(200))
        assertEquals(35, Scoring.levelFor(200 * 34))
        assertEquals(1, Scoring.levelFor(-50))
        assertEquals(15, Scoring.xpIntoLevel(215))
        assertEquals(0, Scoring.rankIndexFor(1))
        assertEquals(1, Scoring.rankIndexFor(5))
        assertEquals(2, Scoring.rankIndexFor(10))
        assertEquals(3, Scoring.rankIndexFor(20))
        assertEquals(4, Scoring.rankIndexFor(35))
    }

    @Test
    fun streakRules() {
        val today = LocalDate.of(2026, 5, 10)
        assertEquals(1, Scoring.nextStreak(null, today, 0))
        assertEquals(4, Scoring.nextStreak(today.minusDays(1), today, 3))
        assertEquals(3, Scoring.nextStreak(today, today, 3))
        assertEquals(1, Scoring.nextStreak(today.minusDays(2), today, 9))
        assertEquals(1, Scoring.nextStreak(today.minusDays(40), today, 9))
    }

    @Test
    fun dailyBonusOncePerDay() {
        val today = LocalDate.of(2026, 5, 10)
        assertTrue(Scoring.canClaimDailyBonus(null, today))
        assertTrue(Scoring.canClaimDailyBonus(today.minusDays(1), today))
        assertFalse(Scoring.canClaimDailyBonus(today, today))
    }

    @Test
    fun difficultyRisesThroughQuiz() {
        assertEquals(Difficulty.EASY, Scoring.difficultyFor(0, 10))
        assertEquals(Difficulty.EASY, Scoring.difficultyFor(3, 10))
        assertEquals(Difficulty.MEDIUM, Scoring.difficultyFor(4, 10))
        assertEquals(Difficulty.MEDIUM, Scoring.difficultyFor(6, 10))
        assertEquals(Difficulty.MEDIUM, Scoring.difficultyFor(7, 10))
        assertEquals(Difficulty.HARD, Scoring.difficultyFor(8, 10))
        assertEquals(Difficulty.EASY, Scoring.difficultyFor(0, 0))
    }

    @Test
    fun dailySeedIsStableForSameDate() {
        val date = LocalDate.of(2026, 12, 26)
        assertEquals(Scoring.dailySeed(date), Scoring.dailySeed(LocalDate.of(2026, 12, 26)))
        assertEquals(1, Scoring.dailySeed(LocalDate.of(1970, 1, 2)))
    }

    @Test
    fun dailyChallengeGivesSameQuestionsForSameDay() {
        val pool = Categories.all.flatMap { cat ->
            (1..25).map { i -> q(i, cat, if (i % 2 == 0) Difficulty.EASY else Difficulty.HARD) }
        }
        val day = LocalDate.of(2026, 12, 26)
        val a = Scoring.selectQuestions(pool, Mode.DAILY, null, day, randomSeed = 1L)
        val b = Scoring.selectQuestions(pool.reversed(), Mode.DAILY, null, day, randomSeed = 99L)
        assertEquals(10, a.size)
        assertEquals(a.map { it.id }, b.map { it.id })
    }

    @Test
    fun expertQuestionsOnlyInExamPrep() {
        val pool = listOf(
            q(1, "science", Difficulty.EXPERT),
            q(2, "science", Difficulty.EASY),
            q(3, "science", Difficulty.EASY)
        )
        val quick = Scoring.selectQuestions(pool, Mode.QUICK, null, LocalDate.of(2026, 1, 1), randomSeed = 5L)
        assertTrue(quick.none { it.difficulty == Difficulty.EXPERT })
        val exam = Scoring.selectQuestions(pool, Mode.EXAM, null, LocalDate.of(2026, 1, 1), randomSeed = 5L)
        assertTrue(exam.any { it.difficulty == Difficulty.EXPERT })
    }

    @Test
    fun topicModeUsesOnlyChosenCategory() {
        val pool = listOf(q(1, "science", Difficulty.EASY), q(2, "sports", Difficulty.EASY))
        val picked = Scoring.selectQuestions(pool, Mode.TOPIC, "sports", LocalDate.of(2026, 1, 1), randomSeed = 1L)
        assertEquals(listOf("sports"), picked.map { it.category }.distinct())
    }

    @Test
    fun emptyPoolGivesNoQuestions() {
        val picked = Scoring.selectQuestions(emptyList(), Mode.QUICK, null, LocalDate.of(2026, 1, 1))
        assertNull(picked.firstOrNull())
        assertEquals(0, picked.size)
    }
}
