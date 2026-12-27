package com.yoyoh.noiseairwave.ble

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Handler
import android.os.Looper
import com.yoyoh.noiseairwave.bluetooth.HeadphoneState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Scans for BLE peripherals and keeps the GATT client. The headset is highlighted in the result
 * list but every device is shown, which is useful while reverse engineering the protocol.
 */
class BleRepository(
    private val context: Context,
    private val onLog: (LogEntry) -> Unit,
    private val onBatteryLevel: (Int) -> Unit,
) {

    private val main = Handler(Looper.getMainLooper())

    private val adapter: BluetoothAdapter? =
        (context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter

    private val _devices = MutableStateFlow<List<ScannedDevice>>(emptyList())
    val devices: StateFlow<List<ScannedDevice>> = _devices.asStateFlow()

    private val _scanning = MutableStateFlow(false)
    val scanning: StateFlow<Boolean> = _scanning.asStateFlow()

    val gatt = BleGattClient(context, onLog, onBatteryLevel)

    private val scanResults = LinkedHashMap<String, ScanResult>()
    private var scanActive = false

    private val bluetoothStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action != BluetoothAdapter.ACTION_STATE_CHANGED) return
            when (intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)) {
                BluetoothAdapter.STATE_OFF -> {
                    stopScan()
                    logSystem("Bluetooth turned off")
                }
                BluetoothAdapter.STATE_ON -> logSystem("Bluetooth turned on")
            }
        }
    }

    fun registerBluetoothStateListener() {
        val filter = IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(bluetoothStateReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            context.registerReceiver(bluetoothStateReceiver, filter)
        }
    }

    fun unregisterBluetoothStateListener() {
        runCatching { context.unregisterReceiver(bluetoothStateReceiver) }
    }

    fun isBluetoothEnabled(): Boolean = adapter?.isEnabled == true

    @SuppressLint("MissingPermission")
    fun startScan() {
        val scanner = adapter?.bluetoothLeScanner
        if (scanner == null) {
            logSystem("Bluetooth LE scanner unavailable (adapter off or missing)")
            return
        }
        if (scanActive) return

        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()

        try {
            scanner.startScan(null, settings, scanCallback)
            scanActive = true
            _scanning.value = true
            logSystem("BLE scan started")
        } catch (t: Throwable) {
            logSystem("Could not start scan: ${t.message}")
        }
    }

    @SuppressLint("MissingPermission")
    fun stopScan() {
        if (!scanActive) return
        runCatching { adapter?.bluetoothLeScanner?.stopScan(scanCallback) }
        scanActive = false
        _scanning.value = false
        logSystem("BLE scan stopped")
    }

    fun clearDevices() {
        scanResults.clear()
        _devices.value = emptyList()
    }

    @SuppressLint("MissingPermission")
    fun connect(address: String) {
        val device = adapter?.getRemoteDevice(address) ?: return
        stopScan()
        gatt.connect(device)
    }

    fun disconnect() {
        gatt.disconnect()
    }

    private fun handleScanResult(result: ScanResult) {
        val address = result.device.address
        val previous = scanResults[address]
        if (previous == null || result.rssi > previous.rssi) {
            scanResults[address] = result
        }
        publishDevices()
    }

    @SuppressLint("MissingPermission")
    private fun publishDevices() {
        val list = scanResults.values.mapNotNull { result ->
            val name = runCatching { adapter?.getRemoteDevice(result.device.address)?.name }.getOrNull()
                ?: result.scanRecord?.deviceName
            ScannedDevice(
                address = result.device.address,
                name = name,
                rssi = result.rssi,
                isTarget = HeadphoneState.isTarget(name),
            )
        }.sortedWith(
            compareByDescending<ScannedDevice> { it.isTarget }.thenByDescending { it.rssi },
        )
        _devices.value = list
    }

    private fun logSystem(message: String) {
        onLog(LogEntry(System.currentTimeMillis(), LogDirection.SYSTEM, "", message))
    }

    private val scanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            main.post { handleScanResult(result) }
        }

        override fun onBatchScanResults(results: MutableList<ScanResult>) {
            main.post { results.forEach { handleScanResult(it) } }
        }

        override fun onScanFailed(errorCode: Int) {
            main.post {
                scanActive = false
                _scanning.value = false
                logSystem("Scan failed: error $errorCode")
            }
        }
    }
}
