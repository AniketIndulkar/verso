package dev.novanest.verso.pairing

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import dev.novanest.verso.VersoApp
import dev.novanest.verso.ui.PairingScreen
import dev.novanest.verso.ui.PairingUiState
import dev.novanest.verso.ui.VersoTheme
import kotlinx.coroutines.launch

class PairingActivity : ComponentActivity() {
    private val uiState = mutableStateOf(
        PairingUiState(
            firebaseConfigured = false,
            paired = false,
        ),
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = VersoApp.instance
        uiState.value = PairingUiState(
            firebaseConfigured = app.firebaseConfigured,
            paired = app.paired,
        )
        setContent {
            var state by uiState
            val scope = rememberCoroutineScope()
            VersoTheme {
                PairingScreen(
                    state = state,
                    onBack = { finish() },
                    onCreateCode = {
                        if (state.loading) return@PairingScreen
                        state = state.copy(loading = true, errorMessage = null)
                        scope.launch {
                            try {
                                val created = app.syncEngine.startPairing()
                                app.refreshPaired()
                                app.startCaptureSync()
                                state = state.copy(
                                    loading = false,
                                    paired = true,
                                    code = created.code,
                                    expiresAt = created.expiresAt,
                                )
                            } catch (error: Exception) {
                                state = state.copy(
                                    loading = false,
                                    errorMessage = error.message ?: "Could not create a pairing code",
                                )
                            }
                        }
                    },
                )
            }
        }
    }
}
