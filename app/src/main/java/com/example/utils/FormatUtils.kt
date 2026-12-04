package com.example.utils

import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

object FormatUtils {
    private val currencyFormat = DecimalFormat("#,##0.##")
    private val bdPhoneRegex = Regex("^(?:\\+?88)?01[3-9]\\d{8}$")

    fun formatMoney(amount: Double, symbol: String = "৳"): String {
        val safe = if (amount.isNaN() || amount.isInfinite()) 0.0 else amount
        return "$symbol ${currencyFormat.format(safe)}"
    }

    fun todayEpochDay(): Long {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        // Use local midnight adjusted by timezone offset so epochDay aligns with local calendar day
        val localMillis = cal.timeInMillis + cal.timeZone.getOffset(cal.timeInMillis)
        return TimeUnit.MILLISECONDS.toDays(localMillis)
    }

    fun epochDayFromMillis(millis: Long): Long {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val localMillis = cal.timeInMillis + cal.timeZone.getOffset(cal.timeInMillis)
        return TimeUnit.MILLISECONDS.toDays(localMillis)
    }

    fun millisFromEpochDay(epochDay: Long): Long {
        val utcMillis = TimeUnit.DAYS.toMillis(epochDay)
        val tz = Calendar.getInstance().timeZone
        val offset = tz.getOffset(utcMillis)
        return utcMillis - offset
    }

    fun formatDate(millis: Long): String {
        val sdf = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        return sdf.format(Date(millis))
    }

    fun formatEpochDay(epochDay: Long): String {
        return formatDate(millisFromEpochDay(epochDay))
    }

    fun formatFileDate(millis: Long = System.currentTimeMillis()): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date(millis))
    }

    fun formatTime(millis: Long): String {
        val sdf = SimpleDateFormat("hh:mm a", Locale.getDefault())
        return sdf.format(Date(millis))
    }

    fun formatDateTime(millis: Long): String {
        val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
        return sdf.format(Date(millis))
    }

    fun banglaTodayDate(): String {
        val cal = Calendar.getInstance()
        val monthsBn = arrayOf(
            "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
            "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"
        )
        val daysBn = mapOf(
            Calendar.SATURDAY to "শনিবার",
            Calendar.SUNDAY to "রবিবার",
            Calendar.MONDAY to "সোমবার",
            Calendar.TUESDAY to "মঙ্গলবার",
            Calendar.WEDNESDAY to "বুধবার",
            Calendar.THURSDAY to "বৃহস্পতিবার",
            Calendar.FRIDAY to "শুক্রবার"
        )
        val dayName = daysBn[cal.get(Calendar.DAY_OF_WEEK)] ?: ""
        val dayNum = toBanglaDigits(cal.get(Calendar.DAY_OF_MONTH).toString())
        val monthName = monthsBn[cal.get(Calendar.MONTH)]
        val yearNum = toBanglaDigits(cal.get(Calendar.YEAR).toString())
        return "$dayName, $dayNum $monthName $yearNum"
    }

    fun banglaGreeting(): String {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when (hour) {
            in 5..11 -> "শুভ সকাল"
            in 12..15 -> "শুভ দুপুর"
            in 16..18 -> "শুভ বিকাল"
            else -> "শুভ সন্ধ্যা"
        }
    }

    fun toBanglaDigits(input: String): String {
        val map = mapOf(
            '0' to '০', '1' to '১', '2' to '২', '3' to '৩', '4' to '৪',
            '5' to '৫', '6' to '৬', '7' to '৭', '8' to '৮', '9' to '৯'
        )
        return buildString(input.length) {
            for (ch in input) append(map[ch] ?: ch)
        }
    }

    fun isValidBdPhone(raw: String): Boolean {
        val cleaned = raw.trim().replace(" ", "").replace("-", "")
        return bdPhoneRegex.matches(cleaned)
    }

    fun normalizeBdPhone(raw: String): String {
        val cleaned = raw.trim().replace(" ", "").replace("-", "")
        return if (cleaned.startsWith("+88")) cleaned.removePrefix("+88")
        else if (cleaned.startsWith("880") && cleaned.length == 13) cleaned.removePrefix("88")
        else cleaned
    }
}
