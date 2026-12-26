package com.smartgk.challenge.data

import android.content.Context
import android.content.SharedPreferences
import com.smartgk.challenge.logic.Mode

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
