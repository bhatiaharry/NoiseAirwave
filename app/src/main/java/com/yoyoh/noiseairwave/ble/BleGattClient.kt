package com.yoyoh.noiseairwave.ble

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothGattService
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Connection state of the GATT link to the headset. */
data class GattStatus(
    val connected: Boolean = false,
    val connecting: Boolean = false,
    val deviceName: String? = null,
    val address: String? = null,
    val servicesDiscovered: Boolean = false,
    val lastError: String? = null,
)

/**
 * Owns the GATT connection: service discovery, notification subscription and raw writes.
 * All callbacks are marshalled onto the main thread because the Bluetooth stack delivers them on
 * a binder thread.
 */
@SuppressLint("MissingPermission")
class BleGattClient(
    private val context: Context,
    private val onLog: (LogEntry) -> Unit,
    private val onBatteryLevel: (Int) -> Unit,
) {

    private val main = Handler(Looper.getMainLooper())

    private val _status = MutableStateFlow(GattStatus())
    val status: StateFlow<GattStatus> = _status.asStateFlow()

    private val _services = MutableStateFlow<List<ServiceInfo>>(emptyList())
    val services: StateFlow<List<ServiceInfo>> = _services.asStateFlow()

    private var gatt: BluetoothGatt? = null
    private val pendingWrites = ArrayDeque<PendingWrite>()
    private var writeInFlight = false

    private data class PendingWrite(
        val serviceUuid: String,
        val characteristicUuid: String,
        val bytes: ByteArray,
        val writeNoResponse: Boolean,
    )

    fun connect(device: BluetoothDevice) {
        disconnect()
        _status.value = GattStatus(
            connecting = true,
            deviceName = runCatching { device.name }.getOrNull(),
            address = device.address,
        )
        log(LogDirection.SYSTEM, "Connecting to ${device.address}")
        gatt = device.connectGatt(context, false, gattCallback, BluetoothDevice.TRANSPORT_LE)
    }

    fun disconnect() {
        gatt?.let { current ->
            runCatching { current.disconnect() }
            runCatching { current.close() }
        }
        gatt = null
        pendingWrites.clear()
        writeInFlight = false
        _services.value = emptyList()
        _status.value = GattStatus()
    }

    /** Queues a raw write to a characteristic. */
    fun write(serviceUuid: String, characteristicUuid: String, bytes: ByteArray, writeNoResponse: Boolean) {
        val request = PendingWrite(serviceUuid, characteristicUuid, bytes, writeNoResponse)
        if (writeInFlight) {
            pendingWrites.addLast(request)
            log(LogDirection.SYSTEM, "Queued ${bytes.size} byte write")
        } else {
            startWrite(request)
        }
    }

    /** Reads a characteristic value. */
    fun read(serviceUuid: String, characteristicUuid: String) {
        val current = gatt ?: return
        val characteristic = findCharacteristic(serviceUuid, characteristicUuid) ?: run {
            log(LogDirection.SYSTEM, "Characteristic $characteristicUuid not found")
            return
        }
        log(LogDirection.SYSTEM, "Reading $characteristicUuid")
        runCatching { current.readCharacteristic(characteristic) }
    }

    private fun startWrite(request: PendingWrite) {
        val current = gatt
        if (current == null) {
            log(LogDirection.SYSTEM, "Not connected, write dropped")
            return
        }
        val characteristic = findCharacteristic(request.serviceUuid, request.characteristicUuid)
        if (characteristic == null) {
            log(LogDirection.SYSTEM, "Characteristic ${request.characteristicUuid} not found")
            return
        }
        if (!characteristic.isWritable(request.writeNoResponse)) {
            log(LogDirection.SYSTEM, "Characteristic ${request.characteristicUuid} is not writable")
            return
        }

        writeInFlight = true
        val writeType = if (request.writeNoResponse) {
            BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
        } else {
            BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
        }
        characteristic.writeType = writeType
        @Suppress("DEPRECATION")
        val value = characteristic.value
        @Suppress("DEPRECATION")
        characteristic.value = request.bytes

        val started = runCatching { current.writeCharacteristic(characteristic) }.getOrDefault(false)
        if (!started) {
            @Suppress("DEPRECATION")
            characteristic.value = value
            writeInFlight = false
            log(LogDirection.SYSTEM, "Write rejected by the stack")
            drainQueue()
        } else {
            log(LogDirection.TX, "${request.characteristicUuid} ${request.bytes.toHex()}")
            if (request.writeNoResponse) {
                // No response is expected, so the queue is free right away.
                writeInFlight = false
                drainQueue()
            }
        }
    }

    private fun drainQueue() {
        if (writeInFlight) return
        val next = pendingWrites.removeFirstOrNull() ?: return
        startWrite(next)
    }

    private fun findCharacteristic(serviceUuid: String, characteristicUuid: String): BluetoothGattCharacteristic? {
        val current = gatt ?: return null
        val service = runCatching { current.getService(java.util.UUID.fromString(serviceUuid)) }.getOrNull()
            ?: current.services?.firstOrNull { it.uuid.toString().equals(serviceUuid, ignoreCase = true) }
            ?: return null
        return runCatching { service.getCharacteristic(java.util.UUID.fromString(characteristicUuid)) }.getOrNull()
            ?: service.characteristics?.firstOrNull { it.uuid.toString().equals(characteristicUuid, ignoreCase = true) }
    }

    private fun BluetoothGattCharacteristic.isWritable(noResponse: Boolean): Boolean = when {
        noResponse -> properties and BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE != 0
        else -> properties and BluetoothGattCharacteristic.PROPERTY_WRITE != 0
    }

    private fun subscribeToNotifications(service: BluetoothGattService) {
        val current = gatt ?: return
        for (characteristic in service.characteristics ?: emptyList()) {
            val wantsNotify = characteristic.properties and BluetoothGattCharacteristic.PROPERTY_NOTIFY != 0
            val wantsIndicate = characteristic.properties and BluetoothGattCharacteristic.PROPERTY_INDICATE != 0
            if (!wantsNotify && !wantsIndicate) continue
            runCatching { current.setCharacteristicNotification(characteristic, true) }
            val descriptor = characteristic.clientConfigDescriptor() ?: continue
            val value = if (wantsIndicate) {
                BluetoothGattDescriptor.ENABLE_INDICATION_VALUE
            } else {
                BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
            }
            @Suppress("DEPRECATION")
            descriptor.value = value
            runCatching { current.writeDescriptor(descriptor) }
        }
    }

    private fun log(direction: LogDirection, message: String) {
        onLog(LogEntry(System.currentTimeMillis(), direction, "", message))
    }

    private val gattCallback = object : BluetoothGattCallback() {

        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            main.post {
                if (newState == BluetoothProfile.STATE_CONNECTED && status == BluetoothGatt.GATT_SUCCESS) {
                    _status.value = _status.value.copy(
                        connected = true,
                        connecting = false,
                        lastError = null,
                    )
                    log(LogDirection.SYSTEM, "Connected, discovering services")
                    runCatching { gatt.discoverServices() }
                } else {
                    val reason = if (status != BluetoothGatt.GATT_SUCCESS) "status $status" else "state $newState"
                    log(LogDirection.SYSTEM, "Disconnected ($reason)")
                    _status.value = _status.value.copy(
                        connected = false,
                        connecting = false,
                        servicesDiscovered = false,
                        lastError = reason,
                    )
                }
            }
        }

        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            main.post {
                if (status != BluetoothGatt.GATT_SUCCESS) {
                    log(LogDirection.SYSTEM, "Service discovery failed: status $status")
                    _status.value = _status.value.copy(lastError = "Service discovery failed ($status)")
                    return@post
                }
                val discovered = gatt.services?.map { it.toServiceInfo() } ?: emptyList()
                _services.value = discovered
                _status.value = _status.value.copy(servicesDiscovered = true)
                log(LogDirection.SYSTEM, "Discovered ${discovered.size} services")

                gatt.services?.forEach { service -> subscribeToNotifications(service) }

                // A BLE battery service characteristic gives us the headset battery level.
                val battery = runCatching {
                    gatt.getService(java.util.UUID.fromString(BATTERY_SERVICE_UUID))
                }.getOrNull()?.getCharacteristic(java.util.UUID.fromString(BATTERY_LEVEL_UUID))
                if (battery != null) {
                    runCatching { gatt.readCharacteristic(battery) }
                }
            }
        }

        override fun onCharacteristicRead(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray,
            status: Int,
        ) {
            main.post { handleValue(characteristic, value, status) }
        }

        @Suppress("DEPRECATION")
        override fun onCharacteristicRead(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            status: Int,
        ) {
            main.post { handleValue(characteristic, characteristic.value, status) }
        }

        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray,
        ) {
            main.post { handleValue(characteristic, value, BluetoothGatt.GATT_SUCCESS) }
        }

        @Suppress("DEPRECATION")
        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
        ) {
            main.post { handleValue(characteristic, characteristic.value, BluetoothGatt.GATT_SUCCESS) }
        }

        override fun onCharacteristicWrite(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            status: Int,
        ) {
            main.post {
                writeInFlight = false
                if (status != BluetoothGatt.GATT_SUCCESS) {
                    log(LogDirection.SYSTEM, "Write failed: status $status")
                }
                drainQueue()
            }
        }

        override fun onDescriptorWrite(
            gatt: BluetoothGatt,
            descriptor: BluetoothGattDescriptor,
            status: Int,
        ) {
            main.post {
                if (status != BluetoothGatt.GATT_SUCCESS) {
                    log(LogDirection.SYSTEM, "Descriptor write failed: status $status")
                }
            }
        }
    }

    private fun handleValue(characteristic: BluetoothGattCharacteristic, value: ByteArray, status: Int) {
        val uuid = characteristic.uuid.toString().uppercase()
        if (status == BluetoothGatt.GATT_SUCCESS) {
            log(LogDirection.RX, "$uuid ${value.toHex()}")
            if (uuid == BATTERY_LEVEL_UUID && value.isNotEmpty()) {
                onBatteryLevel(value[0].toInt() and 0xFF)
            }
        } else {
            log(LogDirection.SYSTEM, "Read $uuid failed: status $status")
        }
    }

    companion object {
        const val BATTERY_SERVICE_UUID = "0000180f-0000-1000-8000-00805f9b34fb"
        const val BATTERY_LEVEL_UUID = "00002a19-0000-1000-8000-00805f9b34fb"
    }
}
