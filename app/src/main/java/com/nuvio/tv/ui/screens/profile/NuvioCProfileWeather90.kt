package com.nuvio.tv.ui.screens.profile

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
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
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
import kotlin.math.roundToInt

// [fork] round 90 PROFILE_WEATHER_90 (owner's W2, canvas "Nuvio C: Carousel C2 and parental guide"): the weather on the
// "Choose a profile" row, its right edge on the clock's text (clock pill: 28 dp from the edge + 14 dp padding).

@EntryPoint
@InstallIn(SingletonComponent::class)
interface NuvioCWeatherEntryPoint {
    fun calendarSettings(): CalendarSettingsDataStore
}

/** Centre line of the "Choose a profile" text in root pixels, set by the greeting; the weather sits on it. */
internal val nuvioCProfileRowCenter90 = mutableStateOf<Float?>(null)

private val CLOCK_TEXT_END = 28.dp + 14.dp

@Composable
internal fun NuvioCProfileWeather90() {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        val ep = EntryPointAccessors.fromApplication(context.applicationContext, NuvioCWeatherEntryPoint::class.java)
        // the Calendar's zone for the profile last used on this TV, else the box's own
        val zone = runCatching { ep.calendarSettings().current().zoneOverride }.getOrNull()
            ?: java.util.TimeZone.getDefault().id
        NuvioCWeather90.refresh(context, zone)
    }
    val reading by NuvioCWeather90.reading.collectAsState()
    val center by nuvioCProfileRowCenter90
    val r = reading ?: return
    val y = center ?: return
    // a late answer fades in like the clock instead of popping in
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val fade by androidx.compose.animation.core.animateFloatAsState(if (shown) 1f else 0f, androidx.compose.animation.core.tween(300), label = "weather")
    val sky = NuvioCRound90Rules.sky(r.code)
    val color = Color.White.copy(alpha = 0.78f)
    Row(
        modifier = Modifier
            .graphicsLayer { alpha = fade }
            .padding(end = CLOCK_TEXT_END)
            .layout { measurable, constraints ->
                val p = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
                layout(p.width, p.height) { p.place(0, (y - p.height / 2f).roundToInt().coerceAtLeast(0)) }
            },
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(imageVector = skyIcon(sky, r.isDay), contentDescription = null, tint = color, modifier = Modifier.size(15.dp))
        Text(
            text = NuvioCRound90Rules.temperature(r.celsius, NuvioCWeather90.fahrenheit(context)) + NuvioCRound90Rules.DOT + stringResource(skyName(sky)),
            style = TextStyle(
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = color,
                shadow = Shadow(Color.Black.copy(alpha = 0.6f), blurRadius = 6f)
            ),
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
