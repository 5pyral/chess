package com.seamus.chess.ui

import androidx.annotation.DrawableRes
import com.seamus.chess.R

object Portraits {
    @DrawableRes
    fun bot(id: String?): Int = when (id) {
        "rookie" -> R.drawable.bot_rookie
        "seamus" -> R.drawable.bot_seamus
        "gotham" -> R.drawable.bot_gotham
        "master" -> R.drawable.bot_master
        "grandmaster" -> R.drawable.bot_grandmaster
        else -> R.drawable.bot_club
    }

    @DrawableRes
    fun coach(id: String?): Int = when (id) {
        "otto" -> R.drawable.coach_otto
        "sable" -> R.drawable.coach_sable
        "nia" -> R.drawable.coach_nia
        "bram" -> R.drawable.coach_bram
        "lumen" -> R.drawable.coach_lumen
        "seamus" -> R.drawable.coach_seamus
        "gotham" -> R.drawable.coach_gotham
        else -> R.drawable.coach_mira
    }
}
