package com.smartgk.challenge

import com.smartgk.challenge.logic.AnswerGuard
import com.smartgk.challenge.logic.AnswerResult
import com.smartgk.challenge.logic.Difficulty
import com.smartgk.challenge.logic.Mode
import com.smartgk.challenge.logic.Question
import com.smartgk.challenge.logic.QuizEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class QuizEngineTest {

    private fun questions(n: Int) = (1..n).map { i ->
        Question(
            id = "q$i",
            category = "science",
            difficulty = Difficulty.EASY,
            text = "Question $i",
            options = listOf("A$i", "B$i", "C$i", "D$i"),
            correctIndex = i % 4,
            hint = "Hint $i"
        )
    }

    @Test
    fun correctAnswerScoresAndLocks() {
        val engine = QuizEngine(questions(3), maxWrong = null)
        val result = engine.submit(1) as AnswerResult.Recorded
        assertTrue(result.correct)
        assertFalse(result.timedOut)
        assertEquals(1, engine.correct)
        assertEquals(10, engine.score)
        assertTrue(engine.isLocked)
    }

    @Test
    fun secondSubmitForSameQuestionIsIgnored() {
        val engine = QuizEngine(questions(3), maxWrong = null)
        engine.submit(0)
        assertEquals(AnswerResult.Ignored, engine.submit(1))
        assertEquals(1, engine.correct + engine.wrong)
    }

    @Test
    fun timeoutCountsAsWrongAndIsMarked() {
        val engine = QuizEngine(questions(3), maxWrong = null)
        val result = engine.submit(null) as AnswerResult.Recorded
        assertFalse(result.correct)
        assertTrue(result.timedOut)
        assertEquals(1, engine.wrong)
    }

    @Test
    fun nextOnlyWorksAfterAnswer() {
        val engine = QuizEngine(questions(3), maxWrong = null)
        assertFalse(engine.next())
        engine.submit(2)
        assertTrue(engine.next())
        assertEquals(1, engine.index)
        assertFalse(engine.isLocked)
    }

    @Test
    fun skipCountsAsSkippedNotWrong() {
        val engine = QuizEngine(questions(3), maxWrong = null)
        assertTrue(engine.skip())
        assertEquals(1, engine.skipped)
        assertEquals(0, engine.wrong)
        assertEquals(1, engine.index)
    }

    @Test
    fun cannotSkipAfterAnswerLocked() {
        val engine = QuizEngine(questions(3), maxWrong = null)
        engine.submit(0)
        assertFalse(engine.skip())
        assertEquals(0, engine.skipped)
    }

    @Test
    fun fiftyFiftyHidesTwoWrongOptionsOncePerQuiz() {
        val engine = QuizEngine(questions(3), maxWrong = null)
        val hidden = engine.useFiftyFifty(Random(7))
        assertEquals(2, hidden.size)
        assertFalse(hidden.contains(engine.current!!.correctIndex))
        assertEquals(hidden, engine.hiddenOptions)
        engine.submit(engine.current!!.correctIndex)
        engine.next()
        assertTrue(engine.hiddenOptions.isEmpty())
        assertFalse(engine.fiftyFiftyAvailable)
        assertTrue(engine.useFiftyFifty(Random(7)).isEmpty())
    }

    @Test
    fun fiftyFiftyNotAllowedAfterAnswer() {
        val engine = QuizEngine(questions(3), maxWrong = null)
        engine.submit(0)
        assertTrue(engine.useFiftyFifty().isEmpty())
    }

    @Test
    fun hintOpensOncePerQuestionAndNotAfterAnswer() {
        val engine = QuizEngine(questions(3), maxWrong = null)
        assertTrue(engine.openHint())
        assertTrue(engine.hintOpen)
        assertFalse(engine.openHint())
        engine.submit(0)
        engine.next()
        assertFalse(engine.hintOpen)
        assertTrue(engine.openHint())
        val engine2 = QuizEngine(questions(3), maxWrong = null)
        engine2.submit(0)
        assertFalse(engine2.openHint())
    }

    @Test
    fun extraTimeOncePerQuiz() {
        val engine = QuizEngine(questions(3), maxWrong = null)
        assertTrue(engine.useExtraTime())
        assertFalse(engine.useExtraTime())
        engine.submit(0)
        engine.next()
        assertFalse(engine.extraTimeAvailable)
    }

    @Test
    fun endsAfterLastQuestion() {
        val engine = QuizEngine(questions(2), maxWrong = null)
        engine.submit(0); engine.next()
        assertFalse(engine.isOver)
        engine.submit(0); engine.next()
        assertTrue(engine.isOver)
    }

    @Test
    fun endsWhenWrongLimitReached() {
        val engine = QuizEngine(questions(10), maxWrong = 3)
        repeat(3) {
            engine.submit(null)
            engine.next()
        }
        assertEquals(3, engine.wrong)
        assertTrue(engine.isOver)
    }

    @Test
    fun summaryMatchesCounts() {
        val engine = QuizEngine(questions(4), maxWrong = null)
        engine.submit(1); engine.next()       // correct (index 0 correct is 1 %4 =1)
        engine.submit(0); engine.next()       // wrong
        engine.skip()                         // skipped
        val s = engine.summary(Mode.QUICK, null)
        assertEquals(1, s.correct)
        assertEquals(1, s.wrong)
        assertEquals(1, s.skipped)
        assertEquals(4, s.total)
        assertEquals(10, s.score)
    }

    @Test
    fun guardLocksUntilReset() {
        val guard = AnswerGuard()
        assertTrue(guard.tryLock())
        assertFalse(guard.tryLock())
        guard.reset()
        assertTrue(guard.tryLock())
    }
}
