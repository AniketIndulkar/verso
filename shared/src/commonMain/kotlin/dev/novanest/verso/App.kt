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
) {
    VersoTheme {
        InboxScreen(repository = repository, modifier = modifier)
    }
}
