package dev.novanest.verso.data

import java.util.UUID

actual fun newId(): String = UUID.randomUUID().toString()
