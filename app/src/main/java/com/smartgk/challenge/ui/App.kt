package com.smartgk.challenge.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.smartgk.challenge.R
import com.smartgk.challenge.audio.Sound
import com.smartgk.challenge.audio.Speaker
import com.smartgk.challenge.data.Prefs
import com.smartgk.challenge.reminder.Reminders
import com.smartgk.challenge.data.QuestionBank
import com.smartgk.challenge.logic.AnswerResult
import com.smartgk.challenge.logic.Categories
import com.smartgk.challenge.logic.Mode
import com.smartgk.challenge.logic.PlayLevel
import com.smartgk.challenge.logic.Question
import com.smartgk.challenge.logic.QuizEngine
import com.smartgk.challenge.logic.QuizSummary
import com.smartgk.challenge.logic.Mission
import com.smartgk.challenge.logic.MissionPayout
import com.smartgk.challenge.logic.Missions
import com.smartgk.challenge.logic.QuizCalendar
import com.smartgk.challenge.logic.Rewards
import com.smartgk.challenge.logic.Scoring
import com.smartgk.challenge.logic.Themes
import com.smartgk.challenge.logic.Trophies
import com.smartgk.challenge.logic.Trophy
import com.smartgk.challenge.logic.TrophyClaim
import com.smartgk.challenge.logic.TrophyStats
import com.smartgk.challenge.logic.resultCounts
import kotlinx.coroutines.delay
import kotlin.math.sin
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape

private val GreenColor = Color(0xFF2E7D32)
private val RedColor = Color(0xFFC62828)

/** Language tag to the name shown in its own script. */
private val languages = listOf(
    "or" to "ଓଡ଼ିଆ",
    "hi" to "हिन्दी",
    "en" to "English",
    "bn" to "বাংলা",
    "te" to "తెలుగు",
    "ta" to "தமிழ்"
)

private val rankNames = listOf(
    R.string.rank_0, R.string.rank_1, R.string.rank_2, R.string.rank_3, R.string.rank_4
)

private sealed class Screen {
    data object Splash : Screen()
    data object Welcome : Screen()
    data object Language : Screen()
    data object Level : Screen()
    data object Challenge : Screen()
    data object Home : Screen()
    data object Battle : Screen()
    data object Spin : Screen()
    data object Surprise : Screen()
    data object Calendar : Screen()
    data object Leaderboard : Screen()
    data object Progress : Screen()
    data object Settings : Screen()
    data object Trophies : Screen()
    data class Topics(val mode: Mode) : Screen()
    data class Quiz(val mode: Mode, val category: String?, val questions: List<Question>) : Screen()
    data class Results(val summary: QuizSummary, val rewards: Rewards) : Screen()
}

/** A copy of the saved numbers, so screens redraw when they change. */
private data class Snap(
    val xp: Int,
    val coins: Int,
    val streak: Int,
    val bestStreak: Int,
    val quizzes: Int,
    val correct: Int,
    val perfects: Int,
    val bonusToday: Boolean
) {
    companion object {
        fun of(p: Prefs): Snap {
            val today = LocalDate.now()
            val last = p.lastPlayed?.let { LocalDate.parse(it) }
            val streak = if (last != null && !last.isBefore(today.minusDays(1))) p.streak else 0
            val bonusLast = p.lastBonus?.let { LocalDate.parse(it) }
            return Snap(
                xp = p.xp,
                coins = p.coins,
                streak = streak,
                bestStreak = p.bestStreak,
                quizzes = p.quizzes,
                correct = p.correctTotal,
                perfects = p.perfects,
                bonusToday = !Scoring.canClaimDailyBonus(bonusLast, today)
            )
        }
    }
}

private fun Context.activity(): Activity? {
    var c: Context? = this
    while (c is ContextWrapper) {
        if (c is Activity) return c
        c = c.baseContext
    }
    return null
}

/** Saves the rewards for one finished quiz and returns them for the results screen. */
private fun finishQuiz(prefs: Prefs, s: QuizSummary): Rewards {
    val today = LocalDate.now()
    val levelBefore = Scoring.levelFor(prefs.xp)
    val xp = Scoring.xpForQuiz(s.correct, s.total)
    val coins = Scoring.coinsForQuiz(s.correct, s.total)
    prefs.xp = prefs.xp + xp
    prefs.addCoins(coins)
    if (Trophies.isWin(s.correct, s.total)) prefs.wins = prefs.wins + 1
    for ((category, n) in s.categoryCorrect) prefs.addCategoryCorrect(category, n)

    val previousBest = prefs.bestFor(s.mode)
    val newBest = s.score > previousBest
    if (newBest) prefs.saveBest(s.mode, s.score)

    val last = prefs.lastPlayed?.let { LocalDate.parse(it) }
    prefs.streak = Scoring.nextStreak(last, today, prefs.streak)
    if (prefs.streak > prefs.bestStreak) prefs.bestStreak = prefs.streak
    prefs.lastPlayed = today.toString()

    prefs.quizzes = prefs.quizzes + 1
    prefs.correctTotal = prefs.correctTotal + s.correct
    if (s.total > 0 && s.correct == s.total) prefs.perfects = prefs.perfects + 1

    prefs.playedDates = prefs.playedDates + today.toString()
    val one = resultCounts(s.correct, s.total)
    prefs.addDayCounts(Missions.dayKey(today), one)
    prefs.addWeekCounts(Missions.weekKey(today), one)
    payMissions(prefs, today)

    val paid = payTrophies(prefs)
    return Rewards(
        xp = xp,
        coins = coins,
        newBest = newBest,
        bestScore = maxOf(previousBest, s.score),
        levelBefore = levelBefore,
        levelAfter = Scoring.levelFor(prefs.xp),
        dailyRewarded = false,
        newTrophies = paid.newlyUnlocked,
        trophyCoins = paid.coinsAwarded
    )
}

