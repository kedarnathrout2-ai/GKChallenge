package com.smartgk.challenge.logic

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.temporal.IsoFields
import kotlin.random.Random

/** Pure rules for points, XP, levels, streaks, bonuses and date-based seeds. No Android code here. */
object Scoring {
    const val POINTS_PER_CORRECT = 10
    const val XP_PER_LEVEL = 200
    const val EXTRA_TIME_SECONDS = 10
    const val DAILY_BONUS_COINS = 20

    fun pointsFor(correct: Int): Int = correct.coerceAtLeast(0) * POINTS_PER_CORRECT

    /** XP for one finished quiz: 2 per correct answer, 5 for finishing, 10 more for a perfect score. */
    fun xpForQuiz(correct: Int, total: Int): Int {
        if (total <= 0) return 0
        val base = correct * 2 + 5
        return if (correct == total) base + 10 else base
    }

    /** Virtual coins only (no real money). */
    fun coinsForQuiz(correct: Int, total: Int): Int =
        correct / 2 + if (total > 0 && correct == total) 5 else 0

    fun levelFor(xp: Int): Int = 1 + xp.coerceAtLeast(0) / XP_PER_LEVEL

    fun xpIntoLevel(xp: Int): Int = xp.coerceAtLeast(0) % XP_PER_LEVEL

    /** 0 Beginner, 1 Learner, 2 Scholar, 3 Expert, 4 Genius. */
    fun rankIndexFor(level: Int): Int = when {
        level >= 35 -> 4
        level >= 20 -> 3
        level >= 10 -> 2
        level >= 5 -> 1
        else -> 0
    }

    /** Streak: same day keeps it, the next day adds one, a missed day restarts at one. */
    fun nextStreak(lastPlayed: LocalDate?, today: LocalDate, current: Int): Int {
        if (lastPlayed == null) return 1
        val gap = ChronoUnit.DAYS.between(lastPlayed, today)
        return when {
            gap == 0L -> maxOf(current, 1)
            gap == 1L -> current + 1
            else -> 1
        }
    }

    fun dailySeed(date: LocalDate): Long = date.toEpochDay()

    fun weeklySeed(date: LocalDate): Long =
        date.get(IsoFields.WEEK_BASED_YEAR).toLong() * 100L + date.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)

    /** Difficulty rises through the quiz: first 40% easy, next 35% medium, last 25% hard. */
    fun difficultyFor(index: Int, total: Int): Difficulty {
        if (total <= 0) return Difficulty.EASY
        val ratio = index.toDouble() / total
        return when {
            ratio < 0.4 -> Difficulty.EASY
            ratio < 0.75 -> Difficulty.MEDIUM
            else -> Difficulty.HARD
        }
    }

    fun canClaimDailyBonus(lastClaim: LocalDate?, today: LocalDate): Boolean = lastClaim != today

    /** Picks the questions for a mode. Seeded modes give the same set for the same date or week. */
    fun selectQuestions(
        pool: List<Question>,
        mode: Mode,
        category: String?,
        today: LocalDate,
        randomSeed: Long = System.nanoTime()
    ): List<Question> {
        val filtered = pool.filter { q ->
            (!mode.needsCategory || q.category == category) &&
                (mode.allowExpert || q.difficulty != Difficulty.EXPERT)
        }
        if (filtered.isEmpty()) return emptyList()
        val seed = when {
            mode == Mode.DAILY -> dailySeed(today)
            mode == Mode.WEEKLY -> weeklySeed(today)
            else -> randomSeed
        }
        // Sort first so the seeded choice does not depend on the order the files were read in.
        val sorted = filtered.sortedBy { it.id }
        val chosen = sorted.shuffled(Random(seed)).take(mode.count)
        return chosen.sortedBy { it.difficulty.rank }
    }

    /**
     * Questions for Play Now. The chosen level comes first; if it has too few questions, the nearest
     * levels fill the rest, so the requested count is really delivered whenever the bank is big enough.
     * [count] null means every question in the bank (Unlimited).
     */
    fun selectForPlay(pool: List<Question>, level: PlayLevel, count: Int?, randomSeed: Long): List<Question> {
        val target = count ?: pool.size
        val rng = Random(randomSeed)
        val picked = ArrayList<Question>()
        for (tier in level.tiers) {
            if (picked.size >= target) break
            val group = pool.filter { it.difficulty == tier }.sortedBy { it.id }.shuffled(rng)
            picked.addAll(group.take(target - picked.size))
        }
        return picked.sortedBy { it.difficulty.rank }
    }
}

/** The four levels on the opening screen. [tiers] lists the difficulties to use, in order of preference. */
enum class PlayLevel(val key: String, val tiers: List<Difficulty>) {
    BEGINNER("beginner", listOf(Difficulty.EASY, Difficulty.MEDIUM, Difficulty.HARD, Difficulty.EXPERT)),
    MEDIUM("medium", listOf(Difficulty.MEDIUM, Difficulty.EASY, Difficulty.HARD, Difficulty.EXPERT)),
    EXPERT("expert", listOf(Difficulty.HARD, Difficulty.EXPERT, Difficulty.MEDIUM, Difficulty.EASY)),
    GENIUS("genius", listOf(Difficulty.EXPERT, Difficulty.HARD, Difficulty.MEDIUM, Difficulty.EASY));

    companion object {
        /** Unknown or missing keys fall back to Medium. */
        fun fromKey(key: String?): PlayLevel = entries.firstOrNull { it.key == key } ?: MEDIUM
    }
}
