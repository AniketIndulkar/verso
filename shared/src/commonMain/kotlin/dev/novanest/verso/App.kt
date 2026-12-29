package dev.novanest.verso

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.novanest.verso.data.CaptureRepository
import dev.novanest.verso.ui.InboxScreen
import dev.novanest.verso.ui.VersoTheme

@Composable
fun App(
    repository: CaptureRepository,
    modifier: Modifier = Modifier,
    firebaseConfigured: Boolean = false,
    paired: Boolean = false,
    onPair: (() -> Unit)? = null,
    onPickPhoto: (() -> Unit)? = null,
    onScanDocument: (() -> Unit)? = null,
) {
    VersoTheme {
        InboxScreen(
            repository = repository,
            modifier = modifier,
            firebaseConfigured = firebaseConfigured,
            paired = paired,
            onPair = onPair,
            onPickPhoto = onPickPhoto,
            onScanDocument = onScanDocument,
        )
    }
}
