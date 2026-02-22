package com.example.aiglass_androidxr_tutorial.feature.phone.ui

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.xr.projected.ProjectedContext
import androidx.xr.projected.experimental.ExperimentalProjectedApi
import com.example.aiglass_androidxr_tutorial.R
import com.example.aiglass_androidxr_tutorial.feature.glasses.aiglasses.AiGlassesActivity

@OptIn(ExperimentalProjectedApi::class)
@Composable
fun ConnectionScreen() {
    val context = LocalContext.current
    Scaffold { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = stringResource(id = R.string.hello_ai_glasses),
                style = MaterialTheme.typography.titleLarge
            )
            Spacer(modifier = Modifier.height(32.dp))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                val scope = rememberCoroutineScope()
                val isGlassesConnected by ProjectedContext.isProjectedDeviceConnected(
                    context,
                    scope.coroutineContext
                ).collectAsStateWithLifecycle(initialValue = false)

                // Phone 側で標準の RECORD_AUDIO 権限を取得してから Glasses Activity を起動する。
                // ProjectedPermissionsResultContract だけでは標準の Android 権限システムに
                // 反映されず、host device context 経由の SpeechRecognizer が権限エラーになるため。
                val launchGlasses = {
                    val options = ProjectedContext.createProjectedActivityOptions(context)
                    val intent = Intent(context, AiGlassesActivity::class.java)
                    context.startActivity(intent, options.toBundle())
                }
                val permissionLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestMultiplePermissions()
                ) { _ ->
                    // 許可/拒否にかかわらず Glasses Activity を起動
                    // (Glasses 側でも ProjectedPermissionsResultContract で再度要求する)
                    launchGlasses()
                }

                Button(
                    onClick = {
                        permissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.RECORD_AUDIO,
                                Manifest.permission.CAMERA
                            )
                        )
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isGlassesConnected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                    ),
                    enabled = isGlassesConnected
                ) {
                    Text(
                        text = stringResource(id = R.string.launch),
                        style = MaterialTheme.typography.headlineMedium
                    )
                }
                Spacer(modifier = Modifier.height(32.dp))
                Text(
                    text = stringResource(id = R.string.status_prefix) + if (isGlassesConnected) stringResource(
                        id = R.string.status_connected
                    ) else stringResource(id = R.string.status_disconnected),
                    style = MaterialTheme.typography.titleMedium
                )
            } else {
                Text(
                    text = stringResource(id = R.string.unsupported_android_version),
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun ConnectionScreenPreview() {
    ConnectionScreen()
}
