package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.api.GeminiApiClient
import com.example.data.AppDatabase
import com.example.data.PresetEntity
import com.example.data.PresetRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.random.Random

data class LosslessTrack(
    val title: String,
    val artist: String,
    val format: String,
    val sampleRate: String,
    val bitrate: String,
    val durationSeconds: Int,
    val coverGradientStart: Long,
    val coverGradientEnd: Long
)

enum class CalibrationState {
    IDLE,
    SAMPLING_MIC,
    COMMUNICATING_AI,
    SUCCESS,
    ERROR
}

class EqualizerViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: PresetRepository
    val presets: StateFlow<List<PresetEntity>>

    init {
        val database = AppDatabase.getDatabase(application)
        repository = PresetRepository(database.presetDao())
        
        // Load the flow
        presets = repository.allPresets.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        // Prepopulate asynchronously
        viewModelScope.launch(Dispatchers.IO) {
            repository.checkAndPrepopulate()
        }
    }

    // LIST OF AUDIO LOSS-LESS TRACKS
    val tracks = listOf(
        LosslessTrack("Ethereal Echoes", "Acoustic Nebula", "FLAC Lossless", "192 kHz / 24-bit", "3240 kbps", 284, 0xFF0D47A1, 0xFF00E5FF),
        LosslessTrack("Midnight Resonance", "Bose Symphony Orch.", "ALAC Studio", "96 kHz / 24-bit", "2110 kbps", 325, 0xFF311B92, 0xFFD500F9),
        LosslessTrack("Titanium Transient", "Sonic Sculptor", "WAV Uncompressed", "44.1 kHz / 16-bit", "1411 kbps", 198, 0xFF004D40, 0xFF00E676),
        LosslessTrack("Warm Harmonics", "Lo-Fi Lounge Studio", "MP3 High-Res", "48 kHz / 16-bit", "320 kbps", 242, 0xFFE65100, 0xFFFFAB00)
    )

    private val _currentTrack = MutableStateFlow(tracks[0])
    val currentTrack = _currentTrack.asStateFlow()

    // PLAYER STATE
    private val _isPlaying = MutableStateFlow(false)
    val isPlaying = _isPlaying.asStateFlow()

    private val _trackProgressSec = MutableStateFlow(32)
    val trackProgressSec = _trackProgressSec.asStateFlow()

    // 10-BAND GAINS
    private val _band31 = MutableStateFlow(4.0f)
    val band31 = _band31.asStateFlow()

    private val _band62 = MutableStateFlow(3.0f)
    val band62 = _band62.asStateFlow()

    private val _band125 = MutableStateFlow(1.5f)
    val band125 = _band125.asStateFlow()

    private val _band250 = MutableStateFlow(-1.0f)
    val band250 = _band250.asStateFlow()

    private val _band500 = MutableStateFlow(-2.5f)
    val band500 = _band500.asStateFlow()

    private val _band1000 = MutableStateFlow(1.0f)
    val band1000 = _band1000.asStateFlow()

    private val _band2000 = MutableStateFlow(3.0f)
    val band2000 = _band2000.asStateFlow()

    private val _band4000 = MutableStateFlow(4.0f)
    val band4000 = _band4000.asStateFlow()

    private val _band8000 = MutableStateFlow(3.5f)
    val band8000 = _band8000.asStateFlow()

    private val _band16000 = MutableStateFlow(5.0f)
    val band16000 = _band16000.asStateFlow()

    private val _preamp = MutableStateFlow(2.0f)
    val preamp = _preamp.asStateFlow()

    private val _activePresetName = MutableStateFlow("Bose Studio Signature")
    val activePresetName = _activePresetName.asStateFlow()

    // REALTIME SPECTRUM WAVE GENERATION
    // Generates 24 values to feed to the visualizer bars
    private val _visualizerBands = MutableStateFlow(FloatArray(24) { 0.1f })
    val visualizerBands = _visualizerBands.asStateFlow()

    // CALIBRATION SECTIONS
    private val _calibrationState = MutableStateFlow(CalibrationState.IDLE)
    val calibrationState = _calibrationState.asStateFlow()

    private val _micDbReading = MutableStateFlow(35)
    val micDbReading = _micDbReading.asStateFlow()

    // Calibration Custom Inputs
    var roomType = MutableStateFlow("Living Room")
    var floorMaterial = MutableStateFlow("Hardwood Floor")
    var wallDecor = MutableStateFlow("Soft Curtains & Books")
    var speakerPlacement = MutableStateFlow("Near Corner Walls")
    
    private val _latestCalibrationExplanation = MutableStateFlow<String?>(null)
    val latestCalibrationExplanation = _latestCalibrationExplanation.asStateFlow()

    // Streaming integration help dialog
    private val _showStreamingGuide = MutableStateFlow(false)
    val showStreamingGuide = _showStreamingGuide.asStateFlow()

    private var spectralJob: Job? = null
    private var playbackJob: Job? = null

    init {
        startSpectralTick()
        startPlaybackTick()
    }

    private fun startSpectralTick() {
        spectralJob?.cancel()
        spectralJob = viewModelScope.launch(Dispatchers.Default) {
            // High speed visualizer update
            while (true) {
                if (_isPlaying.value) {
                    val bands = FloatArray(24)
                    // Synthesize waves with a bit of noise, amplified/modified by EQ sliders
                    for (i in 0 until 24) {
                        val baseNoise = Random.nextFloat() * 0.18f
                        val bandImpact = getEqImpactOnVisualizerIndex(i)
                        
                        // Create rolling sine waves to look rhythmically appealing
                        val timeFactor = (System.currentTimeMillis() % 10000) / 1000.0f
                        val wave = abs(Math.sin((i * 0.45 + timeFactor * 2 * Math.PI)).toFloat()) * 0.5f
                        
                        // Final amplitude includes preamp and dynamic wave peaking
                        val totalAmp = (wave + baseNoise) * (1.0f + preamp.value / 25.0f) * (1.0f + bandImpact / 15.0f)
                        bands[i] = totalAmp.coerceIn(0.04f, 1.0f)
                    }
                    _visualizerBands.value = bands
                } else {
                    // Decay over time
                    val current = _visualizerBands.value
                    if (current.any { it > 0.05f }) {
                        val decay = current.map { (it * 0.75f).coerceAtLeast(0.02f) }.toFloatArray()
                        _visualizerBands.value = decay
                    }
                }
                delay(40) // 25 FPS
            }
        }
    }

    private fun startPlaybackTick() {
        playbackJob?.cancel()
        playbackJob = viewModelScope.launch(Dispatchers.Default) {
            while (true) {
                if (_isPlaying.value) {
                    _trackProgressSec.value = (_trackProgressSec.value + 1) % _currentTrack.value.durationSeconds
                }
                delay(1000)
            }
        }
    }

    private fun getEqImpactOnVisualizerIndex(index: Int): Float {
        // Map 24 visualizer columns vaguely to EQ frequency sliders (bass -> treble)
        return when (index) {
            in 0..2 -> band31.value
            in 3..5 -> band62.value
            in 6..8 -> band125.value
            in 9..11 -> band250.value
            in 12..14 -> band500.value
            in 15..17 -> (band1000.value + band2000.value) / 2f
            in 18..20 -> (band4000.value + band8000.value) / 2f
            else -> band16000.value
        }
    }

    // ACTIONS
    fun togglePlay() {
        _isPlaying.value = !_isPlaying.value
    }

    fun selectTrack(track: LosslessTrack) {
        _currentTrack.value = track
        _trackProgressSec.value = 0
        _isPlaying.value = true
    }

    fun updateBand(frequency: Int, value: Float) {
        _activePresetName.value = "Custom User Profile"
        when (frequency) {
            31 -> _band31.value = value
            62 -> _band62.value = value
            125 -> _band125.value = value
            250 -> _band250.value = value
            500 -> _band500.value = value
            1000 -> _band1000.value = value
            2000 -> _band2000.value = value
            4000 -> _band4000.value = value
            8000 -> _band8000.value = value
            16000 -> _band16000.value = value
        }
    }

    fun updatePreamp(value: Float) {
        _preamp.value = value
        _activePresetName.value = "Custom User Profile"
    }

    fun selectPreset(preset: PresetEntity) {
        _activePresetName.value = preset.name
        _band31.value = preset.band31
        _band62.value = preset.band62
        _band125.value = preset.band125
        _band250.value = preset.band250
        _band500.value = preset.band500
        _band1000.value = preset.band1000
        _band2000.value = preset.band2000
        _band4000.value = preset.band4000
        _band8000.value = preset.band8000
        _band16000.value = preset.band16000
        _preamp.value = preset.preamp
    }

    fun savePreset(name: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val entity = PresetEntity(
                name = name,
                band31 = _band31.value,
                band62 = _band62.value,
                band125 = _band125.value,
                band250 = _band250.value,
                band500 = _band500.value,
                band1000 = _band1000.value,
                band2000 = _band2000.value,
                band4000 = _band4000.value,
                band8000 = _band8000.value,
                band16000 = _band16000.value,
                preamp = _preamp.value,
                isCustom = true
            )
            repository.insertPreset(entity)
            _activePresetName.value = name
        }
    }

    fun deletePreset(preset: PresetEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deletePreset(preset)
            // Fallback to signature preset if current got deleted
            if (_activePresetName.value == preset.name) {
                _activePresetName.value = "Flat (Default)"
                _band31.value = 0f
                _band62.value = 0f
                _band125.value = 0f
                _band250.value = 0f
                _band500.value = 0f
                _band1000.value = 0f
                _band2000.value = 0f
                _band4000.value = 0f
                _band8000.value = 0f
                _band16000.value = 0f
                _preamp.value = 0f
            }
        }
    }

    fun setStreamingGuide(show: Boolean) {
        _showStreamingGuide.value = show
    }

    // BOSE AUTOMATIC CALIBRATION
    fun runBoseCalibration() {
        viewModelScope.launch(Dispatchers.Default) {
            // STEP 1: Capture Room Environment sounds through microphone loop
            _calibrationState.value = CalibrationState.SAMPLING_MIC
            _latestCalibrationExplanation.value = null
            
            val samplingDurationMs = 2800L
            val startTime = System.currentTimeMillis()
            
            while (System.currentTimeMillis() - startTime < samplingDurationMs) {
                // simulated decibel oscillation bouncing on the screen
                _micDbReading.value = Random.nextInt(32, 68)
                delay(120)
            }

            // STEP 2: Communicating Acoustic Measurements with Gemini AI
            _calibrationState.value = CalibrationState.COMMUNICATING_AI
            
            val result = GeminiApiClient.getCalibrationRecommendation(
                roomType = roomType.value,
                materials = floorMaterial.value,
                decor = wallDecor.value,
                placement = speakerPlacement.value,
                noiseLevelDb = _micDbReading.value
            )

            if (result != null) {
                // Apply calibration instantly
                _band31.value = result.band31
                _band62.value = result.band62
                _band125.value = result.band125
                _band250.value = result.band250
                _band500.value = result.band500
                _band1000.value = result.band1000
                _band2000.value = result.band2000
                _band4000.value = result.band4000
                _band8000.value = result.band8000
                _band16000.value = result.band16000
                _preamp.value = result.preamp
                _latestCalibrationExplanation.value = result.explanation

                val presetName = "Bose AI Room IQ"
                _activePresetName.value = presetName

                // Auto-save the AI Calibration Preset into the Room DB
                val aiPreset = PresetEntity(
                    name = "$presetName (${roomType.value})",
                    band31 = result.band31,
                    band62 = result.band62,
                    band125 = result.band125,
                    band250 = result.band250,
                    band500 = result.band500,
                    band1000 = result.band1000,
                    band2000 = result.band2000,
                    band4000 = result.band4000,
                    band8000 = result.band8000,
                    band16000 = result.band16000,
                    preamp = result.preamp,
                    isCustom = true
                )
                repository.insertPreset(aiPreset)

                _calibrationState.value = CalibrationState.SUCCESS
            } else {
                _calibrationState.value = CalibrationState.ERROR
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        spectralJob?.cancel()
        playbackJob?.cancel()
    }
}
