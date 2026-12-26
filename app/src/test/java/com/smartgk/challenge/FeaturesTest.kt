package com.smartgk.challenge

import com.smartgk.challenge.logic.BattleSet
import com.smartgk.challenge.logic.BrainBattle
import com.smartgk.challenge.logic.Difficulty
import com.smartgk.challenge.logic.DailySurprise
import com.smartgk.challenge.logic.Mission
import com.smartgk.challenge.logic.MissionCounts
import com.smartgk.challenge.logic.MissionKind
import com.smartgk.challenge.logic.MissionPayout
import com.smartgk.challenge.logic.Missions
import com.smartgk.challenge.logic.resultCounts
import com.smartgk.challenge.logic.Question
import com.smartgk.challenge.logic.QuizCalendar
import com.smartgk.challenge.logic.SpinWheel
import com.smartgk.challenge.logic.Themes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import kotlin.random.Random

class FeaturesTest {

    private fun q(i: Int, correct: Int = 0, difficulty: Difficulty = Difficulty.EASY) = Question(
        id = "t-$i",
        category = "science",
        difficulty = difficulty,
        text = "Question $i?",
        options = listOf("A", "B", "C", "D"),
        correctIndex = correct,
        hint = ""
    )

    // ---- Brain Battle ----

    @Test
    fun battleTurnsAlternateBetweenPlayers() {
        val b = BrainBattle(listOf(q(1), q(2), q(3)))
        assertEquals(0, b.turn)
        b.answer(0)
        b.next()
        assertEquals(1, b.turn)
        b.answer(0)
        b.next()
        assertEquals(0, b.turn)
    }

    @Test
    fun battleScoresOnlyTheCurrentPlayer() {
        val b = BrainBattle(listOf(q(1, correct = 2), q(2, correct = 1), q(3, correct = 0)))
        assertTrue(b.answer(2))
        b.next()
        assertFalse(b.answer(0))
        b.next()
        assertTrue(b.answer(0))
        assertEquals(2, b.scores[0])
        assertEquals(0, b.scores[1])
    }

    @Test
    fun battleLocksAfterAnswerUntilNext() {
        val b = BrainBattle(listOf(q(1, correct = 0), q(2)))
        assertTrue(b.answer(0))
        assertFalse(b.answer(1))
        assertEquals(1, b.scores[0] + b.scores[1])
        assertEquals(true, b.lastCorrect)
        b.next()
        assertEquals(1, b.index)
        assertNull(b.lastCorrect)
    }

    @Test
    fun battleNextIsIgnoredBeforeAnswer() {
        val b = BrainBattle(listOf(q(1), q(2)))
        b.next()
        assertEquals(0, b.index)
    }

    @Test
    fun battleWinnerAndTie() {
        val b = BrainBattle(listOf(q(1, correct = 0), q(2, correct = 0)))
        assertNull(b.winner())
        b.answer(0)
        b.next()
        assertNull(b.winner())
        b.answer(3)
        b.next()
        assertTrue(b.isOver)
        assertEquals(0, b.winner())
        assertNull(b.current)
    }

    @Test
    fun battleTieGivesNoWinner() {
        val b = BrainBattle(listOf(q(1, correct = 0), q(2, correct = 0)))
        b.answer(0); b.next()
        b.answer(0); b.next()
        assertTrue(b.isOver)
        assertEquals(1, b.scores[0])
        assertEquals(1, b.scores[1])
        assertNull(b.winner())
    }

    // ---- Spin wheel ----

    @Test
    fun spinAllowedOncePerDay() {
        val today = LocalDate.of(2026, 5, 10)
        assertTrue(SpinWheel.canSpin(null, today))
        assertFalse(SpinWheel.canSpin(today, today))
        assertTrue(SpinWheel.canSpin(today.minusDays(1), today))
    }

    @Test
    fun spinPicksOnlySegments() {
        val rng = Random(42)
        repeat(200) {
            assertTrue(SpinWheel.segments.contains(SpinWheel.pick(rng)))
        }
    }

    @Test
    fun spinSegmentsAreVirtualAndNonNegative() {
        assertTrue(SpinWheel.segments.all { it >= 0 })
        assertEquals(8, SpinWheel.segments.size)
    }

    // ---- Quiz calendar ----

    @Test
    fun calendarStartsOnMondayGrid() {
        // 1 March 2026 is a Sunday, so six empty cells come before day 1 in a Monday-first grid.
        val cells = QuizCalendar.monthCells(YearMonth.of(2026, 3))
        assertEquals(37, cells.size)
        assertEquals(6, cells.takeWhile { it == null }.size)
        assertEquals(LocalDate.of(2026, 3, 1), cells[6])
        assertEquals(LocalDate.of(2026, 3, 31), cells.last())
    }

    @Test
    fun calendarNoLeadingCellsWhenMonthStartsOnMonday() {
        // 1 June 2026 is a Monday.
        val cells = QuizCalendar.monthCells(YearMonth.of(2026, 6))
        assertEquals(LocalDate.of(2026, 6, 1), cells[0])
        assertEquals(30, cells.count { it != null })
    }

