package com.example.aiglass_androidxr_tutorial.feature.glasses.aiglasses

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.xr.glimmer.GlimmerTheme
import androidx.xr.projected.ProjectedContext
import androidx.xr.projected.experimental.ExperimentalProjectedApi
import androidx.xr.projected.permissions.ProjectedPermissionsRequestParams
import androidx.xr.projected.permissions.ProjectedPermissionsResultContract
import com.example.aiglass_androidxr_tutorial.R
import com.example.aiglass_androidxr_tutorial.core.hardware.AudioInterface
import com.example.aiglass_androidxr_tutorial.core.hardware.CameraInterface
import com.example.aiglass_androidxr_tutorial.feature.glasses.aiglasses.ui.HomeScreen
import com.example.aiglass_androidxr_tutorial.feature.glasses.shared.GlassesViewModel

@OptIn(ExperimentalProjectedApi::class)
class AiGlassesActivity : ComponentActivity() {
    companion object {
        private const val TAG = "AiGlassesActivity"
    }

    private val viewModel: GlassesViewModel by viewModels()

    private lateinit var speechRecognizer: SpeechRecognizer
    private lateinit var audioInterface: AudioInterface
    private lateinit var cameraInterface: CameraInterface
    private var usingOnDevice = false

    // ── 権限チェック ────────────────────────────────────────

    private fun isMicGranted(): Boolean =
        ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED

    private fun isCameraGranted(): Boolean =
        ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED

    // ── 権限リクエスト（ProjectedPermissionsResultContract）──

    private val micPermissionLauncher: ActivityResultLauncher<List<ProjectedPermissionsRequestParams>> =
        registerForActivityResult(ProjectedPermissionsResultContract()) { results ->
            val granted = results[Manifest.permission.RECORD_AUDIO] == true
            Log.d(TAG, "Projected RECORD_AUDIO result: $granted")
            if (granted) {
                viewModel.updateRecognizedText(getString(R.string.mic_permission_granted))
                startListening()
            } else {
                viewModel.updateRecognizedText(getString(R.string.mic_permission_denied))
            }
        }

    private val cameraPermissionLauncher: ActivityResultLauncher<List<ProjectedPermissionsRequestParams>> =
        registerForActivityResult(ProjectedPermissionsResultContract()) { results ->
            val granted = results[Manifest.permission.CAMERA] == true
            Log.d(TAG, "Projected CAMERA result: $granted")
            if (granted) {
                viewModel.updatePhotoStatus(getString(R.string.camera_permission_granted))
                cameraInterface.takePhoto()
            } else {
                viewModel.updatePhotoStatus(getString(R.string.camera_permission_denied))
            }
        }

    private fun requestMicPermission() {
        try {
            audioInterface.speak("Please check your host device to grant microphone permission.")
        } catch (_: Exception) { }

        micPermissionLauncher.launch(
            listOf(
                ProjectedPermissionsRequestParams(
                    permissions = listOf(Manifest.permission.RECORD_AUDIO),
                    rationale = "音声認識のためにマイクへのアクセスが必要です。ホスト端末（スマートフォン）で許可してください。"
                )
            )
        )
    }

    private fun requestCameraPermission() {
        try {
            audioInterface.speak("Please check your host device to grant camera permission.")
        } catch (_: Exception) { }

        cameraPermissionLauncher.launch(
            listOf(
                ProjectedPermissionsRequestParams(
                    permissions = listOf(Manifest.permission.CAMERA),
                    rationale = "写真撮影のためにカメラへのアクセスが必要です。ホスト端末（スマートフォン）で許可してください。"
                )
            )
        )
    }

    // ── UIイベントハンドラ ──────────────────────────────────

    private fun onStartListeningClicked() {
        if (isMicGranted()) {
            startListening()
        } else {
            viewModel.updateRecognizedText(getString(R.string.mic_permission_requesting))
            requestMicPermission()
        }
    }

    private fun onTakePhotoClicked() {
        if (isCameraGranted()) {
            cameraInterface.takePhoto()
        } else {
            viewModel.updatePhotoStatus(getString(R.string.camera_permission_requesting))
            requestCameraPermission()
        }
    }

    // ── 音声認識 ───────────────────────────────────────────

