package com.yoyoh.noiseairwave.audio

import android.media.audiofx.BassBoost
import android.media.audiofx.DynamicsProcessing
import android.media.audiofx.Equalizer
import android.os.Build
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Applies a 10 band graphic EQ to the global audio output.
 *
 * Backend order:
 *  1. [DynamicsProcessing] attached to audio session 0 (the global mix). Its `Eq` stage is a real
 *     multi band equalizer with 10 bands and per band gain in dB.
 *  2. [Equalizer] + [BassBoost] attached to session 0. The vendor effect usually exposes fewer
 *     bands than we have, so the 10 bands are folded onto the available ones.
 *
 * Not every device lets a third party app attach an effect to the global output. When that
 * happens the engine reports it so the UI can tell the truth instead of pretending the EQ works.
 */
object EqEngine {

    enum class Backend { NONE, DYNAMICS_PROCESSING, EQUALIZER, BASS_BOOST }

    data class State(
        val backend: Backend = Backend.NONE,
        val bandCount: Int = 0,
        val detail: String = "EQ is off",
        val error: String? = null,
    )

    private var dynamics: DynamicsProcessing? = null
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var state = State()

    /** Global audio output session id. */
    private const val GLOBAL_SESSION = 0

    @Synchronized
    fun apply(enabled: Boolean, gains: FloatArray, bassPercent: Int): State {
        if (!enabled) {
            release()
            state = State(Backend.NONE, 0, "EQ is off")
            return state
        }

        applyDynamics(gains)?.let {
            releaseFallback()
            state = it
            return state
        }

        applyLegacy(gains, bassPercent)?.let {
            releaseDynamics()
            state = it
            return state
        }

        releaseAll()
        state = State(
            Backend.NONE,
            0,
            "No global audio effect available on this device",
            "Neither DynamicsProcessing nor Equalizer could be attached to the global output",
        )
        return state
    }

    @Synchronized
    fun release() {
        releaseAll()
        state = State(Backend.NONE, 0, "EQ is off")
    }

    @Synchronized
    fun currentState(): State = state

    private fun releaseAll() {
        releaseDynamics()
        releaseFallback()
    }

    private fun releaseDynamics() {
        dynamics?.let { runCatching { it.setEnabled(false) }; runCatching { it.release() } }
        dynamics = null
    }

    private fun releaseFallback() {
        equalizer?.let { runCatching { it.setEnabled(false) }; runCatching { it.release() } }
        equalizer = null
        bassBoost?.let { runCatching { it.setEnabled(false) }; runCatching { it.release() } }
        bassBoost = null
    }

    /** @return the new state, or null when DynamicsProcessing is not usable here. */
    private fun applyDynamics(gains: FloatArray): State? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return null
        return try {
            // The default config only carries 6 post-EQ bands, so build one with our 10.
            val builder = DynamicsProcessing.Config.Builder(
                DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
                2,          // channel count
                false, 0,   // pre EQ
                false, 0,   // multi band compression
                true, EqBands.COUNT, // post EQ
                false,      // limiter
            )
            val config = builder.build()

            val eq = DynamicsProcessing.Eq(true, true, EqBands.COUNT)
            for (i in 0 until EqBands.COUNT) {
                val gain = gains.getOrElse(i) { 0f }.coerceIn(EqBands.MIN_GAIN_DB, EqBands.MAX_GAIN_DB)
                eq.setBand(
                    i,
                    DynamicsProcessing.EqBand(
                        true,
                        EqBands.FREQUENCIES[i].toFloat(),
                        gain,
                    ),
                )
            }
            config.setPostEqAllChannelsTo(eq)

            // The config can only be handed to the effect through its constructor, so the
            // effect is recreated whenever the gains change.
            releaseDynamics()
            val effect = DynamicsProcessing(0, GLOBAL_SESSION, config)
            dynamics = effect
            effect.setEnabled(true)
            State(
                backend = Backend.DYNAMICS_PROCESSING,
                bandCount = EqBands.COUNT,
                detail = "DynamicsProcessing · global session 0 · ${EqBands.COUNT} bands",
            )
        } catch (t: Throwable) {
            releaseDynamics()
            null
        }
    }

    /** @return the new state, or null when the vendor Equalizer is not usable here. */
    private fun applyLegacy(gains: FloatArray, bassPercent: Int): State? {
        return try {
            val eq = equalizer ?: Equalizer(0, GLOBAL_SESSION).also { equalizer = it }
            val bands = eq.numberOfBands.toInt()
            if (bands <= 0) return null

            val range = eq.bandLevelRange
            val minLevel = range[0].toInt()
            val maxLevel = range[1].toInt()

            for (band in 0 until bands) {
                // The vendor effect usually has fewer, wider bands. Map every vendor band onto
                // the closest of our 10 bands.
                val centerHz = eq.getCenterFreq(band.toShort()) / 1000
                val sourceIndex = nearestBandIndex(centerHz)
                val gainDb = gains.getOrElse(sourceIndex) { 0f }
                val millibels = (gainDb * 100).roundToInt().coerceIn(minLevel, maxLevel)
                eq.setBandLevel(band.toShort(), millibels.toShort())
            }
            eq.setEnabled(true)

            var bassState = Backend.EQUALIZER
            var detail = "Equalizer fallback · global session 0 · $bands vendor bands"
            if (bassPercent > 0) {
                val bass = bassBoost ?: BassBoost(0, GLOBAL_SESSION).also { bassBoost = it }
                val strength = (bassPercent * 10).coerceIn(0, 1000).toShort()
                bass.setStrength(strength)
                bass.setEnabled(true)
                bassState = Backend.BASS_BOOST
                detail += " · BassBoost $bassPercent%"
            }

            State(backend = bassState, bandCount = bands, detail = detail)
        } catch (t: Throwable) {
            releaseFallback()
            null
        }
    }

    private fun nearestBandIndex(centerHz: Int): Int {
        var bestIndex = 0
        var bestDistance = Int.MAX_VALUE
        for (i in EqBands.FREQUENCIES.indices) {
            val distance = abs(EqBands.FREQUENCIES[i] - centerHz)
            if (distance < bestDistance) {
                bestDistance = distance
                bestIndex = i
            }
        }
        return bestIndex
    }
}
