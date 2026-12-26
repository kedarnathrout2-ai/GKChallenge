package com.smartgk.challenge.logic

/** Difficulty levels used in the question bank. Expert questions only appear in Exam Prep. */
enum class Difficulty(val key: String, val rank: Int) {
    EASY("easy", 0),
    MEDIUM("medium", 1),
    HARD("hard", 2),
    EXPERT("expert", 3);

    companion object {
        fun fromKey(key: String): Difficulty? = entries.firstOrNull { it.key == key }
    }
}

/**
 * One multiple choice question. [text] and [options] are in English unless a translation exists
 * for the chosen language; [translated] says whether this copy comes from a translation.
 */
data class Question(
    val id: String,
    val category: String,
    val difficulty: Difficulty,
    val text: String,
    val options: List<String>,
    val correctIndex: Int,
    val hint: String,
    val translated: Boolean = false
)

/** The 16 GK categories, in the order shown to the member. Names live in string resources. */
object Categories {
    val all: List<String> = listOf(
        "indian_gk", "odisha_gk", "world_gk", "science",
        "history", "geography", "indian_constitution", "sports",
        "technology", "space_universe", "animals_nature", "computer_gk",
        "mathematics", "current_affairs", "famous_personalities", "gk_kids"
    )
}

/** Quiz modes. [count] is the number of questions, [seconds] the time per question (null = no timer). */
enum class Mode(
    val count: Int,
    val seconds: Int?,
    val maxWrong: Int?,
    val needsCategory: Boolean,
    val allowExpert: Boolean = false,
    val seeded: Boolean = false
) {
    QUICK(10, 20, null, false),
    DAILY(10, 20, null, false, seeded = true),
    SPEED(10, 8, null, false),
    ENDLESS(50, 20, 3, false),
    SURVIVAL(30, 15, 3, false),
    PRACTICE(10, null, null, true),
    TOPIC(10, 20, null, true),
    MIXED(10, 20, null, false),
    EXAM(20, 30, null, false, allowExpert = true),
    WEEKLY(15, 25, null, false, seeded = true),
    OFFLINE(10, 20, null, false);

    companion object {
        fun fromName(name: String?): Mode? = entries.firstOrNull { it.name == name }
    }
}

/** What the player did in one quiz. Used for results, rewards and the leaderboard. */
data class QuizSummary(
    val mode: Mode,
    val category: String?,
    val correct: Int,
    val wrong: Int,
    val skipped: Int,
    val total: Int,
    /** Correct answers in this quiz, per category id (used for category trophies). */
    val categoryCorrect: Map<String, Int> = emptyMap()
) {
    val answered: Int get() = correct + wrong
    val score: Int get() = com.smartgk.challenge.logic.Scoring.pointsFor(correct)
}

/** Rewards given for one finished quiz. */
data class Rewards(
    val xp: Int,
    val coins: Int,
    val newBest: Boolean,
    val bestScore: Int,
    val levelBefore: Int,
    val levelAfter: Int,
    val dailyRewarded: Boolean,
    /** Trophies unlocked by this quiz (paid now). */
    val newTrophies: List<Trophy> = emptyList(),
    /** Virtual coins paid for those trophies. */
    val trophyCoins: Int = 0
)
