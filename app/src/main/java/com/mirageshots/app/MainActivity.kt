package com.mirageshots.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.mirageshots.app.ui.MirageShotsApp
import com.mirageshots.app.ui.theme.MirageShotsTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MirageShotsTheme {
                MirageShotsApp()
            }
        }
    }
}
