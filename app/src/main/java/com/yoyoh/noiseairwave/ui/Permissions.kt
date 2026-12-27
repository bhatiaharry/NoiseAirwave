package com.yoyoh.noiseairwave.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat

/**
 * Bluetooth permissions differ per Android version: Android 12+ uses the runtime BLUETOOTH_*
 * permissions, Android 11 and below need a location permission for BLE scanning.
 */
fun requiredBluetoothPermissions(): List<String> = buildList {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        add(Manifest.permission.BLUETOOTH_CONNECT)
        add(Manifest.permission.BLUETOOTH_SCAN)
    } else {
        add(Manifest.permission.ACCESS_FINE_LOCATION)
    }
}

fun hasPermission(context: Context, permission: String): Boolean =
    ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

fun hasAllPermissions(context: Context, permissions: List<String>): Boolean =
    permissions.all { hasPermission(context, it) }

/** Remembers the permission state and provides a launcher for the missing permissions. */
@Composable
fun rememberPermissionRequest(): PermissionRequest {
    val context = LocalContext.current
    val permissions = remember { requiredBluetoothPermissions() }
    var granted by remember { mutableStateOf(hasAllPermissions(context, permissions)) }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        granted = permissions.all { result[it] == true || hasPermission(context, it) }
    }

    return PermissionRequest(
        permissions = permissions,
        allGranted = granted,
        request = {
            launcher.launch(permissions.toTypedArray())
        },
    )
}

data class PermissionRequest(
    val permissions: List<String>,
    val allGranted: Boolean,
    val request: () -> Unit,
)

/** Asks for POST_NOTIFICATIONS once, needed for the foreground service notification on Android 13+. */
@Composable
fun rememberNotificationPermissionRequest(): () -> Unit {
    val context = LocalContext.current
    var granted by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                hasPermission(context, Manifest.permission.POST_NOTIFICATIONS),
        )
    }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted = it }
    return {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !granted) {
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
