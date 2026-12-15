package dev.novanest.verso.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.novanest.verso.domain.PassagePicker
import dev.novanest.verso.domain.TextMetrics

data class CaptureSheetState(
    val fullText: String,
    val title: String? = null,
    val url: String? = null,
    val loading: Boolean = false,
    val errorMessage: String? = null,
)

@Composable
fun CaptureSheetContent(
    state: CaptureSheetState,
    onSaveForLater: (excerpt: String, sectionIdx: Int) -> Unit,
    onDismiss: () -> Unit,
    saving: Boolean = false,
    modifier: Modifier = Modifier,
) {
    var sections by remember(state.fullText) {
        mutableStateOf(PassagePicker.pick(state.fullText))
    }
    val excerpt = sections.selected
    val words = TextMetrics.wordCount(excerpt)
    val tooShort = words in 1 until TextMetrics.MIN_USEFUL_WORDS

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.35f))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                .background(MaterialTheme.colorScheme.surface)
                .clickable(enabled = false, onClick = {})
                .padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            Text("Capture", style = MaterialTheme.typography.titleLarge)
            state.title?.takeIf { it.isNotBlank() }?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            if (state.loading) {
                Text(
                    "Extracting article…",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 16.dp, bottom = 24.dp),
                )
            } else if (state.errorMessage != null) {
                Text(
                    state.errorMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = 16.dp, bottom = 24.dp),
                )
            } else {
                if (tooShort) {
                    Text(
                        "Select a bit more",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
                Text(
                    "$words words" + if (sections.total > 1) {
                        " · section ${sections.selectedIndex + 1} of ${sections.total}"
                    } else {
                        ""
                    },
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(top = 8.dp, bottom = 8.dp),
                )
                Text(
                    excerpt,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 220.dp)
                        .verticalScroll(rememberScrollState()),
                )
                if (sections.total > 1) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(
                            onClick = { sections = sections.previous() },
                            enabled = sections.hasPrevious,
                        ) { Text("Previous") }
                        TextButton(
                            onClick = { sections = sections.next() },
                            enabled = sections.hasNext,
                        ) { Text("Next") }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Button(
                onClick = {},
                enabled = false,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Quiz now (coming soon)")
            }
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    onSaveForLater(excerpt, sections.selectedIndex)
                },
                enabled = !state.loading && state.errorMessage == null && excerpt.isNotBlank() && !saving,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (saving) "Saving…" else "Save for later")
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = {},
                enabled = false,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Call tutor (coming soon)")
            }
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(top = 4.dp),
            ) {
                Text("Dismiss")
            }
        }
    }
}
