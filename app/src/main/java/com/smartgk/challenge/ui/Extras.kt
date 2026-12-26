package com.smartgk.challenge.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smartgk.challenge.R
import com.smartgk.challenge.data.Prefs
import com.smartgk.challenge.logic.BattleSet
import com.smartgk.challenge.logic.BrainBattle
import com.smartgk.challenge.logic.DailySurprise
import com.smartgk.challenge.logic.Question
import com.smartgk.challenge.logic.QuizCalendar
import com.smartgk.challenge.logic.SpinWheel
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.random.Random

private const val BATTLE_QUESTIONS = 5
private const val SURPRISE_COINS = 10
private val RightGreen = Color(0xFF2E7D32)

/** Brain Battle: two players share this phone and take turns on the same questions. Nothing is saved. */
@Composable
internal fun BattleScreen(bank: List<Question>, onBack: () -> Unit) {
    var battle by remember { mutableStateOf(BrainBattle(BattleSet.pick(bank, BATTLE_QUESTIONS, System.nanoTime()))) }
    var started by remember { mutableStateOf(false) }
    var readyFor by remember { mutableIntStateOf(-1) }
    var tick by remember { mutableIntStateOf(0) }
    // Reading the counter makes this screen redraw after every tap, because BrainBattle is not observable.
    @Suppress("UNUSED_VARIABLE")
    val redraw = tick
    Page {
        BackRow(stringResource(R.string.battle_title), onBack)
        val b = battle
        if (!started) {
            Text(stringResource(R.string.battle_intro))
            Button(onClick = { started = true }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.battle_start))
            }
        } else if (b.isOver) {
            BattleResult(
                b = b,
                onAgain = {
                    battle = BrainBattle(BattleSet.pick(bank, BATTLE_QUESTIONS, System.nanoTime()))
                    readyFor = -1
                },
                onHome = onBack
            )
        } else if (readyFor != b.index) {
            Text(stringResource(R.string.battle_pass, b.turn + 1), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.battle_score, b.scores[0], b.scores[1]))
            Button(onClick = { readyFor = b.index }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.battle_ready))
            }
        } else {
            val q = b.current
            if (q != null) {
                Text(stringResource(R.string.battle_turn, b.turn + 1), fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.battle_score, b.scores[0], b.scores[1]))
                Text(q.text, style = MaterialTheme.typography.titleMedium)
                q.options.forEachIndexed { i, option ->
                    val isRight = b.locked && i == q.correctIndex
                    Button(
                        onClick = {
                            b.answer(i)
                            tick += 1
                        },
                        enabled = !b.locked,
                        modifier = Modifier.fillMaxWidth(),
                        colors = if (isRight) {
                            ButtonDefaults.buttonColors(disabledContainerColor = RightGreen, disabledContentColor = Color.White)
                        } else {
                            ButtonDefaults.buttonColors()
                        }
                    ) {
                        Text(option)
                    }
                }
                if (b.locked) {
                    val right = b.lastCorrect == true
                    Text(
                        if (right) {
                            stringResource(R.string.battle_right, b.turn + 1)
                        } else {
                            stringResource(R.string.battle_wrong, q.options[q.correctIndex])
                        },
                        fontWeight = FontWeight.Bold
                    )
                    Button(
                        onClick = {
                            b.next()
                            tick += 1
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.battle_next))
                    }
                }
            }
        }
    }
}

@Composable
private fun BattleResult(b: BrainBattle, onAgain: () -> Unit, onHome: () -> Unit) {
    val winner = b.winner()
    Text(stringResource(R.string.battle_score, b.scores[0], b.scores[1]), style = MaterialTheme.typography.titleLarge)
    Text(
        if (winner == null) {
            stringResource(R.string.battle_result_tie)
        } else {
            stringResource(R.string.battle_result_win, winner + 1)
        },
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold
    )
    Text(stringResource(R.string.battle_note), style = MaterialTheme.typography.bodySmall)
    Button(onClick = onAgain, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.battle_again))
    }
    OutlinedButton(onClick = onHome, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.go_home))
    }
}

