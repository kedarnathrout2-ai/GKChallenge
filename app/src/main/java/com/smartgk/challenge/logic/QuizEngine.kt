package com.smartgk.challenge.logic

import kotlin.random.Random

/** Result of one answer attempt. */
sealed class AnswerResult {
    /** The answer was recorded. [choice] is null when the time ran out. */
    data class Recorded(val correct: Boolean, val timedOut: Boolean, val correctIndex: Int) : AnswerResult()

    /** Ignored: the question was already answered (duplicate tap or double submit). */
    data object Ignored : AnswerResult()
}

/** Blocks a second answer for the same question. Reset when the next question is shown. */
class AnswerGuard {
    private var locked = false

    /** Returns true only the first time until [reset] is called. */
    fun tryLock(): Boolean {
        if (locked) return false
        locked = true
        return true
    }

    val isLocked: Boolean get() = locked

    fun reset() {
        locked = false
    }
}

/**
 * The quiz state machine. It holds no Android code, so it can be unit tested.
 * Each lifeline can be used once per quiz (50-50 and Extra Time); Hint can be opened once per question.
 */
class QuizEngine(
    val questions: List<Question>,
    private val maxWrong: Int?
) {
    var index: Int = 0
        private set
    var correct: Int = 0
        private set
    var wrong: Int = 0
        private set
    var skipped: Int = 0
        private set
    var lastResult: AnswerResult? = null
        private set

    private val guard = AnswerGuard()
    private val correctPerCategory = HashMap<String, Int>()
    private var hiddenForCurrent: Set<Int> = emptySet()
    private var hintOpenForCurrent = false
    private var fiftyUsed = false
    private var extraTimeUsed = false

    val total: Int get() = questions.size
    val current: Question? get() = questions.getOrNull(index)
    val isLocked: Boolean get() = guard.isLocked
    val score: Int get() = Scoring.pointsFor(correct)
    val hiddenOptions: Set<Int> get() = hiddenForCurrent
    val hintOpen: Boolean get() = hintOpenForCurrent
    val fiftyFiftyAvailable: Boolean get() = !fiftyUsed && !guard.isLocked && current != null
    val extraTimeAvailable: Boolean get() = !extraTimeUsed && !guard.isLocked && current != null

    /** True when there are no questions left, or the wrong-answer limit has been reached. */
    val isOver: Boolean
        get() = index >= questions.size || (maxWrong != null && wrong >= maxWrong)

    /** Records an answer. [choice] null means the time ran out. Only the first call per question counts. */
    fun submit(choice: Int?): AnswerResult {
        val q = current ?: return AnswerResult.Ignored
        if (!guard.tryLock()) return AnswerResult.Ignored
        val ok = choice != null && choice == q.correctIndex
        if (ok) {
            correct++
            correctPerCategory[q.category] = (correctPerCategory[q.category] ?: 0) + 1
        } else {
            wrong++
        }
        val result = AnswerResult.Recorded(correct = ok, timedOut = choice == null, correctIndex = q.correctIndex)
        lastResult = result
        return result
    }

    /** Moves past a question that was not answered. This counts as skipped, not wrong. */
    fun skip(): Boolean {
        if (current == null || !guard.tryLock()) return false
        skipped++
        advance()
        return true
    }

    /** Moves to the next question after an answer was recorded. */
    fun next(): Boolean {
        if (!guard.isLocked) return false
        advance()
        return true
    }

    /** Hides two wrong options. Once per quiz. Returns the hidden indices (empty if not allowed). */
    fun useFiftyFifty(rng: Random = Random.Default): Set<Int> {
        val q = current ?: return emptySet()
        if (!fiftyFiftyAvailable) return emptySet()
        val wrongIndices = q.options.indices.filter { it != q.correctIndex }
        hiddenForCurrent = wrongIndices.shuffled(rng).take(2).toSet()
        fiftyUsed = true
        return hiddenForCurrent
    }

    /** Opens the question's real hint. Once per question, no cost. */
    fun openHint(): Boolean {
        if (current == null || hintOpenForCurrent || guard.isLocked) return false
        hintOpenForCurrent = true
        return true
    }

    /** Gives extra seconds once per quiz. The caller adds [Scoring.EXTRA_TIME_SECONDS] to the timer. */
    fun useExtraTime(): Boolean {
        if (!extraTimeAvailable) return false
        extraTimeUsed = true
        return true
    }

    private fun advance() {
        index++
        guard.reset()
        hiddenForCurrent = emptySet()
        hintOpenForCurrent = false
        lastResult = null
    }

    /** Correct answers so far, per category id. */
    val correctByCategory: Map<String, Int> get() = correctPerCategory.toMap()

    fun summary(mode: Mode, category: String?): QuizSummary = QuizSummary(
        mode = mode,
        category = category,
        correct = correct,
        wrong = wrong,
        skipped = skipped,
        total = total,
        categoryCorrect = correctByCategory
    )
}
