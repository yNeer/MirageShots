package com.mirageshots.app.ai

/**
 * Structured output returned in a single pass by Cactus Compute's Mirage (22 MB) VLM.
 * Coordinates use Mirage's normalized 0..1000 scale relative to the image.
 */
data class MirageBox(
    val x1: Int,
    val y1: Int,
    val x2: Int,
    val y2: Int,
    val label: String,
    val confidence: Float,
    val attributes: List<String> = emptyList()
)

data class MirageOcrLine(
    val text: String,
    val x1: Int,
    val y1: Int,
    val x2: Int,
    val y2: Int,
    val confidence: Float
)

data class MirageAnalysisResult(
    val description: String,
    val ocrLines: List<MirageOcrLine>,
    val objects: List<MirageBox>,
    val relationships: List<String>,
    val predictedCategory: String,
    val categoryConfidence: Float,
    val inferenceTimeMs: Long,
    val backendLabel: String // e.g., "Mirage 22MB · NPU" or "Mirage Fallback · CPU"
) {
    val fullOcrText: String
        get() = ocrLines.joinToString("\n") { it.text }
}
