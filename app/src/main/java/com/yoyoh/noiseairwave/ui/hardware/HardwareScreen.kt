package com.yoyoh.noiseairwave.ui.hardware

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yoyoh.noiseairwave.BleViewModel
import com.yoyoh.noiseairwave.ble.CharacteristicInfo
import com.yoyoh.noiseairwave.ble.LogDirection
import com.yoyoh.noiseairwave.ble.LogEntry
import com.yoyoh.noiseairwave.ble.ScannedDevice
import com.yoyoh.noiseairwave.ble.ServiceInfo
import com.yoyoh.noiseairwave.ble.parseHex
import com.yoyoh.noiseairwave.ui.components.ConnectionCard
import com.yoyoh.noiseairwave.ui.components.PresetChip
import com.yoyoh.noiseairwave.ui.design.NoiseColors
import com.yoyoh.noiseairwave.ui.design.NoiseEffects
import com.yoyoh.noiseairwave.ui.design.NoiseSpacing
import com.yoyoh.noiseairwave.ui.design.NoiseShapes
import com.yoyoh.noiseairwave.ui.design.NoiseTypography
import com.yoyoh.noiseairwave.ui.rememberPermissionRequest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// ---------------------------------------------------------------------------
// Type set per the approved plan: FontFamily.Default for UI / display type,
// FontFamily.Monospace for technical data (dB / Hz / %). Sizes, weights and
// letter-spacing come from NoiseTypography; no font files are bundled.
// ---------------------------------------------------------------------------

private val SectionTitle = TextStyle(
    fontFamily = FontFamily.Default,
    fontWeight = NoiseTypography.WeightSemiBold,
    fontSize = NoiseTypography.SizeHeadline,
    lineHeight = 30.sp,
    letterSpacing = 0.sp,
)

private val Body = TextStyle(
    fontFamily = FontFamily.Default,
    fontWeight = NoiseTypography.WeightRegular,
    fontSize = NoiseTypography.SizeBody,
    lineHeight = 22.sp,
)

private val Label = TextStyle(
    fontFamily = FontFamily.Default,
    fontWeight = NoiseTypography.WeightMedium,
    fontSize = NoiseTypography.SizeLabel,
    lineHeight = 16.sp,
)

private val Caption = TextStyle(
    fontFamily = FontFamily.Default,
    fontWeight = NoiseTypography.WeightMedium,
    fontSize = NoiseTypography.SizeCaption,
    lineHeight = 16.sp,
)

private val Data = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontWeight = NoiseTypography.WeightMedium,
    fontSize = NoiseTypography.SizeData,
    letterSpacing = NoiseTypography.LetterSpacingData,
)

private val DialogTitle = TextStyle(
    fontFamily = FontFamily.Default,
    fontWeight = NoiseTypography.WeightSemiBold,
    fontSize = NoiseTypography.SizeTitle,
    lineHeight = 24.sp,
)

// ---------------------------------------------------------------------------
// Section - full-width border-defined card on the 20dp canvas
// ---------------------------------------------------------------------------

@Composable
private fun Section(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(modifier = modifier) {
        Text(text = title, style = SectionTitle, color = NoiseColors.TextPrimary)
        Spacer(Modifier.height(NoiseSpacing.ElementGapSmall))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(NoiseColors.SurfaceRaised)
                .border(
                    1.dp,
                    NoiseColors.SurfaceBorder,
                    RoundedCornerShape(NoiseShapes.RadiusCard),
                )
        ) {
            Column(modifier = Modifier.padding(NoiseSpacing.CardPadding)) {
                content()
            }
        }
    }
}

