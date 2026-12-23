package com.nuvio.tv.ui.screens.profile

import androidx.compose.foundation.background
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.tv.material3.MaterialTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AcUnit
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Thunderstorm
import androidx.compose.material.icons.outlined.Umbrella
import androidx.compose.material.icons.outlined.WbCloudy
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.core.calendar.CalendarSettingsDataStore
import com.nuvio.tv.core.nuvioc.NuvioCRound90Rules
import com.nuvio.tv.core.nuvioc.NuvioCRound90Rules.Sky
import com.nuvio.tv.core.nuvioc.NuvioCWeather90
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

// [fork] round 90 PROFILE_WEATHER_90; round 92 (2026-12-18, owner's W1, canvas "Nuvio C: Carousel C2 and parental guide"):
// a pill just left of the clock in the clock's own look (app font, 15 sp semibold, 45% black backing, chip shape), so it
// reads on any backdrop. Temperature only; the sky shows as the icon. The W2 line on the "Choose a profile" row is gone.

@EntryPoint
@InstallIn(SingletonComponent::class)
interface NuvioCWeatherEntryPoint {
    fun calendarSettings(): CalendarSettingsDataStore
}

/** Centre line of the "Choose a profile" text in root pixels, set by the greeting (was used by the W2 line). */
internal val nuvioCProfileRowCenter90 = mutableStateOf<Float?>(null)

/** Gap between the weather pill and the clock pill. */
private val PILL_GAP = 8.dp

/** The last reading, brought up to date once per visit; null until there is one. */
@Composable
private fun reading90(): NuvioCWeather90.Reading? {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        val ep = EntryPointAccessors.fromApplication(context.applicationContext, NuvioCWeatherEntryPoint::class.java)
        // the Calendar's zone for the profile last used on this TV, else the box's own
        val zone = runCatching { ep.calendarSettings().current().zoneOverride }.getOrNull()
            ?: java.util.TimeZone.getDefault().id
        NuvioCWeather90.refresh(context, zone)
    }
    val reading by NuvioCWeather90.reading.collectAsState()
    return reading
}

/** [fork] round 114 PROFILE_BIG_114: the greeting, and under it the day and the weather (or [under], in Manage profiles). */
@Composable
internal fun NuvioCProfileHeading114(title: String, under: String?) {
    val white = com.nuvio.tv.ui.theme.NuvioTheme.colors.TextPrimary
    val soft = Color(0xFFD3D6DC)
    val style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.5.sp, lineHeight = 20.sp, fontWeight = FontWeight.Normal)
    androidx.compose.foundation.layout.Column(Modifier.padding(start = 4.dp, bottom = 4.dp)) {
        Text(title, style = MaterialTheme.typography.headlineMedium.copy(fontSize = 30.sp, lineHeight = 37.sp, fontWeight = FontWeight.SemiBold), color = white, maxLines = 1)
        Row(Modifier.padding(top = 3.dp), horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
            if (under != null) { Text(under, style = style, color = soft, maxLines = 1); return@Row }
            val today = remember { java.time.LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("EEEE d MMMM", java.util.Locale.getDefault())) }
            Text(today, style = style, color = soft, maxLines = 1)
            val r = reading90() ?: return@Row
            var shown by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) { shown = true }
            val fade by androidx.compose.animation.core.animateFloatAsState(if (shown) 1f else 0f, androidx.compose.animation.core.tween(300), label = "weather")
            val sky = NuvioCRound90Rules.sky(r.code)
            Row(Modifier.graphicsLayer { alpha = fade }, horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("\u00B7", style = style, color = soft)
                Icon(skyIcon(sky, r.isDay), contentDescription = null, tint = if (sky == Sky.CLEAR) Color(0xFFFFD36B) else soft, modifier = Modifier.size(15.dp))
                Text(stringResource(skyNow(sky), NuvioCRound90Rules.temperature(r.celsius, NuvioCWeather90.fahrenheit(LocalContext.current))), style = style, color = soft, maxLines = 1)
            }
        }
    }
}

private fun skyNow(sky: Sky): Int = when (sky) {
    Sky.CLEAR -> R.string.nuvio_c_now_clear
    Sky.PARTLY -> R.string.nuvio_c_now_partly
    Sky.CLOUDY -> R.string.nuvio_c_now_cloudy
    Sky.FOG -> R.string.nuvio_c_now_fog
    Sky.DRIZZLE -> R.string.nuvio_c_now_drizzle
    Sky.RAIN -> R.string.nuvio_c_now_rain
    Sky.SNOW -> R.string.nuvio_c_now_snow
    Sky.STORM -> R.string.nuvio_c_now_storm
}

@Composable
internal fun NuvioCProfileWeather90() {
    val context = LocalContext.current
    val r = reading90() ?: return
    // a late answer fades in like the clock instead of popping in
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val fade by androidx.compose.animation.core.animateFloatAsState(if (shown) 1f else 0f, androidx.compose.animation.core.tween(300), label = "weather")
    val sky = NuvioCRound90Rules.sky(r.code)
    val skyText = stringResource(skyName(sky))
    val temp = NuvioCRound90Rules.temperature(r.celsius, NuvioCWeather90.fahrenheit(context))
    val color = Color.White.copy(alpha = 0.95f)
    Row(
        modifier = Modifier
            .graphicsLayer { alpha = fade }
            // same top as the clock pill; the clock keeps its own 28 dp end padding
            .padding(top = 20.dp, end = PILL_GAP)
            .background(Color.Black.copy(alpha = 0.45f), com.nuvio.tv.ui.theme.NuvioShapes.tokens.chip)
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .semantics(mergeDescendants = true) { contentDescription = temp + NuvioCRound90Rules.DOT + skyText },
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(imageVector = skyIcon(sky, r.isDay), contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
        Text(
            text = temp,
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
            color = color,
            maxLines = 1
        )
    }
}

private fun skyIcon(sky: Sky, day: Boolean): ImageVector = when (sky) {
    Sky.CLEAR -> if (day) Icons.Outlined.WbSunny else Icons.Outlined.NightsStay
    Sky.PARTLY -> if (day) Icons.Outlined.WbCloudy else Icons.Outlined.NightsStay
    Sky.CLOUDY, Sky.FOG -> Icons.Outlined.Cloud
    Sky.DRIZZLE, Sky.RAIN -> Icons.Outlined.Umbrella
    Sky.SNOW -> Icons.Outlined.AcUnit
    Sky.STORM -> Icons.Outlined.Thunderstorm
}

private fun skyName(sky: Sky): Int = when (sky) {
    Sky.CLEAR -> R.string.nuvio_c_sky_clear
    Sky.PARTLY -> R.string.nuvio_c_sky_partly
    Sky.CLOUDY -> R.string.nuvio_c_sky_cloudy
    Sky.FOG -> R.string.nuvio_c_sky_fog
    Sky.DRIZZLE -> R.string.nuvio_c_sky_drizzle
    Sky.RAIN -> R.string.nuvio_c_sky_rain
    Sky.SNOW -> R.string.nuvio_c_sky_snow
    Sky.STORM -> R.string.nuvio_c_sky_storm
}
