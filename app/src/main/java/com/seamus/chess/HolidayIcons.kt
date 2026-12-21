package com.seamus.chess

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.seamus.chess.data.HolidayCalendar
import com.seamus.chess.data.HolidayIcon
import java.time.LocalDate

object HolidayIcons {
    fun apply(context: Context, date: LocalDate = LocalDate.now()) {
        val chosen = HolidayCalendar.iconFor(date)
        HolidayIcon.entries.forEach { icon ->
            val state = if (icon == chosen) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            }
            context.packageManager.setComponentEnabledSetting(
                ComponentName(context, context.packageName + icon.alias),
                state,
                PackageManager.DONT_KILL_APP,
            )
        }
    }
}