@Composable
fun HardwareScreen(
    viewModel: BleViewModel,
    modifier: Modifier = Modifier,
) {
    val permissionRequest = rememberPermissionRequest()
    val devices by viewModel.devices.collectAsStateWithLifecycle()
    val scanning by viewModel.scanning.collectAsStateWithLifecycle()
    val gattStatus by viewModel.gattStatus.collectAsStateWithLifecycle()
    val services by viewModel.services.collectAsStateWithLifecycle()
    val logs by viewModel.logs.collectAsStateWithLifecycle()

    var selectedCharacteristic by remember { mutableStateOf<CharacteristicInfo?>(null) }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(NoiseSpacing.ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(NoiseSpacing.SectionGap),
    ) {
        if (!permissionRequest.allGranted) {
            PermissionBand(
                message = "Bluetooth permissions are needed to scan and connect to the headset.",
                onRequest = permissionRequest.request,
            )
        }

        // Top status band: connection dot, headset name, battery pill.
        ConnectionCard(
            deviceName = gattStatus.deviceName,
            isConnected = gattStatus.connected,
            batteryPercent = null,
            batterySource = null,
            lastEvent = null,
        )

        ScanBand(
            scanning = scanning,
            connected = gattStatus.connected,
            connecting = gattStatus.connecting,
            deviceName = gattStatus.deviceName,
            onStartScan = viewModel::startScan,
            onStopScan = viewModel::stopScan,
            onClear = viewModel::clearDevices,
            onDisconnect = viewModel::disconnect,
        )

        if (devices.isNotEmpty()) {
            DeviceList(devices = devices, onConnect = viewModel::connect)
        }

        if (services.isNotEmpty()) {
            GattServices(
                services = services,
                onSelect = { selectedCharacteristic = it },
                onRead = { serviceUuid, uuid -> viewModel.read(serviceUuid, uuid) },
            )
        }

        LogBand(logs = logs, onClear = viewModel::clearLogs)

        Spacer(Modifier.height(NoiseSpacing.M))
    }

    selectedCharacteristic?.let { characteristic ->
        HexSendDialog(
            characteristic = characteristic,
            onSend = { bytes, noResponse ->
                viewModel.write(
                    characteristic.serviceUuid,
                    characteristic.uuid,
                    bytes,
                    noResponse,
                )
            },
            onRead = {
                viewModel.read(characteristic.serviceUuid, characteristic.uuid)
            },
            onDismiss = { selectedCharacteristic = null },
        )
    }
}

// ---------------------------------------------------------------------------
// Sections
// ---------------------------------------------------------------------------

@Composable
private fun PermissionBand(message: String, onRequest: () -> Unit) {
    Section(title = "Permissions needed") {
        Text(text = message, style = Body, color = NoiseColors.TextSecondary)
        Spacer(Modifier.height(NoiseSpacing.ElementGap))
        Button(onClick = onRequest) {
            Text(text = "Grant permissions")
        }
    }
}

@Composable
private fun ScanBand(
    scanning: Boolean,
    connected: Boolean,
    connecting: Boolean,
    deviceName: String?,
    onStartScan: () -> Unit,
    onStopScan: () -> Unit,
    onClear: () -> Unit,
    onDisconnect: () -> Unit,
) {
    Section(title = "BLE inspector") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StateLight(connected = connected, connecting = connecting)
            Spacer(Modifier.width(NoiseSpacing.M))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = "BLE inspector", style = SectionTitle, color = NoiseColors.TextPrimary)
                Text(
                    text = when {
                        connecting -> "Connecting\u2026"
                        connected -> "Connected to ${deviceName ?: "device"}"
                        scanning -> "Scanning\u2026"
                        else -> "Idle"
                    },
                    style = Label,
                    color = NoiseColors.TextTertiary,
                )
            }
            if (scanning) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp))
            }
        }

        Spacer(Modifier.height(NoiseSpacing.ElementGap))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(NoiseSpacing.ElementGapSmall),
        ) {
            Button(
                onClick = { if (scanning) onStopScan() else onStartScan() },
            ) {
                Text(text = if (scanning) "Stop scan" else "Scan")
            }
            OutlinedButton(onClick = onClear) {
                Icon(imageVector = Icons.Filled.Refresh, contentDescription = null)
            }
            if (connected) {
                OutlinedButton(onClick = onDisconnect) {
                    Text(text = "Disconnect")
                }
            }
        }
    }
}

@Composable
private fun StateLight(connected: Boolean, connecting: Boolean) {
    val glow = when {
        connecting -> NoiseEffects.GlowAmber
        connected -> NoiseEffects.GlowCyan
        else -> NoiseColors.TextDisabled.copy(alpha = 0.25f)
    }
    Box(
        modifier = Modifier
            .size(NoiseSpacing.S)
            .background(glow, RoundedCornerShape(NoiseShapes.RadiusPill)),
    )
}

@Composable
private fun DeviceList(
    devices: List<ScannedDevice>,
    onConnect: (String) -> Unit,
) {
    Section(title = "Nearby devices") {
        devices.forEach { device ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onConnect(device.address) }
                    .padding(vertical = NoiseSpacing.ElementGapSmall),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = device.name ?: "Unknown device",
                        style = Body,
                        color = NoiseColors.TextPrimary,
                    )
                    Text(
                        text = "${device.address} \u00b7 ${device.rssi} dBm",
                        style = Data,
                        color = NoiseColors.TextTertiary,
                    )
                }
                if (device.isTarget) {
                    PresetChip(
                        label = "Headset",
                        isSelected = true,
                        onClick = { onConnect(device.address) },
                    )
                }
            }
        }
    }
}