/** The real local numbers that trophies are measured from. */
internal fun trophyStats(p: Prefs): TrophyStats = TrophyStats(
    wins = p.wins,
    correctTotal = p.correctTotal,
    bestStreak = p.bestStreak,
    level = Scoring.levelFor(p.xp),
    categoryCorrect = p.categoryCorrect(),
    perfects = p.perfects,
    coinsEarned = p.coinsEarned
)

/**
 * Pays every trophy that is unlocked but not yet paid, once each. Paying coins can unlock coin
 * trophies, so this repeats until nothing new is unlocked. Returns everything paid in this call.
 */
internal fun payTrophies(p: Prefs): TrophyClaim {
    val paidNow = ArrayList<Trophy>()
    var coinsNow = 0
    while (true) {
        val claim = Trophies.newlyUnlocked(trophyStats(p), p.trophiesPaid)
        if (claim.newlyUnlocked.isEmpty()) break
        p.trophiesPaid = p.trophiesPaid + claim.newlyUnlocked.map { it.id }
        p.addCoins(claim.coinsAwarded)
        paidNow.addAll(claim.newlyUnlocked)
        coinsNow += claim.coinsAwarded
    }
    return TrophyClaim(paidNow, coinsNow)
}

/** Adds the daily bonus once per day. Returns false if it was already claimed today. */
private fun claimBonus(prefs: Prefs): Boolean {
    val today = LocalDate.now()
    val last = prefs.lastBonus?.let { LocalDate.parse(it) }
    if (!Scoring.canClaimDailyBonus(last, today)) return false
    prefs.addCoins(Scoring.DAILY_BONUS_COINS)
    prefs.lastBonus = today.toString()
    payTrophies(prefs)
    return true
}

/** Pays every mission that is done today or this week and not paid yet, once each. */
internal fun payMissions(p: Prefs, today: LocalDate): Int {
    val claim = MissionPayout.claim(
        today,
        p.dayCounts(Missions.dayKey(today)),
        p.weekCounts(Missions.weekKey(today)),
        p.missionsPaid
    )
    if (claim.keys.isEmpty()) return 0
    p.missionsPaid = p.missionsPaid + claim.keys
    p.addCoins(claim.coins)
    return claim.coins
}

/** Light and dark primary colours for each accent theme. Blue is the default. */
private data class AccentPalette(val dark: Color, val light: Color)

private fun paletteFor(id: String): AccentPalette = when (id) {
    "gold" -> AccentPalette(Color(0xFFFFC107), Color(0xFF8D6100))
    "emerald" -> AccentPalette(Color(0xFF4DB6AC), Color(0xFF00695C))
    "rose" -> AccentPalette(Color(0xFFF06292), Color(0xFFAD1457))
    else -> AccentPalette(Color(0xFF64B5F6), Color(0xFF1565C0))
}

/** Where the app starts: the opening steps on first launch, the dashboard after that. */
private fun openingStart(p: Prefs): Screen {
    if (!p.onboarded && p.language != null && p.onboardStep == 0) {
        // Installed before the opening screens existed: keep the saved language and skip the opening.
        p.onboarded = true
    }
    if (p.onboarded) return Screen.Home
    return when (p.onboardStep) {
        0 -> Screen.Splash
        1 -> Screen.Welcome
        2 -> Screen.Language
        3 -> Screen.Level
        else -> Screen.Challenge
    }
}

private fun Screen.isOpening(): Boolean =
    this == Screen.Splash || this == Screen.Welcome || this == Screen.Language ||
        this == Screen.Level || this == Screen.Challenge

private fun finishOpening(p: Prefs) {
    p.onboarded = true
    p.onboardStep = 0
}

private fun levelLabel(lv: PlayLevel): Int = when (lv) {
    PlayLevel.BEGINNER -> R.string.level_beginner
    PlayLevel.MEDIUM -> R.string.level_medium
    PlayLevel.EXPERT -> R.string.level_expert
    PlayLevel.GENIUS -> R.string.level_genius
}

private fun modeLabel(m: Mode): Int = when (m) {
    Mode.QUICK -> R.string.mode_quick
    Mode.DAILY -> R.string.mode_daily
    Mode.SPEED -> R.string.mode_speed
    Mode.ENDLESS -> R.string.mode_endless
    Mode.SURVIVAL -> R.string.mode_survival
    Mode.PRACTICE -> R.string.mode_practice
    Mode.TOPIC -> R.string.mode_topic
    Mode.MIXED -> R.string.mode_mixed
    Mode.EXAM -> R.string.mode_exam
    Mode.WEEKLY -> R.string.mode_weekly
    Mode.OFFLINE -> R.string.mode_offline
}

