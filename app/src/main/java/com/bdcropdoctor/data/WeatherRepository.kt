package com.bdcropdoctor.data

import android.content.Context
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Calendar

data class WeatherSnapshot(
    val temperatureC: Int?,
    val humidity: Int?,
    val rainfallMm: Double?,
    val description: String,
    val descriptionBn: String,
    val isLive: Boolean,
    val fetchedAt: Long
)

data class SeasonInfo(
    val key: String,
    val nameEn: String,
    val nameBn: String,
    val adviceEn: String,
    val adviceBn: String,
    val month: Int = 1
) {
    fun localizedName(bengali: Boolean): String = if (bengali) nameBn else nameEn

    fun localizedAdvice(bengali: Boolean): String = if (bengali) adviceBn else adviceEn

    fun localizedMonth(bengali: Boolean): String {
        val english = MONTHS_EN[(month - 1).coerceIn(0, 11)]
        val bangla = MONTHS_BN[(month - 1).coerceIn(0, 11)]
        return if (bengali) bangla else english
    }

    companion object {
        private val MONTHS_EN = listOf(
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December"
        )
        private val MONTHS_BN = listOf(
            "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
            "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"
        )
    }
}

/**
 * Live weather via Open-Meteo (no API key) with a local cache and an offline
 * Bangladesh season calendar fallback. Coordinates default to Dhaka.
 */
class WeatherRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences("weather_cache", Context.MODE_PRIVATE)

    fun cached(): WeatherSnapshot? {
        val raw = prefs.getString(KEY_LAST, null) ?: return null
        return runCatching {
            val json = JSONObject(raw)
            WeatherSnapshot(
                temperatureC = json.optInt("temp", Int.MIN_VALUE).takeIf { it != Int.MIN_VALUE },
                humidity = json.optInt("humidity", Int.MIN_VALUE).takeIf { it != Int.MIN_VALUE },
                rainfallMm = if (json.has("rain")) json.getDouble("rain") else null,
                description = json.optString("desc"),
                descriptionBn = json.optString("descBn"),
                isLive = false,
                fetchedAt = json.optLong("at")
            )
        }.getOrNull()
    }

    fun fetch(latitude: Double = 23.8103, longitude: Double = 90.4125): WeatherSnapshot? {
        return runCatching {
            val url = URL(
                "https://api.open-meteo.com/v1/forecast?latitude=$latitude&longitude=$longitude" +
                    "&current=temperature_2m,relative_humidity_2m,precipitation,weather_code" +
                    "&timezone=Asia%2FDhaka"
            )
            val connection = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 5000
                readTimeout = 5000
                requestMethod = "GET"
            }
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            connection.disconnect()
            val current = JSONObject(body).getJSONObject("current")
            val temp = current.optDouble("temperature_2m", Double.NaN)
            val humidity = current.optDouble("relative_humidity_2m", Double.NaN)
            val rain = current.optDouble("precipitation", 0.0)
            val code = current.optInt("weather_code", -1)
            val (desc, descBn) = describe(code)
            val snapshot = WeatherSnapshot(
                temperatureC = temp.takeIf { !it.isNaN() }?.toInt(),
                humidity = humidity.takeIf { !it.isNaN() }?.toInt(),
                rainfallMm = rain,
                description = desc,
                descriptionBn = descBn,
                isLive = true,
                fetchedAt = System.currentTimeMillis()
            )
            prefs.edit().putString(
                KEY_LAST,
                JSONObject().apply {
                    put("temp", snapshot.temperatureC ?: JSONObject.NULL)
                    put("humidity", snapshot.humidity ?: JSONObject.NULL)
                    put("rain", snapshot.rainfallMm ?: 0.0)
                    put("desc", snapshot.description)
                    put("descBn", snapshot.descriptionBn)
                    put("at", snapshot.fetchedAt)
                }.toString()
            ).apply()
            snapshot
        }.getOrNull()
    }

    fun seasonForNow(): SeasonInfo {
        val month = Calendar.getInstance().get(Calendar.MONTH) + 1
        return when (month) {
            11, 12, 1, 2 -> SeasonInfo(
                key = "rabi",
                nameEn = "Rabi (Nov-Feb)",
                nameBn = "রবি (নভেম্বর-ফেব্রুয়ারি)",
                adviceEn = "Cool, dry season. Best for potato, tomato, chili, mustard, and boro rice nursery.",
                adviceBn = "শীতল ও শুষ্ক মৌসুম। আলু, টমেটো, মরিচ, সরিষা ও বোরো ধানের বীজতলার জন্য উপযুক্ত।",
                month = month
            )
            3, 4, 5, 6 -> SeasonInfo(
                key = "kharif1",
                nameEn = "Kharif-1 (Mar-Jun)",
                nameBn = "খরিফ-১ (মার্চ-জুন)",
                adviceEn = "Hot, pre-monsoon and early monsoon. Good for aus rice, jute, banana and summer vegetables; watch for heat stress and early rain.",
                adviceBn = "গরম, বর্ষা-পূর্ব ও বর্ষার শুরু। আউশ ধান, পাট, কলা ও গ্রীষ্মকালীন সবজির জন্য ভালো; তাপজনিত চাপ ও আগাম বৃষ্টিতে নজর রাখুন।",
                month = month
            )
            else -> SeasonInfo(
                key = "kharif2",
                nameEn = "Kharif-2 (Jul-Oct)",
                nameBn = "খরিফ-২ (জুলাই-অক্টোবর)",
                adviceEn = "Monsoon season. Aman rice and jute grow well; ensure drainage and watch fungal diseases.",
                adviceBn = "বর্ষা মৌসুম। আমন ধান ও পাট ভালো জন্মে; নিষ্কাশন নিশ্চিত করুন এবং ছত্রাক রোগে নজর রাখুন।",
                month = month
            )
        }
    }

    private fun describe(code: Int): Pair<String, String> = when (code) {
        0 -> "Clear sky" to "পরিষ্কার আকাশ"
        1, 2 -> "Partly cloudy" to "আংশিক মেঘলা"
        3 -> "Overcast" to "মেঘলা"
        45, 48 -> "Fog" to "কুয়াশা"
        51, 53, 55 -> "Drizzle" to "গুঁড়ি গুঁড়ি বৃষ্টি"
        61, 63, 65 -> "Rain" to "বৃষ্টি"
        66, 67 -> "Freezing rain" to "হিমশীতল বৃষ্টি"
        71, 73, 75 -> "Snow" to "তুষারপাত"
        80, 81, 82 -> "Rain showers" to "বৃষ্টির ঝাপটা"
        95, 96, 99 -> "Thunderstorm" to "বজ্রঝড়"
        else -> "Weather unavailable" to "আবহাওয়া পাওয়া যায়নি"
    }

    companion object {
        private const val KEY_LAST = "last_weather"
    }
}
