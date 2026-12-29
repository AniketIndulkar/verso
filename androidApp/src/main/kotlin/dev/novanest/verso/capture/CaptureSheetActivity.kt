package dev.novanest.verso.capture

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import dev.novanest.verso.VersoApp
import dev.novanest.verso.ai.AiResult
import dev.novanest.verso.ai.TutorContextBuilder
import dev.novanest.verso.domain.SourceType
import dev.novanest.verso.domain.TextMetrics
import dev.novanest.verso.domain.TutorMode
import dev.novanest.verso.quiz.QuizActivity
import dev.novanest.verso.tutor.TutorCallLauncher
import dev.novanest.verso.tutor.TutorConsentStore
import dev.novanest.verso.ui.CaptureSheetContent
import dev.novanest.verso.ui.CaptureSheetState
import dev.novanest.verso.ui.PrefetchState
import dev.novanest.verso.ui.VersoTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class CaptureSheetActivity : ComponentActivity() {
    private val extractor = ArticleExtractor()
    private val sheetState = mutableStateOf(
        CaptureSheetState(fullText = "", loading = true),
    )
    private val savingState = mutableStateOf(false)
    private val sourceTypeState = mutableStateOf(SourceType.PROCESS_TEXT)
    private val prefetchState = mutableStateOf<PrefetchState>(PrefetchState.Idle)
    private var prefetchJob: Job? = null
    private var prefetchForExcerpt: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            var sheet by sheetState
            var saving by savingState
            var prefetch by prefetchState
            val sourceType by sourceTypeState
            val scope = rememberCoroutineScope()
            VersoTheme {
                CaptureSheetContent(
                    state = sheet,
                    saving = saving,
                    prefetch = prefetch,
                    firebaseConfigured = VersoApp.instance.firebaseConfigured,
                    consentRemembered = TutorConsentStore.isRemembered(this@CaptureSheetActivity),
                    onRememberConsent = { TutorConsentStore.remember(this@CaptureSheetActivity) },
                    onDismiss = { finish() },
                    onCallTutor = { excerpt, _ ->
                        if (saving) return@CaptureSheetContent
                        scope.launch {
                            val started = TutorCallLauncher.start(
                                this@CaptureSheetActivity,
                                TutorContextBuilder.explainParagraph(
                                    title = TutorContextBuilder.titleFrom(
                                        excerpt,
                                        sheet.title,
                                    ),
                                    paragraph = excerpt,
                                ),
                                TutorMode.EXPLAIN_PARAGRAPH,
                            )
                            if (started) finish()
                        }
                    },
                    onExcerptChanged = { excerpt -> schedulePrefetch(excerpt) },
                    onQuizNow = { excerpt, sectionIdx ->
                        val ready = prefetchState.value as? PrefetchState.Ready ?: return@CaptureSheetContent
                        if (saving) return@CaptureSheetContent
                        savingState.value = true
                        scope.launch {
                            try {
                                VersoApp.instance.captureRepository.saveCapture(
                                    text = sheet.fullText.ifBlank { excerpt },
                                    sourceType = sourceType,
                                    title = sheet.title,
                                    url = sheet.url,
                                    passageText = excerpt,
                                    sectionIdx = sectionIdx,
                                )
                                VersoApp.instance.requestCaptureSync()
                                startActivity(
                                    Intent(this@CaptureSheetActivity, QuizActivity::class.java)
                                        .putExtra(
                                            QuizActivity.EXTRA_QUESTIONS_JSON,
                                            QuizActivity.encode(ready.questions),
                                        )
                                        .putExtra(
                                            QuizActivity.EXTRA_SOURCE,
                                            ready.source.name,
                                        )
                                        .putExtra(
                                            QuizActivity.EXTRA_PASSAGE,
                                            excerpt,
                                        ),
                                )
                                finish()
                            } catch (_: Exception) {
                                savingState.value = false
                                Toast.makeText(
                                    this@CaptureSheetActivity,
                                    "Could not open quiz",
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                        }
                    },
                    onSaveForLater = { excerpt, sectionIdx ->
                        if (saving) return@CaptureSheetContent
                        savingState.value = true
                        scope.launch {
                            try {
                                VersoApp.instance.captureRepository.saveCapture(
                                    text = sheet.fullText.ifBlank { excerpt },
                                    sourceType = sourceType,
                                    title = sheet.title,
                                    url = sheet.url,
                                    passageText = excerpt,
                                    sectionIdx = sectionIdx,
                                )
                                VersoApp.instance.requestCaptureSync()
                                Toast.makeText(
                                    this@CaptureSheetActivity,
                                    "Saved to Inbox",
                                    Toast.LENGTH_SHORT,
                                ).show()
                                finish()
                            } catch (_: Exception) {
                                savingState.value = false
                                Toast.makeText(
                                    this@CaptureSheetActivity,
                                    "Could not save capture",
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                        }
                    },
                )
            }
        }

        if (intent != null && CaptureIntents.isImageIntent(intent)) {
            sheetState.value = CaptureSheetState(
                fullText = "",
                loading = true,
                loadingMessage = "Reading text from the image…",
            )
        } else if (intent?.action == Intent.ACTION_SEND &&
            ArticleExtractor.looksLikeUrl(intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty())
        ) {
            sheetState.value = CaptureSheetState(
                fullText = "",
                loading = true,
                loadingMessage = "Extracting article…",
            )
        }

        lifecycleScope.launch {
            val resolved = resolveIntent(intent)
            sourceTypeState.value = resolved.sourceType
            sheetState.value = resolved.state
        }
    }

    private fun schedulePrefetch(excerpt: String) {
        val words = TextMetrics.wordCount(excerpt)
        if (words < TextMetrics.MIN_USEFUL_WORDS) {
            prefetchJob?.cancel()
            prefetchForExcerpt = excerpt
            prefetchState.value = PrefetchState.TooShort
            return
        }
        if (excerpt == prefetchForExcerpt && prefetchState.value is PrefetchState.Ready) {
            return
        }
        if (excerpt == prefetchForExcerpt && prefetchState.value is PrefetchState.Loading) {
            return
        }
        prefetchJob?.cancel()
        prefetchForExcerpt = excerpt
        prefetchState.value = PrefetchState.Loading
        prefetchJob = lifecycleScope.launch {
            when (val result = withContext(Dispatchers.Default) {
                VersoApp.instance.comprehensionAi.generateQuestions(excerpt)
            }) {
                is AiResult.Ok -> {
                    if (prefetchForExcerpt == excerpt) {
                        prefetchState.value = PrefetchState.Ready(result.value, result.source)
                    }
                }
                is AiResult.Err -> {
                    if (prefetchForExcerpt == excerpt) {
                        prefetchState.value = PrefetchState.Failed(result.message, result.status)
                    }
                }
            }
        }
    }

    private suspend fun resolveIntent(intent: Intent?): ResolvedCapture {
        if (intent == null) {
            return ResolvedCapture(
                sourceType = SourceType.SHARE,
                state = CaptureSheetState(
                    fullText = "",
                    errorMessage = "Nothing to capture",
                ),
            )
        }
        intent.getStringExtra(CaptureIntents.EXTRA_CAPTURE_TEXT)?.let { text ->
            val source = CaptureIntents.sourceType(intent, SourceType.CLIPBOARD)
            return ResolvedCapture(
                sourceType = source,
                state = CaptureSheetState(
                    fullText = text,
                    title = intent.getStringExtra(Intent.EXTRA_SUBJECT),
                    loading = false,
                    errorMessage = if (text.isBlank()) {
                        if (source == SourceType.CLIPBOARD) {
                            "Clipboard is empty"
                        } else {
                            "Nothing to capture"
                        }
                    } else {
                        null
                    },
                ),
            )
        }
        if (CaptureIntents.isImageIntent(intent)) {
            return ocrImages(intent)
        }
        return when (intent.action) {
            Intent.ACTION_PROCESS_TEXT -> {
                val text = intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString().orEmpty()
                ResolvedCapture(
                    sourceType = SourceType.PROCESS_TEXT,
                    state = CaptureSheetState(fullText = text, loading = false),
                )
            }
            Intent.ACTION_SEND, Intent.ACTION_SEND_MULTIPLE -> {
                val shared = intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
                val subject = intent.getStringExtra(Intent.EXTRA_SUBJECT)
                if (ArticleExtractor.looksLikeUrl(shared)) {
                    try {
                        val article = withContext(Dispatchers.IO) {
                            extractor.extract(shared.trim())
                        }
                        ResolvedCapture(
                            sourceType = SourceType.URL,
                            state = CaptureSheetState(
                                fullText = article.text,
                                title = article.title ?: subject,
                                url = article.url,
                                loading = false,
                                errorMessage = if (article.text.isBlank()) {
                                    "No article text found at that URL"
                                } else {
                                    null
                                },
                            ),
                        )
                    } catch (error: Exception) {
                        ResolvedCapture(
                            sourceType = SourceType.URL,
                            state = CaptureSheetState(
                                fullText = "",
                                url = shared.trim(),
                                title = subject,
                                loading = false,
                                errorMessage = error.message ?: "Could not extract article",
                            ),
                        )
                    }
                } else {
                    ResolvedCapture(
                        sourceType = SourceType.SHARE,
                        state = CaptureSheetState(
                            fullText = shared,
                            title = subject,
                            loading = false,
                            errorMessage = if (shared.isBlank()) "Nothing to capture" else null,
                        ),
                    )
                }
            }
            else -> ResolvedCapture(
                sourceType = SourceType.SHARE,
                state = CaptureSheetState(
                    fullText = "",
                    loading = false,
                    errorMessage = "Unsupported capture intent",
                ),
            )
        }
    }

    private suspend fun ocrImages(intent: Intent): ResolvedCapture {
        val source = CaptureIntents.sourceType(intent, SourceType.SCREENSHOT)
        val uris = CaptureIntents.imageUris(intent)
        if (uris.isEmpty()) {
            return ResolvedCapture(
                sourceType = source,
                state = CaptureSheetState(
                    fullText = "",
                    loading = false,
                    errorMessage = "No image to read",
                ),
            )
        }
        return try {
            val pages = uris.map { uri ->
                VersoApp.instance.ocrEngine.recognizeUri(this, uri)
            }
            val text = pages.map { it.trim() }.filter { it.isNotEmpty() }.joinToString("\n\n")
            ResolvedCapture(
                sourceType = source,
                state = CaptureSheetState(
                    fullText = text,
                    loading = false,
                    errorMessage = if (text.isBlank()) "No text found in that image" else null,
                ),
            )
        } catch (error: Exception) {
            ResolvedCapture(
                sourceType = source,
                state = CaptureSheetState(
                    fullText = "",
                    loading = false,
                    errorMessage = error.message ?: "Could not read text from that image",
                ),
            )
        }
    }

    private data class ResolvedCapture(
        val sourceType: SourceType,
        val state: CaptureSheetState,
    )
}