internal fun categoryLabel(id: String): Int = when (id) {
    "indian_gk" -> R.string.cat_indian_gk
    "odisha_gk" -> R.string.cat_odisha_gk
    "world_gk" -> R.string.cat_world_gk
    "science" -> R.string.cat_science
    "history" -> R.string.cat_history
    "geography" -> R.string.cat_geography
    "indian_constitution" -> R.string.cat_indian_constitution
    "sports" -> R.string.cat_sports
    "technology" -> R.string.cat_technology
    "space_universe" -> R.string.cat_space_universe
    "animals_nature" -> R.string.cat_animals_nature
    "computer_gk" -> R.string.cat_computer_gk
    "mathematics" -> R.string.cat_mathematics
    "current_affairs" -> R.string.cat_current_affairs
    "famous_personalities" -> R.string.cat_famous_personalities
    "gk_kids" -> R.string.cat_gk_kids
    else -> R.string.app_name
}

/** Locale used for read-aloud, so the voice matches the chosen language. */
private fun speechLocale(lang: String): Locale = when (lang) {
    "hi" -> Locale("hi", "IN")
    "or" -> Locale("or", "IN")
    "bn" -> Locale("bn", "IN")
    "te" -> Locale("te", "IN")
    "ta" -> Locale("ta", "IN")
    else -> Locale.ENGLISH
}

@Composable
fun App() {
    val context = LocalContext.current
    val prefs = remember { Prefs(context) }
    val lang = prefs.language ?: "en"
    val bank = remember(lang) { QuestionBank.load(context, lang) }
    var themeChoice by remember { mutableIntStateOf(prefs.theme) }
    var soundOn by remember { mutableStateOf(prefs.sound) }
    var autoNextOn by remember { mutableStateOf(prefs.autoNext) }
    var accentId by remember { mutableStateOf(prefs.accent) }
    var snap by remember { mutableStateOf(Snap.of(prefs)) }
    LaunchedEffect(Unit) {
        if (prefs.reminderOn) Reminders.schedule(context, prefs)
    }
    var screen by remember { mutableStateOf<Screen>(openingStart(prefs)) }
    val dark = when (themeChoice) {
        1 -> false
        2 -> true
        else -> isSystemInDarkTheme()
    }

    // Play now: the level and length picked on Home. Only the pool size can make it shorter.
    fun startPlay(level: PlayLevel, count: Int?) {
        val picked = Scoring.selectForPlay(bank, level, count, System.nanoTime())
        screen = Screen.Quiz(Mode.MIXED, null, picked)
    }

    fun startQuiz(mode: Mode, category: String?) {
        if (mode.needsCategory && category == null) {
            screen = Screen.Topics(mode)
            return
        }
        if (mode == Mode.MIXED) {
            startPlay(PlayLevel.fromKey(prefs.levelChoice), prefs.challengeChoice.takeIf { it > 0 })
            return
        }
        val questions = Scoring.selectQuestions(bank, mode, category, LocalDate.now())
        screen = Screen.Quiz(mode, category, questions)
    }

    val palette = paletteFor(accentId)
    val scheme = if (dark) darkColorScheme(primary = palette.dark) else lightColorScheme(primary = palette.light)
    MaterialTheme(colorScheme = scheme) {
        Surface(modifier = Modifier.fillMaxSize()) {
            BackHandler(enabled = screen !is Screen.Home && !screen.isOpening()) {
                screen = Screen.Home
            }
            AnimatedContent(
                targetState = screen,
                transitionSpec = { fadeIn(tween(350)) togetherWith fadeOut(tween(250)) },
                label = "screen"
            ) { current ->
            when (val s = current) {
                Screen.Splash -> SplashIntro {
                    prefs.onboardStep = 1
                    screen = Screen.Welcome
                }
                Screen.Welcome -> WelcomeScreen {
                    prefs.onboardStep = 2
                    screen = Screen.Language
                }
                Screen.Language -> LanguageCards { tag ->
                    prefs.language = tag
                    prefs.onboardStep = 3
                    screen = Screen.Level
                    context.activity()?.recreate()
                }
                Screen.Level -> LevelPicker(
                    onPick = { lv ->
                        prefs.levelChoice = lv.key
                        prefs.onboardStep = 4
                        screen = Screen.Challenge
                    },
                    onSkip = {
                        prefs.onboardStep = 4
                        screen = Screen.Challenge
                    }
                )
                Screen.Challenge -> ChallengePicker(
                    onPick = { n ->
                        prefs.challengeChoice = n
                        finishOpening(prefs)
                        snap = Snap.of(prefs)
                        screen = Screen.Home
                    },
                    onSkip = {
                        finishOpening(prefs)
                        snap = Snap.of(prefs)
                        screen = Screen.Home
                    }
                )
                Screen.Battle -> BattleScreen(bank) { screen = Screen.Home }
                Screen.Spin -> SpinScreen(prefs) {
                    snap = Snap.of(prefs)
                    screen = Screen.Home
                }
                Screen.Surprise -> SurpriseScreen(bank, prefs) {
                    snap = Snap.of(prefs)
                    screen = Screen.Home
                }
                Screen.Home -> HomeScreen(
                    snap = snap,
                    prefs = prefs,
                    available = bank.size,
                    trophiesUnlocked = Trophies.unlockedCount(trophyStats(prefs)),
                    onMode = { Sound.tap(soundOn); startQuiz(it, null) },
                    onPlay = { level, count ->
                        Sound.tap(soundOn)
                        startPlay(level, count)
                    },
                    onBonus = {
                        claimBonus(prefs)
                        snap = Snap.of(prefs)
                    },
                    onNav = { Sound.tap(soundOn); screen = it }
                )
                Screen.Calendar -> CalendarScreen(prefs, lang) { screen = Screen.Home }
                Screen.Leaderboard -> LeaderboardScreen(prefs) { screen = Screen.Home }
                Screen.Progress -> ProgressScreen(snap) { screen = Screen.Home }
                Screen.Trophies -> TrophiesScreen(prefs) {
                    snap = Snap.of(prefs)
                    screen = Screen.Home
                }
                Screen.Settings -> SettingsScreen(
                    lang = lang,
                    themeChoice = themeChoice,
                    soundOn = soundOn,
                    onLanguage = { tag ->
                        prefs.language = tag
                        context.activity()?.recreate()
                    },
                    onTheme = {
                        themeChoice = it
                        prefs.theme = it
                    },
                    onSound = {
                        soundOn = it
                        prefs.sound = it
                    },
                    autoNext = autoNextOn,
                    onAutoNext = {
                        autoNextOn = it
                        prefs.autoNext = it
                    },
                    prefs = prefs,
                    accentId = accentId,
                    onAccent = { id ->
                        accentId = id
                        prefs.accent = id
                    },
                    onReset = {
                        prefs.resetProgress()
                        accentId = prefs.accent
                        snap = Snap.of(prefs)
                    },
                    onBack = {
                        snap = Snap.of(prefs)
                        screen = Screen.Home
                    }
                )
                is Screen.Topics -> TopicsScreen(
                    mode = s.mode,
                    onPick = { startQuiz(s.mode, it) },
                    onBack = { screen = Screen.Home }
                )
                is Screen.Quiz -> QuizScreen(
                    mode = s.mode,
                    category = s.category,
                    questions = s.questions,
                    lang = lang,
                    soundOn = soundOn,
                    autoNext = autoNextOn,
                    onDone = { summary ->
                        val rewards = finishQuiz(prefs, summary)
                        snap = Snap.of(prefs)
                        screen = Screen.Results(summary, rewards)
                    },
                    onQuit = {
                        snap = Snap.of(prefs)
                        screen = Screen.Home
                    }
                )
                is Screen.Results -> ResultsScreen(
                    s = s.summary,
                    r = s.rewards,
                    onAgain = { startQuiz(s.summary.mode, s.summary.category) },
                    onHome = { screen = Screen.Home }
                )
            }
            }
        }
    }
}

