package dev.novanest.verso.capture

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import dev.novanest.verso.domain.SourceType

object CaptureIntents {
    const val EXTRA_CAPTURE_TEXT = "dev.novanest.verso.CAPTURE_TEXT"
    const val EXTRA_SOURCE_TYPE = "dev.novanest.verso.SOURCE_TYPE"
    const val EXTRA_IMAGE_URIS = "dev.novanest.verso.IMAGE_URIS"

    fun imageCapture(
        context: Context,
        uris: List<Uri>,
        sourceType: SourceType,
    ): Intent {
        require(uris.isNotEmpty())
        val intent = Intent(context, CaptureSheetActivity::class.java)
            .setAction(Intent.ACTION_SEND)
            .setType("image/*")
            .putExtra(EXTRA_SOURCE_TYPE, sourceType.name)
            .putParcelableArrayListExtra(EXTRA_IMAGE_URIS, ArrayList(uris))
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        val clip = ClipData.newRawUri("capture-image", uris.first())
        uris.drop(1).forEach { clip.addItem(ClipData.Item(it)) }
        intent.clipData = clip
        if (uris.size == 1) {
            intent.putExtra(Intent.EXTRA_STREAM, uris.first())
        } else {
            intent.action = Intent.ACTION_SEND_MULTIPLE
            intent.putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
        }
        return intent
    }

    fun textCapture(
        context: Context,
        text: String,
        sourceType: SourceType,
        title: String? = null,
    ): Intent {
        return Intent(context, CaptureSheetActivity::class.java)
            .putExtra(EXTRA_CAPTURE_TEXT, text)
            .putExtra(EXTRA_SOURCE_TYPE, sourceType.name)
            .putExtra(Intent.EXTRA_SUBJECT, title)
    }

    fun imageUris(intent: Intent): List<Uri> {
        val listed = parcelableUriList(intent, EXTRA_IMAGE_URIS)
        if (listed.isNotEmpty()) return listed
        val extras = parcelableUriList(intent, Intent.EXTRA_STREAM)
        if (extras.isNotEmpty()) return extras
        intent.clipData?.let { clip ->
            val fromClip = buildList {
                for (i in 0 until clip.itemCount) {
                    clip.getItemAt(i).uri?.let(::add)
                }
            }
            if (fromClip.isNotEmpty()) return fromClip
        }
        return emptyList()
    }

    fun sourceType(intent: Intent, fallback: SourceType): SourceType {
        val raw = intent.getStringExtra(EXTRA_SOURCE_TYPE) ?: return fallback
        return runCatching { SourceType.valueOf(raw) }.getOrDefault(fallback)
    }

    fun isImageIntent(intent: Intent): Boolean {
        val type = intent.type.orEmpty()
        if (type.startsWith("image/")) return true
        return imageUris(intent).isNotEmpty() &&
            (intent.action == Intent.ACTION_SEND || intent.action == Intent.ACTION_SEND_MULTIPLE)
    }

    private fun parcelableUriList(intent: Intent, key: String): List<Uri> {
        val many = runCatching {
            if (Build.VERSION.SDK_INT >= 33) {
                intent.getParcelableArrayListExtra(key, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableArrayListExtra(key)
            }
        }.getOrNull()
        if (!many.isNullOrEmpty()) return many
        val single = runCatching { parcelableUri(intent, key) }.getOrNull()
        return listOfNotNull(single)
    }

    private fun parcelableUri(intent: Intent, key: String): Uri? {
        return if (Build.VERSION.SDK_INT >= 33) {
            intent.getParcelableExtra(key, Uri::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(key)
        }
    }
}
