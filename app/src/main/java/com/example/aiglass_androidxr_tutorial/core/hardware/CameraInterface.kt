package com.example.aiglass_androidxr_tutorial.core.hardware

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import android.util.Size
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.example.aiglass_androidxr_tutorial.R
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class CameraInterface(
    private val context: Context,
    private val cameraContext: Context,
    private val onPhotoSaved: (Uri) -> Unit,
    private val onError: (String) -> Unit
) : DefaultLifecycleObserver {

    private var imageCapture: ImageCapture? = null
    private var cameraProvider: ProcessCameraProvider? = null
    private val cameraExecutor: ExecutorService = Executors.newSingleThreadExecutor()
    private var pendingTakePhoto = false

    override fun onStart(owner: LifecycleOwner) {
        super.onStart(owner)
        initialize(owner)
    }

    private fun initialize(lifecycleOwner: LifecycleOwner) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(cameraContext)
        cameraProviderFuture.addListener({
            try {
                val provider = cameraProviderFuture.get()
                cameraProvider = provider

                val resolutionSelector = ResolutionSelector.Builder()
                    .setResolutionStrategy(
                        ResolutionStrategy(
                            Size(1920, 1080),
                            ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER
                        )
                    )
                    .setAspectRatioStrategy(AspectRatioStrategy.RATIO_16_9_FALLBACK_AUTO_STRATEGY)
                    .build()

                imageCapture = ImageCapture.Builder()
                    .setResolutionSelector(resolutionSelector)
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .build()

                provider.unbindAll()
                provider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    imageCapture
                )

                Log.d(TAG, "Camera initialized successfully")

                if (pendingTakePhoto) {
                    pendingTakePhoto = false
                    takePhoto()
                }
            } catch (e: Exception) {
                pendingTakePhoto = false
                Log.e(TAG, "Camera initialization failed", e)
                onError("Camera initialization failed: ${e.message}")
            }
        }, ContextCompat.getMainExecutor(context))
    }

    fun takePhoto() {
        val capture = imageCapture
        if (capture == null) {
            // カメラ初期化中の場合はリクエストを保留し、初期化完了後に自動実行する
            pendingTakePhoto = true
            Log.d(TAG, "Camera not ready yet, queuing photo request")
            return
        }

        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US)
            .format(System.currentTimeMillis())
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, "AIGlasses_$timestamp")
            put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
            put(
                MediaStore.MediaColumns.RELATIVE_PATH,
                "${Environment.DIRECTORY_PICTURES}/AIGlasses"
            )
        }

        val outputOptions = ImageCapture.OutputFileOptions.Builder(
            cameraContext.contentResolver,
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            contentValues
        ).build()

        capture.takePicture(
            outputOptions,
            cameraExecutor,
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    val savedUri = output.savedUri
                    Log.d(TAG, "Photo saved: $savedUri")
                    if (savedUri != null) {
                        onPhotoSaved(savedUri)
                    } else {
                        onError("Photo saved but URI is null")
                    }
                }

                override fun onError(exception: ImageCaptureException) {
                    Log.e(TAG, "Photo capture failed", exception)
                    this@CameraInterface.onError(
                        "${context.getString(R.string.photo_error)}: ${exception.message}"
                    )
                }
            }
        )
    }

    override fun onStop(owner: LifecycleOwner) {
        super.onStop(owner)
        imageCapture = null
        cameraProvider?.unbindAll()
        Log.d(TAG, "Camera unbound")
    }

    override fun onDestroy(owner: LifecycleOwner) {
        super.onDestroy(owner)
        cameraExecutor.shutdown()
        Log.d(TAG, "Camera executor shutdown")
    }

    companion object {
        private const val TAG = "CameraInterface"
    }
}