@Composable
internal fun Page(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        content()
    }
}

@Composable
internal fun Title(text: String) {
    Text(text, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
}

@Composable
internal fun BackRow(title: String, onBack: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = onBack) { Text(stringResource(R.string.back)) }
        Title(title)
    }
}

@Composable
private fun LanguageScreen(onPick: (String) -> Unit) {
    Page {
        Title(stringResource(R.string.choose_language_title))
        languages.forEach { (tag, name) ->
            Button(onClick = { onPick(tag) }, modifier = Modifier.fillMaxWidth()) { Text(name) }
        }
    }
}

@Composable
private fun HomeScreen(
    snap: Snap,
    prefs: Prefs,
    available: Int,
    trophiesUnlocked: Int,
    onMode: (Mode) -> Unit,
    onPlay: (PlayLevel, Int?) -> Unit,
    onBonus: () -> Unit,
    onNav: (Screen) -> Unit
) {
    var level by remember { mutableStateOf(PlayLevel.fromKey(prefs.levelChoice)) }
    var length by remember { mutableIntStateOf(prefs.challengeChoice) }
    Page {
        Title(stringResource(R.string.home_title))
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    stringResource(R.string.level_line, Scoring.levelFor(snap.xp)),
                    style = MaterialTheme.typography.titleMedium
                )
                Text(stringResource(R.string.xp_line, snap.xp))
                Text(stringResource(R.string.coins_line, snap.coins))
                Text(stringResource(R.string.streak_line, snap.streak))
            }
        }
        if (snap.bonusToday) {
            Text(stringResource(R.string.bonus_done))
        } else {
            OutlinedButton(onClick = onBonus, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.bonus_claim, Scoring.DAILY_BONUS_COINS))
            }
        }
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.play_now_title), fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.play_level))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    PlayLevel.entries.forEach { lv ->
                        val label = stringResource(levelLabel(lv))
                        val onPick = {
                            level = lv
                            prefs.levelChoice = lv.key
                        }
                        if (lv == level) {
                            Button(onClick = onPick, modifier = Modifier.weight(1f)) { Text(label, maxLines = 1) }
                        } else {
                            OutlinedButton(onClick = onPick, modifier = Modifier.weight(1f)) { Text(label, maxLines = 1) }
                        }
                    }
                }
                Text(stringResource(R.string.play_length))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf(10, 20, 50, 0).forEach { n ->
                        val label = if (n == 0) stringResource(R.string.length_unlimited) else n.toString()
                        val onPick = {
                            length = n
                            prefs.challengeChoice = n
                        }
                        if (n == length) {
                            Button(onClick = onPick, modifier = Modifier.weight(1f)) { Text(label, maxLines = 1) }
                        } else {
                            OutlinedButton(onClick = onPick, modifier = Modifier.weight(1f)) { Text(label, maxLines = 1) }
                        }
                    }
                }
                val wanted = if (length == 0) available else length
                if (wanted > available) {
                    Text(stringResource(R.string.play_short_note, available), style = MaterialTheme.typography.bodySmall)
                }
                Button(
                    onClick = { onPlay(level, if (length == 0) null else length) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.play_start))
                }
            }
        }
        val tiles: List<Pair<Int, () -> Unit>> = listOf(
            R.string.tile_play_now to { onPlay(level, if (length == 0) null else length) },
            R.string.tile_daily to { onMode(Mode.DAILY) },
            R.string.tile_battle to { onNav(Screen.Battle) },
            R.string.tile_speed to { onMode(Mode.SPEED) },
            R.string.tile_endless to { onMode(Mode.ENDLESS) },
            R.string.tile_trophies to { onNav(Screen.Trophies) },
            R.string.tile_leaderboard to { onNav(Screen.Leaderboard) },
            R.string.tile_progress to { onNav(Screen.Progress) }
        )
        tiles.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                pair.forEach { (label, action) ->
                    DashTile(stringResource(label), Modifier.weight(1f), action)
                }
            }
        }
        Text(
            stringResource(R.string.trophies_count, trophiesUnlocked, Trophies.all.size),
            style = MaterialTheme.typography.bodySmall
        )
        Card(onClick = { onNav(Screen.Surprise) }, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(stringResource(R.string.dash_surprise_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.dash_surprise_sub))
            }
        }
        Card(onClick = { onNav(Screen.Spin) }, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(stringResource(R.string.dash_spin_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.dash_spin_sub))
            }
        }
        MissionsCard(prefs)
        Card(onClick = { onNav(Screen.Calendar) }, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(stringResource(R.string.calendar_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.dash_calendar_sub))
            }
        }
        Text(stringResource(R.string.dash_more_modes), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Mode.entries.filter { it != Mode.DAILY && it != Mode.SPEED && it != Mode.ENDLESS }.forEach { m ->
            Button(onClick = { onMode(m) }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(modeLabel(m)))
            }
        }
        Text(stringResource(R.string.mode_note), style = MaterialTheme.typography.bodySmall)
        OutlinedButton(onClick = { onNav(Screen.Settings) }, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.nav_settings))
        }
    }
}

