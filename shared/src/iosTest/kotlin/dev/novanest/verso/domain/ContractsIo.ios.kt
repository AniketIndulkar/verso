@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package dev.novanest.verso.domain

import platform.Foundation.NSFileManager
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.stringWithContentsOfFile

actual fun readContractsFile(relativePath: String): String {
    val cwd = NSFileManager.defaultManager.currentDirectoryPath
    val candidates = listOf(
        "$cwd/contracts/$relativePath",
        "$cwd/../contracts/$relativePath",
        "$cwd/../../contracts/$relativePath",
    )
    val path = candidates.firstOrNull { NSFileManager.defaultManager.fileExistsAtPath(it) }
        ?: error("Missing contracts/$relativePath from cwd=$cwd")
    return NSString.stringWithContentsOfFile(
        path,
        NSUTF8StringEncoding,
        null,
    ) ?: error("Could not read $path")
}
