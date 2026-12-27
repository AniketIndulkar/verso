package dev.novanest.verso.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.novanest.verso.domain.AiSource
import dev.novanest.verso.domain.QuestionType

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ResultScreen(
    graded: List<GradedAnswer>,
    source: AiSource,
    onDone: () -> Unit,
    onCallTutor: (() -> Unit)? = null,
    firebaseConfigured: Boolean = false,
    consentRemembered: Boolean = false,
    onRememberConsent: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val weak = graded.any { it.grade.score < 3 }
    val headline = if (weak) {
        buildAnnotatedString {
            append("One idea to ")
            withStyle(
                SpanStyle(
                    color = colors.primary,
                    fontStyle = FontStyle.Italic,
                    textDecoration = TextDecoration.Underline,
                ),
            ) {
                append("revisit")
            }
            append(".")
        }
    } else {
        buildAnnotatedString { append("You kept the thread.") }
    }
    val evidence = graded
        .firstOrNull { it.grade.score < 3 }
        ?.grade
        ?.evidenceQuote
        ?: graded.lastOrNull()?.grade?.evidenceQuote.orEmpty()
    var showConsent by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 140.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .padding(start = 4.dp, end = 24.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onDone, modifier = Modifier.size(48.dp)) {
                    Text("✕", fontSize = 18.sp, color = colors.onSurface)
                }
                Text(
                    "How it went",
                    style = TextStyle(
                        fontSize = 11.sp,
                        letterSpacing = 1.2.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                SourceChip(source = source)
            }

            Text(
                headline,
                style = TextStyle(
                    color = colors.onSurface,
                    fontSize = 32.sp,
                    lineHeight = 40.sp,
                ),
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp),
            ) {
                graded.forEach { item ->
                    val soft = item.grade.score < 3
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .border(width = 1.dp, color = colors.outline),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(modifier = Modifier.width(52.dp), verticalAlignment = Alignment.Bottom) {
                            Text(
                                "${item.grade.score}",
                                fontSize = 30.sp,
                                color = if (soft) colors.primary else colors.onSurface,
                            )
                            Text(
                                "/3",
                                fontSize = 15.sp,
                                color = colors.onSurfaceVariant,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                typeLabel(item.question.type),
                                style = TextStyle(
                                    fontSize = 10.sp,
                                    letterSpacing = 1.2.sp,
                                    fontWeight = FontWeight.Medium,
                                ),
                                color = colors.onSurfaceVariant,
                            )
                            Text(
                                shortTitle(item.question.question),
                                fontSize = 15.sp,
                                lineHeight = 20.sp,
                                color = colors.onSurface,
                            )
                        }
                    }
                    if (item.grade.hit.isNotEmpty() || item.grade.missed.isNotEmpty()) {
                        FlowRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 52.dp, top = 10.dp, bottom = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            item.grade.hit.forEach { point ->
                                KeyPointChip(text = point, hit = true)
                            }
                            item.grade.missed.forEach { point ->
                                KeyPointChip(text = point, hit = false)
                            }
                        }
                    }
                }

                if (evidence.isNotBlank()) {
                    Spacer(Modifier.height(20.dp))
                    Text(
                        "The line that proves it",
                        style = TextStyle(
                            fontSize = 10.sp,
                            letterSpacing = 1.2.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = colors.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        buildAnnotatedString {
                            append("…")
                            withStyle(
                                SpanStyle(
                                    color = colors.onSurface,
                                    background = colors.primary.copy(alpha = 0.32f),
                                ),
                            ) {
                                append(evidence)
                            }
                            append("…")
                        },
                        style = TextStyle(
                            fontSize = 17.sp,
                            lineHeight = 27.sp,
                            color = colors.onSurfaceVariant,
                        ),
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                .background(colors.surface)
                .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (weak && onCallTutor != null) {
                TextButton(
                    onClick = {
                        if (!firebaseConfigured) {
                            onCallTutor()
                        } else if (consentRemembered) {
                            onCallTutor()
                        } else {
                            showConsent = true
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.primary),
                ) {
                    Text(
                        "Call tutor to explain what I missed",
                        color = colors.onPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                    )
                }
                if (!firebaseConfigured) {
                    Text(
                        "Local-only: tutor needs your own Firebase project.",
                        color = colors.onSurfaceVariant,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
            TextButton(onClick = onDone) {
                Text(
                    "Done",
                    color = colors.onSurface,
                    fontWeight = FontWeight.Medium,
                    fontSize = 15.sp,
                    textDecoration = TextDecoration.Underline,
                )
            }
        }

        if (showConsent && onCallTutor != null) {
            CallConsentDialog(
                onStart = { rememberChoice ->
                    if (rememberChoice) onRememberConsent()
                    showConsent = false
                    onCallTutor()
                },
                onDismiss = { showConsent = false },
            )
        }
    }
}

@Composable
private fun KeyPointChip(text: String, hit: Boolean) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .height(32.dp)
            .clip(RoundedCornerShape(999.dp))
            .then(
                if (hit) {
                    Modifier.background(colors.primaryContainer)
                } else {
                    Modifier.border(1.dp, colors.onSurfaceVariant, RoundedCornerShape(999.dp))
                },
            )
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = if (hit) "✓ $text" else "○ $text",
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = if (hit) colors.onPrimaryContainer else colors.onSurface,
        )
    }
}

private fun typeLabel(type: QuestionType): String = when (type) {
    QuestionType.RECALL -> "Recall"
    QuestionType.INFERENCE -> "Inference"
    QuestionType.MAIN_IDEA -> "Main idea"
}

private fun shortTitle(question: String): String {
    val trimmed = question.trim().removeSuffix("?")
    return if (trimmed.length <= 42) trimmed else trimmed.take(39).trimEnd() + "…"
}
