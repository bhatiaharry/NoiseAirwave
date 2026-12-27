package com.yoyoh.noiseairwave

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.yoyoh.noiseairwave.ble.BleRepository
import com.yoyoh.noiseairwave.ble.LogDirection
import com.yoyoh.noiseairwave.ble.LogEntry
import com.yoyoh.noiseairwave.bluetooth.HeadphoneState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** View model of the BLE / SPP hardware explorer tab. */
class BleViewModel(application: Application) : AndroidViewModel(application) {

    private val _logs = MutableStateFlow<List<LogEntry>>(emptyList())

    private val repository = BleRepository(
        context = application,
        onLog = { entry -> appendLog(entry) },
        onBatteryLevel = { percent ->
            HeadphoneState.update {
                it.copy(batteryPercent = percent, batterySource = "BLE battery service (0x2A19)")
            }
        },
    )

    val devices = repository.devices
    val scanning = repository.scanning
    val gattStatus = repository.gatt.status
    val services = repository.gatt.services
    val logs: StateFlow<List<LogEntry>> = _logs.asStateFlow()

    init {
        repository.registerBluetoothStateListener()
    }

    fun startScan() = repository.startScan()

    fun stopScan() = repository.stopScan()

    fun clearDevices() = repository.clearDevices()

    fun connect(address: String) = repository.connect(address)

    fun disconnect() = repository.disconnect()

    fun write(serviceUuid: String, characteristicUuid: String, bytes: ByteArray, writeNoResponse: Boolean) {
        repository.gatt.write(serviceUuid, characteristicUuid, bytes, writeNoResponse)
    }

    fun read(serviceUuid: String, characteristicUuid: String) {
        repository.gatt.read(serviceUuid, characteristicUuid)
    }

    fun clearLogs() {
        _logs.value = emptyList()
    }

    private fun appendLog(entry: LogEntry) {
        val updated = _logs.value + entry
        _logs.value = if (updated.size > MAX_LOG_ENTRIES) {
            updated.subList(updated.size - MAX_LOG_ENTRIES, updated.size)
        } else {
            updated
        }
    }

    companion object {
        private const val MAX_LOG_ENTRIES = 500
    }
}