    @Test
    fun calendarCountsPlayedDaysInMonth() {
        val played = setOf("2026-03-01", "2026-03-15", "2026-04-02", "not-a-date")
        assertEquals(2, QuizCalendar.playedInMonth(played, YearMonth.of(2026, 3)))
        assertEquals(1, QuizCalendar.playedInMonth(played, YearMonth.of(2026, 4)))
    }

    @Test
    fun calendarParseDateRejectsGarbage() {
        assertNotNull(QuizCalendar.parseDate("2026-03-01"))
        assertNull(QuizCalendar.parseDate("01/03/2026"))
        assertNull(QuizCalendar.parseDate(""))
    }

    // ---- Themes ----

    @Test
    fun blueThemeIsFreeAndOthersNeedCoins() {
        val blue = Themes.find("blue")
        assertTrue(Themes.isOwned(blue, emptySet()))
        val gold = Themes.find("gold")
        assertFalse(Themes.isOwned(gold, emptySet()))
        assertFalse(Themes.canBuy(gold, emptySet(), 149))
        assertTrue(Themes.canBuy(gold, emptySet(), 150))
        assertFalse(Themes.canBuy(gold, setOf("gold"), 500))
    }

    @Test
    fun unknownThemeFallsBackToBlue() {
        assertEquals("blue", Themes.find("does-not-exist").id)
        assertEquals("blue", Themes.find(null).id)
    }

    // ---- Daily surprise and battle set ----

    @Test
    fun dailySurpriseIsStableForTheDayAndSkipsExpert() {
        val pool = (1..30).map { q(it, difficulty = if (it % 3 == 0) Difficulty.EXPERT else Difficulty.MEDIUM) }
        val day = LocalDate.of(2026, 7, 4)
        val a = DailySurprise.pick(pool, day)
        val b = DailySurprise.pick(pool, day)
        assertNotNull(a)
        assertEquals(a, b)
        assertTrue(a!!.difficulty != Difficulty.EXPERT)
    }

    @Test
    fun dailySurpriseNullForEmptyPool() {
        assertNull(DailySurprise.pick(emptyList(), LocalDate.of(2026, 7, 4)))
    }

    @Test
    fun battleSetHasRequestedSizeAndIsSameForSameSeed() {
        val pool = (1..40).map { q(it, difficulty = Difficulty.MEDIUM) }
        val first = BattleSet.pick(pool, 5, 99L)
        val second = BattleSet.pick(pool, 5, 99L)
        assertEquals(5, first.size)
        assertEquals(first.map { it.id }, second.map { it.id })
    }

    // ---- Missions ----

    @Test
    fun missionProgressIsCappedAtTarget() {
        val play = Missions.daily.first { it.kind == MissionKind.PLAY }
        val counts = MissionCounts(quizzes = 9, correct = 0, perfects = 0)
        assertEquals(play.target, Missions.progress(play, counts))
        assertTrue(Missions.isDone(play, counts))
    }

    @Test
    fun missionPaidKeyChangesEachDay() {
        val m = Mission("daily_play", MissionKind.PLAY, 1, 10)
        val a = Missions.paidKey(m, LocalDate.of(2026, 8, 1))
        val b = Missions.paidKey(m, LocalDate.of(2026, 8, 2))
        assertFalse(a == b)
    }

    @Test
    fun resultCountsMarksPerfectOnlyWhenAllRight() {
        assertEquals(MissionCounts(1, 10, 1), resultCounts(10, 10))
        assertEquals(MissionCounts(1, 7, 0), resultCounts(7, 10))
        assertEquals(MissionCounts(1, 0, 0), resultCounts(0, 0))
    }

    @Test
    fun missionPayoutPaysEachDoneMissionOnce() {
        val today = LocalDate.of(2026, 8, 1)
        val day = MissionCounts(quizzes = 1, correct = 10, perfects = 1)
        val week = MissionCounts(quizzes = 1, correct = 10, perfects = 1)
        val first = MissionPayout.claim(today, day, week, emptySet())
        // Daily: play 10 + correct 15 + perfect 20. Weekly: none done yet.
        assertEquals(45, first.coins)
        assertEquals(3, first.keys.size)
        // Paying again with the same keys gives nothing.
        val second = MissionPayout.claim(today, day, week, first.keys)
        assertEquals(0, second.coins)
    }

    @Test
    fun missionPayoutWeeklyRewardsAndNewDayCountsAgain() {
        val monday = LocalDate.of(2026, 8, 3)
        val week = MissionCounts(quizzes = 5, correct = 50, perfects = 0)
        val claim = MissionPayout.claim(monday, MissionCounts(), week, emptySet())
        // Weekly: play 50 + correct 80.
        assertEquals(130, claim.coins)
        // Yesterday's paid keys do not block today's daily missions.
        val yesterday = LocalDate.of(2026, 8, 2)
        val paidYesterday = MissionPayout.claim(yesterday, MissionCounts(1, 10, 1), MissionCounts(), emptySet()).keys
        val todayClaim = MissionPayout.claim(monday, MissionCounts(1, 10, 1), MissionCounts(), paidYesterday)
        assertEquals(45, todayClaim.coins)
    }

    @Test
    fun missionPayoutNothingWhenNothingDone() {
        val claim = MissionPayout.claim(LocalDate.of(2026, 8, 1), MissionCounts(), MissionCounts(), emptySet())
        assertEquals(0, claim.coins)
        assertTrue(claim.keys.isEmpty())
    }
}
