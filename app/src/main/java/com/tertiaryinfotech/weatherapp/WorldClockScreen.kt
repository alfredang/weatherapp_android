package com.tertiaryinfotech.weatherapp

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.Thunderstorm
import androidx.compose.material.icons.filled.Umbrella
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class WorldCity(
    val name: String,
    val country: String,
    val timeZoneId: String,
    /** For the city's weather; null for lists saved before coordinates were kept. */
    val latitude: Double? = null,
    val longitude: Double? = null,
) {
    /** Name + zone, so several cities in one zone (Shanghai, Chongqing) can coexist. */
    val id: String get() = "$name|$timeZoneId"

    companion object {
        /** A city found by the worldwide search; null when it has no valid time zone. */
        fun from(place: GeoPlace): WorldCity? {
            val tz = place.timezone ?: return null
            if (tz !in TimeZone.getAvailableIDs()) return null
            val region = listOfNotNull(place.admin1, place.country)
                .filter { it != place.name }
                .joinToString(", ")
            return WorldCity(place.name, region, tz, place.latitude, place.longitude)
        }
    }

    /** Saved coordinates, else the catalog entry's. */
    val coordinate: Pair<Double, Double>?
        get() {
            if (latitude != null && longitude != null) return latitude to longitude
            val match = WorldCityCatalog.all.firstOrNull { it.id == id } ?: return null
            return match.latitude?.let { lat -> match.longitude?.let { lon -> lat to lon } }
        }
}

/** Current temperature + condition for one world-clock city. */
data class CityWeather(val temperature: Double, val condition: WeatherCondition) {
    val temperatureText: String get() = "${kotlin.math.round(temperature).toInt()}°"
}

private suspend fun fetchCityWeather(city: WorldCity): CityWeather? = try {
    val place = city.coordinate?.let { (lat, lon) -> GeoPlace(city.name, lat, lon, null, null) }
        // A city saved without coordinates: find it again, in the same time zone.
        ?: WeatherService.searchPlaces(city.name, 10).firstOrNull { it.timezone == city.timeZoneId }
    place?.let {
        val result = WeatherService.currentWeather(it)
        CityWeather(result.current.temperature, result.condition)
    }
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    null
}

/** Sun yellow, moon indigo, rain/storm blue, everything else grey. */
private fun conditionTint(condition: WeatherCondition): Color = when (condition.icon) {
    Icons.Filled.WbSunny -> Color(0xFFF9A825)
    Icons.Filled.NightsStay -> Color(0xFF5C6BC0)
    Icons.Filled.Umbrella, Icons.Filled.Grain, Icons.Filled.Thunderstorm -> Color(0xFF1E88E5)
    else -> Color(0xFF78909C)
}