    private val recognitionListener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            viewModel.updateRecognizedText(getString(R.string.speech_ready))
            Log.d(TAG, "onReadyForSpeech")
        }

        override fun onBeginningOfSpeech() {
            viewModel.updateRecognizedText(getString(R.string.listening))
            Log.d(TAG, "onBeginningOfSpeech")
        }

        override fun onRmsChanged(rmsdB: Float) {
            viewModel.updateRmsLevel(rmsdB)
            Log.d(TAG, "rms=$rmsdB")
        }

        override fun onBufferReceived(buffer: ByteArray?) = Unit

        override fun onEndOfSpeech() {
            viewModel.setListening(false)
            Log.d(TAG, "onEndOfSpeech")
        }

        override fun onError(error: Int) {
            viewModel.setListening(false)

            // TODO: フォールバック無効化中（Glasses マイク確認のため）
            // if (usingOnDevice && (error == SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED
            //             || error == SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE)
            // ) {
            //     Log.w(TAG, "On-device recognizer language error (code=$error), falling back to network recognizer")
            //     switchToNetworkRecognizer()
            //     startListening()
            //     return
            // }

            val message = speechErrorMessage(error)
            viewModel.updateRecognizedText("${getString(R.string.speech_error)}: $message (code=$error)")
            Log.e(TAG, "onError: $message (code=$error)")
        }

        override fun onResults(results: Bundle?) {
            viewModel.setListening(false)
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            if (!matches.isNullOrEmpty()) {
                viewModel.updateRecognizedText(matches[0])
                Log.d(TAG, "onResults: ${matches[0]}")
            } else {
                viewModel.updateRecognizedText(getString(R.string.no_results))
                Log.d(TAG, "onResults: empty")
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            if (!matches.isNullOrEmpty()) {
                viewModel.updateRecognizedText(matches[0])
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }

    private fun speechErrorMessage(error: Int): String = when (error) {
        SpeechRecognizer.ERROR_AUDIO -> "Audio recording error"
        SpeechRecognizer.ERROR_CLIENT -> "Client error"
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Insufficient permissions"
        SpeechRecognizer.ERROR_NETWORK -> "Network error"
        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network timeout"
        SpeechRecognizer.ERROR_NO_MATCH -> "No speech match"
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Recognizer busy"
        SpeechRecognizer.ERROR_SERVER -> "Server error"
        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech detected"
        SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED -> "Language not supported"
        SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE -> "Language unavailable"
        else -> "Unknown error ($error)"
    }

    private fun startListening() {
        if (!isMicGranted()) {
            viewModel.updateRecognizedText(getString(R.string.mic_permission_denied))
            viewModel.setListening(false)
            return
        }

        speechRecognizer.cancel()

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-US")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }

        viewModel.updateRecognizedText(getString(R.string.speech_ready))
        speechRecognizer.startListening(intent)
        viewModel.setListening(true)
        Log.d(TAG, "startListening()")
    }

    private fun stopListening() {
        try {
            speechRecognizer.stopListening()
        } catch (e: Exception) {
            Log.w(TAG, "stopListening() failed: ${e.message}")
        }
        viewModel.setListening(false)
    }

    /**
     * ネットワーク版 SpeechRecognizer を host device context 経由で作成する。
     *
     * エミュレーターでは Glasses 側にマイクが存在しないため、Phone のマイクを使う
     * 必要がある。createHostDeviceContext で取得した Context は Phone のハードウェアに
     * ルーティングされるが、SpeechRecognizer の内部権限チェック
     * (checkCallingOrSelfPermission) が host context に対して DENIED を返す。
     * アプリ自体は RECORD_AUDIO 許可済みなので、この不整合を PermissionBridgeContext で補正する。
     */
    private fun initNetworkRecognizer() {
        val networkAvailable = SpeechRecognizer.isRecognitionAvailable(this)
        Log.d(TAG, "isRecognitionAvailable=$networkAvailable")
        if (!networkAvailable) {
            viewModel.updateRecognizedText(getString(R.string.speech_not_available))
        }

        val hostContext = ProjectedContext.createHostDeviceContext(this)
        val recognizerContext = PermissionBridgeContext(hostContext, this)
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(recognizerContext)
        usingOnDevice = false
        speechRecognizer.setRecognitionListener(recognitionListener)
        viewModel.updateRecognizerType("network (host mic)")
        Log.d(TAG, "Using network speech recognizer with host device context")
    }

    private fun switchToNetworkRecognizer() {
        try {
            speechRecognizer.destroy()
        } catch (e: Exception) {
            Log.w(TAG, "destroy() during switch failed: ${e.message}")
        }
        initNetworkRecognizer()
    }

    // ── ライフサイクル ──────────────────────────────────────

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        audioInterface = AudioInterface(this, getString(R.string.hello_ai_glasses))
        lifecycle.addObserver(audioInterface)

        val hostContext = ProjectedContext.createHostDeviceContext(this)
        cameraInterface = CameraInterface(
            context = this,
            cameraContext = hostContext,
            onPhotoSaved = { uri ->
                viewModel.updatePhotoStatus("${getString(R.string.photo_saved)}: $uri")
                Log.d(TAG, "Photo saved: $uri")
            },
            onError = { message ->
                viewModel.updatePhotoStatus(message)
                Log.e(TAG, "Camera error: $message")
            }
        )
        lifecycle.addObserver(cameraInterface)

        initSpeechRecognizer()

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            GlimmerTheme {
                HomeScreen(
                    recognizedText = uiState.recognizedText,
                    isListening = uiState.isListening,
                    onStartListening = ::onStartListeningClicked,
                    onStopListening = ::stopListening,
                    onTakePhoto = ::onTakePhotoClicked,
                    lastPhotoStatus = uiState.lastPhotoStatus,
                    rmsLevel = uiState.rmsLevel,
                    recognizerType = uiState.recognizerType,
                    onClose = ::finish
                )
            }
        }
    }

    private fun initSpeechRecognizer() {
        // Glasses マイク確認用: ネットワーク版を this (Glasses context) で作成
        val networkAvailable = SpeechRecognizer.isRecognitionAvailable(this)
        Log.d(TAG, "isRecognitionAvailable=$networkAvailable")
        if (!networkAvailable) {
            viewModel.updateRecognizedText(getString(R.string.speech_not_available))
        }
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this)
        usingOnDevice = false
        viewModel.updateRecognizerType("network (glasses mic)")
        Log.d(TAG, "Using network speech recognizer with glasses context")
        speechRecognizer.setRecognitionListener(recognitionListener)
    }

    override fun onStop() {
        super.onStop()
        if (viewModel.uiState.value.isListening) stopListening()
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            speechRecognizer.destroy()
        } catch (e: Exception) {
            Log.w(TAG, "destroy() failed: ${e.message}")
        }
    }
}
