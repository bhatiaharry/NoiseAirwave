package com.yoyoh.noiseairwave

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.yoyoh.noiseairwave.audio.EqBands
import com.yoyoh.noiseairwave.audio.EqEngine
import com.yoyoh.noiseairwave.audio.EqPreset
import com.yoyoh.noiseairwave.bluetooth.HeadphoneMonitor
import com.yoyoh.noiseairwave.bluetooth.HeadphoneState
import com.yoyoh.noiseairwave.data.AppRepository
import com.yoyoh.noiseairwave.data.AppSettings
import com.yoyoh.noiseairwave.data.InstalledApp
import com.yoyoh.noiseairwave.data.PrefsRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** State of the audio module as shown in the UI. */
data class AudioUiState(
    val settings: AppSettings = AppSettings(),
    val eqState: EqEngine.State = EqEngine.State(),
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = PrefsRepository(application)
    private val appRepository = AppRepository(application)

    private val _eqState = MutableStateFlow(EqEngine.currentState())
    val eqState: StateFlow<EqEngine.State> = _eqState.asStateFlow()

    val settings: StateFlow<AppSettings> = prefs.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    val headphone: StateFlow<HeadphoneState.Status> = HeadphoneState.status

    private val _apps = MutableStateFlow<List<InstalledApp>>(emptyList())
    val apps: StateFlow<List<InstalledApp>> = _apps.asStateFlow()

    private var applyJob: Job? = null
    private val stateMonitor = HeadphoneMonitor(getApplication())

    init {
        // Recreating the effect on every slider step would crackle, so the change is debounced.
        viewModelScope.launch {
            settings.collect { current ->
                applyJob?.cancel()
                applyJob = viewModelScope.launch {
                    delay(150)
                    _eqState.value = EqEngine.apply(
                        enabled = current.eqEnabled,
                        gains = current.bandGains.toFloatArray(),
                        bassPercent = current.bassBoost,
                    )
                }
            }
        }
        stateMonitor.register()
        loadApps()
    }

    fun loadApps() {
        viewModelScope.launch {
            _apps.value = withContextDispatchers { appRepository.loadApps() }
        }
    }

    fun setEqEnabled(enabled: Boolean) = viewModelScope.launch { prefs.setEqEnabled(enabled) }

    fun selectPreset(preset: EqPreset) = viewModelScope.launch {
        prefs.setPreset(preset.id)
        prefs.setBandGains(preset.gains.toList())
    }

    fun setBandGain(index: Int, gainDb: Float) = viewModelScope.launch {
        val updated = settings.value.bandGains.toMutableList()
        if (index !in updated.indices) return@launch
        updated[index] = gainDb.coerceIn(EqBands.MIN_GAIN_DB, EqBands.MAX_GAIN_DB)
        prefs.setBandGains(updated)
    }

    fun setBassBoost(value: Int) = viewModelScope.launch { prefs.setBassBoost(value) }

    fun setAutoApplyPreset(value: Boolean) = viewModelScope.launch { prefs.setAutoApplyPreset(value) }

    fun setAutoLaunchApp(value: Boolean) = viewModelScope.launch { prefs.setAutoLaunchApp(value) }

    fun setLaunchApp(app: InstalledApp?) = viewModelScope.launch {
        prefs.setLaunchApp(app?.packageName, app?.label)
    }

    fun setKeepServiceRunning(value: Boolean) = viewModelScope.launch { prefs.setKeepServiceRunning(value) }

    override fun onCleared() {
        stateMonitor.unregister()
    }
}

/** Runs [block] on the default dispatcher without pulling in a full coroutine scope helper. */
private suspend fun <T> withContextDispatchers(block: () -> T): T =
    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { block() }
