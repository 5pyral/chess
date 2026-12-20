package com.seamus.chess

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.seamus.chess.ui.ChessApp
import com.seamus.chess.ui.ChessTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        HolidayIcons.apply(this)
        enableEdgeToEdge()
        setContent {
            ChessTheme {
                ChessApp()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        HolidayIcons.apply(this)
    }
}
