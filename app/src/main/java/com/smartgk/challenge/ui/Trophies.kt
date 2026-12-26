package com.smartgk.challenge.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.smartgk.challenge.R
import com.smartgk.challenge.data.Prefs
import com.smartgk.challenge.logic.Trophies
import com.smartgk.challenge.logic.Trophy
import com.smartgk.challenge.logic.TrophyClaim
import com.smartgk.challenge.logic.TrophyKind
import com.smartgk.challenge.logic.TrophyStats

/** Plain-language name of one trophy, with its target filled in. */
@Composable
internal fun trophyTitle(t: Trophy): String = when (t.kind) {
    TrophyKind.WINS -> stringResource(R.string.trophy_first_win)
    TrophyKind.CORRECT -> stringResource(R.string.trophy_correct, t.target)
    TrophyKind.STREAK -> stringResource(R.string.trophy_streak, t.target)
    TrophyKind.LEVEL -> stringResource(R.string.trophy_level, t.target)
    TrophyKind.CATEGORY -> stringResource(
        R.string.trophy_master,
        stringResource(categoryLabel(t.category ?: ""))
    )
    TrophyKind.PERFECT -> stringResource(R.string.trophy_perfect)
    TrophyKind.COINS -> stringResource(R.string.trophy_coins, t.target)
}

/** The MY TROPHIES screen. Every bar and number comes from local stats; coins shown are virtual. */
@Composable
internal fun TrophiesScreen(prefs: Prefs, onBack: () -> Unit) {
    // Pays anything unlocked since the last check, once, and celebrates it at the top.
    val paidOnOpen = remember { payTrophies(prefs) }
    val stats = trophyStats(prefs)
    Page {
        BackRow(stringResource(R.string.trophies_title), onBack)
        Text(stringResource(R.string.trophies_virtual_note), style = MaterialTheme.typography.bodyMedium)
        Text(
            stringResource(R.string.trophies_count, Trophies.unlockedCount(stats), Trophies.all.size),
            style = MaterialTheme.typography.titleMedium
        )
        if (paidOnOpen.newlyUnlocked.isNotEmpty()) {
            CelebrationCard(paidOnOpen)
        }
        Trophies.all.forEach { t -> TrophyRow(t, stats) }
    }
}

@Composable
private fun TrophyRow(t: Trophy, s: TrophyStats) {
    val done = Trophies.isUnlocked(t, s)
    val value = Trophies.current(t, s).coerceAtMost(t.target)
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    trophyTitle(t),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    if (done) stringResource(R.string.trophy_unlocked) else stringResource(R.string.trophy_locked)
                )
            }
            LinearProgressIndicator(
                progress = { Trophies.fraction(t, s) },
                modifier = Modifier.fillMaxWidth()
            )
            Text(stringResource(R.string.trophy_progress, value, t.target))
            Text(
                stringResource(R.string.trophy_reward, t.rewardCoins),
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

/** Shown when trophies were just unlocked. The coins are virtual. */
@Composable
internal fun CelebrationCard(claim: TrophyClaim) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                stringResource(R.string.trophy_celebrate_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            claim.newlyUnlocked.forEach { Text("• " + trophyTitle(it)) }
            Text(stringResource(R.string.trophy_celebrate_coins, claim.coinsAwarded))
        }
    }
}
