package com.yoyoh.noiseairwave

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.yoyoh.noiseairwave.service.HeadphoneService
import com.yoyoh.noiseairwave.ui.AppRoot
import com.yoyoh.noiseairwave.ui.rememberNotificationPermissionRequest
import com.yoyoh.noiseairwave.ui.theme.NoiseAirwaveTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NoiseAirwaveTheme {
                val mainViewModel: MainViewModel = viewModel()
                val settings by mainViewModel.settings.collectAsStateWithLifecycle()
                val requestNotificationPermission = rememberNotificationPermissionRequest()

                LaunchedEffect(settings.keepServiceRunning) {
                    if (settings.keepServiceRunning) {
                        requestNotificationPermission()
                        HeadphoneService.start(applicationContext)
                    } else {
                        HeadphoneService.stop(applicationContext)
                    }
                }

                AppRoot()
            }
        }
    }
}
