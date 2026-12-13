package dev.novanest.verso.domain

import java.io.File

actual fun readContractsFile(relativePath: String): String {
    val file = contractsFile(relativePath)
    return file.readText()
}

private fun contractsFile(relativePath: String): File {
    val cwd = File(".").canonicalFile
    val candidates = listOf(
        File(cwd, "contracts/$relativePath"),
        File(cwd.parentFile, "contracts/$relativePath"),
        File(cwd.parentFile?.parentFile, "contracts/$relativePath"),
    )
    return candidates.firstOrNull { it.isFile }
        ?: error(
            "Missing contracts/$relativePath. Looked in: " +
                candidates.joinToString { it.path } +
                " (cwd=${cwd.path})",
        )
}