/** Spin the wheel once a day for virtual coins. The day is saved before the coins are paid. */
@Composable
internal fun SpinScreen(prefs: Prefs, onBack: () -> Unit) {
    val today = remember { LocalDate.now() }
    var lastSpin by remember { mutableStateOf(prefs.lastSpin) }
    val canSpin = SpinWheel.canSpin(lastSpin?.let { QuizCalendar.parseDate(it) }, today)
    var spinning by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<Int?>(null) }
    val angle = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    fun spin() {
        if (spinning || !canSpin) return
        val value = SpinWheel.pick(Random.Default)
        spinning = true
        result = null
        prefs.lastSpin = today.toString()
        lastSpin = today.toString()
        scope.launch {
            angle.animateTo(
                angle.value + 1440f + Random.Default.nextInt(360).toFloat(),
                tween(2400, easing = FastOutSlowInEasing)
            )
            prefs.addCoins(value)
            result = value
            spinning = false
        }
    }

    Page {
        BackRow(stringResource(R.string.spin_title), onBack)
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Text("▼", color = OpenGold, fontSize = 28.sp)
            Canvas(
                modifier = Modifier
                    .size(240.dp)
                    .graphicsLayer { rotationZ = angle.value }
            ) {
                val sweep = 360f / SpinWheel.segments.size
                SpinWheel.segments.indices.forEach { i ->
                    drawArc(
                        color = if (i % 2 == 0) OpenBlue else OpenGold,
                        startAngle = i * sweep - 90f,
                        sweepAngle = sweep,
                        useCenter = true,
                        size = Size(size.width, size.height)
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                SpinWheel.segments.joinToString("   "),
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center
            )
        }
        val r = result
        if (r != null) {
            Text(
                if (r == 0) stringResource(R.string.spin_zero) else stringResource(R.string.spin_won, r),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        } else if (!canSpin && !spinning) {
            Text(stringResource(R.string.spin_done))
        }
        Button(onClick = { spin() }, enabled = canSpin && !spinning, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.spin_button))
        }
        Text(stringResource(R.string.spin_note), style = MaterialTheme.typography.bodySmall)
    }
}

/** Daily Surprise: one mystery question per day, the same for everyone who opens the app that day. */
@Composable
internal fun SurpriseScreen(bank: List<Question>, prefs: Prefs, onBack: () -> Unit) {
    val today = remember { LocalDate.now() }
    val question = remember { DailySurprise.pick(bank, today) }
    val answeredEarlier = prefs.surpriseDate == today.toString()
    var revealed by remember { mutableStateOf(false) }
    var chosen by remember { mutableIntStateOf(-1) }
    Page {
        BackRow(stringResource(R.string.surprise_title), onBack)
        val q = question
        if (q == null) {
            Text(stringResource(R.string.surprise_none))
        } else if (answeredEarlier && chosen < 0) {
            Text(stringResource(R.string.surprise_done))
        } else if (!revealed) {
            Card(onClick = { revealed = true }, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(24.dp).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("?", fontSize = 64.sp, fontWeight = FontWeight.ExtraBold, color = OpenGold)
                    Text(stringResource(R.string.surprise_tap), textAlign = TextAlign.Center)
                }
            }
        } else {
            Text(q.text, style = MaterialTheme.typography.titleMedium)
            q.options.forEachIndexed { i, option ->
                val isRight = chosen >= 0 && i == q.correctIndex
                Button(
                    onClick = {
                        chosen = i
                        prefs.surpriseDate = today.toString()
                        if (i == q.correctIndex) prefs.addCoins(SURPRISE_COINS)
                    },
                    enabled = chosen < 0,
                    modifier = Modifier.fillMaxWidth(),
                    colors = if (isRight) {
                        ButtonDefaults.buttonColors(disabledContainerColor = RightGreen, disabledContentColor = Color.White)
                    } else {
                        ButtonDefaults.buttonColors()
                    }
                ) {
                    Text(option)
                }
            }
            if (chosen >= 0) {
                Text(
                    if (chosen == q.correctIndex) {
                        stringResource(R.string.surprise_right, SURPRISE_COINS)
                    } else {
                        stringResource(R.string.surprise_wrong, q.options[q.correctIndex])
                    },
                    fontWeight = FontWeight.Bold
                )
                Text(stringResource(R.string.spin_note), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