object WorldCityCatalog {
    val all = listOf(
        WorldCity("Singapore", "Singapore", "Asia/Singapore", 1.29, 103.85),
        WorldCity("Kuala Lumpur", "Malaysia", "Asia/Kuala_Lumpur", 3.139, 101.687),
        WorldCity("Jakarta", "Indonesia", "Asia/Jakarta", -6.2, 106.845),
        WorldCity("Bangkok", "Thailand", "Asia/Bangkok", 13.756, 100.502),
        WorldCity("Hong Kong", "China", "Asia/Hong_Kong", 22.32, 114.17),
        WorldCity("Beijing", "China", "Asia/Shanghai", 39.904, 116.407),
        WorldCity("Shanghai", "China", "Asia/Shanghai", 31.23, 121.474),
        WorldCity("Chongqing", "China", "Asia/Shanghai", 29.563, 106.551),
        WorldCity("Guangzhou", "China", "Asia/Shanghai", 23.129, 113.264),
        WorldCity("Shenzhen", "China", "Asia/Shanghai", 22.543, 114.058),
        WorldCity("Chengdu", "China", "Asia/Shanghai", 30.573, 104.066),
        WorldCity("Tokyo", "Japan", "Asia/Tokyo", 35.69, 139.692),
        WorldCity("Seoul", "South Korea", "Asia/Seoul", 37.566, 126.978),
        WorldCity("Taipei", "Taiwan", "Asia/Taipei", 25.033, 121.565),
        WorldCity("Manila", "Philippines", "Asia/Manila", 14.599, 120.984),
        WorldCity("Mumbai", "India", "Asia/Kolkata", 19.076, 72.878),
        WorldCity("Dubai", "United Arab Emirates", "Asia/Dubai", 25.205, 55.271),
        WorldCity("Istanbul", "Türkiye", "Europe/Istanbul", 41.008, 28.978),
        WorldCity("Moscow", "Russia", "Europe/Moscow", 55.756, 37.617),
        WorldCity("Berlin", "Germany", "Europe/Berlin", 52.52, 13.405),
        WorldCity("Paris", "France", "Europe/Paris", 48.857, 2.352),
        WorldCity("London", "United Kingdom", "Europe/London", 51.507, -0.128),
        WorldCity("New York", "United States", "America/New_York", 40.713, -74.006),
        WorldCity("Toronto", "Canada", "America/Toronto", 43.653, -79.383),
        WorldCity("Chicago", "United States", "America/Chicago", 41.878, -87.63),
        WorldCity("Denver", "United States", "America/Denver", 39.739, -104.99),
        WorldCity("Los Angeles", "United States", "America/Los_Angeles", 34.052, -118.244),
        WorldCity("Vancouver", "Canada", "America/Vancouver", 49.283, -123.121),
        WorldCity("Mexico City", "Mexico", "America/Mexico_City", 19.433, -99.133),
        WorldCity("São Paulo", "Brazil", "America/Sao_Paulo", -23.55, -46.633),
        WorldCity("Cairo", "Egypt", "Africa/Cairo", 30.044, 31.236),
        WorldCity("Nairobi", "Kenya", "Africa/Nairobi", -1.292, 36.822),
        WorldCity("Johannesburg", "South Africa", "Africa/Johannesburg", -26.204, 28.047),
        WorldCity("Sydney", "Australia", "Australia/Sydney", -33.869, 151.209),
        WorldCity("Melbourne", "Australia", "Australia/Melbourne", -37.814, 144.963),
        WorldCity("Auckland", "New Zealand", "Pacific/Auckland", -36.848, 174.763),
        WorldCity("Honolulu", "United States", "Pacific/Honolulu", 21.307, -157.858),
    )
    val defaultIds = listOf(
        "Asia/Singapore", "Europe/London", "America/New_York", "Asia/Tokyo", "Australia/Sydney",
    )

    fun byId(id: String): WorldCity? = all.firstOrNull { it.timeZoneId == id }
}

private const val PREFS = "world_clock"
/** Full city records (JSON), so searched cities outside the catalog survive restarts. */
private const val KEY_CITIES = "cities_json"
/** 1.0 stored only time-zone IDs that pointed into the catalog. */
private const val KEY_LEGACY_IDS = "city_ids"

internal fun citiesToJson(cities: List<WorldCity>): String =
    JSONArray(cities.map {
        JSONObject().put("name", it.name).put("country", it.country).put("tz", it.timeZoneId)
            .apply {
                it.latitude?.let { lat -> put("lat", lat) }
                it.longitude?.let { lon -> put("lon", lon) }
            }
    }).toString()

internal fun citiesFromJson(json: String): List<WorldCity> {
    val array = JSONArray(json)
    return (0 until array.length()).map { i ->
        val o = array.getJSONObject(i)
        WorldCity(
            o.getString("name"), o.getString("country"), o.getString("tz"),
            if (o.has("lat")) o.getDouble("lat") else null,
            if (o.has("lon")) o.getDouble("lon") else null,
        )
    }
}