@Composable
private fun MissionsCard(prefs: Prefs) {
    val today = LocalDate.now()
    val day = prefs.dayCounts(Missions.dayKey(today))
    val week = prefs.weekCounts(Missions.weekKey(today))
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.mission_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Missions.daily.forEach { MissionRow(it, Missions.progress(it, day)) }
            Missions.weekly.forEach { MissionRow(it, Missions.progress(it, week)) }
            Text(stringResource(R.string.mission_note), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun MissionRow(m: Mission, progress: Int) {
    val done = progress >= m.target
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(missionLabel(m.id)), modifier = Modifier.weight(1f))
            Text(
                if (done) stringResource(R.string.mission_done)
                else stringResource(R.string.mission_progress, progress, m.target),
                fontWeight = FontWeight.Bold
            )
        }
        LinearProgressIndicator(
            progress = { progress / m.target.toFloat() },
            modifier = Modifier.fillMaxWidth()
        )
        Text(stringResource(R.string.mission_reward, m.rewardCoins), style = MaterialTheme.typography.bodySmall)
    }
}

private fun missionLabel(id: String): Int = when (id) {
    "daily_play" -> R.string.mission_play
    "daily_correct" -> R.string.mission_correct
    "daily_perfect" -> R.string.mission_perfect
    "weekly_play" -> R.string.mission_play_week
    else -> R.string.mission_correct_week
}

private fun colourLabel(id: String): Int = when (id) {
    "gold" -> R.string.colour_gold
    "emerald" -> R.string.colour_emerald
    "rose" -> R.string.colour_rose
    else -> R.string.colour_blue
}

