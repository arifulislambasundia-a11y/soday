package com.example.domain.model

import java.util.Calendar

enum class RouteDay(
    val routeName: String,
    val banglaName: String,
    val routeNumber: String,
    val sortOrder: Int,
    val calendarDayOfWeek: Int
) {
    SATURDAY("Saturday", "শনিবার", "Route 01", 1, Calendar.SATURDAY),
    SUNDAY("Sunday", "রবিবার", "Route 02", 2, Calendar.SUNDAY),
    MONDAY("Monday", "সোমবার", "Route 03", 3, Calendar.MONDAY),
    TUESDAY("Tuesday", "মঙ্গলবার", "Route 04", 4, Calendar.TUESDAY),
    WEDNESDAY("Wednesday", "বুধবার", "Route 05", 5, Calendar.WEDNESDAY),
    THURSDAY("Thursday", "বৃহস্পতিবার", "Route 06", 6, Calendar.THURSDAY);

    companion object {
        val ALL_ROUTES: List<RouteDay> = entries.sortedBy { it.sortOrder }

        fun fromName(name: String?): RouteDay {
            return entries.firstOrNull { it.routeName.equals(name, ignoreCase = true) } ?: SATURDAY
        }

        fun fromNameOrNull(name: String?): RouteDay? {
            if (name.isNullOrBlank()) return null
            return entries.firstOrNull { it.routeName.equals(name, ignoreCase = true) }
        }

        fun forDayOfWeek(dayOfWeek: Int): RouteDay? {
            return entries.firstOrNull { it.calendarDayOfWeek == dayOfWeek }
        }

        fun todayScheduledOrNull(): RouteDay? {
            val today = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
            return forDayOfWeek(today)
        }

        fun todayDefault(): RouteDay {
            return todayScheduledOrNull() ?: SATURDAY
        }
    }
}

enum class ThemeMode(val labelBn: String) {
    SYSTEM("সিস্টেম ডিফল্ট"),
    LIGHT("লাইট মোড"),
    DARK("ডার্ক মোড");

    companion object {
        fun fromString(value: String?): ThemeMode =
            entries.firstOrNull { it.name == value } ?: SYSTEM
    }
}

enum class QuoteDisplayMode(val labelBn: String) {
    SEQUENTIAL("ক্রমানুসারে (Sequential)"),
    RANDOM("র‍্যান্ডম (Random)");

    companion object {
        fun fromString(value: String?): QuoteDisplayMode =
            entries.firstOrNull { it.name == value } ?: SEQUENTIAL
    }
}