private fun loadCities(context: Context): List<WorldCity> {
    val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    prefs.getString(KEY_CITIES, null)?.let { json ->
        runCatching { return citiesFromJson(json) }
    }
    val ids = prefs.getString(KEY_LEGACY_IDS, null)?.split(",")?.filter { it.isNotBlank() }
        ?: WorldCityCatalog.defaultIds
    return ids.mapNotNull(WorldCityCatalog::byId)
}

private fun saveCities(context: Context, cities: List<WorldCity>) {
    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        .edit().putString(KEY_CITIES, citiesToJson(cities)).apply()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorldClockScreen() {
    val context = LocalContext.current
    var cities by remember { mutableStateOf(loadCities(context)) }
    var showPicker by remember { mutableStateOf(false) }
    var weather by remember { mutableStateOf<Map<String, CityWeather>>(emptyMap()) }

    // Fetch weather for the listed cities; refresh every 15 minutes while visible.
    LaunchedEffect(cities.map { it.id }) {
        while (true) {
            val fetched = coroutineScope {
                cities.map { city -> async { city.id to fetchCityWeather(city) } }.awaitAll()
            }
            weather = weather + fetched.mapNotNull { (id, w) -> w?.let { id to it } }
            delay(15 * 60 * 1000L)
        }
    }

    val nowMillis by produceState(System.currentTimeMillis()) {
        while (true) {
            value = System.currentTimeMillis()
            delay(1000)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("World Time") },
                actions = {
                    IconButton(onClick = { showPicker = true }) {
                        Icon(Icons.Filled.Add, contentDescription = "Add a city")
                    }
                },
            )
        },
    ) { padding ->
        if (cities.isEmpty()) {
            Column(
                Modifier.fillMaxSize().padding(padding).padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(Icons.Filled.Public, contentDescription = null, Modifier.size(52.dp),
                    tint = MaterialTheme.colorScheme.primary)
                Text("No cities yet — tap + to add a city and see its local time.")
            }
        } else {
            LazyColumn(
                Modifier.fillMaxSize().padding(padding),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(cities, key = { it.id }) { city ->
                    WorldClockRow(city, nowMillis, weather[city.id]) {
                        cities = cities.filter { it.id != city.id }
                        saveCities(context, cities)
                    }
                }
            }
        }
    }

    if (showPicker) {
        ModalBottomSheet(onDismissRequest = { showPicker = false }) {
            CityPicker(
                existing = cities.map { it.id }.toSet(),
                onPick = { city ->
                    if (cities.none { it.id == city.id }) {
                        cities = cities + city
                        saveCities(context, cities)
                    }
                    showPicker = false
                },
            )
        }
    }
}

