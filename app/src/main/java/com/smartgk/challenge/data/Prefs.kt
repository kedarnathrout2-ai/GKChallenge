package com.smartgk.challenge.data

import android.content.Context
import android.content.SharedPreferences
import com.smartgk.challenge.logic.Mode
import com.smartgk.challenge.logic.MissionCounts

/** Local progress and settings, kept only on this phone (SharedPreferences). Nothing is sent anywhere. */
class Prefs(context: Context) {
    private val sp: SharedPreferences =
        context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    companion object {
        private const val FILE = "smartgk_prefs"
        private const val CAT_PREFIX = "cat_correct_"

        /** Keys that survive a progress reset: language, theme, sound and the opening choices. */
        private val KEEP_ON_RESET = setOf("lang", "theme", "sound", "onboarded", "level_choice", "challenge_choice")

        /** Reads the language before the activity is created (used by attachBaseContext). */
        fun peekLanguage(context: Context): String? =
            context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString("lang", null)
    }

    /** Language tag such as "hi". Null means the member has not picked one yet. */
    var language: String?
        get() = sp.getString("lang", null)
        set(value) {
            sp.edit().putString("lang", value).apply()
        }

    /** 0 follow the phone, 1 light, 2 dark. */
    var theme: Int
        get() = sp.getInt("theme", 0)
        set(value) {
            sp.edit().putInt("theme", value).apply()
        }

    var sound: Boolean
        get() = sp.getBoolean("sound", true)
        set(value) {
            sp.edit().putBoolean("sound", value).apply()
        }

    /** Daily reminder on or off. Off until the member turns it on in Settings. */
    var reminderOn: Boolean
        get() = sp.getBoolean("reminder_on", false)
        set(value) {
            sp.edit().putBoolean("reminder_on", value).apply()
        }

    var reminderHour: Int
        get() = sp.getInt("reminder_hour", 19)
        set(value) {
            sp.edit().putInt("reminder_hour", value).apply()
        }

    var reminderMinute: Int
        get() = sp.getInt("reminder_minute", 0)
        set(value) {
            sp.edit().putInt("reminder_minute", value).apply()
        }

    /** Moves to the next question by itself after an answer. The Next button always works too. */
    var autoNext: Boolean
        get() = sp.getBoolean("auto_next", true)
        set(value) {
            sp.edit().putBoolean("auto_next", value).apply()
        }

    var xp: Int
        get() = sp.getInt("xp", 0)
        set(value) {
            sp.edit().putInt("xp", value).apply()
        }

    /** Virtual coins only. They have no money value. */
    var coins: Int
        get() = sp.getInt("coins", 0)
        set(value) {
            sp.edit().putInt("coins", value).apply()
        }

    var quizzes: Int
        get() = sp.getInt("quizzes", 0)
        set(value) {
            sp.edit().putInt("quizzes", value).apply()
        }

    var correctTotal: Int
        get() = sp.getInt("correct_total", 0)
        set(value) {
            sp.edit().putInt("correct_total", value).apply()
        }

    var perfects: Int
        get() = sp.getInt("perfects", 0)
        set(value) {
            sp.edit().putInt("perfects", value).apply()
        }

    var streak: Int
        get() = sp.getInt("streak", 0)
        set(value) {
            sp.edit().putInt("streak", value).apply()
        }

    var bestStreak: Int
        get() = sp.getInt("best_streak", 0)
        set(value) {
            sp.edit().putInt("best_streak", value).apply()
        }

    /** ISO date (yyyy-mm-dd) of the last finished quiz. */
    var lastPlayed: String?
        get() = sp.getString("last_played", null)
        set(value) {
            sp.edit().putString("last_played", value).apply()
        }

    /** ISO date of the last daily bonus claim. */
    var lastBonus: String?
        get() = sp.getString("last_bonus", null)
        set(value) {
            sp.edit().putString("last_bonus", value).apply()
        }

    /** Quizzes with at least 60% correct. */
    var wins: Int
        get() = sp.getInt("wins", 0)
        set(value) {
            sp.edit().putInt("wins", value).apply()
        }

    /** All virtual coins ever earned (spending does not reduce it). Used for coin trophies. */
    var coinsEarned: Int
        get() = sp.getInt("coins_earned", 0)
        set(value) {
            sp.edit().putInt("coins_earned", value).apply()
        }

    /** Adds virtual coins to the balance and to the lifetime total. */
    fun addCoins(amount: Int) {
        if (amount <= 0) return
        coins += amount
        coinsEarned += amount
    }

    /** Lifetime correct answers per category id. */
    fun categoryCorrect(): Map<String, Int> {
        val out = HashMap<String, Int>()
        for ((key, value) in sp.all) {
            if (key.startsWith(CAT_PREFIX) && value is Int) out[key.removePrefix(CAT_PREFIX)] = value
        }
        return out
    }

