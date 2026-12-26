package com.nuvio.tv.core.nuvioc

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * [fork] round 90 PROFILE_WEATHER_90: the profile screen's weather line. Open-Meteo (free, no key): the city is
 * geocoded once and kept, the reading is cached on this TV for 30 minutes and shown while under 6 hours old.
 * Settings live on this TV (the profile screen shows before a profile is chosen).
 */
object NuvioCWeather90 {
    private const val FILE = "nuvio_c_weather"
    private const val TIMEOUT_MS = 6_000

    data class Reading(val city: String, val celsius: Double, val code: Int, val isDay: Boolean, val at: Long)

    private val _reading = MutableStateFlow<Reading?>(null)
    val reading: StateFlow<Reading?> = _reading.asStateFlow()
    private val lock = Mutex()

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun enabled(context: Context): Boolean = prefs(context).getBoolean("on", true)
    fun setEnabled(context: Context, on: Boolean) = prefs(context).edit { putBoolean("on", on) }
    fun fahrenheit(context: Context): Boolean = prefs(context).getBoolean("fahrenheit", false)
    fun setFahrenheit(context: Context, on: Boolean) = prefs(context).edit { putBoolean("fahrenheit", on) }
    /** Weather city typed in Settings; blank = the Calendar time zone's city. */
    fun cityOverride(context: Context): String = prefs(context).getString("city", "").orEmpty()
    fun setCityOverride(context: Context, city: String) {
        prefs(context).edit { putString("city", city.trim()) }
        _reading.value = null
    }

    private fun saved(context: Context): Reading? {
        val p = prefs(context)
        val city = p.getString("r_city", null) ?: return null
        return Reading(city, p.getFloat("r_c", 0f).toDouble(), p.getInt("r_code", 3), p.getBoolean("r_day", true), p.getLong("r_at", 0L))
    }

    private fun save(context: Context, r: Reading) = prefs(context).edit {
        putString("r_city", r.city); putFloat("r_c", r.celsius.toFloat()); putInt("r_code", r.code)
        putBoolean("r_day", r.isDay); putLong("r_at", r.at)
    }

    /** Shows the saved reading for [zoneId]'s city at once, then asks Open-Meteo when it is over 30 minutes old. */
    suspend fun refresh(context: Context, zoneId: String?) = lock.withLock {
        if (!enabled(context)) { _reading.value = null; return@withLock }
        val city = NuvioCRound90Rules.weatherCity(cityOverride(context), zoneId) ?: run { _reading.value = null; return@withLock }
        val now = System.currentTimeMillis()
        val old = saved(context)?.takeIf { it.city.equals(city, ignoreCase = true) }
        if (old != null && NuvioCRound90Rules.weatherShowable(old.at, now)) _reading.value = old
        else if (_reading.value?.city?.equals(city, ignoreCase = true) != true) _reading.value = null
        if (old != null && !NuvioCRound90Rules.weatherNeedsRefresh(old.at, now)) return@withLock
        val fresh = withContext(Dispatchers.IO) { runCatching { fetch(context, city) }.getOrNull() } ?: return@withLock
        save(context, fresh)
        _reading.value = fresh
    }

    private fun get(url: String): JSONObject {
        val c = URL(url).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = TIMEOUT_MS
            c.readTimeout = TIMEOUT_MS
            c.setRequestProperty("User-Agent", "NuvioC")
            if (c.responseCode !in 200..299) error("HTTP ${c.responseCode}")
            return JSONObject(c.inputStream.bufferedReader().use { it.readText() })
        } finally {
            c.disconnect()
        }
    }

    /** City to place, kept per city name so it is looked up once. */
    private fun place(context: Context, city: String): Pair<Double, Double>? {
        val p = prefs(context)
        val key = "geo_" + city.lowercase()
        p.getString(key, null)?.split(',')?.let { parts ->
            val lat = parts.getOrNull(0)?.toDoubleOrNull(); val lon = parts.getOrNull(1)?.toDoubleOrNull()
            if (lat != null && lon != null) return lat to lon
        }
        val q = URLEncoder.encode(city, "UTF-8")
        val hit = get("https://geocoding-api.open-meteo.com/v1/search?name=$q&count=1&language=en&format=json")
            .optJSONArray("results")?.optJSONObject(0) ?: return null
        val lat = hit.optDouble("latitude", Double.NaN); val lon = hit.optDouble("longitude", Double.NaN)
        if (lat.isNaN() || lon.isNaN()) return null
        p.edit { putString(key, "$lat,$lon") }
        return lat to lon
    }

    /** [fork] round 119: whether it really rains today (10 mm or more: Lagos has a drizzle in the forecast on most dry days). One request a day. */
    suspend fun rainToday(context: Context): Boolean = withContext(Dispatchers.IO) {
        if (!enabled(context)) return@withContext false
        val today = java.time.LocalDate.now().toString()
        val p = prefs(context)
        if (p.getString("rain_day", null) == today) return@withContext p.getBoolean("rain", false)
        val city = cityOverride(context).ifBlank { p.getString("r_city", null).orEmpty() }.ifBlank { return@withContext false }
        val rain = runCatching {
            val (lat, lon) = place(context, city) ?: return@runCatching false
            val mm = get("https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&daily=precipitation_sum&forecast_days=1&timezone=auto")
                .optJSONObject("daily")?.optJSONArray("precipitation_sum")?.optDouble(0, 0.0) ?: 0.0
            mm >= RAIN_MM
        }.getOrDefault(false)
        p.edit { putString("rain_day", today); putBoolean("rain", rain) }
        rain
    }
    private const val RAIN_MM = 10.0

    /** [fork] round 124: the same for tomorrow, for a Concierge page made a day ahead. Asked when that page is made, not kept. */
    suspend fun rainTomorrow(context: Context): Boolean = withContext(Dispatchers.IO) {
        if (!enabled(context)) return@withContext false
        val city = cityOverride(context).ifBlank { prefs(context).getString("r_city", null).orEmpty() }.ifBlank { return@withContext false }
        runCatching {
            val (lat, lon) = place(context, city) ?: return@runCatching false
            val mm = get("https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&daily=precipitation_sum&forecast_days=2&timezone=auto")
                .optJSONObject("daily")?.optJSONArray("precipitation_sum")?.optDouble(1, 0.0) ?: 0.0
            mm >= RAIN_MM
        }.getOrDefault(false)
    }

    private fun fetch(context: Context, city: String): Reading? {
        val (lat, lon) = place(context, city) ?: return null
        val cur = get("https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m,weather_code,is_day&timezone=auto")
            .optJSONObject("current") ?: return null
        val t = cur.optDouble("temperature_2m", Double.NaN)
        if (t.isNaN()) return null
        return Reading(city, t, cur.optInt("weather_code", 3), cur.optInt("is_day", 1) == 1, System.currentTimeMillis())
    }
}
