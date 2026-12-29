package dev.novanest.verso.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.novanest.verso.data.CaptureRepository
import dev.novanest.verso.domain.Capture
import dev.novanest.verso.domain.TextMetrics

@Composable
fun InboxScreen(
    repository: CaptureRepository,
    modifier: Modifier = Modifier,
    firebaseConfigured: Boolean = false,
    paired: Boolean = false,
    onPair: (() -> Unit)? = null,
    onPickPhoto: (() -> Unit)? = null,
    onScanDocument: (() -> Unit)? = null,
) {
    val captures by repository.observeCaptures().collectAsState(initial = emptyList())
    Surface(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Verso", style = MaterialTheme.typography.headlineLarge, modifier = Modifier.weight(1f))
                if (firebaseConfigured && onPair != null) {
                    TextButton(onClick = onPair) {
                        Text(if (paired) "Paired" else "Pair")
                    }
                }
            }
            Text(
                "Inbox",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
            )
            if (!firebaseConfigured) {
                Text(
                    "Local-only: pairing and tutor need your own Firebase project.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 12.dp),
                )
            } else if (!paired) {
                Text(
                    "Pair a browser to receive highlights from the Chrome extension.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 12.dp),
                )
            }
            if (onPickPhoto != null || onScanDocument != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (onPickPhoto != null) {
                        OutlinedButton(
                            onClick = onPickPhoto,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                        ) {
                            Text("Pick photo")
                        }
                    }
                    if (onScanDocument != null) {
                        OutlinedButton(
                            onClick = onScanDocument,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                        ) {
                            Text("Scan document")
                        }
                    }
                }
            }
            if (captures.isEmpty()) {
                Text(
                    "Saved captures will show up here. Select text in another app and choose Quiz me, share text or a screenshot into Verso, or pick a photo.",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 24.dp),
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(0.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                ) {
                    items(captures, key = { it.id }) { capture ->
                        InboxRow(capture)
                        HorizontalDivider()
                    }
                }
            }
        }
    }
}

@Composable
private fun InboxRow(capture: Capture) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 14.dp),
    ) {
        Text(
            capture.title?.takeIf { it.isNotBlank() } ?: previewTitle(capture.text),
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            capture.text.trim().replace('\n', ' '),
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 4.dp),
        )
        Text(
            metaLine(capture),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

private fun previewTitle(text: String): String {
    val firstLine = text.trim().lineSequence().firstOrNull().orEmpty()
    return if (firstLine.length <= 48) firstLine.ifBlank { "Untitled capture" }
    else firstLine.take(45).trimEnd() + "…"
}

private fun metaLine(capture: Capture): String {
    val words = TextMetrics.wordCount(capture.text)
    val source = capture.sourceType.name.lowercase().replace('_', ' ')
    return "$words words · $source · ${capture.state.name.lowercase()}"
}
