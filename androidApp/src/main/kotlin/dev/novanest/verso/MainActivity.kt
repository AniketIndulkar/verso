package dev.novanest.verso

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions.RESULT_FORMAT_JPEG
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions.SCANNER_MODE_FULL
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import dev.novanest.verso.capture.CaptureIntents
import dev.novanest.verso.domain.SourceType
import dev.novanest.verso.pairing.PairingActivity
import dev.novanest.verso.sync.awaitResult
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val pickPhoto = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            startActivity(
                CaptureIntents.imageCapture(
                    context = this,
                    uris = listOf(uri),
                    sourceType = SourceType.SCREENSHOT,
                ),
            )
        }
    }

    private val scanDocument = registerForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        if (result.resultCode != RESULT_OK) return@registerForActivityResult
        val pages = GmsDocumentScanningResult.fromActivityResultIntent(result.data)
            ?.pages
            .orEmpty()
            .map { it.imageUri }
        if (pages.isEmpty()) {
            Toast.makeText(this, "No scanned pages", Toast.LENGTH_SHORT).show()
            return@registerForActivityResult
        }
        startActivity(
            CaptureIntents.imageCapture(
                context = this,
                uris = pages,
                sourceType = SourceType.SCAN,
            ),
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val app = VersoApp.instance
            App(
                repository = app.captureRepository,
                firebaseConfigured = app.firebaseConfigured,
                paired = app.paired,
                onPair = {
                    startActivity(Intent(this, PairingActivity::class.java))
                },
                onPickPhoto = {
                    pickPhoto.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                    )
                },
                onScanDocument = { startDocumentScan() },
            )
        }
    }

    override fun onResume() {
        super.onResume()
        VersoApp.instance.refreshPaired()
        VersoApp.instance.requestCaptureSync()
    }

    private fun startDocumentScan() {
        val options = GmsDocumentScannerOptions.Builder()
            .setGalleryImportAllowed(false)
            .setPageLimit(8)
            .setResultFormats(RESULT_FORMAT_JPEG)
            .setScannerMode(SCANNER_MODE_FULL)
            .build()
        val scanner = GmsDocumentScanning.getClient(options)
        lifecycleScope.launch {
            try {
                val sender = scanner.getStartScanIntent(this@MainActivity).awaitResult()
                scanDocument.launch(IntentSenderRequest.Builder(sender).build())
            } catch (error: Exception) {
                Toast.makeText(
                    this@MainActivity,
                    error.message ?: "Document scanner is unavailable",
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }
}
