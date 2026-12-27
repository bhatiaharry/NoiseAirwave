package com.yoyoh.noiseairwave.service

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.yoyoh.noiseairwave.MainActivity
import com.yoyoh.noiseairwave.R
import com.yoyoh.noiseairwave.audio.EqEngine
import com.yoyoh.noiseairwave.audio.EqPreset
import com.yoyoh.noiseairwave.bluetooth.HeadphoneMonitor
import com.yoyoh.noiseairwave.bluetooth.HeadphoneState
import com.yoyoh.noiseairwave.data.AppSettings
import com.yoyoh.noiseairwave.data.PrefsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Keeps the equalizer and the connect time automation alive while the headset is connected.
 */
class HeadphoneService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var prefs: PrefsRepository
    private lateinit var monitor: HeadphoneMonitor

    private var currentSettings = AppSettings()
    private var notificationId = 1001

    override fun onCreate() {
        super.onCreate()
        prefs = PrefsRepository(applicationContext)
        createChannel()
        monitor = HeadphoneMonitor(
            context = applicationContext,
            onConnected = { onHeadphoneConnected() },
            onDisconnected = { updateNotification() },
        )
        monitor.register()

        scope.launch {
            prefs.settings.collectLatest { current ->
                currentSettings = current
                updateNotification()
            }
        }
        scope.launch {
            HeadphoneState.status.collectLatest { updateNotification() }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_DISABLE_EQ -> {
                scope.launch { prefs.setEqEnabled(false) }
            }
            ACTION_OPEN_APP -> {
                currentSettings.launchAppPackage?.let { launchApp(it) }
            }
        }
        startForegroundSafely()
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        monitor.unregister()
        scope.cancel()
        super.onDestroy()
    }

    private fun onHeadphoneConnected() {
        val settings = currentSettings
        if (settings.autoApplyPreset) {
            val preset = EqPreset.fromId(settings.presetId)
            val gains = if (settings.bandGains.size == preset.gains.size) {
                settings.bandGains
            } else {
                preset.gains.toList()
            }
            EqEngine.apply(
                enabled = true,
                gains = gains.toFloatArray(),
                bassPercent = settings.bassBoost,
            )
            log("Applied preset ${preset.label} on connect")
        }
        if (settings.autoLaunchApp) {
            settings.launchAppPackage?.let { launchApp(it) }
        }
        updateNotification()
    }

    /**
     * Starts an activity from a background service, which Android may block. When that happens we
     * fall back to a notification the user can tap.
     */
    private fun launchApp(packageName: String) {
        val intent = packageManager.getLaunchIntentForPackage(packageName)
        if (intent == null) {
            log("No launcher activity for $packageName")
            return
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            startActivity(intent)
            log("Launched $packageName")
        } catch (t: Throwable) {
            Log.w(TAG, "Background launch blocked: ${t.message}")
            showOpenAppNotification(packageName)
        }
    }

    private fun showOpenAppNotification(packageName: String) {
        val intent = packageManager.getLaunchIntentForPackage(packageName)
            ?: return
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val pending = PendingIntent.getActivity(
            this,
            2,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_headphones)
            .setContentTitle("Open ${currentSettings.launchAppLabel ?: packageName}")
            .setContentText("Tap to start the media app")
            .setContentIntent(pending)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        notificationManager().notify(2002, notification)
    }

    @SuppressLint("InlinedApi")
    private fun startForegroundSafely() {
        val notification = buildNotification()
        // connectedDevice needs BLUETOOTH_CONNECT on Android 14+, so fall back to specialUse
        // when the permission has not been granted yet.
        val type = when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
                !hasPermission(Manifest.permission.BLUETOOTH_CONNECT) ->
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q ->
                ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE
            else -> 0
        }
        try {
            ServiceCompat.startForeground(this, notificationId, notification, type)
        } catch (t: Throwable) {
            Log.e(TAG, "Could not enter the foreground: ${t.message}")
            stopSelf()
        }
    }

    private fun buildNotification(): Notification {
        val status = HeadphoneState.status.value
        val preset = EqPreset.fromId(currentSettings.presetId)
        val title = when {
            status.connected -> status.deviceName ?: HeadphoneState.TARGET_NAME
            else -> "Noise Airwave Max 5"
        }
        val text = buildString {
            append(if (status.connected) "Connected" else "Waiting for connection")
            status.batteryPercent?.let { append(" · $it%") }
            if (currentSettings.eqEnabled) append(" · ${preset.label}")
        }

        val openApp = PendingIntent.getActivity(
            this,
            1,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_headphones)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(openApp)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)

        if (currentSettings.eqEnabled) {
            builder.addAction(
                R.drawable.ic_headphones,
                "Disable EQ",
                PendingIntent.getService(
                    this,
                    3,
                    Intent(this, HeadphoneService::class.java).setAction(ACTION_DISABLE_EQ),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                ),
            )
        }
        currentSettings.launchAppPackage?.let {
            builder.addAction(
                R.drawable.ic_headphones,
                "Open app",
                PendingIntent.getService(
                    this,
                    4,
                    Intent(this, HeadphoneService::class.java).setAction(ACTION_OPEN_APP),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                ),
            )
        }
        return builder.build()
    }

    private fun updateNotification() {
        if (!::monitor.isInitialized) return
        runCatching {
            notificationManager().notify(notificationId, buildNotification())
        }
    }

    private fun createChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Headphone companion",
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "Keeps the Noise Airwave equalizer and automation active"
            setShowBadge(false)
        }
        notificationManager().createNotificationChannel(channel)
    }

    private fun notificationManager(): NotificationManager =
        getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    private fun hasPermission(permission: String): Boolean =
        checkPermission(permission, android.os.Process.myPid(), android.os.Process.myUid()) ==
            PackageManager.PERMISSION_GRANTED

    private fun log(message: String) {
        Log.i(TAG, message)
    }

    companion object {
        private const val TAG = "HeadphoneService"
        private const val CHANNEL_ID = "noise_airwave_service"
        const val ACTION_DISABLE_EQ = "com.yoyoh.noiseairwave.DISABLE_EQ"
        const val ACTION_OPEN_APP = "com.yoyoh.noiseairwave.OPEN_APP"

        fun start(context: Context) {
            val intent = Intent(context, HeadphoneService::class.java)
            context.startForegroundService(intent)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, HeadphoneService::class.java))
        }
    }
}
