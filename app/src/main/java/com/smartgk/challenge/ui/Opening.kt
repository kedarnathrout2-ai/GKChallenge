package com.smartgk.challenge.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smartgk.challenge.R
import com.smartgk.challenge.logic.PlayLevel
import kotlinx.coroutines.delay
import kotlin.math.sin
import kotlin.random.Random

internal val OpenNavy = Color(0xFF000125)
internal val OpenNavyLight = Color(0xFF0B1F5C)
internal val OpenBlue = Color(0xFF2979FF)
internal val OpenGold = Color(0xFFFFD54F)
internal val OpenGoldDeep = Color(0xFFFFA000)

private data class Speck(val x: Float, val y: Float, val dot: Float, val phase: Float)

private val specks: List<Speck> = run {
    val r = Random(7)
    List(80) { Speck(r.nextFloat(), r.nextFloat(), 1f + r.nextFloat() * 2.2f, r.nextFloat()) }
}

private val goldDust: List<Speck> = run {
    val r = Random(21)
    List(22) { Speck(r.nextFloat(), r.nextFloat(), 1.5f + r.nextFloat() * 2f, r.nextFloat()) }
}

/** Dark navy background with twinkling stars and slowly rising gold particles. */
@Composable
internal fun SpaceBackground(content: @Composable BoxScope.() -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(OpenNavy, OpenNavyLight, OpenNavy)))
    ) {
        val t by rememberInfiniteTransition(label = "space").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(6000, easing = LinearEasing), RepeatMode.Restart),
            label = "spaceT"
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            specks.forEach { s ->
                val wave = 0.5 + 0.5 * sin((t + s.phase) * 2 * Math.PI)
                val twinkle = 0.25f + 0.75f * wave.toFloat()
                drawCircle(
                    color = Color.White.copy(alpha = twinkle),
                    radius = s.dot.dp.toPx(),
                    center = Offset(s.x * size.width, s.y * size.height)
                )
            }
            goldDust.forEach { p ->
                val y = ((p.y - t) % 1f + 1f) % 1f
                drawCircle(
                    color = OpenGold.copy(alpha = 0.55f),
                    radius = p.dot.dp.toPx(),
                    center = Offset((p.x + 0.03f * sin((t + p.phase) * 2 * Math.PI).toFloat()) * size.width, y * size.height)
                )
            }
        }
        content()
    }
}

/** The golden brain with a soft pulsing glow behind it. */
@Composable
internal fun GlowBrain(brainSize: Dp) {
    val pulse by rememberInfiniteTransition(label = "brain").animateFloat(
        initialValue = 0.94f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "brainPulse"
    )
    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(brainSize * 1.5f)) {
        Box(
            modifier = Modifier
                .size(brainSize * 1.5f)
                .scale(pulse)
                .background(
                    Brush.radialGradient(
                        listOf(Color(0x99FFD54F), Color(0x332979FF), Color.Transparent)
                    )
                )
        )
        Image(
            painter = painterResource(R.drawable.splash_brain),
            contentDescription = null,
            modifier = Modifier.size(brainSize).scale(pulse)
        )
    }
}

/** A frosted card: translucent fill with a thin gold and blue edge. */
@Composable
internal fun GlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(22.dp)
    val clickModifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    Column(
        modifier = modifier
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0x33FFFFFF), Color(0x12FFFFFF))))
            .border(
                1.dp,
                Brush.linearGradient(listOf(OpenGold.copy(alpha = 0.7f), OpenBlue.copy(alpha = 0.45f))),
                shape
            )
            .then(clickModifier)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        content = content
    )
}

/** The big gold button used for the main action on opening screens. */
@Composable
internal fun GoldButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(30.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(shape)
            .background(Brush.horizontalGradient(listOf(OpenGold, OpenGoldDeep)))
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 18.dp)
    ) {
        Text(
            text,
            color = OpenNavy,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 20.sp,
            textAlign = TextAlign.Center
        )
    }
}

