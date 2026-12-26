package com.smartgk.challenge.logic

/** Real local stats that trophies are measured from. Built from Prefs. Coins here are virtual. */
data class TrophyStats(
    val wins: Int,
    val correctTotal: Int,
    val bestStreak: Int,
    val level: Int,
    val categoryCorrect: Map<String, Int>,
    val perfects: Int,
    val coinsEarned: Int
)

enum class TrophyKind { WINS, CORRECT, STREAK, LEVEL, CATEGORY, PERFECT, COINS }

/** One milestone. [category] is set only for CATEGORY trophies. [rewardCoins] is virtual and paid once. */
data class Trophy(
    val id: String,
    val kind: TrophyKind,
    val target: Int,
    val category: String?,
    val rewardCoins: Int
)

/** Result of checking trophies after a quiz: which are newly unlocked and not yet paid. */
data class TrophyClaim(
    val newlyUnlocked: List<Trophy>,
    val coinsAwarded: Int
)

object Trophies {
    /** A quiz counts as a win when at least this percent of its questions are correct. */
    const val WIN_PERCENT = 60

    /** Correct answers in one category needed for its mastery trophy. */
    const val CATEGORY_MASTER_TARGET = 20

    val all: List<Trophy> = buildList {
        add(Trophy("first_win", TrophyKind.WINS, 1, null, 20))
        add(Trophy("correct_10", TrophyKind.CORRECT, 10, null, 10))
        add(Trophy("correct_50", TrophyKind.CORRECT, 50, null, 30))
        add(Trophy("correct_100", TrophyKind.CORRECT, 100, null, 60))
        add(Trophy("streak_3", TrophyKind.STREAK, 3, null, 15))
        add(Trophy("streak_7", TrophyKind.STREAK, 7, null, 40))
        add(Trophy("streak_30", TrophyKind.STREAK, 30, null, 150))
        add(Trophy("level_5", TrophyKind.LEVEL, 5, null, 50))
        add(Trophy("level_10", TrophyKind.LEVEL, 10, null, 150))
        for (cat in Categories.all) {
            add(Trophy("master_$cat", TrophyKind.CATEGORY, CATEGORY_MASTER_TARGET, cat, 25))
        }
        add(Trophy("perfect_1", TrophyKind.PERFECT, 1, null, 25))
        add(Trophy("coins_100", TrophyKind.COINS, 100, null, 20))
        add(Trophy("coins_500", TrophyKind.COINS, 500, null, 80))
    }

    /** True when a finished quiz counts as a win. */
    fun isWin(correct: Int, total: Int): Boolean =
        total > 0 && correct * 100 >= total * WIN_PERCENT

    /** The real value this trophy is measured from. */
    fun current(trophy: Trophy, s: TrophyStats): Int = when (trophy.kind) {
        TrophyKind.WINS -> s.wins
        TrophyKind.CORRECT -> s.correctTotal
        TrophyKind.STREAK -> s.bestStreak
        TrophyKind.LEVEL -> s.level
        TrophyKind.CATEGORY -> s.categoryCorrect[trophy.category] ?: 0
        TrophyKind.PERFECT -> s.perfects
        TrophyKind.COINS -> s.coinsEarned
    }

    /** Progress from 0.0 to 1.0, for the progress bar. */
    fun fraction(trophy: Trophy, s: TrophyStats): Float =
        (current(trophy, s).coerceAtMost(trophy.target).toFloat() / trophy.target).coerceIn(0f, 1f)

    fun isUnlocked(trophy: Trophy, s: TrophyStats): Boolean = current(trophy, s) >= trophy.target

    /**
     * Finds trophies that are unlocked but not yet paid. [claimed] holds the ids already paid, so each
     * reward is given only once. Returns the new trophies and the total virtual coins to add.
     */
    fun newlyUnlocked(s: TrophyStats, claimed: Set<String>): TrophyClaim {
        val fresh = all.filter { it.id !in claimed && isUnlocked(it, s) }
        return TrophyClaim(fresh, fresh.sumOf { it.rewardCoins })
    }

    fun unlockedCount(s: TrophyStats): Int = all.count { isUnlocked(it, s) }
}
