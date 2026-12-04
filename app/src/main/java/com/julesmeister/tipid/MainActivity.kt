package com.julesmeister.tipid

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import com.julesmeister.tipid.feature.cooking.CookingModeHost
import com.julesmeister.tipid.ui.theme.TipidTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()

        setContent {
            TipidTheme {
                Box(modifier = Modifier.fillMaxSize()) {
                    TipidApp()
                    CookingModeHost()
                }
            }
        }
    }
}
