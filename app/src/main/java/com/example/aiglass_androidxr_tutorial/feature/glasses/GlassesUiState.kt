package com.example.aiglass_androidxr_tutorial.feature.glasses

/**
 * Glasses画面の統一UIステート。
 * GlassesViewModel が StateFlow<GlassesUiState> として公開し、
 * Compose UI は collectAsStateWithLifecycle() で収集する。
 */
data class GlassesUiState(
    val recognizedText: String = "",
    val isListening: Boolean = false,
    val lastPhotoStatus: String = ""
)
