package com.yoyoh.noiseairwave.data

/** Every user-tunable setting of the companion app. */
data class AppSettings(
    val eqEnabled: Boolean = false,
    val presetId: String = "flat",
    /** Gain in dB for each of the 10 bands, low frequency first. */
    val bandGains: List<Float> = List(BAND_COUNT) { 0f },
    /** Extra bass boost on top of the graphic EQ, 0..100. */
    val bassBoost: Int = 0,
    val autoApplyPreset: Boolean = false,
    val autoLaunchApp: Boolean = false,
    val launchAppPackage: String? = null,
    val launchAppLabel: String? = null,
    /** Keep the foreground service (and therefore the EQ) alive while the app is closed. */
    val keepServiceRunning: Boolean = true,
) {
    companion object {
        const val BAND_COUNT = 10
    }
}
