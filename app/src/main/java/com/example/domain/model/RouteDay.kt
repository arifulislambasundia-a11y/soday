package com.example.domain.model

import java.util.Calendar

enum class RouteDay(
    val routeName: String,
    val banglaName: String,
    val sortOrder: Int,
    val calendarDayOfWeek: Int
) {
    SATURDAY("Saturday", "শনিবার", 1, Calendar.SATURDAY),
    SUNDAY("Sunday", "রবিবার", 2, Calendar.SUNDAY),
    MONDAY("Monday", "সোমবার", 3, Calendar.MONDAY),
    TUESDAY("Tuesday", "মঙ্গলবার", 4, Calendar.TUESDAY),
    WEDNESDAY("Wednesday", "বুধবার", 5, Calendar.WEDNESDAY),
    THURSDAY("Thursday", "বৃহস্পতিবার", 6, Calendar.THURSDAY);

    companion object {
        val ALL_ROUTES: List<RouteDay> = entries.sortedBy { it.sortOrder }

        fun fromName(name: String?): RouteDay {
            return entries.firstOrNull { it.routeName.equals(name, ignoreCase = true) } ?: SATURDAY
        }

        fun todayDefault(): RouteDay {
            val today = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
            return entries.firstOrNull { it.calendarDayOfWeek == today } ?: SATURDAY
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
