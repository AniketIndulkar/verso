package dev.novanest.verso.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class PairingUiState(
    val firebaseConfigured: Boolean,
    val paired: Boolean,
    val loading: Boolean = false,
    val code: String? = null,
    val expiresAt: Long? = null,
    val errorMessage: String? = null,
)

@Composable
fun PairingScreen(
    state: PairingUiState,
    onBack: () -> Unit,
    onCreateCode: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 16.dp),
        ) {
            TextButton(onClick = onBack) {
                Text("Back")
            }
            Text(
                "Pair a browser",
                style = MaterialTheme.typography.headlineLarge,
                modifier = Modifier.padding(top = 8.dp),
            )
            Text(
                "Pairing creates an anonymous account on this phone and syncs captured text. Captures are not end-to-end encrypted.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 12.dp),
            )
            Spacer(Modifier.height(24.dp))
            when {
                !state.firebaseConfigured -> {
                    Text(
                        "Local-only: pairing needs your own Firebase project.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                state.code != null -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            "Enter this code in the Chrome extension",
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            state.code,
                            style = MaterialTheme.typography.displayLarge.copy(
                                letterSpacing = 8.sp,
                            ),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 16.dp),
                        )
                        Text(
                            "The code expires in 10 minutes and works once.",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 12.dp),
                        )
                    }
                }
                else -> {
                    Text(
                        if (state.paired) {
                            "This phone is paired. You can show a new code for another browser."
                        } else {
                            "Show a code, then choose Pair with phone in the extension."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            state.errorMessage?.let { message ->
                Text(
                    message,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 16.dp),
                )
            }
            Spacer(Modifier.weight(1f))
            if (state.firebaseConfigured) {
                Button(
                    onClick = onCreateCode,
                    enabled = !state.loading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                ) {
                    Text(
                        when {
                            state.loading -> "Working…"
                            state.code != null -> "Show a new code"
                            else -> "Show pairing code"
                        },
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
