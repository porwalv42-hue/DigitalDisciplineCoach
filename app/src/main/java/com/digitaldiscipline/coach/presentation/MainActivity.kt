package com.digitaldiscipline.coach.presentation

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import com.digitaldiscipline.coach.presentation.feature.foundation.FoundationRoute
import dagger.hilt.android.AndroidEntryPoint

/**
 * Single-activity host for Jetpack Compose UI.
 *
 * Prompt 02 will replace the default [MaterialTheme] wrapper and [FoundationRoute]
 * with the custom calm Light/Dark app theme and Compose Navigation graph.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme {
                FoundationRoute()
            }
        }
    }
}
