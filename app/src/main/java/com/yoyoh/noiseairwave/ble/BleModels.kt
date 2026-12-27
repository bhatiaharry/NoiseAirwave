package com.yoyoh.noiseairwave.ble

import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothGattService

/** A BLE peripheral seen during a scan. */
data class ScannedDevice(
    val address: String,
    val name: String?,
    val rssi: Int,
    val isTarget: Boolean,
)

/** A characteristic of a discovered service, with the raw GATT property flags. */
data class CharacteristicInfo(
    val serviceUuid: String,
    val uuid: String,
    val properties: Int,
) {
    val canRead: Boolean get() = properties and BluetoothGattCharacteristic.PROPERTY_READ != 0
    val canWrite: Boolean get() = properties and BluetoothGattCharacteristic.PROPERTY_WRITE != 0
    val canWriteNoResponse: Boolean
        get() = properties and BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE != 0
    val canNotify: Boolean get() = properties and BluetoothGattCharacteristic.PROPERTY_NOTIFY != 0
    val canIndicate: Boolean get() = properties and BluetoothGattCharacteristic.PROPERTY_INDICATE != 0

    val propertyLabels: List<String>
        get() = buildList {
            if (canRead) add("READ")
            if (canWrite) add("WRITE")
            if (canWriteNoResponse) add("WRITE_NO_RESPONSE")
            if (canNotify) add("NOTIFY")
            if (canIndicate) add("INDICATE")
        }

    val isWritable: Boolean get() = canWrite || canWriteNoResponse
}

/** A discovered service and its characteristics. */
data class ServiceInfo(
    val uuid: String,
    val type: Int,
    val characteristics: List<CharacteristicInfo>,
)

enum class LogDirection { TX, RX, SYSTEM }

/** One entry of the hex log. */
data class LogEntry(
    val timestamp: Long,
    val direction: LogDirection,
    val label: String,
    val payload: String,
)

/** Converts a GATT service to the model used by the UI. */
fun BluetoothGattService.toServiceInfo(): ServiceInfo = ServiceInfo(
    uuid = uuid.toString().uppercase(),
    type = type,
    characteristics = characteristics.map { it.toCharacteristicInfo() },
)

/** Converts a GATT characteristic to the model used by the UI. */
fun BluetoothGattCharacteristic.toCharacteristicInfo(): CharacteristicInfo = CharacteristicInfo(
    serviceUuid = service?.uuid?.toString()?.uppercase().orEmpty(),
    uuid = uuid.toString().uppercase(),
    properties = properties,
)

/** Formats bytes as "AA 01 02". */
fun ByteArray.toHex(): String = joinToString(" ") { byte ->
    val value = byte.toInt() and 0xFF
    "%02X".format(value)
}

/** Parses "AA 01 02", "AA0102" or "aa-01-02" into bytes. Returns null on invalid input. */
fun parseHex(input: String): ByteArray? {
    val cleaned = input.replace(Regex("[^0-9a-fA-F]"), "")
    if (cleaned.isEmpty() || cleaned.length % 2 != 0) return null
    val bytes = ByteArray(cleaned.length / 2)
    for (i in bytes.indices) {
        val high = Character.digit(cleaned[i * 2], 16)
        val low = Character.digit(cleaned[i * 2 + 1], 16)
        if (high < 0 || low < 0) return null
        bytes[i] = ((high shl 4) or low).toByte()
    }
    return bytes
}

/** The client characteristic configuration descriptor of a characteristic. */
fun BluetoothGattCharacteristic.clientConfigDescriptor(): BluetoothGattDescriptor? =
    descriptors?.firstOrNull { it.uuid.toString().equals(CLIENT_CONFIG_UUID, ignoreCase = true) }

const val CLIENT_CONFIG_UUID = "00002902-0000-1000-8000-00805f9b34fb"
