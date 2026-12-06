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

// Light blue pages / white cards in Light; dark blue pages / navy cards in Dark
// (same palette as the iOS app). Cards use surfaceContainerHighest.
private val LightColors = lightColorScheme(
    primary = SkyBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD8E7FD),
    onPrimaryContainer = Color(0xFF0B2A5C),
    secondaryContainer = Color(0xFFC9DEFC),   // selected tab / segment: blue, not lilac
    onSecondaryContainer = Color(0xFF0B2A5C),
    // Secondary text: darker than Material's default grey, readable on white cards.
    onSurfaceVariant = Color(0xFF45526A),
    outlineVariant = Color(0x0F1A4066),   // hairline card edge in Light
    background = Color(0xFFE2EFFF),
    surface = Color(0xFFE2EFFF),       // top app bars sit on the page colour
    surfaceVariant = Color(0xFFE2EFFF),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color.White,
    surfaceContainerHighest = Color.White,
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF8FB8F8),
    onPrimary = Color(0xFF0B2A5C),
    primaryContainer = Color(0xFF1E4380),
    onPrimaryContainer = Color(0xFFD8E7FD),
    secondaryContainer = Color(0xFF2A4C8C),
    onSecondaryContainer = Color(0xFFD8E7FD),
    // Secondary text: brighter than Material's default, readable on navy cards.
    onSurfaceVariant = Color(0xFFD5DFF2),
    outlineVariant = Color(0x29B3D9FF),   // soft light-blue card edge in Dark
    background = Color(0xFF0B1733),
    surface = Color(0xFF0B1733),
    surfaceVariant = Color(0xFF1C3160),
    surfaceContainerLowest = Color(0xFF0B1733),
    surfaceContainerLow = Color(0xFF122244),
    surfaceContainer = Color(0xFF16284D),
    surfaceContainerHigh = Color(0xFF1A2D55),
    surfaceContainerHighest = Color(0xFF1E3461),   // cards: lighter than the page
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
