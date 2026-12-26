package com.smartgk.challenge

import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.smartgk.challenge.data.Prefs
import com.smartgk.challenge.ui.App
import java.util.Locale

class MainActivity : ComponentActivity() {

    /** Applies the language the member picked, before any screen is drawn. */
    override fun attachBaseContext(newBase: Context) {
        val tag = Prefs.peekLanguage(newBase)
        if (tag == null) {
            super.attachBaseContext(newBase)
            return
        }
        val locale = Locale.forLanguageTag(tag)
        Locale.setDefault(locale)
        val config = Configuration(newBase.resources.configuration)
        config.setLocale(locale)
        super.attachBaseContext(newBase.createConfigurationContext(config))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { App() }
    }
}
