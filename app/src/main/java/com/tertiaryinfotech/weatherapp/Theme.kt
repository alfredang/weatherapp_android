package com.tertiaryinfotech.weatherapp

import android.content.Context
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

private val SkyBlue = Color(0xFF2E7CF0)

private val LightColors = lightColorScheme(
    primary = SkyBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD8E7FD),
    onPrimaryContainer = Color(0xFF0B2A5C),
    surface = Color(0xFFF7F9FC),
    background = Color(0xFFF2F5FA),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF8FB8F8),
    onPrimary = Color(0xFF0B2A5C),
    primaryContainer = Color(0xFF1E4380),
    onPrimaryContainer = Color(0xFFD8E7FD),
    surface = Color(0xFF14161B),
    background = Color(0xFF0F1115),
)

/** The user's theme choice. Light is the default. */
enum class Appearance(val title: String) { LIGHT("Light"), DARK("Dark"), SYSTEM("System") }

/** Holds the theme choice as Compose state and keeps it in SharedPreferences. */
object AppearanceStore {
    private const val PREFS = "settings"
    private const val KEY = "appearance"

    var current by mutableStateOf(Appearance.LIGHT)
        private set

    fun load(context: Context) {
        val saved = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
        current = Appearance.entries.firstOrNull { it.name == saved } ?: Appearance.LIGHT
    }

    fun set(context: Context, value: Appearance) {
        current = value
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, value.name).apply()
    }
}

/** Whether the app should draw dark right now, from the user's choice. */
@Composable
fun appearanceIsDark(): Boolean = when (AppearanceStore.current) {
    Appearance.LIGHT -> false
    Appearance.DARK -> true
    Appearance.SYSTEM -> isSystemInDarkTheme()
}

@Composable
fun WeatherAppTheme(darkTheme: Boolean = appearanceIsDark(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content,
    )
}
