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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.novanest.verso.domain.AiSource
import dev.novanest.verso.domain.QuestionType
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun QuizScreen(
    state: QuizUiState,
    onClose: () -> Unit,
    onTranscriptChange: (String) -> Unit,
    onChoice: (Int) -> Unit,
    onDontKnow: () -> Unit,
    onNext: () -> Unit,
    onToggleListen: () -> Unit,
    onAutoListen: () -> Unit,
    onCallTutor: (() -> Unit)? = null,
    firebaseConfigured: Boolean = false,
    consentRemembered: Boolean = false,
    onRememberConsent: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    if (state.finished) {
        ResultScreen(
            graded = state.graded,
            source = state.source,
            onDone = onClose,
            onCallTutor = onCallTutor,
            firebaseConfigured = firebaseConfigured,
            consentRemembered = consentRemembered,
            onRememberConsent = onRememberConsent,
            modifier = modifier,
        )
        return
    }

    val question = state.current
    LaunchedEffect(state.index) {
        if (state.listenPhase == ListenPhase.Idle &&
            state.transcript.isBlank() &&
            state.selectedChoice == null
        ) {
            onAutoListen()
        }
    }

    if (question == null) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No questions", color = MaterialTheme.colorScheme.onSurface)
        }
        return
    }

    val colors = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .padding(start = 4.dp, end = 24.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onClose, modifier = Modifier.size(48.dp)) {
                    Text("✕", fontSize = 18.sp, color = colors.onSurface)
                }
                Text(
                    "Question ${state.index + 1} of ${state.questions.questions.size} · ${typeLabel(question.type)}",
                    style = folioStyle(),
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                SourceChip(source = state.source)
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .height(2.dp)
                    .background(colors.outline),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(
                            fraction = (state.index + 1).toFloat() / state.questions.questions.size,
                        )
                        .height(2.dp)
                        .background(colors.primary),
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 160.dp),
            ) {
                Spacer(Modifier.height(28.dp))
                Text(
                    question.question,
                    style = TextStyle(
                        color = colors.onSurface,
                        fontSize = 40.sp,
                        lineHeight = 48.sp,
                        fontWeight = FontWeight.Normal,
                    ),
                )
                Spacer(Modifier.height(20.dp))

                Text(
                    "You said · tap to fix a word",
                    style = folioStyle(),
                    color = colors.onSurfaceVariant,
                )
                Spacer(Modifier.height(6.dp))
                BasicTextField(
                    value = state.transcript,
                    onValueChange = onTranscriptChange,
                    textStyle = TextStyle(
                        color = colors.onSurface,
                        fontSize = 17.sp,
                        lineHeight = 26.sp,
                        fontStyle = FontStyle.Italic,
                    ),
                    cursorBrush = SolidColor(colors.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                )

                Spacer(Modifier.height(18.dp))
                Text(
                    "Choose instead",
                    style = folioStyle(),
                    color = colors.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                ChoiceGrid(
                    choices = question.choices,
                    selected = state.selectedChoice,
                    onChoice = onChoice,
                )

                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "I don't know, explain",
                        style = TextStyle(
                            color = colors.onSurface,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            textDecoration = TextDecoration.Underline,
                        ),
                        modifier = Modifier
                            .clickable(enabled = !state.grading, onClick = onDontKnow)
                            .padding(vertical = 12.dp, horizontal = 4.dp),
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.onSurface)
                            .clickable(enabled = !state.grading, onClick = onNext)
                            .padding(horizontal = 18.dp)
                            .height(48.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (state.grading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = colors.background,
                            )
                        } else {
                            Text(
                                "Next →",
                                color = colors.background,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                            )
                        }
                    }
                }

                state.errorMessage?.let { message ->
                    Spacer(Modifier.height(8.dp))
                    Text(
                        message,
                        color = colors.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }

        SpeakBar(
            listening = state.listenPhase == ListenPhase.Listening,
            status = state.statusMessage,
            onToggle = onToggleListen,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

@Composable
private fun ChoiceGrid(
    choices: List<String>,
    selected: Int?,
    onChoice: (Int) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        choices.indices.chunked(2).forEach { indices ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                indices.forEach { index ->
                    val on = selected == index
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .border(
                                width = 1.dp,
                                color = if (on) colors.primary else colors.outline,
                                shape = RoundedCornerShape(16.dp),
                            )
                            .background(if (on) colors.primaryContainer else colors.background)
                            .clickable { onChoice(index) }
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Text(
                            choices[index],
                            color = if (on) colors.onPrimaryContainer else colors.onSurface,
                            fontSize = 22.sp,
                            maxLines = 2,
                        )
                    }
                }
                if (indices.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun SpeakBar(
    listening: Boolean,
    status: String,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(listening) {
        while (listening) {
            delay(130)
            tick += 1
        }
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(148.dp)
            .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
            .background(colors.surface)
            .clickable(onClick = onToggle)
            .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 30.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(colors.primary),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    if (listening) "STOP" else "MIC",
                    color = colors.onPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(Modifier.width(16.dp))
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(30) { i ->
                    val wave = abs(
                        sin((i + tick) * 0.5) * cos((i * 0.8 - tick) * 0.27),
                    )
                    val h = if (listening) {
                        (4 + wave * 42).roundToInt()
                    } else {
                        3
                    }
                    Box(
                        modifier = Modifier
                            .width(2.dp)
                            .height(h.dp)
                            .clip(RoundedCornerShape(1.dp))
                            .background(
                                colors.primary.copy(alpha = if (listening) 1f else 0.5f),
                            ),
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            status.uppercase(),
            style = folioStyle(),
            color = colors.onSurface,
        )
    }
}

@Composable
internal fun SourceChip(source: AiSource) {
    Text(
        when (source) {
            AiSource.ON_DEVICE -> "On-device"
            AiSource.CLOUD -> "Cloud"
        },
        style = folioStyle().copy(fontSize = 10.sp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textDecoration = TextDecoration.Underline,
    )
}

@Composable
private fun folioStyle() = TextStyle(
    fontSize = 11.sp,
    letterSpacing = 1.2.sp,
    fontWeight = FontWeight.Medium,
)

private fun typeLabel(type: QuestionType): String = when (type) {
    QuestionType.RECALL -> "Recall"
    QuestionType.INFERENCE -> "Inference"
    QuestionType.MAIN_IDEA -> "Main idea"
}