@Composable
private fun WorldClockRow(
    city: WorldCity, nowMillis: Long, weather: CityWeather?, onDelete: () -> Unit,
) {
    val tz = TimeZone.getTimeZone(city.timeZoneId)
    val cal = Calendar.getInstance(tz).apply { timeInMillis = nowMillis }
    val hour = cal.get(Calendar.HOUR_OF_DAY)
    val isDaytime = hour in 6..17

    Card {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.width(44.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                if (weather != null) {
                    Icon(weather.condition.icon, contentDescription = weather.condition.label,
                        tint = conditionTint(weather.condition))
                    Text(weather.temperatureText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                } else {
                    // Until the weather loads (or offline): day/night only.
                    Icon(
                        if (isDaytime) Icons.Filled.WbSunny else Icons.Filled.NightsStay,
                        contentDescription = if (isDaytime) "Day" else "Night",
                        tint = if (isDaytime) Color(0xFFF9A825) else Color(0xFF5C6BC0),
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(city.name, fontWeight = FontWeight.SemiBold)
                if (weather != null) {
                    Text(weather.condition.label, fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(
                    "${city.country} · ${offsetText(tz, nowMillis)}",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(timeText(nowMillis, tz), fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Monospace)
                Text(dayText(nowMillis, tz), fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.width(6.dp))
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = "Remove ${city.name}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

private fun timeText(nowMillis: Long, tz: TimeZone): String =
    SimpleDateFormat("h:mm:ss a", Locale.ENGLISH)
        .apply { timeZone = tz }.format(Date(nowMillis))

private fun dayText(nowMillis: Long, tz: TimeZone): String =
    SimpleDateFormat("EEE, d MMM", Locale.ENGLISH)
        .apply { timeZone = tz }.format(Date(nowMillis))

private fun offsetText(tz: TimeZone, nowMillis: Long): String {
    val seconds = (tz.getOffset(nowMillis) - TimeZone.getDefault().getOffset(nowMillis)) / 1000
    if (seconds == 0) return "Same time"
    val hours = seconds / 3600.0
    val text = if (hours == hours.toLong().toDouble()) hours.toLong().toString()
               else String.format(Locale.ENGLISH, "%.1f", hours)
    return (if (seconds > 0) "+" else "") + text + "h"
}

/**
 * Popular cities, filtered as you type, plus a worldwide search (Open-Meteo
 * geocoding) so any city or town can be added, e.g. Chongqing or Ipoh.
 */
@Composable
private fun CityPicker(existing: Set<String>, onPick: (WorldCity) -> Unit) {
    var search by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<WorldCity>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val query = search.trim()

    val popular = WorldCityCatalog.all
        .filter { it.id !in existing }
        .filter {
            query.isEmpty() || it.name.contains(query, ignoreCase = true) ||
                it.country.contains(query, ignoreCase = true)
        }
    val popularIds = popular.map { it.id }.toSet()
    val worldwide = results.filter { it.id !in existing && it.id !in popularIds }

    // Debounced lookup; restarting the effect cancels the previous request.
    LaunchedEffect(query) {
        failed = false
        if (query.length < 2) { results = emptyList(); searching = false; return@LaunchedEffect }
        searching = true
        delay(350)
        try {
            results = WeatherService.searchPlaces(query, count = 15)
                .mapNotNull(WorldCity::from)
                .distinctBy { it.id }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            results = emptyList()
            failed = true
        }
        searching = false
    }

    val showWorldwide = query.isNotEmpty() &&
        (searching || failed || worldwide.isNotEmpty() || (popular.isEmpty() && query.length >= 2))

    Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 24.dp)) {
        Text("Add City", fontWeight = FontWeight.Bold, fontSize = 20.sp,
            modifier = Modifier.padding(bottom = 12.dp))
        OutlinedTextField(
            value = search, onValueChange = { search = it },
            placeholder = { Text("Search any city") },
            singleLine = true, modifier = Modifier.fillMaxWidth(),
        )
        LazyColumn(Modifier.padding(top = 8.dp)) {
            if (popular.isNotEmpty()) {
                item { SectionHeader(if (query.isEmpty()) "Popular cities" else "Popular") }
                items(popular, key = { "p-" + it.id }) { CityRow(it, onPick) }
            }
            if (showWorldwide) {
                item { SectionHeader("All cities") }
                when {
                    searching && worldwide.isEmpty() -> item {
                        Row(Modifier.padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(10.dp))
                            Text("Searching…", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    failed -> item {
                        Text("Couldn't search right now. Check your connection.",
                            Modifier.padding(vertical = 12.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    worldwide.isEmpty() -> item {
                        Text("No cities found for \"$query\"",
                            Modifier.padding(vertical = 12.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    else -> items(worldwide, key = { "w-" + it.id }) { CityRow(it, onPick) }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(title, fontWeight = FontWeight.SemiBold, fontSize = 13.sp,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 12.dp, bottom = 4.dp))
}

@Composable
private fun CityRow(city: WorldCity, onPick: (WorldCity) -> Unit) {
    Column(
        Modifier.fillMaxWidth().clickable { onPick(city) }.padding(vertical = 12.dp),
    ) {
        Text(city.name)
        Text(city.country, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    HorizontalDivider()
}
