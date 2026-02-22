package com.example.aiglass_androidxr_tutorial.feature.glasses.shared

/**
 * Glasses画面の統一UIステート。
 * GlassesViewModel が StateFlow<GlassesUiState> として公開し、
 * Compose UI は collectAsStateWithLifecycle() で収集する。
 */
data class GlassesUiState(
    val recognizedText: String = "",
    val isListening: Boolean = false,
    val lastPhotoStatus: String = "",
    /** リアルタイム音声レベル (dB)。-2.0 = 無音 */
    val rmsLevel: Float = -2.0f,
    /** 使用中の recognizer ("on-device" / "network (glasses mic)" / "network (host mic)") */
    val recognizerType: String = ""
)
