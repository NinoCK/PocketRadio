package io.github.ninock.pocketradio

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import io.github.ninock.pocketradio.ui.PocketRadioTheme
import io.github.ninock.pocketradio.ui.RadioScreen
import io.github.ninock.pocketradio.ui.RadioViewModel

class MainActivity : ComponentActivity() {

    private val radio: RadioViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            PocketRadioTheme { RadioScreen(radio) }
        }
    }
}
