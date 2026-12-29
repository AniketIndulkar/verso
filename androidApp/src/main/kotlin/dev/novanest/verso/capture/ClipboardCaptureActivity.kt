package dev.novanest.verso.capture

import android.content.ClipboardManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dev.novanest.verso.domain.SourceType
import dev.novanest.verso.ui.CaptureSheetContent
import dev.novanest.verso.ui.CaptureSheetState
import dev.novanest.verso.ui.VersoTheme

/**
 * Reads the clipboard only after this activity has window focus, then opens the
 * capture sheet. The Quick Settings tile must not read the clipboard itself.
 */
class ClipboardCaptureActivity : ComponentActivity() {
    private var clipboardRead = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            VersoTheme {
                CaptureSheetContent(
                    state = CaptureSheetState(
                        fullText = "",
                        loading = true,
                        loadingMessage = "Reading the clipboard…",
                    ),
                    onSaveForLater = { _, _ -> },
                    onDismiss = { finish() },
                )
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus || clipboardRead) return
        clipboardRead = true
        val text = readClipboardText()
        startActivity(
            CaptureIntents.textCapture(
                context = this,
                text = text,
                sourceType = SourceType.CLIPBOARD,
            ),
        )
        finish()
    }

    private fun readClipboardText(): String {
        val clipboard = getSystemService(ClipboardManager::class.java) ?: return ""
        val clip = clipboard.primaryClip ?: return ""
        if (clip.itemCount <= 0) return ""
        return clip.getItemAt(0).coerceToText(this)?.toString()?.trim().orEmpty()
    }
}
