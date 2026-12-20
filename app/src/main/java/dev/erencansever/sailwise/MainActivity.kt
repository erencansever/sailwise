package dev.erencansever.sailwise

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dagger.hilt.android.AndroidEntryPoint
import dev.erencansever.sailwise.ui.SailwiseApp
import dev.erencansever.sailwise.ui.theme.SailwiseTheme

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SailwiseTheme {
                SailwiseApp()
            }
        }
    }
}
