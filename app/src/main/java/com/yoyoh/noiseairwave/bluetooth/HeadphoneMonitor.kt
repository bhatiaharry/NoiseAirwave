package com.yoyoh.noiseairwave.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHeadset
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat

/**
 * Watches for the headset connecting and disconnecting and for the battery level the framework
 * reports for Bluetooth devices.
 *
 * The battery broadcast is a protected system broadcast that is not part of the public SDK, so
 * the action and extra names are used as literals. If the framework does not deliver it we fall
 * back to the hidden [BluetoothDevice.getBatteryLevel] accessor by reflection.
 */
class HeadphoneMonitor(
    private val context: Context,
    private val onConnected: (deviceName: String?) -> Unit = {},
    private val onDisconnected: () -> Unit = {},
) {

    private var registered = false

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                BluetoothDevice.ACTION_ACL_CONNECTED -> handleConnected(intent)
                BluetoothDevice.ACTION_ACL_DISCONNECTED -> handleDisconnected(intent)
                BluetoothHeadset.ACTION_CONNECTION_STATE_CHANGED -> handleHeadsetState(intent)
                ACTION_BATTERY_LEVEL_CHANGED -> handleBattery(intent)
            }
        }
    }

    fun register() {
        if (registered) return
        val filter = IntentFilter().apply {
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
            addAction(BluetoothHeadset.ACTION_CONNECTION_STATE_CHANGED)
            addAction(ACTION_BATTERY_LEVEL_CHANGED)
        }
        // System broadcasts (Bluetooth, etc.) must NOT use RECEIVER_NOT_EXPORTED.
        // On Android 13+ we use the standard registration; on older versions the flag doesn't exist.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
        } else {
            context.registerReceiver(receiver, filter)
        }
        registered = true

        // Also query initial state on registration
        queryInitialState()
    }

    fun unregister() {
        if (!registered) return
        runCatching { context.unregisterReceiver(receiver) }
        registered = false
    }

    /**
     * Queries the current Bluetooth state to handle the case where the headset
     * is already connected when the app starts.
     */
    @SuppressLint("MissingPermission")
    private fun queryInitialState() {
        val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val adapter = manager?.adapter ?: return
        if (!adapter.isEnabled) return

        // Check connected devices for the headset. Bonded is not connected: a paired headset that
        // is currently off still shows up here, so only report connected when the device holds an
        // active link on one of the common profiles right now.
        val bondedDevices = try { adapter.bondedDevices } catch (t: Throwable) { emptySet() }
        bondedDevices.forEach { device ->
            if (isTarget(device.name ?: "") && isDeviceConnected(device)) {
                val name = device.safeName()
                // Try to read battery level via reflection
                readBatteryViaReflection(device)?.let { percent ->
                    HeadphoneState.update {
                        it.copy(
                            deviceName = name ?: it.deviceName,
                            address = device.address,
                            connected = true,
                            batteryPercent = percent,
                            batterySource = "BluetoothDevice.getBatteryLevel()",
                            lastEvent = "Already connected",
                        )
                    }
                } ?: HeadphoneState.update {
                    it.copy(
                        deviceName = name ?: it.deviceName,
                        address = device.address,
                        connected = true,
                        lastEvent = "Already connected",
                    )
                }
                onConnected(name)
            }
        }
    }

    /** True when the device currently holds an active link on any common profile. */
    private fun isDeviceConnected(device: BluetoothDevice): Boolean {
        val manager =
            context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager ?: return false
        val profiles = listOf(
            BluetoothProfile.GATT,
            BluetoothProfile.HEADSET,
            BluetoothProfile.A2DP,
        )
        for (profile in profiles) {
            val devices = runCatching { manager.getConnectedDevices(profile) }.getOrNull() ?: continue
            if (devices.contains(device)) return true
        }
        return false
    }

    /** True when the device is the headset this app is built for, by name. */
    private fun isOurHeadset(device: BluetoothDevice): Boolean = isTarget(runCatching { device.name }.getOrNull() ?: "")

    private fun handleConnected(intent: Intent) {
        val device = intent.deviceExtra() ?: return
        if (!isOurHeadset(device)) return
        val name = device.safeName()
        val address = device.address
        HeadphoneState.update {
            it.copy(
                deviceName = name ?: it.deviceName,
                address = address ?: it.address,
                connected = true,
                lastEvent = "Connected${name?.let { n -> " to $n" } ?: ""}",
            )
        }
        // The framework usually sends the battery level a moment later, but ask for it anyway.
        readBatteryViaReflection(device)?.let { percent ->
            HeadphoneState.update {
                it.copy(batteryPercent = percent, batterySource = "BluetoothDevice.getBatteryLevel()")
            }
        }
        onConnected(name)
    }

    private fun handleDisconnected(intent: Intent) {
        val device = intent.deviceExtra()
        if (device != null && !isOurHeadset(device)) return
        val name = device?.safeName()
        HeadphoneState.update {
            it.copy(
                connected = false,
                batteryPercent = null,
                batterySource = null,
                lastEvent = "Disconnected${name?.let { n -> " from $n" } ?: ""}",
            )
        }
        onDisconnected()
    }

    private fun handleHeadsetState(intent: Intent) {
        val state = intent.getIntExtra(BluetoothHeadset.EXTRA_STATE, BluetoothHeadset.STATE_DISCONNECTED)
        if (state != BluetoothHeadset.STATE_CONNECTED) return
        val device = intent.deviceExtra()
        val name = device?.safeName()
        HeadphoneState.update {
            it.copy(
                deviceName = name ?: it.deviceName,
                address = device?.address ?: it.address,
                connected = true,
                lastEvent = "Audio profile connected",
            )
        }
        onConnected(name)
    }

    private fun handleBattery(intent: Intent) {
        val device = intent.deviceExtra()
        val level = intent.getIntExtra(EXTRA_BATTERY_LEVEL, -1)
        val scale = intent.getIntExtra(EXTRA_BATTERY_LEVEL_SCALE, 100)
        if (level < 0) return
        val percent = if (scale > 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else level
        val name = device?.safeName()
        HeadphoneState.update {
            it.copy(
                deviceName = name ?: it.deviceName,
                address = device?.address ?: it.address,
                batteryPercent = percent,
                batterySource = "HFP battery broadcast",
                lastEvent = "Battery $percent%",
            )
        }
    }

    /**
     * Reads the hidden [BluetoothDevice.getBatteryLevel] accessor. Returns null when the hidden
     * API is not present or the device did not report a level.
     */
    private fun readBatteryViaReflection(device: BluetoothDevice): Int? {
        return try {
            val method = BluetoothDevice::class.java.getMethod("getBatteryLevel")
            val value = method.invoke(device) as? Int ?: return null
            if (value in 0..100) value else null
        } catch (t: Throwable) {
            Log.d(TAG, "getBatteryLevel() unavailable: ${t.message}")
            null
        }
    }

    private fun Intent.deviceExtra(): BluetoothDevice? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
            } else {
                @Suppress("DEPRECATION")
                getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
            }
        } catch (t: Throwable) {
            null
        }
    }

    /** Reading the name needs BLUETOOTH_CONNECT on Android 12+. */
    @SuppressLint("MissingPermission")
    private fun BluetoothDevice.safeName(): String? = try {
        name
    } catch (t: Throwable) {
        null
    }

    /** True when the given name looks like the headset this app is built for. */
    private fun isTarget(name: String): Boolean {
        if (name.isNullOrBlank()) return false
        val normalized = name.lowercase()
        // Only match Max 5 specifically, not Max 4 or other Noise devices
        return normalized.contains("noise airwave max 5")
    }

    companion object {
        private const val TAG = "HeadphoneMonitor"

        /** Protected system broadcast, not exposed in the public SDK. */
        const val ACTION_BATTERY_LEVEL_CHANGED = "android.bluetooth.device.action.BATTERY_LEVEL_CHANGED"
        const val EXTRA_BATTERY_LEVEL = "android.bluetooth.device.extra.BATTERY_LEVEL"
        const val EXTRA_BATTERY_LEVEL_SCALE = "android.bluetooth.device.extra.BATTERY_LEVEL_SCALE"
    }
}
