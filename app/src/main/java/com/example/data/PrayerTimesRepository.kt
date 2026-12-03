package com.example.data

import android.util.Log
import kotlinx.coroutines.flow.Flow
import java.util.Calendar

class PrayerTimesRepository(
    private val prayerTimeDao: PrayerTimeDao,
    private val prayerTimesApi: PrayerTimesApi
) {
    private val TAG = "PrayerTimesRepository"

    fun getPrayerTimesFlow(city: String, country: String, methodId: Int): Flow<List<PrayerTimeEntity>> {
        return prayerTimeDao.getPrayerTimesFlow(city, country, methodId)
    }

    suspend fun getPrayerTimeForDate(dateStr: String, city: String, country: String): PrayerTimeEntity? {
        return prayerTimeDao.getPrayerTimeForDate(dateStr, city, country)
    }

    suspend fun getPrayerTimeForDateOnly(dateStr: String): PrayerTimeEntity? {
        return prayerTimeDao.getPrayerTimeForDateOnly(dateStr)
    }

    /**
     * Refreshes the local database cache by fetching prayer times for the specified month and year.
     * Returns resolved city coordinates (latitude, longitude) when available for Qibla fallback.
     */
    suspend fun refreshPrayerTimes(
        year: Int,
        month: Int,
        city: String,
        country: String,
        methodId: Int
    ): Result<Pair<Double, Double>?> {
        if (methodId == 99) {
            return fetchIslamicFinderIndiaPrayerTimes(year, month, city, country)
        }
        return try {
            Log.d(TAG, "Fetching prayer times for $city, $country, $month/$year via method $methodId")
            val response = prayerTimesApi.getCalendarByCity(
                year = year,
                month = month,
                city = city,
                country = country,
                method = methodId
            )

            if (response.code == 200) {
                val firstMeta = response.data.firstOrNull()?.meta
                val resolvedCoords = firstMeta?.let { it.latitude to it.longitude }
                val entities = response.data.map { dayData ->
                    PrayerTimeEntity(
                        dateStr = dayData.date.gregorian.date, // DD-MM-YYYY
                        dateReadable = dayData.date.readable,
                        dayOfWeek = dayData.date.gregorian.weekday.en,
                        hijriDateStr = "${dayData.date.hijri.day} ${dayData.date.hijri.month.en} ${dayData.date.hijri.year}",
                        fajr = dayData.timings.fajr,
                        sunrise = dayData.timings.sunrise,
                        dhuhr = dayData.timings.dhuhr,
                        asr = dayData.timings.asr,
                        maghrib = dayData.timings.maghrib,
                        isha = dayData.timings.isha,
                        timestamp = dayData.date.timestamp.toLongOrNull() ?: (System.currentTimeMillis() / 1000),
                        city = city,
                        country = country,
                        methodId = methodId
                    )
                }

                if (entities.isNotEmpty()) {
                    prayerTimeDao.insertPrayerTimes(entities)
                    Log.d(TAG, "Successfully cached ${entities.size} prayer times.")
                    Result.success(resolvedCoords)
                } else {
                    Result.failure(Exception("No prayer data received in Aladhan API response"))
                }
            } else {
                Result.failure(Exception("API returned code ${response.code}: ${response.status}"))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to refresh prayer times", e)
            Result.failure(e)
        }
    }

    private suspend fun fetchIslamicFinderIndiaPrayerTimes(
        year: Int,
        month: Int,
        city: String,
        country: String
    ): Result<Pair<Double, Double>?> {
        return try {
            val urlString = "https://www.islamicfinder.org/world/india/1275339/mumbai-prayer-times/"
            Log.d(TAG, "Fetching Islamic Finder India prayer times from $urlString")
            val html = fetchHtml(urlString)

            if (html.isEmpty()) {
                return Result.failure(Exception("Failed to fetch web page from Islamic Finder India"))
            }

            val entities = parseIslamicFinderHtml(html, year, month, city, country)

            if (entities.isNotEmpty()) {
                prayerTimeDao.insertPrayerTimes(entities)
                Log.d(TAG, "Successfully cached ${entities.size} Islamic Finder prayer times for Mumbai.")
                // Mumbai coordinates for Islamic Finder India option
                Result.success(19.0760 to 72.8777)
            } else {
                Result.failure(Exception("Could not parse prayer times from Islamic Finder"))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching from Islamic Finder India", e)
            Result.failure(e)
        }
    }

    private fun fetchHtml(urlString: String): String {
        return try {
            val conn = java.net.URL(urlString).openConnection() as java.net.HttpURLConnection
            conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")
            conn.setRequestProperty("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
            conn.connectTimeout = 15000
            conn.readTimeout = 15000
            conn.instanceFollowRedirects = true
            if (conn.responseCode == 200) {
                conn.inputStream.bufferedReader().use { it.readText() }
            } else ""
        } catch (e: Exception) {
            ""
        }
    }

    private fun parseIslamicFinderHtml(
        html: String,
        targetYear: Int,
        targetMonth: Int,
        city: String,
        country: String
    ): List<PrayerTimeEntity> {
        val entities = mutableListOf<PrayerTimeEntity>()

        // Hijri month name extraction
        val monthPattern = java.util.regex.Pattern.compile(
            "<th[^>]*>([A-Za-z]+)</th>\\s*<th[^>]*>([A-Za-z]+)</th>.*?<th[^>]*>Fajr</th>",
            java.util.regex.Pattern.DOTALL or java.util.regex.Pattern.CASE_INSENSITIVE
        )
        val monthMatcher = monthPattern.matcher(html)
        val hijriMonthName = if (monthMatcher.find()) monthMatcher.group(2) ?: "Safar" else "Safar"

        // Row pattern for monthly calendar table on Islamic Finder India Mumbai page:
        // <tr> <th class="th-date">01 <span>Sat</span></th> <th scope="row">17</th> <td class="d-none">Sat</td> <td>04:58 AM</td> <td>06:15 AM</td> ...
        val rowPattern = java.util.regex.Pattern.compile(
            "<tr[^>]*>\\s*<th[^>]*class=[\"']th-date[\"'][^>]*>(.*?)</th>\\s*<th[^>]*>(.*?)</th>.*?" +
            "<td[^>]*>(?:.*?)</td>\\s*" + // Skip <td class="d-none">Sat</td>
            "<td>(.*?)</td>\\s*" +        // Fajr
            "<td>(.*?)</td>\\s*" +        // Sunrise
            "<td>(.*?)</td>\\s*" +        // Dhuhr
            "<td>(.*?)</td>\\s*" +        // Asr
            "<td>(.*?)</td>\\s*" +        // Maghrib
            "<td>(.*?)</td>",             // Isha
            java.util.regex.Pattern.DOTALL or java.util.regex.Pattern.CASE_INSENSITIVE
        )
        val rowMatcher = rowPattern.matcher(html)

        val monthNameShort = arrayOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
        val currentMonthReadable = monthNameShort.getOrElse((targetMonth - 1).coerceIn(0, 11)) { "Aug" }

        while (rowMatcher.find()) {
            val thDateContent = rowMatcher.group(1) ?: ""
            val dayNumberMatch = java.util.regex.Pattern.compile("\\d+").matcher(thDateContent)
            if (!dayNumberMatch.find()) continue
            val dayNum = dayNumberMatch.group().toIntOrNull() ?: continue

            val dayNameMatcher = java.util.regex.Pattern.compile("<span>(.*?)</span>").matcher(thDateContent)
            val dayOfWeek = if (dayNameMatcher.find()) dayNameMatcher.group(1)?.trim() ?: "" else ""

            val hijriDay = rowMatcher.group(2)?.trim() ?: ""
            val fajrRaw = rowMatcher.group(3)?.trim() ?: ""
            val sunriseRaw = rowMatcher.group(4)?.trim() ?: ""
            val dhuhrRaw = rowMatcher.group(5)?.trim() ?: ""
            val asrRaw = rowMatcher.group(6)?.trim() ?: ""
            val maghribRaw = rowMatcher.group(7)?.trim() ?: ""
            val ishaRaw = rowMatcher.group(8)?.trim() ?: ""

            val fajr = parseTime24h(fajrRaw)
            val sunrise = parseTime24h(sunriseRaw)
            val dhuhr = parseTime24h(dhuhrRaw)
            val asr = parseTime24h(asrRaw)
            val maghrib = parseTime24h(maghribRaw)
            val isha = parseTime24h(ishaRaw)

            val dateStr = String.format(java.util.Locale.US, "%02d-%02d-%04d", dayNum, targetMonth, targetYear)
            val dateReadable = String.format(java.util.Locale.US, "%02d %s %04d", dayNum, currentMonthReadable, targetYear)
            val hijriDateStr = "$hijriDay $hijriMonthName 1448"

            val cal = Calendar.getInstance().apply {
                set(Calendar.YEAR, targetYear)
                set(Calendar.MONTH, targetMonth - 1)
                set(Calendar.DAY_OF_MONTH, dayNum)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }

            entities.add(
                PrayerTimeEntity(
                    dateStr = dateStr,
                    dateReadable = dateReadable,
                    dayOfWeek = dayOfWeek,
                    hijriDateStr = hijriDateStr,
                    fajr = fajr,
                    sunrise = sunrise,
                    dhuhr = dhuhr,
                    asr = asr,
                    maghrib = maghrib,
                    isha = isha,
                    timestamp = cal.timeInMillis / 1000,
                    city = city,
                    country = country,
                    methodId = 99
                )
            )
        }

        // Fallback tile parsing for today if table wasn't found
        if (entities.isEmpty()) {
            val fajr = parseTileTime(html, "faj")
            val sunrise = parseTileTime(html, "sunrise")
            val dhuhr = parseTileTime(html, "dhu")
            val asr = parseTileTime(html, "asr")
            val maghrib = parseTileTime(html, "maghrib")
            val isha = parseTileTime(html, "isha")

            if (fajr.isNotEmpty() && dhuhr.isNotEmpty()) {
                val cal = Calendar.getInstance()
                val todayDay = cal.get(Calendar.DAY_OF_MONTH)
                val todayMonth = cal.get(Calendar.MONTH) + 1
                val todayYear = cal.get(Calendar.YEAR)

                val monthStr = monthNameShort.getOrElse((todayMonth - 1).coerceIn(0, 11)) { "Aug" }
                val dateStr = String.format(java.util.Locale.US, "%02d-%02d-%04d", todayDay, todayMonth, todayYear)
                val dateReadable = String.format(java.util.Locale.US, "%02d %s %04d", todayDay, monthStr, todayYear)

                entities.add(
                    PrayerTimeEntity(
                        dateStr = dateStr,
                        dateReadable = dateReadable,
                        dayOfWeek = "",
                        hijriDateStr = "1448",
                        fajr = fajr,
                        sunrise = sunrise,
                        dhuhr = dhuhr,
                        asr = asr,
                        maghrib = maghrib,
                        isha = isha,
                        timestamp = cal.timeInMillis / 1000,
                        city = city,
                        country = country,
                        methodId = 99
                    )
                )
            }
        }

        return entities
    }

    private fun parseTileTime(html: String, prayerKey: String): String {
        val pattern = java.util.regex.Pattern.compile(
            "class=[\"']prayerTiles\\s+[^\"']*$prayerKey[^\"']*[\"'][^>]*>.*?<span[^>]*class=[\"']prayertime[^\"']*[\"'][^>]*>(.*?)</span>",
            java.util.regex.Pattern.DOTALL or java.util.regex.Pattern.CASE_INSENSITIVE
        )
        val matcher = pattern.matcher(html)
        if (matcher.find()) {
            val rawTime = matcher.group(1) ?: ""
            return parseTime24h(rawTime)
        }
        return ""
    }

    private fun parseTime24h(timeStr: String): String {
        val trimmed = timeStr.trim()
        val matcher = java.util.regex.Pattern.compile("(\\d{1,2}):(\\d{2})\\s*([AP]M)?", java.util.regex.Pattern.CASE_INSENSITIVE).matcher(trimmed)
        if (!matcher.find()) return trimmed
        var h = matcher.group(1)?.toIntOrNull() ?: return trimmed
        val m = matcher.group(2)?.toIntOrNull() ?: return trimmed
        val ampm = matcher.group(3)?.uppercase(java.util.Locale.US)

        if (ampm != null) {
            if (ampm == "PM" && h < 12) {
                h += 12
            } else if (ampm == "AM" && h == 12) {
                h = 0
            }
        }
        return String.format(java.util.Locale.US, "%02d:%02d", h, m)
    }
}
