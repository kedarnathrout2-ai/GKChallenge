package com.smartgk.challenge.logic

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.IsoFields
import kotlin.random.Random

/**
 * Brain Battle: two people share one phone and take turns. Question 1 goes to player 1, question 2 to
 * player 2, and so on. Both see the same questions. Nothing here is saved and no trophies come from it.
 */
class BrainBattle(val questions: List<Question>) {
    var index: Int = 0
        private set
    var locked: Boolean = false
        private set
    var lastCorrect: Boolean? = null
        private set
    val scores: IntArray = IntArray(2)

    val isOver: Boolean get() = index >= questions.size
    val current: Question? get() = questions.getOrNull(index)

    /** The player (0 or 1) whose turn it is on the current question. */
    val turn: Int get() = index % 2

    /** Records the answer for the current player. Returns true when it was right. */
    fun answer(choice: Int): Boolean {
        val q = current ?: return false
        if (locked) return false
        val right = choice == q.correctIndex
        if (right) scores[turn] = scores[turn] + 1
        lastCorrect = right
        locked = true
        return right
    }

    fun next() {
        if (!locked) return
        locked = false
        lastCorrect = null
        index += 1
    }

    /** 0 or 1 for the winner, null for a tie or while the game is not over. */
    fun winner(): Int? {
        if (!isOver) return null
        return when {
            scores[0] > scores[1] -> 0
            scores[1] > scores[0] -> 1
            else -> null
        }
    }
}

enum class MissionKind { PLAY, CORRECT, PERFECT, PLAY_WEEK, CORRECT_WEEK }

/** A daily or weekly mission. Progress comes from real counters saved on this phone. */
data class Mission(val id: String, val kind: MissionKind, val target: Int, val rewardCoins: Int) {
    val weekly: Boolean get() = kind == MissionKind.PLAY_WEEK || kind == MissionKind.CORRECT_WEEK
}

object Missions {
    val daily: List<Mission> = listOf(
        Mission("daily_play", MissionKind.PLAY, 1, 10),
        Mission("daily_correct", MissionKind.CORRECT, 10, 15),
        Mission("daily_perfect", MissionKind.PERFECT, 1, 20)
    )

    val weekly: List<Mission> = listOf(
        Mission("weekly_play", MissionKind.PLAY_WEEK, 5, 50),
        Mission("weekly_correct", MissionKind.CORRECT_WEEK, 50, 80)
    )

    fun dayKey(date: LocalDate): String = date.toString()

    fun weekKey(date: LocalDate): String =
        "${date.get(IsoFields.WEEK_BASED_YEAR)}-W${date.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)}"

    /** Progress toward a mission, never more than its target. */
    fun progress(m: Mission, c: MissionCounts): Int {
        val raw = when (m.kind) {
            MissionKind.PLAY, MissionKind.PLAY_WEEK -> c.quizzes
            MissionKind.CORRECT, MissionKind.CORRECT_WEEK -> c.correct
            MissionKind.PERFECT -> c.perfects
        }
        return raw.coerceIn(0, m.target)
    }

    fun isDone(m: Mission, c: MissionCounts): Boolean = progress(m, c) >= m.target

    /** Key used to remember a paid reward: the mission id and the day or week it belongs to. */
    fun paidKey(m: Mission, date: LocalDate): String =
        m.id + ":" + if (m.weekly) weekKey(date) else dayKey(date)
}

/** Mission counters: quizzes finished, correct answers and perfect quizzes in the period. */
data class MissionCounts(val quizzes: Int = 0, val correct: Int = 0, val perfects: Int = 0)

/** Counters added by one finished quiz. */
fun resultCounts(correct: Int, total: Int): MissionCounts = MissionCounts(
    quizzes = 1,
    correct = correct,
    perfects = if (total > 0 && correct == total) 1 else 0
)

/** Which missions are done but not paid yet, and the coins to pay for them. */
object MissionPayout {
    data class Claim(val keys: Set<String>, val coins: Int)

    fun claim(today: LocalDate, day: MissionCounts, week: MissionCounts, paid: Set<String>): Claim {
        val keys = LinkedHashSet<String>()
        var coins = 0
        val checks = Missions.daily.map { it to day } + Missions.weekly.map { it to week }
        for ((m, counts) in checks) {
            if (!Missions.isDone(m, counts)) continue
            val key = Missions.paidKey(m, today)
            if (key in paid) continue
            keys.add(key)
            coins += m.rewardCoins
        }
        return Claim(keys, coins)
    }
}

/** Spin the wheel once a day for virtual coins. */
object SpinWheel {
    val segments: List<Int> = listOf(0, 5, 10, 15, 20, 25, 50, 100)

    fun canSpin(last: LocalDate?, today: LocalDate): Boolean = last != today

    /** Picks one segment. Every segment has the same chance. */
    fun pick(random: Random): Int = segments[random.nextInt(segments.size)]
}

/** Quiz calendar: which days had at least one finished quiz. */
object QuizCalendar {
    /** Cells for a month grid, Monday first. Null cells are empty spaces before day 1. */
    fun monthCells(month: YearMonth): List<LocalDate?> {
        val first = month.atDay(1)
        val leading = (first.dayOfWeek.value - DayOfWeek.MONDAY.value + 7) % 7
        val cells = ArrayList<LocalDate?>()
        repeat(leading) { cells.add(null) }
        for (d in 1..month.lengthOfMonth()) cells.add(month.atDay(d))
        return cells
    }

    fun playedInMonth(played: Set<String>, month: YearMonth): Int =
        played.count { s -> parseDate(s)?.let { YearMonth.from(it) == month } == true }

    fun parseDate(s: String): LocalDate? = try {
        LocalDate.parse(s)
    } catch (e: Exception) {
        null
    }
}

/** Accent colour themes that can be bought with virtual coins. Blue is free. */
data class AccentTheme(val id: String, val price: Int)

object Themes {
    val all: List<AccentTheme> = listOf(
        AccentTheme("blue", 0),
        AccentTheme("gold", 150),
        AccentTheme("emerald", 150),
        AccentTheme("rose", 200)
    )

    fun find(id: String?): AccentTheme = all.firstOrNull { it.id == id } ?: all.first()

    fun isOwned(theme: AccentTheme, owned: Set<String>): Boolean = theme.price == 0 || theme.id in owned

    /** A theme can be bought when it is not owned yet and the balance covers the price. */
    fun canBuy(theme: AccentTheme, owned: Set<String>, coins: Int): Boolean =
        !isOwned(theme, owned) && coins >= theme.price
}

/** The mystery question on the dashboard. The same question for the whole day. */
object DailySurprise {
    fun pick(pool: List<Question>, today: LocalDate): Question? =
        pool.filter { it.difficulty != Difficulty.EXPERT }
            .sortedBy { it.id }
            .shuffled(Random(Scoring.dailySeed(today)))
            .firstOrNull()
}

/** Brain Battle questions: the same for both players, medium level. */
object BattleSet {
    fun pick(pool: List<Question>, count: Int, seed: Long): List<Question> =
        Scoring.selectForPlay(pool, PlayLevel.MEDIUM, count, seed)
}
