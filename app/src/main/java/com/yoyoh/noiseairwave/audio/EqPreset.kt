package com.yoyoh.noiseairwave.audio

/** Band centre / cutoff frequencies (Hz) of the 10 band graphic EQ, low to high. */
object EqBands {
    val FREQUENCIES = intArrayOf(31, 62, 125, 250, 500, 1000, 2000, 4000, 8000, 16000)
    val LABELS = arrayOf("31", "62", "125", "250", "500", "1k", "2k", "4k", "8k", "16k")
    const val COUNT = 10
    const val MIN_GAIN_DB = -12f
    const val MAX_GAIN_DB = 12f
}

/** Built-in equalizer presets. Gains are in dB per band. */
enum class EqPreset(val id: String, val label: String, val gains: FloatArray) {
    FLAT(
        id = "flat",
        label = "Flat",
        gains = floatArrayOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f),
    ),
    BASS_BOOST(
        id = "bass",
        label = "Bass Boost",
        gains = floatArrayOf(6f, 5f, 4f, 2f, 0f, 0f, -1f, -2f, -3f, -4f),
    ),
    VOCAL(
        id = "vocal",
        label = "Vocal",
        gains = floatArrayOf(-3f, -2f, 0f, 2f, 4f, 4f, 3f, 1f, -1f, -3f),
    ),
    GAMING(
        id = "gaming",
        label = "Gaming",
        gains = floatArrayOf(4f, 3f, 1f, 0f, 1f, 2f, 4f, 5f, 4f, 2f),
    );

    companion object {
        fun fromId(id: String): EqPreset = entries.firstOrNull { it.id == id } ?: FLAT
    }
}