@Composable
private fun CalendarScreen(prefs: Prefs, lang: String, onBack: () -> Unit) {
    val locale = Locale.forLanguageTag(lang)
    val thisMonth = YearMonth.now()
    val today = LocalDate.now()
    var month by remember { mutableStateOf(thisMonth) }
    val played = prefs.playedDates
    val monthTitle = month.format(DateTimeFormatter.ofPattern("LLLL yyyy", locale))
    val cells = QuizCalendar.monthCells(month)
    val padded = cells + List((7 - cells.size % 7) % 7) { null }
    Page {
        BackRow(stringResource(R.string.calendar_title), onBack)
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = { month = month.minusMonths(1) }) {
                Text(stringResource(R.string.calendar_prev))
            }
            Text(
                monthTitle,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            OutlinedButton(onClick = { month = month.plusMonths(1) }, enabled = month < thisMonth) {
                Text(stringResource(R.string.calendar_next))
            }
        }
        Text(
            stringResource(R.string.calendar_count, QuizCalendar.playedInMonth(played, month)),
            style = MaterialTheme.typography.bodyMedium
        )
        Row(modifier = Modifier.fillMaxWidth()) {
            listOf(
                DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY,
                DayOfWeek.FRIDAY, DayOfWeek.SATURDAY, DayOfWeek.SUNDAY
            ).forEach { d ->
                Text(
                    d.getDisplayName(TextStyle.SHORT, locale),
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
        padded.chunked(7).forEach { week ->
            Row(modifier = Modifier.fillMaxWidth()) {
                week.forEach { cell ->
                    Box(
                        modifier = Modifier.weight(1f).aspectRatio(1f).padding(3.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (cell != null) {
                            val isPlayed = cell.toString() in played
                            val isToday = cell == today
                            val bg = if (isPlayed) MaterialTheme.colorScheme.primary else Color.Transparent
                            val fg = if (isPlayed) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            Box(
                                modifier = Modifier.fillMaxSize().background(bg, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    cell.dayOfMonth.toString(),
                                    color = fg,
                                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }
            }
        }
        Text(stringResource(R.string.calendar_note), style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun DashTile(label: String, modifier: Modifier, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(76.dp)
                .padding(8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(label, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 2)
        }
    }
}

@Composable
private fun TopicsScreen(mode: Mode, onPick: (String) -> Unit, onBack: () -> Unit) {
    Page {
        BackRow(stringResource(R.string.choose_topic), onBack)
        Text(stringResource(modeLabel(mode)), style = MaterialTheme.typography.titleMedium)
        Categories.all.forEach { id ->
            Button(onClick = { onPick(id) }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(categoryLabel(id)))
            }
        }
    }
}

@Composable
private fun QuizScreen(
    mode: Mode,
    category: String?,
    questions: List<Question>,
    lang: String,
    soundOn: Boolean,
    autoNext: Boolean,
    onDone: (QuizSummary) -> Unit,
    onQuit: () -> Unit
) {
    val context = LocalContext.current
    val engine = remember(questions) { QuizEngine(questions, mode.maxWrong) }
    val speaker = remember { Speaker(context) }
    DisposableEffect(Unit) {
        onDispose { speaker.shutdown() }
    }

    // Bumped after every change to the engine so the screen redraws.
    var tick by remember { mutableIntStateOf(0) }
    var chosen by remember { mutableIntStateOf(-1) }
    var ttsCode by remember { mutableStateOf<Int?>(null) }
    var seconds by remember { mutableIntStateOf(0) }
    var balloonRun by remember { mutableIntStateOf(0) }
    val timed = mode.seconds != null

    val qIndex = engine.index

    LaunchedEffect(qIndex) {
        seconds = mode.seconds ?: 0
        chosen = -1
        ttsCode = null
        if (!timed) return@LaunchedEffect
        while (seconds > 0 && !engine.isLocked && !engine.isOver) {
            delay(1000)
            if (!engine.isLocked) seconds--
        }
        if (!engine.isLocked && engine.current != null) {
            engine.submit(null)
            tick++
            Sound.lose(soundOn)
        }
    }

    // After an answer locks, show the result briefly and move on by itself (Next skips the wait).
    LaunchedEffect(engine.index, engine.isLocked) {
        if (engine.isLocked && autoNext) {
            val correct = (engine.lastResult as? AnswerResult.Recorded)?.correct == true
            delay(if (correct) 1500L else 2500L)
            engine.next()
            if (engine.isOver) onDone(engine.summary(mode, category)) else tick++
        }
    }

    val q = engine.current ?: return
    val locked = engine.isLocked
    val result = engine.lastResult as? AnswerResult.Recorded
    val isLast = engine.index + 1 >= engine.total || engine.isOver

    fun refresh() {
        tick++
    }

    fun answer(i: Int) {
        if (engine.isLocked) return
        val r = engine.submit(i)
        if (r is AnswerResult.Recorded) {
            chosen = i
            Sound.tap(soundOn)
            if (r.correct) {
                Sound.win(soundOn)
                balloonRun++
            } else {
                Sound.lose(soundOn)
            }
        }
        refresh()
    }

    fun goNext() {
        engine.next()
        if (engine.isOver) onDone(engine.summary(mode, category)) else refresh()
    }

    fun doSkip() {
        Sound.tap(soundOn)
        engine.skip()
        if (engine.isOver) onDone(engine.summary(mode, category)) else refresh()
    }

    fun fifty() {
        engine.useFiftyFifty()
        refresh()
    }

    fun hint() {
        engine.openHint()
        refresh()
    }

    fun extra() {
        if (engine.useExtraTime()) {
            seconds += Scoring.EXTRA_TIME_SECONDS
            refresh()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
    Page {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onQuit) { Text(stringResource(R.string.back)) }
            Spacer(Modifier.weight(1f))
            Text(stringResource(R.string.question_count, engine.index + 1, engine.total))
        }
        LinearProgressIndicator(
            progress = { if (engine.total == 0) 0f else engine.index.toFloat() / engine.total },
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            if (timed) stringResource(R.string.time_left, seconds) else stringResource(R.string.no_timer),
            style = MaterialTheme.typography.titleMedium
        )
        if (lang != "en" && !q.translated) {
            Text(stringResource(R.string.shown_in_english), style = MaterialTheme.typography.bodySmall)
        }
        Card(modifier = Modifier.fillMaxWidth()) {
            Text(q.text, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(16.dp))
        }

        q.options.forEachIndexed { i, option ->
            if (i !in engine.hiddenOptions) {
                val highlight: Color? = when {
                    !locked -> null
                    i == q.correctIndex -> GreenColor
                    i == chosen -> RedColor
                    else -> null
                }
                val colors = if (highlight == null) {
                    ButtonDefaults.buttonColors()
                } else {
                    ButtonDefaults.buttonColors(
                        containerColor = highlight,
                        contentColor = Color.White,
                        disabledContainerColor = highlight,
                        disabledContentColor = Color.White
                    )
                }
                Button(
                    onClick = { answer(i) },
                    enabled = !locked,
                    modifier = Modifier.fillMaxWidth(),
                    colors = colors
                ) {
                    Text("${'A' + i}. $option")
                }
            }
        }

        if (engine.hintOpen) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(stringResource(R.string.hint_title), fontWeight = FontWeight.Bold)
                    Text(q.hint)
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = { fifty() },
                enabled = !locked && engine.fiftyFiftyAvailable,
                modifier = Modifier.weight(1f)
            ) { Text(stringResource(R.string.lifeline_5050)) }
            OutlinedButton(
                onClick = { hint() },
                enabled = !locked && !engine.hintOpen,
                modifier = Modifier.weight(1f)
            ) { Text(stringResource(R.string.lifeline_hint)) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = { extra() },
                enabled = timed && !locked && engine.extraTimeAvailable,
                modifier = Modifier.weight(1f)
            ) { Text(stringResource(R.string.lifeline_extra)) }
            OutlinedButton(
                onClick = { doSkip() },
                enabled = !locked,
                modifier = Modifier.weight(1f)
            ) { Text(stringResource(R.string.skip)) }
        }
        OutlinedButton(
            onClick = {
                val text = buildString {
                    append(q.text)
                    q.options.forEachIndexed { i, o -> append(". ${'A' + i}, $o") }
                }
                ttsCode = speaker.speak(text, speechLocale(lang))
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text(stringResource(R.string.read_aloud)) }
        if (ttsCode == Speaker.MISSING) Text(stringResource(R.string.tts_missing))
        if (ttsCode == Speaker.NOT_READY) Text(stringResource(R.string.tts_wait))

        AnimatedVisibility(
            visible = locked,
            enter = fadeIn() + scaleIn(),
            exit = fadeOut() + scaleOut()
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                val won = result?.correct == true
                Text(
                    when {
                        result?.timedOut == true -> stringResource(R.string.time_up)
                        won -> stringResource(R.string.win)
                        else -> stringResource(R.string.lose)
                    },
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (won) GreenColor else RedColor,
                    textAlign = TextAlign.Center
                )
                if (result != null && !won) {
                    Text(stringResource(R.string.correct_answer, q.options[result.correctIndex]))
                }
                Button(onClick = { Sound.tap(soundOn); goNext() }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(if (isLast) R.string.finish else R.string.next))
                }
            }
        }
    }
    if (balloonRun > 0) Balloons(balloonRun)
    }
}

@Composable
private fun Balloons(run: Int) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(run) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(1600, easing = LinearEasing))
    }
    val p = progress.value
    if (p >= 1f) return
    val colors = listOf(
        Color(0xFFFF5252), Color(0xFF448AFF), Color(0xFFFFD54F),
        Color(0xFF69F0AE), Color(0xFFE040FB), Color(0xFFFF9100)
    )
    Canvas(modifier = Modifier.fillMaxSize()) {
        val radius = 16.dp.toPx()
        for (k in 0 until 14) {
            val spread = ((k * 53) % 100) / 100f
            val speed = 0.75f + ((k * 37) % 50) / 100f
            val x = size.width * (0.08f + 0.84f * spread) + sin(p * 10f + k) * 14.dp.toPx()
            val y = size.height * (1.1f - 1.3f * p * speed)
            drawCircle(colors[k % colors.size], radius, Offset(x, y))
            drawLine(
                Color(0x99FFFFFF),
                Offset(x, y + radius),
                Offset(x, y + radius + 34.dp.toPx()),
                strokeWidth = 1.5.dp.toPx()
            )
        }
    }
}

@Composable
private fun Confetti() {
    val t by rememberInfiniteTransition(label = "confetti").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(animation = tween(durationMillis = 3000, easing = LinearEasing)),
        label = "fall"
    )
    val colors = listOf(
        Color(0xFFFFC107), Color(0xFFE91E63), Color(0xFF4CAF50), Color(0xFF2196F3), Color(0xFFFF5722)
    )
    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        for (i in 0 until 60) {
            val x = ((i * 37) % 100) / 100f * w
            val y = ((t + i / 60f) % 1f) * h
            drawCircle(
                color = colors[i % colors.size],
                radius = 6f + (i % 5) * 2f,
                center = Offset(x, y)
            )
        }
    }
}

