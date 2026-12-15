package dev.novanest.verso.data

import platform.Foundation.NSUUID

actual fun newId(): String = NSUUID().UUIDString()
