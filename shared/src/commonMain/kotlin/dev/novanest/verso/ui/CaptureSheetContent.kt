package dev.novanest.verso.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.novanest.verso.domain.AiSource
import dev.novanest.verso.domain.PassagePicker
import dev.novanest.verso.domain.TextMetrics

data class CaptureSheetState(
    val fullText: String,
    val title: String? = null,
    val url: String? = null,
    val loading: Boolean = false,
    val loadingMessage: String = "Preparing capture…",
    val errorMessage: String? = null,
)

@Composable
fun CaptureSheetContent(
    state: CaptureSheetState,
    onSaveForLater: (excerpt: String, sectionIdx: Int) -> Unit,
    onDismiss: () -> Unit,
    onQuizNow: (excerpt: String, sectionIdx: Int) -> Unit = { _, _ -> },
    onCallTutor: (excerpt: String, sectionIdx: Int) -> Unit = { _, _ -> },
    onExcerptChanged: (excerpt: String) -> Unit = {},
    prefetch: PrefetchState = PrefetchState.Idle,
    firebaseConfigured: Boolean = false,
    consentRemembered: Boolean = false,
    onRememberConsent: () -> Unit = {},
    saving: Boolean = false,
    modifier: Modifier = Modifier,
) {
    var sections by remember(state.fullText) {
        mutableStateOf(PassagePicker.pick(state.fullText))
    }
    val excerpt = sections.selected
    val words = TextMetrics.wordCount(excerpt)
    val tooShort = words in 1 until TextMetrics.MIN_USEFUL_WORDS
    val quizReady = prefetch is PrefetchState.Ready && !tooShort
    val callReady = firebaseConfigured &&
        !state.loading &&
        state.errorMessage == null &&
        excerpt.isNotBlank() &&
        !tooShort &&
        !saving
    var showConsent by remember { mutableStateOf(false) }

    LaunchedEffect(state.fullText, sections.selectedIndex, state.loading, state.errorMessage) {
        if (!state.loading && state.errorMessage == null && excerpt.isNotBlank()) {
            onExcerptChanged(excerpt)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.55f))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                .background(MaterialTheme.colorScheme.surface)
                .clickable(enabled = false, onClick = {})
                .padding(horizontal = 24.dp, vertical = 16.dp),
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(bottom = 12.dp)
                    .height(4.dp)
                    .fillMaxWidth(0.12f)
                    .clip(RoundedCornerShape(2.dp))
                    .background(MaterialTheme.colorScheme.outlineVariant),
            )
            Text("Verso", style = MaterialTheme.typography.titleLarge)
            state.title?.takeIf { it.isNotBlank() }?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            if (state.loading) {
                Text(
                    state.loadingMessage,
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
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                    Text(
                        "Verso needs about ${TextMetrics.MIN_USEFUL_WORDS} words to ask good questions.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                Text(
                    "You selected · $words words" + if (sections.total > 1) {
                        " · section ${sections.selectedIndex + 1} of ${sections.total}"
                    } else {
                        ""
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp, bottom = 8.dp),
                )
                Text(
                    excerpt,
                    style = MaterialTheme.typography.bodyLarge,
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
                            onClick = {
                                sections = sections.previous()
                                onExcerptChanged(sections.selected)
                            },
                            enabled = sections.hasPrevious,
                        ) { Text("Previous") }
                        TextButton(
                            onClick = {
                                sections = sections.next()
                                onExcerptChanged(sections.selected)
                            },
                            enabled = sections.hasNext,
                        ) { Text("Next") }
                    }
                }
                PrefetchStatusRow(prefetch = prefetch)
            }

            Spacer(Modifier.height(16.dp))
            Button(
                onClick = { onQuizNow(excerpt, sections.selectedIndex) },
                enabled = quizReady && !saving,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Quiz now")
                    Text(
                        when (prefetch) {
                            is PrefetchState.Ready -> "3 questions"
                            is PrefetchState.Loading -> "Preparing…"
                            else -> "—"
                        },
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = { onSaveForLater(excerpt, sections.selectedIndex) },
                    enabled = !state.loading && state.errorMessage == null && excerpt.isNotBlank() && !saving,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp),
                ) {
                    Text(if (saving) "Saving…" else "Save for later")
                }
                OutlinedButton(
                    onClick = {
                        if (consentRemembered) {
                            onCallTutor(excerpt, sections.selectedIndex)
                        } else {
                            showConsent = true
                        }
                    },
                    enabled = callReady,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp),
                ) {
                    Text("Call tutor")
                }
            }
            if (!firebaseConfigured) {
                Text(
                    "Local-only: sync and tutor need your own Firebase project.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 10.dp),
                )
            } else {
                Text(
                    "Calls send your voice and this passage to Google's Gemini API. Nothing is saved as audio.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 10.dp),
                )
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

    if (showConsent) {
        CallConsentDialog(
            onStart = { rememberChoice ->
                if (rememberChoice) onRememberConsent()
                showConsent = false
                onCallTutor(excerpt, sections.selectedIndex)
            },
            onDismiss = { showConsent = false },
        )
    }
}

@Composable
private fun PrefetchStatusRow(prefetch: PrefetchState) {
    val (label, color) = when (prefetch) {
        PrefetchState.Idle -> return
        PrefetchState.TooShort -> return
        PrefetchState.Loading -> "Preparing questions…" to MaterialTheme.colorScheme.onSurfaceVariant
        is PrefetchState.Ready -> {
            val chip = when (prefetch.source) {
                AiSource.ON_DEVICE -> "On-device"
                AiSource.CLOUD -> "Cloud"
            }
            "Ready · $chip" to MaterialTheme.colorScheme.primary
        }
        is PrefetchState.Failed -> (prefetch.message) to MaterialTheme.colorScheme.error
    }
    Text(
        label,
        style = MaterialTheme.typography.labelMedium,
        color = color,
        modifier = Modifier
            .padding(top = 10.dp)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
    )
}
