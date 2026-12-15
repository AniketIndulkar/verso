package dev.novanest.verso

import androidx.compose.ui.window.ComposeUIViewController
import dev.novanest.verso.data.CaptureRepository
import dev.novanest.verso.data.createVersoDatabase

fun MainViewController() = ComposeUIViewController {
    val repository = CaptureRepository(createVersoDatabase())
    App(repository)
}