@Composable
private fun ResultsScreen(s: QuizSummary, r: Rewards, onAgain: () -> Unit, onHome: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize()) {
        if (s.total > 0 && s.correct * 2 >= s.total) Confetti()
        Page {
            Title(stringResource(R.string.results_title))
            Text(
                stringResource(R.string.results_line, s.correct, s.total, s.wrong, s.skipped),
                style = MaterialTheme.typography.titleMedium
            )
            Text(stringResource(R.string.score_line, s.score))
            Text(stringResource(R.string.xp_earned, r.xp))
            Text(stringResource(R.string.coins_earned, r.coins))
            if (r.newBest) {
                Text(stringResource(R.string.new_best), fontWeight = FontWeight.Bold)
            }
            Text(stringResource(R.string.best_line, r.bestScore))
            Text(stringResource(R.string.level_line, r.levelAfter))
            if (r.newTrophies.isNotEmpty()) {
                CelebrationCard(TrophyClaim(r.newTrophies, r.trophyCoins))
            }
            Button(onClick = onAgain, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.play_again))
            }
            OutlinedButton(onClick = onHome, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.go_home))
            }
        }
    }
}

@Composable
private fun LeaderboardScreen(prefs: Prefs, onBack: () -> Unit) {
    Page {
        BackRow(stringResource(R.string.leaderboard_title), onBack)
        Text(stringResource(R.string.leaderboard_note), style = MaterialTheme.typography.bodyMedium)
        Mode.entries.forEach { m ->
            val best = prefs.bestFor(m)
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(stringResource(modeLabel(m)))
                    Text(if (best > 0) best.toString() else stringResource(R.string.not_played))
                }
            }
        }
    }
}

