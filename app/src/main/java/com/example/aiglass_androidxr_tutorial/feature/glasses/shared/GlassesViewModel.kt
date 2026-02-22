package com.example.aiglass_androidxr_tutorial.feature.glasses.shared

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Glasses画面の ViewModel。
 * UI状態を StateFlow で一元管理し、Activity はプラットフォーム操作の結果を
 * このViewModelに通知する。Compose UI は uiState を収集する。
 */
class GlassesViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(GlassesUiState())
    val uiState: StateFlow<GlassesUiState> = _uiState.asStateFlow()

    fun updateRecognizedText(text: String) {
        _uiState.update { it.copy(recognizedText = text) }
    }

    fun setListening(isListening: Boolean) {
        _uiState.update { it.copy(isListening = isListening) }
    }

    fun updatePhotoStatus(status: String) {
        _uiState.update { it.copy(lastPhotoStatus = status) }
    }

    fun updateRmsLevel(rms: Float) {
        _uiState.update { it.copy(rmsLevel = rms) }
    }

    fun updateRecognizerType(type: String) {
        _uiState.update { it.copy(recognizerType = type) }
    }
}
