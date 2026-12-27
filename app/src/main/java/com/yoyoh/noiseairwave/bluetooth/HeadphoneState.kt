package com.yoyoh.noiseairwave.bluetooth

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Live state of the paired headset, shared between the service and the UI. */
object HeadphoneState {

    const val TARGET_NAME = "Noise Airwave Max 5"

    data class Status(
        val deviceName: String? = null,
        val address: String? = null,
        val connected: Boolean = false,
        /** Headset battery in percent, null when the device did not report one. */
        val batteryPercent: Int? = null,
        /** Where the battery number came from, e.g. "HFP broadcast" or "BLE battery service". */
        val batterySource: String? = null,
        val lastEvent: String? = null,
        val updatedAt: Long = 0L,
    )

    private val _status = MutableStateFlow(Status())
    val status: StateFlow<Status> = _status.asStateFlow()

    fun update(block: (Status) -> Status) {
        _status.value = block(_status.value).copy(updatedAt = System.currentTimeMillis())
    }

    /** True when the given name looks like the headset this app is built for. */
    fun isTarget(name: String?): Boolean {
        if (name.isNullOrBlank()) return false
        val normalized = name.lowercase()
        return normalized.contains(TARGET_NAME.lowercase()) || normalized.startsWith("noise airwave")
    }
}
