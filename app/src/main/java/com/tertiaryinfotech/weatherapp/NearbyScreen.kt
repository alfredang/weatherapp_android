package com.tertiaryinfotech.weatherapp

import android.Manifest
import android.content.Intent
import android.location.Location
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Train
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MapStyleOptions
import com.google.android.gms.maps.model.PointOfInterest
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.rememberCameraPositionState
import kotlinx.coroutines.launch
import java.util.Locale

private val FALLBACK_CENTER = LatLng(1.2903, 103.8519) // Singapore

/**
 * What the Nearby tab shows. Each category restyles Google's own map so only that
 * kind of place keeps its icon; Google's place data stays the source of truth.
 */
enum class NearbyCategory(
    val title: String,
    val icon: ImageVector,
    val tint: Color,
    val zoom: Float,
    val hint: String,
    private val visible: List<String>,
) {
    EATERIES("Eateries", Icons.Filled.Restaurant, Color(0xFFEF6C00), 17f,
        "Tap an eatery on the map for directions", listOf("poi.business")),
    ATTRACTIONS("Attractions", Icons.Filled.Star, Color(0xFF8E24AA), 15f,
        "Tap an attraction on the map for directions",
        listOf("poi.attraction", "poi.park", "poi.place_of_worship")),
    STATIONS("Train stations", Icons.Filled.Train, Color(0xFF1E88E5), 14.5f,
        "Tap a station on the map for directions", listOf("transit.station.rail"));

    /** Hide every place icon and station, then show only this category's. */
    val style: MapStyleOptions
        get() = MapStyleOptions(
            buildString {
                append("""[{"featureType":"poi","stylers":[{"visibility":"off"}]},""")
                append("""{"featureType":"transit.station","stylers":[{"visibility":"off"}]}""")
                visible.forEach { append(""",{"featureType":"$it","stylers":[{"visibility":"on"}]}""") }
                append("]")
            },
        )
}

private fun distanceText(from: LatLng?, to: LatLng): String? {
    from ?: return null
    val out = FloatArray(1)
    Location.distanceBetween(from.latitude, from.longitude, to.latitude, to.longitude, out)
    val metres = out[0]
    return if (metres < 1000) "${(metres / 10).toInt() * 10} m away"
           else String.format(Locale.ENGLISH, "%.1f km away", metres / 1000)
}

/**
 * Nearby tab: a Google map centred on the user's current location, filtered to
 * eateries, tourist attractions or train stations. Tap a place for walking directions.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NearbyScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val camera = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(FALLBACK_CENTER, 15f)
    }
    var category by remember { mutableStateOf(NearbyCategory.EATERIES) }
    var selected by remember { mutableStateOf<PointOfInterest?>(null) }
    var here by remember { mutableStateOf<LatLng?>(null) }
    var locating by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<String?>(null) }
    var hasPermission by remember { mutableStateOf(hasLocationPermission(context)) }

    /** Detects the current location and centres the map on it. */
    suspend fun locate() {
        locating = true
        val fix = if (hasLocationPermission(context)) currentLocation(context) else null
        locating = false
        if (fix != null) {
            here = LatLng(fix.latitude, fix.longitude)
            notice = null
        } else {
            notice = if (hasLocationPermission(context)) "We couldn't find your location right now."
                     else "Location is off, so this shows Singapore. Allow location to see places near you."
        }
        camera.animate(CameraUpdateFactory.newLatLngZoom(here ?: FALLBACK_CENTER, category.zoom))
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        hasPermission = hasLocationPermission(context)
        scope.launch { locate() }
    }

    fun requestLocate() {
        if (hasLocationPermission(context)) scope.launch { locate() }
        else permissionLauncher.launch(arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION,
        ))
    }

    LaunchedEffect(Unit) { requestLocate() }

    Scaffold(topBar = { TopAppBar(title = { Text("Nearby") }) }) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            GoogleMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = camera,
                properties = MapProperties(
                    isMyLocationEnabled = hasPermission,
                    mapStyleOptions = category.style,
                ),
                uiSettings = MapUiSettings(
                    myLocationButtonEnabled = false,   // our own button also re-detects
                    zoomControlsEnabled = false,
                    mapToolbarEnabled = false,
                ),
                contentPadding = PaddingValues(top = 64.dp, bottom = 120.dp),
                onMapClick = { selected = null },
                onPOIClick = { selected = it },
            )

            // Category chips
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            ) {
                NearbyCategory.entries.forEach { c ->
                    FilterChip(
                        selected = category == c,
                        onClick = {
                            if (category != c) {
                                category = c
                                selected = null
                                scope.launch { camera.animate(CameraUpdateFactory.zoomTo(c.zoom)) }
                            }
                        },
                        label = { Text(c.title, maxLines = 1) },
                        leadingIcon = { Icon(c.icon, contentDescription = null, Modifier.size(18.dp)) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                        ),
                    )
                }
            }

            // Locate me
            SmallFloatingActionButton(
                onClick = { requestLocate() },
                modifier = Modifier.align(Alignment.CenterEnd).padding(end = 12.dp),
                containerColor = MaterialTheme.colorScheme.surface,
            ) {
                if (locating) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                else Icon(Icons.Filled.MyLocation, contentDescription = "Use my current location",
                    tint = MaterialTheme.colorScheme.primary)
            }

            // Bottom: the tapped place, or a hint
            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(bottom = 12.dp)) {
                val poi = selected
                if (poi != null) {
                    PlaceCard(poi, category, distanceText(here, poi.latLng)) { selected = null }
                } else {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Surface(shape = CircleShape, tonalElevation = 3.dp, shadowElevation = 3.dp) {
                            Text(
                                notice ?: category.hint,
                                Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                fontSize = 14.sp,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaceCard(
    poi: PointOfInterest, category: NearbyCategory, distance: String?, onClose: () -> Unit,
) {
    val context = LocalContext.current
    // Google sometimes puts a second line (e.g. a branch or exit) after a newline.
    val lines = poi.name.split("\n")
    Card(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Surface(shape = CircleShape, color = category.tint, modifier = Modifier.size(40.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        // Google's business layer mixes shops with eateries, so don't claim a type.
                        Icon(Icons.Filled.Place, contentDescription = null, tint = Color.White)
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(lines.first(), fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                    Text(
                        (lines.drop(1) + listOfNotNull(distance)).joinToString(" · ")
                            .ifEmpty { "Nearby place" },
                        fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onClose) { Icon(Icons.Filled.Close, contentDescription = "Close") }
            }
            Button(
                onClick = {
                    val uri = Uri.parse(
                        "https://www.google.com/maps/dir/?api=1&travelmode=walking" +
                            "&destination=${poi.latLng.latitude},${poi.latLng.longitude}" +
                            "&destination_place_id=${Uri.encode(poi.placeId)}",
                    )
                    context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                },
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
            ) {
                Icon(Icons.AutoMirrored.Filled.DirectionsWalk, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Directions")
            }
        }
    }
}
