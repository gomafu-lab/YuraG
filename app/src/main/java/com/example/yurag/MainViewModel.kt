package com.example.yurag

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.yurag.core.Calibration
import com.example.yurag.core.CalibrationError
import com.example.yurag.core.CalibrationStatus
import com.example.yurag.core.Calibrator
import com.example.yurag.core.LowPass
import com.example.yurag.core.MeterEngine
import com.example.yurag.core.MeterFrame
import com.example.yurag.core.ScreenRotation
import com.example.yurag.core.Vec3
import com.example.yurag.data.MeterSettings
import com.example.yurag.data.SettingsStore
import com.example.yurag.sensor.SensorSample
import com.example.yurag.sensor.SensorSource
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

enum class Screen { LOADING, NO_SENSOR, NOTICE, RESUME, CALIBRATION, MAIN, SETTINGS }

sealed interface CalibrationUi {
    data object Idle : CalibrationUi
    data class Measuring(val progress: Float) : CalibrationUi
    data class Failed(val error: CalibrationError) : CalibrationUi
}

/** センサー値の処理も含め、すべてメインスレッドで動かす(50Hzなので負荷は小さい)。 */
class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val store = SettingsStore(app)
    private val sensors = SensorSource(app)

    var screen by mutableStateOf(Screen.LOADING)
        private set
    var settings by mutableStateOf(MeterSettings())
        private set
    var frame by mutableStateOf(MeterFrame())
        private set
    var forwardConfirmed by mutableStateOf(false)
        private set
    var calibrationUi by mutableStateOf<CalibrationUi>(CalibrationUi.Idle)
        private set

    /** 保存済みの重力の向きと、現在の向きとの差(度)。測定中は null */
    var resumeTiltDeg by mutableStateOf<Double?>(null)
        private set

    /** 固定する画面の向き。null なら左右どちらの横向きにも回転できる */
    var lockedRotation by mutableStateOf<ScreenRotation?>(null)
        private set

    val hasGyroscope = sensors.hasGyroscope
    val canCancelCalibration get() = engine != null

    private var saved: Calibration? = null
    private var engine: MeterEngine? = null
    private var engineRotation: ScreenRotation? = null
    private var calibrator: Calibrator? = null
    private var sensorJob: Job? = null

    private val tiltFilter = LowPass(TILT_CUTOFF_HZ)
    private var tiltStartNs: Long? = null

    init {
        viewModelScope.launch {
            val state = store.load()
            settings = state.settings
            saved = state.calibration
            screen = when {
                !sensors.hasAccelerometer -> Screen.NO_SENSOR
                !state.noticeShown -> Screen.NOTICE
                else -> firstScreen()
            }
        }
    }

    private fun firstScreen() = if (saved != null) Screen.RESUME else Screen.CALIBRATION

    // --- 画面の表示と非表示 ---

    fun onStart() {
        if (sensorJob != null || !sensors.hasAccelerometer) return
        engine?.resetTransient()
        resetTilt()
        sensorJob = viewModelScope.launch { sensors.samples().collect(::onSample) }
    }

    fun onStop() {
        sensorJob?.cancel()
        sensorJob = null
        if (calibrationUi is CalibrationUi.Measuring) {
            calibrator = null
            calibrationUi = CalibrationUi.Idle
            lockedRotation = null
        }
    }

    private fun onSample(sample: SensorSample) {
        when (sample) {
            is SensorSample.Gyro -> engine?.onGyro(sample.value, sample.timestampNs)
            is SensorSample.Accel -> onAccel(sample.value, sample.timestampNs)
        }
    }

    private fun onAccel(a: Vec3, timestampNs: Long) {
        when (screen) {
            Screen.RESUME -> updateTilt(a, timestampNs)
            Screen.CALIBRATION -> updateCalibration(a, timestampNs)
            Screen.MAIN, Screen.SETTINGS -> updateMeter(a, timestampNs)
            else -> Unit
        }
    }

    // --- 初回の注意、前回の値 ---

    fun acceptNotice() {
        viewModelScope.launch { store.saveNoticeShown() }
        screen = firstScreen()
    }

    fun usePrevious(rotation: ScreenRotation) {
        val calibration = saved ?: return
        lockedRotation = rotation
        startMeter(calibration, rotation)
    }

    private fun updateTilt(a: Vec3, timestampNs: Long) {
        val g0 = saved?.g0 ?: return
        val filtered = tiltFilter.update(a, timestampNs)
        val start = tiltStartNs ?: timestampNs.also { tiltStartNs = it }
        if (timestampNs - start >= TILT_WARMUP_NS) resumeTiltDeg = filtered.angleDegTo(g0)
    }

    private fun resetTilt() {
        tiltFilter.reset()
        tiltStartNs = null
        resumeTiltDeg = null
    }

    // --- 調整 ---

    fun openCalibration() {
        calibrationUi = CalibrationUi.Idle
        lockedRotation = null
        screen = Screen.CALIBRATION
    }

    fun cancelCalibration() {
        if (engine == null) return
        calibrator = null
        calibrationUi = CalibrationUi.Idle
        lockedRotation = engineRotation
        engine?.resetTransient()
        screen = Screen.MAIN
    }

    fun startCalibration(rotation: ScreenRotation) {
        lockedRotation = rotation
        calibrator = Calibrator()
        calibrationUi = CalibrationUi.Measuring(0f)
    }

    private fun updateCalibration(a: Vec3, timestampNs: Long) {
        val rotation = lockedRotation ?: return
        when (val status = calibrator?.add(a, timestampNs) ?: return) {
            is CalibrationStatus.InProgress ->
                calibrationUi = CalibrationUi.Measuring(status.progress)

            is CalibrationStatus.Failure -> {
                calibrator = null
                calibrationUi = CalibrationUi.Failed(status.error)
                lockedRotation = null
            }

            is CalibrationStatus.Success -> {
                calibrator = null
                calibrationUi = CalibrationUi.Idle
                val calibration = Calibration.provisional(status.g0, rotation)
                save(calibration)
                startMeter(calibration, rotation)
            }
        }
    }

    private fun save(calibration: Calibration) {
        saved = calibration
        viewModelScope.launch { store.saveCalibration(calibration) }
    }

    // --- メーター ---

    private fun startMeter(calibration: Calibration, rotation: ScreenRotation) {
        engine = MeterEngine(calibration, settings.thresholds, settings.cutoffHz.toDouble())
        engineRotation = rotation
        forwardConfirmed = calibration.confirmed
        frame = MeterFrame()
        screen = Screen.MAIN
    }

    private fun updateMeter(a: Vec3, timestampNs: Long) {
        val engine = engine ?: return
        frame = engine.onAccel(a, timestampNs)
        if (engine.calibration.confirmed && !forwardConfirmed) {
            forwardConfirmed = true
            save(engine.calibration)
        }
    }

    fun resetPeaks() {
        engine?.resetPeaks()
    }

    // --- 設定 ---

    fun openSettings() {
        screen = Screen.SETTINGS
    }

    fun closeSettings() {
        screen = Screen.MAIN
    }

    fun updateSettings(new: MeterSettings) {
        if (new == settings) return
        settings = new
        engine?.let {
            it.thresholds = new.thresholds
            it.cutoffHz = new.cutoffHz.toDouble()
        }
        viewModelScope.launch { store.saveSettings(new) }
    }

    private companion object {
        const val TILT_CUTOFF_HZ = 0.5
        const val TILT_WARMUP_NS = 1_000_000_000L
    }
}
