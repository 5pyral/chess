package com.seamus.chess.data

import java.time.LocalDate
import java.time.Month

enum class HolidayIcon(val alias: String, val label: String) {
    DEFAULT(".LauncherDefault", "Default"),
    NEW_YEAR(".LauncherNewYear", "New Year"),
    VALENTINE(".LauncherValentine", "Valentine"),
    PATRICK(".LauncherPatrick", "St. Patrick"),
    HALLOWEEN(".LauncherHalloween", "Halloween"),
    THANKSGIVING(".LauncherThanksgiving", "Thanksgiving"),
    CHRISTMAS(".LauncherChristmas", "Christmas"),
}

object HolidayCalendar {
    fun iconFor(date: LocalDate): HolidayIcon {
        if (date.month == Month.DECEMBER) return HolidayIcon.CHRISTMAS
        if (date.month == Month.JANUARY && date.dayOfMonth == 1) return HolidayIcon.NEW_YEAR
        if (date.month == Month.FEBRUARY && date.dayOfMonth == 14) return HolidayIcon.VALENTINE
        if (date.month == Month.MARCH && date.dayOfMonth == 17) return HolidayIcon.PATRICK
        if (date.month == Month.OCTOBER) return HolidayIcon.HALLOWEEN
        if (date.month == Month.NOVEMBER && isThanksgivingWeek(date)) return HolidayIcon.THANKSGIVING
        return HolidayIcon.DEFAULT
    }

    private fun isThanksgivingWeek(date: LocalDate): Boolean {
        val thanksgiving = thanksgiving(date.year)
        return !date.isBefore(thanksgiving.minusDays(3)) && !date.isAfter(thanksgiving)
    }

    fun thanksgiving(year: Int): LocalDate {
        var day = LocalDate.of(year, Month.NOVEMBER, 1)
        while (day.dayOfWeek.value != 4) day = day.plusDays(1)
        return day.plusWeeks(3)
    }
}