    fun addCategoryCorrect(category: String, amount: Int) {
        if (amount <= 0) return
        val key = CAT_PREFIX + category
        sp.edit().putInt(key, sp.getInt(key, 0) + amount).apply()
    }

    /** Trophy ids whose virtual coin reward has already been paid. */
    var trophiesPaid: Set<String>
        get() = sp.getStringSet("trophies_paid", emptySet())?.toSet() ?: emptySet()
        set(value) {
            sp.edit().putStringSet("trophies_paid", value.toSet()).apply()
        }

    /** True after the opening screens (language, level, challenge) are done once. */
    var onboarded: Boolean
        get() = sp.getBoolean("onboarded", false)
        set(value) {
            sp.edit().putBoolean("onboarded", value).apply()
        }

    /** Opening step to show after a restart: 0 splash, 1 welcome, 2 language, 3 level, 4 challenge. */
    var onboardStep: Int
        get() = sp.getInt("onboard_step", 0)
        set(value) {
            sp.edit().putInt("onboard_step", value).apply()
        }

    /** Level chosen on the opening screen, as a PlayLevel key. */
    var levelChoice: String?
        get() = sp.getString("level_choice", null)
        set(value) {
            sp.edit().putString("level_choice", value).apply()
        }

    /** Questions per Play Now round. 0 means Unlimited. */
    var challengeChoice: Int
        get() = sp.getInt("challenge_choice", 10)
        set(value) {
            sp.edit().putInt("challenge_choice", value).apply()
        }

    /** ISO date on which the Daily Surprise question was answered. */
    var surpriseDate: String?
        get() = sp.getString("surprise_date", null)
        set(value) {
            sp.edit().putString("surprise_date", value).apply()
        }

    /** ISO date of the last spin of the wheel. */
    var lastSpin: String?
        get() = sp.getString("last_spin", null)
        set(value) {
            sp.edit().putString("last_spin", value).apply()
        }

    /** ISO dates on which at least one quiz was finished (for the quiz calendar). */
    var playedDates: Set<String>
        get() = sp.getStringSet("played_dates", emptySet())?.toSet() ?: emptySet()
        set(value) {
            sp.edit().putStringSet("played_dates", value.toSet()).apply()
        }

    /** Accent colour theme id that is currently selected. */
    var accent: String
        get() = sp.getString("accent", "blue") ?: "blue"
        set(value) {
            sp.edit().putString("accent", value).apply()
        }

    /** Accent themes the member has bought with virtual coins. */
    var themesOwned: Set<String>
        get() = sp.getStringSet("themes_owned", emptySet())?.toSet() ?: emptySet()
        set(value) {
            sp.edit().putStringSet("themes_owned", value.toSet()).apply()
        }

    /** Mission counters for [dayKey] only; a new day starts from zero. */
    fun dayCounts(dayKey: String): MissionCounts = countsFor("mis_day", dayKey)

    fun addDayCounts(dayKey: String, add: MissionCounts) = addCounts("mis_day", dayKey, add)

    /** Mission counters for [weekKey] only; a new week starts from zero. */
    fun weekCounts(weekKey: String): MissionCounts = countsFor("mis_week", weekKey)

    fun addWeekCounts(weekKey: String, add: MissionCounts) = addCounts("mis_week", weekKey, add)

    /** Mission reward keys ("id:period") that have been paid. */
    var missionsPaid: Set<String>
        get() = sp.getStringSet("missions_paid", emptySet())?.toSet() ?: emptySet()
        set(value) {
            sp.edit().putStringSet("missions_paid", value.toSet()).apply()
        }

    private fun countsFor(prefix: String, key: String): MissionCounts {
        if (sp.getString(prefix, null) != key) return MissionCounts()
        return MissionCounts(
            quizzes = sp.getInt("$prefix.quizzes", 0),
            correct = sp.getInt("$prefix.correct", 0),
            perfects = sp.getInt("$prefix.perfects", 0)
        )
    }

    private fun addCounts(prefix: String, key: String, add: MissionCounts) {
        val now = countsFor(prefix, key)
        sp.edit()
            .putString(prefix, key)
            .putInt("$prefix.quizzes", now.quizzes + add.quizzes)
            .putInt("$prefix.correct", now.correct + add.correct)
            .putInt("$prefix.perfects", now.perfects + add.perfects)
            .apply()
    }


    fun bestFor(mode: Mode): Int = sp.getInt("best_${mode.name}", 0)

    fun saveBest(mode: Mode, score: Int) {
        sp.edit().putInt("best_${mode.name}", score).apply()
    }

    /** Clears progress but keeps the language, theme, sound and the opening choices. */
    fun resetProgress() {
        val editor = sp.edit()
        for (key in sp.all.keys) {
            if (key !in KEEP_ON_RESET) editor.remove(key)
        }
        editor.apply()
    }

}