/** First screen of a new install: the brain fades in, then the app moves on by itself. */
@Composable
internal fun SplashIntro(onDone: () -> Unit) {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        shown = true
        delay(2600)
        onDone()
    }
    val fade by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = tween(900),
        label = "splashFade"
    )
    SpaceBackground {
        Column(
            modifier = Modifier.fillMaxSize().alpha(fade),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            GlowBrain(200.dp)
            Spacer(Modifier.height(20.dp))
            Text(
                stringResource(R.string.app_name),
                color = OpenGold,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 26.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
internal fun WelcomeScreen(onStart: () -> Unit) {
    val pulse by rememberInfiniteTransition(label = "start").animateFloat(
        initialValue = 1f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "startPulse"
    )
    SpaceBackground {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            GlowBrain(170.dp)
            Spacer(Modifier.height(24.dp))
            Text(
                stringResource(R.string.welcome_champion),
                color = OpenGold,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 30.sp,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.welcome_tagline),
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 16.sp,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(40.dp))
            GoldButton(
                stringResource(R.string.start_game),
                modifier = Modifier.fillMaxWidth().scale(pulse),
                onClick = onStart
            )
        }
    }
}

/** Shared layout for the optional opening screens: title, a Skip button where allowed, scrollable body. */
@Composable
private fun OpeningPage(title: String, onSkip: (() -> Unit)?, content: @Composable ColumnScope.() -> Unit) {
    SpaceBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                if (onSkip != null) {
                    TextButton(onClick = onSkip) {
                        Text(stringResource(R.string.skip), color = OpenGold, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Text(title, color = OpenGold, fontWeight = FontWeight.ExtraBold, fontSize = 26.sp)
            content()
        }
    }
}

private data class OpeningLanguage(val tag: String, val nativeName: String, val englishName: String)

private val openingLanguages = listOf(
    OpeningLanguage("or", "ଓଡ଼ିଆ", "Odia"),
    OpeningLanguage("hi", "हिन्दी", "Hindi"),
    OpeningLanguage("en", "English", "English"),
    OpeningLanguage("bn", "বাংলা", "Bengali"),
    OpeningLanguage("te", "తెలుగు", "Telugu"),
    OpeningLanguage("ta", "தமிழ்", "Tamil")
)

@Composable
internal fun LanguageCards(onPick: (String) -> Unit) {
    SpaceBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                stringResource(R.string.choose_language_title),
                color = OpenGold,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 26.sp
            )
            openingLanguages.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    pair.forEach { lang ->
                        GlassCard(
                            modifier = Modifier.weight(1f).height(96.dp),
                            onClick = { onPick(lang.tag) }
                        ) {
                            Text(lang.nativeName, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                            Text(lang.englishName, color = OpenGold, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun LevelPicker(onPick: (PlayLevel) -> Unit, onSkip: () -> Unit) {
    OpeningPage(stringResource(R.string.opening_level_title), onSkip) {
        PlayLevel.entries.forEach { lv ->
            GlassCard(modifier = Modifier.fillMaxWidth(), onClick = { onPick(lv) }) {
                Text(
                    stringResource(levelLabelRes(lv)),
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                )
            }
        }
        Text(stringResource(R.string.opening_level_hint), color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp)
    }
}

@Composable
internal fun ChallengePicker(onPick: (Int) -> Unit, onSkip: () -> Unit) {
    OpeningPage(stringResource(R.string.opening_challenge_title), onSkip) {
        val options = listOf(10, 20, 50, 0)
        options.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                pair.forEach { n ->
                    GlassCard(
                        modifier = Modifier.weight(1f).height(110.dp),
                        onClick = { onPick(n) }
                    ) {
                        Text(
                            if (n == 0) stringResource(R.string.length_unlimited) else n.toString(),
                            color = OpenGold,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 30.sp
                        )
                    }
                }
            }
        }
        Text(stringResource(R.string.opening_challenge_hint), color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp)
    }
}

internal fun levelLabelRes(lv: PlayLevel): Int = when (lv) {
    PlayLevel.BEGINNER -> R.string.level_beginner
    PlayLevel.MEDIUM -> R.string.level_medium
    PlayLevel.EXPERT -> R.string.level_expert
    PlayLevel.GENIUS -> R.string.level_genius
}