@Composable
private fun GattServices(
    services: List<ServiceInfo>,
    onSelect: (CharacteristicInfo) -> Unit,
    onRead: (String, String) -> Unit,
) {
    Section(title = "GATT services") {
        services.forEach { service ->
            Column(modifier = Modifier.padding(bottom = NoiseSpacing.ElementGap)) {
                Text(text = service.uuid, style = Data, color = NoiseColors.TextTertiary)
                Spacer(Modifier.height(NoiseSpacing.XS))
                service.characteristics.forEach { characteristic ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                when {
                                    characteristic.isWritable -> onSelect(characteristic)
                                    characteristic.canRead -> onRead(
                                        characteristic.serviceUuid,
                                        characteristic.uuid,
                                    )
                                }
                            }
                            .padding(start = NoiseSpacing.ElementGap, top = NoiseSpacing.XS, bottom = NoiseSpacing.XS),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = characteristic.uuid,
                                style = Data,
                                color = NoiseColors.TextSecondary,
                            )
                            Text(
                                text = characteristic.propertyLabels.joinToString(" \u00b7 "),
                                style = Label,
                                color = NoiseColors.TextTertiary,
                            )
                        }
                        if (characteristic.isWritable || characteristic.canRead) {
                            Text(
                                text = if (characteristic.isWritable) "Send" else "Read",
                                style = Data,
                                color = NoiseColors.AccentCyan,
                            )
                        }
                    }
                }
            }
            HorizontalDivider(
                modifier = Modifier.padding(vertical = NoiseSpacing.ElementGapSmall),
                color = NoiseColors.SurfaceBorder,
            )
        }
    }
}

@Composable
private fun LogBand(logs: List<LogEntry>, onClear: () -> Unit) {
    Section(title = "Log") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = "Log", style = SectionTitle, color = NoiseColors.TextPrimary)
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onClear) {
                Text(text = "Clear")
            }
        }

        if (logs.isEmpty()) {
            Text(
                text = "Notifications and commands will show up here.",
                style = Label,
                color = NoiseColors.TextTertiary,
            )
        } else {
            LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                items(logs) { entry -> LogRow(entry) }
            }
        }
    }
}

@Composable
private fun LogRow(entry: LogEntry) {
    val color = when (entry.direction) {
        LogDirection.TX -> NoiseColors.AccentCyan
        LogDirection.RX -> NoiseColors.AccentGreen
        LogDirection.SYSTEM -> NoiseColors.TextTertiary
    }
    val marker = when (entry.direction) {
        LogDirection.TX -> "TX"
        LogDirection.RX -> "RX"
        LogDirection.SYSTEM -> "--"
    }
    Column(modifier = Modifier.padding(vertical = NoiseSpacing.XS)) {
        Text(
            text = "${TIME_FORMAT.format(Date(entry.timestamp))}  $marker",
            style = Caption,
            color = color,
        )
        Text(text = entry.payload, style = Data, color = NoiseColors.TextSecondary)
    }
}

// ---------------------------------------------------------------------------
// Dialogs
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HexSendDialog(
    characteristic: CharacteristicInfo,
    onSend: (ByteArray, Boolean) -> Unit,
    onRead: () -> Unit,
    onDismiss: () -> Unit,
) {
    var hexInput by remember { mutableStateOf("") }
    var noResponse by remember { mutableStateOf(characteristic.canWriteNoResponse) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = "Send command", style = DialogTitle, color = NoiseColors.TextPrimary)
        },
        text = {
            Column {
                Text(text = characteristic.uuid, style = Data, color = NoiseColors.TextSecondary)
                Spacer(Modifier.height(NoiseSpacing.ElementGap))
                OutlinedTextField(
                    value = hexInput,
                    onValueChange = {
                        hexInput = it
                        error = null
                    },
                    label = { Text(text = "Hex bytes", style = Label, color = NoiseColors.TextTertiary) },
                    placeholder = { Text(text = "AA 01 02", style = Label, color = NoiseColors.TextTertiary) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (error != null) {
                    Text(text = error!!, style = Label, color = NoiseColors.AccentRed)
                }
                if (characteristic.canWriteNoResponse) {
                    Row(
                        modifier = Modifier.padding(top = NoiseSpacing.ElementGapSmall),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Switch(checked = noResponse, onCheckedChange = { noResponse = it })
                        Spacer(Modifier.width(NoiseSpacing.S))
                        Text(
                            text = "Write without response",
                            style = Body,
                            color = NoiseColors.TextSecondary,
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val bytes = parseHex(hexInput)
                    if (bytes == null) {
                        error = "Enter an even number of hex digits"
                    } else {
                        onSend(bytes, noResponse)
                        onDismiss()
                    }
                },
            ) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Filled.Send, contentDescription = null)
                    Spacer(Modifier.width(NoiseSpacing.XS))
                    Text(text = "Send")
                }
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onRead) { Text(text = "Read") }
                TextButton(onClick = onDismiss) { Text(text = "Cancel") }
            }
        },
    )
}

private val TIME_FORMAT = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)
