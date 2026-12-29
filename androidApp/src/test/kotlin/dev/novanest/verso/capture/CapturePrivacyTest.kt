package dev.novanest.verso.capture

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class CapturePrivacyTest {
    @Test
    fun manifestOmitsBroadMediaPermissions() {
        val manifest = moduleFile("src/main/AndroidManifest.xml").readText()
        assertFalse(manifest.contains("READ_MEDIA_IMAGES"))
        assertFalse(manifest.contains("READ_EXTERNAL_STORAGE"))
        assertTrue(manifest.contains("image/*"))
        assertTrue(manifest.contains("QuizClipboardTileService"))
        assertTrue(manifest.contains("ClipboardCaptureActivity"))
    }

    @Test
    fun tileServiceDoesNotReadClipboard() {
        val source = moduleFile(
            "src/main/kotlin/dev/novanest/verso/capture/QuizClipboardTileService.kt",
        ).readText()
        assertFalse(source.contains("ClipboardManager"))
        assertFalse(source.contains("primaryClip"))
        assertTrue(source.contains("ClipboardCaptureActivity"))
    }

    @Test
    fun clipboardActivityReadsClipboardOnlyAfterFocus() {
        val source = moduleFile(
            "src/main/kotlin/dev/novanest/verso/capture/ClipboardCaptureActivity.kt",
        ).readText()
        val onCreateIndex = source.indexOf("fun onCreate")
        val focusIndex = source.indexOf("fun onWindowFocusChanged")
        val readCallIndex = source.indexOf("readClipboardText()")
        assertTrue(onCreateIndex >= 0)
        assertTrue(focusIndex > onCreateIndex)
        assertTrue(readCallIndex > focusIndex)
        val onCreateBody = source.substring(onCreateIndex, focusIndex)
        assertFalse(onCreateBody.contains("ClipboardManager"))
        assertFalse(onCreateBody.contains("primaryClip"))
        assertFalse(onCreateBody.contains("readClipboardText"))
    }

    private fun moduleFile(relative: String): File {
        val candidates = listOf(
            File(relative),
            File("androidApp/$relative"),
            File("../androidApp/$relative"),
        )
        return candidates.firstOrNull { it.isFile }
            ?: error("Missing $relative from ${File(".").canonicalPath}")
    }
}