@Composable
private fun ProgressScreen(snap: Snap, onBack: () -> Unit) {
    val level = Scoring.levelFor(snap.xp)
    val rank = stringResource(rankNames[Scoring.rankIndexFor(level)])
    Page {
        BackRow(stringResource(R.string.progress_title), onBack)
        Text(stringResource(R.string.level_line, level), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.progress_rank, rank))
        Text(stringResource(R.string.progress_xp, Scoring.xpIntoLevel(snap.xp)))
        LinearProgressIndicator(
            progress = { Scoring.xpIntoLevel(snap.xp) / Scoring.XP_PER_LEVEL.toFloat() },
            modifier = Modifier.fillMaxWidth()
        )
        Text(stringResource(R.string.progress_quizzes, snap.quizzes))
        Text(stringResource(R.string.progress_correct, snap.correct))
        Text(stringResource(R.string.progress_streak, snap.bestStreak))
        Text(stringResource(R.string.badges_title), style = MaterialTheme.typography.titleMedium)
        val badges = buildList {
            if (snap.quizzes >= 1) add(R.string.badge_first)
            if (snap.perfects >= 1) add(R.string.badge_perfect)
            if (level >= 5) add(R.string.badge_level5)
            if (snap.bestStreak >= 3) add(R.string.badge_streak3)
        }
        if (badges.isEmpty()) {
            Text(stringResource(R.string.badges_none))
        } else {
            badges.forEach { Text("• " + stringResource(it)) }
        }
    }
}

@Composable
private fun SettingsScreen(
    lang: String,
    themeChoice: Int,
    soundOn: Boolean,
    onLanguage: (String) -> Unit,
    onTheme: (Int) -> Unit,
    onSound: (Boolean) -> Unit,
    autoNext: Boolean,
    onAutoNext: (Boolean) -> Unit,
    prefs: Prefs,
    accentId: String,
    onAccent: (String) -> Unit,
    onReset: () -> Unit,
    onBack: () -> Unit
) {
    var confirm by remember { mutableStateOf(false) }
    var resetDone by remember { mutableStateOf(false) }
    Page {
        BackRow(stringResource(R.string.settings_title), onBack)

        Text(stringResource(R.string.setting_language), style = MaterialTheme.typography.titleMedium)
        languages.forEach { (tag, name) ->
            val onClick = { onLanguage(tag) }
            if (tag == lang) {
                Button(onClick = onClick, modifier = Modifier.fillMaxWidth()) { Text(name) }
            } else {
                OutlinedButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) { Text(name) }
            }
        }

        Text(stringResource(R.string.setting_theme), style = MaterialTheme.typography.titleMedium)
        val themes = listOf(
            R.string.theme_system to 0,
            R.string.theme_light to 1,
            R.string.theme_dark to 2
        )
        themes.forEach { (label, value) ->
            val onClick = { onTheme(value) }
            if (value == themeChoice) {
                Button(onClick = onClick, modifier = Modifier.fillMaxWidth()) { Text(stringResource(label)) }
            } else {
                OutlinedButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(label))
                }
            }
        }

        Text(stringResource(R.string.setting_colour), style = MaterialTheme.typography.titleMedium)
        val owned = prefs.themesOwned
        Themes.all.forEach { theme ->
            val inUse = theme.id == Themes.find(accentId).id
            val isOwned = Themes.isOwned(theme, owned)
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(22.dp).background(paletteFor(theme.id).light, CircleShape))
                Spacer(modifier = Modifier.width(10.dp))
                Text(stringResource(colourLabel(theme.id)), modifier = Modifier.weight(1f))
                when {
                    inUse -> Button(onClick = {}, enabled = false) {
                        Text(stringResource(R.string.colour_in_use))
                    }
                    isOwned -> OutlinedButton(onClick = { onAccent(theme.id) }) {
                        Text(stringResource(R.string.colour_use))
                    }
                    Themes.canBuy(theme, owned, prefs.coins) -> Button(onClick = {
                        prefs.coins = prefs.coins - theme.price
                        prefs.themesOwned = prefs.themesOwned + theme.id
                        onAccent(theme.id)
                    }) {
                        Text(stringResource(R.string.colour_buy, theme.price))
                    }
                    else -> OutlinedButton(onClick = {}, enabled = false) {
                        Text(stringResource(R.string.colour_need, theme.price))
                    }
                }
            }
        }
        Text(stringResource(R.string.colour_note), style = MaterialTheme.typography.bodySmall)

        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.setting_sound), modifier = Modifier.weight(1f))
            Switch(checked = soundOn, onCheckedChange = onSound)
        }

        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.setting_auto_next), modifier = Modifier.weight(1f))
            Switch(checked = autoNext, onCheckedChange = onAutoNext)
        }

        ReminderSettings(prefs)

        OutlinedButton(onClick = { confirm = true }, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.reset_progress))
        }
        if (resetDone) Text(stringResource(R.string.reset_done))

        Text(stringResource(R.string.about_title), style = MaterialTheme.typography.titleMedium)
        Card(modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.about_text), modifier = Modifier.padding(12.dp))
        }

        Text(stringResource(R.string.coming_later_title), style = MaterialTheme.typography.titleMedium)
        Card(modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.coming_later_text), modifier = Modifier.padding(12.dp))
        }
    }

    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            text = { Text(stringResource(R.string.reset_confirm)) },
            confirmButton = {
                TextButton(onClick = {
                    confirm = false
                    resetDone = true
                    onReset()
                }) { Text(stringResource(R.string.reset_yes)) }
            },
            dismissButton = {
                TextButton(onClick = { confirm = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}
