package com.example.aiglass_androidxr_tutorial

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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.xr.glimmer.Button
import androidx.xr.glimmer.Card
import androidx.xr.glimmer.GlimmerTheme
import androidx.xr.glimmer.Text
import androidx.xr.glimmer.surface
import androidx.xr.projected.experimental.ExperimentalProjectedApi
import androidx.xr.projected.permissions.ProjectedPermissionsRequestParams
import androidx.xr.projected.permissions.ProjectedPermissionsResultContract

@OptIn(ExperimentalProjectedApi::class)
class GlassesMainActivity : ComponentActivity() {
    companion object {
        private const val TAG = "GlassesMainActivity"
    }

    private lateinit var speechRecognizer: SpeechRecognizer
    private lateinit var audioInterface: AudioInterface

    private var recognizedText by mutableStateOf("")
    private var isListening by mutableStateOf(false)
    private var hasPermission by mutableStateOf(false)

    /** 権限状態は都度OSに問い合わせる（state変化に強い） */
    private fun isMicGranted(): Boolean =
        ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED

    /**
     * ✅ AI Glasses（projected）でのハードウェア権限要求は
     *    標準の RequestPermission ではなく ProjectedPermissionsResultContract を使う
     */
    private val requestProjectedPermissionsLauncher: ActivityResultLauncher<List<ProjectedPermissionsRequestParams>> =
        registerForActivityResult(ProjectedPermissionsResultContract()) { results ->
            val granted = results[Manifest.permission.RECORD_AUDIO] == true
            hasPermission = granted
            Log.d(TAG, "Projected RECORD_AUDIO result: $granted")

            if (granted) {
                recognizedText = "Microphone permission granted"
                startListening()
            } else {
                recognizedText = "Microphone permission denied"
                // 必須権限ならアプリを閉じる、などの判断も可能
                // finish()
            }
        }

    private fun requestAudioPermission() {
        // 画面なし/注視しづらいデバイスでは「ホスト側を見て」案内が親切
        try {
            audioInterface.speak("Please check your host device to grant microphone permission.")
        } catch (_: Exception) {
            // AudioInterfaceが未準備でもクラッシュしない
        }

        val params = ProjectedPermissionsRequestParams(
            permissions = listOf(Manifest.permission.RECORD_AUDIO),
            rationale = "音声認識のためにマイクへのアクセスが必要です。ホスト端末（スマートフォン）で許可してください。"
        )
        requestProjectedPermissionsLauncher.launch(listOf(params))
    }

    private val recognitionListener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            recognizedText = getString(R.string.speech_ready)
            Log.d(TAG, "onReadyForSpeech")
        }

        override fun onBeginningOfSpeech() {
            recognizedText = getString(R.string.listening)
            Log.d(TAG, "onBeginningOfSpeech")
        }

        override fun onRmsChanged(rmsdB: Float) {
            // ここで音量メータ表示なども可能
        }

        override fun onBufferReceived(buffer: ByteArray?) {
            // no-op
        }

        override fun onEndOfSpeech() {
            isListening = false
            Log.d(TAG, "onEndOfSpeech")
        }

        override fun onError(error: Int) {
            isListening = false
            val message = when (error) {
                SpeechRecognizer.ERROR_AUDIO -> "Audio recording error"
                SpeechRecognizer.ERROR_CLIENT -> "Client error"
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Insufficient permissions"
                SpeechRecognizer.ERROR_NETWORK -> "Network error"
                SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network timeout"
                SpeechRecognizer.ERROR_NO_MATCH -> "No speech match"
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Recognizer busy"
                SpeechRecognizer.ERROR_SERVER -> "Server error"
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech detected"
                else -> "Unknown error ($error)"
            }
            recognizedText = "${getString(R.string.speech_error)}: $message (code=$error)"
            Log.e(TAG, "onError: $message (code=$error)")
        }

        override fun onResults(results: Bundle?) {
            isListening = false
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            if (!matches.isNullOrEmpty()) {
                recognizedText = matches[0]
                Log.d(TAG, "onResults: $recognizedText")

                // まずASRの切り分け優先ならコメントアウト推奨
                // audioInterface.speak(matches[0])
            } else {
                recognizedText = "No results"
                Log.d(TAG, "onResults: empty")
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            if (!matches.isNullOrEmpty()) {
                recognizedText = matches[0]
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) {
            // no-op
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        audioInterface = AudioInterface(this, getString(R.string.hello_ai_glasses))
        lifecycle.addObserver(audioInterface)

        // 起動時の権限状態
        hasPermission = isMicGranted()
        Log.d(TAG, "onCreate: micGranted=$hasPermission")

        // SpeechRecognizer利用可否（falseなら端末/イメージ側の問題の可能性）
        val available = SpeechRecognizer.isRecognitionAvailable(this)
        Log.d(TAG, "isRecognitionAvailable=$available")
        if (!available) {
            recognizedText = getString(R.string.speech_not_available)
        }

        // エミュでは On-device recognizer が使えないことが多いので通常版
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this)
        speechRecognizer.setRecognitionListener(recognitionListener)

        setContent {
            GlimmerTheme {
                HomeScreen(
                    recognizedText = recognizedText,
                    isListening = isListening,
                    onStartListening = { onStartListeningClicked() },
                    onStopListening = { stopListening() },
                    onClose = { finish() }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // 設定変更があっても反映される
        hasPermission = isMicGranted()
        Log.d(TAG, "onResume: micGranted=$hasPermission")
    }

    private fun onStartListeningClicked() {
        // 標準の requestPermission は使わず、projected contract を使う
        if (isMicGranted()) {
            startListening()
        } else {
            recognizedText = "Requesting microphone permission..."
            requestAudioPermission()
        }
    }

    private fun startListening() {
        if (!isMicGranted()) {
            recognizedText = "Microphone permission denied"
            isListening = false
            return
        }

        // 連打で busy になるのを避ける
        speechRecognizer.cancel()

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)

            // 日本語固定したい場合（任意）
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ja-JP")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "ja-JP")
        }

        recognizedText = getString(R.string.speech_ready)
        speechRecognizer.startListening(intent)
        isListening = true
        Log.d(TAG, "startListening()")
    }

    private fun stopListening() {
        try {
            speechRecognizer.stopListening()
        } catch (e: Exception) {
            Log.w(TAG, "stopListening() failed: ${e.message}")
        }
        isListening = false
    }

    override fun onStop() {
        super.onStop()
        if (isListening) stopListening()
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

@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    recognizedText: String = "",
    isListening: Boolean = false,
    onStartListening: () -> Unit = {},
    onStopListening: () -> Unit = {},
    onClose: () -> Unit = {}
) {
    Box(
        modifier = modifier
            .surface(focusable = false)
            .fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Card(
            title = { Text(stringResource(id = R.string.app_name)) },
            action = {
                Button(onClick = { onClose() }) {
                    Text(stringResource(id = R.string.close))
                }
            }
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(recognizedText.ifEmpty { stringResource(id = R.string.hello_ai_glasses) })
                Spacer(modifier = Modifier.height(16.dp))

                if (isListening) {
                    Button(onClick = { onStopListening() }) {
                        Text(stringResource(id = R.string.stop_listening))
                    }
                } else {
                    Button(onClick = { onStartListening() }) {
                        Text(stringResource(id = R.string.start_listening))
                    }
                }
            }
        }
    }
}

@Preview(device = "id:ai_glasses_device", backgroundColor = 0x00FF00)
@Composable
fun DefaultPreview() {
    GlimmerTheme {
        HomeScreen()
    }
}
