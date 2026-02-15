@file:OptIn(ExperimentalProjectedApi::class)

package com.example.aiglass_androidxr_tutorial.feature.phone

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.xr.projected.experimental.ExperimentalProjectedApi
import com.example.aiglass_androidxr_tutorial.core.ui.theme.AiglassandroidxrtutorialTheme
import com.example.aiglass_androidxr_tutorial.feature.phone.ui.ConnectionScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AiglassandroidxrtutorialTheme {
                ConnectionScreen()
            }
        }
    }
}
