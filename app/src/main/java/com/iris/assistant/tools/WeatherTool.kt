package com.iris.assistant.tools

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.SystemClock
import androidx.core.content.ContextCompat
import com.iris.assistant.agent.Tool
import com.iris.assistant.agent.ToolResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * PLACEHOLDER FIXED: the original "weather" branch in CommandProcessor
 * just printed the device's raw GPS coordinates and never called a
 * weather service at all. This is a real fetch to Open-Meteo (free,
 * no API key, no account) using the device's last known location.
 */
class WeatherTool(private val context: Context) : Tool {
    override val name = "get_weather"
    override val description = "Get current weather using an approximate location (coordinates rounded before the request)"
    override val parameters = emptyList<com.iris.assistant.agent.ToolParameter>()
    override val requiredPermissions = listOf(Manifest.permission.ACCESS_COARSE_LOCATION)

    override suspend fun execute(params: Map<String, String>): ToolResult {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            return ToolResult.NeedsPermission(Manifest.permission.ACCESS_COARSE_LOCATION, "برای آب‌وهوا به موقعیت تقریبی نیاز دارم.")
        }

        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        @Suppress("MissingPermission")
        val loc = try {
            (if (hasFine) lm.getLastKnownLocation(LocationManager.GPS_PROVIDER) else null)
                ?: lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
        } catch (_: Exception) {
            null
        } ?: return ToolResult.Failure("موقعیت مکانی در دسترس نیست — GPS یا موقعیت مکانی رو روشن کن.")
        val ageNanos = SystemClock.elapsedRealtimeNanos() - loc.elapsedRealtimeNanos
        if (ageNanos < 0 || ageNanos > 2L * 60L * 60L * 1_000_000_000L) {
            return ToolResult.Failure("موقعیت ذخیره‌شده قدیمیه؛ چند لحظه بعد از روشن کردن موقعیت دوباره امتحان کن.")
        }

        return try {
            // Round to roughly kilometre-scale precision before sending coordinates to Open-Meteo.
            val coarseLat = kotlin.math.round(loc.latitude * 100.0) / 100.0
            val coarseLon = kotlin.math.round(loc.longitude * 100.0) / 100.0
            val result = withContext(Dispatchers.IO) { fetchWeather(coarseLat, coarseLon) }
            ToolResult.Success(result)
        } catch (e: Exception) {
            ToolResult.Failure("دریافت آب‌وهوا ناموفق بود: ${e.message}")
        }
    }

    private fun fetchWeather(lat: Double, lon: Double): String {
        val url = URL("https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m,weather_code&timezone=auto")
        val conn = url.openConnection() as HttpURLConnection
        conn.connectTimeout = 8000
        conn.readTimeout = 8000
        return try {
            val code = conn.responseCode
            if (code !in 200..299) throw IllegalStateException("سرویس هواشناسی پاسخ نداد (HTTP $code).")
            val text = conn.inputStream.bufferedReader().use { it.readText() }
            val current = JSONObject(text).getJSONObject("current")
            val temp = current.getDouble("temperature_2m")
            val weatherCode = current.getInt("weather_code")
            "$temp درجه، ${describeCode(weatherCode)}"
        } finally {
            conn.disconnect()
        }
    }

    private fun describeCode(code: Int): String = when (code) {
        0 -> "صاف و آفتابی"
        1, 2, 3 -> "نیمه‌ابری"
        45, 48 -> "مه‌آلود"
        51, 53, 55, 61, 63, 65 -> "بارونی"
        71, 73, 75, 85, 86 -> "برفی"
        80, 81, 82 -> "رگبار باران"
        95, 96, 99 -> "رعدوبرق و طوفان"
        else -> "نامشخص"
    }
}
