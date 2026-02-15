package com.example.aiglass_androidxr_tutorial.feature.glasses.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.xr.glimmer.Button
import androidx.xr.glimmer.Card
import androidx.xr.glimmer.GlimmerTheme
import androidx.xr.glimmer.Text
import androidx.xr.glimmer.surface
import com.example.aiglass_androidxr_tutorial.R

@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    recognizedText: String = "",
    isListening: Boolean = false,
    onStartListening: () -> Unit = {},
    onStopListening: () -> Unit = {},
    onTakePhoto: () -> Unit = {},
    lastPhotoStatus: String = "",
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
                Button(onClick = onClose) {
                    Text(stringResource(id = R.string.close))
                }
            }
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(recognizedText.ifEmpty { stringResource(id = R.string.hello_ai_glasses) })
                Spacer(modifier = Modifier.height(16.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (isListening) {
                        Button(onClick = onStopListening) {
                            Text(stringResource(id = R.string.stop_listening))
                        }
                    } else {
                        Button(onClick = onStartListening) {
                            Text(stringResource(id = R.string.start_listening))
                        }
                    }

                    Button(onClick = onTakePhoto) {
                        Text(stringResource(id = R.string.take_photo))
                    }
                }

                if (lastPhotoStatus.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(lastPhotoStatus)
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
