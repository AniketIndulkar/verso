package dev.novanest.verso.ai

/**
 * iOS on-device AI lands in a later phase. Capture and shared rules still compile.
 */
fun createIosComprehensionAi(): ComprehensionAi =
    UnsupportedComprehensionAi("On-device quiz on iOS lands in a later build")
