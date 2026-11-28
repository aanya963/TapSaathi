package `in`.tapsaath

import android.os.Bundle
import android.content.Intent
import androidx.compose.runtime.*
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import `in`.tapsaath.ui.TapSaathApp

class MainActivity : ComponentActivity() {
    private var voiceRequest by mutableIntStateOf(0)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (intent?.action == "ASK_VOICE") voiceRequest++
        setContent { TapSaathApp(viewModel(), voiceRequest) }
    }
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.action == "ASK_VOICE") voiceRequest++
    }
}
