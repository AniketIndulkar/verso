package dev.novanest.verso.ui

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.novanest.verso.ai.TutorTranscriptTurn
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.delay

data class TutorCallUiState(
    val passage: String,
    val modeLabel: String = "Explaining what you missed",
    val remainingSeconds: Int = 300,
    val transcript: List<TutorTranscriptTurn> = emptyList(),
    val muted: Boolean = false,
    val speakerOn: Boolean = true,
    val connecting: Boolean = true,
    val ended: Boolean = false,
    val statusMessage: String? = null,
    val interrupted: Boolean = false,
)

@Composable
fun TutorCallScreen(
    state: TutorCallUiState,
    onMinimise: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleSpeaker: () -> Unit,
    onEnd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    var transcriptOpen by remember { mutableStateOf(true) }
    var phase by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(state.ended) {
        while (!state.ended) {
            delay(90)
            phase += 1f
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(bottom = 148.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .padding(start = 4.dp, end = 24.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onMinimise, modifier = Modifier.size(48.dp)) {
                    Text("⌄", fontSize = 22.sp, color = colors.onSurface)
                }
                Text(
                    "Tutor call",
                    style = TextStyle(
                        fontSize = 11.sp,
                        letterSpacing = 1.2.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    "Cloud · Gemini",
                    style = TextStyle(
                        fontSize = 10.sp,
                        letterSpacing = 1.0.sp,
                        fontWeight = FontWeight.Medium,
                        textDecoration = TextDecoration.Underline,
                    ),
                    color = colors.onSurfaceVariant,
                )
            }

            Row(
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .fillMaxWidth()
                    .height(32.dp)
                    .border(width = 1.dp, color = colors.outline),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(colors.primary),
                    )
                    Text(
                        state.modeLabel.uppercase(),
                        style = TextStyle(
                            fontSize = 10.sp,
                            letterSpacing = 1.2.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = colors.onSurface,
                    )
                }
                Text(
                    formatCountdown(state.remainingSeconds) + " left",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.onSurface,
                    modifier = Modifier.padding(end = 8.dp),
                )
            }

            Text(
                passageCloze(state.passage, colors.primary),
                style = TextStyle(
                    color = colors.onSurface,
                    fontSize = 30.sp,
                    lineHeight = 40.sp,
                ),
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 28.dp),
            )

            CallWaveform(
                phase = phase,
                color = colors.primary,
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .fillMaxWidth()
                    .height(64.dp),
            )

            Column(
                modifier = Modifier
                    .padding(start = 16.dp, end = 16.dp, top = 20.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.surface),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clickable { transcriptOpen = !transcriptOpen }
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        "Live transcript",
                        style = TextStyle(
                            fontSize = 10.sp,
                            letterSpacing = 1.2.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = colors.onSurface,
                    )
                    Text(if (transcriptOpen) "⌃" else "⌄", color = colors.onSurface)
                }
                if (transcriptOpen) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (state.transcript.isEmpty()) {
                            Text(
                                state.statusMessage ?: if (state.connecting) {
                                    "Connecting…"
                                } else {
                                    "The tutor will speak first."
                                },
                                fontSize = 14.sp,
                                lineHeight = 20.sp,
                                color = colors.onSurfaceVariant,
                            )
                        }
                        state.transcript.forEach { turn ->
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    transcriptLabel(turn),
                                    style = TextStyle(
                                        fontSize = 10.sp,
                                        letterSpacing = 1.0.sp,
                                        fontWeight = FontWeight.Medium,
                                    ),
                                    color = if (turn.live && turn.role == "tutor") {
                                        colors.primary
                                    } else {
                                        colors.onSurfaceVariant
                                    },
                                )
                                Text(
                                    turn.text,
                                    fontSize = 14.sp,
                                    lineHeight = 20.sp,
                                    color = colors.onSurface,
                                )
                            }
                        }
                        if (state.interrupted) {
                            Text(
                                "You interrupted",
                                fontSize = 13.sp,
                                color = colors.primary,
                            )
                        }
                        state.statusMessage?.takeIf { state.transcript.isNotEmpty() }?.let {
                            Text(it, fontSize = 13.sp, color = colors.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                .background(colors.surface)
                .padding(start = 32.dp, end = 32.dp, top = 16.dp, bottom = 30.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            CallControl(
                label = "Mute",
                active = state.muted,
                onClick = onToggleMute,
                glyph = if (state.muted) "✕" else "◉",
            )
            CallControl(
                label = "Speaker",
                active = state.speakerOn,
                onClick = onToggleSpeaker,
                glyph = "♪",
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(colors.onSurface)
                        .clickable(onClick = onEnd),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("☎", color = colors.background, fontSize = 22.sp)
                }
                Spacer(Modifier.height(8.dp))
                Text("End", fontSize = 12.sp, color = colors.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun CallControl(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    glyph: String,
) {
    val colors = MaterialTheme.colorScheme
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .then(
                    if (active) {
                        Modifier.background(colors.primary)
                    } else {
                        Modifier.border(1.dp, colors.outlineVariant, CircleShape)
                    },
                )
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                glyph,
                color = if (active) colors.onPrimary else colors.onSurface,
                fontSize = 20.sp,
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(label, fontSize = 12.sp, color = colors.onSurfaceVariant)
    }
}

@Composable
private fun CallWaveform(
    phase: Float,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        fun wave(amp: Float, freq: Float, shift: Float, stroke: Float, alpha: Float) {
            val path = Path()
            val mid = size.height / 2f
            var x = 0f
            while (x <= size.width) {
                val env = sin(PI * x / size.width).toFloat()
                val y = mid + sin(x * freq + phase * 0.12f + shift) * amp * env *
                    (0.75f + 0.25f * sin(phase * 0.05f))
                if (x == 0f) path.moveTo(x, y) else path.lineTo(x, y)
                x += 6f
            }
            drawPath(
                path = path,
                color = color.copy(alpha = alpha),
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
        }
        wave(22f, 0.045f, 0f, 2.dp.toPx(), 1f)
        wave(14f, 0.06f, 1.7f, 1.5.dp.toPx(), 0.45f)
        drawLine(
            color = color.copy(alpha = 0f),
            start = Offset.Zero,
            end = Offset.Zero,
        )
    }
}

internal fun formatCountdown(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    val m = safe / 60
    val s = safe % 60
    return "$m:${s.toString().padStart(2, '0')}"
}

private fun transcriptLabel(turn: TutorTranscriptTurn): String = when {
    turn.role == "tutor" && turn.live -> "Tutor · now"
    turn.role == "tutor" -> "Tutor"
    else -> "You"
}

private fun passageCloze(passage: String, mint: androidx.compose.ui.graphics.Color) =
    buildAnnotatedString {
        val words = passage.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (words.isEmpty()) {
            append("Talk through this passage.")
            return@buildAnnotatedString
        }
        val snippet = words.take(18)
        val highlightIndex = snippet.indexOfLast { it.length > 3 }.coerceAtLeast(0)
        snippet.forEachIndexed { index, word ->
            if (index > 0) append(" ")
            if (index == highlightIndex) {
                withStyle(
                    SpanStyle(
                        color = mint,
                        fontStyle = FontStyle.Italic,
                        textDecoration = TextDecoration.Underline,
                    ),
                ) { append(word.trimEnd('.', ',', ';', ':')) }
            } else {
                append(word)
            }
        }
        if (words.size > snippet.size) append("…")
    }
