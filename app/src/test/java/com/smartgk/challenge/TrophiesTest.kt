package com.smartgk.challenge

import com.smartgk.challenge.logic.Categories
import com.smartgk.challenge.logic.Trophies
import com.smartgk.challenge.logic.TrophyKind
import com.smartgk.challenge.logic.TrophyStats
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TrophiesTest {

    private fun stats(
        wins: Int = 0,
        correct: Int = 0,
        streak: Int = 0,
        level: Int = 1,
        cats: Map<String, Int> = emptyMap(),
        perfects: Int = 0,
        coins: Int = 0
    ) = TrophyStats(wins, correct, streak, level, cats, perfects, coins)

    @Test
    fun winNeedsSixtyPercentCorrect() {
        assertTrue(Trophies.isWin(6, 10))
        assertFalse(Trophies.isWin(5, 10))
        assertFalse(Trophies.isWin(0, 0))
    }

    @Test
    fun trophyIdsAreUniqueAndRewardsArePositive() {
        val ids = Trophies.all.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        assertTrue(Trophies.all.all { it.target > 0 && it.rewardCoins > 0 })
    }

    @Test
    fun everyCategoryHasAMasteryTrophy() {
        val mastery = Trophies.all.filter { it.kind == TrophyKind.CATEGORY }
        assertEquals(Categories.all.size, mastery.size)
        assertEquals(Categories.all.toSet(), mastery.mapNotNull { it.category }.toSet())
    }

    @Test
    fun progressIsRealAndCapped() {
        val correct50 = Trophies.all.first { it.id == "correct_50" }
        assertEquals(0.5f, Trophies.fraction(correct50, stats(correct = 25)), 0.0001f)
        assertEquals(1f, Trophies.fraction(correct50, stats(correct = 80)), 0.0001f)
        assertEquals(0f, Trophies.fraction(correct50, stats()), 0.0001f)
    }

    @Test
    fun categoryTrophyUsesThatCategoryOnly() {
        val master = Trophies.all.first { it.id == "master_sports" }
        val s = stats(cats = mapOf("sports" to 20, "science" to 99))
        assertTrue(Trophies.isUnlocked(master, s))
        assertFalse(Trophies.isUnlocked(master, stats(cats = mapOf("science" to 99))))
    }

    @Test
    fun rewardIsPaidOnceOnly() {
        val s = stats(wins = 1, correct = 10)
        val first = Trophies.newlyUnlocked(s, emptySet())
        assertTrue(first.newlyUnlocked.any { it.id == "first_win" })
        assertTrue(first.coinsAwarded > 0)

        val paid = first.newlyUnlocked.map { it.id }.toSet()
        val second = Trophies.newlyUnlocked(s, paid)
        assertTrue(second.newlyUnlocked.isEmpty())
        assertEquals(0, second.coinsAwarded)
    }

    @Test
    fun levelAndStreakTrophiesUseRealValues() {
        val s = stats(streak = 7, level = 5)
        assertTrue(Trophies.isUnlocked(Trophies.all.first { it.id == "streak_7" }, s))
        assertFalse(Trophies.isUnlocked(Trophies.all.first { it.id == "streak_30" }, s))
        assertTrue(Trophies.isUnlocked(Trophies.all.first { it.id == "level_5" }, s))
        assertFalse(Trophies.isUnlocked(Trophies.all.first { it.id == "level_10" }, s))
    }

    @Test
    fun emptyStatsUnlockNothing() {
        assertEquals(0, Trophies.unlockedCount(stats()))
    }
}
