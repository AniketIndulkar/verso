package dev.novanest.verso

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dev.novanest.verso.pairing.PairingActivity

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val app = VersoApp.instance
            App(
                repository = app.captureRepository,
                firebaseConfigured = app.firebaseConfigured,
                paired = app.paired,
                onPair = {
                    startActivity(Intent(this, PairingActivity::class.java))
                },
            )
        }
    }

    override fun onResume() {
        super.onResume()
        VersoApp.instance.refreshPaired()
        VersoApp.instance.requestCaptureSync()
    }
}
